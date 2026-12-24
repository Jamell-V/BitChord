@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.music.bitchord.ui.screens

import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.wear.WatchInstaller
import android.content.Context
import androidx.annotation.StringRes
import android.content.Intent
import android.media.AudioFormat
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import com.music.bitchord.ui.components.springClick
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.filled.Download as FilledDownload
import androidx.compose.material.icons.filled.Palette as FilledPalette
import androidx.compose.material.icons.filled.Brush as FilledBrush
import androidx.compose.material.icons.filled.Dashboard as FilledDashboard
import androidx.compose.material.icons.filled.Storage as FilledStorage
import androidx.compose.material.icons.filled.Cloud as FilledCloud
import androidx.compose.material.icons.filled.Person as FilledPerson
import androidx.compose.material.icons.filled.Groups as FilledGroups
import androidx.compose.material.icons.filled.Extension as FilledExtension
import androidx.compose.material.icons.filled.Wifi as FilledWifi
import androidx.compose.material.icons.filled.SignalCellularAlt as FilledSignalCellularAlt
import androidx.compose.material.icons.outlined.PlayCircleOutline as OutlinedPlayCircle
import androidx.compose.material.icons.outlined.Speed as OutlinedSpeed
import androidx.compose.material.icons.outlined.LibraryMusic as OutlinedLibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FormatLineSpacing
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOff
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness4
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
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WebAssetOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Wifi
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import com.music.bitchord.data.lyrics.translationLanguageName
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.music.bitchord.ui.components.IosSwitch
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import com.music.bitchord.AppIcon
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
import com.music.bitchord.ui.components.PillSegmentedControl
import com.music.bitchord.ui.components.isGlassSupported
import com.music.bitchord.ui.drawSoftPatches
import com.music.bitchord.ui.components.languageDisplayNameRes
import com.music.bitchord.ui.components.MessageState
import com.music.bitchord.ui.components.SearchField
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.performance.resolvePerformanceRefreshRate
import com.music.bitchord.ui.performance.supportedPerformanceRefreshRates
import com.music.bitchord.data.model.Account
import com.music.bitchord.data.LocalMediaRepository
import com.music.bitchord.data.NerdStats
import com.music.bitchord.data.scrobbling.LastFM
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.OutputPcmMode
import com.music.bitchord.data.settings.BitPerfectMode
import com.music.bitchord.playback.AudioOutputStatus
import com.music.bitchord.playback.audio.bitperfect.BitPerfectOutput
import com.music.bitchord.data.settings.AutomixPerformanceMode
import com.music.bitchord.playback.smart.AutomixModels
import com.music.bitchord.R
import com.music.bitchord.data.sources.DeviceCodecs
import com.music.bitchord.data.settings.AudioQuality
import com.music.bitchord.data.settings.DownloadQuality
import com.music.bitchord.data.settings.ThemeMode
import com.music.bitchord.data.settings.AppFont
import com.music.bitchord.data.settings.PlayerTheme
import com.music.bitchord.data.stats.Backup
import com.music.bitchord.playback.AudioCache
import com.music.bitchord.ui.player.fullBleedArtworkAvailable
import kotlinx.coroutines.launch
import com.music.bitchord.BuildConfig
import com.music.bitchord.data.AppUpdateChecker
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
    onOpenReplay: () -> Unit,
    /** Opens [DriveBackupScreen], under Backup and Restore. */
    onDriveBackup: () -> Unit,
    onLyricsSources: () -> Unit,
    onTranslationLanguage: () -> Unit,
    onSources: () -> Unit,
    onListenTogether: () -> Unit,
    onWearOs: () -> Unit,
    onSpotifyCanvasAuth: () -> Unit,
    onAppLanguage: () -> Unit,
    onEditSignatureApi: () -> Unit,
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
) {
    val context = LocalContext.current

    val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val cellularQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
    val metered by AppSettings.meteredConnection.collectAsStateWithLifecycle()
    val crossfade by AppSettings.crossfadeSeconds.collectAsStateWithLifecycle()
    val smartFade by AppSettings.smartFadeEnabled.collectAsStateWithLifecycle()
    val automixModels by AutomixModels.state.collectAsStateWithLifecycle()
    val automixPerformance by AppSettings.automixPerformanceMode.collectAsStateWithLifecycle()
    val skipSilence by AppSettings.skipSilence.collectAsStateWithLifecycle()
    val sleepTimerFadeOut by AppSettings.sleepTimerFadeOut.collectAsStateWithLifecycle()
    val dolbyAtmos by AppSettings.dolbyAtmos.collectAsStateWithLifecycle()
    val directSourceStream by AppSettings.directSourceStream.collectAsStateWithLifecycle()
    // A property of the hardware, so it is read once rather than remembered
    // against a key that can never change — see [DeviceCodecs.playsDolbyAtmos],
    // which caches the codec-list walk for the life of the process.
    val dolbyAtmosSupported = DeviceCodecs.playsDolbyAtmos
    val spatialAudio by AppSettings.spatialAudio.collectAsStateWithLifecycle()
    val nerdStats by AppSettings.showNerdStats.collectAsStateWithLifecycle()
    val bestPart by AppSettings.showBestPart.collectAsStateWithLifecycle()
    val listenTogetherButton by AppSettings.showListenTogetherButton.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val disableBlendEffects by AppSettings.disableBlendEffects.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val progressiveBlur by AppSettings.progressiveBlur.collectAsStateWithLifecycle()
    val liquidGlassSupported = isGlassSupported()
    val lyricsBlur by AppSettings.lyricsBlur.collectAsStateWithLifecycle()
    val animatedCanvas by AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val canvasOverCellular by AppSettings.canvasOverCellular.collectAsStateWithLifecycle()
    val signatureApiEnabled by AppSettings.signatureApiEnabled.collectAsStateWithLifecycle()
    val signatureApiUrl by AppSettings.signatureApiUrl.collectAsStateWithLifecycle()
    val fullBleedArtwork by AppSettings.fullBleedArtwork.collectAsStateWithLifecycle()
    val fullBleedDetailArtwork by AppSettings.fullBleedDetailArtwork.collectAsStateWithLifecycle()
    val showTotalDuration by AppSettings.showTotalDuration.collectAsStateWithLifecycle()
    val playerTheme by AppSettings.playerTheme.collectAsStateWithLifecycle()
    val syncedLyrics by AppSettings.syncedLyrics.collectAsStateWithLifecycle()
    val hideLyricsPreview by AppSettings.hideLyricsPreview.collectAsStateWithLifecycle()
    val lyricsSources by AppSettings.lyricsSources.collectAsStateWithLifecycle()
    val translationLanguage by AppSettings.translationLanguage.collectAsStateWithLifecycle()
    val theme by AppSettings.themeMode.collectAsStateWithLifecycle()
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
    val downloadLikedSongs by AppSettings.downloadLikedSongs.collectAsStateWithLifecycle()
    val stopOnTaskRemoved by AppSettings.stopOnTaskRemoved.collectAsStateWithLifecycle()
    val hideVolumeBar by AppSettings.hideVolumeBar.collectAsStateWithLifecycle()
    val hideStatusBarInPlayer by AppSettings.hideStatusBarInPlayer.collectAsStateWithLifecycle()
    val hideSongStatus by AppSettings.hideSongStatus.collectAsStateWithLifecycle()
    val showQueueHistory by AppSettings.showQueueHistory.collectAsStateWithLifecycle()
    val swipeToPlayNext by AppSettings.swipeToPlayNext.collectAsStateWithLifecycle()
    val dontRepeatSuggestions by AppSettings.dontRepeatSuggestions.collectAsStateWithLifecycle()
    val preferMusicOnly by AppSettings.preferMusicOnly.collectAsStateWithLifecycle()
    val squareVideoThumbnails by AppSettings.squareVideoThumbnails.collectAsStateWithLifecycle()
    val hideRecents by AppSettings.hideRecents.collectAsStateWithLifecycle()
    val hideHomeVideos by AppSettings.hideHomeVideos.collectAsStateWithLifecycle()
    val hideTopPicks by AppSettings.hideTopPicks.collectAsStateWithLifecycle()
    val hideHomeMoods by AppSettings.hideHomeMoods.collectAsStateWithLifecycle()
    val smartVersionAlignment by AppSettings.smartVersionAlignment.collectAsStateWithLifecycle()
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

    val replayGenres by AppSettings.replayGenres.collectAsStateWithLifecycle()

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
    var confirmDeleteAutomixModel by remember { mutableStateOf(false) }
    var showPerformanceWarning by remember { mutableStateOf(false) }
    var showPerformanceConfirmation by remember { mutableStateOf(false) }
    val backupScope = rememberCoroutineScope()
    // Audiomix: bringing music in from Spotify and other YouTube Music apps.
    var otherAppStatus by remember { mutableStateOf<String?>(null) }
    var spotifySyncStatus by remember { mutableStateOf<String?>(null) }
    val spotifyCookie by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val otherAppPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        otherAppStatus = "Reading your liked songs\u2026"
        backupScope.launch {
            otherAppStatus = runCatching {
                com.music.bitchord.data.AudiomixSync.importLikedFromBackup(context, uri)
            }.fold(
                onSuccess = { if (it.isEmpty()) "No liked songs found in that file" else "Added ${it.size} liked songs" },
                onFailure = { "Couldn\u2019t read that file" },
            )
        }
    }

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
    var showLastfmLoginDialog by remember { mutableStateOf(false) }
    val scrobbleScope = rememberCoroutineScope()

    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0"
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
    // Audiomix: several menus share one page, so there are fewer to wade through.
    fun shows(category: SettingsCategory) =
        searching || section == category || (section != null && category in SettingsCategory.absorbedBy(section))
    val watchAvailable = remember { WatchInstaller.available(context) }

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

    Box(modifier.fillMaxSize()) {
    SettingsGlassBackdrop(Modifier.matchParentSize())
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(contentPadding),
    ) {
        SettingsPageTitle(section?.label ?: "Settings")
        if (section == null) {
            SearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onSubmit = {},
                placeholder = stringResource(R.string.settings_search_hint),
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
            )
        }
        if (section != null && !searching) SettingsPagePreview(section = section)

            if (shows(SettingsCategory.YOUR_DATA)) SearchableSettingsGroup(search, header = "Account") {
                val accountTitle = stringResource(R.string.account_integrations)
                // What the row opens is the scrobbling screen, so the services it
                // signs into are worth typing at this field even though none of
                // them is named on the row itself.
                row(accountTitle, "scrobbling", "last.fm", "listenbrainz") {
                    val avatarUrl = account?.thumbnailUrl?.takeIf { signedIn }
                    SettingsRow(
                        icon = androidx.compose.material.icons.Icons.Filled.FilledPerson,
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
                // Sits with the account rather than with Playback: a party is up to
                // five signed-in people, and being signed in is the whole of what
                // the row needs before it will do anything.
                val listenTogetherTitle = stringResource(R.string.listen_together)
                row(listenTogetherTitle, "jam", "party", "sync", "friends") {
                    SettingsRow(
                        icon = androidx.compose.material.icons.Icons.Filled.FilledGroups,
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
            // [SourceResolver.requestForNow][com.music.bitchord.data.sources.SourceResolver.requestForNow].
            if (shows(SettingsCategory.PLAYBACK)) SearchableSettingsGroup(search, header = stringResource(R.string.audio_quality)) {
                val sourceTitle = stringResource(R.string.source)
                val sourceSubtitle = stringResource(R.string.sources_subtitle)
                row(sourceTitle, sourceSubtitle, "addon", "lossless") {
                    SettingsRow(
                        icon = androidx.compose.material.icons.Icons.Filled.FilledExtension,
                        title = sourceTitle,
                        subtitle = sourceSubtitle,
                        onClick = onSources,
                    )
                }
                // One line on purpose: it qualifies the row above rather than
                // being a setting of its own, so it reads as part of Sources.
                val directSourceTitle = stringResource(R.string.direct_source_stream)
                // Drawn like the animated-cover cellular line: no icon, no divider.
                row(directSourceTitle, "addon", "direct", "prefetch", "read-ahead", divided = false) {
                    // Off for the length of a party: holding every fetch until a
                    // track is about to play would leave this phone behind the
                    // others at each sync — see [DirectSourceGate.isActive].
                    SettingsSubRow(
                        title = directSourceTitle,
                        checked = directSourceStream && !party.inParty,
                        onCheckedChange = AppSettings::setDirectSourceStream,
                        subtitle = stringResource(R.string.direct_source_stream_in_party).takeIf { party.inParty },
                        enabled = !party.inParty,
                    )
                }
                val onWifiTitle = stringResource(R.string.on_wifi)
                row(onWifiTitle, "wi-fi", "streaming quality") {
                    SettingsRow(
                        icon = androidx.compose.material.icons.Icons.Filled.FilledWifi,
                        title = onWifiTitle,
                        badge = stringResource(R.string.in_use).takeIf { metered == false },
                        value = wifiQuality.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUDIO_QUALITY_WIFI) },
                    )
                }
                val onMobileDataTitle = stringResource(R.string.on_mobile_data)
                row(onMobileDataTitle, "cellular", "streaming quality") {
                    SettingsRow(
                        icon = androidx.compose.material.icons.Icons.Filled.FilledSignalCellularAlt,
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
            if (section == null && !searching) {
                SettingsMainList(onOpen = onOpenSection)
            }
            if (shows(SettingsCategory.MISCELLANEOUS) && !searching) {
                val updateScope = rememberCoroutineScope()
                var checkingUpdate by remember { mutableStateOf(false) }
                SettingsGroup(header = "App updates") {
                    SettingsRow(
                        icon = Icons.Rounded.Sync,
                        title = "Check for updates",
                        subtitle = if (checkingUpdate) "Checking…" else "You have version ${BuildConfig.VERSION_NAME}",
                        onClick = {
                            if (!checkingUpdate) {
                                checkingUpdate = true
                                updateScope.launch {
                                    AppUpdateChecker.check()
                                    checkingUpdate = false
                                    if (AppUpdateChecker.available.value != null) {
                                        AppUpdateChecker.dialogRequests.value += 1
                                    } else {
                                        android.widget.Toast.makeText(context, "Audiomix is up to date", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                    )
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
                    subtitle = "Music/Audiomix".takeIf { exportDownloads },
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
                val convertTitle = stringResource(R.string.convert_for_limited_dac)
                row(convertTitle, "convert", "resample", "usb", "dac", "bitperfect", divided = false) {
                    SettingsSubRow(
                        title = convertTitle,
                        subtitle = stringResource(R.string.convert_for_limited_dac_subtitle),
                        checked = convertForLimitedDac,
                        onCheckedChange = AppSettings::setConvertForLimitedDac,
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
            // Automix decides its own length from each pair of tracks —
            // tempo, key, structure — so it replaces the manual slider rather
            // than needing it set to anything first.
            if (!smartFade) {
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
            }
            val automixTitle = stringResource(R.string.automix)
            val artTransitionTitle = stringResource(R.string.automix_art_transition)
            val miniArtTransitionTitle = stringResource(R.string.automix_mini_art_transition)
            row(
                automixTitle, "crossfade", "smart fade", "mix",
                artTransitionTitle.takeIf { smartFade }, miniArtTransitionTitle.takeIf { smartFade },
            ) {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.AutoAwesome,
                        title = automixTitle,
                        subtitle = stringResource(
                            if (smartFade) R.string.automix_enabled_subtitle else R.string.automix_disabled_subtitle,
                        ),
                        trailing = {
                            IosSwitch(
                                checked = smartFade,
                                onCheckedChange = AppSettings::setSmartFadeEnabled,
                            )
                        },
                        onClick = { AppSettings.setSmartFadeEnabled(!smartFade) },
                    )
                    if (smartFade) {
                        val artwork by AppSettings.autoMixArtwork.collectAsStateWithLifecycle()
                        SettingsSubRow(
                            title = artTransitionTitle,
                            subtitle = stringResource(R.string.automix_art_transition_subtitle),
                            checked = artwork.artTransition,
                            onCheckedChange = AppSettings::setAutoMixArtTransition,
                            enabled = !bitPerfectReady,
                            subtitleEndPadding = 12.dp,
                        )
                        SettingsSubRow(
                            title = miniArtTransitionTitle,
                            subtitle = stringResource(R.string.automix_mini_art_transition_subtitle),
                            checked = artwork.miniPlayerTransition,
                            onCheckedChange = AppSettings::setAutoMixMiniPlayerTransition,
                            enabled = !bitPerfectReady,
                            titleMaxLines = 2,
                            subtitleEndPadding = 12.dp,
                        )
                    }
                }
            }
            // The weights Automix analyses with live outside the APK (see
            // AutomixModels): switching Automix on fetches them by itself,
            // and this row lets them be fetched ahead of time, retried after
            // a failure, or removed to free the space.
            val automixModelTitle = stringResource(R.string.automix_model)
            row(automixModelTitle, "automix", "model", "download", "storage", "free space") {
                val modelMb = (AutomixModels.totalBytes / 1_000_000).toInt()
                when (val model = automixModels) {
                    is AutomixModels.State.Downloading -> SettingsRow(
                        icon = SfIcons.Download,
                        title = automixModelTitle,
                        subtitle = stringResource(
                            R.string.automix_models_downloading,
                            modelMb,
                            (model.fraction * 100).toInt(),
                        ),
                    )
                    // The action sits under the description rather than on the
                    // right, where it squeezed the title and the text.
                    AutomixModels.State.Failed -> SettingsRow(
                        icon = SfIcons.Download,
                        title = automixModelTitle,
                        subtitleContent = {
                            SubtitleWithAction(
                                stringResource(R.string.automix_models_failed),
                                stringResource(R.string.retry),
                            )
                        },
                        onClick = AutomixModels::download,
                        trailing = {},
                    )
                    AutomixModels.State.Ready -> SettingsRow(
                        icon = SfIcons.Downloaded,
                        title = automixModelTitle,
                        subtitleContent = {
                            SubtitleWithAction(
                                stringResource(R.string.automix_model_ready, modelMb),
                                stringResource(R.string.delete),
                                actionColor = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = { confirmDeleteAutomixModel = true },
                        trailing = {},
                    )
                    AutomixModels.State.Missing -> SettingsRow(
                        icon = SfIcons.Download,
                        title = automixModelTitle,
                        subtitleContent = {
                            SubtitleWithAction(
                                stringResource(R.string.automix_model_missing),
                                stringResource(R.string.automix_model_download, modelMb),
                            )
                        },
                        onClick = AutomixModels::download,
                        trailing = {},
                    )
                }
            }
            val automixPerformanceTitle = stringResource(R.string.automix_performance)
            row(automixPerformanceTitle, "cpu", "battery") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.Tune,
                        title = automixPerformanceTitle,
                        subtitle = stringResource(R.string.automix_performance_subtitle),
                        value = automixPerformance.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.AUTOMIX_PERFORMANCE) },
                    )
                }
            }
            val skipSilenceTitle = stringResource(R.string.skip_silence)
            row(skipSilenceTitle, "silence") {
                BypassedByBitPerfect(bitPerfectReady) {
                    SettingsRow(
                        icon = SfIcons.VolumeOff,
                        title = skipSilenceTitle,
                        // Silence skipping is Media3's own processor, and
                        // `DefaultAudioSink.configure` appends that processor list
                        // only on its 16-bit branch — the float branch gets the
                        // format converter and nothing else. So on a float track
                        // this switch really does nothing, and the row says so
                        // rather than letting someone toggle it and wonder. The
                        // equaliser is unaffected: it runs upstream of that sink.
                        subtitle = if (outputStatus.actualEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                            stringResource(R.string.skip_silence_float_subtitle)
                        } else {
                            stringResource(R.string.skip_silence_subtitle)
                        },
                        trailing = {
                            IosSwitch(
                                checked = skipSilence,
                                onCheckedChange = AppSettings::setSkipSilence,
                            )
                        },
                        onClick = { AppSettings.setSkipSilence(!skipSilence) },
                    )
                }
            }
            val sleepTimerFadeOutTitle = stringResource(R.string.sleep_timer_fade_out)
            row(sleepTimerFadeOutTitle, "sleep", "timer", "fade") {
                SettingsRow(
                    icon = SfIcons.SleepTimer,
                    title = sleepTimerFadeOutTitle,
                    subtitle = stringResource(R.string.sleep_timer_fade_out_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = sleepTimerFadeOut,
                            onCheckedChange = AppSettings::setSleepTimerFadeOut,
                        )
                    },
                    onClick = { AppSettings.setSleepTimerFadeOut(!sleepTimerFadeOut) },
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
            val preferMusicOnlyTitle = stringResource(R.string.prefer_music_only)
            row(preferMusicOnlyTitle, "video", "audio", "music video", "convert", "song") {
                SettingsRow(
                    icon = SfIcons.Video,
                    title = preferMusicOnlyTitle,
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
        }
        if (shows(SettingsCategory.HOME_SCREEN)) SearchableSettingsGroup(search, header = "Home feed") {
            val hideRecentsTitle = stringResource(R.string.hide_recents)
            row(hideRecentsTitle, "recents", "recent", "history", "feed", "home") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideRecentsTitle,
                    trailing = {
                        IosSwitch(
                            checked = hideRecents,
                            onCheckedChange = AppSettings::setHideRecents,
                        )
                    },
                    onClick = { AppSettings.setHideRecents(!hideRecents) },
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
            val hideTopPicksTitle = stringResource(R.string.hide_top_picks)
            row(hideTopPicksTitle, "top picks", "recommendations", "feed", "home") {
                SettingsRow(
                    icon = SfIcons.AutoAwesome,
                    title = hideTopPicksTitle,
                    trailing = {
                        IosSwitch(
                            checked = hideTopPicks,
                            onCheckedChange = AppSettings::setHideTopPicks,
                        )
                    },
                    onClick = { AppSettings.setHideTopPicks(!hideTopPicks) },
                )
            }
        }
        if (shows(SettingsCategory.CONTENT_PREFERENCES)) SearchableSettingsGroup(search, header = "Videos") {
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
        }

        // ---- Audiomix: Customize ----
        run {
            val custom = com.music.bitchord.ui.Customize
            @Composable fun pick(name: String) = custom.all.getValue(name).collectAsStateWithLifecycle().value
            // Audiomix: saved looks and every design choice, together on one page.
            if (shows(SettingsCategory.LOOKS) && !searching) {
                SavedLooksCard()
                BackdropSettings()
                ColourStrengthSettings()
                PlayerDesignSettings()
                PlayerBackgroundSettings()
                HomeDesignSettings()
                ScreenGrainSettings()
            }
            if (shows(SettingsCategory.THEMES) && !searching) OrionThemeSettings()
            if (shows(SettingsCategory.THEMES)) SearchableSettingsGroup(search, header = "Theme") {
                row("Theme", "theme", "prism", "preset", "look", "style", "colour") {
                    SettingsRow(icon = Icons.Rounded.Palette, title = "Theme", subtitle = "A whole look in one tap")
                    ThemePresets()
                }
            }
            if (shows(SettingsCategory.HOME_SCREEN)) SearchableSettingsGroup(search, header = "Replay cards") {
                row("Replay card design", "year", "card", "style", "replay", "rewind", "design", "themes", "swipe") {
                    SettingsRow(
                        icon = Icons.Rounded.GridView,
                        title = "Replay card design",
                        subtitle = "Pick the card on Home. Swipe it to see the others. They all follow the Widget size.",
                    )
                    YearCardStyles(selected = pick("year_card"), onSelect = { AppSettings.setCustom("year_card", it); AppSettings.setCustom("year_page", 0) })
                }
                row("Dynamic card colours", "dynamic", "colour", "color", "cover", "replay", "cards", "theme") {
                    val on = pick("replay_dynamic") == 1
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = "Dynamic colours",
                        subtitle = "Replay card colours follow the artist, song or album cover they show. Off keeps each design's own colours.",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("replay_dynamic", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("replay_dynamic", if (on) 0 else 1) },
                    )
                }
                row("Slide the cards", "slide", "auto", "cards", "carousel", "seconds", "replay", "widget") {
                    val on = pick("card_auto") == 1
                    SettingsRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Slide the cards",
                        subtitle = "The Home cards change on their own, with a smooth slide",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("card_auto", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("card_auto", if (on) 0 else 1) },
                    )
                    if (on) SliderRow(
                        icon = Icons.Rounded.Palette,
                        title = "Slide every",
                        value = "${pick("card_auto_secs")} s",
                        sliderValue = pick("card_auto_secs").toFloat(),
                        onSliderValue = { AppSettings.setCustom("card_auto_secs", it.roundToInt()) },
                        valueRange = 3f..30f,
                        steps = 26,
                    )
                }
                row("Gemini AI", "gemini", "ai", "api key", "facts", "did you know", "google") {
                    var open by remember { mutableStateOf(false) }
                    val saved by AppSettings.geminiApiKey.collectAsStateWithLifecycle()
                    val geminiStatus by com.music.bitchord.ui.OnlineFacts.status.collectAsStateWithLifecycle()
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = "Gemini AI facts",
                        subtitle = if (saved.isBlank()) "Add your Gemini key so the Did you know card brings fresh facts every day" else geminiStatus.ifBlank { "Key saved. Facts are fetched when Home opens." },
                        onClick = { open = true },
                    )
                    if (open) {
                        var input by remember { mutableStateOf(saved) }
                        AlertDialog(
                            onDismissRequest = { open = false },
                            title = { Text("Gemini API key") },
                            text = {
                                OutlinedTextField(
                                    value = input,
                                    onValueChange = { input = it },
                                    label = { Text("API key") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            },
                            confirmButton = { TextButton(onClick = { AppSettings.setGeminiApiKey(input.trim()); open = false }) { Text("Save") } },
                            dismissButton = { TextButton(onClick = { open = false }) { Text("Cancel") } },
                        )
                    }
                }
                row("Library card design", "library", "card", "replay", "design", "listening experience", "style") {
                    val chosen = pick("replay_card_look")
                    val names = com.music.bitchord.ui.replay.ReplayCardLookNames
                    // Your most played song's cover, so the previews look like your own card.
                    val previewArt by androidx.compose.runtime.produceState<String?>(null) {
                        value = runCatching {
                            com.music.bitchord.data.stats.ListeningStats.summary(com.music.bitchord.data.stats.ReplayPeriod.ALL_TIME)
                                .songs.firstOrNull()?.song?.thumbnailUrl
                        }.getOrNull()
                    }
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = "Library card design",
                        subtitle = "${names.getOrElse(chosen) { names[0] }} · swipe to see all ${names.size}",
                    )
                    androidx.compose.foundation.lazy.LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(bottom = 14.dp),
                    ) {
                        items(names.size) { i ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                com.music.bitchord.ui.replay.ReplayCreditCard(
                                    label = "Minutes listened",
                                    value = "3,448",
                                    detail = "993 plays · All time",
                                    artworkUrl = previewArt,
                                    holder = "",
                                    memberSince = "12/26",
                                    onClick = { AppSettings.setCustom("replay_card_look", i) },
                                    lookIndex = i,
                                    goalMinutes = 3448,
                                    logo = androidx.compose.ui.res.painterResource(com.music.bitchord.R.drawable.ic_audiomix_logo),
                                    modifier = Modifier
                                        .width(210.dp)
                                        .then(
                                            if (i == chosen) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
                                            else Modifier,
                                        ),
                                )
                                Text(
                                    names[i],
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (i == chosen) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }
                    }
                }
                row("Glass effect", "glass", "replay", "cards", "widget", "opacity", "transparent") {
                    val on = pick("replay_glass") == 1
                    SettingsRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Glass effect",
                        subtitle = "A glass look on the Replay cards and the widget",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("replay_glass", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("replay_glass", if (on) 0 else 1) },
                    )
                    if (on) SliderRow(
                        icon = Icons.Rounded.Palette,
                        title = "Glass opacity",
                        value = "${pick("glass_opacity")}%",
                        sliderValue = pick("glass_opacity").toFloat(),
                        onSliderValue = { AppSettings.setCustom("glass_opacity", it.roundToInt()) },
                        valueRange = 0f..100f,
                        steps = 0,
                    )
                }
            }
            if (shows(SettingsCategory.NAVIGATION)) SearchableSettingsGroup(search, header = "Navigation bar") {
                row("Navigation bar style", "navigation", "nav", "tab bar", "bottom bar", "tiles", "glass", "tray") {
                    SettingsRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Bar style",
                        subtitle = "Soft pill is the default. Tray: one bar with a soft pill. Glass: a lifted white pill. Tiles: four separate buttons.",
                    )
                    // Soft pill first, as the default; the rest follow with the value each one stores.
                    val navOrder = listOf(17, 0, 1, 2) + (3..14).toList()
                    DesignChips(
                        options = listOf("Soft pill", "Tray", "Glass", "Tiles") + com.music.bitchord.ui.components.NavDesignNames,
                        selected = navOrder.indexOf(pick("nav_style2")).coerceAtLeast(0),
                        onSelect = { AppSettings.setCustom("nav_style2", navOrder[it]) },
                    )
                    val navPick = pick("nav_style2")
                    if (navPick in 3..14) {
                        Box(Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp)) {
                            com.music.bitchord.ui.components.NavDesignPreview(navPick - 3)
                        }
                    }
                }
                row("Hide on scroll", "navigation", "nav", "bar", "hide", "scroll", "pause", "disappear") {
                    val on = pick("nav_auto_hide") == 1
                    SettingsRow(
                        icon = Icons.Rounded.Explore,
                        title = "Hide on scroll",
                        subtitle = "The bar slides away as you scroll down and returns when you scroll up. Switch off to keep it always in place.",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("nav_auto_hide", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("nav_auto_hide", if (on) 0 else 1) },
                    )
                }
                row("Tab names", "navigation", "nav", "labels", "names", "text", "tab") {
                    val on = pick("nav_labels") == 1
                    SettingsRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Tab names",
                        subtitle = "Show the name under each icon. Off leaves only the icons.",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("nav_labels", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("nav_labels", if (on) 0 else 1) },
                    )
                }
            }
            if (shows(SettingsCategory.EXPLORE)) SearchableSettingsGroup(search, header = "Explore cards") {
                row("Explore card style", "explore", "cards", "moods", "genres", "posters", "neon", "aurora", "pastel", "outline", "rings", "style", "look") {
                    SettingsRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Card style",
                        subtitle = "How the mood and genre cards look on Explore. Tall posters is the default.",
                    )
                    // With a Home design on, this changes the design's own Explore cards.
                    val designOn = pick("home_design") in 1..200
                    pick("hd_explore")
                    val current = com.music.bitchord.ui.HomeDesigns.exploreStyle()
                    DesignChips(
                        options = com.music.bitchord.ui.screens.ExploreStyleNames,
                        selected = current,
                        onSelect = { AppSettings.setCustom(if (designOn) "hd_explore" else "explore_style", it) },
                    )
                    Box(Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp)) {
                        com.music.bitchord.ui.screens.ExploreStylePreview(current)
                    }
                }
            }
            if (shows(SettingsCategory.NAVIGATION)) SearchableSettingsGroup(search, header = "Player card") {
                row("One card", "merge", "one card", "join", "mini player", "bar", "navigation", "combine") {
                    val on = pick("nav_merge") == 1
                    SettingsRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Mini player and bar as one card",
                        subtitle = "The mini player and the tabs share one card, with the progress bar on its edge",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("nav_merge", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("nav_merge", if (on) 0 else 1) },
                    )
                }
                row("Dynamic colours", "dynamic", "colour", "color", "cover", "mini player", "bar", "navigation", "tint") {
                    val on = pick("nav_dynamic") == 1
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = "Dynamic colours",
                        subtitle = "The bar and mini player take the colour of the song that is playing",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("nav_dynamic", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("nav_dynamic", if (on) 0 else 1) },
                    )
                }
                row("Card height", "height", "mini player", "card", "size", "taller") {
                    SliderRow(
                        icon = Icons.Rounded.FormatLineSpacing,
                        title = "Card height",
                        value = "${pick("mini_height")}dp",
                        sliderValue = pick("mini_height").toFloat(),
                        onSliderValue = { AppSettings.setCustom("mini_height", it.roundToInt()) },
                        valueRange = 3f..18f,
                        steps = 0,
                        subtitle = "How tall the mini player part of the card is",
                    )
                }
            }
            if (shows(SettingsCategory.NAVIGATION)) SearchableSettingsGroup(search, header = "Bottom player") {
                row("Mini player", "mini", "player", "bottom", "hide", "remove", "now playing") {
                    val on = pick("show_mini_player") == 1
                    SettingsRow(
                        icon = Icons.Rounded.MusicNote,
                        title = "Mini player",
                        subtitle = "The now-playing bar above the tabs. Turn it off to hide it",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("show_mini_player", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("show_mini_player", if (on) 0 else 1) },
                    )
                }
                row("Progress under the mini player", "dots", "line", "progress", "mini player", "glow", "off") {
                    SettingsRow(icon = Icons.Rounded.MusicNote, title = "Progress under the mini player", subtitle = "The dots or line that show how far the song is. Same as the widget, or your own choice")
                    val pickBar = pick("mini_bar")
                    SegmentedControl(
                        options = listOf("Widget", "Off", "Line", "Glow", "Dots"),
                        selectedIndex = (pickBar + 1).coerceIn(0, 4),
                        onSelect = { AppSettings.setCustom("mini_bar", it - 1) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Glass bar size", "glass", "tab bar", "mini player") {
                    val glassBarScale by AppSettings.glassBarScale.collectAsStateWithLifecycle()
                    SliderRow(
                        icon = Icons.Rounded.CropFree,
                        title = "Glass bar size",
                        subtitle = "The tab bar and mini player at the bottom",
                        value = "${(glassBarScale * 100).roundToInt()}%",
                        sliderValue = glassBarScale,
                        onSliderValue = { AppSettings.setGlassBarScale((it * 20).roundToInt() / 20f) },
                        valueRange = AppSettings.UI_SCALE_MIN..AppSettings.UI_SCALE_MAX,
                        steps = 9,
                    )
                }
            }
            if (shows(SettingsCategory.THEMES)) SearchableSettingsGroup(search, header = "Glass") {
                row("Glass style", "glass", "liquid", "frost", "frosted", "dark", "clear", "blur", "bar", "nav") {
                    SettingsRow(
                        icon = Icons.Rounded.Contrast,
                        title = "Glass style",
                        subtitle = "The bottom bar, player and buttons. Needs Android 12 or newer",
                    )
                    GlassStylePicker(selected = pick("glass_style"), onSelect = { AppSettings.setCustom("glass_style", it) })
                }
            }
            if (shows(SettingsCategory.THEMES)) SearchableSettingsGroup(search, header = "Colour") {
                row("Accent colour", "colour", "color", "theme", "accent") {
                    val accent = pick("accent")
                    SettingsRow(icon = Icons.Rounded.Palette, title = "Accent colour", subtitle = "Buttons, switches and highlights")
                    AccentDots(selected = accent, onSelect = {
                        AppSettings.setCustom("accent", it)
                        // With a Home design on, the accent goes onto the design too, so the change shows.
                        if (com.music.bitchord.ui.Customize.homeDesign.value in 1..200) AppSettings.setCustom("hd_accent", 100 + it)
                    })
                }
                row("Dark mode look", "dark", "black", "amoled", "theme", "look") {
                    SettingsRow(icon = Icons.Rounded.DarkMode, title = "Dark mode look", subtitle = "The background in dark mode")
                    SegmentedControl(
                        options = listOf("Black", "Dim", "Navy", "Forest", "Plum"),
                        selectedIndex = pick("dark_style"),
                        onSelect = {
                            AppSettings.setCustom("dark_style", it)
                            if (com.music.bitchord.ui.Customize.homeDesign.value in 1..200) AppSettings.setCustom("hd_palette", listOf(30, 25, 23, 27, 22)[it])
                        },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Light mode look", "light", "white", "warm", "theme", "look") {
                    SettingsRow(icon = Icons.Rounded.LightMode, title = "Light mode look", subtitle = "The background in light mode")
                    SegmentedControl(
                        options = listOf("White", "Warm", "Cool", "Grey", "Peach", "Soft"),
                        selectedIndex = pick("light_style"),
                        onSelect = {
                            AppSettings.setCustom("light_style", it)
                            if (com.music.bitchord.ui.Customize.homeDesign.value in 1..200) AppSettings.setCustom("hd_palette", listOf(28, 1, 14, 29, 0, 29)[it])
                        },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Bold text", "bold", "text", "heavy", "font") {
                    val on = pick("bold_text") == 1
                    SettingsRow(
                        icon = Icons.Rounded.FormatBold,
                        title = "Bold text",
                        subtitle = "Every word in the app a step heavier",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("bold_text", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("bold_text", if (on) 0 else 1) },
                    )
                }
            }
            if (shows(SettingsCategory.HOME_SCREEN)) SearchableSettingsGroup(search, header = "Home screen") {
                listOf(
                    Triple("show_greeting", "Greeting", "Good morning and your name at the top"),
                    Triple("show_picks", "Morning picks", "Big album covers picked for you"),
                    Triple("show_song_mix", "Song Mix", "Your AI mix of new songs"),
                    Triple("show_recents", "Recents", "Songs you played lately"),
                    Triple("show_listen_again", "Listen again", "Your favourites from YouTube Music"),
                    Triple("hide_adult", "Hide adult content", "Keeps explicit and adult songs off Home. Search still finds them."),
                ).forEach { (name, title, sub) ->
                    row(title, "home", "show", "hide", "section") {
                        val on = pick(name) == 1
                        SettingsRow(
                            icon = Icons.Rounded.Home,
                            title = title,
                            subtitle = sub,
                            trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom(name, if (it) 1 else 0) }) },
                            onClick = { AppSettings.setCustom(name, if (on) 0 else 1) },
                        )
                    }
                }
                row("Picks size", "picks", "cards", "covers", "size") {
                    SettingsRow(icon = Icons.Rounded.GridView, title = "Picks size", subtitle = "How many album covers fit across")
                    SegmentedControl(
                        options = listOf("Two big", "Three small"),
                        selectedIndex = if (pick("picks_across") == 3) 1 else 0,
                        onSelect = { AppSettings.setCustom("picks_across", if (it == 1) 3 else 2) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Section layout", "layout", "tiles", "spotify", "carousel", "cards", "list", "rows", "grid", "sections") {
                    SettingsRow(
                        icon = Icons.Rounded.GridView,
                        title = "Section layout",
                        subtitle = "Every Home section as it comes, as lists, as cards you swipe, or as two-across tiles like Spotify",
                    )
                    // With a Home design on, this changes the design's own section layout.
                    val designOn = pick("home_design") in 1..200
                    pick("hd_sections")
                    SegmentedControl(
                        options = listOf("As is", "Lists", "Cards", "Tiles"),
                        selectedIndex = if (designOn) com.music.bitchord.ui.HomeDesigns.sectionsFor(com.music.bitchord.ui.HomeDesigns.all[pick("home_design") - 1]) else pick("home_layout"),
                        onSelect = { AppSettings.setCustom(if (designOn) "hd_sections" else "home_layout", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Song lists", "songs", "list", "cards", "rows", "prism", "style") {
                    SettingsRow(icon = Icons.Rounded.GridView, title = "Song lists", subtitle = "Song Mix and Recents as rows or big cards")
                    SegmentedControl(
                        options = listOf("Rows", "Cards"),
                        selectedIndex = pick("song_style"),
                        onSelect = { AppSettings.setCustom("song_style", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            if (shows(SettingsCategory.YEAR_CARD)) SearchableSettingsGroup(search, header = "Your year in music") {
                row("Show year card", "year", "show", "hide", "rewind") {
                    val on = pick("show_year") == 1
                    SettingsRow(
                        icon = Icons.Rounded.History,
                        title = "Show on Home",
                        subtitle = "Minutes, top artist and a chart of your year",
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("show_year", if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom("show_year", if (on) 0 else 1) },
                    )
                }
                row("Listening period", "period", "day", "today", "week", "month", "year", "all time", "replay", "rewind") {
                    SettingsRow(icon = Icons.Rounded.History, title = "Listening period", subtitle = "What the card on Home counts: today, this week, this month, this year or all time")
                    SegmentedControl(
                        options = listOf("Today", "Week", "Month", "Year", "All"),
                        selectedIndex = when (pick("home_period")) { 1 -> 0; 2 -> 1; 3 -> 2; 4 -> 4; else -> 3 },
                        onSelect = { AppSettings.setCustom("home_period", listOf(1, 2, 3, 0, 4)[it]) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Year chart", "year", "chart", "graph", "bars", "line", "rings", "rewind") {
                    SettingsRow(icon = Icons.Rounded.Palette, title = "Chart", subtitle = "How your months are drawn")
                    SegmentedControl(
                        options = listOf("Bars", "Line", "Dots", "Rings", "None"),
                        selectedIndex = pick("year_chart"),
                        onSelect = { AppSettings.setCustom("year_chart", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Year colours", "year", "colour", "color", "gradient", "rewind") {
                    SettingsRow(icon = Icons.Rounded.Palette, title = "Chart colours", subtitle = "The colours of your year card")
                    YearColourDots(selected = pick("year_colors"), onSelect = { AppSettings.setCustom("year_colors", it) })
                }
            }
            if (shows(SettingsCategory.WIDGET)) SearchableSettingsGroup(search, header = "Widget") {
                @Composable
                fun toggle(key: String, title: String, subtitle: String? = null, icon: ImageVector, vararg words: String) {
                    val on = pick(key) == 1
                    SettingsRow(
                        icon = icon,
                        title = title,
                        subtitle = subtitle,
                        trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom(key, if (it) 1 else 0) }) },
                        onClick = { AppSettings.setCustom(key, if (on) 0 else 1) },
                    )
                }
                row("Widget design", "widget", "design", "style", "glass", "neon", "vinyl", "pill", "gold", "aurora", "template") {
                    SettingsRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Widget design",
                        subtitle = "Pick how the widget looks. Needs the Widget year card style.",
                    )
                    DesignChips(
                        options = listOf("Cover fade", "Glassmorphism", "Minimal dark", "Aurora glow", "Tactile glass", "Full artwork", "Soft light", "Neon synth", "Vinyl modern", "Compact pill", "Luxury gold", "Frosted bevel", "Waveform glow"),
                        selected = pick("widget_style"),
                        onSelect = {
                            AppSettings.setCustom("widget_style", it)
                            AppSettings.setCustom("year_card", 6)
                        },
                    )
                }
                row("Swipe changes the card", "widget", "swipe", "card", "next", "replay", "cards") {
                    toggle("widget_swipe", "Swipe changes the card", "Swiping the year card brings the next card style (Replay bars, rings, poster…) instead of putting it away.", Icons.Rounded.Palette)
                }
                row("Controls", "widget", "buttons", "play", "next") {
                    toggle("widget_controls", "Buttons", "Play, next, previous and shuffle on the widget. Off hides them.", Icons.Rounded.PlayArrow)
                }
                row("Accent gradient behind controls", "widget", "gradient", "accent") {
                    toggle("widget_gradient", "Accent gradient behind controls", "Tint the gradient behind the playback buttons with the accent colour", Icons.Rounded.Palette)
                }
                row("Song name", "widget", "song", "title") {
                    toggle("widget_song", "Song name", null, Icons.Rounded.MusicNote)
                }
                row("Artist", "widget", "artist") {
                    toggle("widget_artist", "Artist", null, Icons.Rounded.Mic)
                }
                row("Song and artist position", "widget", "position", "top", "bottom") {
                    SettingsRow(icon = Icons.Rounded.FormatLineSpacing, title = "Song and artist position")
                    SegmentedControl(
                        options = listOf("Top", "Bottom"),
                        selectedIndex = pick("widget_pos"),
                        onSelect = { AppSettings.setCustom("widget_pos", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Text alignment", "widget", "align", "left", "center", "right") {
                    SettingsRow(icon = androidx.compose.material.icons.Icons.AutoMirrored.Rounded.Notes, title = "Text alignment")
                    SegmentedControl(
                        options = listOf("Left", "Center", "Right"),
                        selectedIndex = pick("widget_align"),
                        onSelect = { AppSettings.setCustom("widget_align", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Progress bar", "widget", "progress", "bar", "wave", "squiggle", "glow", "plain") {
                    SettingsRow(icon = Icons.Rounded.Sync, title = "Progress Bar", subtitle = "One look for the widget, the mini player and the main player")
                    WidgetProgressGrid(selected = pick("year_progress"), onSelect = { AppSettings.setCustom("year_progress", it) })
                }
                row("Fade", "widget", "fade", "gradient", "colours", "changing", "animated") {
                    SettingsRow(icon = Icons.Rounded.AutoAwesome, title = "Fade", subtitle = "The glass colours behind the widget")
                    SegmentedControl(
                        options = listOf("Changing", "Accent", "Still"),
                        selectedIndex = pick("widget_fade"),
                        onSelect = { AppSettings.setCustom("widget_fade", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Widget size", "widget", "size", "height", "width", "corner", "corners", "radius") {
                    SliderRow(
                        icon = Icons.Rounded.FormatLineSpacing,
                        title = "Height",
                        value = "${pick("widget_height")}dp",
                        sliderValue = pick("widget_height").toFloat(),
                        onSliderValue = { AppSettings.setCustom("widget_height", ((it / 10f).roundToInt() * 10)) },
                        valueRange = 140f..620f,
                        steps = 0,
                    )
                    SliderRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Width",
                        value = "${pick("widget_width")}%",
                        sliderValue = pick("widget_width").toFloat(),
                        onSliderValue = { AppSettings.setCustom("widget_width", it.roundToInt()) },
                        valueRange = 60f..100f,
                        steps = 0,
                    )
                    SliderRow(
                        icon = Icons.Rounded.Palette,
                        title = "Corners",
                        value = "${pick("widget_corner")}dp",
                        sliderValue = pick("widget_corner").toFloat(),
                        onSliderValue = { AppSettings.setCustom("widget_corner", it.roundToInt()) },
                        valueRange = 0f..60f,
                        steps = 0,
                    )
                }
                row("Keep mini player", "widget", "mini", "player", "bottom", "keep") {
                    toggle("widget_keep_mini", "Keep the mini player too", "The widget turns the bottom mini player off on Home. Switch on to show both.", Icons.Rounded.MusicNote)
                }
            }
            if (shows(SettingsCategory.SONG_MIX)) SearchableSettingsGroup(search, header = "Song Mix") {
                row("Song Mix length", "mix", "songs", "length", "ai") {
                    SettingsRow(icon = Icons.Rounded.QueueMusic, title = "Song Mix length", subtitle = "How many songs the AI picks")
                    SegmentedControl(
                        options = listOf("20 songs", "35 songs", "50 songs"),
                        selectedIndex = pick("song_mix_size"),
                        onSelect = { AppSettings.setCustom("song_mix_size", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Discovery", "new", "discover", "favourites", "ai") {
                    SettingsRow(icon = Icons.Rounded.Explore, title = "Discovery", subtitle = "Only new songs, or a few favourites mixed in. Pull Home down to apply.")
                    SegmentedControl(
                        options = listOf("Only new", "Mostly new"),
                        selectedIndex = pick("discovery"),
                        onSelect = { AppSettings.setCustom("discovery", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("New songs in radio", "radio", "autoplay", "new", "heard", "discover", "ai") {
                    SettingsRow(icon = Icons.Rounded.Explore, title = "Radio and AutoPlay", subtitle = "Only songs you have never heard, picked from what you like")
                    SegmentedControl(
                        options = listOf("Only new", "Any song"),
                        selectedIndex = pick("new_only_radio"),
                        onSelect = { AppSettings.setCustom("new_only_radio", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            if (shows(SettingsCategory.COVERS_LYRICS)) SearchableSettingsGroup(search, header = "Album covers") {
                row("Cover corners", "corners", "round", "square", "covers") {
                    SettingsRow(icon = Icons.Rounded.RoundedCorner, title = "Cover corners", subtitle = "The shape of album art on Home")
                    SegmentedControl(
                        options = listOf("Square", "Rounded", "Round"),
                        selectedIndex = pick("cover_corners"),
                        onSelect = { AppSettings.setCustom("cover_corners", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            if (shows(SettingsCategory.VPN)) SearchableSettingsGroup(search, header = "VPN") {
                row("VPN", "vpn", "proxy", "unblock", "blocked", "country", "speed") {
                    VpnPanel()
                }
            }
            if (shows(SettingsCategory.PLAYER)) SearchableSettingsGroup(search, header = "Lyrics") {
                row("Lyric animation", "lyrics", "animation", "animate", "zoom", "slide", "tilt", "bounce", "blur", "style") {
                    SettingsRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Lyric animation",
                        subtitle = "How the sung line moves. The sample below shows it live.",
                    )
                    DesignChips(
                        options = LyricAnimNames,
                        selected = pick("lyrics_anim"),
                        onSelect = { AppSettings.setCustom("lyrics_anim", it) },
                    )
                    LyricsAnimPreview(pick("lyrics_anim"))
                }
                row("Lyrics size", "lyrics", "text", "size", "big") {
                    SettingsRow(icon = Icons.Rounded.FormatSize, title = "Lyrics size")
                    SegmentedControl(
                        options = listOf("Small", "Medium", "Large", "Huge"),
                        selectedIndex = pick("lyrics_size"),
                        onSelect = { AppSettings.setCustom("lyrics_size", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Letter spacing", "lyrics", "spacing", "wide") {
                    SettingsRow(icon = Icons.Rounded.FormatLineSpacing, title = "Letter spacing")
                    SegmentedControl(
                        options = listOf("Tight", "Wide"),
                        selectedIndex = pick("lyrics_spacing"),
                        onSelect = { AppSettings.setCustom("lyrics_spacing", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
                row("Other lines", "lyrics", "dim", "faded", "brightness") {
                    SettingsRow(icon = Icons.Rounded.Contrast, title = "Lines not being sung", subtitle = "How faded they look")
                    SegmentedControl(
                        options = listOf("Faint", "Normal", "Bright"),
                        selectedIndex = pick("lyrics_dim"),
                        onSelect = { AppSettings.setCustom("lyrics_dim", it) },
                        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            if (shows(SettingsCategory.SIZE_TEXT)) SearchableSettingsGroup(search, header = "Size & text") {
                row("Screen size", "resize", "zoom", "scale") {
                    val uiScale by AppSettings.uiScale.collectAsStateWithLifecycle()
                    SliderRow(
                        icon = Icons.Rounded.ZoomIn,
                        title = "Screen size",
                        subtitle = "Everything on screen bigger or smaller",
                        value = "${(uiScale * 100).roundToInt()}%",
                        sliderValue = uiScale,
                        onSliderValue = { AppSettings.setUiScale((it * 20).roundToInt() / 20f) },
                        valueRange = AppSettings.UI_SCALE_MIN..AppSettings.UI_SCALE_MAX,
                        steps = 9,
                    )
                }
                row("Font", "font", "typeface", "ios") {
                    val font by AppSettings.appFont.collectAsStateWithLifecycle()
                    SettingsRow(
                        icon = SfIcons.Font,
                        title = "Font",
                        subtitle = font.description(),
                        value = font.localizedLabel(),
                        onClick = { onOpenChoice(SettingsChoiceKind.FONT) },
                    )
                }
            }
        }

        if (shows(SettingsCategory.APPEARANCE)) SearchableSettingsGroup(search, header = stringResource(R.string.appearance)) {
            row("Soft background", "background", "peach", "glow", "drifting", "dial") {
                val on = com.music.bitchord.ui.Customize.softBackground.collectAsStateWithLifecycle().value == 1
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Soft drifting background",
                    subtitle = "Slow peach colours moving behind every page",
                    trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("soft_background", if (it) 1 else 0) }) },
                    onClick = { AppSettings.setCustom("soft_background", if (on) 0 else 1) },
                )
            }
            row("Falling dots", "rain", "dots", "particles", "effects", "snow") {
                val on = com.music.bitchord.ui.Customize.fallingDots.collectAsStateWithLifecycle().value == 1
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = "Falling dots",
                    subtitle = "A light fall of soft dots over the background",
                    trailing = { IosSwitch(checked = on, onCheckedChange = { AppSettings.setCustom("falling_dots", if (it) 1 else 0) }) },
                    onClick = { AppSettings.setCustom("falling_dots", if (on) 0 else 1) },
                )
            }
            val themeTitle = stringResource(R.string.theme)
            row(themeTitle, "dark mode", "light mode") {
                SettingsRow(icon = Icons.Rounded.Brightness4, title = themeTitle)
                SegmentedControl(
                    options = ThemeMode.entries.map { it.localizedLabel() },
                    selectedIndex = ThemeMode.entries.indexOf(theme),
                    onSelect = { AppSettings.setThemeMode(ThemeMode.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
        }
        if (shows(SettingsCategory.PERFORMANCE)) SearchableSettingsGroup(search, header = "Animations & effects") {
            val reduceAnimationTitle = stringResource(R.string.reduce_animation)
            row(reduceAnimationTitle, "motion") {
                SettingsRow(
                    icon = SfIcons.MotionPhotosOff,
                    title = reduceAnimationTitle,
                    subtitle = stringResource(R.string.reduce_animation_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = reduceAnimation,
                            onCheckedChange = AppSettings::setReduceAnimation,
                        )
                    },
                    onClick = { AppSettings.setReduceAnimation(!reduceAnimation) },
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
        }
        if (shows(SettingsCategory.THEMES)) SearchableSettingsGroup(search, header = "Liquid glass") {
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
            // One line each, like Direct Source Stream under Sources, and only
            // while Liquid Glass is on: they qualify the glass rather than standing
            // on their own. Progressive Blur has its own switch because it costs
            // frames of its own. Reduce dynamic blur turns it off.
            if (liquidGlass && liquidGlassSupported) {
                val glassPerformanceTitle = stringResource(R.string.glass_performance)
                row(glassPerformanceTitle, "glass", "performance", "refraction", "frosted", "lag", divided = false) {
                    SettingsSubRow(
                        title = glassPerformanceTitle,
                        checked = glassPerformance,
                        onCheckedChange = AppSettings::setGlassPerformance,
                    )
                }
                val progressiveBlurTitle = stringResource(R.string.progressive_blur)
                row(progressiveBlurTitle, "blur", "status bar", "top", divided = false) {
                    SettingsSubRow(
                        title = progressiveBlurTitle,
                        checked = progressiveBlur,
                        onCheckedChange = AppSettings::setProgressiveBlur,
                    )
                }
            }
        }
        if (shows(SettingsCategory.PLAYER)) SearchableSettingsGroup(search, header = "Player screen") {
            // Left out where the player won't honour it: a window too wide for
            // the player to fill and too narrow to stand a page beside it keeps
            // the sleeve either way. A docked pane is a phone's width, so it does
            // honour it — see [fullBleedArtworkAvailable].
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
                                onCheckedChange = AppSettings::chooseFullBleedArtwork,
                            )
                        },
                        onClick = { AppSettings.chooseFullBleedArtwork(!fullBleedArtwork) },
                    )
                }
            }
            // Listed at every width: the page itself keeps the framed sleeve
            // wherever a square the window's width wouldn't fit — see
            // [ReleaseHeader].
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
            row(playerThemeTitle, "background", "player", "mesh", "gradient", "legacy", "simple", "blur") {
                SettingsRow(
                    icon = SfIcons.Gradient,
                    title = playerThemeTitle,
                    subtitle = playerTheme.description(),
                )
                SegmentedControl(
                    options = PlayerTheme.entries.map { it.localizedLabel() },
                    selectedIndex = PlayerTheme.entries.indexOf(playerTheme),
                    onSelect = { AppSettings.setPlayerTheme(PlayerTheme.entries[it]); AppSettings.setCustom("player_theme_chosen", 1) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val animatedCoverArtTitle = stringResource(R.string.animated_cover_art)
            // Carries the keywords of the rows that only appear once it is on,
            // so searching "spotify" with animated covers switched off turns up
            // the switch that brings the Spotify row back rather than nothing.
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
            // Reads as part of the Animated cover art option above it, not
            // as a separate setting. Nothing to narrow while the clip itself
            // is off. Defaults to off: a clip loops for as long as its track
            // plays, so on cellular this is not a one-time video cost but
            // that cost repeated on every loop — see AppSettings.canvasOverCellular.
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
            val artistSignaturesTitle = stringResource(R.string.artist_signatures)
            row(artistSignaturesTitle, "signature", "artist", "logo") {
                SettingsRow(
                    icon = SfIcons.Draw,
                    title = artistSignaturesTitle,
                    subtitle = stringResource(R.string.artist_signatures_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = signatureApiEnabled,
                            onCheckedChange = AppSettings::setSignatureApiEnabled,
                        )
                    },
                    onClick = { AppSettings.setSignatureApiEnabled(!signatureApiEnabled) },
                )
            }
            if (signatureApiEnabled) {
                val signatureUrlTitle = stringResource(R.string.artist_signatures_url)
                row(signatureUrlTitle, "signature", "api", "url", divided = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onEditSignatureApi)
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = signatureApiUrl.ifBlank {
                                stringResource(R.string.artist_signatures_unconfigured)
                            },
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
            // This row replaced the old "Synced lyrics" switch, which is still
            // the setting that turns the lookup itself off. Someone who switched
            // that off before the change would be left without lyrics and no
            // row to bring them back, so the line counts as hidden while
            // either is set, and showing it turns lyrics back on too.
            val lyricsHidden = hideLyricsPreview || !syncedLyrics
            val setLyricsHidden: (Boolean) -> Unit = { hide ->
                AppSettings.setHideLyricsPreview(hide)
                if (!hide && !syncedLyrics) AppSettings.setSyncedLyrics(true)
            }
            val hideLyricsTitle = stringResource(R.string.hide_lyrics_preview)
            row(hideLyricsTitle, "lyrics", "hide", "preview", "synced", "translation", "lrclib") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideLyricsTitle,
                    subtitle = stringResource(R.string.hide_lyrics_preview_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = lyricsHidden,
                            onCheckedChange = setLyricsHidden,
                        )
                    },
                    onClick = { setLyricsHidden(!lyricsHidden) },
                )
            }
            // Nothing to choose between while the feature is off, and the
            // sources are third-party services being reached on the user's
            // connection — which is the part worth being able to narrow.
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
                row("Lyric sparkle", "lyrics", "sparkle", "glitter", "particles") {
                    val sparkle by com.music.bitchord.ui.player.LyricEffects.sparkle.collectAsStateWithLifecycle()
                    SettingsRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Lyric sparkle",
                        subtitle = "Tiny glimmers rise off the words being sung",
                        trailing = { IosSwitch(checked = sparkle, onCheckedChange = AppSettings::setLyricSparkle) },
                        onClick = { AppSettings.setLyricSparkle(!sparkle) },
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
                val translationLanguageTitle = stringResource(R.string.translation_language)
                row(translationLanguageTitle, "lyrics", "translate") {
                    SettingsRow(
                        icon = SfIcons.Translate,
                        title = translationLanguageTitle,
                        subtitle = if (translationLanguage.isBlank()) {
                            stringResource(R.string.translation_language_subtitle)
                        } else {
                            translationLanguageName(
                                translationLanguage,
                                AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault(),
                            )
                        },
                        trailing = { Chevron() },
                        onClick = onTranslationLanguage,
                    )
                }
            }
        }

        if (shows(SettingsCategory.PERFORMANCE)) SearchableSettingsGroup(search, header = stringResource(R.string.performance)) {
            val highPerformanceModeTitle = stringResource(R.string.high_performance_mode)
            row(highPerformanceModeTitle, "frame rate", "refresh rate", "hz", "battery", "smooth") {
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
                row(refreshRateTitle, "hz", "frame rate") {
                    SettingsRow(
                        icon = SfIcons.FrameRate,
                        title = refreshRateTitle,
                    )
                    SegmentedControl(
                        options = supportedRefreshRates.map { "$it Hz" },
                        selectedIndex = supportedRefreshRates.indexOf(selectedPerformanceRefreshRate),
                        onSelect = { index ->
                            AppSettings.setPerformanceRefreshRate(supportedRefreshRates[index])
                        },
                        modifier = Modifier.padding(
                            start = TEXT_INSET,
                            end = ROW_INSET,
                            bottom = 14.dp,
                        ),
                    )
                }
            }
        }

        if (shows(SettingsCategory.LOCAL_MUSIC)) SearchableSettingsGroup(search, header = stringResource(R.string.local_music)) {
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

        val cacheUnlimited = cacheLimitBytes == AppSettings.UNLIMITED_CACHE_LIMIT_BYTES
        // The slider's last stop, one step past the largest fixed size, is
        // "Unlimited" — see [AppSettings.setAudioCacheLimitBytes].
        val cacheLimitMb = if (cacheUnlimited) CACHE_UNLIMITED_STOP_MB else (cacheLimitBytes / (1024 * 1024)).toInt()
        val unlimitedLabel = stringResource(R.string.song_cache_unlimited)
        val cacheLimitLabel = if (cacheUnlimited) unlimitedLabel else formatCacheSize(cacheLimitMb)
        if (shows(SettingsCategory.STORAGE)) SearchableSettingsGroup(search, header = stringResource(R.string.storage)) {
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

        // Only in a build that carries the watch app — see app/build.gradle.kts.
        // On the main page it is listed with the categories; here it answers
        // a search.
        if ((searching || section == SettingsCategory.YOUR_DATA) && watchAvailable) {
            SearchableSettingsGroup(search) {
                row(stringResource(R.string.wear_os_section), "watch", "wear os", "galaxy watch", "pixel watch", "install") {
                    WearOsSettingsRow(onClick = onWearOs)
                }
            }
        }

        if (shows(SettingsCategory.YOUR_DATA)) SearchableSettingsGroup(search, header = "Bring your music") {
            row("Spotify", "spotify", "sync", "import", "playlists", "liked") {
                SettingsRow(
                    icon = Icons.Rounded.Sync,
                    title = "Spotify",
                    subtitle = if (spotifyCookie.isBlank()) "Sign in to bring your playlists and Liked Songs"
                    else "Signed in \u00B7 open your Spotify playlists",
                    onClick = { com.music.bitchord.data.AudiomixSync.openSpotify?.invoke() },
                )
            }
            if (spotifyCookie.isNotBlank()) row("Sync everything from Spotify", "spotify", "sync", "import", "all") {
                SettingsRow(
                    icon = Icons.Rounded.CloudSync,
                    title = "Sync everything from Spotify",
                    subtitle = spotifySyncStatus ?: "Every playlist copied over, and your Liked Songs liked here too",
                    onClick = {
                        if (spotifySyncStatus?.endsWith("\u2026") != true) backupScope.launch {
                            spotifySyncStatus = "Starting\u2026"
                            spotifySyncStatus = runCatching {
                                com.music.bitchord.data.AudiomixSync.syncSpotify { spotifySyncStatus = "$it\u2026" }
                            }.fold(
                                onSuccess = { "Done \u00B7 $it playlists brought over" },
                                onFailure = { "Spotify sync stopped: ${it.message ?: "try again"}" },
                            )
                        }
                    },
                )
            }
            row("Liked songs from other apps", "liked", "import", "metrolist", "innertune", "vimusic", "other apps", "backup") {
                SettingsRow(
                    icon = Icons.Rounded.Favorite,
                    title = "Liked songs from other apps",
                    subtitle = otherAppStatus ?: "Pick a backup from Metrolist, InnerTune, OuterTune or ViMusic",
                    onClick = { otherAppPicker.launch(arrayOf("*/*")) },
                )
            }
        }
        if (shows(SettingsCategory.YOUR_DATA)) SearchableSettingsGroup(search, header = stringResource(R.string.your_data)) {
            val replayTitle = stringResource(R.string.replay)
            row(replayTitle, "stats", "history", "wrapped") {
                SettingsRow(
                    icon = SfIcons.BarChart,
                    title = replayTitle,
                    subtitle = stringResource(R.string.replay_subtitle),
                    onClick = onOpenReplay,
                )
            }
            val workOutGenresTitle = stringResource(R.string.work_out_genres)
            row(workOutGenresTitle, "genre", "replay") {
                SettingsRow(
                    icon = SfIcons.LocalOffer,
                    title = workOutGenresTitle,
                    subtitle = if (replayGenres) {
                        stringResource(R.string.replay_genres_enabled_subtitle)
                    } else {
                        stringResource(R.string.replay_genres_disabled_subtitle)
                    },
                    trailing = {
                        IosSwitch(
                            checked = replayGenres,
                            onCheckedChange = AppSettings::setReplayGenres,
                        )
                    },
                    onClick = { AppSettings.setReplayGenres(!replayGenres) },
                )
            }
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
        }

        // No footer: it only restated the stop-on-close row's own subtitle,
        // which sits four rows above it and says the same thing in fewer words.
        if (shows(SettingsCategory.PLAYBACK)) SearchableSettingsGroup(search, header = "Queue") {
            val playNextOnSwipeTitle = stringResource(R.string.play_next_on_swipe)
            row(playNextOnSwipeTitle, "swipe", "queue") {
                SettingsRow(
                    icon = SfIcons.PlaylistPlay,
                    title = playNextOnSwipeTitle,
                    subtitle = if (swipeToPlayNext) {
                        stringResource(R.string.swipe_plays_next)
                    } else {
                        stringResource(R.string.swipe_adds_to_queue)
                    },
                    trailing = {
                        IosSwitch(
                            checked = swipeToPlayNext,
                            onCheckedChange = AppSettings::setSwipeToPlayNext,
                        )
                    },
                    onClick = { AppSettings.setSwipeToPlayNext(!swipeToPlayNext) },
                )
            }
            val dontRepeatSongsTitle = stringResource(R.string.dont_repeat_songs)
            row(dontRepeatSongsTitle, "radio", "suggestions") {
                SettingsRow(
                    icon = SfIcons.History,
                    title = dontRepeatSongsTitle,
                    subtitle = stringResource(R.string.dont_repeat_songs_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = dontRepeatSuggestions,
                            onCheckedChange = AppSettings::setDontRepeatSuggestions,
                        )
                    },
                    onClick = { AppSettings.setDontRepeatSuggestions(!dontRepeatSuggestions) },
                )
            }
            val stopMusicOnCloseTitle = stringResource(R.string.stop_music_on_close)
            row(stopMusicOnCloseTitle, "notification", "background") {
                SettingsRow(
                    icon = SfIcons.MusicOff,
                    title = stopMusicOnCloseTitle,
                    subtitle = stringResource(R.string.stop_music_on_close_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = stopOnTaskRemoved,
                            onCheckedChange = AppSettings::setStopOnTaskRemoved,
                        )
                    },
                    onClick = { AppSettings.setStopOnTaskRemoved(!stopOnTaskRemoved) },
                )
            }
        }
        if (shows(SettingsCategory.PLAYER)) SearchableSettingsGroup(search, header = "Player controls") {
            val hideVolumeBarTitle = stringResource(R.string.hide_volume_bar)
            row(hideVolumeBarTitle, "volume", "player") {
                SettingsRow(
                    icon = SfIcons.VolumeOff,
                    title = hideVolumeBarTitle,
                    subtitle = stringResource(R.string.hide_volume_bar_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideVolumeBar,
                            onCheckedChange = AppSettings::setHideVolumeBar,
                        )
                    },
                    onClick = { AppSettings.setHideVolumeBar(!hideVolumeBar) },
                )
            }
            val listenTogetherButtonTitle = stringResource(R.string.show_listen_together_button)
            row(listenTogetherButtonTitle, "party", "jam", "output", "headphones", "player") {
                SettingsRow(
                    icon = SfIcons.Groups,
                    title = listenTogetherButtonTitle,
                    subtitle = stringResource(R.string.show_listen_together_button_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = listenTogetherButton,
                            onCheckedChange = AppSettings::setShowListenTogetherButton,
                        )
                    },
                    onClick = { AppSettings.setShowListenTogetherButton(!listenTogetherButton) },
                )
            }
            val hideStatusBarTitle = stringResource(R.string.hide_status_bar_in_player)
            row(hideStatusBarTitle, "status bar", "immersive", "fullscreen", "player") {
                SettingsRow(
                    icon = SfIcons.WebAssetOff,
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
            val showQueueHistoryTitle = stringResource(R.string.show_queue_history)
            row(showQueueHistoryTitle, "player", "queue", "history", "previously played") {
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
            val hideSongStatusTitle = stringResource(R.string.hide_song_status)
            row(hideSongStatusTitle, "player", "playing from", "played by") {
                SettingsRow(
                    icon = SfIcons.VisibilityOff,
                    title = hideSongStatusTitle,
                    subtitle = stringResource(R.string.hide_song_status_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = hideSongStatus,
                            onCheckedChange = AppSettings::setHideSongStatus,
                        )
                    },
                    onClick = { AppSettings.setHideSongStatus(!hideSongStatus) },
                )
            }
            val smartAlignmentTitle = stringResource(R.string.smart_version_alignment)
            row(smartAlignmentTitle, "alignment", "sync", "waveform", "video", "audio", "skit", "intro") {
                SettingsRow(
                    icon = SfIcons.GraphicEq,
                    title = smartAlignmentTitle,
                    subtitle = stringResource(R.string.smart_version_alignment_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = smartVersionAlignment,
                            onCheckedChange = AppSettings::setSmartVersionAlignment,
                        )
                    },
                    onClick = { AppSettings.setSmartVersionAlignment(!smartVersionAlignment) },
                )
            }
            val bestPartTitle = stringResource(R.string.show_best_part)
            row(bestPartTitle, "best part", "chorus", "skip", "replayed", "highlight") {
                SettingsRow(
                    icon = SfIcons.MusicNote,
                    title = bestPartTitle,
                    subtitle = stringResource(R.string.show_best_part_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = bestPart,
                            onCheckedChange = AppSettings::setShowBestPart,
                        )
                    },
                    onClick = { AppSettings.setShowBestPart(!bestPart) },
                )
            }
            val showNerdStatsTitle = stringResource(R.string.show_nerd_stats)
            row(showNerdStatsTitle, "debug", "bitrate", "codec") {
                SettingsRow(
                    icon = SfIcons.BarChart,
                    title = showNerdStatsTitle,
                    subtitle = stringResource(R.string.show_nerd_stats_subtitle),
                    trailing = {
                        IosSwitch(
                            checked = nerdStats,
                            onCheckedChange = AppSettings::setShowNerdStats,
                        )
                    },
                    onClick = { AppSettings.setShowNerdStats(!nerdStats) },
                )
            }
        }
        if (shows(SettingsCategory.THEMES)) SearchableSettingsGroup(search, header = "App icon") {
            val appIconTitle = stringResource(R.string.app_icon)
            row(appIconTitle, "icon", "launcher", "logo") {
                var selectedIcon by remember { mutableStateOf(AppIcon.current(context)) }
                SettingsRow(icon = SfIcons.Apps, title = appIconTitle)
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 3,
                ) {
                    AppIcon.entries.forEach { option ->
                        val selected = option == selectedIcon
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    selectedIcon = option
                                    AppIcon.apply(context, option)
                                }
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // A glass foreground holds the finished icon in its own shape on the
                            // central 72 of 108 dp: scaled 1.5× it fills the tile as designed.
                            // Only the default goes through an adaptive mask.
                            val preview = option.previewRes
                            if (preview == null) {
                                AndroidView(
                                    factory = { ctx ->
                                        android.widget.ImageView(ctx).apply { setImageResource(option.iconRes) }
                                    },
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(22.dp)),
                                )
                            } else {
                                Image(
                                    painter = painterResource(preview),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(22.dp)),
                                )
                            }
                            Text(
                                text = stringResource(option.labelRes),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                    }
                    repeat((3 - AppIcon.entries.size % 3) % 3) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        // Audiomix: the licence notice GPL-3.0 asks every copy of the app to show.
        if (shows(SettingsCategory.MISCELLANEOUS)) SearchableSettingsGroup(search, header = "About") {
            row("Open-source licence", "licence", "license", "gpl", "about") {
                val uri = androidx.compose.ui.platform.LocalUriHandler.current
                SettingsRow(
                    icon = Icons.Rounded.Info,
                    title = "Open-source licence",
                    subtitle = "Audiomix is free software under GPL-3.0",
                    onClick = { uri.openUri("https://github.com/Jamell-V/BitChord/blob/main/LICENSE") },
                )
            }
        }

        if (shows(SettingsCategory.LANGUAGE)) SearchableSettingsGroup(search, header = stringResource(R.string.language)) {
            val appLanguageTitle = stringResource(R.string.app_language)
            row(appLanguageTitle, "locale", "translate") {
                val selectedLanguage = AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag()
                    ?: Locale.getDefault().toLanguageTag()
                SettingsRow(
                    icon = SfIcons.Language,
                    title = appLanguageTitle,
                    subtitle = stringResource(languageDisplayNameRes(selectedLanguage)),
                    onClick = onAppLanguage,
                )
            }
        }

        // Read after every group above has had its turn at the query, which is
        // what makes this an accurate "nothing here" rather than a guess.
        if (searching && !search.anyMatch) {
            MessageState(stringResource(R.string.settings_search_empty, searchQuery))
        }

        // The version line is the page's colophon, not a setting: it belongs to
        // the whole list, so it goes when the list is narrowed to a few rows.
        if (section == null && searchQuery.isBlank()) {
        // Audiomix's own colophon: logo, name, version and where to get it.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp, bottom = 12.dp),
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_audiomix_logo),
                contentDescription = null,
                modifier = Modifier.size(52.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Audiomix",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Version $version",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            val linkStyles = TextLinkStyles(
                style = SpanStyle(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            Text(
                text = buildAnnotatedString {
                    withLink(LinkAnnotation.Url(AUDIOMIX_GITHUB, linkStyles)) { append("GitHub") }
                    append("   \u00B7   ")
                    withLink(LinkAnnotation.Url(AUDIOMIX_DOWNLOAD, linkStyles)) { append("Download latest") }
                },
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
            )
        }
        }
    }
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

    // Deleting also turns Automix off: left on, its next analysis pass would
    // simply download the model again.
    if (confirmDeleteAutomixModel) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAutomixModel = false },
            title = { Text(stringResource(R.string.automix_model_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.automix_model_delete_warning,
                        (AutomixModels.totalBytes / 1_000_000).toInt(),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteAutomixModel = false
                    AppSettings.setSmartFadeEnabled(false)
                    AutomixModels.delete()
                }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAutomixModel = false }) {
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

    if (showLastfmLoginDialog) {
        var usernameInput by remember { mutableStateOf("") }
        var passwordInput by remember { mutableStateOf("") }
        var lastfmError by remember { mutableStateOf<String?>(null) }
        var lastfmLoading by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!lastfmLoading) showLastfmLoginDialog = false },
            title = { Text(stringResource(R.string.lastfm_login)) },
            text = {
                Column {
                    if (lastfmError != null) {
                        Text(
                            text = lastfmError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        label = { Text(stringResource(R.string.username)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text(stringResource(R.string.password)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        lastfmLoading = true
                        lastfmError = null
                        scrobbleScope.launch {
                            try {
                                // Use the credentials supplied for this build.
                                LastFM.initialize(
                                    apiKey = AppSettings.lastfmApiKey.value,
                                    secret = AppSettings.lastfmSecret.value,
                                )
                                LastFM.getMobileSession(usernameInput.trim(), passwordInput)
                                    .onSuccess { auth ->
                                        AppSettings.setLastfmSessionKey(auth.session.key)
                                        AppSettings.setLastfmUsername(auth.session.name)
                                        AppSettings.setLastfmEnabled(true)
                                        showLastfmLoginDialog = false
                                    }
                                    .onFailure { e ->
                                        lastfmError = e.message ?: context.getString(R.string.login_failed)
                                    }
                            } catch (e: Exception) {
                                lastfmError = e.message ?: context.getString(R.string.login_failed)
                            } finally {
                                lastfmLoading = false
                            }
                        }
                    },
                    enabled = !lastfmLoading && usernameInput.isNotBlank() && passwordInput.isNotBlank(),
                ) {
                    Text(stringResource(if (lastfmLoading) R.string.signing_in else R.string.sign_in))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLastfmLoginDialog = false }, enabled = !lastfmLoading) {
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
private fun AudioQuality.localizedLabel(): String = stringResource(
    when (this) {
        AudioQuality.LOW -> R.string.low
        AudioQuality.MEDIUM -> R.string.medium
        AudioQuality.HIGH -> R.string.high
        AudioQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun DownloadQuality.localizedLabel(): String = stringResource(
    when (this) {
        DownloadQuality.STANDARD -> R.string.standard
        DownloadQuality.HIGH -> R.string.high
        DownloadQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun ThemeMode.localizedLabel(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.system
        ThemeMode.LIGHT -> R.string.light
        ThemeMode.DARK -> R.string.dark
    },
)

@Composable
private fun PlayerTheme.localizedLabel(): String = stringResource(
    when (this) {
        PlayerTheme.DEFAULT -> R.string.player_theme_default
        PlayerTheme.LEGACY -> R.string.player_theme_legacy
        PlayerTheme.SIMPLE -> R.string.player_theme_simple
    },
)

@Composable
private fun PlayerTheme.description(): String = stringResource(
    when (this) {
        PlayerTheme.DEFAULT -> R.string.player_theme_default_subtitle
        PlayerTheme.LEGACY -> R.string.player_theme_legacy_subtitle
        PlayerTheme.SIMPLE -> R.string.player_theme_simple_subtitle
    },
)

@Composable
private fun AppFont.localizedLabel(): String = when (this) {
    AppFont.ALLO -> "Allo"
    AppFont.DEFAULT -> "iOS (SF Pro)"
    AppFont.LEGACY -> "iOS Bold (SF Pro Heavy)"
    AppFont.ANDROID -> "Android (Roboto)"
    AppFont.CONDENSED -> "Condensed"
    AppFont.SERIF -> "Classic Serif"
    AppFont.MONO -> "Typewriter"
    AppFont.PRISM -> "Prism (Outfit)"
    AppFont.MANROPE -> "Clean (Manrope)"
    AppFont.JAKARTA -> "Geometric (Plus Jakarta)"
    AppFont.URBANIST -> "Airy (Urbanist)"
    AppFont.NUNITO -> "Rounded (Nunito)"
    AppFont.FRAUNCES -> "Book (Fraunces)"
    AppFont.GEIST -> "Code (Geist Mono)"
    AppFont.ATKINSON -> "Easy to read (Atkinson)"
}

/** The typeface each [AppFont] sets, named under its label. */
@Composable
private fun AppFont.description(): String = when (this) {
    AppFont.ALLO -> "Dial\u2019s own rounded, heavy font"
    AppFont.DEFAULT -> "Apple\u2019s iPhone font, clean and light"
    AppFont.LEGACY -> "Apple\u2019s iPhone font, heavy and bold"
    AppFont.ANDROID -> "The standard Android font"
    AppFont.CONDENSED -> "Narrow letters, fits more on each line"
    AppFont.SERIF -> "Elegant letters with small feet, like a book"
    AppFont.MONO -> "Every letter the same width"
    AppFont.PRISM -> "Prism\u2019s own: thin, large titles and soft, calm text"
    AppFont.MANROPE -> "Prism\u2019s clean, modern sans"
    AppFont.JAKARTA -> "Prism\u2019s crisp, round geometric letters"
    AppFont.URBANIST -> "Prism\u2019s light, open, airy letters"
    AppFont.NUNITO -> "Prism\u2019s soft, rounded ends"
    AppFont.FRAUNCES -> "Prism\u2019s warm book serif"
    AppFont.GEIST -> "Prism\u2019s coder font, every letter the same width"
    AppFont.ATKINSON -> "Prism\u2019s font made to be easy to read"
}

@Composable
private fun AutomixPerformanceMode.localizedLabel(): String = stringResource(
    when (this) {
        AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient
        AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced
        AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance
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
internal val ICON_SIZE = 28.dp
internal val ICON_GAP = 16.dp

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
    content: @Composable SettingsGroupScope.() -> Unit,
) {
    val scope = SettingsGroupScope(search, header)
    scope.content()
    if (scope.entries.isEmpty()) return
    // A category's page is titled by its large heading; the header over its
    // first card would only say the same word again. The card takes the
    // header's place, straight under the heading, as on Account's page.
    val inPageHeader = false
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
 * Audiomix: Settings' small words (descriptions, headers, notes) drawn darker than the theme's own
 * muted colour, so they read clearly on every theme and backdrop.
 */
@Composable
fun SettingsInk(content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ink = androidx.compose.ui.graphics.lerp(cs.onSurfaceVariant, cs.onBackground, 0.62f)
    MaterialTheme(colorScheme = cs.copy(onSurfaceVariant = ink), typography = MaterialTheme.typography, shapes = MaterialTheme.shapes, content = content)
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
    // Audiomix: the card is frosted glass.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET)
            .settingsGlassCard(RoundedCornerShape(22.dp)),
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
            .then(
                if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier,
            )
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
            // Audiomix: with a Home design on, every row's glyph sits in a soft tile in the design's accent.
            val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
            if (design != null) {
                val ac = design.palette.accent
                val tileShape = when (design.icons % 4) { 1 -> CircleShape; 3 -> RoundedCornerShape(8.dp); else -> RoundedCornerShape(10.dp) }
                Box(Modifier.size(ICON_SIZE + 2.dp).clip(tileShape).background(ac.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, tint = ac, modifier = Modifier.size(18.dp))
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(ICON_SIZE + 2.dp),
                )
            }
        }
        Spacer(Modifier.width(ICON_GAP))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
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
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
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
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.outline,
    )
    Column(Modifier.padding(start = ROW_INSET, end = ROW_INSET, top = 12.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingsGlyph(icon, ICON_SIZE)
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
    THEMES(R.string.customize),
    GLASS(R.string.customize),
    NAVIGATION(R.string.customize),
    PLAYER(R.string.customize),
    HOME_SCREEN(R.string.customize),
    YEAR_CARD(R.string.customize),
    WIDGET(R.string.customize),
    SONG_MIX(R.string.customize),
    COVERS_LYRICS(R.string.customize),
    SIZE_TEXT(R.string.customize),
    DOWNLOADS(R.string.downloads),
    PLAYBACK(R.string.playback),
    CONTENT_PREFERENCES(R.string.content_preferences),
    APPEARANCE(R.string.appearance),
    PERFORMANCE(R.string.performance),
    LOCAL_MUSIC(R.string.local_music),
    STORAGE(R.string.storage),
    YOUR_DATA(R.string.your_data),
    MISCELLANEOUS(R.string.miscellaneous),
    LANGUAGE(R.string.language),
    VPN(R.string.miscellaneous),
    EXPLORE(R.string.customize),
    LOOKS(R.string.customize),
    ;

    // Audiomix: bold, filled icons of its own.
    val icon: ImageVector
        get() = when (this) {
            THEMES -> androidx.compose.material.icons.Icons.Filled.FilledBrush
            GLASS -> androidx.compose.material.icons.Icons.Rounded.Waves
            NAVIGATION -> androidx.compose.material.icons.Icons.Rounded.Explore
            PLAYER -> androidx.compose.material.icons.Icons.Rounded.MusicNote
            HOME_SCREEN -> androidx.compose.material.icons.Icons.Filled.FilledDashboard
            YEAR_CARD -> androidx.compose.material.icons.Icons.Rounded.History
            WIDGET -> androidx.compose.material.icons.Icons.Rounded.Widgets
            SONG_MIX -> androidx.compose.material.icons.Icons.Rounded.AutoAwesome
            COVERS_LYRICS -> androidx.compose.material.icons.Icons.Rounded.Album
            SIZE_TEXT -> androidx.compose.material.icons.Icons.Rounded.ZoomIn
            DOWNLOADS -> androidx.compose.material.icons.Icons.Filled.FilledDownload
            PLAYBACK -> androidx.compose.material.icons.Icons.Outlined.OutlinedPlayCircle
            CONTENT_PREFERENCES -> androidx.compose.material.icons.Icons.Rounded.VideoLibrary
            APPEARANCE -> androidx.compose.material.icons.Icons.Filled.FilledPalette
            PERFORMANCE -> androidx.compose.material.icons.Icons.Outlined.OutlinedSpeed
            LOCAL_MUSIC -> androidx.compose.material.icons.Icons.Outlined.OutlinedLibraryMusic
            STORAGE -> androidx.compose.material.icons.Icons.Filled.FilledStorage
            YOUR_DATA -> androidx.compose.material.icons.Icons.Filled.FilledCloud
            MISCELLANEOUS -> androidx.compose.material.icons.Icons.Rounded.Widgets
            LANGUAGE -> androidx.compose.material.icons.Icons.Rounded.Translate
            VPN -> androidx.compose.material.icons.Icons.Rounded.Public
            EXPLORE -> androidx.compose.material.icons.Icons.Rounded.Explore
            LOOKS -> androidx.compose.material.icons.Icons.Filled.FilledPalette
        }

    companion object {
        /** The menus whose settings are shown on [host]'s page too. */
        fun absorbedBy(host: SettingsCategory): Set<SettingsCategory> = when (host) {
            THEMES -> setOf(APPEARANCE, SIZE_TEXT, GLASS)
            HOME_SCREEN -> setOf(YEAR_CARD, SONG_MIX, COVERS_LYRICS)
            DOWNLOADS -> setOf(STORAGE)
            YOUR_DATA -> setOf(LOCAL_MUSIC)
            CONTENT_PREFERENCES -> setOf(LANGUAGE)
            MISCELLANEOUS -> setOf(VPN)
            else -> emptySet()
        }
    }

    /** Audiomix: the name shown for this menu. */
    val label: String
        get() = when (this) {
            THEMES -> "Look & theme"
            HOME_SCREEN -> "Home screen"
            WIDGET -> "Widget"
            NAVIGATION -> "Bottom bar & mini player"
            PLAYER -> "Now playing"
            EXPLORE -> "Explore"
            LOOKS -> "Designs & saved looks"
            PLAYBACK -> "Sound & playback"
            DOWNLOADS -> "Downloads & storage"
            YOUR_DATA -> "Library & accounts"
            CONTENT_PREFERENCES -> "Content & language"
            PERFORMANCE -> "Speed & battery"
            MISCELLANEOUS -> "About & updates"
            GLASS -> "Glass"
            YEAR_CARD -> "Year in Music"
            SONG_MIX -> "Song Mix"
            COVERS_LYRICS -> "Covers"
            SIZE_TEXT -> "Size & Font"
            APPEARANCE -> "Display"
            LOCAL_MUSIC -> "On This Phone"
            STORAGE -> "Space & Cache"
            LANGUAGE -> "Language"
            VPN -> "VPN"
        }
}

/** The settings whose options are a page of their own — see [SettingsChoicePage]. */
enum class SettingsChoiceKind(@param:StringRes val title: Int) {
    AUDIO_QUALITY_WIFI(R.string.on_wifi),
    AUDIO_QUALITY_CELLULAR(R.string.on_mobile_data),
    DOWNLOAD_QUALITY(R.string.download_quality),
    AUTOMIX_PERFORMANCE(R.string.automix_performance),
    BIT_PERFECT(R.string.bit_perfect_output),
    FONT(R.string.font),
}

/** Audiomix theme presets: accent, dark look, light look and mode in one tap. */
private data class ThemePreset(
    val name: String, val accent: Int, val dark: Int, val light: Int,
    val mode: com.music.bitchord.data.settings.ThemeMode?, val year: Int,
    val swatch: List<Color>,
    /** Anything else a whole look sets: font, glass, progress bar, background. */
    val extra: (() -> Unit)? = null,
)

private val THEME_PRESETS = listOf(
    // Three whole-app looks.
    ThemePreset("Peach", 9, 0, 1, com.music.bitchord.data.settings.ThemeMode.LIGHT, 1, listOf(Color(0xFFFFD9C7), Color(0xFFB5651D))) {
        AppSettings.setAppFont(com.music.bitchord.data.settings.AppFont.ALLO)
        AppSettings.setCustom("glass_style", 0)
        AppSettings.setCustom("year_progress", 0)
        AppSettings.setCustom("soft_background", 1)
        AppSettings.setCustom("falling_dots", 0)
    },
    ThemePreset("Frost", 4, 0, 1, com.music.bitchord.data.settings.ThemeMode.SYSTEM, 1, listOf(Color(0xFFF2F2F7), Color(0xFF0A84FF))) {
        AppSettings.setAppFont(com.music.bitchord.data.settings.AppFont.LEGACY)
        AppSettings.setCustom("glass_style", 1)
        AppSettings.setCustom("year_progress", 2)
        AppSettings.setCustom("soft_background", 0)
        AppSettings.setCustom("falling_dots", 0)
    },
    ThemePreset("Material", 4, 0, 2, com.music.bitchord.data.settings.ThemeMode.SYSTEM, 2, listOf(Color(0xFFE8DEF8), Color(0xFF6750A4))) {
        AppSettings.setAppFont(com.music.bitchord.data.settings.AppFont.ALLO)
        AppSettings.setCustom("glass_style", 1)
        AppSettings.setCustom("year_progress", 3)
        AppSettings.setCustom("soft_background", 0)
        AppSettings.setCustom("falling_dots", 0)
    },
    ThemePreset("Spotify", 8, 0, 0, com.music.bitchord.data.settings.ThemeMode.DARK, 3, listOf(Color(0xFF121212), Color(0xFF1ED760))) {
        AppSettings.setAppFont(com.music.bitchord.data.settings.AppFont.DEFAULT)
        AppSettings.setCustom("glass_style", 0)
        AppSettings.setCustom("home_layout", 3)
        AppSettings.setCustom("app_look", 1)
        AppSettings.setCustom("nav_style2", 15)
        AppSettings.setCustom("year_progress", 5)
        AppSettings.setCustom("soft_background", 0)
        AppSettings.setCustom("falling_dots", 0)
    },
    ThemePreset("Tidal", 4, 0, 0, com.music.bitchord.data.settings.ThemeMode.DARK, 2, listOf(Color(0xFF000000), Color(0xFF00FFFF))) {
        AppSettings.setAppFont(com.music.bitchord.data.settings.AppFont.DEFAULT)
        AppSettings.setCustom("glass_style", 0)
        AppSettings.setCustom("home_layout", 2)
        AppSettings.setCustom("app_look", 3)
        AppSettings.setCustom("nav_style2", 16)
        AppSettings.setCustom("year_progress", 9)
        AppSettings.setCustom("soft_background", 0)
        AppSettings.setCustom("falling_dots", 0)
    },
    ThemePreset("Apple Music", 2, 0, 0, com.music.bitchord.data.settings.ThemeMode.LIGHT, 1, listOf(Color(0xFFFFFFFF), Color(0xFFFA2D48))) {
        AppSettings.setAppFont(com.music.bitchord.data.settings.AppFont.DEFAULT)
        AppSettings.setCustom("glass_style", 1)
        AppSettings.setCustom("home_layout", 2)
        AppSettings.setCustom("app_look", 2)
        AppSettings.setCustom("nav_style2", 1)
        AppSettings.setCustom("year_progress", 5)
        AppSettings.setCustom("soft_background", 0)
        AppSettings.setCustom("falling_dots", 0)
    },
    ThemePreset("Classic", 0, 0, 0, null, 1, listOf(Color(0xFF000000), Color(0xFFFFFFFF))),
    ThemePreset("Pure white", 0, 1, 0, com.music.bitchord.data.settings.ThemeMode.LIGHT, 1, listOf(Color(0xFFFFFFFF), Color(0xFFE9E9EB))),
    ThemePreset("Soft grey", 0, 1, 3, com.music.bitchord.data.settings.ThemeMode.LIGHT, 1, listOf(Color(0xFFEDECEF), Color(0xFFBDBDC2))),
    ThemePreset("Prism", 8, 3, 3, com.music.bitchord.data.settings.ThemeMode.LIGHT, 3, listOf(Color(0xFFEDECEF), Color(0xFF2EAF6A))),
    ThemePreset("Sunset", 2, 4, 4, null, 1, listOf(Color(0xFFFF7A5C), Color(0xFFFF2A86))),
    ThemePreset("Ocean", 4, 2, 2, null, 2, listOf(Color(0xFF06B6D4), Color(0xFF2563EB))),
    ThemePreset("Midnight", 3, 2, 0, com.music.bitchord.data.settings.ThemeMode.DARK, 0, listOf(Color(0xFF0A0F1E), Color(0xFF8B5CF6))),
    ThemePreset("Forest", 5, 3, 3, com.music.bitchord.data.settings.ThemeMode.DARK, 3, listOf(Color(0xFF0B1410), Color(0xFF22C55E))),
)

@Composable
private fun ThemePresets() {
    val custom = com.music.bitchord.ui.Customize
    val accent by custom.accent.collectAsStateWithLifecycle()
    val dark by custom.darkStyle.collectAsStateWithLifecycle()
    val light by custom.lightStyle.collectAsStateWithLifecycle()
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth().padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = 4,
    ) {
        // Audiomix: a short last row keeps the same cell size as the full rows,
        // so Midnight and Forest are no bigger than the rest.
        val cells = ((THEME_PRESETS.size + 3) / 4) * 4
        (0 until cells).forEach { i ->
            val p = THEME_PRESETS.getOrNull(i)
            if (p == null) {
                Spacer(Modifier.weight(1f))
                return@forEach
            }
            val on = p.accent == accent && p.dark == dark && p.light == light
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(p.swatch))
                        .then(
                            if (on) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, RoundedCornerShape(18.dp))
                            else Modifier,
                        )
                        .clickable {
                            // A whole-app theme takes over from a Home design, so it shows straight away.
                            if (com.music.bitchord.ui.Customize.homeDesign.value in 1..200) applyHomeDesign(0)
                            AppSettings.setCustom("app_look", 0)
                            if (com.music.bitchord.ui.Customize.navStyle.value in 15..16) AppSettings.setCustom("nav_style2", 17)
                            AppSettings.setCustom("accent", p.accent)
                            AppSettings.setCustom("dark_style", p.dark)
                            AppSettings.setCustom("light_style", p.light)
                            AppSettings.setCustom("year_colors", p.year)
                            p.mode?.let { AppSettings.setThemeMode(it) }
                            p.extra?.invoke()
                        },
                )
                Text(
                    p.name,
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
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

            SettingsChoiceKind.AUTOMIX_PERFORMANCE -> {
                val selected by AppSettings.automixPerformanceMode.collectAsStateWithLifecycle()
                ChoiceGroup(
                    options = AutomixPerformanceMode.entries,
                    selected = selected,
                    label = { it.localizedLabel() },
                    detail = {
                        stringResource(
                            when (it) {
                                AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient_subtitle
                                AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced_subtitle
                                AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance_subtitle
                            },
                        )
                    },
                    footer = stringResource(R.string.automix_performance_warning),
                ) { mode ->
                    AppSettings.setAutomixPerformanceMode(mode)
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
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/** Audiomix's own pages. */
private const val AUDIOMIX_GITHUB = "https://github.com/Jamell-V/BitChord"
private const val AUDIOMIX_DOWNLOAD = "https://github.com/Jamell-V/BitChord/actions/workflows/android.yml"

/** Audiomix: the accent colour choices as a row of dots. */
@Composable
private fun AccentDots(selected: Int, onSelect: (Int) -> Unit) {
    val names = listOf("Classic", "Pink", "Coral", "Purple", "Blue", "Green", "Gold", "Red", "Mint", "Brown")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        names.forEachIndexed { i, name ->
            val c = com.music.bitchord.ui.theme.AUDIOMIX_ACCENTS[i] ?: MaterialTheme.colorScheme.onBackground
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(c)
                        .clickable { onSelect(i) },
                ) {
                    if (i == selected) {
                        Box(
                            Modifier
                                .size(12.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(MaterialTheme.colorScheme.background),
                        )
                    }
                }
                Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Audiomix: a steady colour per setting, from a premium palette. */
private val SETTINGS_TILE_COLORS = listOf(
    Color(0xFFFF3B6B), Color(0xFFFF7A45), Color(0xFFFFB020), Color(0xFF34C759), Color(0xFF00B8A9),
    Color(0xFF0A84FF), Color(0xFF5E5CE6), Color(0xFFAF52DE), Color(0xFFFF2D92), Color(0xFF8E8E93),
)

private fun settingsTileColor(title: String): Color =
    SETTINGS_TILE_COLORS[Math.floorMod(title.hashCode(), SETTINGS_TILE_COLORS.size)]


/** Audiomix: the year card's looks, as little previews to tap. */
@Composable
private fun DesignChips(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    // Even columns: three for short names, two for long ones.
    val cols = if (options.size <= 4) options.size.coerceAtLeast(1) else if (options.maxOf { it.length } <= 12) 3 else 2
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(
        Modifier
            .fillMaxWidth()
            .padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = cols,
    ) {
        options.forEachIndexed { i, name ->
            val on = i == selected
            Text(
                name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                color = if (on) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (on) accent else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            )
        }
        repeat((cols - options.size % cols) % cols) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun YearCardStyles(selected: Int, onSelect: (Int) -> Unit) {
    val names = listOf("Your year", "Top songs", "Top artists", "Past 7 days", "Top genres", "Listening time", "Widget", "Did you know")
    val surface = MaterialTheme.colorScheme.surfaceVariant
    val peach = Color(0xFFD9A0A0)
    val fills = listOf(
        listOf(peach, Color(0xFFA85632).copy(alpha = 0.55f)),
        listOf(peach, Color(0xFFE8C9C0)),
        listOf(Color(0xFFD79A9A), Color(0xFFB77060)),
        listOf(Color(0xFFE3CFC6), Color(0xFFD7A9A3)),
        listOf(Color(0xFFD9A0A0), Color(0xFFC026D3).copy(alpha = 0.45f)),
        listOf(Color(0xFFE8D6D0), Color(0xFFD59A92)),
        listOf(Color.White.copy(alpha = 0.85f), Color(0xFFFF7A5C).copy(alpha = 0.35f)),
        listOf(Color(0xFFEBD9C9), Color(0xFFC9A27A)),
    )
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth().padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxItemsInEachRow = 3,
    ) {
        names.indices.forEach { i ->
            val on = i == selected
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(fills[i]))
                        .border(
                            if (on) 3.dp else 1.dp,
                            if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(14.dp),
                        )
                        .clickable { onSelect(i) },
                )
                Text(
                    names[i],
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        repeat((3 - names.size % 3) % 3) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun YearColourDots(selected: Int, onSelect: (Int) -> Unit) {
    val names = listOf("Accent", "Sunset", "Ocean", "Mint", "Berry", "Gold")
    val accent = MaterialTheme.colorScheme.primary
    val pairs = listOf(
        accent to accent.copy(alpha = 0.6f),
        Color(0xFFFF7A5C) to Color(0xFFFF2A86),
        Color(0xFF06B6D4) to Color(0xFF2563EB),
        Color(0xFF34D399) to Color(0xFF059669),
        Color(0xFFC084FC) to Color(0xFF7C3AED),
        Color(0xFFFBBF24) to Color(0xFFF97316),
    )
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        names.forEachIndexed { i, name ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(pairs[i].first, pairs[i].second)))
                        .clickable { onSelect(i) },
                ) {
                    if (i == selected) {
                        Box(
                            Modifier.size(12.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                .background(MaterialTheme.colorScheme.background),
                        )
                    }
                }
                Text(name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}


/** Audiomix: the four glass looks, as little previews to tap. */
@Composable
private fun GlassStylePicker(selected: Int, onSelect: (Int) -> Unit) {
    val names = listOf("Liquid", "Frosted", "Dark", "Clear")
    // The samples sit on the theme in force and the glass takes its colour, as on the real bar.
    val shades = com.music.bitchord.ui.components.themeShades()
    val milk = androidx.compose.ui.graphics.lerp(Color.White, shades.tint, 0.22f)
    val tints = listOf(
        milk.copy(alpha = 0.40f),
        milk.copy(alpha = 0.72f),
        androidx.compose.ui.graphics.lerp(Color(0xFF08080C), shades.tint, 0.22f).copy(alpha = 0.78f),
        milk.copy(alpha = 0.10f),
    )
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth().padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = 4,
    ) {
        names.indices.forEach { i ->
            val on = i == selected
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(62.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .drawBehind {
                            drawRect(shades.page)
                            drawSoftPatches(shades.a, shades.b, shades.c, 0)
                            drawRect(com.music.bitchord.ui.grainBrush(0.17f))
                        }
                        .border(
                            if (on) 3.dp else 1.dp,
                            if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outline,
                            RoundedCornerShape(18.dp),
                        )
                        .clickable { onSelect(i) },
                ) {
                    Box(
                        Modifier
                            .size(width = 58.dp, height = 28.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(tints[i])
                            .border(1.dp, Color.White.copy(alpha = if (i == 2) 0.25f else 0.7f), androidx.compose.foundation.shape.CircleShape),
                    )
                }
                Text(
                    names[i],
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}


/** Audiomix: the widget's progress bar looks as little previews, the way Dial's Player settings show them. */
@Composable
private fun WidgetProgressGrid(selected: Int, onSelect: (Int) -> Unit) {
    val names = listOf("Glow", "Soft wave", "Plain", "Ripple", "None", "Thin", "Pill", "Dots", "Bars", "Gradient", "Dashes", "Pulse", "Design\u2019s own")
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        names.chunked(2).forEachIndexed { rowIndex, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEachIndexed { i, name ->
                    val index = rowIndex * 2 + i
                    val on = selected == index
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
                                .border(
                                    if (on) 2.dp else 1.dp,
                                    if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                                    RoundedCornerShape(22.dp),
                                )
                                .clickable { onSelect(index) }
                                .padding(horizontal = 16.dp),
                        ) {
                            if (index != 4 && index != 12) {
                                com.music.bitchord.ui.screens.YearProgressBar(index, { 0.55f }, accent)
                            } else {
                                Text(if (index == 12) "As designed" else "Hidden", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            name,
                            modifier = Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = if (on) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}


/** Audiomix: a Settings glyph — in a soft tile of the design's accent when a Home design is on, plain otherwise. */
@Composable
internal fun SettingsGlyph(icon: ImageVector, size: Dp = ICON_SIZE + 2.dp) {
    val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
    if (design != null) {
        val ac = design.palette.accent
        val tileShape = when (design.icons % 4) { 1 -> CircleShape; 3 -> RoundedCornerShape(8.dp); else -> RoundedCornerShape(10.dp) }
        Box(Modifier.size(size).clip(tileShape).background(ac.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = ac, modifier = Modifier.size(size * 0.62f))
        }
    } else {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(size))
    }
}
