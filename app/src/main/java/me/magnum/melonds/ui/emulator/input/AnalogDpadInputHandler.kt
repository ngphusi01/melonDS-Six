package me.magnum.melonds.ui.emulator.input

import android.view.MotionEvent
import android.view.View
import me.magnum.melonds.common.vibration.TouchVibrator
import me.magnum.melonds.domain.model.Input
import kotlin.math.hypot

/** Cần analog nổi: tâm cần nằm ở nơi ngón tay chạm, hình nút hướng đi theo tâm. */
class AnalogDpadInputHandler(
    private val dpadView: View,
    inputListener: IInputListener,
    enableHapticFeedback: Boolean,
    touchVibrator: TouchVibrator,
) : FeedbackInputHandler(inputListener, enableHapticFeedback, touchVibrator) {

    private var pointerId = MotionEvent.INVALID_POINTER_ID
    private var centerX = 0f
    private var centerY = 0f
    private val pressed = mutableSetOf<Input>()

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        val index = event.actionIndex
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (pointerId == MotionEvent.INVALID_POINTER_ID) {
                    pointerId = event.getPointerId(index)
                    centerX = event.getX(index)
                    centerY = event.getY(index)
                    moveDpad(v)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                val i = event.findPointerIndex(pointerId)
                if (i >= 0) update(v, event.getX(i), event.getY(i))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(index) == pointerId) reset(v)
            }
            MotionEvent.ACTION_CANCEL -> reset(v)
        }
        return true
    }

    private fun update(v: View, x: Float, y: Float) {
        val radius = dpadView.width * 0.4f
        var dx = x - centerX
        var dy = y - centerY
        var distance = hypot(dx, dy)
        if (distance > radius) {
            // Tâm đuổi theo ngón tay để đảo hướng nhanh
            val excess = 1f - radius / distance
            centerX += dx * excess
            centerY += dy * excess
            dx = x - centerX
            dy = y - centerY
            distance = radius
            moveDpad(v)
        }
        val next = mutableSetOf<Input>()
        if (distance > radius * 0.25f) {
            val nx = dx / distance
            val ny = dy / distance
            if (nx > 0.38f) next.add(Input.RIGHT)
            if (nx < -0.38f) next.add(Input.LEFT)
            if (ny > 0.38f) next.add(Input.DOWN)
            if (ny < -0.38f) next.add(Input.UP)
        }
        apply(v, next)
    }

    private fun apply(v: View, next: Set<Input>) {
        (pressed - next).forEach { inputListener.onKeyReleased(it) }
        val added = next - pressed
        added.forEach { inputListener.onKeyPress(it) }
        if (added.isNotEmpty()) performHapticFeedback(v, HapticFeedbackType.KEY_PRESS)
        pressed.clear()
        pressed.addAll(next)
    }

    private fun moveDpad(zone: View) {
        dpadView.translationX = zone.left + centerX - (dpadView.left + dpadView.width / 2f)
        dpadView.translationY = zone.top + centerY - (dpadView.top + dpadView.height / 2f)
    }

    private fun reset(v: View) {
        apply(v, emptySet())
        pointerId = MotionEvent.INVALID_POINTER_ID
        dpadView.translationX = 0f
        dpadView.translationY = 0f
    }
}
