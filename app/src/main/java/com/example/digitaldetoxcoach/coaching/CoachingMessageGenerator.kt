package com.example.digitaldetoxcoach.coaching

import android.util.Log
import com.example.digitaldetoxcoach.detection.PatternResult
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CoachingMessageGenerator {

    private const val TAG = "CoachingMessageGenerator"

    // Custom prompts depending on the pattern type to keep tone grounded in behavioral psychology
    private fun getSystemInstruction(patternType: String): String {
        return when (patternType) {
            "DOOM_SCROLL" -> "You are a gentle screen-time coach. Provide a short (1-2 sentences) reflective prompt to interrupt a doom-scroll spiral on a social or entertainment app. Focus on helping the user pause and reflect, rather than telling them to stop. Make it feel supportive, not judgmental."
            "LATE_NIGHT_SPIKE" -> "You are a gentle screen-time coach. Provide a short (1-2 sentences) wind-down nudge for someone using their phone late at night. Mention sleep hygiene, rest, or setting the phone aside, in a warm and comforting tone."
            "COMPULSIVE_REOPEN" -> "You are a gentle screen-time coach. Provide a short (1-2 sentences) pause recommendation for someone who just closed and immediately re-opened an app. Suggest a brief delay or mindful breath instead of a hard limit."
            "APP_SWITCHING_FATIGUE" -> "You are a gentle screen-time coach. Provide a short (1-2 sentences) nudge for someone showing 'app switching fatigue' (focus fragmentation from jumping between 8+ apps in 10 mins). Mention focus, brain breaks, or quiet time."
            "ESCALATION_TREND" -> "You are a gentle screen-time coach. Provide a weekly reflection summary message (1-2 sentences) for someone whose usage of a specific app has increased significantly this week. Encourage self-reflection on why usage might have increased, in a non-nagging tone."
            else -> "You are a gentle screen-time coach. Provide a short, mindful screen-time reflection nudge."
        }
    }

    suspend fun generateMessage(result: PatternResult, apiKey: String?): String = withContext(Dispatchers.IO) {
        val appName = result.appInvolved
        val patternType = result.patternType
        val details = result.contextDetails

        // Try LLM API path if API key is provided and not empty
        if (!apiKey.isNullOrBlank()) {
            try {
                Log.d(TAG, "Attempting to generate message with Gemini API...")
                val model = GenerativeModel(
                    modelName = "gemini-1.5-flash",
                    apiKey = apiKey
                )
                val systemPrompt = getSystemInstruction(patternType)
                val prompt = "$systemPrompt\nContext: The user triggered a '$patternType' pattern with app '$appName'. Details: $details. Risk level: ${(result.riskScore * 100).toInt()}%."
                
                val response = model.generateContent(prompt)
                val text = response.text
                if (!text.isNullOrBlank()) {
                    return@withContext text.trim()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Gemini API generation failed, falling back to local template", e)
            }
        }

        // Fallback Path: Curated local templated messages based on behavioral psychology
        Log.d(TAG, "Using local templated fallback message...")
        return@withContext getLocalFallbackMessage(patternType, appName, details)
    }

    private fun getLocalFallbackMessage(patternType: String, appName: String, details: String): String {
        return when (patternType) {
            "DOOM_SCROLL" -> {
                val templates = listOf(
                    "Still finding what you're looking for on $appName, or is it just a habit scroll right now?",
                    "Taking a deep breath. Would you like to pause and check if scrolling $appName is still bringing you joy?",
                    "You've been on $appName for quite a bit. Let's stand up, stretch, and check in with the physical world."
                )
                templates.random()
            }
            "LATE_NIGHT_SPIKE" -> {
                val templates = listOf(
                    "Checking in. Using $appName late at night can disrupt your sleep cycle. How about winding down for the night?",
                    "Rest is productive too. Your eyes and brain might thank you for setting $appName aside for tonight.",
                    "Late-night scroll? Try putting your phone on charge across the room and settling in for a restful sleep."
                )
                templates.random()
            }
            "COMPULSIVE_REOPEN" -> {
                val templates = listOf(
                    "Notice how quickly you came back to $appName? Let's take a 3-minute breather before jumping back in.",
                    "Just closed $appName a moment ago. What micro-need are we hoping to fill by opening it again so soon?",
                    "A quick pause can break the feedback loop. Try leaving $appName closed for just 5 minutes."
                )
                templates.random()
            }
            "APP_SWITCHING_FATIGUE" -> {
                val templates = listOf(
                    "Jumping between apps can exhaust your attention. Try putting the phone down for 3 minutes of quiet, screen-free focus.",
                    "Feeling a bit scattered? App-hopping fatigue is real. Let's give your brain a quick focus break.",
                    "Attention is a limited resource. Try picking one thing to focus on, or taking a screen-free breather."
                )
                templates.random()
            }
            "ESCALATION_TREND" -> {
                val templates = listOf(
                    "Weekly reflection: Your usage of $appName has grown significantly this week. How are you feeling about your relationship with this app lately?",
                    "Noticeable escalation: You used $appName 40%+ more this week compared to last. Perhaps a good time for a gentle limit or reflection?",
                    "Your relationship with $appName changed this week with a spike in usage. Is there something on your mind, or did it just slip by?"
                )
                templates.random()
            }
            else -> "Mindful check-in: Let's take a quick breath and reflect on how we are spending our screen time today."
        }
    }
}
