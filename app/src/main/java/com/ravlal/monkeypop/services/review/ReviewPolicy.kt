package com.ravlal.monkeypop.services.review

/**
 * Pure policy for Google Play In-App Review prompting.
 *
 * Play never discloses whether the user already rated, dismissed, or hit quota,
 * so we space attempts strictly across happy 3-star milestones with a lifetime cap.
 */
object ReviewPolicy {

    const val MIN_STARS_TO_PROMPT = 3
    const val FIRST_PROMPT_LEVEL = 10
    const val MIN_LEVELS_BETWEEN_PROMPTS = 20
    const val MAX_LIFETIME_ATTEMPTS = 3
    const val COOLDOWN_MILLIS = 30L * 24L * 60L * 60L * 1000L // 30 days

    fun shouldPrompt(
        level: Int,
        stars: Int,
        attempts: Int,
        lastPromptedLevel: Int,
        lastPromptedAtMs: Long,
        nowMs: Long
    ): Boolean {
        if (stars < MIN_STARS_TO_PROMPT) return false
        if (attempts < 0 || attempts >= MAX_LIFETIME_ATTEMPTS) return false
        if (attempts == 0) {
            return level >= FIRST_PROMPT_LEVEL
        }
        val levelsProgressed = level - lastPromptedLevel
        val elapsedMs = nowMs - lastPromptedAtMs
        return levelsProgressed >= MIN_LEVELS_BETWEEN_PROMPTS && elapsedMs >= COOLDOWN_MILLIS
    }

    fun marketUri(packageName: String): String = "market://details?id=$packageName"

    fun webStoreUri(packageName: String): String =
        "https://play.google.com/store/apps/details?id=$packageName"
}
