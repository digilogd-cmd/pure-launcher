package com.pure.launcher.data.model

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.util.Log

enum class FavoriteAppType {
    PHONE,
    MESSAGES,
    CAMERA,
    BROWSER
}

/**
 * PURE 4-Slot Favorite Model.
 * Strict Rule: Geometry (○, □, ◎, ◉) belongs to the spatial slot and NEVER changes into colorful app icons.
 * The label and launch action belong to the assigned app.
 */
data class FavoriteApp(
    val slotIndex: Int,
    val type: FavoriteAppType,
    val name: String,
    val customPackageName: String? = null,
    val customActivityName: String? = null,
    val customUserSerial: Long? = null
) {
    // Backwards compatibility constructor
    constructor(id: String, name: String, type: FavoriteAppType, packageName: String? = null) : this(
        slotIndex = when (type) {
            FavoriteAppType.PHONE -> 0
            FavoriteAppType.MESSAGES -> 1
            FavoriteAppType.CAMERA -> 2
            FavoriteAppType.BROWSER -> 3
        },
        type = type,
        name = name,
        customPackageName = packageName,
        customActivityName = null,
        customUserSerial = null
    )

    val id: String
        get() = "fav_slot_$slotIndex"

    val isCustom: Boolean
        get() = !customPackageName.isNullOrBlank() && !customActivityName.isNullOrBlank()

    fun launch(context: Context): Boolean {
        if (isCustom) {
            val pkg = customPackageName!!
            val act = customActivityName!!

            // 1. Resolve target UserHandle safely
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
            val isExplicitProfile = customUserSerial != null && customUserSerial != 0L
            val targetUser: UserHandle? = if (isExplicitProfile && userManager != null) {
                try {
                    userManager.getUserForSerialNumber(customUserSerial)
                } catch (e: Exception) {
                    null
                }
            } else {
                Process.myUserHandle()
            }

            // If the specified user profile cannot be resolved (e.g. work profile removed/quiet),
            // do NOT fall back to personal profile to prevent cross-profile leakage.
            if (isExplicitProfile && targetUser == null) {
                Log.w(TAG, "Target profile (serial $customUserSerial) unavailable for $pkg/$act")
                return false
            }

            // 2. Primary launch via LauncherApps (profile-aware)
            if (launcherApps != null && targetUser != null) {
                try {
                    val component = ComponentName(pkg, act)
                    if (launcherApps.isActivityEnabled(component, targetUser)) {
                        launcherApps.startMainActivity(component, targetUser, null, null)
                        return true
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "LauncherApps failed to launch custom favorite $pkg/$act for $targetUser", e)
                }
            }

            // 3. Secondary launch only for primary/personal profile if activity changed within same package
            val isPrimaryProfile = targetUser == null || targetUser == Process.myUserHandle()
            if (isPrimaryProfile) {
                // Try explicit component intent
                try {
                    val intent = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_LAUNCHER)
                        component = ComponentName(pkg, act)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                    }
                    context.startActivity(intent)
                    return true
                } catch (e: Exception) {
                    Log.w(TAG, "Explicit Intent failed to launch $pkg/$act", e)
                }

                // If activity name changed in package update, try package launch intent within same package
                try {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                        return true
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Package launch intent failed for $pkg", e)
                }
            }

            // Custom app is uninstalled, disabled, or profile is paused.
            // Restrained behavior: do NOT silently launch an unrelated app or default slot intent.
            // Persisted slot configuration is preserved so it automatically restores when re-enabled.
            Log.w(TAG, "Custom favorite $pkg/$act is currently unavailable.")
            return false
        }

        // Default Fallback Actions
        return try {
            val intent = when (type) {
                FavoriteAppType.PHONE -> Intent(Intent.ACTION_DIAL)
                FavoriteAppType.MESSAGES -> Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_MESSAGING)
                }
                FavoriteAppType.CAMERA -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                FavoriteAppType.BROWSER -> Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com")).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Default intent resolution also failed for type $type", e)
            false
        }
    }

    companion object {
        private const val TAG = "FavoriteApp"

        fun createDefault(slotIndex: Int): FavoriteApp {
            return when (slotIndex) {
                0 -> FavoriteApp(0, FavoriteAppType.PHONE, "Phone")
                1 -> FavoriteApp(1, FavoriteAppType.MESSAGES, "Chat")
                2 -> FavoriteApp(2, FavoriteAppType.CAMERA, "Camera")
                3 -> FavoriteApp(3, FavoriteAppType.BROWSER, "Web")
                else -> FavoriteApp(slotIndex, FavoriteAppType.PHONE, "App")
            }
        }

        /**
         * Serializes a favorite slot configuration into a persistable string.
         * Format: "pkg/act#userSerial|label" or "DEFAULT"
         */
        fun serialize(app: FavoriteApp): String {
            return if (app.isCustom) {
                "${app.customPackageName}/${app.customActivityName}#${app.customUserSerial ?: 0}|${app.name}"
            } else {
                "DEFAULT"
            }
        }

        /**
         * Deserializes a favorite slot string back into FavoriteApp.
         */
        fun deserialize(slotIndex: Int, serialized: String?): FavoriteApp {
            val defaultApp = createDefault(slotIndex)
            if (serialized.isNullOrBlank() || serialized == "DEFAULT") {
                return defaultApp
            }

            return try {
                val parts = serialized.split("|")
                val componentPart = parts[0]
                val customName = parts.getOrNull(1) ?: defaultApp.name

                val slashIndex = componentPart.indexOf('/')
                val hashIndex = componentPart.indexOf('#')

                if (slashIndex > 0) {
                    val pkg = componentPart.substring(0, slashIndex)
                    val act = if (hashIndex > slashIndex) {
                        componentPart.substring(slashIndex + 1, hashIndex)
                    } else {
                        componentPart.substring(slashIndex + 1)
                    }
                    val userSerial = if (hashIndex > slashIndex) {
                        componentPart.substring(hashIndex + 1).toLongOrNull() ?: 0L
                    } else {
                        0L
                    }

                    defaultApp.copy(
                        name = customName,
                        customPackageName = pkg,
                        customActivityName = act,
                        customUserSerial = userSerial
                    )
                } else {
                    defaultApp
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to deserialize favorite slot $slotIndex from '$serialized', using default", e)
                defaultApp
            }
        }
    }
}
