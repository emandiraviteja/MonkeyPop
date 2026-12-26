package com.ravlal.monkeypop.game.input

import android.view.MotionEvent
import android.view.View
import com.ravlal.monkeypop.game.MyGameEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.input.TouchController
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.atomic.AtomicReference

/**
 * Keeps Android touch callbacks lightweight. Game events are drained by the game loop so a
 * fast bubble-pop event burst cannot make the UI thread wait on the engine's event lock.
 */
class InputController(private val game: Game) : TouchController() {

    private val shootThreshold = game.screenHeight * 4 / 5f - game.pixelFactor * 500
    @Volatile var shotInFlight = false
    @Volatile var isSwapTap: ((x: Float, y: Float) -> Boolean)? = null
    private val pendingAim = AtomicReference<AimState?>(null)
    // One player command per update. Do not replay a burst on later shots.
    private val command = AtomicReference<(() -> Unit)?>(null)
    private val pendingActions = ArrayBlockingQueue<() -> Unit>(MAX_PENDING_ACTIONS)
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var aimGestureActive = false
    private var swapTapActive = false
    private var lastAimX = 0f
    private var lastAimY = 0f

    fun switchBubble() {
        submitCommand { game.gameEngine.onGameEvent(MyGameEvent.SWITCH_BUBBLE) }
    }

    fun submitCommand(action: () -> Unit) {
        if (!shotInFlight && !aimGestureActive) command.compareAndSet(null, action)
    }

    fun cancelGesture() {
        activePointerId = MotionEvent.INVALID_POINTER_ID
        aimGestureActive = false
        swapTapActive = false
        command.set(null)
        pendingAim.set(AimState(lastAimX, lastAimY, false))
    }

    /** Queue game-owned work such as booster activation; call from any UI callback. */
    fun postToGameThread(action: () -> Unit): Boolean = enqueue(action)

    /** Called at the start of the engine update, before the player bubble is updated. */
    fun drainPendingInput(allowInput: Boolean) {
        val action = command.getAndSet(null)
        if (!allowInput) {
            pendingAim.set(null)
            mTouching = false
            return
        }
        pendingAim.getAndSet(null)?.let { aim ->
            mXDown = aim.x
            mYDown = aim.y
            mTouching = aim.touching
        }

        for (index in 0 until MAX_ACTIONS_PER_FRAME) {
            val pending = pendingActions.poll() ?: break
            pending()
        }
        action?.invoke()
    }

    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(event.actionIndex)
                val x = event.getX(event.actionIndex).coerceIn(0f, game.screenWidth.toFloat())
                val y = event.getY(event.actionIndex).coerceIn(0f, game.screenHeight.toFloat())
                lastAimX = x
                lastAimY = y
                val canAim = !shotInFlight && y < shootThreshold
                aimGestureActive = canAim
                swapTapActive = !shotInFlight && !canAim && isSwapTap?.invoke(x, y) == true
                pendingAim.set(AimState(x, y, aimGestureActive))
            }

            MotionEvent.ACTION_POINTER_DOWN -> cancelGesture()
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(activePointerId)
                if (index >= 0) {
                    val x = event.getX(index).coerceIn(0f, game.screenWidth.toFloat())
                    val y = event.getY(index).coerceIn(0f, game.screenHeight.toFloat())
                    lastAimX = x
                    lastAimY = y
                    if (swapTapActive && isSwapTap?.invoke(x, y) != true) {
                        swapTapActive = false
                    }
                    pendingAim.set(AimState(x, y, aimGestureActive && y < shootThreshold))
                }
            }

            MotionEvent.ACTION_UP -> {
                val index = event.findPointerIndex(activePointerId)
                if (index < 0) {
                    cancelGesture()
                    return true
                }
                val x = event.getX(index).coerceIn(0f, game.screenWidth.toFloat())
                val y = event.getY(index).coerceIn(0f, game.screenHeight.toFloat())
                lastAimX = x
                lastAimY = y
                val shouldShoot = aimGestureActive && y < shootThreshold
                val shouldSwap = !shouldShoot && swapTapActive && isSwapTap?.invoke(x, y) == true
                activePointerId = MotionEvent.INVALID_POINTER_ID
                aimGestureActive = false
                swapTapActive = false
                pendingAim.set(AimState(x, y, false))
                if (shouldShoot) {
                    submitCommand {
                        mXUp = x
                        mYUp = y
                        game.gameEngine.onGameEvent(MyGameEvent.SHOOT_BUBBLE)
                    }
                } else if (shouldSwap) {
                    switchBubble()
                }
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(event.actionIndex) == activePointerId) cancelGesture()
            }
            MotionEvent.ACTION_CANCEL -> {
                activePointerId = MotionEvent.INVALID_POINTER_ID
                aimGestureActive = false
                swapTapActive = false
                pendingAim.set(AimState(lastAimX, lastAimY, false))
            }
        }
        return true
    }

    private fun enqueue(action: () -> Unit): Boolean = pendingActions.offer(action)

    private data class AimState(val x: Float, val y: Float, val touching: Boolean)

    companion object {
        private const val MAX_PENDING_ACTIONS = 32
        private const val MAX_ACTIONS_PER_FRAME = 8
    }
}
