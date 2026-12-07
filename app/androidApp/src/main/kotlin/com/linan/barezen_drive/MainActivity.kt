package com.linan.barezen_drive

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.linan.barezen_drive.data.local.AppPreferences
import com.linan.barezen_drive.platform.installStagedUpdate
import com.linan.barezen_drive.ui.theme.DefaultSeed
import com.linan.barezen_drive.ui.theme.pageBackgroundArgb
import com.linan.barezen_drive.update.UpdateNotifier

class MainActivity : ComponentActivity() {
    // Transfer progress notifications need POST_NOTIFICATIONS from Android 13.
    // The request is best-effort: declining only silences the shade, the
    // in-app transfer centre keeps working.
    private val requestNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    // Album auto-sync reads the MediaStore; Android 13+ splits read access by
    // media type. Declining simply disables auto-sync, the rest of the app
    // keeps working.
    private val requestMediaRead =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onResume() {
        super.onResume()
        AndroidContext.setActivity(this)
    }

    override fun onPause() {
        if (AndroidContext.activity === this) AndroidContext.setActivity(null)
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AndroidContext.init(applicationContext)
        // The window's night mode follows the OS, but this app's light/dark
        // choice is its own setting. Resolve it before the first frame so the
        // status/navigation icons and the cold-start background match the page
        // the user is about to see, not the OS default.
        val prefs = AppPreferences.get()
        val dark = resolveDarkTheme(prefs.themeMode)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ) { dark },
            navigationBarStyle = SystemBarStyle.auto(
                NAV_LIGHT_SCRIM,
                NAV_DARK_SCRIM,
            ) { dark },
        )
        applyWindowBackground(prefs.accentColor, dark)
        forwardTransferTap(intent)
        maybeRequestNotificationPermission()
        maybeRequestMediaReadPermission()

        setContent {
            App()
        }
        // Consume a tapped "update ready" intent only on a fresh launch.
        // removeExtra above cleans the live Intent object, which covers a
        // second onNewIntent on the same instance and a configuration-change
        // recreation - but NOT process death with task restore: the system
        // re-parcels the original Intent from the persisted ActivityRecord,
        // so onCreate runs again with EXTRA_STAGED_APK still in it and the
        // installer would pop without anyone tapping. savedInstanceState !=
        // null is exactly that restore, so leave the extra alone; a genuine
        // later tap arrives through onNewIntent and is consumed there.
        if (savedInstanceState == null) {
            installFromNotification(intent)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The activity is single-top (launchMode in the manifest): taps on a
        // notification while the app is foregrounded arrive here, not in
        // onCreate.
        forwardTransferTap(intent)
        installFromNotification(intent)
    }

    /**
     * Notification tap -> shared deep-link flag. The shared App() watches the
     * flag and pushes the transfer centre; this side only translates the
     * intent extra so navigation stays owned by the common layer.
     */
    private fun forwardTransferTap(intent: Intent?) {
        if (intent?.getBooleanExtra(
                com.linan.barezen_drive.platform.TransferNotifier.EXTRA_OPEN_TRANSFERS,
                false,
            ) == true
        ) {
            com.linan.barezen_drive.platform.TransferDeepLink.request()
        }
    }

    /**
     * A tapped "update ready" notification carries the verified package. This is
     * the only place the installer is launched from the background path, and it
     * happens because the user tapped - which is as far as an app may go.
     */
    private fun installFromNotification(intent: Intent?) {
        val path = intent?.getStringExtra(UpdateNotifier.EXTRA_STAGED_APK) ?: return
        // Consume the extra: the same intent object is re-delivered when this
        // activity is (re)created, and the installer must pop exactly once per
        // tap, not once per recreation.
        intent.removeExtra(UpdateNotifier.EXTRA_STAGED_APK)
        // The tap consumes the staged marker even when the installer does not
        // finish: cancelling Android's confirmation is not an install, and a
        // marker left behind would make the next pass skip this release for
        // good. Re-downloading it tomorrow is the cheaper mistake. Once the
        // install actually completes the version check agrees and stages
        // nothing anyway.
        AppPreferences.get().stagedUpdateVersion = ""
        // The file can be gone (cleaned up, or the app was reinstalled); the
        // marker is already cleared above so the next pass fetches it again.
        installStagedUpdate(path)
        UpdateNotifier.clear()
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        // One prompt per install: after a denial (and especially a permanent
        // one) the system silently no-ops further automatic requests, so re
        // asking on every launch would only flash a dead dialog. Users grant
        // later through the system settings.
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        if (!granted && !prefs.getBoolean("notifications_asked", false)) {
            prefs.edit().putBoolean("notifications_asked", true).apply()
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun maybeRequestMediaReadPermission() {
        val wanted = when {
            // Android 14 adds the partial-access grant: the user picks which
            // photos to share and VISUAL_USER_SELECTED (only) comes back
            // granted. Treating that as "still missing" would re-prompt with
            // a dialog that can never succeed.
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        val missing = wanted.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        val partialOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ) == PackageManager.PERMISSION_GRANTED
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        if (missing.isNotEmpty() && !partialOk && !prefs.getBoolean("media_read_asked", false)) {
            prefs.edit().putBoolean("media_read_asked", true).apply()
            requestMediaRead.launch(missing.toTypedArray())
        }
    }

    /** In-app theme choice -> dark flag; SYSTEM reads the OS night mode. */
    private fun resolveDarkTheme(mode: Int): Boolean = when (mode) {
        1 -> false
        2 -> true
        else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }

    /**
     * Cold-start window background: the platform theme paints this before
     * Compose draws, and it follows the OS night mode. On a light-OS phone with
     * the app set to dark that was a white flash; paint the exact background
     * the app is about to render instead.
     */
    private fun applyWindowBackground(accent: Int, dark: Boolean) {
        val seed = if (accent != 0) Color(accent) else DefaultSeed
        window.setBackgroundDrawable(
            ColorDrawable(pageBackgroundArgb(seed, dark)),
        )
    }

    private companion object {
        const val PREFS = "permissions"
        // Same scrims androidx.activity uses by default for the three-button
        // navigation fallback on API levels without light navigation icons.
        val NAV_LIGHT_SCRIM = 0xe6FFFFFF.toInt()
        val NAV_DARK_SCRIM = 0x801B1B1B.toInt()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
