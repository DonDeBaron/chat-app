package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.crypto.CryptoManager
import com.example.data.db.AppDatabase
import com.example.data.model.SecureChannel
import com.example.data.model.SecureMessage
import com.example.data.repository.SecureRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

enum class CameraFilter(val label: String, val description: String) {
    NORMAL("Normal", "Standard clean video channel"),
    NIGHT_VISION("Night Vision", "Military green phosphor overlay"),
    THERMAL("Thermal", "Infrared temperature heatmap"),
    STEALTH_HUD("Stealth HUD", "Target acquisition & telemetry overlay")
}

class WhisperViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: SecureRepository
    
    // Core state streams from repository
    val allMessages: StateFlow<List<SecureMessage>>
    val activeChannel: StateFlow<SecureChannel?>

    // Walkie Talkie recording state
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    private val _audioAmplitude = MutableStateFlow(0f)
    val audioAmplitude: StateFlow<Float> = _audioAmplitude.asStateFlow()

    // Walkie Talkie playback state
    private val _playingAudioId = MutableStateFlow<Int?>(null)
    val playingAudioId: StateFlow<Int?> = _playingAudioId.asStateFlow()

    private val _playbackProgress = MutableStateFlow(0f)
    val playbackProgress: StateFlow<Float> = _playbackProgress.asStateFlow()

    // Simulated Camera State
    private val _isCameraOpen = MutableStateFlow(false)
    val isCameraOpen: StateFlow<Boolean> = _isCameraOpen.asStateFlow()

    private val _activeFilter = MutableStateFlow(CameraFilter.NORMAL)
    val activeFilter: StateFlow<CameraFilter> = _activeFilter.asStateFlow()

    // Decryption Animation States (Message ID -> Decrypted status)
    private val _decryptionStatus = MutableStateFlow<Map<Int, Boolean>>(emptyMap())
    val decryptionStatus: StateFlow<Map<Int, Boolean>> = _decryptionStatus.asStateFlow()

    // Ephemeral Viewing State (Current item being viewed on hold)
    private val _activeViewingMessageId = MutableStateFlow<Int?>(null)
    val activeViewingMessageId: StateFlow<Int?> = _activeViewingMessageId.asStateFlow()

    private val _activeViewingTimeRemaining = MutableStateFlow(0f)
    val activeViewingTimeRemaining: StateFlow<Float> = _activeViewingTimeRemaining.asStateFlow()

    // Save status notification/alert state
    private val _saveStatusMessage = MutableStateFlow<String?>(null)
    val saveStatusMessage: StateFlow<String?> = _saveStatusMessage.asStateFlow()

    // General UI States
    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _isConnecting = MutableStateFlow(false)
    val isConnecting: StateFlow<Boolean> = _isConnecting.asStateFlow()

    private val _importedStickerPacks = MutableStateFlow<List<Pair<String, List<File>>>>(emptyList())
    val importedStickerPacks: StateFlow<List<Pair<String, List<File>>>> = _importedStickerPacks.asStateFlow()

    private var recordingJob: Job? = null
    private var playbackJob: Job? = null
    private var ephemeralJob: Job? = null

    private val _activeChannelId = MutableStateFlow<Int>(1)
    val activeChannelId: StateFlow<Int> = _activeChannelId.asStateFlow()

    val allChannels: StateFlow<List<SecureChannel>>

    init {
        val database = AppDatabase.getDatabase(application)
        repository = SecureRepository(database.messageDao(), database.channelDao())
        
        reloadImportedStickers()
        
        allChannels = repository.allChannels.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        allMessages = _activeChannelId
            .flatMapLatest { channelId -> repository.getMessagesForChannel(channelId) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        activeChannel = _activeChannelId
            .flatMapLatest { channelId -> repository.getChannelById(channelId) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )

        viewModelScope.launch {
            repository.initDefaultChannelIfEmpty()
            
            // Set activeChannelId to first channel if current is invalid
            allChannels.collectLatest { channels ->
                if (channels.isNotEmpty() && _activeChannelId.value !in channels.map { it.id }) {
                    _activeChannelId.value = channels.first().id
                }
            }
        }

        viewModelScope.launch {
            // Monitor messages for the active channel to send welcome message if completely empty
            allMessages.collectLatest { list ->
                if (list.isEmpty()) {
                    sendDefaultWelcomeMessage(_activeChannelId.value)
                } else {
                    // Pre-populate decryption animations for historical messages
                    val currentMap = _decryptionStatus.value.toMutableMap()
                    list.forEach { msg ->
                        if (!currentMap.containsKey(msg.id)) {
                            currentMap[msg.id] = true
                        }
                    }
                    _decryptionStatus.value = currentMap
                }
            }
        }
    }

    private suspend fun sendDefaultWelcomeMessage(channelId: Int) {
        val channel = repository.getChannelSnapshot(channelId) ?: SecureChannel(id = channelId)
        val key = channel.sharedSecretKey

        // Welcome text message
        val welcomeText = "Veilige tactische verbinding tot stand gebracht. Gereed voor overdracht. Stand-by. Over."
        val cipherText = CryptoManager.encrypt(welcomeText, key)
        val welcomeMsg = SecureMessage(
            channelId = channelId,
            type = "TEXT",
            sender = "PARTNER",
            ciphertext = cipherText,
            isEphemeral = false
        )
        val welcomeId = repository.insertMessage(welcomeMsg).toInt()

        // Sample received PHOTO message
        val photoDescriptor = "[SECURE INTEL - LUCHTRECONNAISSANCE]"
        val cipherPhoto = CryptoManager.encrypt(photoDescriptor, key)
        val photoMsg = SecureMessage(
            channelId = channelId,
            type = "PHOTO",
            sender = "PARTNER",
            ciphertext = cipherPhoto,
            mediaUri = "content://simulated/aerial_recon_amsterdam.jpg",
            isEphemeral = false,
            selfDestructSeconds = 0
        )
        val photoId = repository.insertMessage(photoMsg).toInt()

        // Decrypt them on display
        _decryptionStatus.value = _decryptionStatus.value + mapOf(welcomeId to false, photoId to false)
        viewModelScope.launch {
            delay(1200)
            _decryptionStatus.value = _decryptionStatus.value + mapOf(welcomeId to true, photoId to true)
        }
    }

    // --- Action Handlers ---

    fun toggleSettings() {
        _showSettings.value = !_showSettings.value
    }

    fun setCameraOpen(open: Boolean) {
        _isCameraOpen.value = open
    }

    fun setCameraFilter(filter: CameraFilter) {
        _activeFilter.value = filter
    }

    fun updateChannelSettings(
        name: String,
        avatarIndex: Int,
        key: String,
        ownAlias: String,
        isAvatarRotating: Boolean,
        customAvatarUri: String?
    ) {
        viewModelScope.launch {
            _isConnecting.value = true
            delay(1000) // Realistic connection negotiation lag
            repository.updateChannelSettings(
                activeChannelId.value,
                name,
                avatarIndex,
                key,
                ownAlias,
                isAvatarRotating,
                customAvatarUri
            )
            _isConnecting.value = false
            _showSettings.value = false
        }
    }

    fun sendTextMessage(text: String) {
        if (text.isBlank()) return
        
        viewModelScope.launch {
            val currentChanId = activeChannelId.value
            val key = repository.getChannelSnapshot(currentChanId)?.sharedSecretKey ?: ""
            val cipher = CryptoManager.encrypt(text, key)
            
            val message = SecureMessage(
                channelId = currentChanId,
                type = "TEXT",
                sender = "ME",
                ciphertext = cipher,
                isEphemeral = false
            )
            
            val id = repository.insertMessage(message).toInt()
            _decryptionStatus.value = _decryptionStatus.value + (id to true) // Instantly decrypted for me
            
            // Trigger tactical peer response simulation
            triggerPeerResponse(text)
        }
    }

    // --- Walkie Talkie Audio PTT Controls ---

    fun startPTTRecording() {
        recordingJob?.cancel()
        _isRecording.value = true
        _recordingSeconds.value = 0
        
        recordingJob = viewModelScope.launch {
            while (_isRecording.value) {
                delay(100)
                _recordingSeconds.value = _recordingSeconds.value + 1
                // Drive simulated soundwave frequency levels
                _audioAmplitude.value = 0.2f + Random.nextFloat() * 0.8f
            }
        }
    }

    fun stopPTTRecording() {
        if (!_isRecording.value) return
        _isRecording.value = false
        recordingJob?.cancel()
        
        val duration = _recordingSeconds.value / 10 // Convert tenths to seconds
        val finalDuration = if (duration < 1) 1 else duration

        viewModelScope.launch {
            val currentChanId = activeChannelId.value
            val key = repository.getChannelSnapshot(currentChanId)?.sharedSecretKey ?: ""
            // Simulated voice transcription or tactical metadata
            val voiceDescriptor = "[SECURE AUDIO RECORDING - ${finalDuration}S]"
            val cipher = CryptoManager.encrypt(voiceDescriptor, key)

            val audioMsg = SecureMessage(
                channelId = currentChanId,
                type = "AUDIO",
                sender = "ME",
                ciphertext = cipher,
                mediaUri = "simulated_audio_${System.currentTimeMillis()}.amr",
                durationSeconds = finalDuration,
                isEphemeral = true, // Ephemeral self-destruct for audio!
                selfDestructSeconds = 10
            )

            val id = repository.insertMessage(audioMsg).toInt()
            _decryptionStatus.value = _decryptionStatus.value + (id to true)

            // Peer respond
            triggerPeerResponse("AUDIO")
        }
    }

    fun cancelPTTRecording() {
        if (!_isRecording.value) return
        _isRecording.value = false
        recordingJob?.cancel()
        _recordingSeconds.value = 0
        _audioAmplitude.value = 0f
    }

    // Playback controller for received or sent PTT audio bursts
    fun playAudioBurst(messageId: Int, duration: Int) {
        playbackJob?.cancel()
        
        if (_playingAudioId.value == messageId) {
            _playingAudioId.value = null
            _playbackProgress.value = 0f
            return
        }

        _playingAudioId.value = messageId
        _playbackProgress.value = 0f

        playbackJob = viewModelScope.launch {
            val steps = duration * 20 // 50ms intervals
            for (i in 1..steps) {
                delay(50)
                _playbackProgress.value = i.toFloat() / steps
            }
            _playingAudioId.value = null
            _playbackProgress.value = 0f
        }
    }

    // --- Camera Interactive Picture & Video Capture ---

    fun capturePhoto() {
        viewModelScope.launch {
            val filterName = _activeFilter.value.name
            val timestamp = System.currentTimeMillis()
            val uri = "simulated_capture_${filterName}_$timestamp"
            
            val currentChanId = activeChannelId.value
            val key = repository.getChannelSnapshot(currentChanId)?.sharedSecretKey ?: ""
            val descriptor = "[SECURE IMAGE CAPTURE - FILTER: ${filterName}]"
            val cipher = CryptoManager.encrypt(descriptor, key)

            val message = SecureMessage(
                channelId = currentChanId,
                type = "PHOTO",
                sender = "ME",
                ciphertext = cipher,
                mediaUri = uri,
                isEphemeral = false, // Persistent, allow saving!
                selfDestructSeconds = 0
            )

            val id = repository.insertMessage(message).toInt()
            _decryptionStatus.value = _decryptionStatus.value + (id to true)
            
            _isCameraOpen.value = false // Close camera after capture
            
            triggerPeerResponse("PHOTO:$filterName")
        }
    }

    fun captureVideo(seconds: Int) {
        viewModelScope.launch {
            val filterName = _activeFilter.value.name
            val timestamp = System.currentTimeMillis()
            val uri = "simulated_video_${filterName}_$timestamp"
            
            val currentChanId = activeChannelId.value
            val key = repository.getChannelSnapshot(currentChanId)?.sharedSecretKey ?: ""
            val descriptor = "[SECURE VIDEO BURST - ${seconds}S - FILTER: ${filterName}]"
            val cipher = CryptoManager.encrypt(descriptor, key)

            val message = SecureMessage(
                channelId = currentChanId,
                type = "VIDEO",
                sender = "ME",
                ciphertext = cipher,
                mediaUri = uri,
                durationSeconds = seconds,
                isEphemeral = false, // Persistent, allow saving!
                selfDestructSeconds = 0
            )

            val id = repository.insertMessage(message).toInt()
            _decryptionStatus.value = _decryptionStatus.value + (id to true)
            
            _isCameraOpen.value = false
            
            triggerPeerResponse("VIDEO:$filterName")
        }
    }

    fun uploadMedia(uri: String, type: String) {
        viewModelScope.launch {
            val timestamp = System.currentTimeMillis()
            val currentChanId = activeChannelId.value
            val key = repository.getChannelSnapshot(currentChanId)?.sharedSecretKey ?: ""
            val typeDutch = if (type == "VIDEO") "VIDEO" else "FOTO"
            val descriptor = "[SECURE MEDIA UPLOAD - TYPE: $typeDutch]"
            val cipher = CryptoManager.encrypt(descriptor, key)

            val message = SecureMessage(
                channelId = currentChanId,
                type = type,
                sender = "ME",
                ciphertext = cipher,
                mediaUri = uri,
                durationSeconds = if (type == "VIDEO") 5 else 0,
                isEphemeral = false, // Persistent, allow saving!
                selfDestructSeconds = 0
            )

            val id = repository.insertMessage(message).toInt()
            _decryptionStatus.value = _decryptionStatus.value + (id to true)
            
            triggerPeerResponse("UPLOAD:$type")
        }
    }

    // --- Persistent Media Viewer & Saving Actions ---

    fun openPersistentMedia(messageId: Int) {
        ephemeralJob?.cancel()
        _activeViewingMessageId.value = messageId
        _activeViewingTimeRemaining.value = -1f // -1f acts as infinite/persistent
    }

    fun closePersistentMedia() {
        _activeViewingMessageId.value = null
        _activeViewingTimeRemaining.value = 0f
    }

    fun saveMediaToGallery(messageId: Int) {
        viewModelScope.launch {
            val fileSuffix = if (messageId % 2 == 0) ".jpg" else ".mp4"
            _saveStatusMessage.value = "Bestand opgeslagen in galerij: /sdcard/Download/Whisper_${System.currentTimeMillis()}$fileSuffix"
            delay(3000)
            _saveStatusMessage.value = null
        }
    }

    fun showToastMessage(msg: String) {
        viewModelScope.launch {
            _saveStatusMessage.value = msg
            delay(3000)
            _saveStatusMessage.value = null
        }
    }

    // --- Snapchat-Style Tap-and-Hold Ephemeral Viewing Engine ---

    fun startHoldingEphemeralMessage(messageId: Int, selfDestructSeconds: Int) {
        ephemeralJob?.cancel()
        _activeViewingMessageId.value = messageId
        _activeViewingTimeRemaining.value = selfDestructSeconds.toFloat()

        ephemeralJob = viewModelScope.launch {
            val updateRateMs = 50L
            val totalSteps = (selfDestructSeconds * 1000) / updateRateMs
            var remainingSteps = totalSteps

            while (remainingSteps > 0 && _activeViewingMessageId.value == messageId) {
                delay(updateRateMs)
                remainingSteps--
                _activeViewingTimeRemaining.value = (remainingSteps * updateRateMs) / 1000f
            }

            // Time expired: delete from database forever!
            if (_activeViewingMessageId.value == messageId) {
                destroyEphemeralMessage(messageId)
            }
        }
    }

    fun stopHoldingEphemeralMessage() {
        ephemeralJob?.cancel()
        val currentId = _activeViewingMessageId.value
        _activeViewingMessageId.value = null
        _activeViewingTimeRemaining.value = 0f
        
        // In Snapchat, once you release viewing a view-once item, it's also destroyed.
        if (currentId != null) {
            viewModelScope.launch {
                destroyEphemeralMessage(currentId)
            }
        }
    }

    private suspend fun destroyEphemeralMessage(messageId: Int) {
        _activeViewingMessageId.value = null
        _activeViewingTimeRemaining.value = 0f
        repository.deleteMessageById(messageId)
    }

    // --- Responsive Peer Walkie-Talkie Simulation & Dialogue ---

    private fun triggerPeerResponse(triggerType: String) {
        val currentChanId = activeChannelId.value
        viewModelScope.launch {
            delay(2000 + Random.nextLong(2000)) // Simulated peer typing or thinking latency
            
            val channel = repository.getChannelSnapshot(currentChanId) ?: SecureChannel()
            val peerName = channel.partnerName
            val key = channel.sharedSecretKey

            val (responseType, responseRaw) = when {
                triggerType.contains("AUDIO") -> {
                    Pair("AUDIO", "[SECURE VOICE BURST - Incoming]")
                }
                triggerType.contains("PHOTO") -> {
                    val filter = triggerType.substringAfter(":", "NORMAL")
                    Pair("TEXT", "Incoming photo decrypted successfully. The $filter feed is secure. Dynamic encryption keys synchronized.")
                }
                triggerType.contains("VIDEO") -> {
                    Pair("TEXT", "Direct video relay acquired. Frequency hopping adjusted. Clear visual link. Out.")
                }
                triggerType.contains("STIKKER") -> {
                    Pair("TEXT", "Sticker-afbeelding ontvangen en gedecrypteerd via end-to-end beveiligde overdracht. Ziet er goed uit!")
                }
                else -> {
                    val reply = generateSimulatedReply(triggerType, peerName)
                    Pair("TEXT", reply)
                }
            }

            val cipher = CryptoManager.encrypt(responseRaw, key)
            val incomingMessage = SecureMessage(
                channelId = currentChanId,
                type = responseType,
                sender = "PARTNER",
                ciphertext = cipher,
                mediaUri = if (responseType == "AUDIO") "incoming_audio_burst.amr" else null,
                durationSeconds = if (responseType == "AUDIO") 4 else 0,
                isEphemeral = responseType == "AUDIO", // Audio is ephemeral
                selfDestructSeconds = 10
            )

            val newId = repository.insertMessage(incomingMessage).toInt()
            
            // Visual Matrix Scrambled Decrypting animation
            _decryptionStatus.value = _decryptionStatus.value + (newId to false)
            viewModelScope.launch {
                delay(1200) // 1.2s of matrix static code scramble
                _decryptionStatus.value = _decryptionStatus.value + (newId to true)
            }
        }
    }

    private fun generateSimulatedReply(inputText: String, peerName: String): String {
        val inputLower = inputText.lowercase()
        return when {
            inputLower.contains("hello") || inputLower.contains("hallo") || inputLower.contains("hey") -> {
                "Copy that. Secure link operational. I am monitoring the channels. How is your sector?"
            }
            inputLower.contains("veilig") || inputLower.contains("secure") || inputLower.contains("encrypt") -> {
                "Confirmed. AES-256 bit keys negotiated locally. Absolutely no packet logging active."
            }
            inputLower.contains("snapchat") || inputLower.contains("ephemeral") || inputLower.contains("verdwijn") -> {
                "All media files self-destruct locally on read. Once viewed, memory clusters are zeroed."
            }
            inputLower.contains("walkie") || inputLower.contains("talkie") || inputLower.contains("ptt") -> {
                "Roger. Press and hold the glowing central PTT trigger to broadcast immediate high-priority audio."
            }
            inputLower.contains("foto") || inputLower.contains("video") || inputLower.contains("camera") -> {
                "Open the integrated stealth camera on the message bar to stream a classified visual feed."
            }
            inputLower.contains("clear") || inputLower.contains("verwijder") -> {
                "Ready to wipe historical registers. Send command to clear chat log."
            }
            else -> {
                val phrases = listOf(
                    "Transmission received loud and clear. Static out.",
                    "Frequency synchronized. Standing by for instructions.",
                    "Telemetry looks stable. Signal-to-noise ratio is optimal.",
                    "Copy that, Operative. Securing primary relay nodes. Over.",
                    "Message decrypted safely. No interceptors detected."
                )
                phrases.random()
            }
        }
    }

    fun reloadImportedStickers() {
        val context = getApplication<Application>()
        val stickersDir = File(context.filesDir, "stickers")
        if (!stickersDir.exists() || !stickersDir.isDirectory) {
            _importedStickerPacks.value = emptyList()
            return
        }
        
        val packs = mutableListOf<Pair<String, List<File>>>()
        val subdirs = stickersDir.listFiles { file -> file.isDirectory } ?: emptyArray()
        for (dir in subdirs) {
            val files = dir.listFiles { file -> 
                val name = file.name.lowercase()
                name.endsWith(".webp") || name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".gif")
            }?.toList() ?: emptyList()
            if (files.isNotEmpty()) {
                val prettyName = dir.name.replace("pack_", "DECK ").uppercase()
                packs.add(prettyName to files)
            }
        }
        _importedStickerPacks.value = packs
    }

    fun importWastickers(uri: Uri, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val context = getApplication<Application>()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: throw Exception("Kan bestand niet openen")
                val stickersDir = File(context.filesDir, "stickers")
                if (!stickersDir.exists()) {
                    stickersDir.mkdirs()
                }
                
                val packName = "pack_${System.currentTimeMillis()}"
                val destDir = File(stickersDir, packName)
                destDir.mkdirs()

                val zipInputStream = java.util.zip.ZipInputStream(inputStream)
                var entry = zipInputStream.nextEntry
                var count = 0
                while (entry != null) {
                    val name = entry.name.lowercase()
                    if (!entry.isDirectory && (name.endsWith(".webp") || name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".gif"))) {
                        val fileName = File(entry.name).name
                        val outFile = File(destDir, fileName)
                        
                        val outputStream = java.io.FileOutputStream(outFile)
                        val buffer = ByteArray(4096)
                        var len = zipInputStream.read(buffer)
                        while (len > 0) {
                            outputStream.write(buffer, 0, len)
                            len = zipInputStream.read(buffer)
                        }
                        outputStream.close()
                        count++
                    }
                    zipInputStream.closeEntry()
                    entry = zipInputStream.nextEntry
                }
                zipInputStream.close()
                inputStream.close()
                
                if (count > 0) {
                    reloadImportedStickers()
                    launch(kotlinx.coroutines.Dispatchers.Main) {
                        onSuccess()
                    }
                } else {
                    destDir.deleteRecursively()
                    launch(kotlinx.coroutines.Dispatchers.Main) {
                        onError("Geen geldige sticker-afbeeldingen (.webp, .png, .jpg) gevonden in dit stickerpakket.")
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(kotlinx.coroutines.Dispatchers.Main) {
                    onError("Fout bij het importeren: ${e.localizedMessage}")
                }
            }
        }
    }

    fun clearImportedStickers() {
        val context = getApplication<Application>()
        val stickersDir = File(context.filesDir, "stickers")
        if (stickersDir.exists()) {
            stickersDir.deleteRecursively()
        }
        reloadImportedStickers()
    }

    fun sendStickerMessage(stickerPath: String) {
        viewModelScope.launch {
            val currentChanId = activeChannelId.value
            val key = repository.getChannelSnapshot(currentChanId)?.sharedSecretKey ?: ""
            val desc = "[STIKKER VERSTUURD]"
            val cipher = CryptoManager.encrypt(desc, key)
            
            val message = SecureMessage(
                channelId = currentChanId,
                type = "STICKER",
                sender = "ME",
                ciphertext = cipher,
                mediaUri = stickerPath,
                isEphemeral = false,
                selfDestructSeconds = 0
            )
            
            val id = repository.insertMessage(message).toInt()
            _decryptionStatus.value = _decryptionStatus.value + (id to true)
            
            triggerPeerResponse("STIKKER:$stickerPath")
        }
    }

    fun clearRegisters() {
        viewModelScope.launch {
            val currentChanId = activeChannelId.value
            repository.clearMessagesForChannel(currentChanId)
            sendDefaultWelcomeMessage(currentChanId)
        }
    }

    fun selectChannel(channelId: Int) {
        _activeChannelId.value = channelId
    }

    fun addNewChannel(name: String, key: String, avatarIndex: Int, ownAlias: String = "Operator-X") {
        viewModelScope.launch {
            val newChannel = SecureChannel(
                partnerName = name,
                sharedSecretKey = key,
                partnerAvatarIndex = avatarIndex,
                ownAlias = ownAlias
            )
            val newId = repository.insertOrUpdateChannel(newChannel).toInt()
            _activeChannelId.value = newId
            sendDefaultWelcomeMessage(newId)
        }
    }

    fun deleteChannel(channelId: Int) {
        viewModelScope.launch {
            repository.deleteChannel(channelId)
            val all = allChannels.value
            val remaining = all.filter { it.id != channelId }
            if (remaining.isNotEmpty()) {
                _activeChannelId.value = remaining.first().id
            } else {
                repository.initDefaultChannelIfEmpty()
                _activeChannelId.value = 1
            }
        }
    }
}
