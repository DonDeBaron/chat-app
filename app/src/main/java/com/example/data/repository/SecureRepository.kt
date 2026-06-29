package com.example.data.repository

import com.example.data.db.SecureChannelDao
import com.example.data.db.SecureMessageDao
import com.example.data.model.SecureChannel
import com.example.data.model.SecureMessage
import kotlinx.coroutines.flow.Flow

class SecureRepository(
    private val messageDao: SecureMessageDao,
    private val channelDao: SecureChannelDao
) {
    val allChannels: Flow<List<SecureChannel>> = channelDao.getAllChannels()

    fun getMessagesForChannel(channelId: Int): Flow<List<SecureMessage>> {
        return messageDao.getMessagesForChannel(channelId)
    }

    fun getChannelById(channelId: Int): Flow<SecureChannel?> {
        return channelDao.getChannelById(channelId)
    }

    suspend fun getChannelSnapshot(channelId: Int): SecureChannel? {
        return channelDao.getChannelSnapshotById(channelId)
    }

    suspend fun getChannelSnapshot(): SecureChannel? {
        // Fallback for generic calls: get the first channel or default
        return channelDao.getChannelSnapshotById(1)
    }

    suspend fun insertMessage(message: SecureMessage): Long {
        return messageDao.insertMessage(message)
    }

    suspend fun updateMessage(message: SecureMessage) {
        messageDao.updateMessage(message)
    }

    suspend fun deleteMessageById(id: Int) {
        messageDao.deleteMessageById(id)
    }

    suspend fun clearAllMessages() {
        messageDao.clearAllMessages()
    }

    suspend fun clearMessagesForChannel(channelId: Int) {
        messageDao.clearMessagesForChannel(channelId)
    }

    suspend fun insertOrUpdateChannel(channel: SecureChannel): Long {
        return channelDao.insertOrUpdateChannel(channel)
    }

    suspend fun deleteChannel(channelId: Int) {
        channelDao.deleteChannelById(channelId)
        messageDao.clearMessagesForChannel(channelId)
    }

    suspend fun updateChannelSettings(
        channelId: Int,
        name: String,
        avatarIndex: Int,
        key: String,
        ownAlias: String,
        isAvatarRotating: Boolean,
        customAvatarUri: String?
    ) {
        val current = channelDao.getChannelSnapshotById(channelId)
        if (current == null) {
            channelDao.insertOrUpdateChannel(
                SecureChannel(
                    id = channelId,
                    partnerName = name,
                    partnerAvatarIndex = avatarIndex,
                    sharedSecretKey = key,
                    ownAlias = ownAlias,
                    isAvatarRotating = isAvatarRotating,
                    partnerCustomAvatarUri = customAvatarUri
                )
            )
        } else {
            channelDao.updateChannelSettings(
                channelId,
                name,
                avatarIndex,
                key,
                ownAlias,
                isAvatarRotating,
                customAvatarUri
            )
        }
    }

    suspend fun initDefaultChannelIfEmpty() {
        val snapshot = channelDao.getChannelSnapshotById(1)
        if (snapshot == null) {
            channelDao.insertOrUpdateChannel(SecureChannel(id = 1, partnerName = "Spectre"))
        }
    }
}
