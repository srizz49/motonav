package com.example.motonav.data.model

import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isFromUser: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

data class QuickPrompt(
    val emoji: String,
    val title: String,
    val prompt: String
)
