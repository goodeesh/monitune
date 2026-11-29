package com.goodeesh.monitune.display

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log

/** Shared persisted state and control for the Force Landscape lock. */
object OrientationLock {
    private const val TAG = "OrientationLock"
    private const val PREFS = "monitune_orientation"
    private const val KEY_ENABLED = "enabled"

    /**
     * The rotation settings as they were before the lock was applied, and
     * whether they are currently saved. A reset restores these instead of
     * forcing auto-rotate on, so a user who keeps rotation locked gets the lock
     * back; clearing the flag makes a second reset a no-op.
     */
    private const val KEY_APPLIED = "rotation_saved_applied"
    private const val KEY_SAVED_ACCELEROMETER = "saved_accelerometer_rotation"
    private const val KEY_SAVED_USER_ROTATION = "saved_user_rotation"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    /**
     * Clears the enabled pref and stops the overlay service: the cheap half of
     * [release], safe to call on the main thread.
     */
    fun detachOverlay(context: Context) {
        setEnabled(context, false)
        try {
            context.stopService(Intent(context, OrientationOverlayService::class.java))
        } catch (e: Throwable) {
            Log.w(TAG, "stopService failed: ${e.message}")
        }
    }

    /**
     * Persists landscape rotation settings. The previous values are captured
     * once, before the first change, through Settings.System when "Modify
     * system settings" is granted, and through the privileged shell otherwise.
     * A lock whose values cannot be read is not applied, so no reset path can
     * leave the device stuck in landscape. Returns true when the lock is in
     * effect.
     */
    @Synchronized
    fun applyRotationSettings(context: Context, landscape: Boolean): Boolean {
        if (!landscape) {
            restoreRotationSettings(context)
            return false
        }
        return try {
            captureRotationSettings(context)
            if (!prefs(context).getBoolean(KEY_APPLIED, false)) {
                Log.w(TAG, "Rotation lock not applied: the current settings cannot be read")
                return false
            }
            writeRotation(context, 0, 1)
        } catch (e: Throwable) {
            Log.w(TAG, "applyRotationSettings failed: ${e.message}")
            false
        }
    }

    /**
     * Puts the rotation settings back to what they were before Force Landscape
     * was applied. A no-op when nothing was captured or it was already restored,
     * so reset paths can call it more than once safely, from any thread.
     */
    @Synchronized
    fun restoreRotationSettings(context: Context) {
        val p = prefs(context)
        if (!p.getBoolean(KEY_APPLIED, false)) return
        if (!p.contains(KEY_SAVED_ACCELEROMETER) || !p.contains(KEY_SAVED_USER_ROTATION)) {
            // Never guess the user's settings: drop the flag instead of writing 1/0.
            Log.e(TAG, "Rotation marked applied but the saved values are gone; clearing")
            p.edit().putBoolean(KEY_APPLIED, false).apply()
            return
        }
        try {
            val accel = p.getInt(KEY_SAVED_ACCELEROMETER, 1)
            val user = p.getInt(KEY_SAVED_USER_ROTATION, 0)
            if (!writeRotation(context, accel, user)) {
                Log.w(TAG, "Rotation not restored: no writable settings path")
                return
            }
            p.edit()
                .putBoolean(KEY_APPLIED, false)
                .remove(KEY_SAVED_ACCELEROMETER)
                .remove(KEY_SAVED_USER_ROTATION)
                .apply()
        } catch (e: Throwable) {
            Log.w(TAG, "restoreRotationSettings failed: ${e.message}")
        }
    }

    /** Records the user's rotation settings once, before the lock changes them. */
    private fun captureRotationSettings(context: Context) {
        val p = prefs(context)
        if (p.getBoolean(KEY_APPLIED, false)) return
        val (accel, user) = readRotation(context) ?: return
        p.edit()
            .putBoolean(KEY_APPLIED, true)
            .putInt(KEY_SAVED_ACCELEROMETER, accel)
            .putInt(KEY_SAVED_USER_ROTATION, user)
            .apply()
    }

    /** Reads the rotation settings from the system, or the privileged shell. */
    private fun readRotation(context: Context): Pair<Int, Int>? {
        if (Settings.System.canWrite(context)) {
            val cr = context.contentResolver
            return Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 1) to
                Settings.System.getInt(cr, Settings.System.USER_ROTATION, 0)
        }
        val accel = shellSetting(context, "accelerometer_rotation")
        val user = shellSetting(context, "user_rotation")
        if (accel == null || user == null) {
            Log.w(TAG, "Cannot read rotation settings: no settings write access and no usable shell")
            return null
        }
        return accel to user
    }

    private fun shellSetting(context: Context, name: String): Int? =
        ShizukuDisplayManager.runPrivilegedShell(context, "settings get system $name")
            ?.stdout?.trim()?.toIntOrNull()

    /** Writes both rotation values, through Settings.System or the shell. */
    private fun writeRotation(context: Context, accel: Int, user: Int): Boolean {
        if (Settings.System.canWrite(context)) {
            val cr = context.contentResolver
            val okAccel = Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, accel)
            val okUser = Settings.System.putInt(cr, Settings.System.USER_ROTATION, user)
            return okAccel && okUser
        }
        val result = ShizukuDisplayManager.runPrivilegedShell(
            context,
            "settings put system accelerometer_rotation $accel && settings put system user_rotation $user",
        )
        return result?.ok == true
    }

    /**
     * Fully releases the landscape lock: clears the pref, stops the app overlay
     * service, and puts the rotation settings back as they were.
     */
    fun release(context: Context) {
        detachOverlay(context)
        restoreRotationSettings(context)
    }
}
