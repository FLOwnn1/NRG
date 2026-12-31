package com.example.util

import android.content.Context

data class TvOverscanMargins(
    val leftPercent: Int = 0,
    val rightPercent: Int = 0,
    val topPercent: Int = 0,
    val bottomPercent: Int = 0,
) {
    val hasAny: Boolean get() = leftPercent > 0 || rightPercent > 0 || topPercent > 0 || bottomPercent > 0
}

/**
 * Persists independent 4-edge TV overscan margins locally on flash storage so they apply
 * instantaneously from frame 0 across app restarts, offline launches, and TV/TV Box reboots.
 */
object TvOverscanPrefs {
    private const val PREFS_NAME = "nrg_tv_display_prefs"
    private const val KEY_HORIZONTAL = "overscan_horizontal_pct"
    private const val KEY_VERTICAL = "overscan_vertical_pct"
    private const val KEY_LEFT = "overscan_left_pct"
    private const val KEY_RIGHT = "overscan_right_pct"
    private const val KEY_TOP = "overscan_top_pct"
    private const val KEY_BOTTOM = "overscan_bottom_pct"

    fun load(context: Context): TvOverscanMargins {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val fallbackH = prefs.getInt(KEY_HORIZONTAL, 0).coerceIn(0, 25)
        val fallbackV = prefs.getInt(KEY_VERTICAL, 0).coerceIn(0, 25)
        return TvOverscanMargins(
            leftPercent = prefs.getInt(KEY_LEFT, fallbackH / 2).coerceIn(0, 20),
            rightPercent = prefs.getInt(KEY_RIGHT, fallbackH - fallbackH / 2).coerceIn(0, 20),
            topPercent = prefs.getInt(KEY_TOP, fallbackV / 2).coerceIn(0, 20),
            bottomPercent = prefs.getInt(KEY_BOTTOM, fallbackV - fallbackV / 2).coerceIn(0, 20),
        )
    }

    fun save(context: Context, margins: TvOverscanMargins) {
        val safeL = margins.leftPercent.coerceIn(0, 20)
        val safeR = margins.rightPercent.coerceIn(0, 20)
        val safeT = margins.topPercent.coerceIn(0, 20)
        val safeB = margins.bottomPercent.coerceIn(0, 20)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (
            prefs.getInt(KEY_LEFT, -1) == safeL &&
            prefs.getInt(KEY_RIGHT, -1) == safeR &&
            prefs.getInt(KEY_TOP, -1) == safeT &&
            prefs.getInt(KEY_BOTTOM, -1) == safeB
        ) {
            return
        }
        // Use commit() so margins survive immediate power-off / reboot of TV boxes
        prefs.edit()
            .putInt(KEY_LEFT, safeL)
            .putInt(KEY_RIGHT, safeR)
            .putInt(KEY_TOP, safeT)
            .putInt(KEY_BOTTOM, safeB)
            .putInt(KEY_HORIZONTAL, (safeL + safeR).coerceIn(0, 25))
            .putInt(KEY_VERTICAL, (safeT + safeB).coerceIn(0, 25))
            .commit()
    }
}
