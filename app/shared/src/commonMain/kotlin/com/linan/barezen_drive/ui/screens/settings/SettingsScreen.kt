package com.linan.barezen_drive.ui.screens.settings

import com.linan.barezen_drive.ui.component.AppTopBar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.Image
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.linan.barezen_drive.platform.rememberImagePicker
import kotlinx.coroutines.launch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.linan.barezen_drive.ui.glass.GlassCard
import com.linan.barezen_drive.ui.glass.GlassSectionHeader
import com.linan.barezen_drive.ui.theme.LocalPanelAlpha
import com.linan.barezen_drive.platform.openInBrowser
import com.linan.barezen_drive.ui.theme.ThemeMode
import com.linan.barezen_drive.ui.theme.avatarColor
import com.linan.barezen_drive.ui.theme.avatarLetter
import com.linan.barezen_drive.i18n.I18n
import com.linan.barezen_drive.i18n.LocalStrings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Google-style account avatar: a single solid-color circle filled with the
 * stable per-username color, showing the first letter of the name.
 */
@Composable
fun AccountAvatar(username: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .background(color = avatarColor(username), shape = CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            avatarLetter(username),
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** One labeled settings entry row with optional trailing content. */
@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
        // A disclosure row points somewhere; the chevron is what says so. Rows
        // that carry their own control in the trailing slot keep it alone.
        if (onClick != null && trailing == null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    username: String,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    languageMode: Int,
    onLanguageModeChange: (Int) -> Unit,
    accentColor: Color,
    onAccentColorChange: (Color) -> Unit,
    glassBlurEnabled: Boolean,
    onGlassBlurChange: (Boolean) -> Unit,
    glassAlphaPercent: Int,
    onGlassAlphaChange: (Int) -> Unit,
    serverUrl: String,
    ping: suspend () -> Long,
    currentVersion: String,
    checkUpdate: suspend () -> com.linan.barezen_drive.data.update.UpdateStatus,
    registrationOpen: Boolean?,
    /** Applies the change and answers whether the server accepted it. */
    onRegistrationOpenChange: suspend (Boolean) -> Boolean,
    wallpaperEnabled: Boolean,
    onWallpaperToggle: (Boolean) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onOpenSource: () -> Unit,
    onOpenUsers: () -> Unit = {},
    /** Instance owner: the user-management row is hidden for everyone else. */
    isOwner: Boolean = false,
    onOpenShareManager: () -> Unit,
    /** WebDAV app passwords. Defaults to a no-op so the screen still builds for
     *  callers that do not navigate; App.kt supplies the real push. */
    onOpenWebdavTokens: () -> Unit = {},
    onOpenStorageConsole: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onOpenArchive: () -> Unit = {},
    onLogout: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    // Inline (not a toast): a rejected setting silently reverting is exactly
    // the case a disappearing message cannot explain.
    var registrationError by remember { mutableStateOf<String?>(null) }
    var showAccountInfo by remember { mutableStateOf(false) }
    // Sign-out drops the session and forces re-entry of credentials; confirm
    // first so a stray tap cannot trigger it.
    var confirmLogout by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = LocalPanelAlpha.current),
        topBar = {
            AppTopBar(
                title = { Text(LocalStrings.current.tabSettings) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = LocalStrings.current.actionBack,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .verticalScroll(rememberScrollState()),
        ) {
            GlassSectionHeader(LocalStrings.current.settingsAccount)
            GlassCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAccountInfo = true }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccountAvatar(username)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(username.ifBlank { LocalStrings.current.notSignedIn }, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        LocalStrings.current.accountTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(onClick = { confirmLogout = true }) { Text(LocalStrings.current.actionSignOut) }
            }
            }

            GlassSectionHeader(LocalStrings.current.settingsAppearance)
            GlassCard {
            SettingsRow(title = LocalStrings.current.settingsTheme, subtitle = LocalStrings.current.themeModeHint) {
                SingleChoiceSegmentedButtonRow {
                    val modes = listOf(
                        Triple(LocalStrings.current.themeLight, 0, ThemeMode.LIGHT),
                        Triple(LocalStrings.current.themeDark, 1, ThemeMode.DARK),
                        Triple(LocalStrings.current.themeSystem, 2, ThemeMode.SYSTEM),
                    )
                    modes.forEachIndexed { index, modeSpec ->
                        val (label, _, mode) = modeSpec
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                        ) { Text(label) }
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SettingsRow(title = LocalStrings.current.settingsLanguage, subtitle = LocalStrings.current.languageModeHint) {
                var languageOpen by remember { mutableStateOf(false) }
                val languageLabels = listOf(
                    LocalStrings.current.languageSystem,
                    LocalStrings.current.languageChinese,
                    LocalStrings.current.languageEnglish,
                )
                ExposedDropdownMenuBox(
                    expanded = languageOpen,
                    onExpandedChange = { languageOpen = it },
                    modifier = Modifier.width(140.dp),
                ) {
                    OutlinedTextField(
                        value = languageLabels.getOrElse(languageMode) { languageLabels[0] },
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium,
                        shape = MaterialTheme.shapes.small,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(languageOpen)
                        },
                        modifier = Modifier.menuAnchor().width(140.dp),
                    )
                    DropdownMenu(
                        expanded = languageOpen,
                        onDismissRequest = { languageOpen = false },
                    ) {
                        languageLabels.forEachIndexed { index, label ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    onLanguageModeChange(index)
                                    languageOpen = false
                                },
                            )
                        }
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SettingsRow(
                title = LocalStrings.current.settingsAccentColor,
                subtitle = LocalStrings.current.pickAccentColor,
            )
            // Full-width block BELOW the title row - putting the swatches in
            // the row's trailing slot squeezes them against the labels.
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AccentSwatches.forEach { swatch ->
                    val selected = accentColor == swatch
                    val ringColor = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .drawBehind {
                                if (selected) {
                                    drawCircle(
                                        ringColor,
                                        radius = size.minDimension / 2 + 3.dp.toPx(),
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            }
                            .background(color = swatch, shape = CircleShape)
                            .clickable {
                                onAccentColorChange(swatch)
                            },
                        contentAlignment = Alignment.Center,
                    ) {}
                }
            }
            }

            GlassSectionHeader(LocalStrings.current.glassBottomBar)
            GlassCard {
            SettingsRow(
                title = LocalStrings.current.blurEffect,
                subtitle = LocalStrings.current.glassBottomBarOffHint,
                trailing = {
                    Switch(checked = glassBlurEnabled, onCheckedChange = onGlassBlurChange)
                },
            )
            SettingsRow(
                title = LocalStrings.current.surfaceOpacity,
                subtitle = LocalStrings.current.panelAlphaHint,
            ) {
                Text(
                    "$glassAlphaPercent%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = glassAlphaPercent.toFloat(),
                onValueChange = { onGlassAlphaChange(it.toInt().coerceIn(30, 91)) },
                valueRange = 30f..91f,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
            }

            GlassSectionHeader(LocalStrings.current.settingsWallpaper)
            GlassCard {
            SettingsRow(
                title = LocalStrings.current.wallpaperBackground,
                subtitle = LocalStrings.current.wallpaperHint,
                trailing = {
                    Switch(
                        checked = wallpaperEnabled,
                        onCheckedChange = onWallpaperToggle,
                    )
                },
            )
            if (wallpaperEnabled) {
                SettingsRow(
                    title = LocalStrings.current.pickWallpaper,
                    subtitle = LocalStrings.current.thumbnailAutoCompressHint,
                    onClick = onPickWallpaper,
                    trailing = { Icon(Icons.Default.Wallpaper, contentDescription = null) },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onClearWallpaper) { Text(LocalStrings.current.clearWallpaper) }
                }
            }
            }

            // The section header is no longer owner-only, because the
            // mount-password row applies to every account. The other two rows
            // stay gated: they used to be listed for everyone, so a guest tapped
            // "用户管理" and got a page whose whole content was a red 403 line -
            // permission was checked after the navigation, not before it.
            GlassSectionHeader(LocalStrings.current.settingsServer)
            GlassCard {
                SettingsRow(
                    title = LocalStrings.current.storageConsoleSettings,
                    subtitle = LocalStrings.current.storageConsoleSettingsDesc,
                    onClick = onOpenStorageConsole,
                    trailing = { Icon(Icons.Default.Cloud, contentDescription = null) },
                )
                if (isOwner) {
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        title = LocalStrings.current.userManagement,
                        subtitle = LocalStrings.current.userManagementHint,
                        onClick = onOpenUsers,
                        trailing = { Icon(Icons.Default.Person, contentDescription = null) },
                    )
                    if (registrationOpen != null) {
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        SettingsRow(
                            title = LocalStrings.current.openRegistration,
                            subtitle = if (registrationOpen) LocalStrings.current.openRegistrationOnHint
                            else LocalStrings.current.openRegistrationOffHint,
                            trailing = {
                                // suspend callback, not fire-and-forget: the switch
                                // flips optimistically and the parent rolls it back
                                // when the server says no. Without the result the
                                // rollback was invisible - the switch sprang back and
                                // nothing said why.
                                Switch(
                                    checked = registrationOpen,
                                    onCheckedChange = { next ->
                                        scope.launch {
                                            registrationError =
                                                if (onRegistrationOpenChange(next)) null
                                                else I18n.strings.settingRejected
                                        }
                                    },
                                )
                            },
                        )
                        registrationError?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 16.dp, top = 2.dp),
                            )
                        }
                    }
                }
            }

            GlassSectionHeader(LocalStrings.current.actionShare)
            GlassCard {
            SettingsRow(
                title = LocalStrings.current.shareManagement,
                subtitle = LocalStrings.current.shareManagerSubtitle,
                onClick = onOpenShareManager,
                trailing = { Icon(Icons.Default.Link, contentDescription = null) },
            )
            }

            Spacer(Modifier.height(16.dp))

            GlassSectionHeader(LocalStrings.current.settingsLibrary)
            GlassCard {
                SettingsRow(
                    title = LocalStrings.current.archiveTitle,
                    subtitle = LocalStrings.current.archiveSubtitle,
                    onClick = onOpenArchive,
                    trailing = { Icon(Icons.Default.Archive, contentDescription = null) },
                )
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                SettingsRow(
                    title = LocalStrings.current.trashTitle,
                    subtitle = LocalStrings.current.trashSubtitle,
                    onClick = onOpenTrash,
                    trailing = { Icon(Icons.Default.Delete, contentDescription = null) },
                )
            }

            Spacer(Modifier.height(16.dp))

            GlassSectionHeader(LocalStrings.current.settingsAbout)
            GlassCard {
            UpdateCheckRow(
                currentVersion = currentVersion,
                checkUpdate = checkUpdate,
            )
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SettingsRow(
                title = LocalStrings.current.openSourceNotices,
                subtitle = LocalStrings.current.openSourceComponentsTitle,
                onClick = onOpenSource,
                trailing = { Icon(Icons.Default.Info, contentDescription = null) },
            )

            }

            Spacer(Modifier.height(16.dp))
            GlassCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openInBrowser(GITHUB_PROFILE_URL) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    LocalStrings.current.copyrightHolder,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Default.Code,
                    contentDescription = LocalStrings.current.openGitHubProfile,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            }
            // No bottom-bar spacer: settings is a pushed full page, the floating
            // tab bar is not composed behind it. The 112dp reservation that used
            // to sit here was dead space at the end of the scroll.
        }

        if (showAccountInfo) {
            AccountInfoDialog(
                username = username,
                serverUrl = serverUrl,
                ping = ping,
                onDismiss = { showAccountInfo = false },
            )
        }

        if (confirmLogout) {
            AlertDialog(
                containerColor = MaterialTheme.colorScheme.surface,
                onDismissRequest = { confirmLogout = false },
                title = { Text(LocalStrings.current.actionSignOut) },
                text = { Text(LocalStrings.current.confirmLogoutQuestion) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmLogout = false
                        onLogout()
                    }) { Text(LocalStrings.current.actionSignOut, color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmLogout = false }) { Text(LocalStrings.current.actionCancel) }
                },
            )
        }
    }
}

/**
 * Account info dialog: shows the server address and username used at login.
 * The password is never stored on the client (the server only keeps a BCrypt
 * hash), so it cannot be shown again; the session is kept alive by the tokens.
 */
@Composable
private fun AccountInfoDialog(
    username: String,
    serverUrl: String,
    ping: suspend () -> Long,
    onDismiss: () -> Unit,
) {
    var latency by remember { androidx.compose.runtime.mutableStateOf<Long?>(null) }
    var pingFailed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        runCatching { latency = ping() }.onFailure { pingFailed = true }
    }

    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        onDismissRequest = onDismiss,
        title = { Text(LocalStrings.current.accountInfo) },
        text = {
            Column {
                InfoRow(LocalStrings.current.fieldUsername, username.ifBlank { LocalStrings.current.notSignedIn })
                InfoRow(LocalStrings.current.fieldServerUrl, serverUrl.ifBlank { LocalStrings.current.valueNotSet })
                InfoRow(
                    LocalStrings.current.statusReachable,
                    when {
                        pingFailed -> LocalStrings.current.statusUnreachable
                        latency != null -> "${latency}ms"
                        else -> LocalStrings.current.measuring
                    },
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    LocalStrings.current.passwordPolicyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(LocalStrings.current.actionClose) }
        },
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(92.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

private const val GITHUB_PROFILE_URL = "https://github.com/linanwanttodo"

private val AccentSwatches = listOf(
    Color(0xFF0870E4), // default action blue
    Color(0xFFF27297), // NPatch pink
    Color(0xFF1A7F37), // green
    Color(0xFF8250DF), // purple
    Color(0xFFBC4C00), // orange
    Color(0xFF1B7C83), // teal
    Color(0xFFCF222E), // red
)
