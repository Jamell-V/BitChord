package com.music.bitchord.ui.screens

import com.music.bitchord.ui.title
import com.music.bitchord.ui.inText
import com.music.bitchord.ui.components.trackArtSize
import com.music.bitchord.ui.components.contextClick
import com.music.bitchord.ui.AppUi
import com.music.bitchord.sharedui.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.DrawableResource
import androidx.compose.foundation.Image
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.music.bitchord.ui.components.longPressMenuClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import com.music.bitchord.ui.components.ShelfRow
import com.music.bitchord.ui.components.fittedWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Storage
import com.music.bitchord.ui.icons.BitChordIcons
import coil3.compose.AsyncImage
import com.music.bitchord.ui.components.drawGlowBar
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.ShelfLayout
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.TopPick
import com.music.bitchord.data.model.TopPickMood
import com.music.bitchord.data.model.UiState
import java.util.Locale
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.MessageState
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.RowMoreButton
import com.music.bitchord.ui.components.PullToRefresh
import com.music.bitchord.ui.components.SHELF_CARD_WIDTH
import com.music.bitchord.ui.components.VideoThumbnails
import com.music.bitchord.ui.components.SearchPlayingBars
import com.music.bitchord.ui.components.SignInBanner
import com.music.bitchord.ui.components.feedMoreSkeleton
import com.music.bitchord.ui.components.feedSkeleton
import com.music.bitchord.ui.components.recentlyPlayedSkeleton
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.components.trackColumnWidth
import com.music.bitchord.ui.player.MeshGradientBackground
import com.music.bitchord.ui.player.MeshPalette

/** How far the Listen now heading and feed sit above the shared top inset. */
private val HOME_TITLE_LIFT = 64.dp

private const val RECENTS_TITLE = "Recents"
private const val RECENT_TRACKS_PER_COLUMN = 4

private fun List<ShelfItem>.playingItemMatcher(song: Song?): (ShelfItem) -> Boolean {
    song ?: return { false }
    // The card that was played, when the shelf holds it, and only that one —
    // see [com.music.bitchord.data.model.playingRowMatcher], which rows use.
    if (any { it.videoId == song.videoId }) return { it.videoId == song.videoId }
    val byName = firstOrNull { it.videoId != null && it.title == song.title && it.subtitle == song.artist }
        ?: return { false }
    return { it == byName }
}

/** Audiomix: what the Spotify look's header needs from the app: the photo, and what it and Recents open. */
class HomeHeader(
    val avatarUrl: String? = null,
    val onProfile: () -> Unit = {},
    val onShowRecents: () -> Unit = {},
    val extra: @Composable () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: UiState<List<HomeShelf>>,
    listState: LazyListState,
    /** The tapped item and the recommendation shelf it came from. */
    onItemClick: (ShelfItem, String) -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    /** The page's heading, or null for none — the desktop's pages carry no heading. */
    title: String?,
    signedIn: Boolean = true,
    onSignIn: (() -> Unit)? = null,
    /**
     * Holding a card rather than tapping it. Every card on the feed answers,
     * whichever kind it is: the caller reads the item the same way it does for
     * a tap, so a track card opens the track menu and a card that points at a
     * collection opens the album / playlist one.
     */
    onItemLongPress: ((ShelfItem) -> Unit)? = null,
    // Explore doesn't page — only Home has a continuation worth following.
    onLoadMore: (() -> Unit)? = null,
    loadingMore: Boolean = false,
    recentlyPlayedLoading: Boolean = false,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    /**
     * The "Top Picks for You" row above Recents. Null while it has not been
     * built yet, empty when there is nothing to pick from. The row is only
     * drawn by a caller that can act on it, i.e. passes [onTopPickClick].
     */
    topPicks: List<TopPick>? = null,
    topPicksLoading: Boolean = false,
    /** The signed-in account's name, for the personal station's "Name's Station". */
    listenerName: String? = null,
    onTopPickClick: ((TopPick, String) -> Unit)? = null,
    onTopPickLongPress: ((TopPick) -> Unit)? = null,
    /** A Find Your Mood tile, and its name. The shelf is only drawn when this is set. */
    onMoodClick: ((TopPickMood, String) -> Unit)? = null,
    /** Find Your Mood's Show all: every mood and activity. */
    onMoodsShowAll: () -> Unit = {},
    /** Whether the Top Picks and mood artwork may animate — see [LocalArtworkMotion]. */
    artworkMotion: Boolean = true,
    /** The Replay year story's button beside the wordmark, or null for none. See [ReplayYearButton]. */
    replayYear: ReplayYearBadge? = null,
    /** Audiomix: new songs picked from this device's listening. The shelf is drawn only when [onAiMixPlay] is set. */
    aiMixSongs: List<Song>? = null,
    aiMixLoading: Boolean = false,
    aiMixNote: String? = null,
    /** Plays the AI Mix from the song at this index. */
    onAiMixPlay: ((Int) -> Unit)? = null,
    onAiMixRefresh: () -> Unit = {},
    /** Audiomix: Tonight's deck — new releases you have never played, with their years. */
    deckSongs: List<Song> = emptyList(),
    deckYears: Map<String, Int> = emptyMap(),
    onDeckPlay: ((Int) -> Unit)? = null,
    onDeckMore: (() -> Unit)? = null,
    onDeckWarm: ((Int) -> Unit)? = null,
    /** Audiomix: the big cards at the top — new finds with a few favourites. */
    aiPicks: List<Song>? = null,
    onAiPickPlay: ((Int) -> Unit)? = null,
    /** Audiomix: the "Your year in music" card, and what tapping it opens. */
    yearInMusic: com.music.bitchord.ui.YearInMusic? = null,
    onYearClick: (() -> Unit)? = null,
    /** The card pages: play a list of songs from an index, and open an artist's page. */
    onPlaySongs: ((List<Song>, Int) -> Unit)? = null,
    onOpenArtist: ((String, String) -> Unit)? = null,
    yearPlayer: com.music.bitchord.ui.YearPlayerControls? = null,
    onOpenPlayer: (() -> Unit)? = null,
    onAiDj: (() -> Unit)? = null,
    aiDjOn: Boolean = false,
    aiDjBusy: Boolean = false,
    /** Audiomix: the voice AI DJ card — on, what it is doing (0 rest, 1 talking, 2 listening), taps. */
    djHostOn: Boolean = false,
    djHostPhase: Int = 0,
    onDjHost: (() -> Unit)? = null,
    onDjHostMic: () -> Unit = {},
    /** Audiomix: the Spotify look's own header. */
    header: HomeHeader = HomeHeader(),
) {
    // Audiomix: sections you've hidden or moved by holding their title.
    val homeHidden by com.music.bitchord.ui.HomeEdits.hidden.collectAsState()
    val homeOrder by com.music.bitchord.ui.HomeEdits.order.collectAsState()
    val rearranging by com.music.bitchord.ui.HomeEdits.rearranging.collectAsState()
    if (rearranging) {
        val titles = (state as? UiState.Success)?.data.orEmpty().map { it.title }
            .filter { it.isNotBlank() && it.trim().lowercase() !in homeHidden }
            .distinct()
            .sortedByDescending { homeOrder[it.trim().lowercase()] ?: 0 }
        com.music.bitchord.ui.components.RearrangeDialog(
            title = "Rearrange Home",
            items = titles,
            onDismiss = { com.music.bitchord.ui.HomeEdits.rearranging.value = false },
            onDone = { com.music.bitchord.ui.HomeEdits.setOrder(it); com.music.bitchord.ui.HomeEdits.rearranging.value = false },
        )
    }
    androidx.compose.runtime.SideEffect {
        com.music.bitchord.ui.StatActions.play = onPlaySongs
        com.music.bitchord.ui.StatActions.openArtist = onOpenArtist
    }
    // Audiomix: read the Customize choices here so Home redraws when one changes.
    com.music.bitchord.ui.Customize.all.values.forEach { it.collectAsState().value }
    HomeFilter.chosen.collectAsState().value
    val homeLayoutState = com.music.bitchord.ui.Customize.homeLayout.value
    // Audiomix: a chosen Home design draws the top of Home in its own layout.
    val homeDesign = com.music.bitchord.ui.HomeDesigns.rememberActive()
    // Top Picks' pictures and motion wait for the feed — see LocalArtworkImages.
    val feedReady = state !is UiState.Loading
    CompositionLocalProvider(
        LocalArtworkMotion provides (artworkMotion && feedReady),
        LocalArtworkImages provides feedReady,
    ) {
    // The loops also hold still while the feed is being scrolled — see
    // LocalArtworkScrolling for why that is asked rather than provided.
    PausedWhileScrolling(listState) {

    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
    ) {
        // Audiomix: a soft wash in the playing cover's colour behind the top of Home.
        if (com.music.bitchord.ui.Customize.appLook.value == 4 && homeDesign == null && onPlaySongs != null) {
            val custom = com.music.bitchord.ui.Customize
            val adult = custom.hideAdult.value == 1
            fun List<Song>.clean() = com.music.bitchord.data.ContentFilter.songs(this)
            SpotifyHomePage(
                listState = listState,
                bottomPadding = contentPadding.calculateBottomPadding(),
                refreshing = refreshing,
                // What you played yourself is not a suggestion, so Recents is left as it is.
                feed = (state as? UiState.Success)?.data.orEmpty().withoutAdult(adult).flatMap { shelf ->
                    val t = shelf.title.lowercase()
                    if ("recent" in t || "listen again" in t || "keep listening" in t) listOf(shelf)
                    else com.music.bitchord.data.ContentFilter.shelves(listOf(shelf))
                },
                pool = aiMixSongs.orEmpty().clean(),
                picks = aiPicks.orEmpty().clean(),
                newReleases = deckSongs.clean(),
                newToYou = (newToYou(aiMixSongs, yearInMusic) + aiMixSongs.orEmpty()).distinctBy { it.videoId }.clean(),
                yearInMusic = yearInMusic,
                listenerName = listenerName,
                signedIn = signedIn,
                avatarUrl = header.avatarUrl,
                onProfile = header.onProfile,
                headerExtra = header.extra,
                onItemClick = onItemClick,
                onItemLongPress = onItemLongPress,
                onPlaySongs = onPlaySongs,
                onShowRecents = header.onShowRecents,
                signIn = if (!signedIn && onSignIn != null) {
                    { SignInBanner(onSignIn = onSignIn, modifier = Modifier.padding(bottom = 16.dp), motion = false) }
                } else null,
                yearCard = if (custom.showYear.value == 1 && yearInMusic != null && yearInMusic.songList.isNotEmpty() && onYearClick != null) {
                    { YearInMusicCard(yearInMusic, onYearClick, currentSong, isPlaying, yearPlayer, onOpenPlayer) }
                } else null,
            )
        } else {
        com.music.bitchord.ui.components.TimeOfDaySky(listState, currentSong?.thumbnailUrl)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // The heading sits higher than the other tabs' first row: pull the
            // whole feed up by [HOME_TITLE_LIFT] with it.
            contentPadding = if (title != null) {
                PaddingValues(
                    top = (contentPadding.calculateTopPadding() - HOME_TITLE_LIFT).coerceAtLeast(0.dp),
                    bottom = contentPadding.calculateBottomPadding(),
                )
            } else {
                contentPadding
            },
        ) {
            val designCard = com.music.bitchord.ui.Customize.hdCard.value
            if (homeDesign != null && designCard != 2 && designCard != 3) {
                item(key = "design-top") {
                    val picks = aiPicks?.takeIf { it.isNotEmpty() } ?: aiMixSongs?.takeIf { it.isNotEmpty() }
                        ?: yearInMusic?.songList?.mapNotNull { it.song }.orEmpty()
                    val playPicks: ((Int) -> Unit)? = when {
                        !aiPicks.isNullOrEmpty() && onAiPickPlay != null -> onAiPickPlay
                        !aiMixSongs.isNullOrEmpty() && onAiMixPlay != null -> onAiMixPlay
                        onPlaySongs != null && picks.isNotEmpty() -> { i: Int -> onPlaySongs(picks, i) }
                        else -> null
                    }
                    DesignHomeTop(
                        homeDesign,
                        DesignHomeData(
                            year = yearInMusic, current = currentSong, isPlaying = isPlaying, player = yearPlayer,
                            picks = picks, onPlayPicks = playPicks, onOpenPlayer = onOpenPlayer, onOpenYear = onYearClick,
                            onPlaySongs = onPlaySongs, onOpenArtist = onOpenArtist, name = listenerName,
                            newSongs = deckSongs.ifEmpty { newToYou(aiMixSongs, yearInMusic) },
                            newYears = deckYears,
                            onPlayNew = if (deckSongs.isNotEmpty()) onDeckPlay else onAiMixPlay?.let { play ->
                                { i: Int ->
                                    val pick = newToYou(aiMixSongs, yearInMusic).getOrNull(i)
                                    val at = aiMixSongs.orEmpty().indexOfFirst { it.videoId == pick?.videoId }
                                    play(at.coerceAtLeast(0))
                                }
                            },
                            onMoreNew = if (deckSongs.isNotEmpty()) onDeckMore else onAiMixRefresh,
                            onWarmNew = if (deckSongs.isNotEmpty()) onDeckWarm else null,
                        ),
                    )
                }
            }
            if (homeDesign != null && designCard != 2 && designCard != 3) {
            } else if (homeDesign != null) {
                // The design's top is switched off in Settings; nothing in its place.
            } else if (com.music.bitchord.ui.Customize.appLook.value == 1) {
                item(key = "spotify-chips") { SpotifyChips() }
            } else if (com.music.bitchord.ui.Customize.appLook.value == 4) {
                // Spotify's Home opens on its chips, with no heading above them.
            } else if (title != null && com.music.bitchord.ui.Customize.showGreeting.value == 1) {
                item { HomeTitle(title, replayYear) }
            }
            // Audiomix: Spotify's chips, quick grid and "Made for you", in Home's own colours.
            val spotifyParts = com.music.bitchord.ui.Customize.appLook.value != 1
            val homeFilter = HomeFilter.chosen.value
            val feedShelves = (state as? UiState.Success)?.data.orEmpty()
            if (spotifyParts) {
                item(key = "home-chips") { HomeFilterChips() }
                if (homeFilter <= 1) {
                    item(key = "home-quick") {
                        HomeQuickGrid(aiMixSongs.orEmpty() + deckSongs, onItemClick, onPlaySongs)
                    }
                    if (onPlaySongs != null) {
                        val mixes = buildHomeMixes(aiPicks.orEmpty() + aiMixSongs.orEmpty() + deckSongs)
                        item(key = "home-made-for-you") { MadeForYouRow(mixes, onPlaySongs) }
                    }
                }
                if (homeFilter == 4 && onPlaySongs != null) {
                    item(key = "home-new") { NewToYouList(aiMixSongs.orEmpty() + deckSongs + aiPicks.orEmpty(), onPlaySongs) }
                }
                if (onPlaySongs != null && (homeFilter == 0 || homeFilter == 2)) {
                    item(key = "home-podcasts") {
                        SpokenShelf("Episodes you might like", "podcast full episode", if (homeFilter == 2) 10 else 3, onPlaySongs)
                    }
                }
                if (onPlaySongs != null && (homeFilter == 0 || homeFilter == 3)) {
                    item(key = "home-audiobooks") {
                        SpokenShelf("Audiobooks for you", "full audiobook", if (homeFilter == 3) 10 else 3, onPlaySongs)
                    }
                }
            }
            if (!signedIn && onSignIn != null) {
                item {
                    // Read in this item, so a scroll starting or ending
                    // recomposes the banner alone.
                    SignInBanner(
                        onSignIn = onSignIn,
                        modifier = Modifier.padding(bottom = 8.dp),
                        motion = LocalArtworkMotion.current && !listState.isScrollInProgress,
                    )
                }
            }
            val custom = com.music.bitchord.ui.Customize
            val homeLayoutMode = if (homeDesign != null) com.music.bitchord.ui.HomeDesigns.sectionsFor(homeDesign.design) else if (custom.appLook.value == 1 || custom.appLook.value == 3 || custom.appLook.value == 4) 4 else homeLayoutState
            if (homeFilter <= 1 && (if (homeDesign == null) custom.showYear.value == 1 else designCard == 1 || designCard == 2) && yearInMusic != null && onYearClick != null) {
                item(key = "year-in-music") {
                    // Swipe it sideways to put it away; it comes back from Settings.
                    val swipe = remember { androidx.compose.animation.core.Animatable(0f) }
                    val swipeScope = rememberCoroutineScope()
                    var cardWidth by remember { mutableStateOf(1f) }
                    val autoOn by custom.cardAuto.collectAsState()
                    val autoSecs by custom.cardAutoSecs.collectAsState()
                    androidx.compose.runtime.LaunchedEffect(autoOn, autoSecs) {
                        if (autoOn != 1) return@LaunchedEffect
                        while (true) {
                            kotlinx.coroutines.delay(autoSecs.coerceIn(3, 30) * 1000L)
                            if (swipe.isRunning) continue
                            // Slide this card out to the left, the next one in from the right.
                            swipe.animateTo(-cardWidth, androidx.compose.animation.core.tween(380))
                            custom.yearCard.value = SlideOrder.step(custom.yearCard.value, 1)
                            swipe.snapTo(cardWidth * 0.5f)
                            swipe.animateTo(0f, androidx.compose.animation.core.tween(380))
                        }
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .onSizeChanged { cardWidth = it.width.toFloat().coerceAtLeast(1f) }
                            .graphicsLayer {
                                translationX = swipe.value
                                alpha = (1f - kotlin.math.abs(swipe.value) / cardWidth).coerceIn(0f, 1f)
                            }
                            .pointerInput(Unit) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        swipeScope.launch {
                                            if (kotlin.math.abs(swipe.value) > cardWidth * 0.30f) {
                                                val dir = if (swipe.value > 0) 1 else -1
                                                swipe.animateTo(dir * cardWidth, androidx.compose.animation.core.tween(170))
                                                if (custom.widgetSwipe.value == 1) {
                                                    // Next card in, from the side it was swiped towards.
                                                    custom.yearCard.value = SlideOrder.step(custom.yearCard.value, if (dir < 0) 1 else -1)
                                                    swipe.snapTo(-dir * cardWidth * 0.5f)
                                                    swipe.animateTo(0f, androidx.compose.animation.core.tween(240))
                                                } else {
                                                    swipe.animateTo(0f)
                                                }
                                            } else {
                                                swipe.animateTo(0f)
                                            }
                                        }
                                    },
                                    onDragCancel = { swipeScope.launch { swipe.animateTo(0f) } },
                                ) { _, delta -> if (custom.widgetSwipe.value == 1) swipeScope.launch { swipe.snapTo(swipe.value + delta) } }
                            },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        YearInMusicCard(yearInMusic, onYearClick, currentSong, isPlaying, yearPlayer, onOpenPlayer)
                    }
                }
            }
            if (onDjHost != null && custom.djHostShow.value == 1) {
                item(key = "dj-host") {
                    DjHostCard(on = djHostOn, phase = djHostPhase, onClick = onDjHost, onMic = onDjHostMic)
                }
            }
            // With a design on, its sections show the AI picks (or the Song Mix when there are none),
            // so the shelf they came from is not shown a second time.
            val designUsesPicks = homeDesign != null && designCard != 2 && designCard != 3 && !aiPicks.isNullOrEmpty()
            val designUsesMix = homeDesign != null && designCard != 2 && designCard != 3 && aiPicks.isNullOrEmpty() && !aiMixSongs.isNullOrEmpty()
            if (homeFilter <= 1 && !designUsesPicks && onAiPickPlay != null && !aiPicks.isNullOrEmpty() && custom.showPicks.value == 1) {
                item(key = "ai-picks") { AiPicksShelf(aiPicks, onAiPickPlay, currentSong, isPlaying) }
            }
            if (homeFilter <= 1 && !designUsesMix && onAiMixPlay != null && custom.showSongMix.value == 1) {
                item(key = "ai-mix") {
                    AiMixShelf(
                        songs = aiMixSongs,
                        loading = aiMixLoading,
                        note = aiMixNote,
                        onPlay = onAiMixPlay,
                        onRefresh = onAiMixRefresh,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                    )
                }
            }
            if (onTopPickClick != null) {
                when {
                    !topPicks.isNullOrEmpty() -> item(key = "top-picks") {
                        TopPicksShelf(
                            picks = topPicks,
                            listenerName = listenerName,
                            onClick = onTopPickClick,
                            onLongPress = onTopPickLongPress,
                        )
                    }
                    topPicks == null && topPicksLoading -> topPicksSkeleton()
                }
            }
            when (state) {
                is UiState.Loading -> {
                    if (recentlyPlayedLoading) {
                        recentlyPlayedSkeleton()
                    }
                    feedSkeleton()
                }
                is UiState.Error -> item {
                    MessageState(state.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
                }
                is UiState.Success -> {
                    if (recentlyPlayedLoading) {
                        recentlyPlayedSkeleton()
                    }
                    itemsIndexedShelves(
                        // Audiomix: our own AI Song Mix stands in for YouTube's "Song mixes".
                        shelves = state.data.withoutAdult(custom.hideAdult.value == 1).filterNot { shelf ->
                            val t = shelf.title.trim().lowercase()
                            // A shelf that is mostly the songs the design already shows at the top is left out.
                            val designIds = if (homeDesign == null) emptySet() else
                                (aiPicks.orEmpty() + aiMixSongs.orEmpty() + yearInMusic?.songList?.mapNotNull { it.song }.orEmpty()).map { it.videoId }.toSet()
                            val ids = shelf.items.mapNotNull { it.videoId }
                            if (designIds.isNotEmpty() && ids.isNotEmpty() && ids.count { it in designIds } * 2 >= ids.size) return@filterNot true
                            // The chips: Music hides podcasts, Podcasts shows only them, New to you hides the feed.
                            if (spotifyParts && homeFilter == 1 && HomeFilter.isPodcast(shelf)) return@filterNot true
                            if (spotifyParts && homeFilter == 2 && !HomeFilter.isPodcast(shelf)) return@filterNot true
                            if (spotifyParts && homeFilter >= 3) return@filterNot true
                            // Spotify has no YouTube-only sections: no videos, live sets or listening together.
                            if (custom.appLook.value == 4 && isYouTubeOnlyShelf(t)) return@filterNot true
                            (onAiMixPlay != null && t == "song mixes") ||
                                (custom.showRecents.value == 0 && t.contains("recent")) ||
                                (custom.showListenAgain.value == 0 && t.contains("listen again")) ||
                                t in homeHidden
                        }.sortedByDescending { homeOrder[it.title.trim().lowercase()] ?: 0 },
                        onMoodClick = null /* Audiomix: Find Your Mood was removed from the app */,
                        onMoodsShowAll = onMoodsShowAll,
                        onItemClick = onItemClick,
                        onItemLongPress = onItemLongPress,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        layoutMode = homeLayoutMode,
                    )
                    if (loadingMore) feedMoreSkeleton()
                }
            }
        }
        }
    }

    }
    }

    if (onLoadMore != null && state is UiState.Success) {
        val loadMore by rememberUpdatedState(onLoadMore)
        // Re-checked on every layout change, rather than on the rising edge of
        // "the tail is in view". A page that appends only a shelf or two leaves
        // the list still near its end, so an edge-triggered effect would never
        // fire a second time: the feed dead-ended at the bottom with no
        // skeleton and no request in flight to explain it. Restarting on
        // [loadingMore] re-checks the moment a page settles, so the next one is
        // asked for while the tail is still on screen to show it loading.
        LaunchedEffect(listState, loadingMore) {
            snapshotFlow {
                val layout = listState.layoutInfo
                (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) to layout.totalItemsCount
            }.collect { (lastVisible, total) ->
                if (!loadingMore && total > 0 && lastVisible >= total - 3) loadMore()
            }
        }
    }
}

/** Recents mirrors the artist page's top-tracks pager; other shelves use square cards. */
private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexedShelves(
    shelves: List<HomeShelf>,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
    onMoodClick: ((TopPickMood, String) -> Unit)? = null,
    onMoodsShowAll: () -> Unit = {},
    layoutMode: Int = 0,
) {
    shelves.forEachIndexed { index, shelf ->
        // Find Your Mood follows the lead shelf, as on Apple Music's Home.
        if (index == 1 && onMoodClick != null) {
            item(key = "find-your-mood") { FindYourMoodShelf(onMoodClick, onMoodsShowAll) }
        }
        item(key = shelf.title + index) {
          com.music.bitchord.ui.components.HoldMenu(
            title = shelf.title,
            topBand = 64.dp,
            actions = {
                listOf(
                    com.music.bitchord.ui.components.HoldAction("Hide this section", icon = androidx.compose.material.icons.Icons.Rounded.VisibilityOff) { com.music.bitchord.ui.HomeEdits.hide(shelf.title) },
                    com.music.bitchord.ui.components.HoldAction("Move to the top", icon = androidx.compose.material.icons.Icons.Rounded.VerticalAlignTop) { com.music.bitchord.ui.HomeEdits.toTop(shelf.title) },
                    com.music.bitchord.ui.components.HoldAction("Move to the bottom", icon = androidx.compose.material.icons.Icons.Rounded.VerticalAlignBottom) { com.music.bitchord.ui.HomeEdits.toBottom(shelf.title) },
                    com.music.bitchord.ui.components.HoldAction("Rearrange sections…", icon = androidx.compose.material.icons.Icons.Rounded.SwapVert) { com.music.bitchord.ui.HomeEdits.rearranging.value = true },
                ) + if (com.music.bitchord.ui.HomeEdits.hidden.value.isNotEmpty()) {
                    listOf(com.music.bitchord.ui.components.HoldAction("Show hidden sections (${com.music.bitchord.ui.HomeEdits.hidden.value.size})", icon = androidx.compose.material.icons.Icons.Rounded.Visibility) { com.music.bitchord.ui.HomeEdits.showAll() })
                } else emptyList()
            },
          ) {
            val openItem: (ShelfItem) -> Unit = { item -> onItemClick(item, shelf.title) }
            // Listen again and Quick picks are lists on the web player, as
            // Recents is here: one pager for all three.
            if (layoutMode == 4) {
                if (index == 0 && com.music.bitchord.ui.Customize.appLook.value == 1) {
                    SpotifyQuickGrid(shelf.items, openItem, onItemLongPress)
                } else {
                    SpotifyShelf(shelf, openItem, onItemLongPress)
                }
            } else if (layoutMode == 3) {
                HomeTiles(
                    title = shelf.title,
                    subtitle = shelf.subtitle,
                    tiles = shelf.items.map { it.title to it.thumbnailUrl },
                    onClick = { i -> shelf.items.getOrNull(i)?.let(openItem) },
                    onLongPress = onItemLongPress?.let { lp -> { i -> shelf.items.getOrNull(i)?.let(lp) } },
                )
            } else if (layoutMode == 1 || (layoutMode == 0 && (shelf.layout == ShelfLayout.LIST ||
                (index == 0 && shelf.title.equals(RECENTS_TITLE, ignoreCase = true))))
            ) {
                RecentShelf(
                    shelf = shelf,
                    onItemClick = openItem,
                    onItemLongPress = onItemLongPress,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                )
            } else {
                Shelf(
                    shelf = shelf,
                    onItemClick = openItem,
                    onItemLongPress = onItemLongPress,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                )
            }
          }
        }
    }
}

/** The same four-rows-per-page treatment used by an artist's Top songs. */
@Composable
private fun RecentShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    if (com.music.bitchord.ui.Customize.songStyle.value == 1) {
        // Audiomix: song lists as big cards, two across.
        Column(Modifier.padding(bottom = 26.dp)) {
            RecentSectionHeader(title = localizeShelfTitle(shelf.title), subtitle = localizeShelfSubtitle(shelf.subtitle))
            ShelfRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(shelf.items) { item ->
                    ShelfCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        modifier = Modifier.width(fittedWidth(200.dp)),
                    )
                }
            }
        }
        return
    }
    Column(Modifier.padding(bottom = 26.dp)) {
        RecentSectionHeader(title = localizeShelfTitle(shelf.title), subtitle = localizeShelfSubtitle(shelf.subtitle))
        val isCurrentItem = shelf.items.playingItemMatcher(currentSong)
        BoxWithConstraints {
            val columnWidth = trackColumnWidth(maxWidth)
            ShelfRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(shelf.items.chunked(RECENT_TRACKS_PER_COLUMN)) { column ->
                    Column(Modifier.width(columnWidth)) {
                        column.forEach { item ->
                            RecentTrackRow(
                                item = item,
                                onClick = { onItemClick(item) },
                                onLongPress = onItemLongPress?.let { { it(item) } },
                                isCurrent = isCurrentItem(item),
                                isPlaying = isCurrentItem(item) && isPlaying,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentSectionHeader(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp)
            .fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecentTrackRow(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    isCurrent: Boolean,
    isPlaying: Boolean,
) {
    com.music.bitchord.ui.components.WarmOnScreen(item.videoId)
    com.music.bitchord.ui.podcasts.WarmWhileShown(item.videoId)
    CompactTrackRow(
        title = item.title,
        subtitle = item.subtitle,
        thumbnailUrl = item.thumbnailUrl,
        onClick = onClick,
        onLongPress = onLongPress,
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        isVideo = item.isVideo,
    )
}

/**
 * One row of Recents' four-to-a-column pager. Public so the desktop artist page
 * can list its top songs the same way.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactTrackRow(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    /** A music video: its thumbnail at 16:9 rather than squared off. */
    isVideo: Boolean = false,
    markId: String? = null,
) {
    com.music.bitchord.ui.components.WarmOnScreen(markId)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress, markId = markId)
            .contextClick(onLongPress)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.trackArtSize(48.dp, isVideo)) {
            AsyncImage(
                model = thumbnailUrl.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(com.music.bitchord.ui.coverShape(7.dp))
                    .thumbnailBorder(com.music.bitchord.ui.artCorner(7))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onLongPress != null) {
            RowMoreButton(onClick = onLongPress)
        }
    }
}

/**
 * Listen now's large heading, with the wordmark stacked above it.
 *
 * Only the home tab carries it — the top bar no longer shows the logo, so this
 * is where the app's mark lives. Its height is taken from the heading's own
 * font size rather than a fixed dp, so the two keep their proportion under the
 * system font scale.
 */
@Composable
private fun HomeTitle(
    title: String,
    replayYear: ReplayYearBadge? = null,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.displayLarge
    val logoHeight = with(LocalDensity.current) { (style.fontSize * LOGO_TO_FONT).toDp() }
    Column(modifier = modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp)) {
        // The wordmark, and the year story's button right after it when there
        // is a year to tell. Sized off the wordmark so the two keep their
        // proportion under the system font scale.
        Row(
            modifier = Modifier.padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_logo),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .height(logoHeight)
                    .aspectRatio(LOGO_ASPECT),
            )
            if (replayYear != null) {
                Spacer(Modifier.width(14.dp))
                ReplayYearButton(replayYear, height = logoHeight * 0.68f)
            }
        }
        // "Listen now" is hidden for now; the wordmark above stays.
        // Text(
        //     text = title,
        //     style = style,
        //     color = MaterialTheme.colorScheme.onBackground,
        // )
    }
}

/** The wordmark's height against the heading's font size. */
private const val LOGO_TO_FONT = 0.9f

/** ic_logo's viewport, 730 x 484. */
private const val LOGO_ASPECT = 327f / 300f

/**
 * Shared by the home feed, Explore and Library so headings line up across tabs.
 *
 * [onShowAll] is only ever set on Library, whose rows stop at five cards
 * rather than running the shelf's whole length — see [LibraryGridShelf].
 * Home and Explore never pass it, so their heading is unchanged.
 */
@Composable
internal fun SectionHeader(title: String, subtitle: String = "", onShowAll: (() -> Unit)? = null) {
    val displayTitle = localizeShelfTitle(title)
    val displaySubtitle = localizeShelfSubtitle(subtitle)
    Row(
        modifier = Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
            val serifTitle = design != null && design.layout in setOf(0, 5, 9, 10, 14, 18)
            val capsTitle = design != null && design.layout in setOf(4, 7, 16)
            Text(
                text = if (capsTitle) displayTitle.uppercase() else displayTitle,
                style = if (capsTitle) MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp) else MaterialTheme.typography.titleMedium,
                fontFamily = if (serifTitle) androidx.compose.ui.text.font.FontFamily.Serif else null,
                fontWeight = if (design != null && !capsTitle) FontWeight.Bold else null,
                color = if (capsTitle) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (displaySubtitle.isNotBlank()) {
                Text(
                    text = displaySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onShowAll != null) {
            Text(
                text = stringResource(Res.string.show_all),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable(onClick = onShowAll)
                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}
@Composable
internal fun localizeShelfTitle(title: String): String {
    val trimmed = title.trim()
    // Audiomix: on the default look every section carries Spotify's name for it.
    if (com.music.bitchord.ui.Customize.appLook.value == 4) spotifyShelfName(trimmed)?.let { return it }
    return when {
        trimmed.equals("Recents", ignoreCase = true) ||
            trimmed.equals("Recently played", ignoreCase = true) ||
            trimmed.equals("Gần đây", ignoreCase = true) ||
            trimmed.equals("最近", ignoreCase = true) ->
            stringResource(Res.string.shelf_recents)
        trimmed.equals("Playlists", ignoreCase = true) ||
            trimmed.equals("Danh sách phát", ignoreCase = true) ||
            trimmed.equals("再生リスト", ignoreCase = true) ->
            stringResource(Res.string.playlists)
        trimmed.equals("Albums", ignoreCase = true) ||
            trimmed.equals("Album", ignoreCase = true) ||
            trimmed.equals("アルバム", ignoreCase = true) ->
            stringResource(Res.string.albums)
        trimmed.equals("Artists", ignoreCase = true) ||
            trimmed.equals("Nghệ sĩ", ignoreCase = true) ||
            trimmed.equals("アーティスト", ignoreCase = true) ->
            stringResource(Res.string.artists)
        trimmed.equals("Subscriptions", ignoreCase = true) ||
            trimmed.equals("Đã đăng ký", ignoreCase = true) ||
            trimmed.equals("登録チャンネル", ignoreCase = true) ->
            stringResource(Res.string.subscriptions)
        trimmed.equals("Trending community playlists", ignoreCase = true) ||
            trimmed.equals("Danh sách phát cộng đồng thịnh hành", ignoreCase = true) ||
            trimmed.equals("Danh sách phát thịnh hành trong cộng đồng người dùng", ignoreCase = true) ||
            trimmed.equals("急上昇のコミュニティ再生リスト", ignoreCase = true) ->
            stringResource(Res.string.shelf_trending_community_playlists)
        trimmed.equals("Featured playlists for you", ignoreCase = true) ||
            trimmed.equals("Danh sách phát đề xuất cho bạn", ignoreCase = true) ||
            trimmed.equals("Danh sách phát nổi bật dành cho bạn", ignoreCase = true) ||
            trimmed.equals("おすすめの再生リスト", ignoreCase = true) ->
            stringResource(Res.string.shelf_featured_playlists_for_you)
        trimmed.equals("Quick picks", ignoreCase = true) ||
            trimmed.equals("Lựa chọn nhanh", ignoreCase = true) ||
            trimmed.equals("Chọn nhanh đài phát", ignoreCase = true) ||
            trimmed.equals("クイック ミックス", ignoreCase = true) ->
            stringResource(Res.string.shelf_quick_picks)
        trimmed.equals("Listen again", ignoreCase = true) ||
            trimmed.equals("Nghe lại", ignoreCase = true) ||
            trimmed.equals("もう一度聴く", ignoreCase = true) ->
            stringResource(Res.string.shelf_listen_again)
        trimmed.equals("Mixed for you", ignoreCase = true) ||
            trimmed.equals("Dành riêng cho bạn", ignoreCase = true) ||
            trimmed.equals("ミックス", ignoreCase = true) ->
            stringResource(Res.string.shelf_mixed_for_you)
        trimmed.startsWith("Similar to", ignoreCase = true) -> {
            val rest = trimmed.substring(10).trim()
            stringResource(Res.string.shelf_similar_to, rest)
        }
        trimmed.startsWith("Tương tự như", ignoreCase = true) -> {
            val rest = trimmed.substring(12).trim()
            stringResource(Res.string.shelf_similar_to, rest)
        }
        trimmed.equals("Forgotten favorites", ignoreCase = true) ||
            trimmed.equals("Giai điệu quen thuộc", ignoreCase = true) ||
            trimmed.equals("よく聴いたお気に入りの曲", ignoreCase = true) ->
            stringResource(Res.string.shelf_forgotten_favorites)
        trimmed.equals("Recommended music videos", ignoreCase = true) ||
            trimmed.equals("Video âm nhạc đề xuất", ignoreCase = true) ||
            trimmed.equals("おすすめのミュージック ビデオ", ignoreCase = true) ->
            stringResource(Res.string.shelf_recommended_music_videos)
        trimmed.equals("From your library", ignoreCase = true) ||
            trimmed.equals("Từ thư viện của bạn", ignoreCase = true) ||
            trimmed.equals("ライブラリから", ignoreCase = true) ->
            stringResource(Res.string.shelf_from_your_library)
        trimmed.equals("Charts", ignoreCase = true) ||
            trimmed.equals("Bảng xếp hạng", ignoreCase = true) ||
            trimmed.equals("チャート", ignoreCase = true) ->
            stringResource(Res.string.shelf_charts)
        trimmed.equals("New releases", ignoreCase = true) ||
            trimmed.equals("Bản phát hành mới", ignoreCase = true) ||
            trimmed.equals("最新リリース", ignoreCase = true) ->
            stringResource(Res.string.shelf_new_releases)
        trimmed.equals("Top music videos", ignoreCase = true) ||
            trimmed.equals("Video âm nhạc hàng đầu", ignoreCase = true) ||
            trimmed.equals("人気のミュージック ビデオ", ignoreCase = true) ->
            stringResource(Res.string.shelf_top_music_videos)
        trimmed.equals("For you", ignoreCase = true) ||
            trimmed.equals("Dành cho bạn", ignoreCase = true) ||
            trimmed.equals("あなたへのおすすめ", ignoreCase = true) ->
            stringResource(Res.string.shelf_for_you)
        trimmed.equals("Hits today", ignoreCase = true) ||
            trimmed.equals("Today's Hits", ignoreCase = true) ||
            trimmed.equals("Bản hit hôm nay", ignoreCase = true) ||
            trimmed.equals("今日のヒット曲", ignoreCase = true) ->
            stringResource(Res.string.shelf_hits_today)
        trimmed.equals("Artists on the rise", ignoreCase = true) ||
            trimmed.equals("Nghệ sĩ đang lên", ignoreCase = true) ->
            stringResource(Res.string.shelf_artists_on_the_rise)
        trimmed.equals("Concerts", ignoreCase = true) ||
            trimmed.equals("Buổi hòa nhạc", ignoreCase = true) ||
            trimmed.equals("コンサート", ignoreCase = true) ->
            stringResource(Res.string.shelf_concerts)
        trimmed.startsWith("Shorts", ignoreCase = true) ||
            trimmed.equals("Shorts nổi bật", ignoreCase = true) ||
            trimmed.equals("ショート", ignoreCase = true) ->
            stringResource(Res.string.shelf_shorts)
        trimmed.equals("Trending", ignoreCase = true) ||
            trimmed.equals("Thịnh hành", ignoreCase = true) ||
            trimmed.equals("急上昇", ignoreCase = true) ->
            stringResource(Res.string.shelf_trending)
        else -> title
    }
}
@Composable
internal fun localizeShelfSubtitle(subtitle: String): String {
    val trimmed = subtitle.trim()
    return when {
        trimmed.equals("TOP TUNES RIGHT NOW", ignoreCase = true) ||
            trimmed.equals("Top tunes right now", ignoreCase = true) ||
            trimmed.equals("Giai điệu hàng đầu hiện nay", ignoreCase = true) ||
            trimmed.equals("注目の曲", ignoreCase = true) ->
            stringResource(Res.string.shelf_top_tunes_right_now)
        trimmed.equals("From the community", ignoreCase = true) ||
            trimmed.equals("Từ cộng đồng", ignoreCase = true) ||
            trimmed.equals("コミュニティより", ignoreCase = true) ->
            stringResource(Res.string.shelf_from_the_community)
        trimmed.equals("YouTube Charts", ignoreCase = true) ||
            trimmed.equals("Bảng xếp hạng YouTube", ignoreCase = true) ||
            trimmed.equals("YouTube チャート", ignoreCase = true) ->
            stringResource(Res.string.shelf_youtube_charts)
        else -> subtitle
    }
}

@Composable
internal fun localizeCardSubtitle(subtitle: String): String {
    if (subtitle.isBlank()) return subtitle
    val delimiter = " • "
    val parts = subtitle.split(delimiter).let { all ->
        if (com.music.bitchord.ui.Customize.appLook.value != 4) all
        // Spotify shows who made it, not YouTube's view counts, nor "YouTube Music".
        else all.filterNot { p -> val l = p.lowercase(); "view" in l || "subscriber" in l || "youtube" in l || "plays" in l }
            .ifEmpty { all.take(1) }
    }
    val songLabel = stringResource(Res.string.shelf_song_item)
    val singleLabel = stringResource(Res.string.shelf_single)
    val chartLabel = stringResource(Res.string.shelf_chart)
    val playlistLabel = stringResource(Res.string.playlist)
    val localizedParts = parts.map { part ->
        val trimmed = part.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        when {
            trimmed.equals("Song", ignoreCase = true) || trimmed.equals("Titre", ignoreCase = true) ||
                trimmed.equals("Bài hát", ignoreCase = true) || trimmed.equals("曲", ignoreCase = true) -> songLabel
            trimmed.equals("Single", ignoreCase = true) || trimmed.equals("Đĩa đơn", ignoreCase = true) ||
                trimmed.equals("シングル", ignoreCase = true) -> singleLabel
            trimmed.equals("Chart", ignoreCase = true) || trimmed.equals("Bảng xếp hạng", ignoreCase = true) ||
                trimmed.equals("チャート", ignoreCase = true) -> chartLabel
            trimmed.equals("Playlist", ignoreCase = true) || trimmed.equals("Danh sách phát", ignoreCase = true) ||
                trimmed.equals("再生リスト", ignoreCase = true) -> playlistLabel
            lower.endsWith(" views") || lower.endsWith(" view") || lower.endsWith(" lượt xem") ||
                lower.endsWith(" 回視聴") || lower.endsWith("回視聴") -> {
                val count = trimmed.substringBeforeLast(' ', "").trim()
                if (count.any { it.isDigit() }) stringResource(Res.string.card_views_format, count) else part
            }
            lower.endsWith(" plays") || lower.endsWith(" play") || lower.endsWith(" lượt phát") ||
                lower.endsWith(" 回再生") || lower.endsWith("回再生") -> {
                val count = trimmed.substringBeforeLast(' ', "").trim()
                if (count.any { it.isDigit() }) stringResource(Res.string.card_plays_format, count) else part
            }
            lower.endsWith(" songs") || lower.endsWith(" song") || lower.endsWith(" bài hát") ||
                lower.endsWith(" 曲") || lower.endsWith("曲") -> {
                val count = trimmed.substringBeforeLast(' ', "").trim()
                if (count.any { it.isDigit() }) stringResource(Res.string.card_songs_format, count) else part
            }
            else -> part
        }
    }
    return localizedParts.joinToString(delimiter)
}

/**
 * [leadingCard] rides at the head of the row, ahead of the content — the
 * Library tab's "New playlist" tile, which belongs among the playlists rather
 * than in a bar somewhere above them. [onItemLongPress] opens the album /
 * playlist menu, and is null only where a card points at something with no
 * track list behind it to act on.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Shelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)? = null,
    leadingCard: (@Composable () -> Unit)? = null,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
) {
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeader(shelf.title, shelf.subtitle)
        val isCurrentItem = shelf.items.playingItemMatcher(currentSong)
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leadingCard?.let { card -> item(key = "leading") { card() } }
            items(shelf.items) { item ->
                if (shelf.layout == ShelfLayout.VIDEO) {
                    VideoShelfCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        isCurrent = isCurrentItem(item),
                        isPlaying = isCurrentItem(item) && isPlaying,
                    )
                } else {
                    ShelfCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        isCurrent = isCurrentItem(item),
                        isPlaying = isCurrentItem(item) && isPlaying,
                    )
                }
            }
        }
    }
}

/**
 * A music video, as the web player lays one out: the thumbnail at its own
 * 16:9 rather than cropped into a square, the title and credit under it. About
 * as tall as the square cards, so a video shelf sits in the feed's rhythm.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoShelfCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier.width(fittedWidth(VIDEO_CARD_WIDTH)),
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    titleColor: Color = MaterialTheme.colorScheme.onBackground,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    com.music.bitchord.ui.components.WarmOnScreen(item.videoId)
    com.music.bitchord.ui.podcasts.WarmWhileShown(item.videoId)
    Column(
        modifier = modifier
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress, markId = item.videoId)
            .contextClick(onLongPress),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(VIDEO_ASPECT)
                .clip(com.music.bitchord.ui.coverShape(12.dp))
                .thumbnailBorder(com.music.bitchord.ui.artCorner(12))
                .background(placeholderColor),
        ) {
            AsyncImage(
                // Video stills are not resizable googleusercontent art; the
                // largest the row listed is already about card size.
                model = item.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = localizeCardSubtitle(item.subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A music video's frame, or a square one when the listener asked for that — see [VideoThumbnails]. */
val VIDEO_ASPECT: Float get() = 1f

/** Wide enough that a 16:9 card stands about as tall as a square [SHELF_CARD_WIDTH] one. */
val VIDEO_CARD_WIDTH: Dp get() = SHELF_CARD_WIDTH

/**
 * A card that isn't a thing yet — the dashed "New playlist" tile at the head
 * of the Library's playlist row, sized to sit in line with the covers beside
 * it rather than as a button bolted above them.
 */
@Composable
internal fun NewShelfCard(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(fittedWidth(SHELF_CARD_WIDTH)),
    /** A full-colour mark drawn in place of [icon], for a card that stands for a brand. */
    logo: DrawableResource? = null,
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(com.music.bitchord.ui.coverShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (logo != null) {
                // The mark is a disc with the bars cut out, so tinting it
                // leaves the bars clear: white on dark, black on light.
                Icon(
                    painter = painterResource(logo),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(44.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A device-folder card: mesh gradient in the folder's colours with its glyph
 * on top. One composable for local music, WebDAV and SMB rather than three
 * copies of the same box.
 */
@Composable
private fun ServiceCard(colors: List<Color>, trackKey: String, icon: ImageVector) {
    val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
    if (design != null) {
        DesignServiceCard(design, trackKey, icon)
        return
    }
    val palette = remember { MeshPalette(colors) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(com.music.bitchord.ui.coverShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        MeshGradientBackground(
            palette = palette,
            trackKey = trackKey,
            continuous = true,
            blurRadius = 24.dp,
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(40.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ShelfCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier.width(fittedWidth(SHELF_CARD_WIDTH)),
    /** Set on a Library playlist card that's in [AppSettings.pinnedPlaylists][com.music.bitchord.data.settings.AppSettings.pinnedPlaylists]. */
    isPinned: Boolean = false,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    com.music.bitchord.ui.components.WarmOnScreen(item.videoId)
    com.music.bitchord.ui.podcasts.WarmWhileShown(item.videoId)
    Column(
        modifier = modifier
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress, markId = item.videoId)
            .contextClick(onLongPress),
    ) {
        when (item.browseId) {
            "local:downloads" -> ServiceCard(
                colors = listOf(Color(0xFF1E3C72), Color(0xFF2A5298)),
                trackKey = "local:downloads",
                icon = com.music.bitchord.ui.AudiomixGlyphs.glyph("down0"),
            )
            "LM", "VLLM" -> ServiceCard(
                colors = listOf(Color(0xFFFF4F79), Color(0xFF8B5CF6)),
                trackKey = "liked",
                icon = com.music.bitchord.ui.AudiomixGlyphs.glyph("liked0"),
            )
            "local:all" -> ServiceCard(
                colors = listOf(Color(0xFF134E5E), Color(0xFF71B280)),
                trackKey = "local:all",
                icon = com.music.bitchord.ui.AudiomixGlyphs.glyph("folder0"),
            )
            "local:cache" -> ServiceCard(
                colors = listOf(Color(0xFF42275A), Color(0xFF734B6D)),
                trackKey = "local:cache",
                icon = com.music.bitchord.ui.AudiomixGlyphs.glyph("cache0"),
            )
            "local:webdav" -> ServiceCard(
                colors = listOf(Color(0xFF3A1C71), Color(0xFFD76D77)),
                trackKey = "local:webdav",
                icon = com.music.bitchord.ui.AudiomixGlyphs.glyph("cloud"),
            )
            "local:smb" -> ServiceCard(
                colors = listOf(Color(0xFF0F2027), Color(0xFF2C5364)),
                trackKey = "local:smb",
                icon = com.music.bitchord.ui.AudiomixGlyphs.glyph("network"),
            )
            else -> {
                val design = com.music.bitchord.ui.HomeDesigns.rememberActive()
                // Audiomix: with a design on, the covers sit in a soft card for designs that use cards.
                val framed = design != null && design.layout % 3 == 1
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (framed) {
                                Modifier.shadow(10.dp, com.music.bitchord.ui.appCorner(22), ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.12f))
                                    .clip(com.music.bitchord.ui.appCorner(22)).background(MaterialTheme.colorScheme.surfaceVariant).padding(7.dp)
                            } else Modifier,
                        )
                        .aspectRatio(1f)
                        .clip(com.music.bitchord.ui.coverShape(12.dp))
                        .thumbnailBorder(com.music.bitchord.ui.artCorner(12))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    if (item.thumbnailUrl.isNullOrBlank()) {
                        // Audiomix: a playlist with no cover gets a soft tile and a big mark of its own.
                        val tint = MaterialTheme.colorScheme.onSurfaceVariant
                        Box(
                            Modifier.fillMaxSize().background(
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(tint.copy(alpha = 0.10f), tint.copy(alpha = 0.22f)),
                                ),
                            ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                com.music.bitchord.ui.AudiomixGlyphs.glyph("playlist", 1.9f),
                                null,
                                tint = tint.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxSize(0.42f),
                            )
                        }
                    } else {
                        AsyncImage(
                            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isPinned) {
                Icon(
                    imageVector = com.music.bitchord.ui.icons.PrismGlyphs.Pin,
                    contentDescription = stringResource(Res.string.pinned),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            var titleFit by remember(item.title) { androidx.compose.runtime.mutableFloatStateOf(1f) }
            val titleStyle = MaterialTheme.typography.titleMedium
            Text(
                text = item.title,
                style = titleStyle.copy(fontSize = titleStyle.fontSize * titleFit),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (it.didOverflowWidth && titleFit > 0.74f) titleFit -= 0.06f },
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        val displaySubtitle = localizeCardSubtitle(item.subtitle)
        Text(
            text = displaySubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}


/**
 * Audiomix: the AI Mix shelf at the top of Home — new songs picked from the
 * listener's own history (see SmartMix in the app module), four to a page like
 * Recents, with Play and Refresh. Automix blends them as they play.
 */
@Composable
private fun AiMixShelf(
    songs: List<Song>?,
    loading: Boolean,
    note: String?,
    onPlay: (Int) -> Unit,
    onRefresh: () -> Unit,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    val gradient = androidx.compose.ui.graphics.Brush.linearGradient(
        listOf(Color(0xFF6D28D9), Color(0xFFDB2777), Color(0xFFF59E0B)),
    )
    Column(Modifier.padding(bottom = 26.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFDB2777),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Song Mix",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    text = if (loading && songs.isNullOrEmpty()) "Learning your taste and finding new songs…" else "New songs for you, mixed by AI",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (loading && songs.isNullOrEmpty()) {
                androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                )
            }
        }
        val mixMode = com.music.bitchord.ui.Customize.homeLayout.collectAsState().value
        val mixCards = if (mixMode == 0) com.music.bitchord.ui.Customize.songStyle.value == 1 else mixMode == 2
        when {
            !songs.isNullOrEmpty() && mixMode == 3 -> HomeTilesBody(
                tiles = songs.map { it.title to it.thumbnailUrl },
                onClick = onPlay,
                onLongPress = null,
            )
            !songs.isNullOrEmpty() && mixCards -> SongCardRow(songs, onPlay)
            !songs.isNullOrEmpty() -> BoxWithConstraints {
                val columnWidth = trackColumnWidth(maxWidth)
                val indexed = songs.withIndex().toList()
                ShelfRow(
                    contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(indexed.chunked(RECENT_TRACKS_PER_COLUMN)) { column ->
                        Column(Modifier.width(columnWidth)) {
                            column.forEach { (index, song) ->
                                val current = currentSong?.videoId == song.videoId
                                CompactTrackRow(
                                    title = song.title,
                                    subtitle = song.artist,
                                    thumbnailUrl = song.thumbnailUrl,
                                    onClick = { onPlay(index) },
                                    onLongPress = markHold(song),
                                    markId = song.videoId,
                                    isCurrent = false,
                                    isPlaying = false,
                                    isVideo = song.isVideo,
                                )
                            }
                        }
                    }
                }
            }
            note != null && !loading -> Text(
                text = note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = PAGE_GUTTER, vertical = 6.dp),
            )
        }
    }
}


/** "Morning picks", "Afternoon picks"… by the phone's clock. */
private fun picksTitle(): String = when (java.time.LocalTime.now().hour) {
    in 5..11 -> "Morning picks"
    in 12..16 -> "Afternoon picks"
    in 17..21 -> "Evening picks"
    else -> "Tonight\u2019s picks"
}

/**
 * Audiomix: the picks at the top of Home — big square covers, two whole cards
 * across the screen, new songs found from the listener's taste with a few
 * favourites among them. Different every time the app opens or Home refreshes.
 */
@Composable
private fun AiPicksShelf(
    picks: List<Song>,
    onPlay: (Int) -> Unit,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    Column(Modifier.padding(bottom = 26.dp)) {
        com.music.bitchord.ui.components.HoldMenu(title = picksTitle(), actions = {
            listOf(com.music.bitchord.ui.components.HoldAction("Hide this section", icon = androidx.compose.material.icons.Icons.Rounded.VisibilityOff) { com.music.bitchord.ui.CustomizeStore.set("show_picks", 0) })
        }) {
        Column(Modifier.padding(horizontal = PAGE_GUTTER, vertical = 10.dp)) {
            Text(
                text = picksTitle(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "New finds shaped by your listening",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        }
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(picks.size) { index ->
                val song = picks[index]
                com.music.bitchord.ui.podcasts.WarmWhileShown(song.videoId)
                val current = currentSong?.videoId == song.videoId
                ShelfCard(
                    item = ShelfItem(
                        title = song.title,
                        subtitle = song.artist,
                        thumbnailUrl = song.thumbnailUrl,
                        videoId = song.videoId,
                        browseId = null,
                    ),
                    onClick = { onPlay(index) },
                    onLongPress = markHold(song),
                    modifier = Modifier.width(fittedWidth(if (com.music.bitchord.ui.Customize.picksAcross.value == 3) 112.dp else PICK_CARD_TARGET)),
                    isCurrent = false,
                    isPlaying = false,
                )
            }
        }
    }
}

/** Two whole cards across a phone, each bigger than a normal shelf card. */
private val PICK_CARD_TARGET = 200.dp


/** Audiomix: songs as big square cards, two across — the "Cards" song style. */
@Composable
private fun SongCardRow(songs: List<Song>, onPlay: (Int) -> Unit) {
    ShelfRow(
        contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(songs.size) { index ->
            val song = songs[index]
            ShelfCard(
                item = ShelfItem(song.title, song.artist, song.thumbnailUrl, song.videoId, null),
                onClick = { onPlay(index) },
                onLongPress = markHold(song),
                modifier = Modifier.width(fittedWidth(200.dp)),
            )
        }
    }
}

/**
 * Audiomix: "Your year in music" — minutes this year, top artist, and a chart
 * of every month, drawn as bars, a line, dots or rings as Customize says.
 */
@Composable
private fun YearInMusicCard(
    data: com.music.bitchord.ui.YearInMusic,
    onClick: () -> Unit,
    song: Song? = null,
    playing: Boolean = false,
    player: com.music.bitchord.ui.YearPlayerControls? = null,
    onOpenPlayer: (() -> Unit)? = null,
) {
    val custom = com.music.bitchord.ui.Customize
    val chart by custom.yearChart.collectAsState()
    val palette by custom.yearColors.collectAsState()
    val cardStyle by custom.yearCard.collectAsState()
    if (cardStyle != 6) {
        StatCard(if (cardStyle in 1..5 || cardStyle == 7) cardStyle else 0, data, onClick)
        return
    }
    val dynamic by custom.replayDynamic.collectAsState()
    val accent = MaterialTheme.colorScheme.primary
    val cover = data.topArtistCover ?: data.topSongCover ?: data.topAlbumCover
    val coverColours = com.music.bitchord.ui.player.rememberArtworkColors(if (dynamic == 1) cover else null).colors
    val (p1, p2) = if (dynamic == 1 && cover != null && coverColours.size >= 2) {
        // Dynamic colours: the card takes the colours of the cover it shows.
        val a = coverColours[0]
        val b = coverColours.getOrElse(1) { a }
        (if (a.luminance() > 0.85f) a.copy(alpha = 1f).let { Color(it.red * 0.8f, it.green * 0.8f, it.blue * 0.8f) } else a) to b
    } else when (palette) {
        0 -> accent to accent.copy(alpha = 0.6f)
        2 -> Color(0xFF06B6D4) to Color(0xFF2563EB)
        3 -> Color(0xFF34D399) to Color(0xFF059669)
        4 -> Color(0xFFC084FC) to Color(0xFF7C3AED)
        5 -> Color(0xFFFBBF24) to Color(0xFFF97316)
        else -> Color(0xFFFF7A5C) to Color(0xFFFF2A86)
    }
    val onBold = cardStyle == 1 || cardStyle == 3
    // On a bold card the chart is drawn in white, so it reads on the colour.
    val c1 = if (cardStyle == 1) Color.White else p1
    val c2 = if (cardStyle == 1) Color.White.copy(alpha = 0.75f) else p2
    val titleColor = if (onBold) Color.White else MaterialTheme.colorScheme.onBackground
    val subColor = if (onBold) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val sizeH by custom.widgetHeight.collectAsState()
    val sizeW by custom.widgetWidth.collectAsState()
    val sizeC by custom.widgetCorner.collectAsState()
    val shape = RoundedCornerShape(sizeC.dp)
    val sizeMin = (190 * (sizeH / 430f).coerceIn(1f, 1.6f)).dp
    val sizeFrac = sizeW.coerceIn(60, 100) / 100f
    val surface = MaterialTheme.colorScheme.surfaceVariant
    val fill = when (cardStyle) {
        1 -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(p1, p2))
        2 -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(p1.copy(alpha = 0.42f), p1.copy(alpha = 0.16f)))
        3 -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF101014), Color(0xFF1E1E26)))
        4 -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(surface.copy(alpha = 0.55f), p1.copy(alpha = 0.10f)))
        else -> androidx.compose.ui.graphics.Brush.linearGradient(listOf(surface, p1.copy(alpha = 0.22f)))
    }
    val minutesLine = "%,d minutes".format(data.minutes) + (data.topArtist?.let { " \u00B7 most played: $it" } ?: "")
    if (cardStyle == 6) {
        val design by custom.widgetStyle.collectAsState()
        if (design == 0) {
            YearWidgetCard(data, onClick, onOpenPlayer ?: onClick, song, playing, player, p1, p2)
        } else {
            StyledWidgetCard(design, data, onClick, onOpenPlayer ?: onClick, song, playing, player)
        }
        return
    }
    if (cardStyle >= 7) {
        YearExtraCard(cardStyle, data, onClick, p1, p2, titleColor, subColor, surface, shape, sizeFrac, sizeH.dp)
        return
    }
    if (cardStyle == 5) {
        // Compact: one row, the minutes big, a play button at the end.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = PAGE_GUTTER, vertical = 6.dp)
                .fillMaxWidth(sizeFrac)
                .height(sizeH.dp)
                .clip(shape)
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(p1.copy(alpha = 0.30f), p2.copy(alpha = 0.12f))))
                .replayShine()
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "REWIND ${data.title.uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    color = subColor,
                )
                Text(
                    "%,d minutes".format(data.minutes),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    color = titleColor,
                )
                data.topArtist?.let {
                    Text("Most played: $it", style = MaterialTheme.typography.bodyMedium, color = subColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            YearPlayButton(p1)
        }
        return
    }
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp)
            .fillMaxWidth(sizeFrac)
            .height(sizeH.dp)
            .clip(shape)
            .background(fill)
            .replayShine()
            .then(
                if (cardStyle == 4) Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), shape) else Modifier,
            )
            .clickable(onClick = onClick)
            .padding(22.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "REWIND ${data.title.uppercase()}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    color = subColor,
                )
                Box(Modifier.padding(top = 6.dp, bottom = 10.dp).width(36.dp).height(3.dp).clip(CircleShape).background(if (onBold) Color.White else p1))
                Text(
                    text = "Your year in music",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                    color = titleColor,
                )
                Text(
                    text = minutesLine,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    color = subColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (cardStyle == 2 || cardStyle == 3) {
                Spacer(Modifier.width(12.dp))
                YearPlayButton(p1)
            }
        }
        if (chart == 4) return@Column
        Spacer(Modifier.height(16.dp))
        val max = (data.months.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(86.dp)) {
            val n = data.months.size.coerceAtLeast(1)
            val slot = size.width / n
            val brush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c1, c2))
            val pts = data.months.mapIndexed { i, m ->
                androidx.compose.ui.geometry.Offset(slot * i + slot / 2f, size.height - (m / max) * (size.height - 8f) - 4f)
            }
            when (chart) {
                1 -> {
                    val path = androidx.compose.ui.graphics.Path()
                    pts.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
                    drawPath(path, brush, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                    pts.forEach { drawCircle(c1, 6f, it) }
                }
                2 -> pts.forEach { p ->
                    val r = 4f + (size.height - p.y) / size.height * slot * 0.38f
                    drawCircle(brush, r, androidx.compose.ui.geometry.Offset(p.x, size.height / 2f))
                }
                3 -> pts.forEachIndexed { i, p ->
                    val frac = (size.height - p.y) / size.height
                    val c = androidx.compose.ui.geometry.Offset(p.x, size.height / 2f)
                    val r = slot * 0.36f
                    drawCircle(c1.copy(alpha = 0.18f), r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                    drawArc(brush, -90f, 360f * frac, false, androidx.compose.ui.geometry.Offset(c.x - r, c.y - r), androidx.compose.ui.geometry.Size(r * 2, r * 2), style = androidx.compose.ui.graphics.drawscope.Stroke(5f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                else -> pts.forEach { p ->
                    val w = slot * 0.56f
                    drawRoundRect(brush, androidx.compose.ui.geometry.Offset(p.x - w / 2, p.y), androidx.compose.ui.geometry.Size(w, size.height - p.y), androidx.compose.ui.geometry.CornerRadius(w / 2, w / 2))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D").take(data.months.size).forEach {
                Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = subColor, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}


/** Audiomix: the round play button on the year card, as on Prism's Rewind. */
@Composable
private fun YearPlayButton(tint: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.92f)),
    ) {
        Icon(
            imageVector = com.music.bitchord.ui.icons.PrismGlyphs.Play,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(28.dp),
        )
    }
}


/** Audiomix: a soft glow under the year widget, in the palette's colour. */
private fun Modifier.androidx_shadow(shape: androidx.compose.ui.graphics.Shape, tint: Color): Modifier =
    this.then(
        Modifier.shadow(
            elevation = 16.dp,
            shape = shape,
            ambientColor = tint.copy(alpha = 0.45f),
            spotColor = tint.copy(alpha = 0.45f),
        ),
    )


/**
 * Audiomix: the Widget year card. Same size as the other cards, but it is a
 * glass mini player — what is playing, a progress bar of your choice and the
 * back / play / next buttons — on a fade that slowly changes colour. Every part
 * of it can be switched in Settings → Widget. Tapping it opens the player;
 * tapping the "Rewind" line opens the year's Replay.
 */
@Composable
private fun YearWidgetCard(
    data: com.music.bitchord.ui.YearInMusic,
    onReplay: () -> Unit,
    onOpenPlayer: () -> Unit,
    song: Song?,
    playing: Boolean,
    player: com.music.bitchord.ui.YearPlayerControls?,
    p1: Color,
    p2: Color,
) {
    val custom = com.music.bitchord.ui.Customize
    val progressStyle = custom.yearProgress.collectAsState().value.let { if (it == 12) 2 else it }
    val showControls by custom.widgetControls.collectAsState()
    val gradientBehind by custom.widgetGradient.collectAsState()
    val showSong by custom.widgetSong.collectAsState()
    val showArtist by custom.widgetArtist.collectAsState()
    val pos by custom.widgetPos.collectAsState()
    val align by custom.widgetAlign.collectAsState()
    val fade by custom.widgetFade.collectAsState()
    val accent = MaterialTheme.colorScheme.primary
    val wHeight by custom.widgetHeight.collectAsState()
    val wWidth by custom.widgetWidth.collectAsState()
    val wCorner by custom.widgetCorner.collectAsState()
    val shape = RoundedCornerShape(wCorner.dp)
    // Nothing playing: the last song stays, cover and all, instead of going dark.
    if (song != null) lastWidgetSong = song
    val shownSong = song ?: lastWidgetSong
    val coverUrl = shownSong?.thumbnailUrl
    PrefetchPlayerCover(coverUrl)
    androidx.compose.runtime.SideEffect { com.music.bitchord.ui.Customize.nowCover.value = coverUrl }
    val mesh = com.music.bitchord.ui.player.rememberArtworkColors(coverUrl).colors
    val tint = mesh.firstOrNull() ?: accent
    // A bright, glassy base from the cover's own colour; the words follow how light it is.
    // Always follows the playing song's colours: the two main cover colours blended, and
    // eased into the next song's when it changes rather than jumping.
    val blend = if (mesh.size >= 2) androidx.compose.ui.graphics.lerp(mesh[0], mesh[1], 0.35f) else tint
    val fadeTarget = androidx.compose.ui.graphics.lerp(Color(0xFFF7F4F2), blend.copy(alpha = 1f), 0.66f)
    val fadeBase by androidx.compose.animation.animateColorAsState(fadeTarget, androidx.compose.animation.core.tween(1100), label = "widgetFadeBase")
    val ink = if (fadeBase.luminance() > 0.5f) Color(0xFF14161A) else Color.White
    val sub = ink.copy(alpha = 0.72f)
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "widget-fade")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(9000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "drift",
    )
    val textAlign = when (align) {
        1 -> androidx.compose.ui.text.style.TextAlign.Center
        2 -> androidx.compose.ui.text.style.TextAlign.End
        else -> androidx.compose.ui.text.style.TextAlign.Start
    }
    val columnAlign = when (align) {
        1 -> Alignment.CenterHorizontally
        2 -> Alignment.End
        else -> Alignment.Start
    }

    val info: @Composable () -> Unit = {
        if (showSong == 1 || showArtist == 1) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = columnAlign) {
                if (showSong == 1) {
                    Text(
                        shownSong?.title ?: "Nothing playing",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = textAlign,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showSong == 1 && showArtist == 1) Spacer(Modifier.height(10.dp))
                if (showArtist == 1) {
                    Text(
                        shownSong?.artist ?: (data.topArtist?.let { "Most played: $it" } ?: "Tap to see your year"),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = textAlign,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = ink.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
    val bar: @Composable () -> Unit = {
        if (progressStyle != 4) {
            Spacer(Modifier.height(16.dp))
            val seek = remember { SeekState() }
            YearProgressBar(
                progressStyle,
                { seek.drag ?: player?.progress?.invoke() ?: 0f },
                if (ink == Color.White) accent else ink,
                Modifier.seekable(seek) { player?.onSeek?.invoke(it) },
            )
            if (player != null) {
                Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(player.elapsedLabel(), style = MaterialTheme.typography.labelMedium, color = sub)
                    Text(player.endLabel(), style = MaterialTheme.typography.labelMedium, color = sub)
                }
            }
        }
    }
    val controls: @Composable () -> Unit = {
        if (showControls == 1) {
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (gradientBehind == 1) {
                            Modifier
                                .clip(RoundedCornerShape(40.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        listOf(Color.Transparent, accent.copy(alpha = 0.38f), Color.Transparent),
                                    ),
                                )
                                .padding(vertical = 6.dp)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                WidgetControls(
                    ink = ink,
                    accent = if (ink == Color.White) accent else ink,
                    playBg = ink,
                    playIcon = fadeBase,
                    playRing = null,
                    song = shownSong,
                    playing = playing,
                    player = player,
                )
            }
        }
    }

    val base = fadeBase
    val zoom by transition.animateFloat(
        initialValue = 1.25f,
        targetValue = 1.45f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(14000, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "zoom",
    )
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
    Box(
        modifier = Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp)
            .fillMaxWidth(wWidth.coerceIn(60, 100) / 100f)
            .height(wHeight.dp)
            .clip(shape)
            .border(
                1.5.dp,
                ink.copy(alpha = 0.22f),
                shape,
            )
            .clickable { if (song != null) onOpenPlayer() else onReplay() },
    ) {
        // The cover at the top exactly as the player shows it, melting into the
        // page colour as it comes down — no square edge, no box.
        val glassSetting by com.music.bitchord.ui.Customize.replayGlass.collectAsState()
        val liquidOn by com.music.bitchord.ui.Customize.liquidAll.collectAsState()
        val glassOn = if (liquidOn == 1) 1 else glassSetting
        val glassOp by com.music.bitchord.ui.Customize.glassOpacity.collectAsState()
        Box(Modifier.matchParentSize().background(if (glassOn == 1) base.copy(alpha = 0.4f + 0.6f * glassOp / 100f) else base).glassSheen(glassOn == 1, glassOp)) {
            FestivalAnimals(Modifier.matchParentSize())
            if (coverUrl != null) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    alignment = androidx.compose.ui.BiasAlignment(0f, -0.55f),
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            val z = 1f + 0.05f * drift
                            scaleX = z; scaleY = z
                        },
                )
            }
            // The colours drifting over it, faintly.
            Box(
                Modifier.matchParentSize().drawBehind {
                    val f = if (fade == 0) drift else 0f
                    val a1 = if (fade == 1) accent else p1
                    val a2 = if (fade == 1) accent else p2
                    val c1 = androidx.compose.ui.graphics.lerp(a1, accent, f)
                    val c2 = androidx.compose.ui.graphics.lerp(a2, p1, f)
                    drawRect(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(c1.copy(alpha = if (coverUrl != null) 0.16f else 0.70f), c2.copy(alpha = if (coverUrl != null) 0.06f else 0.40f)),
                            start = androidx.compose.ui.geometry.Offset(size.width * f, 0f),
                            end = androidx.compose.ui.geometry.Offset(size.width * (1f - f), size.height),
                        ),
                    )
                },
            )
            // Top to bottom: the cover clear, then melting into the page colour.
            // The cover's colours drifting through the lower half, slowly.
            Box(
                Modifier.matchParentSize().drawBehind {
                    val cols = if (mesh.size >= 2) mesh else listOf(tint, accent)
                    cols.take(3).forEachIndexed { i, c ->
                        val ph = drift * 2f * Math.PI.toFloat() + i * 2.1f
                        val centre = androidx.compose.ui.geometry.Offset(
                            size.width * (0.5f + 0.4f * kotlin.math.sin(ph)),
                            size.height * (0.78f + 0.12f * kotlin.math.cos(ph * 1.3f)),
                        )
                        val r = size.width * 0.75f
                        drawCircle(
                            androidx.compose.ui.graphics.Brush.radialGradient(
                                listOf(c.copy(alpha = 0.45f), Color.Transparent), center = centre, radius = r,
                            ),
                            r, centre,
                        )
                    }
                },
            )
            Box(
                Modifier.matchParentSize().background(
                    // Many small steps along a smooth curve, so the cover melts into the colour with no visible band.
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        *Array(13) { i ->
                            val t = i / 12f
                            val e = t * t * (3f - 2f * t)
                            (0.18f + 0.82f * t) to fadeBase.copy(alpha = (e * e * (3f - 2f * e)).coerceIn(0f, 1f))
                        },
                    ),
                ),
            )
        }
        Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.Bottom) {
            if (pos == 0) {
                info(); bar(); controls()
            } else {
                bar(); controls(); Spacer(Modifier.height(14.dp)); info()
            }
        }
    }
    }
}

/**
 * Audiomix: the progress bar looks — 0 Glow, 1 Soft wave, 2 Plain, 3 Ripple,
 * 5 Thin, 6 Pill, 7 Dots, 8 Bars, 9 Gradient, 10 Dashes, 11 Pulse — drawn in
 * [color]. [progress] is read every frame and eased towards, so the bar glides
 * instead of stepping; null shows it empty.
 */
@Composable
fun YearProgressBar(
    style: Int,
    progress: (() -> Float)?,
    color: Color,
    modifier: Modifier = Modifier,
    track: Color = Color.Black.copy(alpha = 0.16f),
) {
    val latest by androidx.compose.runtime.rememberUpdatedState(progress)
    var shownF by remember { androidx.compose.runtime.mutableFloatStateOf(progress?.invoke() ?: 0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            androidx.compose.runtime.withFrameNanos { }
            val target = (latest?.invoke() ?: 0f).coerceIn(0f, 1f)
            val d = target - shownF
            shownF = if (kotlin.math.abs(d) > 0.2f) target else shownF + d * 0.22f
        }
    }
    val clock = androidx.compose.animation.core.rememberInfiniteTransition(label = "bar")
    val phase by clock.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(2400, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "phase",
    )
    androidx.compose.foundation.Canvas(modifier.fillMaxWidth().height(30.dp)) {
        val f = shownF.coerceIn(0f, 1f)
        val w = size.width
        val cy = size.height / 2f
        val head = w * f
        val round = androidx.compose.ui.graphics.StrokeCap.Round
        val tau = 2f * Math.PI.toFloat()
        fun line(x0: Float, x1: Float, c: Color, t: Float) =
            drawLine(c, androidx.compose.ui.geometry.Offset(x0, cy), androidx.compose.ui.geometry.Offset(x1, cy), strokeWidth = t, cap = round)
        fun dot(x: Float, r: Float, c: Color) = drawCircle(c, r, androidx.compose.ui.geometry.Offset(x, cy))
        when (style) {
            0 -> drawGlowBar(head, w, cy, 8.dp.toPx(), color, track)
            1 -> {
                // Tiny, soft ripples that flow along the played part.
                val t = 3.dp.toPx()
                line(head, w - t / 2, track, 2.dp.toPx())
                val amp = 2.2.dp.toPx()
                val len = 20.dp.toPx()
                val path = androidx.compose.ui.graphics.Path()
                var x = t / 2
                path.moveTo(x, cy)
                while (x <= head) {
                    // Eases in from flat at the start so it never jumps.
                    val ease = (x / (24.dp.toPx())).coerceIn(0f, 1f)
                    path.lineTo(x, cy + kotlin.math.sin((x / len) * tau - phase * tau * 2f) * amp * ease)
                    x += 1.5f
                }
                drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = t, cap = round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                dot(head.coerceIn(5.dp.toPx(), w), 5.dp.toPx(), Color.White)
                dot(head.coerceIn(5.dp.toPx(), w), 5.dp.toPx(), color.copy(alpha = 0.0f))
            }
            3 -> {
                val t = 4.dp.toPx()
                line(t / 2, w - t / 2, track, t)
                if (head > 0f) line(t / 2, head.coerceAtLeast(t / 2), color, t)
                val hx = head.coerceIn(6.dp.toPx(), w)
                for (k in 0 until 3) {
                    val u = (phase + k / 3f) % 1f
                    drawCircle(color.copy(alpha = (1f - u) * 0.45f), 4.dp.toPx() + u * 10.dp.toPx(), androidx.compose.ui.geometry.Offset(hx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
                }
                dot(hx, 6.dp.toPx(), color)
            }
            5 -> {
                line(1.dp.toPx(), w - 1.dp.toPx(), track, 2.dp.toPx())
                if (head > 0f) line(1.dp.toPx(), head.coerceAtLeast(1.dp.toPx()), color, 2.dp.toPx())
                dot(head.coerceIn(4.dp.toPx(), w), 4.dp.toPx(), color)
            }
            6 -> {
                val t = 14.dp.toPx()
                line(t / 2, w - t / 2, track, t)
                if (head > 0f) {
                    drawLine(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(color.copy(alpha = 0.85f), color), startY = cy - t / 2, endY = cy + t / 2,
                        ),
                        androidx.compose.ui.geometry.Offset(t / 2, cy), androidx.compose.ui.geometry.Offset(head.coerceAtLeast(t / 2), cy),
                        strokeWidth = t, cap = round,
                    )
                    drawLine(
                        Color.White.copy(alpha = 0.35f),
                        androidx.compose.ui.geometry.Offset(t, cy - t / 4), androidx.compose.ui.geometry.Offset(head.coerceAtLeast(t), cy - t / 4),
                        strokeWidth = 2.dp.toPx(), cap = round,
                    )
                }
            }
            7 -> {
                val step = 11.dp.toPx()
                val n = (w / step).toInt().coerceAtLeast(2)
                val gap = w / n
                for (i in 0 until n) {
                    val x = gap * i + gap / 2f
                    val played = x <= head
                    val near = if (played && head - x < gap * 1.2f) 1f + 0.35f * kotlin.math.sin(phase * tau * 2f) else 1f
                    dot(x, (if (played) 3.2.dp.toPx() else 2.2.dp.toPx()) * near, if (played) color else track)
                }
            }
            8 -> {
                val step = 7.dp.toPx()
                val n = (w / step).toInt().coerceAtLeast(2)
                val gap = w / n
                for (i in 0 until n) {
                    val x = gap * i + gap / 2f
                    val played = x <= head
                    val lively = 0.5f + 0.5f * kotlin.math.sin(i * 0.55f + phase * tau * 2f)
                    val h = if (played) 6.dp.toPx() + 16.dp.toPx() * lively else 5.dp.toPx()
                    drawLine(if (played) color else track, androidx.compose.ui.geometry.Offset(x, cy - h / 2f), androidx.compose.ui.geometry.Offset(x, cy + h / 2f), strokeWidth = 2.6.dp.toPx(), cap = round)
                }
            }
            9 -> {
                val t = 7.dp.toPx()
                line(t / 2, w - t / 2, track, t)
                if (head > 0f) {
                    drawLine(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(color, Color(0xFFFF7AB6), Color(0xFFFFB86B)), startX = 0f, endX = w.coerceAtLeast(1f),
                        ),
                        androidx.compose.ui.geometry.Offset(t / 2, cy), androidx.compose.ui.geometry.Offset(head.coerceAtLeast(t / 2), cy),
                        strokeWidth = t, cap = round,
                    )
                    dot(head.coerceIn(t, w), t * 1.1f, Color.White)
                }
            }
            10 -> {
                val dash = 12.dp.toPx()
                val gap = 6.dp.toPx()
                val t = 5.dp.toPx()
                var x = 0f
                while (x + dash <= w) {
                    val played = x + dash / 2f <= head
                    line(x + t / 2, x + dash - t / 2, if (played) color else track, t)
                    x += dash + gap
                }
            }
            11 -> {
                val t = 4.dp.toPx()
                line(t / 2, w - t / 2, track, t)
                if (head > 0f) line(t / 2, head.coerceAtLeast(t / 2), color, t)
                val hx = head.coerceIn(8.dp.toPx(), w)
                val pulse = 0.5f + 0.5f * kotlin.math.sin(phase * tau)
                dot(hx, (9f + 5f * pulse).dp.toPx(), color.copy(alpha = 0.22f))
                dot(hx, 6.dp.toPx(), color)
            }
            else -> {
                val t = 8.dp.toPx()
                line(t / 2, w - t / 2, track, t)
                if (head > 0f) line(t / 2, head.coerceAtLeast(t / 2), color, t)
            }
        }
    }
}

/** Audiomix: the AI DJ card on Home — start or stop the 40-second best-parts mix. */
@Composable
private fun AiDjCard(on: Boolean, busy: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = com.music.bitchord.ui.appCorner(26)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.10f))))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .clickable(enabled = !busy, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "AI DJ",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                if (on) "Playing the best 40 seconds of new songs" else "The best 40 seconds of new songs, one per artist, picked from your taste",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.clip(CircleShape).background(accent).padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
            Text(
                if (busy) "\u2026" else if (on) "Stop" else "Start",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}


/** Audiomix year card styles 7 Bars, 8 Poster and 9 Ring: the same numbers drawn another way. */
@Composable
private fun YearExtraCard(
    style: Int,
    data: com.music.bitchord.ui.YearInMusic,
    onClick: () -> Unit,
    p1: Color,
    p2: Color,
    titleColor: Color,
    subColor: Color,
    surface: Color,
    shape: androidx.compose.ui.graphics.Shape,
    sizeFrac: Float,
    sizeMin: androidx.compose.ui.unit.Dp,
) {
    val bold = style == 8
    val ink = if (bold) Color.White else MaterialTheme.colorScheme.onBackground
    val inkSub = if (bold) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val fill = if (bold) {
        androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF2A1B3D), p1, p2))
    } else {
        androidx.compose.ui.graphics.Brush.linearGradient(listOf(surface, p1.copy(alpha = 0.20f)))
    }
    Column(
        Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 6.dp)
            .fillMaxWidth(sizeFrac)
            .height(sizeMin)
            .clip(shape)
            .background(fill)
            .replayShine()
            .border(1.dp, ink.copy(alpha = 0.14f), shape)
            .clickable(onClick = onClick)
            .padding(22.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("REPLAY ${data.title.uppercase()}", style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = inkSub)
        when (style) {
            7 -> {
                Spacer(Modifier.height(14.dp))
                val max = (data.months.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
                Row(Modifier.fillMaxWidth().height(86.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
                    data.months.forEach { m ->
                        Box(
                            Modifier.weight(1f).fillMaxHeight((m / max).coerceIn(0.06f, 1f))
                                .clip(com.music.bitchord.ui.appCorner(6))
                                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(p1, p2))),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("%,d minutes".format(data.minutes), style = MaterialTheme.typography.headlineMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = ink)
            }
            8 -> {
                Text(
                    data.title,
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                    color = ink,
                )
                Text("%,d minutes of music".format(data.minutes), style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = ink)
            }
            else -> {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                            val t = 12.dp.toPx()
                            drawArc(p1.copy(alpha = 0.18f), 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(t))
                            val frac = ((data.minutes % 6000L) / 6000f).coerceIn(0.08f, 1f)
                            drawArc(
                                androidx.compose.ui.graphics.Brush.sweepGradient(listOf(p1, p2, p1)),
                                -90f, 360f * frac, false,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(t, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                            )
                        }
                        Text("%,d".format(data.minutes), style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = ink)
                    }
                    Spacer(Modifier.width(18.dp))
                    Column {
                        Text("minutes listened", style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = ink)
                        data.topArtist?.let { Text("Most played: $it", style = MaterialTheme.typography.bodyMedium, color = inkSub, maxLines = 2, overflow = TextOverflow.Ellipsis) }
                    }
                }
            }
        }
        if (style != 9) data.topArtist?.let {
            Text("Most played: $it", modifier = Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = inkSub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}


/** Audiomix: a section as Spotify lays one out — two tiles across, a small square cover and the title, cut with dots when long. */
@Composable
internal fun HomeTiles(
    title: String,
    subtitle: String,
    tiles: List<Pair<String, String?>>,
    onClick: (Int) -> Unit,
    onLongPress: ((Int) -> Unit)?,
) {
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeader(title, subtitle)
        HomeTilesBody(tiles, onClick, onLongPress)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeTilesBody(
    tiles: List<Pair<String, String?>>,
    onClick: (Int) -> Unit,
    onLongPress: ((Int) -> Unit)?,
) {
    val shown = tiles.take(8)
    Column(Modifier.padding(horizontal = PAGE_GUTTER), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shown.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEachIndexed { col, (name, thumb) ->
                    val index = row * 2 + col
                    // Audiomix: with a design on, the tiles are soft cards with the design's cover shape.
                    val tileDesign = com.music.bitchord.ui.HomeDesigns.rememberActive()
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (tileDesign != null) 66.dp else 56.dp)
                            .then(if (tileDesign != null) Modifier.shadow(8.dp, com.music.bitchord.ui.appCorner(20), ambientColor = Color.Black.copy(alpha = 0.10f), spotColor = Color.Black.copy(alpha = 0.10f)) else Modifier)
                            .clip(RoundedCornerShape(if (tileDesign != null) 20.dp else 8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (tileDesign != null) 1f else 0.85f))
                            .combinedClickable(onClick = { onClick(index) }, onLongClick = onLongPress?.let { { it(index) } }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = thumb,
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = if (tileDesign != null) {
                                Modifier.padding(start = 8.dp).size(50.dp).clip(com.music.bitchord.ui.coverShape(12.dp)).background(MaterialTheme.colorScheme.surface)
                            } else {
                                Modifier.size(56.dp).background(MaterialTheme.colorScheme.surface)
                            },
                        )
                        Text(
                            name,
                            modifier = Modifier.padding(horizontal = 10.dp).weight(1f),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}


private val AdultWords = Regex(
    "\\b(porn\\w*|xxx|nsfw|explicit|18\\+|onlyfans|nude\\w*|naked|erotic\\w*|hentai|strip ?club|striptease|sex tape)\\b",
    RegexOption.IGNORE_CASE,
)

/** Home only: the shelves without items that look adult. Search is not touched. */
private fun List<com.music.bitchord.data.model.HomeShelf>.withoutAdult(on: Boolean): List<com.music.bitchord.data.model.HomeShelf> {
    if (!on) return this
    return mapNotNull { shelf ->
        if (AdultWords.containsMatchIn(shelf.title)) return@mapNotNull null
        val items = shelf.items.filterNot { AdultWords.containsMatchIn(it.title) || AdultWords.containsMatchIn(it.subtitle) }
        if (items.isEmpty()) null else shelf.copy(items = items)
    }
}


/**
 * Audiomix: Liked, Downloads and the device folders drawn in the active design —
 * the design's own soft cover colours, its cover shape, and the icon set's glyph,
 * with the glyph sitting differently (plain, in a badge, or in a corner) per design.
 */
@Composable
private fun DesignServiceCard(design: com.music.bitchord.ui.ActiveDesign, trackKey: String, fallback: ImageVector) {
    val p = design.palette
    val idx = (trackKey.hashCode().let { if (it < 0) -it else it } + design.design.no) % p.covers.size
    val (c1, c2) = p.covers[idx]
    val icon = com.music.bitchord.ui.DesignIcons.forBrowseId(trackKey.let { if (it == "liked") "LM" else it }, design.icons) ?: fallback
    val light = (c1.red * 0.3f + c1.green * 0.59f + c1.blue * 0.11f) > 0.62f
    val tint = if (light) p.fg else Color.White
    val placement = design.design.no % 3
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(com.music.bitchord.ui.coverShape(12.dp))
            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(c1, c2))),
        contentAlignment = when (placement) { 2 -> Alignment.BottomStart; else -> Alignment.Center },
    ) {
        MeshGradientBackground(
            palette = remember(c1, c2) { MeshPalette(listOf(c1, c2, p.glow1)) },
            trackKey = trackKey,
            continuous = true,
            blurRadius = 30.dp,
        )
        when (placement) {
            1 -> Box(
                Modifier.size(64.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(tint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = tint, modifier = Modifier.size(32.dp)) }
            2 -> Icon(icon, null, tint = tint, modifier = Modifier.padding(14.dp).size(34.dp))
            else -> Icon(icon, null, tint = tint, modifier = Modifier.size(44.dp))
        }
    }
}

/** Audiomix: what holding a song on Home does with "Hold anything to edit it" on — mark it. */
@Composable
private fun markHold(song: Song): (() -> Unit)? {
    val on = com.music.bitchord.ui.Customize.holdToEdit.collectAsState().value
    return if (on == 1) ({ com.music.bitchord.ui.components.SongMarks.toggle(song) }) else null
}


/**
 * Audiomix: the order the Home cards slide through. The music widget (6) comes
 * back after every other card.
 */
private object SlideOrder {
    private val seq = listOf(0, 6, 1, 6, 2, 6, 3, 6, 4, 6, 5, 6, 7, 6)
    private var pos = 0
    fun step(current: Int, dir: Int): Int {
        if (seq[pos] != current) pos = seq.indexOf(current).coerceAtLeast(0)
        pos = (pos + dir + seq.size) % seq.size
        return seq[pos]
    }
}


/** Audiomix: the AI mix's songs with anything you have already played taken out. */
private fun newToYou(mix: List<Song>?, year: com.music.bitchord.ui.YearInMusic?): List<Song> {
    val heard = year?.songList?.mapNotNull { it.song?.videoId }.orEmpty().toSet()
    return mix.orEmpty().filter { it.videoId !in heard }
}


/** Audiomix: sections only YouTube Music has, left off Home on the Spotify look. */
internal fun isYouTubeOnlyShelf(title: String): Boolean {
    val t = title.lowercase()
    return listOf(
        "listen together", "video", "live performance", "shorts", "cover", "remix", "from the community",
        "community", "long listening", "music for kids", "karaoke", "speed dial",
    ).any { it in t }
}

/** Audiomix: Spotify's name for a YouTube Music section, or null to keep its own. */
internal fun spotifyShelfName(title: String): String? {
    val t = title.lowercase()
    return when {
        t == "listen again" || t == "keep listening" || "recently played" in t || t == "recents" -> "Recents"
        t == "quick picks" || "start radio" in t -> "Recommended for today"
        "mixed for you" in t || "your mixes" in t || "mixes for you" in t || t == "song mixes" -> "Made For You"
        "forgotten favorites" in t || "forgotten favourites" in t -> "Throwbacks"
        "new release" in t -> "New releases for you"
        "recommended albums" in t || "albums for you" in t -> "Albums featuring songs you like"
        "recommended radio" in t || "radios" in t || "station" in t -> "Recommended Stations"
        "favorite artists" in t || "favourite artists" in t || "artists for you" in t -> "Your favorite artists"
        "featured playlists" in t || "playlists for you" in t -> "Popular playlists"
        "trending" in t -> "Trending now"
        "charts" in t || "top songs" in t -> "Charts"
        "episodes for you" in t || "podcast episodes" in t -> "Episodes you might like"
        "podcasts for you" in t || "shows for you" in t -> "Shows you might like"
        t.startsWith("similar to ") -> "More like " + title.substring(11)
        t.startsWith("more from ") -> "Best of " + title.substring(10)
        t.startsWith("because you listened to ") -> "Based on your recent listening"
        "today's hits" in t || "today\u2019s hits" in t -> "Today's biggest hits"
        "energy" in t || "workout" in t -> "Energy boosters"
        "relax" in t || "chill" in t -> "Chill"
        "throwback" in t -> "Throwbacks"
        else -> null
    }
}
