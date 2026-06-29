package com.example.data.db

import androidx.room.*
import com.example.data.model.SecureChannel
import com.example.data.model.SecureMessage
import kotlinx.coroutines.flow.Flow

@Dao
interface SecureMessageDao {
    @Query("SELECT * FROM secure_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<SecureMessage>>

    @Query("SELECT * FROM secure_messages WHERE channelId = :channelId ORDER BY timestamp ASC")
    fun getMessagesForChannel(channelId: Int): Flow<List<SecureMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: SecureMessage): Long

    @Update
    suspend fun updateMessage(message: SecureMessage)

    @Delete
    suspend fun deleteMessage(message: SecureMessage)

    @Query("DELETE FROM secure_messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: Int)

    @Query("DELETE FROM secure_messages")
    suspend fun clearAllMessages()

    @Query("DELETE FROM secure_messages WHERE channelId = :channelId")
    suspend fun clearMessagesForChannel(channelId: Int)
}

@Dao
interface SecureChannelDao {
    @Query("SELECT * FROM secure_channel ORDER BY id ASC")
    fun getAllChannels(): Flow<List<SecureChannel>>

    @Query("SELECT * FROM secure_channel WHERE id = :id")
    fun getChannelById(id: Int): Flow<SecureChannel?>

    @Query("SELECT * FROM secure_channel WHERE id = :id")
    suspend fun getChannelSnapshotById(id: Int): SecureChannel?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateChannel(channel: SecureChannel): Long

    @Query("UPDATE secure_channel SET partnerName = :name, partnerAvatarIndex = :avatarIndex, sharedSecretKey = :key, ownAlias = :ownAlias, isAvatarRotating = :isAvatarRotating, partnerCustomAvatarUri = :customAvatarUri WHERE id = :channelId")
    suspend fun updateChannelSettings(
        channelId: Int,
        name: String,
        avatarIndex: Int,
        key: String,
        ownAlias: String,
        isAvatarRotating: Boolean,
        customAvatarUri: String?
    )

    @Query("DELETE FROM secure_channel WHERE id = :id")
    suspend fun deleteChannelById(id: Int)
}
