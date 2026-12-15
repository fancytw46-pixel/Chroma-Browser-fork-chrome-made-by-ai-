package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChromeCornerRadius
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.random.Random

private data class Obstacle(
    val x: Float,
    val width: Float,
    val height: Float,
    val isFlying: Boolean = false
)

@Composable
fun DinoGameScreen(
    highScore: Int,
    onHighScoreChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var isRunning by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }
    var isDucking by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }

    var dinoY by remember { mutableFloatStateOf(0f) } // height above ground
    var dinoVelocity by remember { mutableFloatStateOf(0f) }
    var distance by remember { mutableFloatStateOf(0f) }
    val obstacles = remember { mutableStateListOf<Obstacle>() }

    fun jumpOrStart() {
        if (isGameOver) {
            obstacles.clear()
            dinoY = 0f
            dinoVelocity = 0f
            score = 0
            distance = 0f
            isGameOver = false
            isRunning = true
            return
        }
        if (!isRunning) {
            isRunning = true
        }
        if (dinoY <= 1f) {
            dinoVelocity = 860f
        }
    }

    LaunchedEffect(isRunning, isGameOver) {
        if (!isRunning || isGameOver) return@LaunchedEffect
        var lastTime = withFrameNanos { it }
        var spawnTimer = 0.8f

        while (isRunning && !isGameOver) {
            val now = withFrameNanos { it }
            val dt = ((now - lastTime) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastTime = now

            // Physics
            val gravity = if (isDucking && dinoY > 0f) -3800f else -2300f
            dinoVelocity += gravity * dt
            dinoY += dinoVelocity * dt
            if (dinoY <= 0f) {
                dinoY = 0f
                dinoVelocity = 0f
            }

            val speed = 420f + (score * 0.45f).coerceAtMost(450f)
            distance += speed * dt
            val newScore = (distance / 28f).toInt()
            if (newScore != score) {
                score = newScore
                if (newScore > highScore) {
                    onHighScoreChange(newScore)
                }
            }

            // Update obstacles
            spawnTimer -= dt
            if (spawnTimer <= 0f) {
                val flying = score > 120 && Random.nextFloat() > 0.72f
                obstacles.add(
                    Obstacle(
                        x = 1150f,
                        width = if (flying) 46f else Random.nextInt(26, 48).toFloat(),
                        height = if (flying) 28f else Random.nextInt(42, 74).toFloat(),
                        isFlying = flying
                    )
                )
                spawnTimer = Random.nextFloat() * 0.9f + 0.85f
            }

            val updated = obstacles.mapNotNull { obs ->
                val nx = obs.x - speed * dt
                if (nx + obs.width < -50f) null else obs.copy(x = nx)
            }
            obstacles.clear()
            obstacles.addAll(updated)

            // Collision check in virtual coordinates (dino at x = 90..138)
            val dinoLeft = 94f
            val dinoRight = 136f
            val dinoHeight = if (isDucking && dinoY == 0f) 30f else 56f
            val dinoBottom = dinoY
            val dinoTop = dinoY + dinoHeight

            for (obs in obstacles) {
                val obsBottom = if (obs.isFlying) 44f else 0f
                val obsTop = obsBottom + obs.height
                val obsLeft = obs.x + 4f
                val obsRight = obs.x + obs.width - 4f

                if (dinoRight > obsLeft && dinoLeft < obsRight &&
                    dinoTop > obsBottom && dinoBottom < obsTop
                ) {
                    isGameOver = true
                    isRunning = false
                    break
                }
            }
        }
    }

    val isNightMode = (score / 400) % 2 == 1
    val bgColor = if (isNightMode) Color(0xFF1F1F1F) else MaterialTheme.colorScheme.surface
    val fgColor = if (isNightMode) Color(0xFFE3E3E3) else MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = RoundedCornerShape(ChromeCornerRadius),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Dino Runner",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Tap canvas to jump",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "HI ${highScore.toString().padStart(5, '0')}   ${score.toString().padStart(5, '0')}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(ChromeCornerRadius),
            color = if (isNightMode) Color(0xFF28292A) else MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 16.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { jumpOrStart() })
                }
                .testTag("dino_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val groundY = size.height * 0.78f
                    val scale = size.width / 1000f

                    // Ground line
                    drawLine(
                        color = fgColor.copy(alpha = 0.55f),
                        start = Offset(0f, groundY),
                        end = Offset(size.width, groundY),
                        strokeWidth = 3.dp.toPx()
                    )

                    // Dino body
                    val dinoH = (if (isDucking && dinoY == 0f) 32f else 58f) * scale
                    val dinoW = (if (isDucking && dinoY == 0f) 64f else 46f) * scale
                    val dLeft = 90f * scale
                    val dTop = groundY - dinoY * scale - dinoH

                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(dLeft, dTop),
                        size = Size(dinoW, dinoH),
                        cornerRadius = CornerRadius(12f * scale, 12f * scale)
                    )
                    // Dino head / eye
                    drawCircle(
                        color = Color.White,
                        radius = 4.5f * scale,
                        center = Offset(dLeft + dinoW * 0.74f, dTop + dinoH * 0.25f)
                    )

                    // Obstacles
                    obstacles.forEach { obs ->
                        val obsBottom = if (obs.isFlying) 44f else 0f
                        val oTop = groundY - (obsBottom + obs.height) * scale
                        drawRoundRect(
                            color = if (obs.isFlying) Color(0xFFEA4335) else Color(0xFF34A853),
                            topLeft = Offset(obs.x * scale, oTop),
                            size = Size(obs.width * scale, obs.height * scale),
                            cornerRadius = CornerRadius(8f * scale, 8f * scale)
                        )
                    }
                }

                if (!isRunning) {
                    Surface(
                        shape = RoundedCornerShape(ChromeCornerRadius),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isGameOver) "Game Over" else "Tap to Play",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isGameOver) "Score: $score" else "Jump over obstacles",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    isDucking = !isDucking
                },
                shape = RoundedCornerShape(ChromeCornerRadius),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(if (isDucking) "Stand Up" else "Duck")
            }
            Button(
                onClick = { jumpOrStart() },
                shape = RoundedCornerShape(ChromeCornerRadius),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) {
                Text(if (isGameOver) "Restart" else "Jump")
            }
        }
    }
}
