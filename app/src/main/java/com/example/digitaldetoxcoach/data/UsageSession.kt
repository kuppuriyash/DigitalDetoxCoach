package com.example.digitaldetoxcoach.data

import kotlinx.serialization.Serializable

@Serializable
data class UsageSession(
    val packageName: String,
    val category: String,
    val startTime: Long,
    val endTime: Long,
    val durationMs: Long
)
