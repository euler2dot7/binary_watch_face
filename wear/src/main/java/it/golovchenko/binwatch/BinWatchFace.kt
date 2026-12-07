package it.golovchenko.binwatch

import android.content.*
import android.graphics.*
import android.graphics.Typeface.NORMAL
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import android.support.wearable.watchface.CanvasWatchFaceService
import android.support.wearable.watchface.WatchFaceService
import android.support.wearable.watchface.WatchFaceStyle
import android.view.SurfaceHolder
import android.view.WindowInsets
import it.golovchenko.binwatch.DigitalWatchFaceWearableConfigActivity.Companion.BATTERY
import it.golovchenko.binwatch.DigitalWatchFaceWearableConfigActivity.Companion.GREEN
import it.golovchenko.binwatch.DigitalWatchFaceWearableConfigActivity.Companion.PREF
import java.lang.ref.WeakReference
import java.util.*
import java.util.Calendar.*

class BinWatchFace : CanvasWatchFaceService() {

    companion object {
        private const val INTERACTIVE_UPDATE_RATE_MS = 1000
        private const val MSG_UPDATE_TIME = 0
        private const val BATTERY_REFRESH_MS = 60_000L
        /** How far (in pixels) the face may drift in ambient mode on screens that need burn-in protection. */
        private const val BURN_IN_SHIFT_PX = 4

        /** Balanced ternary: digits +, 0, - for 1, 0, -1. */
        private fun toBalancedTernary(n: Int): String {
            if (n == 0) return ""
            val sb = StringBuilder()
            var v = n
            while (v != 0) {
                when (Math.floorMod(v, 3)) {
                    0 -> { sb.append('0'); v /= 3 }
                    1 -> { sb.append('+'); v = (v - 1) / 3 }
                    else -> { sb.append('-'); v = (v + 1) / 3 }
                }
            }
            return sb.reverse().toString()
        }

        private fun convert(n: Int, binary: Boolean) =
            if (binary) Integer.toBinaryString(n) else toBalancedTernary(n)

        /** Every string the face can show, built once: index is the value. */
        private class Digits(binary: Boolean) {
            val hours = Array(12) { convert(it, binary).padStart(if (binary) 4 else 3, '0') }
            val sixty = Array(60) { convert(it, binary).padStart(if (binary) 6 else 5, '0') }
            val battery = Array(101) { "${convert(it, binary)}%".padStart(if (binary) 7 else 5, '0') }
            /** What centring measures: the real text in binary, zeros of the same length in ternary (as before). */
            val measureHours = if (binary) null else "0".repeat(3)
            val measureSixty = if (binary) null else "0".repeat(5)
        }
    }

    override fun onCreateEngine(): Engine = Engine()

    private class EngineHandler(reference: BinWatchFace.Engine) : Handler(Looper.getMainLooper()) {
        private val mWeakReference: WeakReference<BinWatchFace.Engine> = WeakReference(reference)

        override fun handleMessage(msg: Message) {
            mWeakReference.get()?.apply {
                if (msg.what == MSG_UPDATE_TIME) handleUpdateTimeMessage()
            }
        }
    }

    var humanTimeCount = 0
    private lateinit var fontFace: Typeface

    inner class Engine : CanvasWatchFaceService.Engine() {
        private lateinit var mCalendar: Calendar
        private var mRegisteredTimeZoneReceiver = false
        private lateinit var mHourPaint: Paint
        private lateinit var mCenterPaint: Paint
        private lateinit var mSecondsPaint: Paint
        private lateinit var mBatteryPaint: Paint
        private lateinit var fields: List<Paint>
        private var mLowBitAmbient: Boolean = false
        private var mBurnInProtection: Boolean = false
        private var mAmbient: Boolean = false
        private var mShowBatt: Boolean = false
        private var mIsGreen: Boolean = false

        /** The binary app shows binary, the ternary app balanced ternary: fixed by the build. */
        private val mBinRep = BuildConfig.APPLICATION_ID.contains("binwatch")
        private val digits = Digits(mBinRep)

        private var batteryLevel = 0
        private var batteryReadAt = Long.MIN_VALUE / 2

        /** Text bounds by paint and text; cleared when the text size changes. */
        private val boundsCache = HashMap<Paint, HashMap<String, Rect>>()

        private val mUpdateTimeHandler: Handler = EngineHandler(this)

        private val mTimeZoneReceiver: BroadcastReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                mCalendar.timeZone = TimeZone.getDefault()
                invalidate()
            }
        }

        private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { pref, key ->
            if (key == GREEN) {
                mIsGreen = pref?.getBoolean(GREEN, false) ?: false
                applyColour()
            } else if (key == BATTERY) {
                mShowBatt = pref?.getBoolean(BATTERY, true) ?: false
            }
        }

        override fun onCreate(holder: SurfaceHolder) {
            super.onCreate(holder)

            with(getSharedPreferences(PREF, Context.MODE_PRIVATE)) {
                mShowBatt = getBoolean(BATTERY, true)
                mIsGreen = getBoolean(GREEN, false)
                registerOnSharedPreferenceChangeListener(prefListener)
            }

            setWatchFaceStyle(
                WatchFaceStyle
                    .Builder(this@BinWatchFace)
                    .setAcceptsTapEvents(true)
                    .build()
            )

            mCalendar = Calendar.getInstance()

            fontFace = Typeface.create(ResourcesCompat.getFont(applicationContext, R.font.dig), NORMAL)
            mHourPaint = initTextPaint()
            mCenterPaint = initTextPaint()
            mSecondsPaint = initTextPaint()
            mBatteryPaint = initTextPaint()

            fields = listOf(mHourPaint, mCenterPaint, mSecondsPaint, mBatteryPaint)
        }

        private fun initTextPaint(): Paint = Paint().apply {
            typeface = fontFace
            isAntiAlias = true
            color = ContextCompat.getColor(applicationContext, R.color.digital_text)
        }

        private fun applyColour() {
            val colour = if (mIsGreen && !mAmbient) Color.GREEN else Color.WHITE
            fields.forEach { it.color = colour }
        }

        override fun onDestroy() {
            try {
                getSharedPreferences(PREF, Context.MODE_PRIVATE)
                    .unregisterOnSharedPreferenceChangeListener(prefListener)
            } catch (ignored: Exception) {
            }
            mUpdateTimeHandler.removeMessages(MSG_UPDATE_TIME)
            super.onDestroy()
        }

        override fun onPropertiesChanged(properties: Bundle) {
            super.onPropertiesChanged(properties)
            mLowBitAmbient = properties.getBoolean(WatchFaceService.PROPERTY_LOW_BIT_AMBIENT, false)
            mBurnInProtection = properties.getBoolean(WatchFaceService.PROPERTY_BURN_IN_PROTECTION, false)
        }

        override fun onTimeTick() {
            super.onTimeTick()
            invalidate()
        }

        override fun onAmbientModeChanged(inAmbientMode: Boolean) {
            super.onAmbientModeChanged(inAmbientMode)
            mAmbient = inAmbientMode

            if (mLowBitAmbient) fields.forEach { it.isAntiAlias = !inAmbientMode }
            applyColour()
            updateTimer()
        }

        override fun onTapCommand(tapType: Int, x: Int, y: Int, eventTime: Long) {
            if (tapType == WatchFaceService.TAP_TYPE_TAP) humanTimeCount = 3
            invalidate()
        }

        /** The battery changes slowly: ask the system at most once a minute. */
        private fun getBatteryLevel(): Int {
            val now = SystemClock.elapsedRealtime()
            if (now - batteryReadAt >= BATTERY_REFRESH_MS) {
                batteryReadAt = now
                val status: Intent? = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                if (level >= 0 && scale > 0) batteryLevel = (level * 100 / scale).coerceIn(0, 100)
            }
            return batteryLevel
        }

        private fun bounds(paint: Paint, text: String, cache: Boolean = true): Rect {
            if (!cache) return Rect().also { paint.getTextBounds(text, 0, text.length, it) }
            return boundsCache.getOrPut(paint) { HashMap() }.getOrPut(text) {
                Rect().also { paint.getTextBounds(text, 0, text.length, it) }
            }
        }

        private fun drawField(
            canvas: Canvas,
            bounds: Rect,
            textPaint: Paint,
            text: String,
            measure: String?,
            amb: Float,
            nAmb: Float,
            bat: Boolean = false,
            real: Boolean = false,
            cache: Boolean = true
        ) {
            val textBounds = bounds(textPaint, measure ?: text, cache)

            val textX = Math.abs(bounds.centerX() - textBounds.centerX()).toFloat()
            val textY = Math.abs(bounds.centerY() - textBounds.centerY() + (if (mAmbient) amb else nAmb) * textBounds.centerY())

            canvas.drawText(text, textX, textY, textPaint)
            if (bat) {
                val level = getBatteryLevel()
                val batteryText = if (real) "$level%" else digits.battery[level]
                val b = bounds(mBatteryPaint, batteryText)
                val textBX = Math.abs(bounds.centerX() + textBounds.width() / 2 - b.width() + b.centerY()).toFloat()
                val textBY = Math.abs(textY - 3 * b.centerY())
                canvas.drawText(batteryText, textBX, textBY, mBatteryPaint)
            }
        }

        override fun onDraw(canvas: Canvas, bounds: Rect) {
            canvas.drawColor(Color.BLACK)

            if (mAmbient) humanTimeCount = 0
            mCalendar.timeInMillis = System.currentTimeMillis()

            // OLED screens: move the whole face a few pixels each minute so no pixel stays lit for long
            val shifted = mAmbient && mBurnInProtection
            if (shifted) {
                val m = mCalendar.get(MINUTE)
                canvas.save()
                canvas.translate(
                    ((m % 3) - 1) * BURN_IN_SHIFT_PX.toFloat(),
                    (((m / 3) % 3) - 1) * BURN_IN_SHIFT_PX.toFloat()
                )
            }

            if (humanTimeCount <= 0)
                drawField(canvas, bounds, mHourPaint, digits.hours[mCalendar.get(HOUR)], digits.measureHours, 1.5F, 2.5F)

            val human = humanTimeCount > 0
            val centerText = if (human)
                String.format(Locale.ROOT, "%d:%02d:%02d", mCalendar.get(HOUR_OF_DAY), mCalendar.get(MINUTE), mCalendar.get(SECOND))
            else digits.sixty[mCalendar.get(MINUTE)]

            drawField(
                canvas, bounds, mCenterPaint, centerText, if (human) null else digits.measureSixty, -1.5F, 0F,
                mShowBatt && (mAmbient || human), human, cache = !human
            )

            if (!mAmbient && !human) {
                drawField(
                    canvas, bounds, mSecondsPaint, digits.sixty[mCalendar.get(SECOND)], digits.measureSixty,
                    -2.5F, -2.5F, mShowBatt
                )
            } else humanTimeCount--

            if (shifted) canvas.restore()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)

            if (visible) {
                registerReceiver()
                mCalendar.timeZone = TimeZone.getDefault()
                invalidate()
            } else {
                unregisterReceiver()
            }
            updateTimer()
        }

        private fun registerReceiver() {
            if (mRegisteredTimeZoneReceiver) return
            mRegisteredTimeZoneReceiver = true
            ContextCompat.registerReceiver(
                this@BinWatchFace, mTimeZoneReceiver, IntentFilter(Intent.ACTION_TIMEZONE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }

        private fun unregisterReceiver() {
            if (!mRegisteredTimeZoneReceiver) return
            mRegisteredTimeZoneReceiver = false
            this@BinWatchFace.unregisterReceiver(mTimeZoneReceiver)
        }

        override fun onApplyWindowInsets(insets: WindowInsets) {
            super.onApplyWindowInsets(insets)
            val resources = this@BinWatchFace.resources
            val isRound = insets.isRound

            val textSize =
                resources.getDimension(if (isRound) R.dimen.digital_text_size_round else R.dimen.digital_text_size)
            mHourPaint.textSize = textSize
            mCenterPaint.textSize = textSize
            mSecondsPaint.textSize = textSize
            mBatteryPaint.textSize =
                resources.getDimension(if (isRound) R.dimen.digital_text_size_round_small else R.dimen.digital_text_size_small)
            boundsCache.clear()
            applyColour()
        }

        private fun updateTimer() {
            mUpdateTimeHandler.removeMessages(MSG_UPDATE_TIME)
            if (shouldTimerBeRunning()) mUpdateTimeHandler.sendEmptyMessage(MSG_UPDATE_TIME)
        }

        private fun shouldTimerBeRunning(): Boolean = isVisible && !isInAmbientMode

        fun handleUpdateTimeMessage() {
            invalidate()
            if (shouldTimerBeRunning()) {
                val timeMs = System.currentTimeMillis()
                val delayMs = INTERACTIVE_UPDATE_RATE_MS - timeMs % INTERACTIVE_UPDATE_RATE_MS
                mUpdateTimeHandler.sendEmptyMessageDelayed(MSG_UPDATE_TIME, delayMs)
            }
        }
    }
}
