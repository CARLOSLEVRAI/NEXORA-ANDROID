package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreException
import com.example.data.model.ChatMessage
import com.example.data.model.MatchRecord
import com.example.data.model.MessageType
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.data.model.UiState
import com.example.data.repository.NexoraRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val repository: NexoraRepository,
    val matchId: String,
    val currentUserId: String,
) : ViewModel() {

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    val matchState: StateFlow<UiState<MatchRecord?>> = repository.observeMatch(matchId, currentUserId)
        .map<MatchRecord?, UiState<MatchRecord?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = error.unwrapFirestoreException()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load conversation"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = repository.observeMessages(matchId, currentUserId)
        .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = error.unwrapFirestoreException()
            if (fsError == null && error is CancellationException) throw error
            emit(UiState.Error((fsError ?: error).message ?: "Failed to load messages"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun sendText(text: String) {
        val match = (matchState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendMessage(match, text, MessageType.TEXT).onFailure {
                _errorBanner.value = it.message ?: "Failed to send message"
            }
        }
    }

    fun sendPhoto(imageUrl: String, caption: String = "") {
        val match = (matchState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendPhotoMessage(match, imageUrl, caption).onFailure {
                _errorBanner.value = it.message ?: "Failed to share photo"
            }
        }
    }

    fun markRead(readReceiptsEnabled: Boolean) {
        if (!readReceiptsEnabled) return
        val match = (matchState.value as? UiState.Success)?.data ?: return
        val msgs = (messagesState.value as? UiState.Success)?.data ?: emptyList()
        viewModelScope.launch {
            repository.markConversationRead(match, msgs)
        }
    }

    fun setTyping(typing: Boolean) {
        val match = (matchState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.setTyping(match, typing)
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(matchId, messageId).onFailure {
                _errorBanner.value = it.message ?: "Could not delete message"
            }
        }
    }

    fun clearError() {
        _errorBanner.value = null
    }

    fun reportMessage(targetUid: String, messageId: String, reason: ReportReason, details: String) {
        viewModelScope.launch {
            repository.submitReport(
                targetUid = targetUid,
                targetType = ReportTargetType.MESSAGE,
                targetRefId = "$matchId/$messageId",
                reason = reason,
                details = details,
            ).onFailure {
                _errorBanner.value = it.message ?: "Could not submit report"
            }
        }
    }
}
