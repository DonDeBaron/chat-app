package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "secure_messages")
data class SecureMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val channelId: Int = 1, // Associated with a secure channel
    val type: String, // "TEXT", "PHOTO", "VIDEO", "AUDIO"
    val sender: String, // "ME", "PARTNER"
    val ciphertext: String, // Encrypted content in Base64
    val mediaUri: String? = null, // Path to photo, video, or audio file
    val durationSeconds: Int = 0, // For audio/video playback
    val timestamp: Long = System.currentTimeMillis(),
    val isViewed: Boolean = false,
    val isEphemeral: Boolean = true,
    val selfDestructSeconds: Int = 5 // Custom duration (e.g., 5 seconds like Snapchat)
)

@Entity(tableName = "secure_channel")
data class SecureChannel(
    @PrimaryKey(autoGenerate = true) val id: Int = 0, // Multiple channels allowed
    val partnerName: String = "Spectre",
    val partnerAvatarIndex: Int = 0, // Index for pre-loaded avatars
    val sharedSecretKey: String = "4F8B2C9A1D7E6C3B5A8D9F0E1A2B3C4D5E6F7A8B9C0D1E2F3A4B5C6D7E8F9A0B", // Hex AES-256 key
    val ownAlias: String = "Operator-X",
    val isConnected: Boolean = true,
    val securityLevel: String = "MIL-SPEC AES-256",
    val isAvatarRotating: Boolean = false,
    val partnerCustomAvatarUri: String? = null
)
