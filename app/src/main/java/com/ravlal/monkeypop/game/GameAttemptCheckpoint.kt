package com.ravlal.monkeypop.game

import com.ravlal.monkeypop.game.bubble.BubbleSystemCheckpoint
import com.ravlal.monkeypop.game.player.BubbleQueueCheckpoint
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.Base64

/** Stable, bounded binary representation of a settled gameplay turn. */
data class GameAttemptCheckpoint(
    val level: Int,
    val board: BubbleSystemCheckpoint,
    val queue: BubbleQueueCheckpoint,
    val moves: Int,
    val score: Int,
    val collected: Int,
    val remainingMillis: Long,
    val timedRunning: Boolean,
    val activePlayMillis: Long,
    val challengeResolved: Boolean,
    val challengeInitialMoves: Int,
    val challengeColor: Int,
    val challengeShotLimit: Int,
    val coinOfferAvailable: Boolean,
    val adOfferAvailable: Boolean
)

object GameAttemptCheckpointCodec {
    private const val VERSION = 2
    private const val MAX_ROWS = 128
    private const val MAX_QUEUE = 4096
    private const val MAX_BYTES = 180 * 1024

    fun encode(value: GameAttemptCheckpoint): String {
        val bytes = ByteArrayOutputStream().use { buffer ->
            DataOutputStream(buffer).use { out ->
                out.writeInt(VERSION)
                out.writeInt(value.level)
                out.writeInt(value.board.rows.size)
                out.writeInt(value.board.root)
                out.writeInt(value.board.mechanicShots)
                out.writeBoolean(value.board.gravityMovesDown)
                out.writeFloat(value.board.gravityOffset)
                out.writeInt(value.board.gateOpenIndex)
                out.writeInt(value.board.relayOffset)
                out.writeInt(value.board.keysRemaining)
                out.writeBoolean(value.board.keyGateOpened)
                out.writeInt(value.board.launcherStop)
                out.writeInt(value.board.sapNonPopStreak)
                out.writeBoolean(value.board.sapLastShotPopped)
                value.board.rows.forEach { row ->
                    require(row.size == 11)
                    row.forEach { cell ->
                        out.writeByte(cell.kind); out.writeByte(cell.color); out.writeInt(cell.flags)
                        out.writeBoolean(cell.discover); out.writeBoolean(cell.decoyRevealed)
                    }
                }
                out.writeInt(value.queue.colors.size)
                value.queue.colors.forEach { out.writeByte(it) }
                out.writeInt(value.queue.remaining)
                out.writeInt(value.queue.lastPoppedColor)
                val strategy = value.queue.strategyState
                out.writeInt(strategy.recent.size)
                strategy.recent.forEach { out.writeByte(it) }
                strategy.lastSelected.forEach(out::writeInt)
                out.writeInt(strategy.selections); out.writeInt(strategy.shots); out.writeInt(strategy.successful)
                out.writeInt(strategy.successStreak); out.writeInt(strategy.missStreak)
                out.writeLong(strategy.totalShotMillis); out.writeInt(strategy.initialOccupied)
                out.writeInt(strategy.nearMissColor); out.writeInt(strategy.nearMissSelections)
                out.writeLong(strategy.randomState)
                out.writeInt(value.moves); out.writeInt(value.score); out.writeInt(value.collected)
                out.writeLong(value.remainingMillis); out.writeBoolean(value.timedRunning)
                out.writeLong(value.activePlayMillis); out.writeBoolean(value.challengeResolved)
                out.writeInt(value.challengeInitialMoves); out.writeInt(value.challengeColor)
                out.writeInt(value.challengeShotLimit); out.writeBoolean(value.coinOfferAvailable)
                out.writeBoolean(value.adOfferAvailable)
            }
            buffer.toByteArray()
        }
        require(bytes.size <= MAX_BYTES) { "Checkpoint exceeds size limit" }
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun decode(payload: String, expectedLevel: Int): GameAttemptCheckpoint {
        require(payload.length <= MAX_BYTES * 2) { "Checkpoint exceeds size limit" }
        val bytes = Base64.getDecoder().decode(payload)
        require(bytes.isNotEmpty() && bytes.size <= MAX_BYTES)
        return DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            require(input.readInt() == VERSION) { "Unsupported checkpoint version" }
            val level = input.readInt()
            require(level == expectedLevel && level > 0)
            val rowCount = input.readInt()
            require(rowCount in 1..MAX_ROWS)
            val root = input.readInt(); val shots = input.readInt(); val gravityDown = input.readBoolean()
            val gravityOffset = input.readFloat(); val gate = input.readInt(); val relay = input.readInt()
            val keys = input.readInt(); val gateOpened = input.readBoolean(); val launcherStop = input.readInt()
            val sapNonPopStreak = input.readInt(); val sapLastShotPopped = input.readBoolean()
            val rows = List(rowCount) {
                List(11) {
                    val kind = input.readUnsignedByte(); val color = input.readUnsignedByte(); val flags = input.readInt()
                    val discover = input.readBoolean(); val revealed = input.readBoolean()
                    require(kind in 0..7 && color in 0..12 && flags >= 0)
                    com.ravlal.monkeypop.game.bubble.BubbleCheckpointCell(kind, color, flags, discover, revealed)
                }
            }
            val count = input.readInt(); require(count in 0..MAX_QUEUE)
            val colors = List(count) { input.readUnsignedByte() }
            require(colors.all { it in 0..5 })
            val remaining = input.readInt(); val last = input.readInt()
            val recentCount = input.readInt(); require(recentCount in 0..4)
            val recent = List(recentCount) { input.readUnsignedByte() }
            val lastSelected = IntArray(6) { input.readInt() }
            val selections = input.readInt(); val providerShots = input.readInt(); val successful = input.readInt()
            val successStreak = input.readInt(); val missStreak = input.readInt()
            val totalShotMillis = input.readLong(); val initialOccupied = input.readInt()
            val nearMissColor = input.readInt(); val nearMissSelections = input.readInt()
            val randomState = input.readLong(); require(randomState != 0L)
            val moves = input.readInt(); val score = input.readInt(); val collected = input.readInt()
            val remainingMillis = input.readLong(); val timedRunning = input.readBoolean()
            val activePlayMillis = input.readLong(); val challengeResolved = input.readBoolean()
            val initialMoves = input.readInt(); val challengeColor = input.readInt(); val shotLimit = input.readInt()
            val coinOffer = input.readBoolean(); val adOffer = input.readBoolean()
            require(input.available() == 0 && root in -64..rowCount && shots >= 0 && gravityOffset.isFinite())
            require(remaining >= 0 && last in -1..5 && moves >= 0 && score >= 0 && collected >= 0)
            require(remainingMillis >= 0 && activePlayMillis >= 0 && initialMoves >= 0 && launcherStop in 0..5)
            require(sapNonPopStreak >= 0)
            require(challengeColor in -1..5 && shotLimit >= 0)
            val board = BubbleSystemCheckpoint(rows, root, shots, gravityDown, gravityOffset, gate, relay,
                keys, gateOpened, launcherStop, sapNonPopStreak, sapLastShotPopped)
            val provider = com.ravlal.monkeypop.game.player.SmartBallProviderCheckpoint(
                recent, lastSelected, selections, providerShots, successful, successStreak, missStreak,
                totalShotMillis, initialOccupied, nearMissColor, nearMissSelections, randomState
            )
            GameAttemptCheckpoint(level, board, BubbleQueueCheckpoint(colors, remaining, last, provider), moves,
                score, collected, remainingMillis, timedRunning, activePlayMillis, challengeResolved,
                initialMoves, challengeColor, shotLimit, coinOffer, adOffer)
        }
    }
}
