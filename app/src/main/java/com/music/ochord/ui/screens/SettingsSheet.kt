package com.music.ochord.ui.screens

import com.music.ochord.ui.icons.BitChordIcons
import com.music.ochord.ui.icons.SfIcons
import com.music.ochord.wear.WatchInstaller
import android.content.Context
import androidx.annotation.StringRes
import android.content.Intent
import android.media.AudioFormat
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOff
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WebAssetOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Wifi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.music.ochord.ui.components.IosSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import kotlin.math.abs
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import com.music.ochord.BitChordApplication
import com.music.ochord.sharedui.resources.Res
import com.music.ochord.sharedui.resources.ochord_silver_logo
import org.jetbrains.compose.resources.painterResource as composePainterResource
import com.music.ochord.ui.components.SUPPORTED_LANGUAGES
import com.music.ochord.ui.haptics.HapticsSettings
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import com.music.ochord.AppIcon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import com.music.ochord.ui.components.PillSegmentedControl
import com.music.ochord.ui.components.isGlassSupported
import com.music.ochord.ui.components.languageDisplayNameRes
import com.music.ochord.ui.components.MessageState
import com.music.ochord.ui.components.SearchField
import com.music.ochord.ui.components.thumbnailBorder
import com.music.ochord.ui.performance.resolvePerformanceRefreshRate
import com.music.ochord.ui.performance.supportedPerformanceRefreshRates
import com.music.ochord.data.model.Account
import com.music.ochord.data.LocalMediaRepository
import com.music.ochord.data.NerdStats
import com.music.ochord.data.listentogether.ListenTogether
import com.music.ochord.data.settings.AppSettings
import com.music.ochord.data.settings.OutputPcmMode
import com.music.ochord.data.settings.BitPerfectMode
import com.music.ochord.playback.AudioOutputStatus
import com.music.ochord.playback.audio.bitperfect.BitPerfectOutput
import com.music.ochord.R
import com.music.ochord.data.sources.DeviceCodecs
import com.music.ochord.data.settings.AudioQuality
import com.music.ochord.data.settings.DownloadQuality
import com.music.ochord.data.settings.KeepScreenOnMode
import com.music.ochord.data.settings.ThemeMode
import com.music.ochord.data.settings.AppFont
import com.music.ochord.data.settings.MiniPlayerArtStyle
import com.music.ochord.data.settings.PlayerTheme
import com.music.ochord.data.stats.Backup
import com.music.ochord.playback.AudioCache
import com.music.ochord.ui.player.fullBleedArtworkAvailable
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import java.util.Locale

/**
 * Grouped settings, in the shape phones have taught people to expect: inset
 * cards of rows, a leading glyph per row, the current value on the right, and a
 * plain-language footer under any group whose effect isn't obvious from its
 * title. Anything with more than two choices opens a sheet rather than pushing
 * a row of chips into the layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    /** The window's width, for the gates that depend on it. */
    windowWidth: Dp,
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onAccountScrobbling: () -> Unit,
    onEqualizer: () -> Unit,
    /** Opens [DriveBackupScreen], under Backup and Restore. */
    onDriveBackup: () -> Unit,
    /** Opens the universal Import Playlist dialog (URL or file). */
    onImportPlaylist: () -> Unit = {},
    onLyricsSources: () -> Unit,
    /** Opens the Home order and visibility editor. */
    onCustomizeHome: () -> Unit,
    onSources: () -> Unit,
    onListenTogether: () -> Unit,
    onSpotifyCanvasAuth: () -> Unit,
    /**
     * Asks before [mode] is turned on: it hands volume to the DAC at full
     * scale. Shown in the app's frosted alert, which needs the app's blur.
     */
    onConfirmBitPerfect: (BitPerfectMode) -> Unit,
    /** Asks before a DAC with no settable volume may play at full scale. */
    onConfirmFixedVolume: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    /**
     * The category this page is, or null for the main page — which lists the
     * categories rather than their rows, until something is typed into its
     * search field.
     */
    section: SettingsCategory? = null,
    /** Opens one category as a page of its own. */
    onOpenSection: (SettingsCategory) -> Unit = {},
    /** Opens a choice with more options than its row can show, as a page. */
    onOpenChoice: (SettingsChoiceKind) -> Unit = {},
    /** Opens the frosted per-app language dialog. */
    onAppLanguage: () -> Unit = {},
    /** Non-null when a newer GitHub release is available. */
    updateNoticeVersion: String? = null,
    onUpdateClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val cellularQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
    val metered by AppSettings.meteredConnection.collectAsStateWithLifecycle()
    val crossfade by AppSettings.crossfadeSeconds.collectAsStateWithLifecycle()
    val hapticFeedback by AppSettings.hapticFeedbackEnabled.collectAsStateWithLifecycle()
    val dolbyAtmos by AppSettings.dolbyAtmos.collectAsStateWithLifecycle()
    val directSourceStream by AppSettings.directSourceStream.collectAsStateWithLifecycle()
    val seamlessQualityUpgrade by AppSettings.seamlessQualityUpgrade.collectAsStateWithLifecycle()
    // A property of the hardware, so it is read once rather than remembered
    // against a key that can never change — see [DeviceCodecs.playsDolbyAtmos],
    // which caches the codec-list walk for the life of the process.
    val dolbyAtmosSupported = DeviceCodecs.playsDolbyAtmos
    val spatialAudio by AppSettings.spatialAudio.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val liquidGlassAnimation by AppSettings.liquidGlassAnimation.collectAsStateWithLifecycle()
    val animatedNavBar by AppSettings.animatedNavBar.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val qualityBadgeOpacity by AppSettings.qualityBadgeOpacity.collectAsStateWithLifecycle()
    val contentCountry by AppSettings.contentCountry.collectAsStateWithLifecycle()
    val debugLoggingEnabled by AppSettings.debugLoggingEnabled.collectAsStateWithLifecycle()
    val lyricsTranslationLanguage by AppSettings.lyricsTranslationLanguage.collectAsStateWithLifecycle()
    val autoTranslateLyrics by AppSettings.autoTranslateLyrics.collectAsStateWithLifecycle()
    val autoRomanizeLyrics by AppSettings.autoRomanizeLyrics.collectAsStateWithLifecycle()
    val swapTranslatedLyrics by AppSettings.swapTranslatedLyrics.collectAsStateWithLifecycle()
    val liquidGlassSupported = isGlassSupported()
    val lyricsBlur by AppSettings.lyricsBlur.collectAsStateWithLifecycle()
    val animatedCanvas by AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val canvasOverCellular by AppSettings.canvasOverCellular.collectAsStateWithLifecycle()
    val fullBleedArtwork by AppSettings.fullBleedArtwork.collectAsStateWithLifecycle()
    val portraitCoverArt by AppSettings.portraitCoverArt.collectAsStateWithLifecycle()
    val fullBleedDetailArtwork by AppSettings.fullBleedDetailArtwork.collectAsStateWithLifecycle()
    val showTotalDuration by AppSettings.showTotalDuration.collectAsStateWithLifecycle()
    val playerTheme by AppSettings.playerTheme.collectAsStateWithLifecycle()
    val syncedLyrics by AppSettings.syncedLyrics.collectAsStateWithLifecycle()
    val lyricsSources by AppSettings.lyricsSources.collectAsStateWithLifecycle()
    val theme by AppSettings.themeMode.collectAsStateWithLifecycle()
    val keepScreenOnMode by AppSettings.keepScreenOnMode.collectAsStateWithLifecycle()
    val dynamicColorAccent by AppSettings.dynamicColorAccent.collectAsStateWithLifecycle()
    val appFont by AppSettings.appFont.collectAsStateWithLifecycle()
    val sessionId by AppSettings.audioSessionId.collectAsStateWithLifecycle()
    val outputPcmMode by AppSettings.outputPcmMode.collectAsStateWithLifecycle()
    val preferUsbDac by AppSettings.preferUsbDac.collectAsStateWithLifecycle()
    val bitPerfectMode by AppSettings.bitPerfectMode.collectAsStateWithLifecycle()
    val bitPerfectStatus by BitPerfectOutput.status.collectAsStateWithLifecycle()
    val bitPerfectReady by BitPerfectOutput.ready.collectAsStateWithLifecycle()
    val dacVolume by BitPerfectOutput.hardwareVolume.collectAsStateWithLifecycle()
    val usbAllowFixedVolume by AppSettings.usbAllowFixedVolume.collectAsStateWithLifecycle()
    val convertForLimitedDac by AppSettings.convertForLimitedDac.collectAsStateWithLifecycle()
    val bitPerfectWaitForNextTrack by AppSettings.bitPerfectWaitForNextTrack.collectAsStateWithLifecycle()
    val loudnessNormalization by AppSettings.loudnessNormalization.collectAsStateWithLifecycle()
    val loudnessOffOnSpeaker by AppSettings.loudnessOffOnSpeaker.collectAsStateWithLifecycle()
    val outputStatus by AudioOutputStatus.current.collectAsStateWithLifecycle()
    val playingFormat by NerdStats.current.collectAsStateWithLifecycle()
    val playingDolbyAtmos = playingFormat?.isDolbyAtmos == true
    val cacheLimitBytes by AppSettings.audioCacheLimitBytes.collectAsStateWithLifecycle()
    val showCacheFolder by AppSettings.showCacheFolder.collectAsStateWithLifecycle()
    val downloadQuality by AppSettings.downloadQuality.collectAsStateWithLifecycle()
    val wifiOnlyDownloads by AppSettings.wifiOnlyDownloads.collectAsStateWithLifecycle()
    val exportDownloads by AppSettings.exportDownloads.collectAsStateWithLifecycle()
    val syncDownloadedPlaylists by AppSettings.syncDownloadedPlaylists.collectAsStateWithLifecycle()
    val autoDownloadPinnedPlaylists by AppSettings.autoDownloadPinnedPlaylists.collectAsStateWithLifecycle()
    val downloadLikedSongs by AppSettings.downloadLikedSongs.collectAsStateWithLifecycle()
    val directSourceDownload by AppSettings.directSourceDownload.collectAsStateWithLifecycle()
    val preferMusicOnly by AppSettings.preferMusicOnly.collectAsStateWithLifecycle()
    val squareVideoThumbnails by AppSettings.squareVideoThumbnails.collectAsStateWithLifecycle()
    val hideRecents by AppSettings.hideRecents.collectAsStateWithLifecycle()
    val hideHomeVideos by AppSettings.hideHomeVideos.collectAsStateWithLifecycle()
    val hideTopPicks by AppSettings.hideTopPicks.collectAsStateWithLifecycle()
    val homeSpeedDial by AppSettings.homeSpeedDial.collectAsStateWithLifecycle()
    val homeMixesDial by AppSettings.homeMixesDial.collectAsStateWithLifecycle()
    val homeFeelingLucky by AppSettings.homeFeelingLucky.collectAsStateWithLifecycle()
    val hideHomeChips by AppSettings.hideHomeChips.collectAsStateWithLifecycle()
    val hideHomeMoods by AppSettings.hideHomeMoods.collectAsStateWithLifecycle()
    val showNavHome by AppSettings.showNavHome.collectAsStateWithLifecycle()
    val showNavExplore by AppSettings.showNavExplore.collectAsStateWithLifecycle()
    val showNavRadio by AppSettings.showNavRadio.collectAsStateWithLifecycle()
    val showNavSearch by AppSettings.showNavSearch.collectAsStateWithLifecycle()
    val showLocalMusic by AppSettings.showLocalMusic.collectAsStateWithLifecycle()
    val navBarWidthDp by AppSettings.navBarWidthDp.collectAsStateWithLifecycle()
    val navBarHeightDp by AppSettings.navBarHeightDp.collectAsStateWithLifecycle()
    val tabletNavBarHeightDp by AppSettings.tabletNavBarHeightDp.collectAsStateWithLifecycle()
    val miniPlayerWidthDp by AppSettings.miniPlayerWidthDp.collectAsStateWithLifecycle()
    val miniPlayerHeightDp by AppSettings.miniPlayerHeightDp.collectAsStateWithLifecycle()
    val miniPlayerIconSizeDp by AppSettings.miniPlayerIconSizeDp.collectAsStateWithLifecycle()
    val miniPlayerContentOffsetDp by AppSettings.miniPlayerContentOffsetDp.collectAsStateWithLifecycle()
    val tabletMode by AppSettings.tabletMode.collectAsStateWithLifecycle()
    val tabletNavBarAtTop by AppSettings.tabletNavBarAtTop.collectAsStateWithLifecycle()
    val tabletMiniShowShuffleRepeat by AppSettings.tabletMiniShowShuffleRepeat.collectAsStateWithLifecycle()
    val tabletMiniShowMenu by AppSettings.tabletMiniShowMenu.collectAsStateWithLifecycle()
    val tabletMiniShowLyrics by AppSettings.tabletMiniShowLyrics.collectAsStateWithLifecycle()
    val tabletMiniShowAutoplay by AppSettings.tabletMiniShowAutoplay.collectAsStateWithLifecycle()
    val miniPlayerArtSizeDp by AppSettings.miniPlayerArtSizeDp.collectAsStateWithLifecycle()
    val rimBrightness by AppSettings.rimBrightness.collectAsStateWithLifecycle()
    val rimColor by AppSettings.rimColor.collectAsStateWithLifecycle()
    val barOpacity by AppSettings.barOpacity.collectAsStateWithLifecycle()
    val menuOpacity by AppSettings.menuOpacity.collectAsStateWithLifecycle()
    val miniPlayerArtStyle by AppSettings.miniPlayerArtStyle.collectAsStateWithLifecycle()
    val miniPlayerSpinningArt by AppSettings.miniPlayerSpinningArt.collectAsStateWithLifecycle()
    val playerSlideSpeed by AppSettings.playerSlideSpeed.collectAsStateWithLifecycle()
    val hideStatusBarInPlayer by AppSettings.hideStatusBarInPlayer.collectAsStateWithLifecycle()
    val showAudioOutputButton by AppSettings.showAudioOutputButton.collectAsStateWithLifecycle()
    val showCastButton by AppSettings.showCastButton.collectAsStateWithLifecycle()
    val swipeToChangeTrack by AppSettings.swipeToChangeTrack.collectAsStateWithLifecycle()
    val topNavSizeDepth by AppSettings.topNavSizeDepth.collectAsStateWithLifecycle()
    val showQueueHistory by AppSettings.showQueueHistory.collectAsStateWithLifecycle()
    val filterNonMusicAudio by AppSettings.filterNonMusicAudio.collectAsStateWithLifecycle()
    val localMusicFolderUri by AppSettings.localMusicFolderUri.collectAsStateWithLifecycle()
    val highPerformanceMode by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()
    val performanceRefreshRate by AppSettings.performanceRefreshRate.collectAsStateWithLifecycle()
    val currentDisplay = LocalView.current.display
    val supportedRefreshRates = remember(currentDisplay) {
        currentDisplay.supportedPerformanceRefreshRates()
    }
    val selectedPerformanceRefreshRate = remember(currentDisplay, performanceRefreshRate) {
        currentDisplay.resolvePerformanceRefreshRate(performanceRefreshRate)
    }

    LaunchedEffect(selectedPerformanceRefreshRate, performanceRefreshRate) {
        if (selectedPerformanceRefreshRate != performanceRefreshRate) {
            AppSettings.setPerformanceRefreshRate(selectedPerformanceRefreshRate)
        }
    }

    // Scrobbling states
    val lastfmEnabled by AppSettings.lastfmEnabled.collectAsStateWithLifecycle()
    val lastfmUsername by AppSettings.lastfmUsername.collectAsStateWithLifecycle()
    val lastfmSessionKey by AppSettings.lastfmSessionKey.collectAsStateWithLifecycle()
    val lastfmScrobbleEnabled by AppSettings.lastfmScrobbleEnabled.collectAsStateWithLifecycle()
    val lastfmNowPlayingEnabled by AppSettings.lastfmNowPlaying.collectAsStateWithLifecycle()
    val scrobbleMinDuration by AppSettings.scrobbleMinDuration.collectAsStateWithLifecycle()
    val scrobbleDelayPercent by AppSettings.scrobbleDelayPercent.collectAsStateWithLifecycle()
    val scrobbleDelaySeconds by AppSettings.scrobbleDelaySeconds.collectAsStateWithLifecycle()
    val listenBrainzEnabled by AppSettings.listenBrainzEnabled.collectAsStateWithLifecycle()
    val listenBrainzToken by AppSettings.listenBrainzToken.collectAsStateWithLifecycle()

    // Read here so the row can say "In a party · ABC123" rather than making
    // somebody open the screen to find out whether they are still in one.
    val party by ListenTogether.state.collectAsStateWithLifecycle()

    // Filters the rows below — see [SettingsSearch]. Blank shows everything,
    // exactly as if the field weren't there.
    // Saveable so a search survives a trip into one of the pages it found.
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // What the last export or import did, shown on the row that did it rather
    // than as a toast: a backup is the one action here whose outcome nobody can
    // check by looking at the app afterwards. Held per direction, or an import's
    // result reports itself under the word "Export".
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var confirmImport by remember { mutableStateOf(false) }
    var confirmClearSongCache by remember { mutableStateOf(false) }
    var showPerformanceWarning by remember { mutableStateOf(false) }
    var showPerformanceConfirmation by remember { mutableStateOf(false) }
    val backupScope = rememberCoroutineScope()

    val batterySettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        showPerformanceConfirmation = true
    }
    val localMusicFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { folder ->
        if (folder == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                folder,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        AppSettings.setLocalMusicFolderUri(folder.toString())
    }

    /**
     * Both halves go through the system document picker rather than a path of
     * this app's own choosing. That is what puts the file somewhere the user can
     * actually find it — Drive, Files, a folder they already back up — and it
     * means neither direction needs a storage permission, since the grant
     * arrives with the document they picked.
     */
    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { target ->
        if (target == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            exportStatus = Backup.exportTo(context, target).fold(
                onSuccess = { months ->
                    context.getString(R.string.export_succeeded, context.countOfMonths(months))
                },
                onFailure = {
                    context.getString(R.string.export_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { source ->
        if (source == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            importStatus = Backup.importFrom(context, source).fold(
                onSuccess = {
                    context.getString(R.string.import_succeeded, context.countOfMonths(it.months), it.from)
                },
                onFailure = {
                    context.getString(R.string.import_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    var showListenBrainzTokenDialog by remember { mutableStateOf(false) }
    var showCountryDialog by remember { mutableStateOf(false) }
    var showTranslationLangDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showCreditsDialog by remember { mutableStateOf(false) }

    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.2"
    }

    // Made fresh on every pass rather than remembered: it tallies the rows
    // that answered to the query, and that tally has to start from zero each
    // time the query changes.
    //
    // A category page shows all of its rows, so it searches for nothing. The
    // main page searches every category at once: typed into, it lays out the
    // rows that answer from all of them, as the single page Settings once was.
    val search = SettingsSearch(if (section == null) searchQuery else "", inPage = section != null)
    val searching = section == null && searchQuery.isNotBlank()
    fun shows(category: SettingsCategory) = section == category || searching

    // What is left after a keystroke is a different list, and the offset the
    // last one was scrolled to means nothing in it.
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    var isFirstSearchComposition by remember { mutableStateOf(true) }
    LaunchedEffect(searchQuery) {
        if (isFirstSearchComposition) {
            // Skip the initial composition — on Activity recreation, and on
            // coming back from a page opened here: rememberSaveable already
            // restored the scroll position and the query it belongs to.
            isFirstSearchComposition = false
        } else {
            isFirstSearchComposition = false
            scrollState.scrollTo(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(contentPadding),
    ) {
        SettingsPageTitle(stringResource(section?.title ?: R.string.settings))
        if (section == null) {
            SearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onSubmit = {},
                placeholder = stringResource(R.string.settings_search_hint),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
            )

            SearchableSettingsGroup(search) {
                val accountTitle = stringResource(R.string.account_integrations)
                // What the row opens is the scrobbling screen, so the services it
                // signs into are worth typing at this field even though none of
                // them is named on the row itself.
                row(accountTitle, "scrobbling", "last.fm", "listenbrainz") {
                    val avatarUrl = account?.thumbnailUrl?.takeIf { signedIn }
                    SettingsRow(
                        icon = SfIcons.Person,
                        iconContent = avatarUrl?.let { url ->
                            {
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(ICON_SIZE).clip(CircleShape),
                                )
                            }
                        },
                        title = accountTitle,
                        subtitle = account?.email?.takeIf { it.isNotBlank() }
                            ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                        onClick = onAccountScrobbling,
                    )
                }
                val themeTitle = stringResource(R.string.theme)
                row(themeTitle, "dark mode", "light mode", "amoled", "black", "system") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsRow(icon = Icons.Rounded.Brightness4, title = themeTitle)
                        SegmentedControl(
                            options = ThemeMode.entries.map { it.localizedLabel() },
                            selectedIndex = ThemeMode.entries.indexOf(theme),
                            onSelect = { AppSettings.setThemeMode(ThemeMode.entries[it]) },
                            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                        )
                    }
                }
                val keepScreenOnTitle = stringResource(R.string.keep_screen_on)
                row(keepScreenOnTitle, "awake", "sleep", "screen", "now playing", "always") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsRow(
                            icon = Icons.Rounded.WbSunny,
                            title = keepScreenOnTitle,
                            subtitle = "Prevent the screen from sleeping while using OCHORD",
                        )
                        SegmentedControl(
                            options = KeepScreenOnMode.entries.map { it.label },
                            selectedIndex = KeepScreenOnMode.entries.indexOf(keepScreenOnMode),
                            onSelect = { AppSettings.setKeepScreenOnMode(KeepScreenOnMode.entries[it]) },
                            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                        )
                    }
                }
                // Sits with the account rather than with Playback: a party is up to
                // five signed-in people, and being signed in is the whole of what
                // the row needs before it will do anything.
                val listenTogetherTitle = stringResource(R.string.listen_together)
                row(listenTogetherTitle, "jam", "party", "sync", "friends") {
                    SettingsRow(
                        icon = SfIcons.Groups,
                        title = listenTogetherTitle,
                        subtitle = party.code?.let {
                            stringResource(R.string.listen_together_in_party, it)
                        } ?: stringResource(R.string.listen_together_subtitle),
                        badge = party.members.size.takeIf { party.inParty && it > 1 }?.toString(),
                        onClick = onListenTogether,
                    )
                }
            }

            // The row that used to sit at the top of this group was called
            // "Lossless / HQ Audio" and toggled `SourceRegistry.setModuleEnabled` —
            // it switched the *module source* on and off, not lossless. Sources
            // above lists that as the module's own row now. Lossless itself is no
            // longer a setting at all — see
            // [SourceResolver.requestForNow][com.music.ochord.data.sources.SourceResolver.requestForNow].
            SearchableSettingsGroup(search, header = stringResource(R.string.audio_quality)) {
                val sourceTitle = stringResource(R.string.source)
                val sourceSubtitle = stringResource(R.string.sources_subtitle)
                row(sourceTitle, sourceSubtitle, "addon", "lossless") {
                    SettingsRow(
                        icon = SfIcons.Extension,
                        title = sourceTitle,
                        subtitle = sourceSubtitle,
                        onClick = onSources,
                    )
                }
                val directSourceTitle = stringResource(R.string.direct_source_stream)
                row(directSourceTitle, "addon", "direct", "prefetch", "read-ahead") {
                    SettingsRow(
                        icon = SfIcons.Cloud,
                        title = directSourceTitle,
                        subtitle = if (party.inParty) {
                            stringResource(R.string.direct_source_stream_in_party)
                        } else {
                            stringResource(R.string.direct_source_stream_subtitle)
                        },
                        enabled = !party.inParty,
                        trailing = {
                            IosSwitch(
                                checked = directSourceStream && !party.inParty,
                                onCheckedChange = AppSettings::setDirectSourceStream,
                                enabled = !party.inParty,
                            )
                        },
                        onClick = { AppSettings.setDirectSourceStream(!directSourceStream) },
                    )
                }
                val seamlessUpgradeTitle = stringResource(R.string.seamless_quality_upgrade)
                row(seamlessUpgradeTitle, "upgrade", "lossless", "seamless", "addon") {
                    SettingsRow(
                        icon = SfIcons.AutoAwesome,
                        title = seamlessUpgradeTitle,
                        subtitle = stringResource(R.string.seamless_quality_upgrade_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = seamlessQualityUpgrade,
                                onCheckedChange = AppSettings::setSeamlessQualityUpgrade,
                            )
                        },
                        onClick = { AppSettings.setSeamlessQualityUpgrade(!seamlessQualityUpgrade) },
                    )
                }
                val onWifiTitle = stringResource(R.string.on_wifi)
                row(onWifiTitle, "wi-fi", "streaming quality") {
                    SettingsRow(
                        icon = SfIcons.Wifi,
                        title = onWifiTitle,
                        badge = stringResource(R.string.in_use).takeIf { metered == false },
                        value = wifiQuality.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUDIO_QUALITY_WIFI) },
                    )
                }
                val onMobileDataTitle = stringResource(R.string.on_mobile_data)
                row(onMobileDataTitle, "cellular", "streaming quality") {
                    SettingsRow(
                        icon = SfIcons.SignalCellularAlt,
                        title = onMobileDataTitle,
                        badge = stringResource(R.string.in_use).takeIf { metered == true },
                        value = cellularQuality.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUDIO_QUALITY_CELLULAR) },
                    )
                }
                // Sits with the quality ceilings rather than with Playback: it
                // decides which version of a track gets fetched, the same question
                // the two rows above answer, and not how one is played back.
                //
                // Greyed rather than hidden where the device can't decode E-AC-3.
                // A missing row reads as a feature the app doesn't have; a disabled
                // one with a reason under it is the difference between "BitChord
                // has no Atmos" and "this phone has no Dolby decoder", and only the
                // second is true. The stored preference is left untouched either
                // way — see [AppSettings.dolbyAtmos].
                val dolbyAtmosTitle = stringResource(R.string.dolby_atmos)
                row(dolbyAtmosTitle, "surround", "e-ac-3") {
                    BypassedByBitPerfect(bitPerfectReady) {
                        SettingsRow(
                            iconPainter = painterResource(R.drawable.ic_dolby_atmos),
                            title = dolbyAtmosTitle,
                            subtitle = stringResource(
                                if (dolbyAtmosSupported) {
                                    R.string.dolby_atmos_subtitle
                                } else {
                                    R.string.dolby_atmos_unavailable
                                },
                            ),
                            enabled = dolbyAtmosSupported,
                            trailing = {
                                IosSwitch(
                                    checked = dolbyAtmos && dolbyAtmosSupported,
                                    onCheckedChange = AppSettings::setDolbyAtmos,
                                    enabled = dolbyAtmosSupported,
                                )
                            },
                            onClick = { AppSettings.setDolbyAtmos(!dolbyAtmos) },
                        )
                    }
                }
            }

            // The categories, each a page of its own — until there is a query,
            // when their rows answer here instead (below).
            if (!searching) {
                SettingsCategoryList(onOpen = onOpenSection)
            }
        }

        // Its own group rather than rows bolted onto the two above, because a
        // download is not a third kind of connection. The ceilings answer "what
        // does this minute cost"; these answer "what am I keeping, and when may
        // it be fetched" — and those two questions only make sense read
        // together, which is what puts them side by side here.
        if (shows(SettingsCategory.DOWNLOADS)) SearchableSettingsGroup(search, header = stringResource(R.string.downloads)) {
            val downloadQualityTitle = stringResource(R.string.download_quality)
            row(downloadQualityTitle, "offline", "lossless") {
                SettingsRow(
                    icon = SfIcons.Download,
                    title = downloadQualityTitle,
                    subtitle = stringResource(R.string.download_quality_subtitle, downloadQuality.perTrack),
                    value = downloadQuality.localizedLabel(),
                    onClick = { onOpenChoice(SettingsChoiceKind.DOWNLOAD_QUALITY) },
                )
            }
            val directSourceDownloadTitle = stringResource(R.string.direct_source_download)
            row(directSourceDownloadTitle, "direct", "addon", "source", "lossless", "download", "youtube", divided = false) {
                SettingsSubRow(
                    title = directSourceDownloadTitle,
                    checked = directSourceDownload,
                    onCheckedChange = AppSettings::setDirectSourceDownload,
                    subtitle = stringResource(R.string.direct_source_download_subtitle),
                )
            }
            // Reads as part of Download quality above it, not as a setting
            // of its own — same treatment as Play animated cover over
            // cellular gets under Animated cover art.
            val downloadWifiOnlyTitle = stringResource(R.string.download_wifi_only)
            row(downloadWifiOnlyTitle, "wi-fi", "cellular", divided = false) {
                SettingsSubRow(
                    title = downloadWifiOnlyTitle,
                    checked = wifiOnlyDownloads,
                    onCheckedChange = AppSettings::setWifiOnlyDownloads,
                    badge = stringResource(R.string.blocking).takeIf { wifiOnlyDownloads && metered == true },
                )
            }
            val exportDownloadsTitle = stringResource(R.string.export_compatible_downloads)
            row(exportDownloadsTitle, "music folder") {
                SettingsSubRow(
                    title = exportDownloadsTitle,
                    checked = exportDownloads,
                    onCheckedChange = AppSettings::setExportDownloads,
                    subtitle = "Music/OCHORD".takeIf { exportDownloads },
                )
            }
            val syncPlaylistsTitle = stringResource(R.string.sync_downloaded_playlists)
            row(syncPlaylistsTitle, "playlist", "new songs", "background", "automatic") {
                SettingsSubRow(
                    title = syncPlaylistsTitle,
                    checked = syncDownloadedPlaylists,
                    onCheckedChange = AppSettings::setSyncDownloadedPlaylists,
                    subtitle = stringResource(R.string.sync_downloaded_playlists_subtitle),
                )
            }
            val autoDownloadPinnedTitle = "Auto-download pinned playlists"
            row(autoDownloadPinnedTitle, "pinned", "playlist", "automatic", "offline", "download") {
                SettingsSubRow(
                    title = autoDownloadPinnedTitle,
                    checked = autoDownloadPinnedPlaylists,
                    onCheckedChange = AppSettings::setAutoDownloadPinnedPlaylists,
                    subtitle = "Automatically download pinned playlists and newly added songs in them",
                )
            }
            val downloadLikedTitle = stringResource(R.string.download_liked_songs)
            row(downloadLikedTitle, "liked", "favorites", "offline", "automatic") {
                SettingsSubRow(
                    title = downloadLikedTitle,
                    checked = downloadLikedSongs,
                    onCheckedChange = AppSettings::setDownloadLikedSongs,
                    subtitle = stringResource(R.string.download_liked_songs_subtitle),
                )
            }
        }

        if (shows(SettingsCategory.PLAYBACK)) SearchableSettingsGroup(
            search,
            header = stringResource(R.string.playback),
            footer = stringResource(R.string.bit_perfect_bypassed_footer).takeIf { bitPerfectReady },
        ) {
            val outputPrecisionTitle = stringResource(R.string.output_precision)
            row(outputPrecisionTitle, "pcm", "bit depth", "sample rate", "dac") {
                SettingsRow(
                    icon = SfIcons.GraphicEq,
                    title = outputPrecisionTitle,
                    subtitle = buildString {
                        append(outputStatus.sink)
                        append(" · ")
                        append(outputStatus.deviceName)
                        (outputStatus.actualSampleRateHz ?: outputStatus.sampleRatesHz.firstOrNull())
                            ?.let { append(" · ${it / 1000.0} kHz") }
                        append(" · ")
                        append(AudioOutputStatus.encodingLabel(outputStatus))
                    },
                )
                SegmentedControl(
                    options = OutputPcmMode.entries.map(OutputPcmMode::label),
                    selectedIndex = OutputPcmMode.entries.indexOf(outputPcmMode),
                    onSelect = { AppSettings.setOutputPcmMode(OutputPcmMode.entries[it]) },
                    modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val preferUsbDacTitle = stringResource(R.string.prefer_usb_dac)
            row(preferUsbDacTitle, "headphone", "output") {
                SettingsSubRow(
                    title = preferUsbDacTitle,
                    checked = preferUsbDac,
                    onCheckedChange = AppSettings::setPreferUsbDac,
                    badge = stringResource(R.string.connected).takeIf { outputStatus.isUsb },
                )
            }
            val bitPerfectTitle = stringResource(R.string.bit_perfect_output)
            row(bitPerfectTitle, "usb", "dac", "exclusive", "hi-res", "bitperfect") {
                // The mode and the device it names can both be long, so they
                // go under the title rather than beside it, where they left
                // the title and status no room.
                SettingsRow(
                    icon = SfIcons.Usb,
                    title = bitPerfectTitle,
                    subtitleContent = {
                        Column {
                            Text(
                                text = bitPerfectSubtitle(bitPerfectMode, bitPerfectStatus),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = bitPerfectMode.localizedLabel(),
                                modifier = Modifier.padding(top = 2.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    onClick = { onOpenChoice(SettingsChoiceKind.BIT_PERFECT) },
                )
            }
            // The DAC's own attenuator: the only volume direct USB has, since
            // nothing upstream may scale a sample. It and the row after it
            // belong to Bit-perfect output, so neither is divided from it.
            dacVolume?.let { volume ->
                val dacVolumeTitle = stringResource(R.string.dac_volume)
                row(dacVolumeTitle, "volume", "usb", "dac", divided = false) {
                    SliderRow(
                        icon = SfIcons.VolumeUp,
                        title = dacVolumeTitle,
                        subtitle = stringResource(R.string.dac_volume_subtitle),
                        value = "%.1f dB".format(volume.currentDb),
                        sliderValue = volume.currentDb.toFloat(),
                        onSliderValue = { BitPerfectOutput.setHardwareVolume(it.toDouble()) },
                        valueRange = volume.minDb.toFloat()..volume.maxDb.toFloat(),
                        steps = 0,
                    )
                }
            }
            if (bitPerfectMode == BitPerfectMode.USB_DIRECT) {
                val fixedVolumeTitle = stringResource(R.string.usb_allow_fixed_volume)
                row(fixedVolumeTitle, "volume", "usb", "dac", divided = false) {
                    SettingsSubRow(
                        title = fixedVolumeTitle,
                        subtitle = stringResource(R.string.usb_allow_fixed_volume_subtitle),
                        checked = usbAllowFixedVolume,
                        onCheckedChange = { on ->
                            if (on) onConfirmFixedVolume() else AppSettings.setUsbAllowFixedVolume(false)
                        },
                    )
                }
            }
            if (bitPerfectMode != BitPerfectMode.OFF && bitPerfectMode.isSupported) {
                val waitNextTitle = stringResource(R.string.bit_perfect_wait_next_track)
                row(waitNextTitle, "dac", "usb", "exclusive", "upgrade", "bitperfect", divided = false) {
                    SettingsSubRow(
                        title = waitNextTitle,
                        subtitle = stringResource(R.string.bit_perfect_wait_next_track_subtitle),
                        checked = bitPerfectWaitForNextTrack,
                        onCheckedChange = AppSettings::setBitPerfectWaitForNextTrack,
                        indent = TEXT_INSET - ROW_INSET,
                        subtitleEndPadding = 4.dp,
                    )
                }
                val convertTitle = stringResource(R.string.convert_for_limited_dac)
                row(convertTitle, "convert", "resample", "usb", "dac", "bitperfect", divided = false) {
                    SettingsSubRow(
                        title = convertTitle,
                        subtitle = stringResource(R.string.convert_for_limited_dac_subtitle),
                        checked = convertForLimitedDac,
                        onCheckedChange = AppSettings::setConvertForLimitedDac,
                        indent = TEXT_INSET - ROW_INSET,
                        subtitleEndPadding = 4.dp,
                    )
                }
            }
            val loudnessTitle = stringResource(R.string.loudness_normalization)
            row(loudnessTitle, "loudness", "volume", "normalize", "replaygain", "lufs") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.VolumeUp,
                        title = loudnessTitle,
                        subtitle = stringResource(R.string.loudness_normalization_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = loudnessNormalization,
                                onCheckedChange = AppSettings::setLoudnessNormalization,
                            )
                        },
                        onClick = { AppSettings.setLoudnessNormalization(!loudnessNormalization) },
                    )
                }
            }
            val loudnessSpeakerTitle = stringResource(R.string.loudness_off_on_speaker)
            row(loudnessSpeakerTitle, "loudness", "speaker", "normalize") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsSubRow(
                        title = loudnessSpeakerTitle,
                        checked = loudnessOffOnSpeaker,
                        onCheckedChange = AppSettings::setLoudnessOffOnSpeaker,
                    )
                }
            }
            val crossfadeTitle = stringResource(R.string.crossfade)
            row(crossfadeTitle, "fade", "gapless") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SliderRow(
                        icon = SfIcons.Waves,
                        title = crossfadeTitle,
                        subtitle = stringResource(R.string.crossfade_subtitle),
                        value = if (crossfade == 0) stringResource(R.string.off) else "${crossfade}s",
                        sliderValue = crossfade.toFloat(),
                        onSliderValue = { AppSettings.setCrossfadeSeconds(it.roundToInt()) },
                        valueRange = 0f..12f,
                        steps = 11,
                    )
                }
            }
            val hapticFeedbackTitle = stringResource(R.string.haptic_feedback)
            row(hapticFeedbackTitle, "haptic", "vibration", "feedback", "touch", "watch") {
                SettingsRow(
                    icon = SfIcons.SmartButton,
                    title = hapticFeedbackTitle,
                    subtitle = stringResource(R.string.haptic_feedback_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hapticFeedback,
                            onCheckedChange = AppSettings::setHapticFeedbackEnabled,
                        )
                    },
                    onClick = { AppSettings.setHapticFeedbackEnabled(!hapticFeedback) },
                )
            }
            val spatialAudioTitle = stringResource(R.string.spatial_audio)
            row(spatialAudioTitle, "surround", "3d") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.SurroundSound,
                        title = spatialAudioTitle,
                        // Widening a JOC stream would fight the object-based mix
                        // Dolby has already spatialized, so the service holds this
                        // off for the duration of an Atmos track — see
                        // `PlaybackService.applySpatialAudioEnabled`. Said on the
                        // row because the switch stays where the listener left it,
                        // and a switch reading "on" over an effect that is not
                        // running is the same silent lie the equaliser screen used
                        // to tell.
                        subtitle = if (playingDolbyAtmos) {
                            stringResource(R.string.spatial_audio_atmos_subtitle)
                        } else {
                            stringResource(R.string.spatial_audio_subtitle)
                        },
                        trailing = {
                            IosSwitch(
                                checked = spatialAudio,
                                onCheckedChange = AppSettings::setSpatialAudio,
                            )
                        },
                        onClick = { AppSettings.setSpatialAudio(!spatialAudio) },
                    )
                }
            }
            // The system panel is not listed here as well. A device with a
            // Dolby or Dirac panel has something BitChord cannot reproduce and
            // keeps its row — but one level in, at the foot of the equaliser
            // screen, rather than as a second equaliser entry alongside ours.
            val equalizerTitle = stringResource(R.string.equalizer)
            row(equalizerTitle, "eq", "bass", "treble") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.Tune,
                        title = equalizerTitle,
                        subtitle = stringResource(R.string.equalizer_subtitle),
                        onClick = onEqualizer,
                    )
                }
            }
        }

        if (shows(SettingsCategory.CONTENT_PREFERENCES)) SearchableSettingsGroup(search, header = stringResource(R.string.content_preferences)) {
            val customizeHomeTitle = stringResource(R.string.customize_home)
            row(customizeHomeTitle, "home", "feed", "sections", "reorder", "layout") {
                SettingsRow(
                    icon = SfIcons.Apps,
                    title = customizeHomeTitle,
                    subtitle = stringResource(R.string.customize_home_subtitle),
                    onClick = onCustomizeHome,
                )
            }
            val speedDialTitle = stringResource(R.string.speed_dial)
            row(speedDialTitle, "speed dial", "listen again", "most played", "grid", "home", "feed") {
                SettingsRow(
                    icon = SfIcons.Apps,
                    title = speedDialTitle,
                    subtitle = stringResource(R.string.speed_dial_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = homeSpeedDial,
                            onCheckedChange = AppSettings::setHomeSpeedDial,
                        )
                    },
                    onClick = { AppSettings.setHomeSpeedDial(!homeSpeedDial) },
                )
            }
            if (homeSpeedDial) {
                val mixesDialTitle = stringResource(R.string.mixes_dial)
                row(mixesDialTitle, "speed dial", "mixes", "random", "swipe", "home", divided = false) {
                    SettingsSubRow(
                        title = mixesDialTitle,
                        subtitle = stringResource(R.string.mixes_dial_subtitle),
                        checked = homeMixesDial,
                        onCheckedChange = AppSettings::setHomeMixesDial,
                        indent = TEXT_INSET - ROW_INSET,
                    )
                }
                val feelingLuckyTitle = stringResource(R.string.feeling_lucky)
                row(feelingLuckyTitle, "speed dial", "dice", "radio", "lucky", "random", "home", divided = false) {
                    SettingsSubRow(
                        title = feelingLuckyTitle,
                        subtitle = stringResource(R.string.feeling_lucky_subtitle),
                        checked = homeFeelingLucky,
                        onCheckedChange = AppSettings::setHomeFeelingLucky,
                        indent = TEXT_INSET - ROW_INSET,
                    )
                }
            }
            val replaceVideosTitle = stringResource(R.string.prefer_music_only)
            row(replaceVideosTitle, "video", "audio", "music video", "convert", "song", "replace", "track") {
                SettingsRow(
                    icon = SfIcons.Video,
                    title = replaceVideosTitle,
                    subtitle = stringResource(R.string.prefer_music_only_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = preferMusicOnly,
                            onCheckedChange = AppSettings::setPreferMusicOnly,
                        )
                    },
                    onClick = { AppSettings.setPreferMusicOnly(!preferMusicOnly) },
                )
            }
            val hideHomeVideosTitle = stringResource(R.string.hide_home_videos)
            row(hideHomeVideosTitle, "video", "music video", "feed", "home") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideHomeVideosTitle,
                    subtitle = stringResource(R.string.hide_home_videos_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideHomeVideos,
                            onCheckedChange = AppSettings::setHideHomeVideos,
                        )
                    },
                    onClick = { AppSettings.setHideHomeVideos(!hideHomeVideos) },
                )
            }
            val hideHomeChipsTitle = stringResource(R.string.hide_home_chips)
            row(hideHomeChipsTitle, "chips", "categories", "tabs", "podcasts", "relax", "feed", "home") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideHomeChipsTitle,
                    trailing = {
                        IosSwitch(
                            checked = hideHomeChips,
                            onCheckedChange = AppSettings::setHideHomeChips,
                        )
                    },
                    onClick = { AppSettings.setHideHomeChips(!hideHomeChips) },
                )
            }
            val squareVideoThumbnailsTitle = stringResource(R.string.square_video_thumbnails)
            row(squareVideoThumbnailsTitle, "video", "thumbnail", "cover", "artwork", "player") {
                SettingsRow(
                    icon = SfIcons.Apps,
                    title = squareVideoThumbnailsTitle,
                    subtitle = stringResource(R.string.square_video_thumbnails_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = squareVideoThumbnails,
                            onCheckedChange = AppSettings::setSquareVideoThumbnails,
                        )
                    },
                    onClick = { AppSettings.setSquareVideoThumbnails(!squareVideoThumbnails) },
                )
            }
            val showNavHomeTitle = stringResource(R.string.nav_show_home)
            row(showNavHomeTitle, "navigation", "bar", "tab", "home") {
                SettingsRow(
                    icon = SfIcons.Apps,
                    title = showNavHomeTitle,
                    subtitle = stringResource(R.string.nav_show_tab_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showNavHome,
                            onCheckedChange = AppSettings::setShowNavHome,
                        )
                    },
                    onClick = { AppSettings.setShowNavHome(!showNavHome) },
                )
            }
            val showNavExploreTitle = stringResource(R.string.nav_show_explore)
            row(showNavExploreTitle, "navigation", "bar", "tab", "explore") {
                SettingsRow(
                    icon = SfIcons.Apps,
                    title = showNavExploreTitle,
                    subtitle = stringResource(R.string.nav_show_tab_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showNavExplore,
                            onCheckedChange = AppSettings::setShowNavExplore,
                        )
                    },
                    onClick = { AppSettings.setShowNavExplore(!showNavExplore) },
                )
            }
            val showNavRadioTitle = stringResource(R.string.nav_show_radio)
            row(showNavRadioTitle, "navigation", "bar", "tab", "radio") {
                SettingsRow(
                    icon = SfIcons.Apps,
                    title = showNavRadioTitle,
                    subtitle = stringResource(R.string.nav_show_tab_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showNavRadio,
                            onCheckedChange = AppSettings::setShowNavRadio,
                        )
                    },
                    onClick = { AppSettings.setShowNavRadio(!showNavRadio) },
                )
            }
            val showNavSearchTitle = stringResource(R.string.nav_show_search)
            row(showNavSearchTitle, "navigation", "bar", "tab", "search") {
                SettingsRow(
                    icon = SfIcons.Apps,
                    title = showNavSearchTitle,
                    subtitle = stringResource(R.string.nav_show_tab_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showNavSearch,
                            onCheckedChange = AppSettings::setShowNavSearch,
                        )
                    },
                    onClick = { AppSettings.setShowNavSearch(!showNavSearch) },
                )
            }
        }

        if (shows(SettingsCategory.PLAYER)) SearchableSettingsGroup(search, header = stringResource(R.string.player_settings)) {
            if (fullBleedArtworkAvailable(windowWidth)) {
                val fullScreenCoverArtTitle = stringResource(R.string.full_screen_cover_art)
                row(fullScreenCoverArtTitle, "artwork", "player") {
                    SettingsRow(
                        icon = SfIcons.Fullscreen,
                        title = fullScreenCoverArtTitle,
                        subtitle = stringResource(R.string.full_screen_cover_art_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = fullBleedArtwork,
                                onCheckedChange = AppSettings::setFullBleedArtwork,
                            )
                        },
                        onClick = { AppSettings.setFullBleedArtwork(!fullBleedArtwork) },
                    )
                }
                if (fullBleedArtwork) {
                    val portraitCoverArtTitle = stringResource(R.string.portrait_cover_art)
                    row(portraitCoverArtTitle, "4:3", "3:4", "portrait", "artwork", "cover", divided = false) {
                        SettingsSubRow(
                            title = portraitCoverArtTitle,
                            checked = portraitCoverArt,
                            onCheckedChange = AppSettings::setPortraitCoverArt,
                        )
                    }
                }
            }
            val showTotalDurationTitle = stringResource(R.string.show_total_duration)
            row(showTotalDurationTitle, "seek bar", "remaining time", "duration", "song length") {
                SettingsRow(
                    icon = SfIcons.Clock,
                    title = showTotalDurationTitle,
                    subtitle = stringResource(R.string.show_total_duration_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showTotalDuration,
                            onCheckedChange = AppSettings::setShowTotalDuration,
                        )
                    },
                    onClick = { AppSettings.setShowTotalDuration(!showTotalDuration) },
                )
            }
            val playerThemeTitle = stringResource(R.string.player_theme)
            row(playerThemeTitle, "background", "player", "mesh", "gradient", "apple", "dynamic", "dominant", "dark", "light", "dual", "legacy", "simple", "blur") {
                SettingsRow(
                    icon = SfIcons.Gradient,
                    title = playerThemeTitle,
                    subtitle = playerTheme.description(),
                    value = playerTheme.localizedLabel(),
                    onClick = { onOpenChoice(SettingsChoiceKind.PLAYER_THEME) },
                )
            }
            val hideStatusBarTitle = stringResource(R.string.hide_status_bar_in_player)
            row(hideStatusBarTitle, "status", "bar", "clock", "battery", "player", "fullscreen", "notch") {
                SettingsRow(
                    icon = SfIcons.Appearance,
                    title = hideStatusBarTitle,
                    subtitle = stringResource(R.string.hide_status_bar_in_player_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideStatusBarInPlayer,
                            onCheckedChange = AppSettings::setHideStatusBarInPlayer,
                        )
                    },
                    onClick = { AppSettings.setHideStatusBarInPlayer(!hideStatusBarInPlayer) },
                )
            }
            val animatedCoverArtTitle = stringResource(R.string.animated_cover_art)
            row(animatedCoverArtTitle, "canvas", "video", "spotify") {
                SettingsRow(
                    icon = SfIcons.Animation,
                    title = animatedCoverArtTitle,
                    subtitle = stringResource(R.string.animated_cover_art_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = animatedCanvas,
                            onCheckedChange = AppSettings::setAnimatedCanvas,
                        )
                    },
                    onClick = { AppSettings.setAnimatedCanvas(!animatedCanvas) },
                )
            }
            if (animatedCanvas) {
                val coverCellularTitle = stringResource(R.string.animated_cover_cellular)
                row(coverCellularTitle, "canvas", "cellular", divided = false) {
                    SettingsSubRow(
                        title = coverCellularTitle,
                        checked = canvasOverCellular,
                        onCheckedChange = AppSettings::setCanvasOverCellular,
                    )
                }
                val spotifyCanvasTitle = stringResource(R.string.integrate_spotify_canvas)
                row(spotifyCanvasTitle, "spotify", "canvas", divided = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSpotifyCanvasAuth)
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = spotifyCanvasTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Chevron()
                    }
                }
            }
            val badgeOpacityTitle = "Audio Quality Badge Opacity"
            row(badgeOpacityTitle, "badge", "lossless", "hi-res", "dolby", "opacity", "transparency", "player") {
                ThinSettingsSliderRow(
                    title = badgeOpacityTitle,
                    valueText = "${(qualityBadgeOpacity * 100f).roundToInt()}%",
                    value = qualityBadgeOpacity,
                    onValueChange = AppSettings::setQualityBadgeOpacity,
                    valueRange = 0f..0.60f,
                    onReset = if (abs(qualityBadgeOpacity - AppSettings.DEFAULT_QUALITY_BADGE_OPACITY) > 0.005f) {
                        { AppSettings.setQualityBadgeOpacity(AppSettings.DEFAULT_QUALITY_BADGE_OPACITY) }
                    } else {
                        null
                    },
                )
            }
            if (syncedLyrics) {
                val lyricsBlurTitle = stringResource(R.string.blur_unfocused_lyrics)
                row(lyricsBlurTitle, "lyrics", "blur") {
                    SettingsRow(
                        icon = SfIcons.BlurOn,
                        title = lyricsBlurTitle,
                        subtitle = stringResource(R.string.blur_unfocused_lyrics_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = lyricsBlur,
                                onCheckedChange = AppSettings::setLyricsBlur,
                            )
                        },
                        onClick = { AppSettings.setLyricsBlur(!lyricsBlur) },
                    )
                }
                val lyricsSourcesTitle = stringResource(R.string.lyrics_sources)
                row(lyricsSourcesTitle, "lyrics", "lrclib") {
                    SettingsRow(
                        icon = SfIcons.Language,
                        title = lyricsSourcesTitle,
                        subtitle = lyricsSources
                            .sortedBy { it.ordinal }
                            .joinToString(", ") { it.label }
                            .ifEmpty { stringResource(R.string.no_lyrics_sources_enabled) },
                        trailing = { Chevron() },
                        onClick = onLyricsSources,
                    )
                }
            }
            val showAudioOutputTitle = stringResource(R.string.show_audio_output_button)
            row(showAudioOutputTitle, "audio", "output", "pipeline", "airplay", "cast", "bottom", "player") {
                SettingsRow(
                    icon = SfIcons.VolumeUp,
                    title = showAudioOutputTitle,
                    subtitle = stringResource(R.string.show_audio_output_button_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showAudioOutputButton,
                            onCheckedChange = AppSettings::setShowAudioOutputButton,
                        )
                    },
                    onClick = { AppSettings.setShowAudioOutputButton(!showAudioOutputButton) },
                )
            }
            val showCastTitle = stringResource(R.string.show_cast_button)
            row(showCastTitle, "cast", "chromecast", "airplay", "bottom", "player", "tv", "speaker") {
                SettingsRow(
                    icon = Icons.Rounded.Cast,
                    title = showCastTitle,
                    subtitle = stringResource(R.string.show_cast_button_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = showCastButton,
                            onCheckedChange = AppSettings::setShowCastButton,
                        )
                    },
                    onClick = { AppSettings.setShowCastButton(!showCastButton) },
                )
            }
            val swipeTrackTitle = "Swipe to change track"
            row(swipeTrackTitle, "swipe", "gesture", "skip", "next", "previous", "track", "song", "artwork", "mini") {
                SettingsRow(
                    icon = SfIcons.Shuffle,
                    title = swipeTrackTitle,
                    subtitle = "Swipe left or right on the player artwork or mini player to skip tracks",
                    trailing = {
                        IosSwitch(
                            checked = swipeToChangeTrack,
                            onCheckedChange = AppSettings::setSwipeToChangeTrack,
                        )
                    },
                    onClick = { AppSettings.setSwipeToChangeTrack(!swipeToChangeTrack) },
                )
            }
        }

        if (shows(SettingsCategory.APPEARANCE)) SearchableSettingsGroup(search, header = stringResource(R.string.appearance)) {
            val fontTitle = stringResource(R.string.font)
            row(fontTitle, "typeface", "sf pro", "legacy") {
                SettingsRow(
                    icon = SfIcons.Font,
                    title = fontTitle,
                    subtitle = appFont.description(),
                    value = appFont.localizedLabel(),
                    onClick = { onOpenChoice(SettingsChoiceKind.FONT) },
                )
            }
            val reduceDynamicBlurTitle = stringResource(R.string.reduce_dynamic_blur)
            row(reduceDynamicBlurTitle, "blur", "performance") {
                SettingsRow(
                    icon = SfIcons.BlurOff,
                    title = reduceDynamicBlurTitle,
                    subtitle = stringResource(R.string.reduce_dynamic_blur_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = reduceDynamicBlur,
                            onCheckedChange = AppSettings::setReduceDynamicBlur,
                        )
                    },
                    onClick = { AppSettings.setReduceDynamicBlur(!reduceDynamicBlur) },
                )
            }
            val disableBlendEffectsTitle = stringResource(R.string.disable_blend_effects)
            row(disableBlendEffectsTitle, "blend", "blending", "colour", "color", "tint", "player", "menu") {
                SettingsRow(
                    icon = SfIcons.Gradient,
                    title = disableBlendEffectsTitle,
                    subtitle = stringResource(R.string.disable_blend_effects_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = disableBlendEffects,
                            onCheckedChange = AppSettings::setDisableBlendEffects,
                        )
                    },
                    onClick = { AppSettings.setDisableBlendEffects(!disableBlendEffects) },
                )
            }
            val liquidGlassTitle = stringResource(R.string.liquid_glass)
            row(liquidGlassTitle, "glass", "blur") {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = liquidGlassTitle,
                    subtitle = stringResource(
                        if (liquidGlassSupported) {
                            R.string.liquid_glass_subtitle
                        } else {
                            R.string.liquid_glass_unavailable
                        },
                    ),
                    enabled = liquidGlassSupported,
                    trailing = {
                        IosSwitch(
                            checked = liquidGlass,
                            onCheckedChange = AppSettings::setLiquidGlass,
                            enabled = liquidGlassSupported,
                        )
                    },
                    onClick = { AppSettings.setLiquidGlass(!liquidGlass) },
                )
            }
            if (liquidGlass && liquidGlassSupported) {
                val animatedNavBarTitle = "Animated Navigation Bar"
                row(animatedNavBarTitle, "animated", "navigation", "bar", "scroll", "collapse", "fold", "mini") {
                    SettingsRow(
                        icon = Icons.Rounded.UnfoldMore,
                        title = animatedNavBarTitle,
                        subtitle = "Fold bars while scrolling down (automatically pauses Tablet Mode and restores it when turned off)",
                        trailing = {
                            IosSwitch(
                                checked = animatedNavBar,
                                onCheckedChange = AppSettings::setAnimatedNavBar,
                            )
                        },
                        onClick = { AppSettings.setAnimatedNavBar(!animatedNavBar) },
                    )
                }
                val glassPerformanceTitle = stringResource(R.string.glass_performance)
                row(glassPerformanceTitle, "glass", "performance", "refraction", "frosted", "lag", divided = false) {
                    SettingsSubRow(
                        title = glassPerformanceTitle,
                        checked = glassPerformance,
                        onCheckedChange = AppSettings::setGlassPerformance,
                    )
                }
                val glassAnimationTitle = "Liquid Glass bar animation"
                row(glassAnimationTitle, "glass", "animation", "bounce", "pill", "navigation", "mini", divided = false) {
                    SettingsSubRow(
                        title = glassAnimationTitle,
                        checked = liquidGlassAnimation,
                        onCheckedChange = AppSettings::setLiquidGlassAnimation,
                        subtitle = "Reactive pill stretch and press animations on Navigation Bar and Mini Player",
                    )
                }
            }
            val dynamicAccentTitle = "Dynamic Color Accent"
            row(dynamicAccentTitle, "dynamic", "color", "accent", "song", "artwork", "theme") {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = dynamicAccentTitle,
                    subtitle = "Matches the app accent color to the current song",
                    trailing = {
                        IosSwitch(
                            checked = dynamicColorAccent,
                            onCheckedChange = AppSettings::setDynamicColorAccent,
                        )
                    },
                    onClick = { AppSettings.setDynamicColorAccent(!dynamicColorAccent) },
                )
            }
            val progressiveBlurTitle = stringResource(R.string.progressive_blur)
            row(progressiveBlurTitle, "blur", "status bar", "top", "progressive") {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = progressiveBlurTitle,
                    subtitle = stringResource(R.string.progressive_blur_subtitle),
                    enabled = !reduceDynamicBlur,
                    trailing = {
                        IosSwitch(
                            checked = progressiveBlur && !reduceDynamicBlur,
                            onCheckedChange = AppSettings::setProgressiveBlur,
                            enabled = !reduceDynamicBlur,
                        )
                    },
                    onClick = { AppSettings.setProgressiveBlur(!progressiveBlur) },
                )
            }
            val fullScreenDetailCoverTitle = stringResource(R.string.full_screen_detail_cover)
            row(fullScreenDetailCoverTitle, "artwork", "album", "playlist", "cover") {
                SettingsRow(
                    icon = SfIcons.Fullscreen,
                    title = fullScreenDetailCoverTitle,
                    subtitle = stringResource(R.string.full_screen_detail_cover_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = fullBleedDetailArtwork,
                            onCheckedChange = AppSettings::setFullBleedDetailArtwork,
                        )
                    },
                    onClick = { AppSettings.setFullBleedDetailArtwork(!fullBleedDetailArtwork) },
                )
            }
            val translationLangTitle = "Translation language"
            val translationLangSubtitle = if (lyricsTranslationLanguage.isBlank()) {
                "Follows the app language"
            } else {
                stringResource(languageDisplayNameRes(lyricsTranslationLanguage))
            }
            row(translationLangTitle, "lyrics", "translation", "language") {
                SettingsRow(
                    icon = SfIcons.Translate,
                    title = translationLangTitle,
                    subtitle = translationLangSubtitle,
                    onClick = { showTranslationLangDialog = true },
                )
            }
            val autoTranslateTitle = "Auto-translate lyrics"
            row(autoTranslateTitle, "lyrics", "translate", "auto", "language") {
                SettingsRow(
                    icon = SfIcons.Language,
                    title = autoTranslateTitle,
                    subtitle = "Automatically translate foreign-language lyrics when loaded",
                    trailing = {
                        IosSwitch(
                            checked = autoTranslateLyrics,
                            onCheckedChange = AppSettings::setAutoTranslateLyrics,
                        )
                    },
                    onClick = { AppSettings.setAutoTranslateLyrics(!autoTranslateLyrics) },
                )
            }
            val autoRomanizeTitle = "Auto-romanize lyrics"
            row(autoRomanizeTitle, "lyrics", "romanize", "pronunciation", "latin", "auto") {
                SettingsRow(
                    icon = SfIcons.Language,
                    title = autoRomanizeTitle,
                    subtitle = "Automatically show romanized pronunciation for non-Latin lyrics",
                    trailing = {
                        IosSwitch(
                            checked = autoRomanizeLyrics,
                            onCheckedChange = AppSettings::setAutoRomanizeLyrics,
                        )
                    },
                    onClick = { AppSettings.setAutoRomanizeLyrics(!autoRomanizeLyrics) },
                )
            }
            val swapTranslatedTitle = "Swap translated lyrics"
            row(swapTranslatedTitle, "lyrics", "translate", "romanize", "swap", "main") {
                SettingsRow(
                    icon = SfIcons.Language,
                    title = swapTranslatedTitle,
                    subtitle = "Show translated or romanized lyrics as the main text with the original underneath",
                    trailing = {
                        IosSwitch(
                            checked = swapTranslatedLyrics,
                            onCheckedChange = AppSettings::setSwapTranslatedLyrics,
                        )
                    },
                    onClick = { AppSettings.setSwapTranslatedLyrics(!swapTranslatedLyrics) },
                )
            }
            val slideSpeedTitle = "App Animation Speed"
            val slideSpeedLabels = listOf("Slow", "Classic", "Smooth", "Snappy", "Fast")
            row(slideSpeedTitle, "animation", "speed", "app", "player", "popup", "menu", "dialog", "sheet", "slide") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ROW_INSET, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = slideSpeedTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = slideSpeedLabels.getOrElse(playerSlideSpeed) { "Smooth" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Controls speed for player transitions, popups, menus, dialogs, and sheets",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    SegmentedControl(
                        options = slideSpeedLabels,
                        selectedIndex = playerSlideSpeed.coerceIn(0, 4),
                        onSelect = { AppSettings.setPlayerSlideSpeed(it) },
                    )
                }
            }
        }

        val cacheUnlimited = cacheLimitBytes == AppSettings.UNLIMITED_CACHE_LIMIT_BYTES
        // The slider's last stop, one step past the largest fixed size, is
        // "Unlimited" — see [AppSettings.setAudioCacheLimitBytes].
        val cacheLimitMb = if (cacheUnlimited) CACHE_UNLIMITED_STOP_MB else (cacheLimitBytes / (1024 * 1024)).toInt()
        val unlimitedLabel = stringResource(R.string.song_cache_unlimited)
        val cacheLimitLabel = if (cacheUnlimited) unlimitedLabel else formatCacheSize(cacheLimitMb)
        if (shows(SettingsCategory.STORAGE_AND_LOCAL_MUSIC)) {
            SearchableSettingsGroup(
                search,
                header = stringResource(R.string.storage),
                suppressHeaderWhenInPage = false,
            ) {
                val showCacheFolderTitle = stringResource(R.string.show_cache_folder)
                row(showCacheFolderTitle, "cache", "cached songs", "library", "folder") {
                    SettingsRow(
                        icon = SfIcons.Cached,
                        title = showCacheFolderTitle,
                        subtitle = stringResource(R.string.show_cache_folder_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = showCacheFolder,
                                onCheckedChange = AppSettings::setShowCacheFolder,
                            )
                        },
                        onClick = { AppSettings.setShowCacheFolder(!showCacheFolder) },
                    )
                }
                val songCacheLimitTitle = stringResource(R.string.song_cache_limit)
                row(songCacheLimitTitle, "cache", "space", "unlimited") {
                    SliderRow(
                        icon = SfIcons.Storage,
                        title = songCacheLimitTitle,
                        subtitle = when {
                            cacheUnlimited -> stringResource(R.string.song_cache_unlimited_subtitle)
                            cacheLimitMb > CACHE_WARNING_MB ->
                                stringResource(R.string.song_cache_large_subtitle, cacheLimitLabel)
                            else -> stringResource(R.string.song_cache_limit_subtitle)
                        },
                        value = cacheLimitLabel,
                        sliderValue = cacheLimitMb.toFloat(),
                        onSliderValue = {
                            AppSettings.setAudioCacheLimitBytes(it.roundToInt().toLong() * 1024 * 1024)
                        },
                        valueRange = (AppSettings.DEFAULT_CACHE_LIMIT_BYTES / (1024 * 1024)).toFloat()..
                            CACHE_UNLIMITED_STOP_MB.toFloat(),
                        steps = 19,
                    )
                }
                val clearSongCacheTitle = stringResource(R.string.clear_song_cache)
                row(clearSongCacheTitle, "cache", "free space") {
                    SettingsRow(
                        icon = SfIcons.DeleteSweep,
                        title = clearSongCacheTitle,
                        subtitle = stringResource(R.string.clear_song_cache_subtitle),
                        onClick = { confirmClearSongCache = true },
                    )
                }
                val clearImageCacheTitle = stringResource(R.string.clear_image_cache)
                row(clearImageCacheTitle, "cache", "artwork", "free space") {
                    SettingsRow(
                        icon = SfIcons.DeleteSweep,
                        title = clearImageCacheTitle,
                        subtitle = stringResource(R.string.clear_image_cache_subtitle),
                        onClick = {
                            val loader = SingletonImageLoader.get(context)
                            loader.memoryCache?.clear()
                            loader.diskCache?.clear()
                            Toast.makeText(context, context.getString(R.string.image_cache_cleared), Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
            SearchableSettingsGroup(
                search,
                header = stringResource(R.string.local_music),
                suppressHeaderWhenInPage = false,
            ) {
                val showLocalMusicTitle = "Show Local Music"
                row(showLocalMusicTitle, "local", "music", "files", "device", "library", "show", "hide") {
                    SettingsRow(
                        icon = SfIcons.Folder,
                        title = showLocalMusicTitle,
                        subtitle = "Show the Local Music section in Library",
                        trailing = {
                            IosSwitch(
                                checked = showLocalMusic,
                                onCheckedChange = AppSettings::setShowLocalMusic,
                            )
                        },
                        onClick = { AppSettings.setShowLocalMusic(!showLocalMusic) },
                    )
                }
                val localMusicFolderTitle = stringResource(R.string.local_music_folder)
                row(localMusicFolderTitle, "folder", "offline", "files") {
                    SettingsRow(
                        icon = SfIcons.Folder,
                        title = localMusicFolderTitle,
                        subtitle = LocalMediaRepository.selectedFolderLabel(localMusicFolderUri)
                            ?: stringResource(R.string.all_audio_folders),
                        onClick = { localMusicFolderPicker.launch(null) },
                    )
                }
                if (localMusicFolderUri.isNotBlank()) {
                    val useAllAudioFoldersTitle = stringResource(R.string.use_all_audio_folders)
                    row(useAllAudioFoldersTitle, "folder") {
                        SettingsRow(
                            icon = SfIcons.LibraryMusic,
                            title = useAllAudioFoldersTitle,
                            subtitle = stringResource(R.string.use_all_audio_folders_subtitle),
                            onClick = { AppSettings.setLocalMusicFolderUri("") },
                        )
                    }
                }
                val filterNonMusicAudioTitle = stringResource(R.string.filter_non_music_audio)
                row(filterNonMusicAudioTitle, "podcast", "recording") {
                    SettingsRow(
                        icon = SfIcons.FilterAlt,
                        title = filterNonMusicAudioTitle,
                        subtitle = stringResource(R.string.filter_non_music_audio_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = filterNonMusicAudio,
                                onCheckedChange = AppSettings::setFilterNonMusicAudio,
                            )
                        },
                        onClick = { AppSettings.setFilterNonMusicAudio(!filterNonMusicAudio) },
                    )
                }
            }
        }

        if (shows(SettingsCategory.YOUR_DATA)) SearchableSettingsGroup(search, header = stringResource(R.string.your_data)) {
            val exportDataTitle = stringResource(R.string.export_data)
            row(exportDataTitle, "backup") {
                SettingsRow(
                    icon = SfIcons.FileUpload,
                    title = exportDataTitle,
                    subtitle = exportStatus ?: stringResource(R.string.export_data_subtitle),
                    onClick = { exportPicker.launch(Backup.suggestedName()) },
                )
            }
            val importDataTitle = stringResource(R.string.import_data)
            row(importDataTitle, "backup", "restore") {
                SettingsRow(
                    icon = SfIcons.FileDownload,
                    title = importDataTitle,
                    subtitle = importStatus ?: stringResource(R.string.import_data_subtitle),
                    onClick = { confirmImport = true },
                )
            }
            val driveBackupTitle = stringResource(R.string.drive_backup_title)
            row(driveBackupTitle, "backup", "restore", "google", "drive", "cloud") {
                DriveBackupSettingsRow(title = driveBackupTitle, onClick = onDriveBackup)
            }
            val importPlaylistTitle = "Import Playlist"
            row(importPlaylistTitle, "import", "playlist", "apple", "spotify", "youtube", "csv", "txt", "m3u") {
                SettingsRow(
                    icon = SfIcons.FileDownload,
                    title = importPlaylistTitle,
                    subtitle = "From Apple Music, Spotify, YouTube URL, or CSV / TXT / M3U file",
                    onClick = onImportPlaylist,
                )
            }
        }

        if (shows(SettingsCategory.CUSTOMISATIONS)) {
            SearchableSettingsGroup(
                search,
                header = "Mini Player",
                suppressHeaderWhenInPage = false,
            ) {
                val miniArtStyleTitle = stringResource(R.string.mini_player_art_style)
                row(miniArtStyleTitle, "mini", "player", "artwork", "cover", "round", "circle", "square", "shape") {
                    SettingsRow(
                        icon = SfIcons.Gradient,
                        title = miniArtStyleTitle,
                        subtitle = "Choose rounded, circle, squircle, square, or capsule artwork",
                        value = miniPlayerArtStyle.label,
                        onClick = { onOpenChoice(SettingsChoiceKind.MINI_PLAYER_ART_STYLE) },
                    )
                }
                val spinningArtTitle = "Spinning Artwork"
                row(spinningArtTitle, "mini", "player", "spin", "rotate", "vinyl", "artwork", "cover") {
                    SettingsRow(
                        icon = SfIcons.Animation,
                        title = spinningArtTitle,
                        subtitle = "Continuously rotate the cover art on the mini player while playing",
                        trailing = {
                            IosSwitch(
                                checked = miniPlayerSpinningArt,
                                onCheckedChange = AppSettings::setMiniPlayerSpinningArt,
                            )
                        },
                        onClick = { AppSettings.setMiniPlayerSpinningArt(!miniPlayerSpinningArt) },
                    )
                }
                val miniArtSizeTitle = "Mini Player Cover Art Size"
                row(miniArtSizeTitle, "mini", "player", "artwork", "cover", "art", "size", "thumbnail", "slider") {
                    ThinSettingsSliderRow(
                        title = miniArtSizeTitle,
                        valueText = if (miniPlayerArtSizeDp == AppSettings.DEFAULT_MINI_PLAYER_ART_SIZE_DP) {
                            "$miniPlayerArtSizeDp dp (Default)"
                        } else {
                            "$miniPlayerArtSizeDp dp"
                        },
                        value = miniPlayerArtSizeDp.toFloat(),
                        onValueChange = { AppSettings.setMiniPlayerArtSizeDp(it.roundToInt()) },
                        valueRange = AppSettings.MIN_MINI_PLAYER_ART_SIZE_DP.toFloat()..
                            AppSettings.MAX_MINI_PLAYER_ART_SIZE_DP.toFloat(),
                        onReset = if (miniPlayerArtSizeDp != AppSettings.DEFAULT_MINI_PLAYER_ART_SIZE_DP) {
                            { AppSettings.setMiniPlayerArtSizeDp(AppSettings.DEFAULT_MINI_PLAYER_ART_SIZE_DP) }
                        } else {
                            null
                        },
                    )
                }
                val defaultIconSize = if (tabletMode) {
                    AppSettings.TABLET_DEFAULT_MINI_PLAYER_ICON_SIZE_DP
                } else {
                    AppSettings.DEFAULT_MINI_PLAYER_ICON_SIZE_DP
                }
                val miniIconSizeTitle = "Mini Player Icon Size"
                row(miniIconSizeTitle, "mini", "player", "icon", "control", "button", "size", "slider") {
                    ThinSettingsSliderRow(
                        title = miniIconSizeTitle,
                        valueText = if (miniPlayerIconSizeDp == defaultIconSize) {
                            "$miniPlayerIconSizeDp dp (Default)"
                        } else {
                            "$miniPlayerIconSizeDp dp"
                        },
                        value = miniPlayerIconSizeDp.toFloat(),
                        onValueChange = { AppSettings.setMiniPlayerIconSizeDp(it.roundToInt()) },
                        valueRange = AppSettings.MIN_MINI_PLAYER_ICON_SIZE_DP.toFloat()..
                            AppSettings.MAX_MINI_PLAYER_ICON_SIZE_DP.toFloat(),
                        onReset = if (miniPlayerIconSizeDp != defaultIconSize) {
                            { AppSettings.setMiniPlayerIconSizeDp(defaultIconSize) }
                        } else {
                            null
                        },
                    )
                }
            }
            SearchableSettingsGroup(
                search,
                header = "Navigation Bar & Mini Player",
                suppressHeaderWhenInPage = false,
            ) {
                val defaultBarWidth = if (tabletMode) {
                    AppSettings.TABLET_DEFAULT_BAR_WIDTH_DP
                } else {
                    AppSettings.DEFAULT_BAR_WIDTH_DP
                }
                val navBarWidthTitle = "Navigation Bar Width"
                row(navBarWidthTitle, "navigation", "bar", "width", "size", "bottom", "tablet") {
                    ThinSettingsSliderRow(
                        title = navBarWidthTitle,
                        valueText = if (navBarWidthDp == defaultBarWidth) {
                            "$navBarWidthDp dp (Default)"
                        } else {
                            "$navBarWidthDp dp"
                        },
                        value = navBarWidthDp.toFloat(),
                        onValueChange = { AppSettings.setNavBarWidthDp(it.roundToInt()) },
                        valueRange = AppSettings.MIN_BAR_WIDTH_DP.toFloat()..
                            AppSettings.MAX_BAR_WIDTH_DP.toFloat(),
                        onReset = if (navBarWidthDp != defaultBarWidth) {
                            { AppSettings.setNavBarWidthDp(defaultBarWidth) }
                        } else {
                            null
                        },
                    )
                }
                val navBarHeightTitle = "Navigation Bar Height"
                row(navBarHeightTitle, "navigation", "bar", "height", "size", "bottom", "tablet") {
                    if (tabletMode) {
                        ThinSettingsSliderRow(
                            title = navBarHeightTitle,
                            valueText = if (tabletNavBarHeightDp == AppSettings.TABLET_DEFAULT_BAR_HEIGHT_DP) {
                                "$tabletNavBarHeightDp dp (Default)"
                            } else {
                                "$tabletNavBarHeightDp dp"
                            },
                            value = tabletNavBarHeightDp.toFloat(),
                            onValueChange = { AppSettings.setTabletNavBarHeightDp(it.roundToInt()) },
                            valueRange = AppSettings.MIN_TABLET_NAV_BAR_HEIGHT_DP.toFloat()..
                                AppSettings.MAX_TABLET_NAV_BAR_HEIGHT_DP.toFloat(),
                            onReset = if (tabletNavBarHeightDp != AppSettings.TABLET_DEFAULT_BAR_HEIGHT_DP) {
                                { AppSettings.setTabletNavBarHeightDp(AppSettings.TABLET_DEFAULT_BAR_HEIGHT_DP) }
                            } else {
                                null
                            },
                        )
                    } else {
                        val actualNavDp = AppSettings.BASE_NAV_BAR_HEIGHT_DP + navBarHeightDp
                        val defaultNormalNavDp = AppSettings.BASE_NAV_BAR_HEIGHT_DP + AppSettings.DEFAULT_NAV_BAR_HEIGHT_DP
                        ThinSettingsSliderRow(
                            title = navBarHeightTitle,
                            valueText = if (navBarHeightDp == AppSettings.DEFAULT_NAV_BAR_HEIGHT_DP) {
                                "$defaultNormalNavDp dp (Default)"
                            } else {
                                "$actualNavDp dp"
                            },
                            value = navBarHeightDp.toFloat(),
                            onValueChange = { AppSettings.setNavBarHeightDp(it.roundToInt()) },
                            valueRange = AppSettings.MIN_NAV_BAR_HEIGHT_DP.toFloat()..
                                AppSettings.MAX_NAV_BAR_HEIGHT_DP.toFloat(),
                            onReset = if (navBarHeightDp != AppSettings.DEFAULT_NAV_BAR_HEIGHT_DP) {
                                { AppSettings.setNavBarHeightDp(AppSettings.DEFAULT_NAV_BAR_HEIGHT_DP) }
                            } else {
                                null
                            },
                        )
                    }
                }
                val miniWidthTitle = "Mini Player Width"
                row(miniWidthTitle, "mini", "player", "width", "size", "bar", "tablet") {
                    ThinSettingsSliderRow(
                        title = miniWidthTitle,
                        valueText = if (miniPlayerWidthDp == defaultBarWidth) {
                            "$miniPlayerWidthDp dp (Default)"
                        } else {
                            "$miniPlayerWidthDp dp"
                        },
                        value = miniPlayerWidthDp.toFloat(),
                        onValueChange = { AppSettings.setMiniPlayerWidthDp(it.roundToInt()) },
                        valueRange = AppSettings.MIN_BAR_WIDTH_DP.toFloat()..
                            AppSettings.MAX_BAR_WIDTH_DP.toFloat(),
                        onReset = if (miniPlayerWidthDp != defaultBarWidth) {
                            { AppSettings.setMiniPlayerWidthDp(defaultBarWidth) }
                        } else {
                            null
                        },
                    )
                }
                val defaultMiniHeight = if (tabletMode) {
                    AppSettings.TABLET_DEFAULT_BAR_HEIGHT_DP
                } else {
                    AppSettings.DEFAULT_MINI_PLAYER_HEIGHT_DP
                }
                val miniHeightTitle = "Mini Player Height"
                row(miniHeightTitle, "mini", "player", "height", "size", "bar", "tablet") {
                    ThinSettingsSliderRow(
                        title = miniHeightTitle,
                        valueText = if (miniPlayerHeightDp == defaultMiniHeight) {
                            "$miniPlayerHeightDp dp (Default)"
                        } else {
                            "$miniPlayerHeightDp dp"
                        },
                        value = miniPlayerHeightDp.toFloat(),
                        onValueChange = { AppSettings.setMiniPlayerHeightDp(it.roundToInt()) },
                        valueRange = AppSettings.MIN_MINI_PLAYER_HEIGHT_DP.toFloat()..
                            AppSettings.MAX_MINI_PLAYER_HEIGHT_DP.toFloat(),
                        onReset = if (miniPlayerHeightDp != defaultMiniHeight) {
                            { AppSettings.setMiniPlayerHeightDp(defaultMiniHeight) }
                        } else {
                            null
                        },
                    )
                }
                val miniOffsetTitle = "Mini Player Content Position"
                row(miniOffsetTitle, "mini", "player", "content", "position", "offset", "horizontal", "shift", "tablet") {
                    ThinSettingsSliderRow(
                        title = miniOffsetTitle,
                        valueText = when {
                            miniPlayerContentOffsetDp == 0 -> "0 dp (Center)"
                            miniPlayerContentOffsetDp > 0 -> "+$miniPlayerContentOffsetDp dp"
                            else -> "$miniPlayerContentOffsetDp dp"
                        },
                        value = miniPlayerContentOffsetDp.toFloat(),
                        onValueChange = { AppSettings.setMiniPlayerContentOffsetDp(it.roundToInt()) },
                        valueRange = AppSettings.MIN_MINI_PLAYER_CONTENT_OFFSET_DP.toFloat()..
                            AppSettings.MAX_MINI_PLAYER_CONTENT_OFFSET_DP.toFloat(),
                        onReset = if (miniPlayerContentOffsetDp != 0) {
                            { AppSettings.setMiniPlayerContentOffsetDp(0) }
                        } else {
                            null
                        },
                    )
                }
                val topNavSizeDepthTitle = "Top Nav Bar Size & Depth"
                val topNavPct = (topNavSizeDepth * 100f).roundToInt()
                val defaultTopNavPct = (AppSettings.DEFAULT_TOP_NAV_SIZE_DEPTH * 100f).roundToInt()
                row(topNavSizeDepthTitle, "top", "nav", "navigation", "bar", "size", "depth", "weight", "bold", "font", "tablet") {
                    ThinSettingsSliderRow(
                        title = topNavSizeDepthTitle,
                        valueText = if (topNavPct == defaultTopNavPct) {
                            "$topNavPct% (Default)"
                        } else {
                            "$topNavPct%"
                        },
                        value = topNavSizeDepth,
                        onValueChange = AppSettings::setTopNavSizeDepth,
                        valueRange = 0f..1f,
                        onReset = if (abs(topNavSizeDepth - AppSettings.DEFAULT_TOP_NAV_SIZE_DEPTH) > 0.005f) {
                            { AppSettings.setTopNavSizeDepth(AppSettings.DEFAULT_TOP_NAV_SIZE_DEPTH) }
                        } else {
                            null
                        },
                    )
                }
            }
            SearchableSettingsGroup(
                search,
                header = "Tablet Mode",
                suppressHeaderWhenInPage = false,
            ) {
                val tabletModeTitle = "Tablet Mode"
                row(tabletModeTitle, "tablet", "mode", "ipad", "pad", "landscape", "3-zone", "three zone", "sidebar") {
                    SettingsRow(
                        icon = BitChordIcons.GridView,
                        title = tabletModeTitle,
                        subtitle = "Apple Music–style 3-zone mini player, 700×60 dp default bars, sidebar, and optional top navigation pill",
                        trailing = {
                            IosSwitch(
                                checked = tabletMode,
                                onCheckedChange = AppSettings::setTabletMode,
                            )
                        },
                        onClick = { AppSettings.setTabletMode(!tabletMode) },
                    )
                }
                if (tabletMode) {
                    val topNavTitle = "Navigation Bar at Top"
                    row(topNavTitle, "navigation", "bar", "top", "tablet", "pill", "sidebar") {
                        SettingsRow(
                            icon = Icons.Rounded.ArrowUpward,
                            title = topNavTitle,
                            subtitle = "Moves the floating navigation pill to top center and turns off Animated Navigation Bar",
                            trailing = {
                                IosSwitch(
                                    checked = tabletNavBarAtTop,
                                    onCheckedChange = AppSettings::setTabletNavBarAtTop,
                                )
                            },
                            onClick = { AppSettings.setTabletNavBarAtTop(!tabletNavBarAtTop) },
                        )
                    }
                    val shuffleRepeatTitle = "Show Shuffle & Repeat"
                    row(shuffleRepeatTitle, "tablet", "mini", "player", "shuffle", "repeat") {
                        SettingsRow(
                            icon = SfIcons.Shuffle,
                            title = shuffleRepeatTitle,
                            subtitle = "Show Shuffle and Repeat controls in the left zone of the tablet mini player",
                            trailing = {
                                IosSwitch(
                                    checked = tabletMiniShowShuffleRepeat,
                                    onCheckedChange = AppSettings::setTabletMiniShowShuffleRepeat,
                                )
                            },
                            onClick = { AppSettings.setTabletMiniShowShuffleRepeat(!tabletMiniShowShuffleRepeat) },
                        )
                    }
                    val miniMenuTitle = "Show 3-dot Menu"
                    row(miniMenuTitle, "tablet", "mini", "player", "menu", "more", "options") {
                        SettingsRow(
                            icon = Icons.Rounded.MoreVert,
                            title = miniMenuTitle,
                            subtitle = "Open the Main Player song menu directly from the right zone",
                            trailing = {
                                IosSwitch(
                                    checked = tabletMiniShowMenu,
                                    onCheckedChange = AppSettings::setTabletMiniShowMenu,
                                )
                            },
                            onClick = { AppSettings.setTabletMiniShowMenu(!tabletMiniShowMenu) },
                        )
                    }
                    val miniLyricsTitle = "Show Lyrics Button"
                    row(miniLyricsTitle, "tablet", "mini", "player", "lyrics") {
                        SettingsRow(
                            icon = BitChordIcons.Lyrics,
                            title = miniLyricsTitle,
                            subtitle = "Show Lyrics shortcut in the right zone of the tablet mini player",
                            trailing = {
                                IosSwitch(
                                    checked = tabletMiniShowLyrics,
                                    onCheckedChange = AppSettings::setTabletMiniShowLyrics,
                                )
                            },
                            onClick = { AppSettings.setTabletMiniShowLyrics(!tabletMiniShowLyrics) },
                        )
                    }
                    val miniAutoplayTitle = "Show Autoplay Button"
                    row(miniAutoplayTitle, "tablet", "mini", "player", "autoplay", "infinite", "infinity") {
                        SettingsRow(
                            icon = BitChordIcons.Infinity,
                            title = miniAutoplayTitle,
                            subtitle = "Show Infinite / Autoplay toggle in the right zone of the tablet mini player",
                            trailing = {
                                IosSwitch(
                                    checked = tabletMiniShowAutoplay,
                                    onCheckedChange = AppSettings::setTabletMiniShowAutoplay,
                                )
                            },
                            onClick = { AppSettings.setTabletMiniShowAutoplay(!tabletMiniShowAutoplay) },
                        )
                    }
                }
            }
            SearchableSettingsGroup(
                search,
                header = "Glass Style & Opacity",
                suppressHeaderWhenInPage = false,
            ) {
                val rimBrightnessTitle = "Rim brightness"
                row(rimBrightnessTitle, "rim", "edge", "border", "brightness", "glass", "highlight", "mini", "navigation") {
                    ThinSettingsSliderRow(
                        title = rimBrightnessTitle,
                        valueText = "${(rimBrightness * 100f).roundToInt()}%",
                        value = rimBrightness,
                        onValueChange = AppSettings::setRimBrightness,
                        valueRange = 0f..1f,
                    )
                }
                val rimColorTitle = "Rim color"
                val rimColorOptions = com.music.ochord.data.settings.RimColor.entries
                row(rimColorTitle, "rim", "color", "colour", "white", "grey", "gray", "border", "glass", "edge") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ROW_INSET, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = rimColorTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = rimColor.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        SegmentedControl(
                            options = rimColorOptions.map { it.label },
                            selectedIndex = rimColorOptions.indexOf(rimColor).coerceAtLeast(0),
                            onSelect = { AppSettings.setRimColor(rimColorOptions[it]) },
                        )
                    }
                }
                val barOpacityTitle = "Bar opacity"
                row(barOpacityTitle, "bar", "opacity", "transparency", "glass", "frost", "navigation", "mini") {
                    ThinSettingsSliderRow(
                        title = barOpacityTitle,
                        valueText = "${(barOpacity * 100f).roundToInt()}%",
                        value = barOpacity,
                        onValueChange = AppSettings::setBarOpacity,
                        valueRange = 0f..1f,
                    )
                }
                val menuOpacityTitle = "Menus & popups opacity"
                row(menuOpacityTitle, "menu", "popup", "dialog", "opacity", "transparency", "glass", "frost") {
                    ThinSettingsSliderRow(
                        title = menuOpacityTitle,
                        valueText = "${(menuOpacity * 100f).roundToInt()}%",
                        value = menuOpacity,
                        onValueChange = AppSettings::setMenuOpacity,
                        valueRange = 0f..1f,
                    )
                }
            }
            SearchableSettingsGroup(
                search,
                header = stringResource(R.string.app_icon),
                suppressHeaderWhenInPage = false,
            ) {
                val appIconTitle = stringResource(R.string.app_icon)
                row(appIconTitle, "icon", "launcher", "logo") {
                    var selectedIcon by remember { mutableStateOf(AppIcon.current(context)) }
                    SettingsRow(icon = SfIcons.Apps, title = appIconTitle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppIcon.entries.forEach { option ->
                            val selected = option == selectedIcon
                            Column(
                                modifier = Modifier
                                    .width(84.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        selectedIcon = option
                                        AppIcon.apply(context, option)
                                    }
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Image(
                                    painter = painterResource(option.previewRes),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                )
                                Text(
                                    text = stringResource(option.labelRes),
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) com.music.ochord.ui.theme.LocalAccentColor.current
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (shows(SettingsCategory.MISCELLANEOUS)) {
            SearchableSettingsGroup(
                search,
                header = stringResource(R.string.miscellaneous),
            ) {
                val highPerformanceModeTitle = stringResource(R.string.high_performance_mode)
                row(highPerformanceModeTitle, "performance", "frame rate", "refresh rate", "hz", "battery", "smooth") {
                    SettingsRow(
                        icon = SfIcons.Performance,
                        title = highPerformanceModeTitle,
                        subtitle = if (highPerformanceMode) {
                            stringResource(R.string.high_performance_active, selectedPerformanceRefreshRate)
                        } else {
                            stringResource(R.string.high_performance_subtitle)
                        },
                        trailing = {
                            IosSwitch(
                                checked = highPerformanceMode,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        showPerformanceWarning = true
                                    } else {
                                        AppSettings.setHighPerformanceMode(false)
                                    }
                                },
                            )
                        },
                        onClick = {
                            if (highPerformanceMode) {
                                AppSettings.setHighPerformanceMode(false)
                            } else {
                                showPerformanceWarning = true
                            }
                        },
                    )
                }
                if (highPerformanceMode) {
                    val refreshRateTitle = stringResource(R.string.refresh_rate)
                    row(refreshRateTitle, "performance", "hz", "frame rate") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ROW_INSET, vertical = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = refreshRateTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "$selectedPerformanceRefreshRate Hz",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            SegmentedControl(
                                options = supportedRefreshRates.map { "$it Hz" },
                                selectedIndex = supportedRefreshRates.indexOf(selectedPerformanceRefreshRate),
                                onSelect = { index ->
                                    AppSettings.setPerformanceRefreshRate(supportedRefreshRates[index])
                                },
                            )
                        }
                    }
                }
                val showQueueHistoryTitle = stringResource(R.string.show_queue_history)
                row(showQueueHistoryTitle, "queue", "history", "previously", "played", "25") {
                    SettingsRow(
                        icon = SfIcons.History,
                        title = showQueueHistoryTitle,
                        subtitle = stringResource(R.string.show_queue_history_subtitle),
                        trailing = {
                            IosSwitch(
                                checked = showQueueHistory,
                                onCheckedChange = AppSettings::setShowQueueHistory,
                            )
                        },
                        onClick = { AppSettings.setShowQueueHistory(!showQueueHistory) },
                    )
                }
                val debugLoggingTitle = "Debug Logging"
                val toggleDebugLogging: (Boolean) -> Unit = { enabled ->
                    if (enabled) {
                        BitChordApplication.resetDebugLog(context)
                        AppSettings.setDebugLoggingEnabled(true)
                    } else {
                        AppSettings.setDebugLoggingEnabled(false)
                        BitChordApplication.shareDebugLogFile(context)
                    }
                }
                row(debugLoggingTitle, "debug", "log", "logging", "report", "file", "share", "diagnostic") {
                    SettingsRow(
                        icon = SfIcons.Bug,
                        title = debugLoggingTitle,
                        subtitle = "Turn on to start recording logs. Turn off to save or share the log file.",
                        trailing = {
                            IosSwitch(
                                checked = debugLoggingEnabled,
                                onCheckedChange = toggleDebugLogging,
                            )
                        },
                        onClick = { toggleDebugLogging(!debugLoggingEnabled) },
                    )
                }
            }
        }

        if (shows(SettingsCategory.LANGUAGE_AND_LOCATION)) SearchableSettingsGroup(
            search,
            header = "Language & Location",
        ) {
            val currentLangTag = AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag() ?: "en"
            val currentLangName = stringResource(languageDisplayNameRes(currentLangTag))
            val appLangTitle = "App Language"
            row(appLangTitle, "language", "locale", "english", "translation") {
                SettingsRow(
                    icon = SfIcons.Language,
                    title = appLangTitle,
                    subtitle = currentLangName,
                    onClick = onAppLanguage,
                )
            }
            val countryTitle = "Country"
            val countryLabel = if (contentCountry.isBlank()) {
                "Automatic"
            } else {
                COUNTRY_OPTIONS.firstOrNull { it.first == contentCountry }?.second ?: contentCountry
            }
            row(countryTitle, "country", "region", "location", "charts", "recommendations") {
                SettingsRow(
                    icon = Icons.Rounded.Language,
                    title = countryTitle,
                    subtitle = "Uses this country for recommendations, charts, and new releases",
                    value = countryLabel,
                    onClick = { showCountryDialog = true },
                )
            }
        }

        // Read after every group above has had its turn at the query, which is
        // what makes this an accurate "nothing here" rather than a guess.
        if (searching && !search.anyMatch) {
            MessageState(stringResource(R.string.settings_search_empty, searchQuery))
        }

        // Dial-style Ochord colophon at the bottom of the main Settings page.
        if (section == null && searchQuery.isBlank()) {
            OchordSettingsFooter(
                version = version,
                updateVersion = updateNoticeVersion,
                onUpdateClick = onUpdateClick,
                onOpenGitHub = { uriHandler.openUri("https://github.com/moaajib/OCHORD") },
                onViewLicense = { showLicenseDialog = true },
                onViewCredits = { showCreditsDialog = true },
                onJoinDiscord = { uriHandler.openUri("https://discord.gg/gCgmFUJWJ5") },
                onBuyCoffee = { uriHandler.openUri("https://buymeacoffee.com/aajib") },
                onDonate = { uriHandler.openUri("https://pages.razorpay.com/fundforacamerabyaajib") },
            )
        }
    }

    if (showCountryDialog) {
        AlertDialog(
            onDismissRequest = { showCountryDialog = false },
            title = { Text("Country") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    COUNTRY_OPTIONS.forEach { (code, name) ->
                        val selected = contentCountry == code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AppSettings.setContentCountry(code)
                                    showCountryDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = SfIcons.Check,
                                    contentDescription = null,
                                    tint = com.music.ochord.ui.theme.LocalAccentColor.current,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCountryDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showTranslationLangDialog) {
        AlertDialog(
            onDismissRequest = { showTranslationLangDialog = false },
            title = { Text("Translation language") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    val options = listOf("" to "Follows the app language") +
                        SUPPORTED_LANGUAGES.map { it.tag to stringResource(it.nameRes) }
                    options.forEach { (tag, label) ->
                        val selected = lyricsTranslationLanguage == tag
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    AppSettings.setLyricsTranslationLanguage(tag)
                                    showTranslationLangDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = SfIcons.Check,
                                    contentDescription = null,
                                    tint = com.music.ochord.ui.theme.LocalAccentColor.current,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTranslationLangDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showLicenseDialog) {
        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = { Text("GNU GPL v3.0 License") },
            text = {
                Text(
                    text = "OCHORD is free software distributed under the GNU General Public License v3.0.\n\n" +
                        "You may copy, modify, and redistribute it under the terms of the GPL v3.0, with no warranty. " +
                        "Source code and full license text are available at https://github.com/moaajib/OCHORD.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLicenseDialog = false
                    uriHandler.openUri("https://www.gnu.org/licenses/gpl-3.0.en.html")
                }) {
                    Text("Open GPL v3.0")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLicenseDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }

    if (showCreditsDialog) {
        AlertDialog(
            onDismissRequest = { showCreditsDialog = false },
            title = { Text("Credits & Notices") },
            text = {
                Text(
                    text = "OCHORD — Maintained by Mohammad Aajib (moaajib).\n\n" +
                        "Forked from BitChord (GNU GPL v3.0) with custom performance, library, navigation, and audio-only Android enhancements.\n\n" +
                        "Built with Jetpack Compose, Media3 / ExoPlayer, OkHttp, Ktor, Coil, Haze, and Material Symbols.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { showCreditsDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }

    // Everything in the Cached songs folder goes with it, so say so first.
    if (confirmClearSongCache) {
        AlertDialog(
            onDismissRequest = { confirmClearSongCache = false },
            title = { Text(stringResource(R.string.clear_song_cache_title)) },
            text = { Text(stringResource(R.string.clear_song_cache_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearSongCache = false
                    AudioCache.clear {
                        Toast.makeText(context, context.getString(R.string.song_cache_cleared), Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text(stringResource(R.string.clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearSongCache = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    // Asked before the picker opens rather than after a file is chosen: the
    // thing being confirmed is that this device's own history is about to be
    // thrown away, and that is true whichever file gets picked.
    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text(stringResource(R.string.import_backup_title)) },
            text = {
                Text(stringResource(R.string.import_backup_warning))
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                }) {
                    Text(stringResource(R.string.choose_file))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showPerformanceWarning) {
        AlertDialog(
            onDismissRequest = { showPerformanceWarning = false },
            title = { Text(stringResource(R.string.high_performance_before_enabling)) },
            text = { Text(stringResource(R.string.high_performance_battery_warning)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPerformanceWarning = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        val settingsIntent = intent.takeIf {
                            it.resolveActivity(context.packageManager) != null
                        } ?: Intent(Settings.ACTION_SETTINGS)
                        batterySettingsLauncher.launch(settingsIntent)
                    },
                ) {
                    Text(stringResource(R.string.open_battery_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPerformanceWarning = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showPerformanceConfirmation) {
        AlertDialog(
            onDismissRequest = { showPerformanceConfirmation = false },
            title = { Text(stringResource(R.string.enable_high_performance_title)) },
            text = { Text(stringResource(R.string.enable_high_performance_confirmation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPerformanceConfirmation = false
                        AppSettings.setHighPerformanceMode(true)
                    },
                ) {
                    Text(stringResource(R.string.enable))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPerformanceConfirmation = false }) {
                    Text(stringResource(R.string.not_yet))
                }
            },
        )
    }

    if (showListenBrainzTokenDialog) {
        var tokenInput by remember { mutableStateOf(listenBrainzToken) }
        AlertDialog(
            onDismissRequest = { showListenBrainzTokenDialog = false },
            title = { Text(stringResource(R.string.listenbrainz_token)) },
            text = {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text(stringResource(R.string.api_token)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    AppSettings.setListenBrainzToken(tokenInput.trim())
                    showListenBrainzTokenDialog = false
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showListenBrainzTokenDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

/** "3 months of listening" — the unit a backup is actually measured in. */
internal fun Context.countOfMonths(months: Int): String = if (months == 0) {
    getString(R.string.no_listening_history)
} else {
    resources.getQuantityString(R.plurals.listening_month_count, months, months)
}

@Composable
private fun AudioQuality.localizedLabel(): String = when (this) {
    AudioQuality.LOW -> stringResource(R.string.low)
    AudioQuality.MEDIUM -> stringResource(R.string.medium)
    AudioQuality.HIGH -> stringResource(R.string.high)
    AudioQuality.LOSSLESS -> stringResource(R.string.lossless)
    AudioQuality.HI_RES_LOSSLESS -> "Hi-Res Lossless"
}

@Composable
private fun DownloadQuality.localizedLabel(): String = when (this) {
    DownloadQuality.STANDARD -> stringResource(R.string.standard)
    DownloadQuality.HIGH -> stringResource(R.string.high)
    DownloadQuality.LOSSLESS -> stringResource(R.string.lossless)
    DownloadQuality.HI_RES_LOSSLESS -> "Hi-Res Lossless"
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ThinSettingsSliderRow(
    title: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    onReset: (() -> Unit)? = null,
) {
    val activeColor = com.music.ochord.ui.theme.LocalAccentColor.current
    val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ROW_INSET, end = ROW_INSET, top = 12.dp, bottom = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onReset != null) {
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelMedium,
                    color = activeColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onReset)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            thumb = {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, activeColor.copy(alpha = 0.55f), CircleShape),
                )
            },
            track = { state ->
                val frac = ((state.value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
                    .coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(inactiveColor),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(activeColor),
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
        )
    }
}

@Composable
private fun ThemeMode.localizedLabel(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.system
        ThemeMode.LIGHT -> R.string.light
        ThemeMode.DARK -> R.string.dark
        ThemeMode.AMOLED -> R.string.amoled
    },
)

@Composable
private fun PlayerTheme.localizedLabel(): String = when (this) {
    PlayerTheme.DEFAULT -> "Artwork Mesh (Classic)"
    PlayerTheme.LEGACY -> "Ambient Blobs (Classic)"
    PlayerTheme.SIMPLE -> "Blurred Cover (Classic)"
    PlayerTheme.APPLE_DYNAMIC -> "Apple Dynamic"
    PlayerTheme.DOMINANT_WASH -> "Dominant Wash"
    PlayerTheme.DARK_ADAPTIVE -> "Dark Adaptive"
    PlayerTheme.LIGHT_ADAPTIVE -> "Light Adaptive"
    PlayerTheme.DUAL_ANGLE -> "Dual Angle"
    PlayerTheme.HORIZONTAL_SWEEP -> "Horizontal Sweep"
    PlayerTheme.OPPOSITE_DIAGONAL -> "Reverse Diagonal"
    PlayerTheme.RADIAL_SPOTLIGHT -> "Radial Spotlight"
    PlayerTheme.DUAL_CORNER_GLOW -> "Dual Corner Glow"
    PlayerTheme.TOP_BLOOM -> "Top Bloom"
    PlayerTheme.BOTTOM_BLOOM -> "Bottom Bloom"
    PlayerTheme.SOFT_TRI_TONE -> "Soft Tri-Tone"
    PlayerTheme.HORIZON_SPLIT -> "Horizon Split"
    PlayerTheme.VIBRANT_VIVID -> "Vibrant Vivid"
    PlayerTheme.WARM_SUNSET -> "Warm Sunset Wash"
    PlayerTheme.COOL_DEEP_FADE -> "Cool Deep Fade"
    PlayerTheme.CINEMA_VIGNETTE -> "Cinema Vignette"
}

@Composable
private fun PlayerTheme.description(): String = when (this) {
    PlayerTheme.DEFAULT -> "Classic smooth seam-anchored mesh from the cover art"
    PlayerTheme.LEGACY -> "Classic four soft drifting colour blobs behind the player"
    PlayerTheme.SIMPLE -> "Classic blurred cover art with a clean dark scrim"
    PlayerTheme.APPLE_DYNAMIC -> "Clean multi-angle dynamic colour gradient matching the cover"
    PlayerTheme.DOMINANT_WASH -> "Smooth plain-colour gradient from the cover's dominant colour"
    PlayerTheme.DARK_ADAPTIVE -> "Deep dark backdrop subtly tinted by the cover's colours"
    PlayerTheme.LIGHT_ADAPTIVE -> "Soft luminous gradient adapted from the cover's lighter tones"
    PlayerTheme.DUAL_ANGLE -> "Diagonal two-tone blend from dominant to secondary cover colour"
    PlayerTheme.HORIZONTAL_SWEEP -> "Smooth left-to-right gradient across dominant and secondary hues"
    PlayerTheme.OPPOSITE_DIAGONAL -> "Bottom-left to top-right sweep reversing the diagonal colour flow"
    PlayerTheme.RADIAL_SPOTLIGHT -> "Soft luminous halo centered behind the artwork fading outward"
    PlayerTheme.DUAL_CORNER_GLOW -> "Opposing corner colour blooms over a calm mid-tone base"
    PlayerTheme.TOP_BLOOM -> "Bright cover tone blooming from the top into a deeper base"
    PlayerTheme.BOTTOM_BLOOM -> "Lifted colour glow rising gently from the bottom edge"
    PlayerTheme.SOFT_TRI_TONE -> "Silky three-hue transition blending top, dominant, and bottom tones"
    PlayerTheme.HORIZON_SPLIT -> "Balanced mid-screen transition between upper and lower artwork hues"
    PlayerTheme.VIBRANT_VIVID -> "Richer, brighter smooth gradient keeping natural colour balance"
    PlayerTheme.WARM_SUNSET -> "Subtly warmed sunset wash derived directly from the cover"
    PlayerTheme.COOL_DEEP_FADE -> "Calm, subtly cooled fade from mid cover into deep night"
    PlayerTheme.CINEMA_VIGNETTE -> "Airy adaptive center framed by smooth softly darkened edges"
}

@Composable
private fun AppFont.localizedLabel(): String = stringResource(
    when (this) {
        AppFont.DEFAULT -> R.string.font_default
        AppFont.LEGACY -> R.string.font_legacy
    },
)

/** The typeface each [AppFont] sets, named under its label. */
@Composable
private fun AppFont.description(): String = stringResource(
    when (this) {
        AppFont.DEFAULT -> R.string.font_default_subtitle
        AppFont.LEGACY -> R.string.font_legacy_subtitle
    },
)

/**
 * Hands the device's own effect panel this app's audio session.
 *
 * Shared with [EqualizerScreen], which offers the same escape hatch a second
 * time next to the equaliser it might be an alternative to.
 */
internal fun openEqualizer(context: Context, sessionId: Int) {
    val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
        putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, context.getString(R.string.no_equalizer), Toast.LENGTH_SHORT).show()
    }
}

/** Above this, the cache limit slider's subtitle warns rather than reassures. */
private const val CACHE_WARNING_MB = 2048

/**
 * Where the cache limit slider's "Unlimited" stop sits: one 512MB step past
 * [AppSettings.MAX_CACHE_LIMIT_BYTES], so the fixed sizes keep their positions.
 */
private const val CACHE_UNLIMITED_STOP_MB = 10 * 1024 + 512

/** "512 MB", "2 GB", "2.5 GB" — whichever reads more naturally at that size. */
private fun formatCacheSize(mb: Int): String {
    if (mb < 1024) return "$mb MB"
    val gb = mb / 1024f
    return if (gb == gb.toInt().toFloat()) "${gb.toInt()} GB" else "%.1f GB".format(Locale.ROOT, gb)
}

/** Who you're signed in as, straight from YouTube Music's account menu. */
@Composable
internal fun AccountCard(
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onClick: (() -> Unit)? = null,
    /** Sits inside a [SettingsGroup] that already supplies the card, so draws none of its own. */
    grouped: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (grouped) {
                    Modifier
                } else {
                    Modifier
                        .padding(horizontal = GROUP_INSET)
                        .clip(GroupShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                },
            )
            .then(
                when {
                    signedIn && onClick != null -> Modifier.clickable(onClick = onClick)
                    !signedIn -> Modifier.clickable(onClick = onSignIn)
                    else -> Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (account?.thumbnailUrl != null) {
            AsyncImage(
                model = account.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(52.dp).clip(CircleShape).thumbnailBorder(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    SfIcons.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = account?.name
                    ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = account?.email?.takeIf { it.isNotBlank() }
                    ?: stringResource(
                        if (signedIn) R.string.youtube_music_account else R.string.tap_to_sign_in_google,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!signedIn) {
            Spacer(Modifier.width(8.dp))
            Chevron()
        }
    }
}

/**
 * A setting the bit-perfect output bypasses, faded and closed to touch while
 * that output is ready. With the mode on but its DAC unplugged the setting
 * works, and looks it.
 *
 * Only the touches that would change something are taken, so the page still
 * scrolls when a swipe starts on one of these rows: the press and the
 * release (no ripple, no click, no switch flip) and a sideways drag (no
 * slider). A vertical drag is left alone, and the list's scrolling still
 * starts from a press that was taken, so it scrolls as from any other row.
 */
@Composable
private fun BypassedByBitPerfect(bypassed: Boolean, content: @Composable () -> Unit) {
    val alpha by animateFloatAsState(if (bypassed) 0.38f else 1f, label = "bypassed")
    // A Column, not a Box: a row can be several stacked pieces (a title row
    // and its control), and a Box would draw them over one another.
    Column(
        Modifier
            .alpha(alpha)
            .then(
                if (bypassed) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
                            var sideways: Boolean? = null
                            var travel = Offset.Zero
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { change ->
                                    when {
                                        change.changedToUpIgnoreConsumed() -> change.consume()
                                        change.positionChanged() -> {
                                            travel += change.positionChange()
                                            if (sideways == null && travel.getDistance() > viewConfiguration.touchSlop / 2) {
                                                sideways = abs(travel.x) > abs(travel.y)
                                            }
                                            if (sideways == true) change.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        content()
    }
}

@Composable
private fun BitPerfectMode.localizedLabel(): String = stringResource(
    when (this) {
        BitPerfectMode.OFF -> R.string.off
        BitPerfectMode.USB_ANDROID -> R.string.bit_perfect_mode_usb_android
        BitPerfectMode.DAP_EXCLUSIVE -> R.string.bit_perfect_mode_dap_exclusive
        BitPerfectMode.USB_DIRECT -> R.string.bit_perfect_mode_usb_direct
    },
)

/** Whether this phone can use [this] at all, independent of what is plugged in. */
private val BitPerfectMode.isSupported: Boolean
    get() = when (this) {
        BitPerfectMode.OFF -> true
        BitPerfectMode.USB_ANDROID -> Build.VERSION.SDK_INT >= 34
        BitPerfectMode.DAP_EXCLUSIVE -> Build.VERSION.SDK_INT >= 27
        BitPerfectMode.USB_DIRECT -> true
    }

@Composable
private fun BitPerfectMode.description(): String = stringResource(
    when {
        this == BitPerfectMode.USB_ANDROID && !isSupported -> R.string.bit_perfect_requires_android_14
        this == BitPerfectMode.DAP_EXCLUSIVE && !isSupported -> R.string.bit_perfect_requires_android_8_1
        this == BitPerfectMode.OFF -> R.string.bit_perfect_mode_off_subtitle
        this == BitPerfectMode.USB_ANDROID -> R.string.bit_perfect_mode_usb_android_subtitle
        this == BitPerfectMode.USB_DIRECT -> R.string.bit_perfect_mode_usb_direct_subtitle
        else -> R.string.bit_perfect_mode_dap_exclusive_subtitle
    },
)

/**
 * What the exclusive output is doing now, rather than what was asked of it:
 * a mode can be on while the playing track still goes through the mixer.
 */
@Composable
private fun bitPerfectSubtitle(mode: BitPerfectMode, status: BitPerfectOutput.Status): String = when {
    mode == BitPerfectMode.OFF || !mode.isSupported -> mode.description()
    status.active && status.dacLimited -> stringResource(
        R.string.bit_perfect_status_dac_limited,
        status.deviceName.orEmpty(),
        "%.1f".format(status.sampleRateHz / 1000.0),
        status.outputBits,
    )
    status.active && !status.exact -> stringResource(
        R.string.bit_perfect_status_inexact,
        status.deviceName.orEmpty(),
    )
    status.active -> stringResource(
        R.string.bit_perfect_status_active,
        status.deviceName.orEmpty(),
        "%.1f".format(status.sampleRateHz / 1000.0),
        status.outputBits,
    )
    status.fallbackReason != null -> stringResource(R.string.bit_perfect_status_unavailable, status.fallbackReason)
    else -> stringResource(R.string.bit_perfect_status_waiting)
}

// ---- Building blocks --------------------------------------------------------

internal val GroupShape = RoundedCornerShape(14.dp)
internal val GROUP_INSET = 16.dp
internal val ROW_INSET = 16.dp
internal val ICON_SIZE = 22.dp
internal val ICON_GAP = 14.dp

/** Where a row's text starts — dividers are inset to match, as on iOS. */
internal val TEXT_INSET = ROW_INSET + ICON_SIZE + ICON_GAP

/**
 * What is typed into the field under the Settings title, and whether anything
 * on the screen has answered to it.
 *
 * A blank query matches everything, so the screen with the field untouched is
 * the screen as it was before there was a field. Rows ask [matches] as they
 * are composed; the empty state at the foot of the list reads [anyMatch] after
 * every group has had its turn, which is why this is made fresh on each pass
 * rather than remembered.
 */
private class SettingsSearch(
    query: String,
    /** Drawing one category's page rather than the main one: its top bar names it. */
    val inPage: Boolean = false,
) {
    // Trimmed, because a trailing space is a typo rather than a search for
    // something ending in one — and on a phone keyboard it is one keystroke
    // away from every word typed.
    private val needle = query.trim()

    var anyMatch = false
        private set

    fun matches(vararg keywords: String?): Boolean {
        val hit = needle.isEmpty() ||
            keywords.any { it?.contains(needle, ignoreCase = true) == true }
        if (hit) anyMatch = true
        return hit
    }
}

/** Collects the rows of one group that survived the search. */
private class SettingsGroupScope(
    private val search: SettingsSearch,
    private val header: String?,
) {
    class Entry(val divided: Boolean, val content: @Composable () -> Unit)

    val entries = mutableListOf<Entry>()

    /**
     * One searchable setting. [keywords] is everything somebody might type
     * looking for it: its title at least, plus whatever its subtitle or the
     * controls under it say that the title doesn't — "Spotify", say, for the
     * canvas link that lives under Animated cover art.
     *
     * [divided] is false for the rows drawn as part of the row above them
     * rather than as settings in their own right, so they keep hugging their
     * parent when both survive the filter.
     */
    fun row(
        vararg keywords: String?,
        divided: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        // The header counts for every row beneath it: searching "playback"
        // should turn up the playback group entire, not nothing at all.
        if (search.matches(header, *keywords)) entries += Entry(divided, content)
    }
}

/**
 * A [SettingsGroup] whose rows are filtered by the search field, and which
 * takes itself off the screen when none of them are left. Dividers fall
 * between the rows that survived rather than around the gaps left by the ones
 * that didn't, so a filtered card is indistinguishable from a hand-written one.
 *
 * Inline so [content] is not a restartable lambda of its own. It only collects
 * rows into [SettingsGroupScope.entries], and drawing them happens here: as its
 * own recompose scope, a setting it reads — Automix hiding the crossfade
 * slider, say — re-ran it alone, filling a list nothing redrew, and the row
 * only came or went whenever something else recomposed the screen.
 */
@Composable
private inline fun SearchableSettingsGroup(
    search: SettingsSearch,
    header: String? = null,
    footer: String? = null,
    topSpacing: Dp = 26.dp,
    suppressHeaderWhenInPage: Boolean = true,
    content: @Composable SettingsGroupScope.() -> Unit,
) {
    val scope = SettingsGroupScope(search, header)
    scope.content()
    if (scope.entries.isEmpty()) return
    // A category's page is titled by its large heading; the header over its
    // first card would only say the same word again. Secondary cards inside
    // the same page opt out so they keep their section header and spacing.
    val inPageHeader = suppressHeaderWhenInPage && header != null && search.inPage
    SettingsGroup(
        header = header.takeUnless { inPageHeader },
        footer = footer,
        topSpacing = if (inPageHeader) 0.dp else topSpacing,
    ) {
        scope.entries.forEachIndexed { index, entry ->
            when {
                index > 0 && entry.divided -> RowDivider()
                // An undivided row is drawn tight to the top because something
                // it belongs to is usually above it. Filtered down to itself it
                // has nothing to sit under, so it is given that room back.
                index == 0 && !entry.divided -> Spacer(Modifier.height(10.dp))
            }
            CompositionLocalProvider(LocalSubRowStandalone provides entry.divided) {
                entry.content()
            }
        }
    }
}

/**
 * The large heading a Settings page leads with, under the bar's own small one —
 * the main page's "Settings", and every page opened from it.
 */
@Composable
internal fun SettingsPageTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
    )
}

/**
 * One inset card of rows, with an uppercase header above and an optional
 * plain-language [footer] below. Rows are separated by [RowDivider].
 */
@Composable
internal fun SettingsGroup(
    header: String? = null,
    footer: String? = null,
    /** Room above the card, where there is no [header] to provide it. */
    topSpacing: Dp = 26.dp,
    content: @Composable () -> Unit,
) {
    if (header != null) {
        Text(
            text = header.uppercase(Locale.ROOT),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET,
                top = 26.dp,
                bottom = 8.dp,
            ),
        )
    } else {
        Spacer(Modifier.height(topSpacing))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET)
            .clip(GroupShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        content()
    }
    if (footer != null) {
        Text(
            text = footer,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET + 4.dp,
                top = 8.dp,
            ),
        )
    }
}

@Composable
internal fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = TEXT_INSET),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline,
    )
}

/**
 * A row's description with what tapping the row does set under it in
 * [actionColor] — for rows whose action is too long to sit on the right.
 */
@Composable
private fun SubtitleWithAction(
    subtitle: String,
    action: String,
    actionColor: Color = MaterialTheme.colorScheme.primary,
) {
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 5,
    )
    Text(
        text = action,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = actionColor,
        modifier = Modifier.padding(top = 6.dp),
    )
}

/**
 * The standard row: glyph, title, optional subtitle, and on the right either
 * [trailing] (a switch, say) or the current [value] followed by a chevron.
 *
 * [iconPainter] is for the handful of rows whose glyph is a drawable rather
 * than a Material icon — the Dolby double-D, which is a mark and not something
 * to approximate with the nearest speaker outline. Exactly one of it and [icon]
 * is expected; the painter wins where both are given.
 *
 * [iconContent] takes the glyph's place outright — the account row's avatar —
 * and wins over both.
 */
@Composable
internal fun SettingsRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    value: String? = null,
    badge: String? = null,
    enabled: Boolean = true,
    iconPainter: Painter? = null,
    iconContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = 52.dp)
            .padding(horizontal = ROW_INSET, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconContent != null) {
            iconContent()
        } else if (iconPainter != null) {
            Icon(
                painter = iconPainter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
        }
        Spacer(Modifier.width(ICON_GAP))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            if (subtitleContent != null) {
                subtitleContent()
            } else if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (trailing != null) {
            trailing()
        } else if (value != null || onClick != null) {
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.width(4.dp))
            }
            Chevron()
        }
    }
}

/**
 * Whether the [SettingsSubRow] being drawn is a row of its own, under a
 * divider or at the top of its card, rather than hanging off the row above.
 * Set per row by [SearchableSettingsGroup], which knows which rows are divided.
 */
private val LocalSubRowStandalone = staticCompositionLocalOf { false }

/**
 * A toggle that reads as part of the option above it rather than a setting
 * of its own: no icon, no divider, and pulled up close against its parent
 * instead of getting the same breathing room a full [SettingsRow] gets.
 *
 * Also drawn as a plain toggle row of its own, under a divider. There it gets
 * the same gap above its title as below it, or the title sits on the line.
 */
@Composable
internal fun SettingsSubRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    badge: String? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
    indent: Dp = 0.dp,
    titleMaxLines: Int = 1,
    subtitleEndPadding: Dp = 0.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .alpha(if (enabled) 1f else 0.45f)
            .padding(
                start = ROW_INSET + indent,
                end = ROW_INSET,
                top = if (LocalSubRowStandalone.current) 10.dp else 0.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = titleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    modifier = Modifier.padding(end = subtitleEndPadding),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        IosSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

/** Marks the connection whose ceiling is actually in force right now. */
@Composable
internal fun Badge(text: String) {
    Text(
        text = text.uppercase(Locale.ROOT),
        style = MaterialTheme.typography.labelSmall,
        color = com.music.ochord.ui.theme.LocalAccentColor.current,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(com.music.ochord.ui.theme.LocalAccentColor.current.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
internal fun Chevron() {
    Icon(
        SfIcons.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(20.dp),
    )
}

/** A continuous setting: label and current value on one line, track beneath. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SliderRow(
    icon: ImageVector,
    title: String,
    value: String,
    sliderValue: Float,
    onSliderValue: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    subtitle: String? = null,
) {
    val colors = SliderDefaults.colors(
        thumbColor = com.music.ochord.ui.theme.LocalAccentColor.current,
        activeTrackColor = com.music.ochord.ui.theme.LocalAccentColor.current,
        inactiveTrackColor = MaterialTheme.colorScheme.outline,
    )
    Column(Modifier.padding(start = ROW_INSET, end = ROW_INSET, top = 12.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
            Spacer(Modifier.width(ICON_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = sliderValue,
            onValueChange = onSliderValue,
            valueRange = valueRange,
            steps = steps,
            colors = colors,
            // Bare track: the step ticks and the end-stop dot are noise when the
            // value is already spelled out on the line above.
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    colors = colors,
                    drawStopIndicator = null,
                    drawTick = { _, _ -> },
                )
            },
            modifier = Modifier.padding(start = ICON_SIZE + ICON_GAP),
        )
    }
}

/** Sign out: centered, accent-coloured, no glyph — the shape of a real one. */
@Composable
internal fun DestructiveRow(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * Sliding pill selector, for the handful of settings with two or three states —
 * and the Search tab's source switcher. See [PillSegmentedControl].
 */
@Composable
internal fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabled: Set<Int> = emptySet(),
) {
    PillSegmentedControl(options, selectedIndex, onSelect, modifier, enabled, disabled)
}

// ---- Pages ------------------------------------------------------------------

/**
 * The groups of Settings that are pages of their own, in the order the main
 * page lists them. Account, Listen Together and Audio quality aren't here:
 * they stay on the main page, where they always were.
 */
enum class SettingsCategory(@param:StringRes val title: Int) {
    DOWNLOADS(R.string.downloads),
    PLAYBACK(R.string.playback),
    CONTENT_PREFERENCES(R.string.content_preferences),
    PLAYER(R.string.player_settings),
    APPEARANCE(R.string.appearance),
    STORAGE_AND_LOCAL_MUSIC(R.string.storage_and_local_music),
    YOUR_DATA(R.string.your_data),
    CUSTOMISATIONS(R.string.customisations),
    MISCELLANEOUS(R.string.miscellaneous),
    LANGUAGE_AND_LOCATION(R.string.language_and_location),
    ;

    val icon: ImageVector
        get() = when (this) {
            DOWNLOADS -> SfIcons.Download
            PLAYBACK -> SfIcons.PlayCircle
            CONTENT_PREFERENCES -> SfIcons.Video
            PLAYER -> Icons.Rounded.Album
            APPEARANCE -> SfIcons.Appearance
            STORAGE_AND_LOCAL_MUSIC -> SfIcons.Storage
            YOUR_DATA -> SfIcons.YourData
            CUSTOMISATIONS -> Icons.Rounded.Tune
            MISCELLANEOUS -> SfIcons.Miscellaneous
            LANGUAGE_AND_LOCATION -> SfIcons.Language
        }
}

private val COUNTRY_OPTIONS = listOf(
    "" to "Automatic",
    "IN" to "India",
    "US" to "United States",
    "GB" to "United Kingdom",
    "CA" to "Canada",
    "AU" to "Australia",
    "DE" to "Germany",
    "FR" to "France",
    "ES" to "Spain",
    "IT" to "Italy",
    "JP" to "Japan",
    "KR" to "South Korea",
    "BR" to "Brazil",
    "MX" to "Mexico",
    "ID" to "Indonesia",
    "PH" to "Philippines",
    "SG" to "Singapore",
    "AE" to "United Arab Emirates",
    "PK" to "Pakistan",
    "BD" to "Bangladesh",
    "NL" to "Netherlands",
    "SE" to "Sweden",
    "PL" to "Poland",
    "TR" to "Turkey",
)

@Composable
private fun OchordSettingsFooter(
    version: String,
    updateVersion: String?,
    onUpdateClick: (() -> Unit)?,
    onOpenGitHub: () -> Unit,
    onViewLicense: () -> Unit,
    onViewCredits: () -> Unit,
    onJoinDiscord: () -> Unit = {},
    onBuyCoffee: () -> Unit = {},
    onDonate: () -> Unit = {},
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painter = composePainterResource(Res.drawable.ochord_silver_logo),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = "OCHORD",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.W800,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "v$version",
                style = MaterialTheme.typography.bodySmall,
                color = muted,
            )
            Text("·", style = MaterialTheme.typography.bodySmall, color = muted)
            Text(
                text = "GitHub",
                style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                fontWeight = FontWeight.W600,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.clickable(onClick = onOpenGitHub),
            )
        }
        Spacer(Modifier.height(16.dp))
        val pillText = if (updateVersion != null) {
            "Update available ($updateVersion)"
        } else {
            "You have the latest version ($version)"
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                .clickable(enabled = updateVersion != null && onUpdateClick != null) {
                    onUpdateClick?.invoke()
                }
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = pillText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.W600,
                color = if (updateVersion != null) com.music.ochord.ui.theme.LocalAccentColor.current else MaterialTheme.colorScheme.onBackground,
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = "OCHORD · Copyright © 2026 Mohammad Aajib",
            style = MaterialTheme.typography.labelSmall,
            color = muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "Based on BitChord. Free software under the GNU GPL v3.0: you may copy, modify, and redistribute it under its terms, with no warranty.\nForks must preserve this attribution.",
            style = MaterialTheme.typography.labelSmall,
            color = muted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "View License",
                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.Underline),
                fontWeight = FontWeight.W600,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.clickable(onClick = onViewLicense),
            )
            Text("·", style = MaterialTheme.typography.labelSmall, color = muted)
            Text(
                text = "Credits & Notices",
                style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.Underline),
                fontWeight = FontWeight.W600,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.clickable(onClick = onViewCredits),
            )
        }
        Spacer(Modifier.height(14.dp))
        val accent = com.music.ochord.ui.theme.LocalAccentColor.current
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FooterActionPill(
                    icon = Icons.Rounded.Groups,
                    label = "Discord",
                    tint = MaterialTheme.colorScheme.onBackground,
                    container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    onClick = onJoinDiscord,
                )
                FooterActionPill(
                    icon = Icons.Rounded.LocalCafe,
                    label = "Buy Me a Coffee",
                    tint = accent,
                    container = accent.copy(alpha = 0.14f),
                    onClick = onBuyCoffee,
                )
            }
            FooterActionPill(
                icon = Icons.Rounded.Favorite,
                label = "Donate · Camera Fund",
                tint = accent,
                container = accent.copy(alpha = 0.14f),
                onClick = onDonate,
            )
        }
    }
}

@Composable
private fun FooterActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    container: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.W600,
            color = tint,
            maxLines = 1,
        )
    }
}

/** The settings whose options are a page of their own — see [SettingsChoicePage]. */
enum class SettingsChoiceKind(@param:StringRes val title: Int) {
    AUDIO_QUALITY_WIFI(R.string.on_wifi),
    AUDIO_QUALITY_CELLULAR(R.string.on_mobile_data),
    DOWNLOAD_QUALITY(R.string.download_quality),
    BIT_PERFECT(R.string.bit_perfect_output),
    FONT(R.string.font),
    PLAYER_THEME(R.string.player_theme),
    MINI_PLAYER_ART_STYLE(R.string.mini_player_art_style),
}

/** The main page's list of categories: a glyph and a name each, and a chevron into it. */
@Composable
private fun SettingsCategoryList(onOpen: (SettingsCategory) -> Unit) {
    SettingsGroup {
        SettingsCategory.entries.forEachIndexed { index, category ->
            if (index > 0) RowDivider()
            SettingsRow(
                icon = category.icon,
                title = stringResource(category.title),
                onClick = { onOpen(category) },
            )
        }
    }
}

/**
 * One of [SettingsChoiceKind]'s settings as a page: its options in a card,
 * the one in force ticked, and what the choice is about in the footer. A pick
 * is saved at once and [onChosen] then leaves the page, as the drawer this
 * replaces closed on one.
 */
@Composable
fun SettingsChoicePage(
    choice: SettingsChoiceKind,
    onChosen: () -> Unit,
    /** Asks before a bit-perfect mode is turned on — see [SettingsScreen]. */
    onConfirmBitPerfect: (BitPerfectMode) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        SettingsPageTitle(stringResource(choice.title))
        when (choice) {
            SettingsChoiceKind.AUDIO_QUALITY_WIFI, SettingsChoiceKind.AUDIO_QUALITY_CELLULAR -> {
                val wifi = choice == SettingsChoiceKind.AUDIO_QUALITY_WIFI
                val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
                val cellularQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
                ChoiceGroup(
                    // Best first — the option most people want shouldn't be last.
                    options = AudioQuality.entries.reversed(),
                    selected = if (wifi) wifiQuality else cellularQuality,
                    label = { it.localizedLabel() },
                    detail = { stringResource(R.string.quality_hourly, it.detail, it.hourly) },
                    footer = stringResource(
                        R.string.audio_quality_connection,
                        stringResource(if (wifi) R.string.wifi else R.string.mobile_data).lowercase(Locale.getDefault()),
                    ),
                ) { quality ->
                    // Writes the one ceiling being edited and nothing else —
                    // which sources a rung consults is read per stream off the
                    // connection in force; see [AudioQuality.permits].
                    if (wifi) AppSettings.setAudioQualityWifi(quality) else AppSettings.setAudioQualityCellular(quality)
                    onChosen()
                }
            }

            // Priced per track rather than per hour, unlike the streaming
            // ceilings: a stream is paid for again on every replay, a download
            // once. Same list, different question.
            SettingsChoiceKind.DOWNLOAD_QUALITY -> {
                val selected by AppSettings.downloadQuality.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = DownloadQuality.entries.reversed(),
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { stringResource(R.string.quality_per_track, it.detail, it.perTrack) },
                    footer = stringResource(R.string.download_quality_dialog_subtitle),
                ) { quality ->
                    AppSettings.setDownloadQuality(quality)
                    onChosen()
                }
            }

            SettingsChoiceKind.BIT_PERFECT -> {
                val selected by AppSettings.bitPerfectMode.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = BitPerfectMode.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { it.description() },
                    footer = stringResource(R.string.bit_perfect_sheet_warning),
                    enabled = { it.isSupported },
                ) { mode ->
                    onChosen()
                    // Leaving the mode needs no warning; entering it hands
                    // volume to the DAC, at full scale.
                    if (mode == BitPerfectMode.OFF) AppSettings.setBitPerfectMode(mode) else onConfirmBitPerfect(mode)
                }
            }

            SettingsChoiceKind.FONT -> {
                val selected by AppSettings.appFont.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = AppFont.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { it.description() },
                    footer = stringResource(R.string.font_footer),
                ) { font ->
                    AppSettings.setAppFont(font)
                    onChosen()
                }
            }

            SettingsChoiceKind.PLAYER_THEME -> {
                val selected by AppSettings.playerTheme.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = PlayerTheme.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = { it.description() },
                    footer = "Includes the classic themes plus smooth plain-colour gradients that dynamically adapt to each song's cover art.",
                ) { theme ->
                    AppSettings.setPlayerTheme(theme)
                    onChosen()
                }
            }

            SettingsChoiceKind.MINI_PLAYER_ART_STYLE -> {
                val selected by AppSettings.miniPlayerArtStyle.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = MiniPlayerArtStyle.entries,
                    selected = selected,
                    label = { it.label },
                    detail = { style ->
                        when (style) {
                            MiniPlayerArtStyle.ROUNDED -> "Standard rounded corners matching list artwork"
                            MiniPlayerArtStyle.CIRCLE -> "Full circle — pairs great with Spinning Artwork"
                            MiniPlayerArtStyle.SQUIRCLE -> "Extra-soft Apple-style squircle corners"
                            MiniPlayerArtStyle.SHARP -> "Clean crisp square edges"
                            MiniPlayerArtStyle.SOFT_PILL -> "Soft rounded capsule corners"
                        }
                    },
                    footer = "Applies to both the standard mini player and Liquid Glass docked player.",
                ) { style ->
                    AppSettings.setMiniPlayerArtStyle(style)
                    onChosen()
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

/**
 * A card of options, one of them ticked: the body of every choice page. A
 * label and a dimmer line under it per option; [enabled] greys out the ones
 * this device can't take.
 */
@Composable
internal fun <T> ChoiceGroup(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    footer: String?,
    detail: (@Composable (T) -> String)? = null,
    enabled: (T) -> Boolean = { true },
    /** Set where the card is one of several on its page rather than the whole of it. */
    header: String? = null,
    onSelect: (T) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    // Every page it is the body of leads with its large heading — see
    // [SettingsPageTitle], whose own bottom padding is all the room it needs.
    SettingsGroup(header = header, footer = footer, topSpacing = 0.dp) {
        options.forEachIndexed { index, option ->
            if (index > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = ROW_INSET),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            val available = enabled(option)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = available) {
                        if (HapticsSettings.enabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSelect(option)
                    }
                    .alpha(if (available) 1f else 0.45f)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = ROW_INSET, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    detail?.let {
                        Text(
                            text = it(option),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (option == selected) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        SfIcons.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = com.music.ochord.ui.theme.LocalAccentColor.current,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
