package com.example.digitaldetoxcoach

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Permissions : NavKey

@Serializable
data object Dashboard : NavKey

@Serializable
data object PatternHistory : NavKey
