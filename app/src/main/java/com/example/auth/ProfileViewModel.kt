package com.example.auth

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookmarkEntity
import com.example.data.remote.CloudBookmark
import com.example.data.remote.ProfileRepository
import com.example.data.remote.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Success(val profile: UserProfile?) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

sealed interface SyncedBookmarksUiState {
    data object Loading : SyncedBookmarksUiState
    data class Success(val bookmarks: List<CloudBookmark>) : SyncedBookmarksUiState
    data class Error(val message: String) : SyncedBookmarksUiState
}

class ProfileViewModel(
    private val repository: ProfileRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val profileState: StateFlow<ProfileUiState> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, ProfileUiState> { ProfileUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing Google profile", rootError)
            emit(ProfileUiState.Error(rootError.message ?: "Failed to load Google profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ProfileUiState.Loading
        )

    val syncedBookmarksState: StateFlow<SyncedBookmarksUiState> = repository.observeSyncedBookmarks(currentUserId)
        .map<List<CloudBookmark>, SyncedBookmarksUiState> { SyncedBookmarksUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing synced bookmarks", rootError)
            emit(SyncedBookmarksUiState.Error(rootError.message ?: "Failed to load synced bookmarks"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SyncedBookmarksUiState.Loading
        )

    fun syncFromGoogleUser(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureProfileSyncedFromGoogleUser(user)
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Unable to sync profile")
                }
        }
    }

    fun setSyncEnabled(enabled: Boolean, statusMessage: String? = null) {
        viewModelScope.launch {
            repository.updateSyncSettings(currentUserId, enabled, statusMessage)
                .onSuccess {
                    _events.tryEmit(if (enabled) "Google profile sync enabled" else "Sync paused")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Failed to update sync setting")
                }
        }
    }

    fun updateStatusMessage(statusMessage: String, currentSyncEnabled: Boolean) {
        viewModelScope.launch {
            repository.updateSyncSettings(currentUserId, currentSyncEnabled, statusMessage)
                .onSuccess { _events.tryEmit("Profile status updated") }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Failed to update status") }
        }
    }

    fun syncBookmarksToCloud(localBookmarks: List<BookmarkEntity>) {
        viewModelScope.launch {
            repository.syncBookmarks(currentUserId, localBookmarks)
                .onSuccess { count ->
                    _events.tryEmit("Synced $count bookmark${if (count == 1) "" else "s"} to Google Account")
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Bookmark sync failed")
                }
        }
    }

    fun deleteSyncedBookmark(bookmarkId: String) {
        viewModelScope.launch {
            repository.deleteSyncedBookmark(currentUserId, bookmarkId)
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not remove synced bookmark")
                }
        }
    }

    private companion object {
        const val TAG = "ProfileVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
