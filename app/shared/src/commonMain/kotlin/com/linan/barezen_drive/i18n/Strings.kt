package com.linan.barezen_drive.i18n

/**
 * Every user-visible string in the client.
 *
 * Compose code reads the current implementation from [LocalStrings];
 * non-composable code (the API layer, date formatting, coroutine
 * callbacks) reads it from [I18n.strings]. Both always hold the same
 * instance, so a language change is picked up everywhere.
 *
 * Implementations: [StringsEn], [StringsZh].
 */
interface Strings {
    val tabHome: String
    val tabFiles: String
    val tabAlbum: String
    val tabSettings: String
    val actionBack: String
    val toggleTheme: String
    val actionCancel: String
    val actionConfirm: String
    val actionDone: String
    val actionClose: String
    val actionCreate: String
    val actionDelete: String
    val actionRename: String
    val actionMove: String
    val actionUpload: String
    val actionDownload: String
    val actionShare: String
    val actionRetry: String
    val actionUndo: String
    val actionSignIn: String
    val actionRegister: String
    val registerAndSignIn: String
    val actionSignOut: String
    val confirmLogoutQuestion: String
    val reopen: String
    val loading: String
    val loadFailed: String
    val operationFailed: String
    val operationFailedRetry: String
    val pleaseWait: String
    val measuring: String
    val readingServerStatus: String
    val valueNotSet: String
    val copied: String
    val selected: String
    val fieldUsername: String
    val fieldPassword: String
    val errorEnterUsername: String
    val errorEnterPassword: String
    val errorEnterCredentials: String
    val errorInvalidCredentials: String
    val errorUsernameTaken: String
    val errorUsernameInvalid: String
    val errorPasswordTooShort: String
    val errorRegistrationDisabled: String
    val errorInvalidRequest: String
    val errorNotFound: String
    val errorNameConflict: String
    val errorFolderIntoDescendant: String
    val errorFileTooLarge: String
    val errorRateLimited: String
    val errorForbidden: String
    val errorSessionExpired: String
    val errorServer: String
    val fieldServerUrl: String
    val fieldServerUrlHint: String
    val serverUrlDeviceHint: String
    val serverUrlWebHint: String
    val accountTitle: String
    val settingsAccount: String
    val accountInfo: String
    val notSignedIn: String
    val passwordPolicyNote: String
    val homeRecent: String
    val seeAll: String
    val noRecentFiles: String
    val noPhotos: String
    val noPhotosHint: String
    val actionAddPhotos: String
    val serverStatus: String
    val metricMemory: String
    val metricDiskFree: String
    val statusReachable: String
    val statusUnreachable: String
    val newFolder: String
    val fieldFolderName: String
    val fieldNewName: String
    val renameFile: String
    val renameFolder: String
    val deleteFile: String
    val deleteFolder: String
    val downloadFile: String
    val moveHere: String
    val rootFolder: String
    val folderEmpty: String
    val moreActions: String
    val viewGrid: String
    val viewList: String
    val creating: String
    val createFailed: String
    val renameFailed: String
    val moveFailed: String
    val deleteFailed: String
    val downloadFailed: String
    val uploadFailedRetry: String
    val uploadingGeneric: String
    /** Dismiss the progress dialog and let the batch finish in the transfer centre. */
    val uploadRunInBackground: String
    fun uploading(fileName: String): String
    fun verifyingFile(fileName: String): String
    fun finalizingFile(fileName: String): String
    fun uploadFailedNamed(name: String): String
    fun confirmDelete(name: String): String
    fun confirmDeleteCount(count: Int): String
    /** Soft delete: the files land in the trash, where they stay 30 days. */
    fun confirmMoveToTrashCount(count: Int): String
    val albumAllLoaded: String
    val loadMore: String
    val connectionSettings: String
    /** Past-tense results, not the action labels that triggered them. */
    val folderDeleted: String
    val fileRenamed: String
    val fileMoved: String
    val folderCreated: String
    fun deletedCount(count: Int): String
    val unarchived: String
    /** Distinct from shareScreen's shareLinkCreated, which announces that the
     *  full address is shown only once. */
    val shareLinkReady: String
    val settingRejected: String
    /** Empty admin list is a state, not a failed load - an empty LazyColumn reads
     *  as "nothing rendered", i.e. as if the page had not loaded at all. */
    /** A backup pass that died for a reason the user can act on. Not a pause:
     *  [BackupPauseReason] covers "we are not allowed to try right now", this
     *  covers "we tried and it broke". */
    fun backupLastFailed(reason: String): String
    val noUsersYet: String
    val uploadFailedTitle: String
    fun uploadFailedCount(count: Int): String
    fun uploadDoneCount(count: Int): String
    /** Soft-delete wording: the file lands in the trash, not gone forever. */
    fun confirmDeleteFile(name: String): String
    fun confirmDeleteFiles(count: Int): String
    fun moveToTitle(fileName: String): String
    val pickFromGallery: String
    fun monthLabel(year: Int, month: Int): String
    val imageLoadFailed: String
    /** Shown instead of buffering an oversized original on a platform that cannot hold it. */
    val imageTooLargePreview: String
    val previewUnsupported: String
    val previewDownloadHint: String
    val textPreviewTruncated: String
    val mediaVideo: String
    val mediaAudio: String
    val mediaTallImage: String
    val pageTurn: String
    fun pageNumber(page: Int): String
    val nativePlayerHint: String
    fun openInNewTab(label: String): String
    val fetchLinkFailed: String
    val playbackUrlUnavailable: String
    val downloadingPdf: String
    val loadingDocument: String
    val pdfLoadFailed: String
    val pdfCannotOpen: String
    val officeTooLargePreview: String
    val shareManagement: String
    val shareManagerSubtitle: String
    val noShareLinks: String
    val createShareLink: String
    val actionRevokeLink: String
    val copyLink: String
    val copyFailedManual: String
    val existingLink: String
    val shareLinkCreated: String
    val shareLinkShownOnce: String
    val fieldExpiry: String
    val expiryNever: String
    val expiryOneDay: String
    val expirySevenDays: String
    val expiryThirtyDays: String
    val neverExpires: String
    fun expiresAt(dateTime: String): String
    fun shareStats(views: String, downloads: String): String
    fun shareStatsSuffix(views: String, downloads: String): String
    val sharedFiles: String
    val shareFile: String
    val shareFolder: String
    val shareLinkInvalid: String
    /** Distinct from [shareLinkInvalid]: the link may be perfectly alive, we
     *  just could not reach the server to ask. Telling the user the link died
     *  sends them to the sharer for a new one when a retry would have worked. */
    val shareLoadFailed: String
    val askSharerForNewLink: String
    val goToApp: String
    fun updatedAt(dateTime: String): String
    val settingsAppearance: String
    val settingsTheme: String
    val settingsAccentColor: String
    val themeModeHint: String
    val themeLight: String
    val themeDark: String
    val themeSystem: String
    val dynamicColor: String
    val monetHint: String
    val dynamicColorOverridesAccent: String
    val pickAccentColor: String
    val settingsWallpaper: String
    val wallpaperBackground: String
    val wallpaperHint: String
    val pickWallpaper: String
    val clearWallpaper: String
    val thumbnailAutoCompressHint: String
    val glassBottomBar: String
    val glassBottomBarOffHint: String
    val blurEffect: String
    val surfaceOpacity: String
    val panelAlphaHint: String
    val settingsAbout: String
    val openSourceNotices: String
    val openSourceComponentsTitle: String
    val openSourceIntro: String
    val licenseNotice: String
    val copyrightHolder: String
    val openGitHubProfile: String
    val checkForUpdates: String
    val checkFailedRetry: String
    fun currentVersion(version: String): String
    fun upToDate(version: String): String
    fun updateAvailableVersion(tag: String): String
    val updateAvailable: String
    val openReleasePage: String
    val actionReload: String
    val actionDownloadUpdate: String
    fun reloadToUpdate(version: String): String
    fun downloadUpdateHint(version: String): String
    fun selectedCount(n: Int): String
    val appTagline: String
    val notSignedInPrompt: String
    val notSignedInLogin: String
    val tabSync: String
    val transferQueued: String
    val tabSearch: String
    val searchHint: String
    val searchEmpty: String
    val avatarChange: String
    val updateDownloading: String
    fun webUpdateViaServer(version: String): String
    val networkTimeout: String
    val networkCannotConnect: String
    val settingsLanguage: String
    val languageModeHint: String
    val languageSystem: String
    val languageChinese: String
    val languageEnglish: String
    val settingsServer: String
    val pickUploadLocation: String
    val actionInfo: String
    val infoName: String
    val infoSize: String
    val infoModified: String
    val allDevices: String
    val allMedia: String
    val selectAll: String
    val userManagement: String
    val ownerOnlyTitle: String
    val userManagementHint: String
    val you: String
    fun fileCount(n: Long): String
    val deleteUser: String
    fun deleteUserWarning(name: String): String
    val deleteUserSelfWarning: String
    val viewWaterfall: String
    val viewUniform: String
    val viewDated: String
    val allPhotos: String
    val backToCollections: String
    val transfers: String
    val albumTransfersTitle: String
    val fileTransfersTitle: String
    val albumSyncSettings: String
    val noAlbumTransfers: String
    val noFileTransfers: String
    val tabActive: String
    val tabUploading: String
    val tabDownloading: String
    val tabDone: String
    val transferDone: String
    val transferFailed: String
    val noTransfers: String
    val clearFinished: String
    val stoppingSoon: String
    val albumAutoSync: String
    val albumAutoSyncHint: String
    val syncWifiOnly: String
    val syncWifiOnlyHint: String
    val syncChargingOnly: String
    val syncChargingOnlyHint: String
    val syncStarted: String
    val stopSync: String
    val openRegistration: String
    val openRegistrationOnHint: String
    val openRegistrationOffHint: String
    val switchingRegistration: String

    // Favorites / archive / trash
    val tabFavorites: String
    val actionFavorite: String
    val actionUnfavorite: String
    val actionSelect: String
    val favorited: String
    val unfavorited: String
    val archived: String
    val movedToTrash: String
    val settingsLibrary: String
    val trashTitle: String
    val trashSubtitle: String
    val trashEmpty: String
    val archiveTitle: String
    val archiveSubtitle: String
    val archiveEmpty: String
    val actionRestore: String
    val restored: String
    val actionDeleteForever: String
    val confirmDeleteForever: String
    fun confirmDeleteForeverNamed(name: String): String
    val actionEmptyTrash: String
    val confirmEmptyTrash: String
    val actionUnarchive: String
    val actionArchive: String
    val autoCleanupHint: String
    /** Empty-state copy: archive/trash/transfer need a second line of context. */
    val archiveEmptyHint: String
    val transferEmptyHint: String
    val actionGoUpload: String
    val deletedForever: String
    val tabEvidence: String
    val evidenceSetPassword: String
    val evidenceUnlock: String
    val evidencePasswordHint: String
    val evidencePasswordTooShort: String
    val evidencePasswordMismatch: String
    val evidencePasswordLostWarning: String
    val evidenceRecoverCloud: String
    val evidenceAudio: String
    val evidenceVideo: String
    val evidenceFrontCamera: String
    val evidenceBackCamera: String
    val evidenceStop: String
    val evidenceLock: String
    val evidenceNoSessions: String
    val evidenceRecording: String
    val evidenceStopping: String
    val evidenceScreenOffContinue: String
    val evidencePlaybackFailed: String
    val evidenceUploading: String
    val evidenceWaitingNetwork: String
    val evidenceUploadFailed: String
    val evidenceAllUploaded: String
    val evidenceSegments: String
    val evidencePlay: String
    val evidenceExportPlaintext: String
    val evidenceExportWarning: String
    val evidenceChangePassword: String
    val evidenceDeleteVault: String
    val evidenceDeleteVaultWarning: String
    val evidenceDeleteLocal: String
    val evidenceRestore: String
    val evidenceCooldown: String
    val evidencePermissionRequired: String
    val evidenceServiceStartDenied: String
    val evidenceLowStorage: String
    val evidenceDecryptFailed: String
    val evidenceCloudManifestInvalid: String
    val evidenceVaultNotFound: String
    val evidenceReadOnly: String
    val trashEmptied: String
    val today: String
    val yesterday: String

    // Overwrite upload and version history
    val overwriteTitle: String
    fun overwriteMessage(name: String): String
    val actionOverwrite: String
    val actionSkip: String
    fun uploadSkippedNamed(name: String): String
    val versionHistory: String
    val noVersions: String
    val loadingVersions: String
    fun revisionLabel(revision: Long): String
    val versionRestored: String

    // Automatic album backup (Android)
    val settingsBackup: String
    val backupCardTitle: String
    val backupPending: String
    val backupUploading: String
    val backupFailed: String
    val backupExcluded: String
    val backupLastSync: String
    val backupNever: String
    val backupPausedSignedOut: String
    val backupPausedNoNetwork: String
    val backupPausedCharging: String
    val backupPausedBatteryLow: String
    val backupSyncNow: String
    val backupAlbumsTitle: String
    val backupAlbumsHint: String
    val backupAlbumsEmpty: String
    val backupAlbumsReviewTitle: String
    val backupAlbumsReviewHint: String
    val backupAlbumsReviewAll: String
    val backupAlbumItem: String
    val backupOn: String
    val backupOff: String
    val backupFailedRetryHint: String
    val showBackupSettings: String

    // WebDAV app passwords (mounted drives)
    val webdavSettings: String
    val webdavSettingsSubtitle: String
    val webdavNoTokens: String
    val webdavNoTokensHint: String
    val webdavNewMount: String
    val webdavTokenLabel: String
    val webdavTokenLabelHint: String
    val webdavReadOnly: String
    val webdavReadOnlyHint: String
    val webdavCreateMount: String
    /** Past-tense result, and it carries the secret: this is the only time it
     *  is ever readable, so the wording says so rather than hinting at it. */
    fun webdavTokenCreated(label: String): String
    val webdavTokenSavedAck: String
    val webdavTokenShownOnce: String
    val webdavTokenCopy: String
    val webdavTokenCopyFailed: String
    val webdavTokenCopied: String
    val webdavTokenRevoke: String
    fun webdavTokenRevokeConfirm(label: String): String
    fun webdavLastUsed(dateTime: String): String
    val webdavNeverUsed: String
    fun webdavCreatedAt(dateTime: String): String
    /** S3 的 Access Key 就是令牌 id：公开值，用来填客户端，不是秘密。 */
    val s3AccessKey: String
    val s3AccessKeyCopy: String
    val s3AccessKeyCopied: String

    /** S3 / WebDAV storage console. */
    val storageConsoleTitle: String
    val storageConsoleSettings: String
    val storageConsoleSettingsDesc: String
    val consoleTabConnection: String
    val consoleTabBuckets: String
    val consoleTabClients: String
    val consoleEndpointS3: String
    val consoleRegion: String
    val consolePathStyle: String
    val consolePathStyleRequired: String
    val consoleEndpointDav: String
    val consoleUsername: String
    val consoleCopy: String
    val consoleCopied: String
    val consoleCopyFailed: String
    fun consoleReachableMs(ms: Long): String
    val consoleUnreachable: String
    val consoleChecking: String
    val consoleKeysTitle: String
    fun consoleKeysSummary(total: Int, s3Ready: Int): String
    val consoleManageKeys: String
    val consoleNoKeys: String
    val consoleBucketCreate: String
    val consoleBucketNameLabel: String
    val consoleBucketNameHint: String
    val consoleNoBuckets: String
    val consoleNoBucketsHint: String
    fun consoleBucketStats(objects: Long, size: String): String
    val consoleBucketBrowse: String
    val consoleBucketCopyPath: String
    val consoleBucketDelete: String
    fun consoleBucketDeleteConfirm(name: String): String
    val consoleBucketNotEmpty: String
    val consoleBucketDeleted: String
    val consoleBucketCreated: String
    val consoleInvalidFolders: String
    val consoleInvalidFoldersHint: String
    fun consoleRootFiles(count: Long): String
    val bucketNameTooShort: String
    val bucketNameTooLong: String
    val bucketNameUppercase: String
    val bucketNameInvalidChars: String
    val bucketNameBadEdge: String
    val bucketNameDoubleDot: String
    val bucketNameIpShape: String
    val bucketNameReserved: String
    val consoleClientLabel: String
    val consoleKeyLabel: String
    val consoleBucketLabel: String
    val consoleBucketNone: String
    val consoleConfigCopy: String
    val consoleConfigCopied: String
    val consoleSecretNote: String
    val consoleS3NotReady: String
    val consoleBrowseEmpty: String
    val consoleBrowseBack: String

    /** Notification channels and worker-side strings (non-Compose callers read
     *  these through [com.linan.barezen_drive.i18n.I18n.strings]). */
    val notifyChannelBackup: String
    val notifyChannelBackupDesc: String
    val notifyChannelUpdate: String
    val notifyChannelUpdateDesc: String
    fun notifyUpdateReady(version: String): String
    val notifyUpdateReadyText: String
    val notifyChannelTransfers: String
    val notifyChannelTransferResults: String
    val notifyBackupTitle: String
    val syncBatchTitle: String
    val syncBatchNetworkLost: String
    fun syncBatchFailed(failed: Int, done: Int): String
}
