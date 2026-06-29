package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.ui.theme.*
import com.example.ui.viewmodel.CameraFilter
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

/**
 * Programmatic high-fidelity Tactical Avatars drawn using Canvas.
 * No external images required, 100% vector-sharp and light.
 */
@Composable
fun PartnerAvatar(
    index: Int,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    isActive: Boolean = true,
    isAvatarRotating: Boolean = true,
    customAvatarUri: String? = null
) {
    // Rotation for radar sweep & scanning rings
    val transition = rememberInfiniteTransition(label = "avatar_anim")
    val animatedRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    val rotation = if (isAvatarRotating) animatedRotation else 0f

    val pulseScale by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(CyberBlack),
        contentAlignment = Alignment.Center
    ) {
        if (customAvatarUri != null) {
            AsyncImage(
                model = customAvatarUri,
                contentDescription = "Custom Avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasSize = this.size
            val radius = canvasSize.minDimension / 2f
            val center = Offset(canvasSize.width / 2f, canvasSize.height / 2f)

            when (index) {
                0 -> { // SPECTRE: Tactical glowing green HUD targeting reticle
                    // Outer Ring
                    drawCircle(
                        color = if (isActive) CyberGreen.copy(alpha = 0.3f) else CyberGreen.copy(alpha = 0.1f),
                        radius = radius - 4f,
                        style = Stroke(width = 2f)
                    )
                    // Tick Marks
                    rotate(rotation) {
                        for (angle in 0 until 360 step 45) {
                            rotate(angle.toFloat(), center) {
                                drawLine(
                                    color = if (isActive) CyberGreen else OnCyberSubText,
                                    start = Offset(center.x, 4f),
                                    end = Offset(center.x, 14f),
                                    strokeWidth = 3f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                    // Pulsating core target
                    drawCircle(
                        color = if (isActive) CyberGreen.copy(alpha = 0.15f * pulseScale) else Color.Transparent,
                        radius = (radius * 0.4f) * pulseScale
                    )
                    drawCircle(
                        color = if (isActive) CyberGreen else OnCyberSubText,
                        radius = radius * 0.18f
                    )
                }

                1 -> { // SHADOW: Sleek purple network matrix
                    // Background grid
                    val barCount = 6
                    val step = canvasSize.width / (barCount + 1)
                    for (i in 1..barCount) {
                        val barX = i * step
                        val barHeight = radius * (0.4f + sin((rotation / 10f) + i) * 0.4f)
                        drawLine(
                            color = Color(0xFFD500F9).copy(alpha = 0.4f),
                            start = Offset(barX, center.y - barHeight),
                            end = Offset(barX, center.y + barHeight),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Central shield biometric ring
                    drawCircle(
                        color = Color(0xFFD500F9),
                        radius = radius * 0.35f,
                        style = Stroke(width = 3f)
                    )
                    drawCircle(
                        color = Color(0xFFD500F9).copy(alpha = 0.2f),
                        radius = radius * 0.5f * pulseScale,
                        style = Stroke(width = 1.5f)
                    )
                }

                2 -> { // PHOENIX: Retro amber sweeping radar scanner
                    // Outer border
                    drawCircle(
                        color = CyberAmber.copy(alpha = 0.4f),
                        radius = radius - 4f,
                        style = Stroke(width = 2f)
                    )
                    // Sweeping line
                    rotate(rotation) {
                        val sweepBrush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                CyberAmber.copy(alpha = 0.05f),
                                CyberAmber.copy(alpha = 0.8f),
                                Color.Transparent
                            ),
                            center = center
                        )
                        drawCircle(
                            brush = sweepBrush,
                            radius = radius - 5f
                        )
                        drawLine(
                            color = CyberAmber,
                            start = center,
                            end = Offset(center.x, 4f),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                    }
                    // Fake scanning dots
                    drawCircle(
                        color = CyberAmber,
                        radius = 4f,
                        center = Offset(center.x - radius * 0.4f, center.y - radius * 0.3f)
                    )
                    drawCircle(
                        color = CyberAmber.copy(alpha = 0.3f),
                        radius = 3f,
                        center = Offset(center.x + radius * 0.5f, center.y + radius * 0.2f)
                    )
                }

                else -> { // CIPHER: Glowing cyber cyan numeric ring
                    // Concentric rings
                    drawCircle(
                        color = CyberCyan.copy(alpha = 0.2f),
                        radius = radius - 2f,
                        style = Stroke(width = 1f)
                    )
                    drawCircle(
                        color = CyberCyan.copy(alpha = 0.5f),
                        radius = radius * 0.7f,
                        style = Stroke(width = 1.5f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
                    )
                    // Intermittent lock center
                    drawCircle(
                        color = CyberCyan,
                        radius = radius * 0.25f
                    )
                }
            }
        }
    }
}
}

/**
 * Glowing matrix text encryption & decryption visual simulator.
 * Automatically cycles characters when in ciphertext state.
 */
@Composable
fun MatrixDecryptingText(
    text: String,
    isDecrypted: Boolean,
    modifier: Modifier = Modifier,
    textColor: Color = OnCyberText,
    fontSize: androidx.compose.ui.unit.TextUnit = 15.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    fontFamily: FontFamily = FontFamily.Monospace,
    textAlign: TextAlign = TextAlign.Start
) {
    var displayedText by remember { mutableStateOf("") }
    val matrixChars = "01$#@%&?*[]+=<>/^!XYZ"

    LaunchedEffect(text, isDecrypted) {
        if (isDecrypted) {
            // Animate transition from cipher to clear
            val plainLength = text.length
            val steps = 8
            for (step in 0..steps) {
                val decodedPortion = (plainLength * (step / steps.toFloat())).toInt()
                val sb = StringBuilder()
                sb.append(text.substring(0, decodedPortion))
                for (i in decodedPortion until plainLength) {
                    if (text[i].isWhitespace()) {
                        sb.append(' ')
                    } else {
                        sb.append(matrixChars[Random.nextInt(matrixChars.length)])
                    }
                }
                displayedText = sb.toString()
                delay(60)
            }
            displayedText = text
        } else {
            // Constantly scramble cipher text
            while (true) {
                val sb = StringBuilder()
                for (char in text) {
                    if (char.isWhitespace()) {
                        sb.append(' ')
                    } else {
                        sb.append(matrixChars[Random.nextInt(matrixChars.length)])
                    }
                }
                displayedText = sb.toString()
                delay(80)
            }
        }
    }

    Text(
        text = displayedText,
        modifier = modifier,
        color = if (isDecrypted) textColor else CyberGreen,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        textAlign = textAlign,
        lineHeight = (fontSize.value + 4).sp
    )
}

/**
 * Animated vertical soundwave bars that scale dynamically based on microphone PTT inputs.
 */
@Composable
fun WaveformVisualizer(
    amplitude: Float,
    isRecording: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 19,
    barColor: Color = CyberGreen
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave_idle")
    val idleScales = List(barCount) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.15f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(400 + index * 40, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "idle_$index"
        )
    }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val spacing = 6f
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = (width - totalSpacing) / barCount

        for (i in 0 until barCount) {
            val scale = if (isRecording) {
                // Modulate input amplitude with wave offset for organic ripple
                val phase = (i / barCount.toFloat()) * Math.PI.toFloat() * 2f
                val mod = sin(phase).coerceIn(0.1f, 1f)
                (amplitude * mod * (0.4f + Random.nextFloat() * 0.6f)).coerceIn(0.1f, 1f)
            } else {
                idleScales[i].value
            }

            val barHeight = height * scale
            val x = i * (barWidth + spacing)
            val y = (height - barHeight) / 2f

            drawRoundRect(
                color = if (isRecording) barColor else barColor.copy(alpha = 0.4f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Giant tactical Push-To-Talk (PTT) button. Handles press-and-hold gestures.
 */
@Composable
fun PTTButton(
    isRecording: Boolean,
    onPressStart: () -> Unit,
    onPressEnd: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp
) {
    val transition = rememberInfiniteTransition(label = "ptt_ripple")
    val rippleScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseOutQuad),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple"
    )
    val rippleAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = EaseOutQuad),
            repeatMode = RepeatMode.Restart
        ),
        label = "alpha"
    )

    Box(
        modifier = modifier
            .size(size)
            .testTag("ptt_trigger_button")
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressStart()
                        tryAwaitRelease()
                        onPressEnd()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer glowing ripple rings when recording is active
        if (isRecording) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            color = CyberGreen.copy(alpha = rippleAlpha),
                            radius = (size.toPx() / 2f) * rippleScale,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            color = CyberGreen.copy(alpha = rippleAlpha * 0.5f),
                            radius = (size.toPx() / 2f) * (1f + (rippleScale - 1f) * 0.5f),
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
            )
        }

        // Tactile PTT circular body
        Surface(
            modifier = Modifier
                .size(size - 16.dp)
                .clip(CircleShape),
            color = if (isRecording) CyberGreenDim else CyberCard,
            border = androidx.compose.foundation.BorderStroke(
                width = 3.dp,
                brush = Brush.linearGradient(
                    colors = if (isRecording) listOf(CyberGreen, CyberCyan) else listOf(CyberBorder, CyberBlack)
                )
            ),
            tonalElevation = 8.dp
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Push To Talk",
                    tint = if (isRecording) CyberGreen else OnCyberSubText,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isRecording) "LIVE AUDIO" else "HOLD TO TALK",
                    color = if (isRecording) CyberGreen else OnCyberText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

/**
 * Interactive simulated viewfinder that emulates high-fidelity filters
 * like Infrared Thermal, Phosphor Night Vision, and Targeting HUDs.
 */
@Composable
fun CameraViewSimulation(
    filter: CameraFilter,
    onFilterSelected: (CameraFilter) -> Unit,
    onCapturePhoto: () -> Unit,
    onCaptureVideo: (seconds: Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var recordingDuration by remember { mutableStateOf(0) }
    var isVideoRecording by remember { mutableStateOf(false) }

    val transition = rememberInfiniteTransition(label = "hud_anim")
    val compassRotation by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "compass"
    )
    val radarSweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar"
    )

    // Handle recording clock
    LaunchedEffect(isVideoRecording) {
        if (isVideoRecording) {
            recordingDuration = 0
            while (isVideoRecording) {
                delay(1000)
                recordingDuration++
                // Automatically stop video recording after 10 seconds max
                if (recordingDuration >= 10) {
                    onCaptureVideo(recordingDuration)
                    isVideoRecording = false
                }
            }
        }
    }

    // Color overlays corresponding to selected tactical filters
    val overlayColor = when (filter) {
        CameraFilter.NORMAL -> Color.Black.copy(alpha = 0.2f)
        CameraFilter.NIGHT_VISION -> Color(0xFF00FF33).copy(alpha = 0.18f)
        CameraFilter.THERMAL -> Color(0xFF0033FF).copy(alpha = 0.25f)
        CameraFilter.STEALTH_HUD -> Color(0xFF00E5FF).copy(alpha = 0.12f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
            .pointerInput(Unit) {} // Eat touch inputs to prevent back click through
    ) {
        // Viewfinder interactive background grid / scanning bars
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            // Render filter graphics
            when (filter) {
                CameraFilter.NORMAL -> {
                    // Clean gridlines
                    val gridSpacing = 80f
                    for (x in 0..(width.toInt()) step gridSpacing.toInt()) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.05f),
                            start = Offset(x.toFloat(), 0f),
                            end = Offset(x.toFloat(), height),
                            strokeWidth = 1f
                        )
                    }
                    for (y in 0..(height.toInt()) step gridSpacing.toInt()) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.05f),
                            start = Offset(0f, y.toFloat()),
                            end = Offset(width, y.toFloat()),
                            strokeWidth = 1f
                        )
                    }
                    // Corner targeting brackets
                    val padding = 40f
                    val bracketLen = 60f
                    // Top-Left
                    drawLine(Color.White, Offset(padding, padding), Offset(padding + bracketLen, padding), strokeWidth = 3f)
                    drawLine(Color.White, Offset(padding, padding), Offset(padding, padding + bracketLen), strokeWidth = 3f)
                    // Top-Right
                    drawLine(Color.White, Offset(width - padding, padding), Offset(width - padding - bracketLen, padding), strokeWidth = 3f)
                    drawLine(Color.White, Offset(width - padding, padding), Offset(width - padding, padding + bracketLen), strokeWidth = 3f)
                    // Bottom-Left
                    drawLine(Color.White, Offset(padding, height - padding), Offset(padding + bracketLen, height - padding), strokeWidth = 3f)
                    drawLine(Color.White, Offset(padding, height - padding), Offset(padding, height - padding - bracketLen), strokeWidth = 3f)
                    // Bottom-Right
                    drawLine(Color.White, Offset(width - padding, height - padding), Offset(width - padding - bracketLen, height - padding), strokeWidth = 3f)
                    drawLine(Color.White, Offset(width - padding, height - padding), Offset(width - padding, height - padding - bracketLen), strokeWidth = 3f)
                }

                CameraFilter.NIGHT_VISION -> {
                    // Glowing background scanlines
                    val lineSpacing = 16f
                    for (y in 0..(height.toInt()) step lineSpacing.toInt()) {
                        drawLine(
                            color = CyberGreen.copy(alpha = 0.06f),
                            start = Offset(0f, y.toFloat()),
                            end = Offset(width, y.toFloat()),
                            strokeWidth = 1.5f
                        )
                    }
                    // Concentric scanning rings
                    drawCircle(
                        color = CyberGreen.copy(alpha = 0.2f),
                        radius = width * 0.3f,
                        style = Stroke(width = 1.5f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
                    )
                    // Center crosshair with dots
                    drawLine(CyberGreen, Offset(width / 2f - 40f, height / 2f), Offset(width / 2f + 40f, height / 2f), strokeWidth = 2f)
                    drawLine(CyberGreen, Offset(width / 2f, height / 2f - 40f), Offset(width / 2f, height / 2f + 40f), strokeWidth = 2f)
                }

                CameraFilter.THERMAL -> {
                    // Draw simulated organic heat signatures (radial orange/yellow shapes)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(CyberAmber, Color(0xFFFF1744), Color(0xFF311B92)),
                            center = Offset(width * 0.45f, height * 0.4f),
                            radius = width * 0.65f
                        ),
                        size = size
                    )
                    // Highlight "very hot" targets (e.g., person model)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, CyberAmber, Color.Transparent),
                            center = Offset(width * 0.5f, height * 0.45f),
                            radius = 120f
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, CyberAmber, Color.Transparent),
                            center = Offset(width * 0.5f, height * 0.28f),
                            radius = 65f
                        )
                    )
                }

                CameraFilter.STEALTH_HUD -> {
                    // Beautiful tech cyan HUD layouts
                    val center = Offset(width / 2f, height / 2f)
                    // Circle brackets with angle rotations
                    rotate(compassRotation * 3f) {
                        drawCircle(
                            color = CyberCyan.copy(alpha = 0.4f),
                            radius = 180f,
                            style = Stroke(width = 3f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(40f, 20f, 10f, 20f), 0f))
                        )
                    }
                    // Sweep radar arc line
                    rotate(radarSweepAngle) {
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(CyberCyan, Color.Transparent),
                                start = center,
                                end = Offset(center.x, center.y - 300f)
                            ),
                            start = center,
                            end = Offset(center.x, center.y - 300f),
                            strokeWidth = 3f
                        )
                    }
                    // Tactical elevation stairs
                    for (i in -4..4) {
                        if (i == 0) continue
                        val barY = center.y + (i * 50f)
                        val length = if (i % 2 == 0) 40f else 20f
                        // Left ladder
                        drawLine(CyberCyan.copy(alpha = 0.6f), Offset(center.x - 300f, barY), Offset(center.x - 300f + length, barY), strokeWidth = 2f)
                        // Right ladder
                        drawLine(CyberCyan.copy(alpha = 0.6f), Offset(center.x + 300f, barY), Offset(center.x + 300f - length, barY), strokeWidth = 2f)
                    }
                }
            }
        }

        // Apply physical full color filter blending overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(overlayColor)
        )

        // Viewfinder telemetry text (Battery, Mode, Signal, Blinking Record)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .statusBarsPadding()
        ) {
            // Header Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left text
                Column {
                    Text(
                        text = "FEED_ID: SECURE_RELAY_${filter.name}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "CRYPTO: LOCALLY_AES_256",
                        color = CyberGreen,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Blinking Rec Dot or Timer
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isVideoRecording) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color.Red)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "REC ${String.format("%02d", recordingDuration)}S",
                            color = Color.Red,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(CyberGreen)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "STBY 1080P",
                            color = CyberGreen,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // Central Targeting Lock label
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.offset(y = (-110).dp)
                ) {
                    Text(
                        text = if (filter == CameraFilter.STEALTH_HUD) "LOCK_ON: SPECTRE" else "TARGET_ACQUISITION",
                        color = when (filter) {
                            CameraFilter.NIGHT_VISION -> CyberGreen
                            CameraFilter.THERMAL -> CyberAmber
                            CameraFilter.STEALTH_HUD -> CyberCyan
                            else -> Color.White
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "RANGE: -- M",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Bottom Area: Mode controls & Capture Shutter (framed nicely)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Filter Quick Toggle List
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CameraFilter.values().forEach { camFilter ->
                        val isSelected = camFilter == filter
                        Surface(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = if (isSelected) CyberGreenDim else CyberCard,
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) CyberGreen else CyberBorder
                            ),
                            onClick = { onFilterSelected(camFilter) }
                        ) {
                            Text(
                                text = camFilter.label.uppercase(),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) CyberGreen else OnCyberSubText,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                // Main Capture Shutter & Close Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Back/Close
                    androidx.compose.material3.IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .background(CyberCard, CircleShape)
                            .size(50.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel Feed",
                            tint = Color.White
                        )
                    }

                    // Shutter Trigger (Double layout for outer ring)
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(Color.White.copy(alpha = 0.2f), CircleShape)
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = {
                                        if (!isVideoRecording) {
                                            onCapturePhoto()
                                        }
                                    },
                                    onLongPress = {
                                        if (!isVideoRecording) {
                                            isVideoRecording = true
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(
                                    if (isVideoRecording) Color.Red else Color.White,
                                    CircleShape
                                )
                        )
                    }

                    // Video Recording Trigger
                    androidx.compose.material3.IconButton(
                        onClick = {
                            if (isVideoRecording) {
                                isVideoRecording = false
                                onCaptureVideo(recordingDuration)
                            } else {
                                isVideoRecording = true
                            }
                        },
                        modifier = Modifier
                            .background(
                                if (isVideoRecording) Color.Red.copy(alpha = 0.2f) else CyberCard,
                                CircleShape
                            )
                            .size(50.dp)
                    ) {
                        Icon(
                            imageVector = if (isVideoRecording) Icons.Default.Stop else Icons.Default.Videocam,
                            contentDescription = "Record Video",
                            tint = if (isVideoRecording) Color.Red else Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "TAP SHUTTER FOR PHOTO  •  HOLD OR USE RED FOR VIDEO",
                    color = OnCyberSubText,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}
