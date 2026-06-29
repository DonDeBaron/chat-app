package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.crypto.CryptoManager
import com.example.data.model.SecureChannel
import com.example.data.model.SecureMessage
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.CameraFilter
import com.example.ui.viewmodel.WhisperViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.io.File
import android.net.Uri
import coil.compose.AsyncImage
import kotlin.random.Random
import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhisperMainScreen(
    viewModel: WhisperViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val contentResolver = context.contentResolver
            val type = contentResolver.getType(uri) ?: ""
            val isVideo = type.contains("video", ignoreCase = true) || uri.toString().endsWith(".mp4")
            viewModel.uploadMedia(uri.toString(), if (isVideo) "VIDEO" else "PHOTO")
        }
    }

    // Core states observed from the ViewModel
    val messages by viewModel.allMessages.collectAsStateWithLifecycle()
    val channel by viewModel.activeChannel.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val activeChannelId by viewModel.activeChannelId.collectAsStateWithLifecycle()
    
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val recordingSeconds by viewModel.recordingSeconds.collectAsStateWithLifecycle()
    val audioAmplitude by viewModel.audioAmplitude.collectAsStateWithLifecycle()
    
    val playingAudioId by viewModel.playingAudioId.collectAsStateWithLifecycle()
    val playbackProgress by viewModel.playbackProgress.collectAsStateWithLifecycle()
    
    val isCameraOpen by viewModel.isCameraOpen.collectAsStateWithLifecycle()
    val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()
    
    val decryptionStatus by viewModel.decryptionStatus.collectAsStateWithLifecycle()
    val activeViewingMessageId by viewModel.activeViewingMessageId.collectAsStateWithLifecycle()
    val activeViewingTimeRemaining by viewModel.activeViewingTimeRemaining.collectAsStateWithLifecycle()
    
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val isConnecting by viewModel.isConnecting.collectAsStateWithLifecycle()
    val saveStatusMessage by viewModel.saveStatusMessage.collectAsStateWithLifecycle()
    val importedStickerPacks by viewModel.importedStickerPacks.collectAsStateWithLifecycle()
    var showDeleteChatDialog by remember { mutableStateOf(false) }
    var showAddChannelDialog by remember { mutableStateOf(false) }
    var isDecoyActive by rememberSaveable { mutableStateOf(true) }

    // Bottom Sheet states for Settings
    var settingsPartnerName by remember { mutableStateOf("") }
    var settingsPartnerAvatar by remember { mutableStateOf(0) }
    var settingsSecretKey by remember { mutableStateOf("") }
    var settingsOwnAlias by remember { mutableStateOf("") }
    var settingsIsAvatarRotating by remember { mutableStateOf(false) }
    var settingsPartnerCustomAvatarUri by remember { mutableStateOf<String?>(null) }
    var settingsDecoyPasscode by remember { mutableStateOf("") }

    // Sync form values when channel loads
    LaunchedEffect(channel) {
        channel?.let {
            settingsPartnerName = it.partnerName
            settingsPartnerAvatar = it.partnerAvatarIndex
            settingsSecretKey = it.sharedSecretKey
            settingsOwnAlias = it.ownAlias
            settingsIsAvatarRotating = it.isAvatarRotating
            settingsPartnerCustomAvatarUri = it.partnerCustomAvatarUri
        }
    }

    LaunchedEffect(showSettings) {
        if (showSettings) {
            val sharedPrefs = context.getSharedPreferences("whisper_prefs", android.content.Context.MODE_PRIVATE)
            settingsDecoyPasscode = sharedPrefs.getString("decoy_passcode", "1234") ?: "1234"
        }
    }

    val lazyListState = rememberLazyListState()
    // Auto Scroll to bottom when new messages arrive
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            lazyListState.animateScrollToItem(messages.size - 1)
        }
    }

    var messageCountAtLock by rememberSaveable { mutableIntStateOf(-1) }

    LaunchedEffect(isDecoyActive) {
        if (isDecoyActive) {
            messageCountAtLock = messages.size
        }
    }

    val hasNewMessage = remember(messages.size, messageCountAtLock) {
        messageCountAtLock in 0 until messages.size
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBlack)
    ) {
        if (isDecoyActive) {
            CalculatorDecoyScreen(
                onUnlock = { isDecoyActive = false },
                hasNewMessage = hasNewMessage,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isCameraOpen) {
            // Camera simulator overlays the entire view when active
            CameraViewSimulation(
                filter = activeFilter,
                onFilterSelected = { viewModel.setCameraFilter(it) },
                onCapturePhoto = { viewModel.capturePhoto() },
                onCaptureVideo = { viewModel.captureVideo(it) },
                onClose = { viewModel.setCameraOpen(false) }
            )
        } else {
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = CyberBlack,
                        drawerContentColor = OnCyberText,
                        modifier = Modifier.width(300.dp)
                    ) {
                        TacticalDrawerContent(
                            allChannels = allChannels,
                            activeChannelId = activeChannelId,
                            onChannelSelected = { selectedId ->
                                viewModel.selectChannel(selectedId)
                                scope.launch { drawerState.close() }
                            },
                            onAddNewChannelClick = {
                                showAddChannelDialog = true
                                scope.launch { drawerState.close() }
                            },
                            onDeleteChannel = { idToDelete ->
                                viewModel.deleteChannel(idToDelete)
                            }
                        )
                    }
                }
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = CyberBlack,
                                titleContentColor = OnCyberText
                            ),
                            navigationIcon = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Contacten",
                                        tint = OnCyberText
                                    )
                                }
                            },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    PartnerAvatar(
                                        index = channel?.partnerAvatarIndex ?: 0,
                                        size = 40.dp,
                                        isActive = true,
                                        isAvatarRotating = channel?.isAvatarRotating ?: true,
                                        customAvatarUri = channel?.partnerCustomAvatarUri
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(CyberCyan)
                                            .border(1.dp, CyberBlack, CircleShape)
                                    )
                                }
                                
                                Spacer(modifier = Modifier.width(10.dp))
                                
                                Column {
                                    Text(
                                        text = channel?.partnerName ?: "Don dev",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.SansSerif,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = CyberCyan,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "ENCRYPTED LINE",
                                            fontSize = 11.sp,
                                            color = OnCyberSubText,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = FontFamily.SansSerif
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { viewModel.setCameraOpen(true) }) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = "Videogesprek",
                                    tint = OnCyberText
                                )
                            }
                            IconButton(onClick = { /* Simulated Call */ }) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = "Bellen",
                                    tint = OnCyberText
                                )
                            }
                            IconButton(
                                onClick = { showDeleteChatDialog = true },
                                modifier = Modifier.testTag("delete_chat_top_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Chat",
                                    tint = Color.Red.copy(alpha = 0.85f)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleSettings() },
                                modifier = Modifier.testTag("settings_top_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings",
                                    tint = OnCyberText
                                )
                            }
                            IconButton(
                                onClick = { isDecoyActive = true },
                                modifier = Modifier.testTag("lock_app_top_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = "Lock App",
                                    tint = CyberCyan
                                )
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(CyberBlack, CyberSlate)
                            )
                        )
                ) {
                    // Floating Tactical Save Status Alert Overlay
                    saveStatusMessage?.let { msg ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .background(CyberGreen, RoundedCornerShape(8.dp))
                                .border(1.5.dp, Color.Black, RoundedCornerShape(8.dp))
                                .padding(12.dp)
                                .align(Alignment.TopCenter)
                                .zIndex(99f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Save,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = msg,
                                    color = Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Scrolling Chat Message List
                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(messages) { message ->
                                val isDecrypted = decryptionStatus[message.id] ?: true
                                SecureMessageBubble(
                                    message = message,
                                    isDecrypted = isDecrypted,
                                    sharedSecret = channel?.sharedSecretKey ?: "",
                                    playingAudioId = playingAudioId,
                                    playbackProgress = playbackProgress,
                                    onPlayAudio = { viewModel.playAudioBurst(message.id, message.durationSeconds) },
                                    onHoldStart = { viewModel.startHoldingEphemeralMessage(message.id, message.selfDestructSeconds) },
                                    onHoldEnd = { viewModel.stopHoldingEphemeralMessage() },
                                    onTapMedia = { viewModel.openPersistentMedia(message.id) },
                                    onSaveMedia = { viewModel.saveMediaToGallery(message.id) },
                                    avatarIndex = channel?.partnerAvatarIndex ?: 0,
                                    isAvatarRotating = channel?.isAvatarRotating ?: true,
                                    customAvatarUri = channel?.partnerCustomAvatarUri
                                )
                            }
                        }

                        // WhatsApp-style Bottom Input and voice note triggers
                        SecureMessageInputBar(
                            onSendText = { viewModel.sendTextMessage(it) },
                            onCameraClick = { viewModel.setCameraOpen(true) },
                            onAttachmentClick = {
                                pickMediaLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            isRecording = isRecording,
                            recordingSeconds = recordingSeconds,
                            audioAmplitude = audioAmplitude,
                            onStartRecording = { viewModel.startPTTRecording() },
                            onStopRecording = { viewModel.stopPTTRecording() },
                            onCancelRecording = { viewModel.cancelPTTRecording() },
                            importedStickerPacks = importedStickerPacks,
                            onImportWastickers = { uri ->
                                viewModel.importWastickers(
                                    uri,
                                    onSuccess = {
                                        viewModel.showToastMessage("Stickerpack succesvol geïmporteerd!")
                                    },
                                    onError = { error ->
                                        viewModel.showToastMessage("Import mislukt: $error")
                                    }
                                )
                            },
                            onClearStickers = {
                                viewModel.clearImportedStickers()
                                viewModel.showToastMessage("Stickers verwijderd.")
                            },
                            onSendSticker = { path ->
                                viewModel.sendStickerMessage(path)
                            }
                        )
                    }
                }
            }
        }
    }

        // Ephemeral or Persistent Tap-to-View Full Screen Overlay
        if (activeViewingMessageId != null) {
            val viewingMessage = messages.find { it.id == activeViewingMessageId }
            if (viewingMessage != null) {
                if (viewingMessage.isEphemeral) {
                    EphemeralMediaViewOverlay(
                        message = viewingMessage,
                        timeRemaining = activeViewingTimeRemaining,
                        onRelease = { viewModel.stopHoldingEphemeralMessage() }
                    )
                } else {
                    PersistentMediaViewOverlay(
                        message = viewingMessage,
                        onClose = { viewModel.closePersistentMedia() },
                        onSave = { viewModel.saveMediaToGallery(viewingMessage.id) }
                    )
                }
            }
        }

        // Sliding Settings Bottom Sheet Overlay
        if (showSettings) {
            TacticalSettingsSheet(
                partnerName = settingsPartnerName,
                onPartnerNameChange = { settingsPartnerName = it },
                partnerAvatar = settingsPartnerAvatar,
                onPartnerAvatarChange = { settingsPartnerAvatar = it },
                secretKey = settingsSecretKey,
                onSecretKeyChange = { settingsSecretKey = it },
                ownAlias = settingsOwnAlias,
                onOwnAliasChange = { settingsOwnAlias = it },
                decoyPasscode = settingsDecoyPasscode,
                onDecoyPasscodeChange = { settingsDecoyPasscode = it },
                isAvatarRotating = settingsIsAvatarRotating,
                onIsAvatarRotatingChange = { settingsIsAvatarRotating = it },
                partnerCustomAvatarUri = settingsPartnerCustomAvatarUri,
                onPartnerCustomAvatarUriChange = { settingsPartnerCustomAvatarUri = it },
                onSave = {
                    val sharedPrefs = context.getSharedPreferences("whisper_prefs", android.content.Context.MODE_PRIVATE)
                    sharedPrefs.edit().putString("decoy_passcode", settingsDecoyPasscode).apply()
                    viewModel.updateChannelSettings(
                        settingsPartnerName,
                        settingsPartnerAvatar,
                        settingsSecretKey,
                        settingsOwnAlias,
                        settingsIsAvatarRotating,
                        settingsPartnerCustomAvatarUri
                    )
                },
                onClose = { viewModel.toggleSettings() },
                onClearRegisters = { viewModel.clearRegisters() }
            )
        }

        if (showDeleteChatDialog) {
            DeleteChatConfirmDialog(
                onConfirm = {
                    viewModel.clearRegisters()
                    showDeleteChatDialog = false
                },
                onDismiss = {
                    showDeleteChatDialog = false
                }
            )
        }

        if (showAddChannelDialog) {
            AddChannelDialog(
                onDismiss = { showAddChannelDialog = false },
                onConfirm = { name, key, avatar ->
                    viewModel.addNewChannel(name, key, avatar)
                    showAddChannelDialog = false
                }
            )
        }
    }
}

/**
 * Message Bubble representing encrypted texts, audio bursts, photo previews, or video covers.
 */
@Composable
fun SecureMessageBubble(
    message: SecureMessage,
    isDecrypted: Boolean,
    sharedSecret: String,
    playingAudioId: Int?,
    playbackProgress: Float,
    onPlayAudio: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldEnd: () -> Unit,
    onTapMedia: () -> Unit,
    onSaveMedia: () -> Unit,
    avatarIndex: Int = 0,
    isAvatarRotating: Boolean = true,
    customAvatarUri: String? = null
) {
    val isMe = message.sender == "ME"
    val bubbleBg = if (message.type == "STICKER") Color.Transparent else if (isMe) CyberGreenDim.copy(alpha = 0.55f) else CyberCard
    val borderStroke = if (message.type == "STICKER") Color.Transparent else if (isMe) CyberGreen.copy(alpha = 0.3f) else CyberBorder

    val timeString = remember(message.timestamp) {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        sdf.format(Date(message.timestamp))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
    ) {
        if (!isMe) {
            PartnerAvatar(
                index = avatarIndex,
                size = 36.dp,
                modifier = Modifier.padding(end = 8.dp),
                isAvatarRotating = isAvatarRotating,
                customAvatarUri = customAvatarUri
            )
        }

        Column(
            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            // Header sender alias
            Text(
                text = if (isMe) "YOU" else "SPECTRE",
                color = OnCyberSubText,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 2.dp)
            )

            // Message Bubble Card
            Surface(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 12.dp,
                            topEnd = 12.dp,
                            bottomStart = if (isMe) 12.dp else 2.dp,
                            bottomEnd = if (isMe) 2.dp else 12.dp
                        )
                    )
                    .border(
                        1.dp,
                        borderStroke,
                        RoundedCornerShape(
                            topStart = 12.dp,
                            topEnd = 12.dp,
                            bottomStart = if (isMe) 12.dp else 2.dp,
                            bottomEnd = if (isMe) 2.dp else 12.dp
                        )
                    ),
                color = bubbleBg
            ) {
                Column(modifier = Modifier.padding(if (message.type == "STICKER") 0.dp else 12.dp)) {
                    when (message.type) {
                        "STICKER" -> {
                            Box(
                                modifier = Modifier
                                    .sizeIn(maxWidth = 150.dp, maxHeight = 150.dp)
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = message.mediaUri,
                                    contentDescription = "Tactical Sticker",
                                    modifier = Modifier
                                        .sizeIn(maxWidth = 140.dp, maxHeight = 140.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                        }

                        "TEXT" -> {
                            val plainText = remember(message.ciphertext, sharedSecret) {
                                CryptoManager.decrypt(message.ciphertext, sharedSecret)
                            }
                            MatrixDecryptingText(
                                text = plainText,
                                isDecrypted = isDecrypted,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        "AUDIO" -> {
                            // WALKIE TALKIE EPHEMERAL SOUND BURST
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onLongPress = { onHoldStart() },
                                            onPress = {
                                                tryAwaitRelease()
                                                onHoldEnd()
                                            }
                                        )
                                    }
                            ) {
                                val isPlaying = playingAudioId == message.id
                                IconButton(
                                    onClick = onPlayAudio,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(CyberGreenDim, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play voice burst",
                                        tint = CyberGreen
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "HOLD TO HEAR AUDIO",
                                        color = CyberGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    // Audio waveform simulator
                                    LinearProgressIndicator(
                                        progress = if (isPlaying) playbackProgress else 0f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = CyberCyan,
                                        trackColor = CyberBorder
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${message.durationSeconds}s",
                                    color = OnCyberSubText,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        "PHOTO" -> {
                            if (message.isEphemeral) {
                                // SNAPCHAT-STYLE PREVIEW COVER WITH LOCK
                                Box(
                                    modifier = Modifier
                                        .size(width = 160.dp, height = 120.dp)
                                        .background(CyberBlack, RoundedCornerShape(8.dp))
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onLongPress = { onHoldStart() },
                                                onPress = {
                                                    tryAwaitRelease()
                                                    onHoldEnd()
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.LockOpen,
                                            contentDescription = null,
                                            tint = CyberAmber,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "HOLD TO VIEW PHOTO",
                                            color = CyberAmber,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "DESTROY ON RELEASE",
                                            color = OnCyberSubText,
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            } else {
                                // Persistent preview with photo icon and gridlines
                                Box(
                                    modifier = Modifier
                                        .size(width = 180.dp, height = 130.dp)
                                        .background(CyberBlack, RoundedCornerShape(8.dp))
                                        .border(1.dp, CyberGreen.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .clickable { onTapMedia() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Custom high-tech gridlines
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val strokeWidth = 1f
                                        val color = CyberGreen.copy(alpha = 0.15f)
                                        drawLine(color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth)
                                        drawLine(color, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), strokeWidth)
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Image,
                                            contentDescription = null,
                                            tint = CyberGreen,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "BEVEILIGDE FOTO",
                                            color = CyberGreen,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "TIK OM TE OPENEN",
                                            color = OnCyberSubText,
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }

                                    // Direct Save to Device button
                                    IconButton(
                                        onClick = { onSaveMedia() },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(28.dp)
                                            .background(CyberBlack.copy(alpha = 0.8f), CircleShape)
                                            .border(0.5.dp, CyberGreen.copy(alpha = 0.5f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Save,
                                            contentDescription = "Save to Device",
                                            tint = CyberGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        "VIDEO" -> {
                            if (message.isEphemeral) {
                                // VIDEO VIEW ONCE
                                Box(
                                    modifier = Modifier
                                        .size(width = 160.dp, height = 120.dp)
                                        .background(CyberBlack, RoundedCornerShape(8.dp))
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onLongPress = { onHoldStart() },
                                                onPress = {
                                                    tryAwaitRelease()
                                                    onHoldEnd()
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = Icons.Default.Videocam,
                                            contentDescription = null,
                                            tint = CyberCyan,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "HOLD TO VIEW VIDEO",
                                            color = CyberCyan,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "${message.durationSeconds}S BURST • VIEW ONCE",
                                            color = OnCyberSubText,
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            } else {
                                // Persistent video preview card
                                Box(
                                    modifier = Modifier
                                        .size(width = 180.dp, height = 130.dp)
                                        .background(CyberBlack, RoundedCornerShape(8.dp))
                                        .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                        .clickable { onTapMedia() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    // High-tech circular sonar radar waves background
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawCircle(
                                            color = CyberCyan.copy(alpha = 0.1f),
                                            radius = size.minDimension / 3f,
                                            style = Stroke(width = 1f)
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircleFilled,
                                            contentDescription = null,
                                            tint = CyberCyan,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "BEVEILIGDE VIDEO",
                                            color = CyberCyan,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "TIK OM AF TE SPELEN",
                                            color = OnCyberSubText,
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }

                                    // Direct Save to Device button
                                    IconButton(
                                        onClick = { onSaveMedia() },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(28.dp)
                                            .background(CyberBlack.copy(alpha = 0.8f), CircleShape)
                                            .border(0.5.dp, CyberCyan.copy(alpha = 0.5f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Save,
                                            contentDescription = "Save to Device",
                                            tint = CyberCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Metadata footer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (message.isEphemeral) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Self destruct active",
                                tint = CyberAmber,
                                modifier = Modifier
                                    .size(10.dp)
                                    .padding(end = 2.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Encrypted",
                                tint = CyberGreen,
                                modifier = Modifier
                                    .size(10.dp)
                                    .padding(end = 2.dp)
                            )
                        }
                        Text(
                            text = timeString,
                            fontSize = 8.sp,
                            color = OnCyberSubText,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

/**
 * WhatsApp-styled message input bar with auto-wrapping text layout, quick triggers, and inline voice note status.
 */
@Composable
fun SecureMessageInputBar(
    onSendText: (String) -> Unit,
    onCameraClick: () -> Unit,
    onAttachmentClick: () -> Unit,
    isRecording: Boolean,
    recordingSeconds: Int,
    audioAmplitude: Float,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    importedStickerPacks: List<Pair<String, List<File>>> = emptyList(),
    onImportWastickers: (Uri) -> Unit = {},
    onClearStickers: () -> Unit = {},
    onSendSticker: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var textState by remember { mutableStateOf(TextFieldValue("")) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    val customEmojis = remember { mutableStateListOf<String>() }
    var customEmojiInput by remember { mutableStateOf("") }

    val importWastickersLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onImportWastickers(uri)
        }
    }

    val defaultTacticalEmojis = remember {
        listOf(
            "🔒", "🔑", "🛡️", "📡", "🛰️", "🚨", "💣", "🔋", "📟", "💻", "🧠", "☣️", "☢️", "🎯", "🛸", "🤖", "👾", "⚡", "💥", "🕶️", "🕵️", "💬"
        )
    }
    val defaultChatEmojis = remember {
        listOf(
            "😀", "😂", "😎", "🤔", "👍", "🔥", "🎉", "💯", "👀", "❤️", "✨", "🚀", "💀", "💩", "🤡", "👽", "👋", "👏", "🙌", "🙏", "💪", "💵"
        )
    }
    val defaultDirtyEmojis = remember {
        listOf(
            "🍆", "🍑", "🍒", "🍌", "💦", "👅", "😈", "💋", "🥵", "🤤", "😏", "🤫", "🌶️", "🛌", "🔞", "⛓️", "🍾", "🍓", "🍩", "🍯", "🦪", "🍷", "🐾"
        )
    }

    fun appendEmoji(emoji: String) {
        val currentText = textState.text
        val cursorPosition = textState.selection.start
        val newText = StringBuilder(currentText).insert(cursorPosition, emoji).toString()
        textState = TextFieldValue(
            text = newText,
            selection = androidx.compose.ui.text.TextRange(cursorPosition + emoji.length)
        )
    }

    // Pulsing animation for active recording
    val infiniteTransition = rememberInfiniteTransition(label = "recording_indicator")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Surface(
        color = CyberBlack,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (showEmojiPicker) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .background(CyberCard)
                        .border(1.dp, CyberGreen.copy(alpha = 0.3f))
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp)
                ) {
                    // Header with title and close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SYSTEM EMOJI & ICON DECK",
                            color = OnCyberText,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        IconButton(
                            onClick = { showEmojiPicker = false },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Sluit deck",
                                tint = OnCyberSubText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    
                    // Category 1: Tactical
                    Text(
                        text = "TACTICAL",
                        color = CyberCyan,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(defaultTacticalEmojis) { emoji ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(CyberBlack, RoundedCornerShape(4.dp))
                                    .clickable { appendEmoji(emoji) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 20.sp)
                            }
                        }
                    }
                    
                    // Category 2: General Chat
                    Text(
                        text = "STANDARD CHAT",
                        color = OnCyberSubText,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(defaultChatEmojis) { emoji ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(CyberBlack, RoundedCornerShape(4.dp))
                                    .clickable { appendEmoji(emoji) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 20.sp)
                            }
                        }
                    }

                    // Category: Dirty & Flirty
                    Text(
                        text = "DIRTY & FLIRTY",
                        color = Color(0xFFFF2D55),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(defaultDirtyEmojis) { emoji ->
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(CyberBlack, RoundedCornerShape(4.dp))
                                    .clickable { appendEmoji(emoji) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = emoji, fontSize = 20.sp)
                            }
                        }
                    }

                    // Category 3: Custom Added Emojis
                    Text(
                        text = "CUSTOM DECK (EIGEN EMOJIS)",
                        color = CyberGreen,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    
                    if (customEmojis.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(customEmojis) { emoji ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(CyberBlack, RoundedCornerShape(4.dp))
                                        .clickable { appendEmoji(emoji) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = emoji, fontSize = 20.sp)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Geen eigen emojis toegevoegd. Voeg er hieronder een toe!",
                            color = OnCyberSubText.copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))

                    // Input form to add custom emoji
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = customEmojiInput,
                            onValueChange = { customEmojiInput = it },
                            modifier = Modifier
                                .weight(1f)
                                .background(CyberBlack, RoundedCornerShape(4.dp))
                                .border(1.dp, CyberGreen.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            textStyle = TextStyle(
                                color = OnCyberText,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            cursorBrush = SolidColor(CyberGreen),
                            decorationBox = { innerTextField ->
                                if (customEmojiInput.isEmpty()) {
                                    Text(
                                        text = "Plak emoji of type hier...",
                                        color = OnCyberSubText.copy(alpha = 0.6f),
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                innerTextField()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (customEmojiInput.isNotBlank()) {
                                    customEmojis.add(customEmojiInput.trim())
                                    customEmojiInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberGreen,
                                contentColor = CyberBlack
                            ),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                "VOEG TOE",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Category: Custom Stickers (.wastickers)
                    Text(
                        text = "CUSTOM STICKER DECKS (.WASTICKERS)",
                        color = CyberCyan,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    if (importedStickerPacks.isNotEmpty()) {
                        importedStickerPacks.forEach { (packName, files) ->
                            Text(
                                text = packName,
                                color = OnCyberSubText,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(files) { file ->
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .background(CyberBlack, RoundedCornerShape(4.dp))
                                            .border(1.dp, CyberBorder.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                            .clickable {
                                                onSendSticker(file.absolutePath)
                                                showEmojiPicker = false
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = file,
                                            contentDescription = "Sticker image",
                                            modifier = Modifier.size(44.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Geen stickerdecks geïmporteerd. Importeer een .wastickers bestand om direct cyber stickers te verzenden!",
                            color = OnCyberSubText.copy(alpha = 0.6f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                importWastickersLauncher.launch("*/*")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberCyan,
                                contentColor = CyberBlack
                            ),
                            shape = RoundedCornerShape(4.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(32.dp).weight(1f)
                        ) {
                            Text(
                                "IMPORT .WASTICKERS",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (importedStickerPacks.isNotEmpty()) {
                            Button(
                                onClick = {
                                    onClearStickers()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFF2D55).copy(alpha = 0.8f),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(
                                    "WIPE DECKS",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 12.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
            if (isRecording) {
                // Recording state layout (WhatsApp style)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .background(CyberCard, RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Red pulsing recording dot
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color.Red.copy(alpha = alphaAnim))
                    )
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    // Timer
                    val tenths = recordingSeconds % 10
                    val secs = recordingSeconds / 10
                    Text(
                        text = String.format("%d:%02d", secs / 60, secs % 60),
                        color = OnCyberText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    // Mini dynamic soundwave visualizer
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barCount = 12
                            val barWidth = 3.dp.toPx()
                            val spacing = 2.dp.toPx()
                            val centerY = size.height / 2
                            val totalWidth = barCount * barWidth + (barCount - 1) * spacing
                            val startX = (size.width - totalWidth) / 2
                            
                            for (i in 0 until barCount) {
                                val factor = sin((i.toFloat() / barCount) * Math.PI).toFloat()
                                val height = (10.dp.toPx() + audioAmplitude * 20.dp.toPx()) * factor
                                val x = startX + i * (barWidth + spacing)
                                drawRoundRect(
                                    color = CyberCyan,
                                    topLeft = Offset(x, centerY - height / 2),
                                    size = Size(barWidth, height),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    // Cancel action
                    Text(
                        text = "Annuleren",
                        color = Color.Red,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { onCancelRecording() }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            } else {
                // Default typing state layout (WhatsApp style)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .background(CyberCard, RoundedCornerShape(24.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Emoji smiley button
                    IconButton(
                        onClick = { showEmojiPicker = !showEmojiPicker },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SentimentSatisfied,
                            contentDescription = "Emojis",
                            tint = OnCyberSubText
                        )
                    }
                    
                    // Multi-line basic text field with soft wrapping
                    BasicTextField(
                        value = textState,
                        onValueChange = { textState = it },
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("secure_message_input_text"),
                        textStyle = TextStyle(
                            color = OnCyberText,
                            fontSize = 16.sp,
                            fontFamily = FontFamily.SansSerif
                        ),
                        cursorBrush = SolidColor(CyberCyan),
                        decorationBox = { innerTextField ->
                            if (textState.text.isEmpty()) {
                                Text(
                                    text = "Bericht",
                                    color = OnCyberSubText,
                                    fontSize = 16.sp,
                                    fontFamily = FontFamily.SansSerif
                                )
                            }
                            innerTextField()
                        }
                    )
                    
                    // Attachment paperclip button
                    IconButton(
                        onClick = onAttachmentClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Bijlage",
                            tint = OnCyberSubText
                        )
                    }
                    
                    // Camera button
                    IconButton(
                        onClick = onCameraClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Camera",
                            tint = OnCyberSubText
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.width(6.dp))
            
            // Circular action button (Mic when text empty, Send when text exists)
            val hasText = textState.text.isNotBlank()
            
            IconButton(
                onClick = {
                    if (isRecording) {
                        onStopRecording()
                    } else if (hasText) {
                        onSendText(textState.text)
                        textState = TextFieldValue("")
                    } else {
                        onStartRecording()
                    }
                },
                modifier = Modifier
                    .background(CyberGreen, CircleShape)
                    .size(48.dp)
                    .testTag("send_or_voice_button")
            ) {
                Icon(
                    imageVector = if (hasText) Icons.AutoMirrored.Filled.Send else Icons.Default.Mic,
                    contentDescription = if (hasText) "Verstuur" else "Spraakbericht",
                    tint = CyberBlack,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
}

/**
 * Procedural spy photo preview drawing to demonstrate decrypted image feeds.
 */
@Composable
fun DecryptedTacticalPhotoView(
    modifier: Modifier = Modifier,
    isPhoto: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "decrypted_hud_pulse")
    
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val scanProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_y"
    )

    Box(
        modifier = modifier
            .background(Color.Black)
            .border(1.5.dp, if (isPhoto) CyberGreen else CyberCyan, RoundedCornerShape(8.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val center = Offset(width / 2f, height / 2f)

            // 1. Gridlines
            val gridColor = if (isPhoto) CyberGreen.copy(alpha = 0.12f) else CyberCyan.copy(alpha = 0.12f)
            val numCols = 8
            val numRows = 6
            for (i in 1 until numCols) {
                val x = (width / numCols) * i
                drawLine(gridColor, Offset(x, 0f), Offset(x, height), 1f)
            }
            for (i in 1 until numRows) {
                val y = (height / numRows) * i
                drawLine(gridColor, Offset(0f, y), Offset(width, y), 1f)
            }

            // 2. Scope Target rings
            val scopeColor = if (isPhoto) CyberGreen.copy(alpha = 0.25f) else CyberCyan.copy(alpha = 0.25f)
            drawCircle(scopeColor, radius = 80f, style = Stroke(width = 1.5f))
            drawCircle(scopeColor, radius = 180f, style = Stroke(width = 1f))
            drawCircle(scopeColor, radius = 300f, style = Stroke(width = 0.5f))

            // Crosshair markers
            val crossLength = 30f
            val crossColor = if (isPhoto) CyberGreen else CyberCyan
            drawLine(crossColor, Offset(center.x - 100f, center.y), Offset(center.x - 100f + crossLength, center.y), 2f)
            drawLine(crossColor, Offset(center.x + 100f, center.y), Offset(center.x + 100f - crossLength, center.y), 2f)
            drawLine(crossColor, Offset(center.x, center.y - 100f), Offset(center.x, center.y - 100f + crossLength), 2f)
            drawLine(crossColor, Offset(center.x, center.y + 100f), Offset(center.x, center.y + 100f - crossLength), 2f)

            // 3. Jet Drone Wireframe Path
            val wireframeColor = (if (isPhoto) CyberGreen else CyberCyan).copy(alpha = pulseAlpha)
            val wireframePath = Path().apply {
                moveTo(center.x, center.y - 70f)
                lineTo(center.x + 20f, center.y - 25f)
                lineTo(center.x + 95f, center.y + 35f)
                lineTo(center.x + 30f, center.y + 25f)
                lineTo(center.x + 35f, center.y + 60f)
                lineTo(center.x, center.y + 45f)
                lineTo(center.x - 35f, center.y + 60f)
                lineTo(center.x - 30f, center.y + 25f)
                lineTo(center.x - 95f, center.y + 35f)
                lineTo(center.x - 20f, center.y - 25f)
                close()
            }
            drawPath(
                path = wireframePath,
                color = wireframeColor,
                style = Stroke(
                    width = 2.5f,
                    pathEffect = PathEffect.cornerPathEffect(10f)
                )
            )

            drawLine(wireframeColor, Offset(center.x, center.y - 70f), Offset(center.x, center.y + 45f), 1f)
            drawLine(wireframeColor, Offset(center.x - 20f, center.y - 25f), Offset(center.x + 20f, center.y - 25f), 1f)
            drawLine(wireframeColor, Offset(center.x - 30f, center.y + 25f), Offset(center.x + 30f, center.y + 25f), 1.5f)

            // 4. Heatspots
            if (isPhoto) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberAmber.copy(alpha = 0.8f * pulseAlpha), Color.Transparent),
                        center = Offset(center.x, center.y + 50f),
                        radius = 40f
                    ),
                    radius = 40f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberAmber.copy(alpha = 0.5f * pulseAlpha), Color.Transparent),
                        center = Offset(center.x - 65f, center.y + 15f),
                        radius = 30f
                    ),
                    radius = 30f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberAmber.copy(alpha = 0.5f * pulseAlpha), Color.Transparent),
                        center = Offset(center.x + 65f, center.y + 15f),
                        radius = 30f
                    ),
                    radius = 30f
                )
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberCyan.copy(alpha = 0.7f), Color.Transparent),
                        center = center,
                        radius = 80f
                    ),
                    radius = 80f
                )
            }

            // 5. Target indicators
            val bracketSize = 20f
            val bColor = if (isPhoto) CyberAmber else CyberGreen
            val target1 = Offset(center.x - 65f, center.y + 10f)
            drawCircle(bColor.copy(alpha = pulseAlpha), radius = 8f, center = target1, style = Stroke(width = 1f))
            drawLine(bColor, Offset(target1.x - bracketSize, target1.y - bracketSize), Offset(target1.x - bracketSize + 8f, target1.y - bracketSize), 2f)
            drawLine(bColor, Offset(target1.x - bracketSize, target1.y - bracketSize), Offset(target1.x - bracketSize, target1.y - bracketSize + 8f), 2f)
            drawLine(bColor, Offset(target1.x + bracketSize, target1.y + bracketSize), Offset(target1.x + bracketSize - 8f, target1.y + bracketSize), 2f)
            drawLine(bColor, Offset(target1.x + bracketSize, target1.y + bracketSize), Offset(target1.x + bracketSize, target1.y + bracketSize - 8f), 2f)

            // 6. Laser scanline
            val scanY = height * scanProgress
            drawLine(
                color = (if (isPhoto) CyberGreen else CyberCyan).copy(alpha = 0.8f),
                start = Offset(0f, scanY),
                end = Offset(width, scanY),
                strokeWidth = 2f
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        (if (isPhoto) CyberGreen else CyberCyan).copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    startY = scanY - 15f,
                    endY = scanY + 15f
                ),
                topLeft = Offset(0f, scanY - 15f),
                size = Size(width, 30f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "TARGET [RECON-DRONE-08]",
                    color = if (isPhoto) CyberGreen else CyberCyan,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "INFRARED SENSOR ON",
                    color = CyberAmber,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("LAT: 52° 22' 12\" N", color = OnCyberSubText, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text("LON: 04° 53' 43\" E", color = OnCyberSubText, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                    Text("ALT: 12,450 M", color = OnCyberSubText, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("LOCK: COMPLETED", color = CyberGreen, fontSize = 8.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Text("DECRYPT: 100% OK", color = OnCyberSubText, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "WAVELENGTH: 14.5 µm",
                    color = OnCyberSubText,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "AMSTERDAM TACTICAL REGISTER",
                    color = if (isPhoto) CyberGreen else CyberCyan,
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Overlay when viewing persistent media. Displays coordinate telemetry and options to SAVE to gallery or close.
 */
@Composable
fun PersistentMediaViewOverlay(
    message: SecureMessage,
    onClose: () -> Unit,
    onSave: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "pulse_radar_persistent")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_persistent"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center
    ) {
        // High-tech vector layout backgrounds
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val center = Offset(width / 2f, height / 2f)

            // Draw clean background crosshair lines
            val linePaintColor = CyberBorder.copy(alpha = 0.3f)
            drawLine(linePaintColor, Offset(40f, center.y), Offset(width - 40f, center.y), 1.5f)
            drawLine(linePaintColor, Offset(center.x, 100f), Offset(center.x, height - 100f), 1.5f)

            if (message.type == "PHOTO") {
                // Photo holographic grids
                drawCircle(CyberGreen.copy(alpha = 0.2f), radius = 300f, style = Stroke(width = 2f))
                drawCircle(CyberGreen.copy(alpha = 0.1f), radius = 500f, style = Stroke(width = 1f))
                
                // Active sweeping scanner line
                drawLine(
                    color = CyberGreen.copy(alpha = 0.7f),
                    start = center,
                    end = Offset(
                        x = center.x + 300f * sin(sweepAngle * Math.PI.toFloat() / 180f),
                        y = center.y - 300f * kotlin.math.cos(sweepAngle * Math.PI.toFloat() / 180f)
                    ),
                    strokeWidth = 2.5f
                )

                // Render targets
                drawCircle(CyberGreen, radius = 6f, center = Offset(center.x - 150f, center.y - 120f))
                drawCircle(CyberAmber, radius = 8f, center = Offset(center.x + 180f, center.y + 140f))
            } else {
                // Video heatmaps
                drawCircle(CyberCyan.copy(alpha = 0.15f), radius = 250f, style = Stroke(width = 2f))
                drawCircle(CyberCyan.copy(alpha = 0.08f), radius = 400f, style = Stroke(width = 1f))

                // Rotating tracking rectangles
                rotate(sweepAngle * 0.5f) {
                    drawRect(
                        color = CyberCyan.copy(alpha = 0.5f),
                        topLeft = Offset(center.x - 120f, center.y - 120f),
                        size = Size(240f, 240f),
                        style = Stroke(width = 1.5f)
                    )
                }
            }
        }

        // Telemetry details header
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(24.dp)
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "PERSISTENT SECURE LINK STREAMING",
                color = CyberGreen,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                letterSpacing = 2.sp
            )
            Text(
                text = "AES-256 HARDWARE CRYPTO ENGINE DECRYPTION: ACTIVE",
                color = OnCyberSubText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                color = CyberCard,
                border = androidx.compose.foundation.BorderStroke(1.dp, CyberBorder),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "URI REFERENCE: ${message.mediaUri ?: "SECURE_STREAM"}",
                        color = CyberCyan,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "TIMESTAMP: ${message.timestamp} ms UTC",
                        color = OnCyberSubText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp
                    )
                    Text(
                        text = "SOURCE LINK STATUS: DECRYPTED LOCAL REPLICA ONLY",
                        color = CyberAmber,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Expanded graphic representation card showing actual decrypted photo preview
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .padding(horizontal = 24.dp)
                .align(Alignment.Center)
                .border(2.dp, if (message.type == "PHOTO") CyberGreen else CyberCyan, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = CyberBlack.copy(alpha = 0.85f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                DecryptedTacticalPhotoView(
                    modifier = Modifier.fillMaxSize(),
                    isPhoto = message.type == "PHOTO"
                )
            }
        }

        // Interactive Action Row at the bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(24.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // Save Button (OPSLAAN)
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(containerColor = CyberGreen),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.Black),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Save Option",
                            tint = Color.Black,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "OPSLAAN",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Close Button (SLUITEN)
                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    border = androidx.compose.foundation.BorderStroke(2.dp, CyberBorder),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "SLUITEN",
                        color = OnCyberText,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

/**
 * Overlay when viewing photo/video once. Shows visual wireframes and a countdown ring.
 */
@Composable
fun EphemeralMediaViewOverlay(
    message: SecureMessage,
    timeRemaining: Float,
    onRelease: () -> Unit
) {
    val totalTime = message.selfDestructSeconds.toFloat()
    val progress = (timeRemaining / totalTime).coerceIn(0f, 1f)
    
    val transition = rememberInfiniteTransition(label = "pulse_radar")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Render high-tech simulated vector wireframes based on filter
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val center = Offset(width / 2f, height / 2f)

            if (message.type == "PHOTO") {
                // PHOTO PREVIEW: Glowing holographic map of coordinates
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberGreen.copy(alpha = 0.3f), Color.Transparent),
                        center = center,
                        radius = width * 0.5f
                    )
                )
                // Grid coordinates layout
                drawCircle(CyberGreen.copy(alpha = 0.2f), radius = 250f, style = Stroke(width = 2f))
                drawCircle(CyberGreen.copy(alpha = 0.1f), radius = 450f, style = Stroke(width = 1.5f))
                
                // Sweeper line
                drawLine(
                    color = CyberGreen,
                    start = center,
                    end = Offset(center.x + 350f * sin(sweepAngle * Math.PI.toFloat() / 180f), center.y - 350f * kotlin.math.cos(sweepAngle * Math.PI.toFloat() / 180f)),
                    strokeWidth = 3f
                )

                // High tech targets
                drawCircle(CyberAmber, radius = 8f, center = Offset(center.x + 120f, center.y - 100f))
                drawCircle(CyberCyan, radius = 6f, center = Offset(center.x - 180f, center.y + 150f))
            } else if (message.type == "VIDEO") {
                // VIDEO PREVIEW: Glowing security sweep with heatmaps
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(CyberCyan.copy(alpha = 0.25f), Color(0xFF304FFE).copy(alpha = 0.1f), Color.Transparent),
                        center = center,
                        radius = width * 0.6f
                    )
                )
                // Crosshair HUD scanline moving down
                val scanY = center.y + 300f * sin(sweepAngle * Math.PI.toFloat() / 180f)
                drawLine(
                    color = CyberCyan.copy(alpha = 0.8f),
                    start = Offset(0f, scanY),
                    end = Offset(width, scanY),
                    strokeWidth = 2.5f
                )
                // Rotating tracking square
                val squareSize = 180f
                rotate(sweepAngle * 0.4f) {
                    drawRect(
                        color = CyberCyan,
                        topLeft = Offset(center.x - squareSize/2, center.y - squareSize/2),
                        size = Size(squareSize, squareSize),
                        style = Stroke(width = 2f)
                    )
                }
            }
        }

        // Live decrypted tactical photo preview overlay
        DecryptedTacticalPhotoView(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(340.dp)
                .align(Alignment.Center),
            isPhoto = message.type == "PHOTO"
        )

        // Telemetry warning overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(24.dp)
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "EPHEMERAL TRANSMISSION ENCRYPTED",
                color = CyberGreen,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                letterSpacing = 2.sp
            )
            Text(
                text = "RELEASE SCREEN IMMEDIATELY TO WIPE REGISTER",
                color = OnCyberSubText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp
            )
            if (message.mediaUri != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val isUploaded = !message.mediaUri.contains("simulated")
                Text(
                    text = if (isUploaded) "SOURCE FILE: ...${message.mediaUri.takeLast(28)}" else "SOURCE: LIVE VIEWFINDER FEED",
                    color = CyberCyan,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Circular countdown progress indicator
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(80.dp)) {
                // Background Track
                drawCircle(
                    color = Color.White.copy(alpha = 0.15f),
                    radius = size.minDimension / 2f - 4f,
                    style = Stroke(width = 6f)
                )
                // Active countdown arc
                drawArc(
                    color = if (progress < 0.3f) Color.Red else CyberAmber,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    size = Size(size.width - 8f, size.height - 8f),
                    topLeft = Offset(4f, 4f),
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }
            Text(
                text = String.format("%.1f", timeRemaining),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

/**
 * Sliding Settings panel to configure 1-on-1 peer security details, names, keys, or clear log registers.
 */
@Composable
fun TacticalSettingsSheet(
    partnerName: String,
    onPartnerNameChange: (String) -> Unit,
    partnerAvatar: Int,
    onPartnerAvatarChange: (Int) -> Unit,
    secretKey: String,
    onSecretKeyChange: (String) -> Unit,
    ownAlias: String,
    onOwnAliasChange: (String) -> Unit,
    decoyPasscode: String,
    onDecoyPasscodeChange: (String) -> Unit,
    isAvatarRotating: Boolean,
    onIsAvatarRotatingChange: (Boolean) -> Unit,
    partnerCustomAvatarUri: String?,
    onPartnerCustomAvatarUriChange: (String?) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    onClearRegisters: () -> Unit
) {
    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onPartnerCustomAvatarUriChange(uri.toString())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable { onClose() }, // Tap outside to dismiss
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .clickable(enabled = false) {} // Prevent click-through closing
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            color = CyberSlate,
            border = androidx.compose.foundation.BorderStroke(2.dp, CyberBorder)
        ) {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = CyberGreen,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CHANNEL PARING CONFIG",
                            color = OnCyberText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Settings",
                            tint = OnCyberText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Partner Name Input
                Text(
                    text = "PARTNER ALIAS",
                    color = OnCyberSubText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextField(
                    value = partnerName,
                    onValueChange = onPartnerNameChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_partner_name_input"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = CyberCard,
                        unfocusedContainerColor = CyberCard,
                        focusedTextColor = OnCyberText,
                        unfocusedTextColor = OnCyberText,
                        focusedIndicatorColor = CyberGreen
                    ),
                    shape = RoundedCornerShape(8.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Own Alias Input
                Text(
                    text = "YOUR ALIAS (SELF)",
                    color = OnCyberSubText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextField(
                    value = ownAlias,
                    onValueChange = onOwnAliasChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_own_alias_input"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = CyberCard,
                        unfocusedContainerColor = CyberCard,
                        focusedTextColor = OnCyberText,
                        unfocusedTextColor = OnCyberText,
                        focusedIndicatorColor = CyberGreen
                    ),
                    shape = RoundedCornerShape(8.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Calculator Decoy Passcode Input
                Text(
                    text = "REKENMACHINE DECOY CODE",
                    color = OnCyberSubText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextField(
                    value = decoyPasscode,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 8) {
                            onDecoyPasscodeChange(input)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_decoy_passcode_input"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = CyberCard,
                        unfocusedContainerColor = CyberCard,
                        focusedTextColor = OnCyberText,
                        unfocusedTextColor = OnCyberText,
                        focusedIndicatorColor = CyberGreen
                    ),
                    shape = RoundedCornerShape(8.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "bvb. 1234",
                            color = OnCyberSubText.copy(alpha = 0.5f),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Custom AES-256 Key Setup
                Text(
                    text = "SHARED SECRET 256-BIT HEX KEY",
                    color = OnCyberSubText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = secretKey,
                        onValueChange = onSecretKeyChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_secret_key_input"),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = CyberCard,
                            unfocusedContainerColor = CyberCard,
                            focusedTextColor = OnCyberText,
                            unfocusedTextColor = OnCyberText,
                            focusedIndicatorColor = CyberGreen
                        ),
                        shape = RoundedCornerShape(8.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Regenerate key
                    IconButton(
                        onClick = {
                            val hexChars = "0123456789ABCDEF"
                            val sb = StringBuilder()
                            for (i in 0 until 64) {
                                sb.append(hexChars[Random.nextInt(hexChars.length)])
                            }
                            onSecretKeyChange(sb.toString())
                        },
                        modifier = Modifier
                            .background(CyberCard, RoundedCornerShape(8.dp))
                            .size(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Regenerate Keys",
                            tint = CyberGreen
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Avatar Grid Selector
                Text(
                    text = "TARGET HUD RADAR STYLE",
                    color = OnCyberSubText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (i in 0..3) {
                        val isSelected = partnerAvatar == i
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) CyberGreen else CyberBorder,
                                    shape = CircleShape
                                )
                                .clickable { onPartnerAvatarChange(i) },
                            contentAlignment = Alignment.Center
                        ) {
                            PartnerAvatar(
                                index = i,
                                size = 48.dp,
                                isActive = true,
                                isAvatarRotating = isAvatarRotating
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Toggle for animation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ANIMATE TARGET AVATAR",
                            color = OnCyberText,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Toggle rotating animations for programmatic icons",
                            color = OnCyberSubText,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Switch(
                        checked = isAvatarRotating,
                        onCheckedChange = onIsAvatarRotatingChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberGreen,
                            checkedTrackColor = CyberGreen.copy(alpha = 0.4f),
                            uncheckedThumbColor = OnCyberSubText,
                            uncheckedTrackColor = CyberCard
                        )
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Custom Avatar Picker
                Text(
                    text = "CUSTOM PROFILE AVATAR IMAGE",
                    color = OnCyberSubText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .border(1.5.dp, CyberGreen, CircleShape)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        PartnerAvatar(
                            index = partnerAvatar,
                            size = 48.dp,
                            isActive = true,
                            isAvatarRotating = isAvatarRotating,
                            customAvatarUri = partnerCustomAvatarUri
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Button(
                        onClick = { imageLauncher.launch("image/*") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberGreen,
                            contentColor = CyberBlack
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("SELECT IMAGE", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    if (partnerCustomAvatarUri != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onPartnerCustomAvatarUriChange(null) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.Red
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.Red),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("RESET", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Action row: Save and Wipe
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Save
                    Button(
                        onClick = onSave,
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("settings_save_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberGreen)
                    ) {
                        Text(
                            "SAVE CONFIG",
                            color = Color.Black,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Wipe database
                    Button(
                        onClick = onClearRegisters,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_wipe_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.2f))
                    ) {
                        Text(
                            "WIPE CHAT",
                            color = Color.Red,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}


/**
 * Dialog confirmation modal for deleting chat messages from local storage.
 */
@Composable
fun DeleteChatConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .zIndex(100f)
            .clickable(enabled = false) {}, // Block clicks behind
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .border(2.dp, Color.Red, RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = CyberCard),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = Color.Red,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "GEVAAR: VERWIJDER CHAT",
                    color = Color.Red,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Weet u zeker dat u alle berichten uit de lokale opslag wilt wissen? Dit kan niet ongedaan worden gemaakt.",
                    color = OnCyberText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, CyberBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "ANNULEREN",
                            color = OnCyberText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "WISSEN",
                            color = Color.White,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TacticalDrawerContent(
    allChannels: List<SecureChannel>,
    activeChannelId: Int,
    onChannelSelected: (Int) -> Unit,
    onAddNewChannelClick: () -> Unit,
    onDeleteChannel: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(16.dp)
    ) {
        // Drawer Header
        Text(
            text = "TAC-COM REGISTRY",
            color = CyberCyan,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 2.sp,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CyberBorder))
        Spacer(modifier = Modifier.height(16.dp))

        // Chats List
        Text(
            text = "ACTIEVE KANALEN",
            color = OnCyberSubText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(allChannels) { chan ->
                val isSelected = chan.id == activeChannelId
                val itemBg = if (isSelected) CyberGreenDim.copy(alpha = 0.25f) else CyberCard
                val borderColor = if (isSelected) CyberGreen else CyberBorder

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(itemBg)
                        .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                        .clickable { onChannelSelected(chan.id) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PartnerAvatar(
                        index = chan.partnerAvatarIndex,
                        size = 32.dp,
                        isAvatarRotating = chan.isAvatarRotating,
                        customAvatarUri = chan.partnerCustomAvatarUri
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chan.partnerName,
                            color = OnCyberText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "KEY: ${chan.sharedSecretKey.take(8)}...",
                            color = OnCyberSubText,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    if (allChannels.size > 1) {
                        IconButton(
                            onClick = { onDeleteChannel(chan.id) },
                            modifier = Modifier.size(24.dp).testTag("delete_channel_${chan.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Verwijder verbinding",
                                tint = Color.Red.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CyberBorder))
        Spacer(modifier = Modifier.height(16.dp))

        // Connect New Channel Button
        Button(
            onClick = onAddNewChannelClick,
            colors = ButtonDefaults.buttonColors(containerColor = CyberGreenDim),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, CyberGreen),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("add_channel_button")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = CyberGreen,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "NIEUWE VERBINDING",
                color = OnCyberText,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddChannelDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, key: String, avatar: Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var key by remember {
        val bytes = ByteArray(32)
        java.security.SecureRandom().nextBytes(bytes)
        mutableStateOf(bytes.joinToString("") { "%02X".format(it) })
    }
    var avatarIndex by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
            .zIndex(101f)
            .clickable(enabled = false) {}, // Block clicks behind
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .border(2.dp, CyberBorder, RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = CyberSlate),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "NIEUWE TAC-COM VERBINDING",
                    color = CyberCyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Name Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Partner Naam / Alias", color = OnCyberSubText) },
                    modifier = Modifier.fillMaxWidth().testTag("add_channel_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberGreen,
                        unfocusedBorderColor = CyberBorder,
                        focusedLabelColor = CyberGreen,
                        unfocusedLabelColor = OnCyberSubText,
                        focusedTextColor = OnCyberText,
                        unfocusedTextColor = OnCyberText
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Shared Secret Key Input
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("Shared Secret (Hex Code)", color = OnCyberSubText) },
                    modifier = Modifier.fillMaxWidth().testTag("add_channel_key_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberGreen,
                        unfocusedBorderColor = CyberBorder,
                        focusedLabelColor = CyberGreen,
                        unfocusedLabelColor = OnCyberSubText,
                        focusedTextColor = OnCyberText,
                        unfocusedTextColor = OnCyberText
                    ),
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Avatar Selector
                Text(
                    text = "SELECTEER AVATAR",
                    color = OnCyberSubText,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    (0..5).forEach { index ->
                        val isSelected = avatarIndex == index
                        val border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, CyberGreen) else null
                        Surface(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { avatarIndex = index },
                            border = border,
                            color = Color.Transparent
                        ) {
                            PartnerAvatar(
                                index = index,
                                size = 32.dp,
                                isAvatarRotating = false,
                                customAvatarUri = null
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, CyberBorder),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f).testTag("add_channel_cancel")
                    ) {
                        Text(
                            text = "ANNULEREN",
                            color = OnCyberText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (name.isNotBlank() && key.isNotBlank()) {
                                onConfirm(name, key, avatarIndex)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberGreenDim),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, CyberGreen),
                        shape = RoundedCornerShape(8.dp),
                        enabled = name.isNotBlank() && key.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("add_channel_submit")
                    ) {
                        Text(
                            text = "KOPPELEN",
                            color = OnCyberText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}


