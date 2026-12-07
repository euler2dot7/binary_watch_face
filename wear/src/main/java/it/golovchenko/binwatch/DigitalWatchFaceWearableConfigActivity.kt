package it.golovchenko.binwatch

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView

class DigitalWatchFaceWearableConfigActivity : Activity() {
    companion object {
        const val PREF = "binconf"
        const val GREEN = "green"
        const val BATTERY = "battery"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.config)
        val battery = findViewById<ImageView>(R.id.battery)
        val color_theme = findViewById<ImageView>(R.id.color_theme)
        with(getSharedPreferences(PREF, Context.MODE_PRIVATE)) {
            battery.setImageDrawable(
                resources.getDrawable(
                    if (getBoolean(BATTERY, true))
                        R.drawable.ic_remove_battery
                    else
                        R.drawable.ic_empty_battery
                    , baseContext.theme
                )
            )
            color_theme.setImageDrawable(
                resources.getDrawable(
                    if (getBoolean(GREEN, false))
                        R.drawable.ic_color_lens_white_24dp
                    else
                        R.drawable.ic_color_lens_green_24dp
                    , baseContext.theme
                )
            )
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun onTheme(view: View) {
        with(getSharedPreferences(PREF, Context.MODE_PRIVATE)) {
            edit().putBoolean(GREEN, !getBoolean(GREEN, false)).apply()
        }
        finish()
    }

    @Suppress("UNUSED_PARAMETER")
    fun onBattery(view: View) {
        with(getSharedPreferences(PREF, Context.MODE_PRIVATE)) {
            edit().putBoolean(BATTERY, !getBoolean(BATTERY, true)).apply()
        }
        finish()
    }

    /** A watch has no browser: show the address, to open on a phone or computer. */
    @Suppress("UNUSED_PARAMETER")
    fun onPrivacy(view: View) {
        (view as TextView).apply {
            // short lines, so the round screen does not cut them
            val address = getString(R.string.privacy_policy_url).removePrefix("https://")
            val cut = address.lastIndexOf('/') + 1
            val id = address.substring(cut)
            text = listOf(address.substring(0, cut), id.substring(0, id.length / 2), id.substring(id.length / 2))
                .joinToString("\n")
            textSize = 10f
        }
    }

}
