package com.ravlal.monkeypop.services.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.SystemClock
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.effect.ComboFeedbackRules
import com.ravlal.ravlal_gameengine.sound.SoundManager
import com.ravlal.ravlal_gameengine.sound.SoundEvent
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class MySoundManager(context: Context) : SoundManager(context) {
    private val appContext: Context = context.applicationContext ?: context
    private val popPoolLock = Any()
    @Volatile
    private var audioFocusAllowed = true
    @Volatile
    private var popSoundPool: SoundPool? = null
    @Volatile
    private var popSampleId: Int = 0
    @Volatile
    private var popSampleLoaded: Boolean = false
    @Volatile
    private var scoreSampleId: Int = 0
    @Volatile
    private var scoreSampleLoaded: Boolean = false
    @Volatile
    private var lastScoreStreamId: Int = 0
    private val popStreak = AtomicInteger(0)
    private val lastPopAtMs = AtomicLong(0L)

    init {
        initPopSoundPool()
        loadSound(MySoundEvent.BUBBLE_POP, R.raw.bubble_pop)
        loadSound(MySoundEvent.BUBBLE_SHOOT, R.raw.bubble_shoot)
        loadSound(MySoundEvent.FIRE_BUBBLE_SHOOT, R.raw.fire_bubble_shoot)
        loadSound(MySoundEvent.BOMB_EXPLODE, R.raw.bomb_explode)
        loadSound(MySoundEvent.SWEEP_IN, R.raw.sweep_out)
        loadSound(MySoundEvent.SWEEP_OUT, R.raw.sweep_out)
        loadSound(MySoundEvent.START_GAME, R.raw.start_game)
        loadSound(MySoundEvent.COMBO, R.raw.add_combo)
        loadSound(MySoundEvent.PLAYER_WIN, R.raw.player_win)
        loadSound(MySoundEvent.CALCULATE_SCORE, R.raw.calculate_score)
        loadSound(MySoundEvent.ADD_STAR, R.raw.add_star)
        loadSound(MySoundEvent.BUBBLE_HIT, R.raw.bubble_hit)
        loadSound(MySoundEvent.BUBBLE_SWITCH, R.raw.bubble_switch)
        loadSound(MySoundEvent.ADD_BOOSTER, R.raw.add_booster)
        loadSound(MySoundEvent.GAME_COMPLETE, R.raw.game_complete)
        loadSound(MySoundEvent.COLLECT_ITEM, R.raw.collect_item)
        loadSound(MySoundEvent.WOOD_EXPLODE, R.raw.wood_explode)
        loadSound(MySoundEvent.PLAYER_LOSS, R.raw.player_loss)
        loadSound(MySoundEvent.BUTTON_CLICK, R.raw.button_click)
        loadSound(MySoundEvent.WHEEL_SPIN, R.raw.wheel_spin)
    }

    private fun initPopSoundPool() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder()
            .setAudioAttributes(attrs)
            .setMaxStreams(6)
            .build()
        pool.setOnLoadCompleteListener { sp, sampleId, status ->
            if (status == 0 && sp === popSoundPool) {
                when (sampleId) {
                    popSampleId -> popSampleLoaded = true
                    scoreSampleId -> scoreSampleLoaded = true
                }
            }
        }
        synchronized(popPoolLock) {
            popSoundPool = pool
            popSampleLoaded = false
            scoreSampleLoaded = false
            lastScoreStreamId = 0
            popSampleId = pool.load(appContext, R.raw.bubble_pop, 1)
            scoreSampleId = pool.load(appContext, R.raw.calculate_score, 1)
        }
    }

    override fun reinitSoundPool() {
        super.reinitSoundPool()
        synchronized(popPoolLock) {
            if (popSoundPool == null) {
                initPopSoundPool()
            }
        }
    }

    override fun unloadSound() {
        val poolToRelease: SoundPool?
        synchronized(popPoolLock) {
            poolToRelease = popSoundPool
            popSoundPool = null
            popSampleId = 0
            popSampleLoaded = false
            scoreSampleId = 0
            scoreSampleLoaded = false
            lastScoreStreamId = 0
        }
        poolToRelease?.setOnLoadCompleteListener(null)
        poolToRelease?.release()
        super.unloadSound()
    }

    override fun pauseAllSounds() {
        popSoundPool?.autoPause()
        super.pauseAllSounds()
    }

    override fun resumeAllSounds() {
        popSoundPool?.autoResume()
        super.resumeAllSounds()
    }

    override fun playSound(event: SoundEvent) {
        if (!audioFocusAllowed) return
        if (event == MySoundEvent.BUBBLE_POP) {
            playEscalatingPop()
            return
        }
        if (event == MySoundEvent.CALCULATE_SCORE) {
            playScoreSound()
            return
        }
        super.playSound(event)
    }

    private fun playScoreSound() {
        if (!audioFocusAllowed || !soundState) return
        val fallbackToSuper: Boolean
        synchronized(popPoolLock) {
            val pool = popSoundPool
            val prevStream = lastScoreStreamId
            lastScoreStreamId = 0
            if (pool != null && prevStream != 0) {
                pool.stop(prevStream)
            }
            val sample = scoreSampleId
            if (pool != null && scoreSampleLoaded && sample > 0) {
                lastScoreStreamId = pool.play(sample, 1.0f, 1.0f, 0, 0, 1.0f)
                fallbackToSuper = false
            } else {
                fallbackToSuper = true
            }
        }
        if (fallbackToSuper) {
            super.playSound(MySoundEvent.CALCULATE_SCORE)
        }
    }

    /** Stops the win score-counter sound immediately when the dialog closes. */
    fun stopScoreSound() {
        synchronized(popPoolLock) {
            val streamId = lastScoreStreamId
            lastScoreStreamId = 0
            if (streamId != 0) {
                popSoundPool?.stop(streamId)
            }
        }
    }

    /** Reset pop pitch climb at the start of a new player shot. */
    fun resetPopPitch() {
        popStreak.set(0)
    }

    /** Plays bubble_pop with ascending pitch based on recent consecutive pops. */
    fun playEscalatingPop(explicitRate: Float? = null, volume: Float = 1.0f) {
        if (!audioFocusAllowed || !soundState) return
        val now = SystemClock.elapsedRealtime()
        val prev = lastPopAtMs.get()
        if (now - prev < POP_DEBOUNCE_MS) return
        if (!lastPopAtMs.compareAndSet(prev, now)) return

        val rate = explicitRate ?: run {
            val idx = if (now - prev > ComboFeedbackRules.POP_PITCH_RESET_GAP_MS) {
                popStreak.set(0)
                0
            } else {
                popStreak.getAndIncrement()
            }
            ComboFeedbackRules.popPitchRate(idx)
        }

        val pool = popSoundPool
        val sample = popSampleId
        if (pool != null && popSampleLoaded && sample > 0) {
            pool.play(sample, volume, volume, 0, 0, rate)
        } else {
            super.playSound(MySoundEvent.BUBBLE_POP)
        }
    }

    fun setAudioFocusAllowed(allowed: Boolean) {
        audioFocusAllowed = allowed
        if (allowed) resumeMusic() else pauseMusic()
    }

    companion object {
        private const val POP_DEBOUNCE_MS = 45L
    }
}
