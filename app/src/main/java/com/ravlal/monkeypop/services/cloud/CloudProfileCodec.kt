package com.ravlal.monkeypop.services.cloud

import com.ravlal.monkeypop.data.local.UserProfileEntity
import org.json.JSONArray
import org.json.JSONObject

/** Portable profile data. The device-specific integrity hash is never exported. */
internal object CloudProfileCodec {
    fun encode(p: UserProfileEntity): String = JSONObject()
        .put("version", 1)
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
        .put("currentLevel", p.currentLevel)
        .put("levelStars", JSONObject(p.levelStarsJson))
        .put("highScores", JSONObject(p.highScoresJson))
        .put("totalStars", p.totalStars)
        .put("totalScore", p.totalScore)
        .put("seenTutorials", JSONArray(p.seenTutorialsJson))
        .put("hintEnabled", p.hintEnabled)
        .put("musicEnabled", p.musicEnabled)
        .put("soundEnabled", p.soundEnabled)
        .toString()

    fun decode(raw: String): UserProfileEntity {
        val json = JSONObject(raw)
        require(json.getInt("version") == 1) { "Unsupported cloud save version" }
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
            currentLevel = json.getInt("currentLevel"),
            levelStarsJson = json.getJSONObject("levelStars").toString(),
            highScoresJson = json.getJSONObject("highScores").toString(),
            totalStars = json.getInt("totalStars"),
            totalScore = json.getLong("totalScore"),
            seenTutorialsJson = json.getJSONArray("seenTutorials").toString(),
            hintEnabled = json.getBoolean("hintEnabled"),
            musicEnabled = json.getBoolean("musicEnabled"),
            soundEnabled = json.getBoolean("soundEnabled")
        )
        require(profile.coins >= 0 && profile.colorBalls >= 0 && profile.fireballs >= 0 &&
            profile.bombs >= 0 && profile.currentLevel >= 1 && profile.totalStars >= 0 &&
            profile.totalScore >= 0) { "Invalid cloud profile values" }
        return profile
    }
}
