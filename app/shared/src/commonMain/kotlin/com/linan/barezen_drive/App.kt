package com.linan.barezen_drive

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.ImageBitmap
import com.linan.barezen_drive.core.dto.FileDto
import com.linan.barezen_drive.core.dto.FolderDto
import com.linan.barezen_drive.data.api.AppClient
import com.linan.barezen_drive.data.local.AppPreferences
import com.linan.barezen_drive.data.local.TokenStorage
import com.linan.barezen_drive.data.repo.AuthRepository
import com.linan.barezen_drive.data.upload.UploadManager
import com.linan.barezen_drive.ui.screens.album.AlbumScreen
import com.linan.barezen_drive.ui.screens.files.FilesScreen
import com.linan.barezen_drive.ui.screens.home.HomeScreen
import com.linan.barezen_drive.ui.screens.login.LoginScreen
import com.linan.barezen_drive.ui.screens.preview.PreviewScreen
import com.linan.barezen_drive.ui.screens.settings.OpenSourceScreen
import com.linan.barezen_drive.ui.screens.search.SearchScreen
import com.linan.barezen_drive.ui.screens.settings.SettingsScreen
import com.linan.barezen_drive.ui.screens.settings.WebUpdatePrompt
import com.linan.barezen_drive.ui.screens.settings.WebdavTokensScreen
import com.linan.barezen_drive.ui.screens.settings.StorageConsoleScreen
import com.linan.barezen_drive.ui.screens.transfer.TransferCenterScreen
import com.linan.barezen_drive.ui.screens.settings.UsersScreen
import com.linan.barezen_drive.ui.screens.backup.SyncAlbumsScreen
import com.linan.barezen_drive.ui.media.ThumbnailLoader
import com.linan.barezen_drive.ui.shell.MainShell
import com.linan.barezen_drive.ui.shell.MainTab
import com.linan.barezen_drive.ui.shell.WallpaperLayer
import barezen_drive.app.shared.generated.resources.Res
import barezen_drive.app.shared.generated.resources.barezen_logo_on_white
import com.linan.barezen_drive.ui.AvatarButton
import com.linan.barezen_drive.ui.theme.AppTheme
import com.linan.barezen_drive.ui.theme.DefaultSeed
import com.linan.barezen_drive.ui.theme.LocalCardAlpha
import com.linan.barezen_drive.ui.theme.LocalIsDark
import com.linan.barezen_drive.ui.theme.LocalPanelAlpha
import com.linan.barezen_drive.ui.theme.ThemeMode
import com.linan.barezen_drive.ui.wallpaper.WallpaperImage
import com.linan.barezen_drive.ui.wallpaper.deletePersistedWallpaper
import com.linan.barezen_drive.ui.wallpaper.loadPersistedWallpaper
import com.linan.barezen_drive.ui.wallpaper.rememberWallpaperPicker
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.linan.barezen_drive.platform.isWebPlatform
import com.linan.barezen_drive.platform.evidencePlatform
import com.linan.barezen_drive.platform.applySystemBars
import com.linan.barezen_drive.platform.initialShareToken
import com.linan.barezen_drive.ui.screens.share.ShareScreen
import com.linan.barezen_drive.ui.screens.share.ShareManagerScreen
import com.linan.barezen_drive.ui.screens.trash.TrashScreen
import com.linan.barezen_drive.ui.screens.archive.ArchiveScreen
import com.linan.barezen_drive.i18n.I18n
import com.linan.barezen_drive.i18n.Language
import com.linan.barezen_drive.i18n.LocalStrings
import com.linan.barezen_drive.i18n.stringsFor
import com.linan.barezen_drive.platform.systemLanguageTag
import androidx.compose.ui.ExperimentalComposeUiApi
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Minimal navigation backstack (no navigation library): a list of sealed
 * screens where the last element is the visible one. The three app tabs
 * (recent / files / settings) live in MainShell and are not part of the
 * backstack; only full-screen flows (preview, open-source credits) push.
 * DI is deliberately minimal: ApiClient / repositories / UploadManager are
 * created once inside remember {} at the App root and passed down as
 * constructor parameters.
 */

private sealed interface Screen {
    data object Login : Screen
    data object Main : Screen
    data class Preview(val files: List<FileDto>, val index: Int, val showActions: Boolean = false) : Screen
    data object OpenSource : Screen
    data object ShareManager : Screen
    data class Transfers(val lane: com.linan.barezen_drive.data.transfer.TransferLane) : Screen
    data object Users : Screen
    data object WebdavTokens : Screen
    data object StorageConsole : Screen
    data object Settings : Screen
    data object Trash : Screen
    data object Archive : Screen
    data object BackupAlbums : Screen
}

/** /s/<token> public share entry captured once at startup; null on non-web. */
private val shareEntryToken: String? by lazy { initialShareToken() }

/** How many times the registration probe retries before it gives up and waits
 *  for the settings screen to ask again. */
private const val REGISTRATION_PROBE_ATTEMPTS = 5

private fun themeModeFromIndex(index: Int): ThemeMode = when (index) {
    1 -> ThemeMode.LIGHT
    2 -> ThemeMode.DARK
    else -> ThemeMode.SYSTEM
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun App() {
    // Preferences are read once per composition root; writes go through the
    // same AppPreferences object so every screen sees consistent values.
    val prefs = remember { AppPreferences.get() }
    var themeMode by remember { mutableStateOf(themeModeFromIndex(prefs.themeMode)) }
    var wallpaperEnabled by remember { mutableStateOf(prefs.wallpaperEnabled) }
    var wallpaper by remember { mutableStateOf<WallpaperImage?>(null) }
    var wallpaperBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var username by remember { mutableStateOf(prefs.username) }
    var languageMode by remember { mutableStateOf(prefs.languageMode) }
    // 0 = follow the system, otherwise the user's explicit choice. The resolved
    // language drives both the composition-local lookup used by composables and
    // the process-wide accessor used by non-composable code.
    val language = Language.fromMode(languageMode) ?: Language.fromTag(systemLanguageTag())
    if (I18n.language != language) {
        I18n.set(language)
    }

    // Load the persisted wallpaper (if any) exactly once at startup. Keyed on
    // Unit on purpose: re-running on the wallpaperEnabled toggle re-read the
    // just-cleared image from disk and "revived" the old wallpaper.
    LaunchedEffect(Unit) {
        if (wallpaper == null) {
            wallpaper = loadPersistedWallpaper()
        }
    }
    LaunchedEffect(wallpaper) {
        wallpaperBitmap = wallpaper?.bitmap()
    }

    // Accent seed: the user's pick (settings swatches), else the default blue.
    var accentColor by remember { mutableStateOf(if (prefs.accentColor != 0) Color(prefs.accentColor) else DefaultSeed) }
    var glassBlur by remember { mutableStateOf(prefs.glassBlurEnabled) }
    var albumAutoSync by remember { mutableStateOf(prefs.albumAutoSync) }
    var currentUserId by remember { mutableStateOf<String?>(null) }
    // Whether this account owns the instance. The owner-only settings rows are
    // hidden without it: they used to be offered to every account and answered
    // 403 with a bare red line as the whole page.
    var isOwner by remember { mutableStateOf(false) }
    // Browse-first: the app opens on the main page even signed out; a
    // centered prompt links to login. TokenStorage stays the source of truth.
    var signedIn by remember {
        mutableStateOf(TokenStorage.accessToken != null || TokenStorage.refreshToken != null)
    }
    // The session token as Compose state.
    //
    // The two effects below used to be keyed on TokenStorage.accessToken, which
    // is a plain property read: it is not observable, so the effects only ran
    // when some unrelated recomposition happened to touch that line. Sign in,
    // sign out or switch accounts and `thumbs.clear()` could be skipped - the
    // previous account's thumbnails then stayed on screen, which is both a
    // privacy leak and a串号. Every path that changes the session (login, both
    // sign-out paths) now writes this state explicitly, and the effects key on
    // it, so they cannot miss a change.
    // The refresh token counts too: an expired access token is still a
    // signed-in session, and keying on the access token alone would have
    // left the settings card hidden for anyone whose token had aged out.
    var sessionToken by remember {
        mutableStateOf(TokenStorage.accessToken ?: TokenStorage.refreshToken)
    }
    var syncWifiOnly by remember { mutableStateOf(prefs.syncWifiOnly) }
    var syncChargingOnly by remember { mutableStateOf(prefs.albumSyncChargingOnly) }
    // Held in composition as well as in prefs: the review is offered only while
    // this is false, and dismissing it must take effect immediately (prefs alone
    // is not observable, so it would not recompose the screen).
    var albumBucketsReviewed by remember { mutableStateOf(prefs.albumBucketsReviewed) }
    var glassAlpha by remember { mutableStateOf(prefs.glassAlphaPercent) }
    AppTheme(themeMode = themeMode, seed = accentColor) {
        CompositionLocalProvider(
            LocalStrings provides stringsFor(language),
            LocalPanelAlpha provides (if (wallpaperEnabled || wallpaperBitmap != null) 0.6f else 1f),
            LocalCardAlpha provides (glassAlpha.coerceIn(30, 91) / 100f),
        ) {
        // Theme-colored root: every screen (login included) inherits the correct
        // background instead of the platform default white.
        val scheme = MaterialTheme.colorScheme
        Box(
            Modifier
                .fillMaxSize()
                .background(scheme.background),
        ) {
        // Wallpaper lives at the composition root, not inside MainShell: the
        // pushed screens (settings / transfers / trash / archive / users) are
        // rendered by the backstack below, outside the shell, so a shell-owned
        // layer left them on the flat theme background.
        //
        // No extra scrim here on purpose: every screen paints its own surface
        // at LocalPanelAlpha (0.6 while a wallpaper is set) and that panel is
        // the readability floor. Stacking a root scrim on top of it washed the
        // wallpaper out on the tab pages - the very look the shell layout had
        // before this change.
        if (wallpaperEnabled && wallpaperBitmap != null) {
            WallpaperLayer(wallpaperBitmap)
        }
        // Single instances for the whole app lifetime of the composition. They
        // come from AppClient rather than being built here: the background sync
        // workers use the same two, because a second ApiClient means a second
        // connection pool and a second cache over the same journal directory.
        val api = AppClient.api
        val auth = remember { AuthRepository(api, TokenStorage) }
        val files = AppClient.files
        val uploader = remember { UploadManager(files) }
        val thumbs = remember { ThumbnailLoader(files) }
        // Server-side registration switch: null until the first load answers,
        // which hides the toggle offline and on servers without the endpoint.
        var registrationOpen by remember { mutableStateOf<Boolean?>(null) }
        // Bumped to re-probe (settings screen opened, connectivity changed).
        var registrationProbe by remember { mutableStateOf(0) }
        val scope = rememberCoroutineScope()
        // Re-run whenever the auth token changes: before login both calls
        // fail, and the settings server card reads these - a one-shot probe
        // would leave the registration toggle hidden for the whole session.
        LaunchedEffect(sessionToken) {
            // One call, two answers: who we are, and whether we may manage the
            // instance. The settings rows key off the flag so a guest is never
            // offered a page that can only answer 403.
            val me = files.me().getOrNull()
            currentUserId = me?.id
            isOwner = me?.isOwner == true
            // Logout / account switch: never carry the previous account's
            // thumbnails across (in-memory cache + negative entries).
            thumbs.clear()
        }
        // The registration probe used to be a single shot riding the token
        // effect: one transient failure (slow handshake, connection switch)
        // left it null and the settings toggle vanished for the whole
        // session - the recurring "toggle missing" report. Retry with
        // backoff until the server answers, and re-probe on demand below.
        LaunchedEffect(sessionToken, registrationProbe) {
            // Backoff, because the failure this loop exists to survive is
            // usually not transient: a server older than this endpoint answers
            // 404 forever, and a fixed 5s tick then spends the whole session
            // asking - battery, traffic, and one more request competing with
            // the user's actual work. Give up after a few tries and wait for
            // registrationProbe++ (entering the settings screen), which is the
            // one moment a retry is both wanted and cheap.
            var wait = 2.seconds
            var attempts = 0
            while (true) {
                val open = files.registrationStatus().getOrNull()?.open
                if (open != null) {
                    registrationOpen = open
                    break
                }
                if (!signedIn || files.baseUrl.isBlank()) break
                if (++attempts >= REGISTRATION_PROBE_ATTEMPTS) break
                delay(wait)
                wait = (wait * 2).coerceAtMost(60.seconds)
            }
        }
        // Keep the background album-sync job in step with the stored settings.
        LaunchedEffect(albumAutoSync, syncWifiOnly, syncChargingOnly) {
            com.linan.barezen_drive.platform.MediaSync.apply(albumAutoSync, syncWifiOnly, syncChargingOnly)
        }

        var stack by remember {
            mutableStateOf<List<Screen>>(
                listOf(
                    Screen.Main,
                ),
            )
        }
        // Public share pages bypass login and the tab shell entirely. The
        // token lives in state: "go to app" must be able to leave the share
        // page, and a process-level constant could never be dismissed.
        var shareToken by remember { mutableStateOf(shareEntryToken) }
        if (shareToken != null) {
            Box(Modifier.fillMaxSize().background(scheme.background)) {
                ShareScreen(
                    token = shareToken!!,
                    repo = files,
                    onExit = { shareToken = null },
                )
            }
            return@Box
        }
        var tab by remember { mutableStateOf(MainTab.HOME) }
        var filesPath by remember { mutableStateOf(emptyList<FolderDto>()) }
        // True while the album tab is inside one collection (not the collections
        // landing). Ownership is reported by the screen; the shell only reads it
        // to hand the bottom strip over to the album's own action bar.
        var albumInCollection by remember { mutableStateOf(false) }
        val current = stack.last()
        // Remembered: these are handed to MainShell and all four tabs, and a
        // fresh lambda instance on every App() recomposition meant nothing
        // below could be skipped. `stack` is a delegated mutable state, so the
        // closure reads the current value at call time and stays correct.
        val push: (Screen) -> Unit = remember { { screen -> stack = stack + screen } }
        val pop: () -> Unit = remember { { if (stack.size > 1) stack = stack.dropLast(1) } }
        // The tab callbacks are remembered for the same reason: an inline lambda
        // reads as a changed argument, so any app-level state change - a tab
        // switch, the theme toggle, the album reporting its collection mode -
        // recomposed the whole screen body instead of letting it skip.
        val openLogin: () -> Unit = remember { { push(Screen.Login) } }
        val openPreview: (List<FileDto>, Int) -> Unit = remember { { fs, idx -> push(Screen.Preview(fs, idx, true)) } }
        val openAlbumPreview: (List<FileDto>, Int, Boolean) -> Unit = remember { { fs, idx, _ -> push(Screen.Preview(fs, idx, true)) } }
        val selectTab: (MainTab) -> Unit = remember { { t -> tab = t } }
        val openAlbumTab: () -> Unit = remember { { tab = MainTab.ALBUM } }
        val openFileUploads: () -> Unit = remember { { push(Screen.Transfers(com.linan.barezen_drive.data.transfer.TransferLane.FILE)) } }
        val openAlbumUploads: () -> Unit = remember { { push(Screen.Transfers(com.linan.barezen_drive.data.transfer.TransferLane.ALBUM)) } }
        val openFolder: (FolderDto) -> Unit = remember { { folder -> filesPath = filesPath + folder } }
        val jumpToPath: (Int) -> Unit = remember { { idx -> filesPath = filesPath.take(idx + 1) } }
        val onAlbumCollectionMode: (Boolean) -> Unit = remember { { inCollection -> albumInCollection = inCollection } }
        // One sign-out, because the session state has to be updated wherever
        // it happens: settings logout and "an owner deleted my own account"
        // used to be two copies that each forgot part of the list, and a path
        // that misses one leaves the previous account's state behind.
        val signOut: () -> Unit = remember(auth) {
            {
                username = ""
                prefs.username = ""
                auth.logout()
                signedIn = false
                sessionToken = null
                stack = listOf(Screen.Login)
            }
        }
        // System back pops the in-app backstack instead of exiting the app.
        BackHandler(enabled = stack.size > 1) { pop() }

        // Notification tap: open the transfer centre (album lane, where backup
        // progress lives) once per raised flag. Consumed immediately so a
        // second tap can raise it again; the flag survives recomposition
        // because it lives in a StateFlow, not in this composable.
        val openTransfersSignal by com.linan.barezen_drive.platform.TransferDeepLink.openTransfers.collectAsState()
        LaunchedEffect(openTransfersSignal) {
            if (openTransfersSignal) {
                com.linan.barezen_drive.platform.TransferDeepLink.consume()
                stack = stack + Screen.Transfers(com.linan.barezen_drive.data.transfer.TransferLane.ALBUM)
            }
        }

        val wallpaperPicker = rememberWallpaperPicker { img ->
            wallpaper = img
            wallpaperEnabled = img != null
            prefs.wallpaperEnabled = img != null
        }
        // Web-only quick theme toggle for the top-right corner: flips between
        // explicit light/dark. Other platforms keep the settings-screen selector.
        val webPlatform = isWebPlatform()
        // Read from the theme, not from the platform: this app can be dark while
        // the OS says light (explicit DARK, or a browser preference Compose cannot
        // see on wasm), and the icon has to describe what a tap actually does.
        val dark = LocalIsDark.current
        // The window chrome follows the OS by default; repaint it for the theme
        // the user actually picked (see applySystemBars).
        LaunchedEffect(dark) { applySystemBars(dark) }
        // The inner @Composable wrapper is what makes the remembered value
        // callable as one: remember's own lambda is not a composable scope, so
        // the button has to be built inside an explicit composable lambda.
        val themeToggle: (@Composable () -> Unit)? = if (webPlatform) {
            remember(dark) {
                @Composable {
                    IconButton(onClick = {
                        val next = if (dark) ThemeMode.LIGHT else ThemeMode.DARK
                        themeMode = next
                        prefs.themeMode = next.ordinal
                    }) {
                        Icon(
                            if (dark) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = LocalStrings.current.toggleTheme,
                        )
                    }
                }
            }
        } else {
            null
        }
        // Browser clients loaded before a server upgrade keep running the old
        // bundle; this offers the reload that pulls the new one from the server.
        WebUpdatePrompt(
            currentVersion = com.linan.barezen_drive.core.BuildInfo.VERSION,
            enabled = isWebPlatform() && files.baseUrl.isNotBlank(),
            checkUpdate = { com.linan.barezen_drive.data.update.UpdateChecker.check(files) },
        )
        // Silent one-shot startup probe (non-web channels; web has the prompt
        // above): lights the update dot on the settings tab when the server
        // reports a newer release.
        LaunchedEffect(files.baseUrl) {
            if (!isWebPlatform() && files.baseUrl.isNotBlank()) {
                runCatching { com.linan.barezen_drive.data.update.UpdateChecker.check(files) }
                    .onSuccess { outcome ->
                        com.linan.barezen_drive.data.update.UpdateBadge.set(
                            outcome is com.linan.barezen_drive.data.update.UpdateStatus.Available,
                        )
                    }
            }
        }

        when (current) {
            is Screen.Login -> LoginScreen(
                auth = auth,
                onLoggedIn = {
                    username = prefs.username
                    signedIn = true
                    sessionToken = TokenStorage.accessToken ?: TokenStorage.refreshToken
                pop()
                },
                themeToggle = themeToggle,
                // Browse-first: login reached from the signed-out panes must be
                // escapable back to the app shell (never offered when it is the
                // root screen, e.g. after logout or a share-page exit).
                onBack = if (stack.size > 1) ({ pop() }) else null,
            )
            is Screen.Main -> {
                // One shared avatar for all four tab top bars. Building it
                // per screen drifted: search constructed its own with no
                // username, so it fell back to the blank-account colour and the
                // "." letter, and files was handed no avatar at all.
                val tabAvatar: @Composable () -> Unit = remember(signedIn, currentUserId, username) {
                    @Composable {
                    if (signedIn) {
                        AvatarButton(
                            files,
                            currentUserId,
                            username,
                            onOpenSettings = {
                                // Re-probe the registration switch: the retry
                                // loop may have stopped before the first
                                // success (e.g. offline at startup); entering
                                // the screen that shows the toggle is the
                                // natural moment to try again.
                                registrationProbe++
                                push(Screen.Settings)
                            },
                        )
                    }
                    }
                }
                MainShell(
                    selected = tab,
                    onSelect = selectTab,
                    glassBarEnabled = glassBlur,
                    showTabBar = tab != MainTab.EVIDENCE && !(tab == MainTab.ALBUM && albumInCollection),
                ) {
                    when (tab) {
                        MainTab.HOME -> if (!signedIn) NotSignedInPane(onLogin = openLogin) else HomeScreen(
                            repo = files,
                            thumbs = thumbs,
                            onOpenAlbum = openAlbumTab,
                            onPreview = openPreview,
                            themeToggle = themeToggle,
                            onOpenUploads = openFileUploads,
                            avatar = tabAvatar,
                        )
                        MainTab.ALBUM -> if (!signedIn) NotSignedInPane(onLogin = openLogin) else AlbumScreen(
                            repo = files,
                            thumbs = thumbs,
                            uploader = uploader,
                            onBack = null,
                            onPreview = openAlbumPreview,
                            onOpenUploads = openAlbumUploads,
                            onCollectionModeChange = onAlbumCollectionMode,
                            avatar = tabAvatar,
                        )
                        MainTab.FILES -> if (!signedIn) NotSignedInPane(onLogin = openLogin) else FilesScreen(
                            path = filesPath,
                            repo = files,
                            uploader = uploader,
                            thumbs = thumbs,
                            onOpenUploads = openFileUploads,
                            onOpenFolder = openFolder,
                            onJumpTo = jumpToPath,
                            onPreview = openPreview,
                            themeToggle = themeToggle,
                            avatar = tabAvatar,
                        )
                        MainTab.SEARCH -> if (!signedIn) NotSignedInPane(onLogin = openLogin) else SearchScreen(
                            files = files,
                            thumbs = thumbs,
                            onPreview = openPreview,
                            avatar = tabAvatar,
                        )
                        MainTab.EVIDENCE -> if (!signedIn) NotSignedInPane(onLogin = openLogin) else {
                            val platform = evidencePlatform()
                            if (platform != null) platform.SecureContent {
                                com.linan.barezen_drive.ui.screens.evidence.EvidenceScreen(
                                    platform = platform,
                                    onExit = { selectTab(MainTab.HOME) },
                                    player = { request, close -> platform.Player(request, close) },
                                )
                            }
                        }
                    }
                }
                // Registered after the shell so folder-back wins while enabled.
                BackHandler(enabled = tab == MainTab.FILES && filesPath.isNotEmpty()) {
                    filesPath = filesPath.dropLast(1)
                }
            }
            is Screen.Settings -> SettingsScreen(
                username = username,
                themeMode = themeMode,
                onThemeModeChange = { m ->
                themeMode = m
                prefs.themeMode = m.ordinal
                },
                languageMode = languageMode,
                onLanguageModeChange = { m ->
                languageMode = m
                prefs.languageMode = m
                },
                accentColor = accentColor,
                onAccentColorChange = { c ->
                accentColor = c
                prefs.accentColor = c.toArgb()
                },
                            glassBlurEnabled = glassBlur,
                onGlassBlurChange = { on ->
                glassBlur = on
                prefs.glassBlurEnabled = on
                },
                glassAlphaPercent = glassAlpha,
                onGlassAlphaChange = { v ->
                glassAlpha = v
                prefs.glassAlphaPercent = v
                },
                serverUrl = files.baseUrl,
                ping = { files.ping() },
                currentVersion = com.linan.barezen_drive.core.BuildInfo.VERSION,
                checkUpdate = { com.linan.barezen_drive.data.update.UpdateChecker.check(files) },
                registrationOpen = registrationOpen,
                onRegistrationOpenChange = { open ->
                // Optimistic flip, then the server's answer is the truth. The
                // result is handed back so the row can say the change was
                // rejected instead of springing back without explanation.
                registrationOpen = open
                val applied = files.setRegistrationOpen(open)
                if (applied.isFailure) {
                    registrationOpen = !open
                    false
                } else {
                    registrationOpen = applied.getOrNull()?.open ?: open
                    true
                }
                },
                wallpaperEnabled = wallpaperEnabled,
                onWallpaperToggle = { on ->
                wallpaperEnabled = on
                prefs.wallpaperEnabled = on
                },
                onPickWallpaper = { wallpaperPicker() },
                onClearWallpaper = {
                wallpaper = null
                wallpaperBitmap = null
                wallpaperEnabled = false
                prefs.wallpaperEnabled = false
                // Delete the persisted copy too: leaving it on disk made the
                // next toggle resurrect the old image.
                deletePersistedWallpaper()
                },
                onOpenSource = { push(Screen.OpenSource) },
                onOpenUsers = { push(Screen.Users) },
                isOwner = isOwner,
                onOpenShareManager = { push(Screen.ShareManager) },
                onOpenWebdavTokens = { push(Screen.WebdavTokens) },
                onOpenStorageConsole = { push(Screen.StorageConsole) },
                onOpenTrash = { push(Screen.Trash) },
                onOpenArchive = { push(Screen.Archive) },
                onLogout = signOut,
                onBack = pop,
            )
            is Screen.Preview -> PreviewScreen(
                files = current.files,
                initialIndex = current.index,
                repo = files,
                onBack = pop,
                showActions = current.showActions,
            )
            is Screen.OpenSource -> OpenSourceScreen(onBack = pop)
            is Screen.ShareManager -> ShareManagerScreen(repo = files, onBack = pop)
            is Screen.WebdavTokens -> WebdavTokensScreen(repo = files, onBack = pop)
            is Screen.StorageConsole -> StorageConsoleScreen(repo = files, username = username, onBack = pop, onOpenKeys = { push(Screen.WebdavTokens) })
            is Screen.Trash -> TrashScreen(
                repo = files,
                thumbs = thumbs,
                onBack = pop,
                onPreview = openPreview,
                // Without this the page stops at the server's first page
                // (100 rows) with no way to reach the rest: emptying a trash of
                // 20k photos used to return them all, and the bounded response
                // is only safe once the client can walk the cursor.
                loadMorePage = { cursor -> files.trash(limit = 100, cursor = cursor) },
            )
            is Screen.Archive -> ArchiveScreen(
                repo = files,
                thumbs = thumbs,
                onBack = pop,
                onPreview = openPreview,
            )
            is Screen.Users -> UsersScreen(
                currentUserId = currentUserId,
                users = { files.adminUsers().getOrThrow().users },
                onDelete = { user ->
                    // getOrThrow so the screen can surface the failure; the
                    // previous silent fold made a failed delete look done.
                    files.adminDeleteUser(user.id).getOrThrow()
                    if (user.id == currentUserId) signOut()
                },
                onBack = pop,
            )
            is Screen.Transfers -> TransferCenterScreen(
                lane = current.lane,
                onBack = pop,
                onGoUpload = {
                    // Leave the pushed screen first, then hand the bottom strip
                    // to the files tab: uploading starts from the file list.
                    if (stack.size > 1) stack = stack.dropLast(1)
                    tab = MainTab.FILES
                },
                onRetry = { id ->
                    scope.launch {
                        // Null when the row is not retryable (album batch, or
                        // it was cleared while the tap was in flight).
                        runCatching { uploader.retryFailed(id) }
                    }
                },
                actions = {
                    // The album lane owns the sync settings: master switch,
                    // WiFi/charging conditions and the per-album list all live
                    // behind this gear, never on the transfer tabs themselves.
                    if (current.lane == com.linan.barezen_drive.data.transfer.TransferLane.ALBUM &&
                        com.linan.barezen_drive.platform.MediaSync.supported
                    ) {
                        IconButton(onClick = { push(Screen.BackupAlbums) }) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = LocalStrings.current.albumSyncSettings,
                            )
                        }
                    }
                },
            )
            is Screen.BackupAlbums -> SyncAlbumsScreen(
                onBack = pop,
                autoSync = albumAutoSync,
                onAutoSyncChange = { on ->
                    albumAutoSync = on
                    prefs.albumAutoSync = on
                    // Turning the switch off is also "stop what you are
                    // doing": the schedule goes away and a running pass
                    // winds down after the in-flight file.
                    if (!on) com.linan.barezen_drive.platform.MediaSync.stop()
                },
                wifiOnly = syncWifiOnly,
                onWifiOnlyChange = { on -> syncWifiOnly = on; prefs.syncWifiOnly = on },
                chargingOnly = syncChargingOnly,
                onChargingOnlyChange = { on -> syncChargingOnly = on; prefs.albumSyncChargingOnly = on },
                offerAlbumReview = !albumBucketsReviewed,
                onAlbumReviewHandled = { albumBucketsReviewed = true; prefs.albumBucketsReviewed = true },
                onSyncNow = { com.linan.barezen_drive.platform.MediaSync.syncNow(syncWifiOnly) },
            )
        }
        }
    }
    }
}

/** Signed-out state for the main tabs: a calm prompt instead of error walls. */
@Composable
private fun NotSignedInPane(onLogin: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(Res.drawable.barezen_logo_on_white),
                contentDescription = null,
                modifier = Modifier
                    .size(96.dp)
                    .clip(MaterialTheme.shapes.small),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                LocalStrings.current.notSignedInPrompt,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onLogin, colors = com.linan.barezen_drive.ui.theme.filledButtonColors()) {
                Text(LocalStrings.current.notSignedInLogin)
            }
        }
    }
}
