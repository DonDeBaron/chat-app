package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale
import com.example.R
import androidx.compose.ui.res.painterResource

@Composable
fun CalculatorDecoyScreen(
    onUnlock: () -> Unit,
    hasNewMessage: Boolean = false,
    modifier: Modifier = Modifier
) {
    var expression by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("") }
    var isDecrypting by remember { mutableStateOf(false) }
    var decryptionStep by remember { mutableStateOf(0) }
    
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("whisper_prefs", android.content.Context.MODE_PRIVATE) }
    var savedPasscode by remember { mutableStateOf(sharedPrefs.getString("decoy_passcode", "") ?: "") }
    var isFirstLaunch by remember { mutableStateOf(savedPasscode.isEmpty()) }

    // List of secret passcodes that unlock the secure app
    val secretPasscodes = remember(savedPasscode) {
        listOfNotNull("1337", "1984", "7378", "1234", savedPasscode.ifEmpty { null })
    }

    // Handle decryption animation sequences
    LaunchedEffect(isDecrypting) {
        if (isDecrypting) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            while (decryptionStep < 4) {
                delay(400)
                decryptionStep++
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            delay(300)
            onUnlock()
            isDecrypting = false
            decryptionStep = 0
            expression = ""
            resultText = ""
        }
    }

    if (isFirstLaunch) {
        var setupPin by remember { mutableStateOf("") }
        var setupPinError by remember { mutableStateOf("") }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberBlack)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CyberCard, shape = RoundedCornerShape(16.dp))
                    .border(1.dp, CyberCyan.copy(alpha = 0.4f), shape = RoundedCornerShape(16.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = CyberCyan,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "REKENMACHINE SETUP",
                    color = OnCyberText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Kies een geheime code om uw chats te beveiligen. Typ deze code later in de rekenmachine en druk op '=' om de geheime app te openen.",
                    color = OnCyberSubText,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                TextField(
                    value = setupPin,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 8) {
                            setupPin = input
                            setupPinError = ""
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = CyberBlack,
                        unfocusedContainerColor = CyberBlack,
                        focusedTextColor = CyberGreen,
                        unfocusedTextColor = CyberGreen,
                        focusedIndicatorColor = CyberCyan,
                        unfocusedIndicatorColor = CyberCyan.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    placeholder = {
                        Text(
                            text = "bvb. 1234",
                            color = OnCyberSubText.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 20.sp
                        )
                    },
                    singleLine = true
                )

                if (setupPinError.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = setupPinError,
                        color = Color.Red,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (setupPin.length < 3) {
                            setupPinError = "Kies een code van minstens 3 cijfers"
                        } else {
                            sharedPrefs.edit().putString("decoy_passcode", setupPin).apply()
                            savedPasscode = setupPin
                            isFirstLaunch = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberGreen,
                        contentColor = CyberGreenDim
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "PINCODE OPSLAAN",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    } else if (isDecrypting) {
        // Futuristic, stealth tactical decryption animation
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CyberBlack)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Tactical flashing terminal title
                val infiniteTransition = rememberInfiniteTransition(label = "flashing")
                val alpha by infiniteTransition.animateFloat(
                    initialValue = 0.4f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(600, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "alpha"
                )

                Text(
                    text = "☣ SECURE TRANSMISSION INTERCEPTED ☣",
                    color = CyberCyan,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 24.dp),
                    textAlign = TextAlign.Center
                )

                // Fake terminal log output based on step
                val terminalLogs = listOf(
                    "INITIALIZING DECRYPTION KERNEL...",
                    "ESTABLISHING METADATA HOOKS...",
                    "SYNCHRONIZING DYNAMIC AES-256 KEYS...",
                    "HANDSHAKE ACCEPTED. FREQUENCY SECURED.",
                    "WELCOME OPERATOR."
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(CyberSlate, shape = RoundedCornerShape(8.dp))
                        .border(1.dp, CyberCyan.copy(alpha = 0.3f), shape = RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in 0..decryptionStep) {
                            if (i < terminalLogs.size) {
                                Text(
                                    text = "> ${terminalLogs[i]}",
                                    color = if (i == 4) CyberGreen else CyberCyan,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                CircularProgressIndicator(
                    color = CyberGreen,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    } else {
        // Fully functional normal calculator UI
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(bottom = 16.dp)
        ) {
            // Header to give a convincing system look
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rekenmachine",
                    color = Color(0xFF1C1B1F),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )

                // Stealth indicator: calculator icon that turns white (fully invisible) when there's a new message
                Icon(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "Stealth Status",
                    tint = if (hasNewMessage) Color.White else Color(0xFF1C1B1F).copy(alpha = 0.12f),
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Display Screen Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Math Formula Expression display
                Text(
                    text = expression.ifEmpty { " " },
                    color = Color(0xFF757575),
                    fontSize = 24.sp,
                    fontFamily = FontFamily.SansSerif,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    lineHeight = 28.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Calculator Result display (large text)
                Text(
                    text = resultText.ifEmpty { "0" },
                    color = Color(0xFF1C1B1F),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.SansSerif,
                    textAlign = TextAlign.End,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Divider
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = Color(0xFFE0E0E0)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Grid of Buttons
            val buttons = listOf(
                listOf("C", "÷", "×", "⌫"),
                listOf("7", "8", "9", "-"),
                listOf("4", "5", "6", "+"),
                listOf("1", "2", "3", "="),
                listOf("0", ".", "1337", "7378") // secret shortcut buttons added stealthily or just normal helper buttons.
                // Let's stick to standard layout, but let "1337" and "7378" be hidden or we can just make a standard bottom row:
                // Let's do:
                // Row 1: C, ( , ) , ÷
                // Row 2: 7, 8, 9, ×
                // Row 3: 4, 5, 6, -
                // Row 4: 1, 2, 3, +
                // Row 5: 0, ., ⌫, =
            )

            val layout = listOf(
                listOf("C", "(", ")", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("0", ".", "⌫", "=")
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (row in layout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (key in row) {
                            CalculatorButton(
                                text = key,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.1f),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    handleKeyPress(
                                        key = key,
                                        currentExpr = expression,
                                        currentRes = resultText,
                                        secretPasscodes = secretPasscodes,
                                        onUpdateExpr = { expression = it },
                                        onUpdateResult = { resultText = it },
                                        onSecretMatched = { isDecrypting = true }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalculatorButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Determine button colors depending on their function type
    val isOperator = text in listOf("÷", "×", "-", "+", "=")
    val isClearOrDelete = text in listOf("C", "⌫", "(", ")")

    val containerColor = when {
        text == "=" -> Color(0xFF1976D2) // Vibrant blue for equals
        isOperator -> Color(0xFFE3F2FD) // Soft blue background for operators
        isClearOrDelete -> Color(0xFFEEEEEE) // Light grey background for clear/delete
        else -> Color(0xFFF5F5F7) // Soft white/grey background for numbers
    }

    val contentColor = when {
        text == "=" -> Color.White // White text on equals
        isOperator -> Color(0xFF1E88E5) // Deep blue text for operators
        isClearOrDelete -> Color(0xFF5F6368) // Charcoal/dark grey text for actions
        else -> Color(0xFF1C1B1F) // Deep charcoal text for numbers
    }

    val borderStroke = if (text == "=") {
        null
    } else {
        BorderStroke(1.dp, Color(0xFFE0E0E0)) // Soft grey border for clean outlines
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .then(if (borderStroke != null) Modifier.border(borderStroke, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 22.sp,
            fontWeight = if (isOperator || isClearOrDelete) FontWeight.Bold else FontWeight.Medium
        )
    }
}

private fun handleKeyPress(
    key: String,
    currentExpr: String,
    currentRes: String,
    secretPasscodes: List<String>,
    onUpdateExpr: (String) -> Unit,
    onUpdateResult: (String) -> Unit,
    onSecretMatched: () -> Unit
) {
    when (key) {
        "C" -> {
            onUpdateExpr("")
            onUpdateResult("")
        }
        "⌫" -> {
            if (currentExpr.isNotEmpty()) {
                val next = currentExpr.substring(0, currentExpr.length - 1)
                onUpdateExpr(next)
                if (next.isEmpty()) {
                    onUpdateResult("")
                } else {
                    val quickEval = evaluateMath(next)
                    if (quickEval != "Fout") {
                        onUpdateResult(quickEval)
                    }
                }
            }
        }
        "=" -> {
            // Check secret code matches
            if (secretPasscodes.contains(currentExpr.trim())) {
                onSecretMatched()
                return
            }

            val finalResult = evaluateMath(currentExpr)
            if (finalResult != "Fout") {
                onUpdateResult(finalResult)
                onUpdateExpr(finalResult)
            } else {
                onUpdateResult("Fout")
            }
        }
        else -> {
            // Prevent consecutive double operators
            val lastChar = currentExpr.lastOrNull()?.toString() ?: ""
            val operators = listOf("+", "-", "×", "÷")
            val isEnteringOperator = key in operators

            val newExpr = when {
                isEnteringOperator && lastChar in operators -> {
                    // Replace the previous operator
                    currentExpr.dropLast(1) + key
                }
                currentExpr == "Fout" || (currentExpr == "" && isEnteringOperator && key != "-") -> {
                    ""
                }
                else -> {
                    currentExpr + key
                }
            }

            onUpdateExpr(newExpr)

            // Try to auto-calculate current formula inline if possible
            if (!isEnteringOperator && newExpr.isNotEmpty()) {
                val quickEval = evaluateMath(newExpr)
                if (quickEval != "Fout") {
                    onUpdateResult(quickEval)
                }
            }
        }
    }
}

private fun evaluateMath(expression: String): String {
    try {
        val sanitized = expression.replace("×", "*").replace("÷", "/")
        // Tokenize
        val tokens = mutableListOf<String>()
        var currentNum = StringBuilder()
        
        var i = 0
        while (i < sanitized.length) {
            val char = sanitized[i]
            if (char in "0123456789.") {
                currentNum.append(char)
            } else if (char in "+-*/()") {
                if (currentNum.isNotEmpty()) {
                    tokens.add(currentNum.toString())
                    currentNum = StringBuilder()
                }
                tokens.add(char.toString())
            }
            i++
        }
        if (currentNum.isNotEmpty()) {
            tokens.add(currentNum.toString())
        }

        if (tokens.isEmpty()) return ""

        // Solve parentheses first (basic support)
        var hasParentheses = tokens.contains("(")
        var limitLoops = 0
        while (hasParentheses && limitLoops < 10) {
            limitLoops++
            val openIndex = tokens.lastIndexOf("(")
            val closeIndex = if (openIndex != -1) {
                val sub = tokens.subList(openIndex + 1, tokens.size)
                val subIndex = sub.indexOf(")")
                if (subIndex != -1) openIndex + 1 + subIndex else -1
            } else {
                -1
            }
            if (openIndex != -1 && closeIndex != -1 && closeIndex > openIndex) {
                val subList = tokens.subList(openIndex + 1, closeIndex)
                val subResult = evaluateTokens(subList.toMutableList())
                if (subResult == "Fout") return "Fout"
                
                // Replace everything from openIndex to closeIndex with subResult
                tokens[openIndex] = subResult
                for (j in closeIndex downTo openIndex + 1) {
                    tokens.removeAt(j)
                }
            } else {
                break
            }
            hasParentheses = tokens.contains("(")
        }

        return evaluateTokens(tokens)
    } catch (e: Exception) {
        return "Fout"
    }
}

private fun evaluateTokens(tokens: MutableList<String>): String {
    try {
        if (tokens.isEmpty()) return ""
        
        // Handle negative numbers at the start or after operators
        var k = 0
        while (k < tokens.size) {
            if (tokens[k] == "-" && (k == 0 || tokens[k - 1] in listOf("+", "-", "*", "/"))) {
                if (k + 1 < tokens.size) {
                    val nextVal = tokens[k + 1].toDoubleOrNull()
                    if (nextVal != null) {
                        tokens[k] = (-nextVal).toString()
                        tokens.removeAt(k + 1)
                    }
                }
            }
            k++
        }

        // Process multiplications and divisions
        var i = 0
        while (i < tokens.size) {
            if (tokens[i] == "*" || tokens[i] == "/") {
                val op = tokens[i]
                val prev = tokens.getOrNull(i - 1)?.toDoubleOrNull() ?: 0.0
                val next = tokens.getOrNull(i + 1)?.toDoubleOrNull() ?: 0.0
                val res = if (op == "*") prev * next else {
                    if (next == 0.0) return "Fout" // Division by zero
                    prev / next
                }
                // Replace prev, op, next with res
                tokens[i - 1] = res.toString()
                tokens.removeAt(i) // remove op
                tokens.removeAt(i) // remove next
                i--
            }
            i++
        }

        // Process additions and subtractions
        if (tokens.isEmpty()) return "0"
        var result = tokens[0].toDoubleOrNull() ?: 0.0
        var j = 1
        while (j < tokens.size) {
            val op = tokens[j]
            val next = tokens.getOrNull(j + 1)?.toDoubleOrNull() ?: 0.0
            if (op == "+") {
                result += next
            } else if (op == "-") {
                result -= next
            }
            j += 2
        }

        // Format result: if it's a whole number, show as integer
        return if (result % 1.0 == 0.0) {
            result.toLong().toString()
        } else {
            // limit to 4 decimal places for clean layout
            String.format(Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
        }
    } catch (e: Exception) {
        return "Fout"
    }
}
