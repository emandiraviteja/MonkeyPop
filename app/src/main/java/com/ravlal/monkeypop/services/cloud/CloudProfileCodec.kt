package com.ravlal.monkeypop.services.cloud

import com.ravlal.monkeypop.data.local.PackedProgress
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import org.json.JSONArray
import org.json.JSONObject

/** Portable profile data. The device-specific integrity hash is never exported. */
internal object CloudProfileCodec {
    fun encode(p: UserProfileEntity): String = JSONObject()
        .put("version", if (p.levelStarsJson.startsWith(PackedProgress.PREFIX)) 2 else 1)
        .put("playerName", p.playerName)
        .put("profileNameSet", p.profileNameSet)
        .put("createdAt", p.createdAt)
        .put("updatedAt", p.updatedAt)
        .put("coins", p.coins)
        .put("colorBalls", p.colorBalls)
        .put("fireballs", p.fireballs)
        .put("bombs", p.bombs)
        .put("lives", p.lives)
        .put("livesMillisLeft", p.livesMillisLeft)
        .put("livesEndTime", p.livesEndTime)
        .put("wheelLastSpinTime", p.wheelLastSpinTime)
        .put("wheelAdSpinsUsed", p.wheelAdSpinsUsed)
        .put("wheelAdSpinsDay", p.wheelAdSpinsDay)
        .put("dailyCycle", p.dailyCycle)
        .put("dailyStartDay", p.dailyStartDay)
        .put("dailyClaimedMask", p.dailyClaimedMask)
        .put("dailyRecoveriesUsed", p.dailyRecoveriesUsed)
        .put("dailyLastSeenDay", p.dailyLastSeenDay)
        .put("missionActiveDay", p.missionActiveDay)
        .put("missionLastSeenDay", p.missionLastSeenDay)
        .put("missionProgress", runCatching { JSONObject(p.missionProgressJson) }.getOrElse { JSONObject() })
        .put("missionClaimedMask", p.missionClaimedMask)
        .put("weeklyStarWeekKey", p.weeklyStarWeekKey)
        .put("weeklyStarsEarned", p.weeklyStarsEarned)
        .put("weeklyChestClaimed", p.weeklyChestClaimed)
        .put("weeklyStarLastSeenWeek", p.weeklyStarLastSeenWeek)
        .put("currentLevel", p.currentLevel)
        .put("levelStars", if (p.levelStarsJson.startsWith(PackedProgress.PREFIX)) null else JSONObject(p.levelStarsJson))
        .put("progress", if (p.levelStarsJson.startsWith(PackedProgress.PREFIX)) p.levelStarsJson.removePrefix(PackedProgress.PREFIX) else null)
        .put("highScores", JSONObject(p.highScoresJson))
        .put("completedLevels", p.completedLevels)
        .put("totalStars", p.totalStars)
        .put("totalScore", p.totalScore)
        .put("seenTutorials", JSONArray(p.seenTutorialsJson))
        .put("hintEnabled", p.hintEnabled)
        .put("musicEnabled", p.musicEnabled)
        .put("soundEnabled", p.soundEnabled)
        .put("hapticsEnabled", p.hapticsEnabled)
        .put("reducedMotionEnabled", p.reducedMotionEnabled)
        .put("colorAssistEnabled", p.colorAssistEnabled)
        .toString()

    fun decode(raw: String): UserProfileEntity {
        val json = JSONObject(raw)
        val version = json.getInt("version")
        require(version in 1..2) { "Unsupported cloud save version" }
        val profile = UserProfileEntity(
            playerName = json.getString("playerName"),
            profileNameSet = json.getBoolean("profileNameSet"),
            createdAt = json.getLong("createdAt"),
            updatedAt = json.getLong("updatedAt"),
            coins = json.getInt("coins"),
            colorBalls = json.getInt("colorBalls"),
            fireballs = json.getInt("fireballs"),
            bombs = json.getInt("bombs"),
            lives = json.getInt("lives"),
            livesMillisLeft = json.getLong("livesMillisLeft"),
            livesEndTime = json.getLong("livesEndTime"),
            wheelLastSpinTime = json.getLong("wheelLastSpinTime"),
            wheelAdSpinsUsed = json.optInt("wheelAdSpinsUsed", 0).coerceIn(0, UserProfileEntity.WHEEL_MAX_AD_SPINS_PER_DAY),
            wheelAdSpinsDay = json.optLong("wheelAdSpinsDay", 0L).coerceAtLeast(0L),
            dailyCycle = json.optInt("dailyCycle", 1).coerceAtLeast(1),
            dailyStartDay = json.optLong("dailyStartDay", 0L).coerceAtLeast(0L),
            dailyClaimedMask = json.optInt("dailyClaimedMask", 0) and DailyLoginPolicy.FULL_MASK,
            dailyRecoveriesUsed = json.optInt("dailyRecoveriesUsed", 0).coerceIn(0, DailyLoginPolicy.MAX_RECOVERIES_PER_CYCLE),
            dailyLastSeenDay = json.optLong("dailyLastSeenDay", 0L).coerceAtLeast(0L),
            missionActiveDay = json.optLong("missionActiveDay", 0L).coerceAtLeast(0L),
            missionLastSeenDay = json.optLong("missionLastSeenDay", 0L).coerceAtLeast(0L),
            missionProgressJson = json.optJSONObject("missionProgress")?.toString() ?: "{}",
            missionClaimedMask = json.optInt("missionClaimedMask", 0) and UserProfileEntity.MISSION_FULL_MASK,
            weeklyStarWeekKey = json.optLong("weeklyStarWeekKey", 0L).coerceAtLeast(0L),
            weeklyStarsEarned = json.optInt("weeklyStarsEarned", 0).coerceIn(0, 780),
            weeklyChestClaimed = json.optBoolean("weeklyChestClaimed", false),
            weeklyStarLastSeenWeek = json.optLong("weeklyStarLastSeenWeek", 0L).coerceAtLeast(0L),
            currentLevel = json.getInt("currentLevel"),
            levelStarsJson = if (version == 2) PackedProgress.PREFIX + json.getString("progress")
                else json.getJSONObject("levelStars").toString(),
            highScoresJson = json.getJSONObject("highScores").toString(),
            completedLevels = json.optInt("completedLevels", json.optJSONObject("levelStars")?.length() ?: 0),
            totalStars = json.getInt("totalStars"),
            totalScore = json.getLong("totalScore"),
            seenTutorialsJson = json.getJSONArray("seenTutorials").toString(),
            hintEnabled = json.getBoolean("hintEnabled"),
            musicEnabled = json.getBoolean("musicEnabled"),
            soundEnabled = json.getBoolean("soundEnabled"),
            hapticsEnabled = json.optBoolean("hapticsEnabled", UserProfileEntity.DEFAULT_HAPTICS_ENABLED),
            reducedMotionEnabled = json.optBoolean("reducedMotionEnabled", false),
            colorAssistEnabled = json.optBoolean("colorAssistEnabled", false)
        )
        require(profile.coins >= 0 && profile.colorBalls >= 0 && profile.fireballs >= 0 &&
            profile.bombs >= 0 && profile.currentLevel >= 1 && profile.totalStars >= 0 &&
            profile.totalScore >= 0) { "Invalid cloud profile values" }
        return profile
    }
}
