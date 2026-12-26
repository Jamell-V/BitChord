package com.music.bitchord.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Audiomix: Settings → Customize. Every choice is a small number, saved by the
 * app's settings store under "custom_<name>" (see AppSettings.setCustom) and
 * read here by the screens it changes.
 */
object Customize {
    /** 0 Classic, 1 Pink, 2 Coral, 3 Purple, 4 Blue, 5 Green, 6 Gold, 7 Red. */
    val accent = MutableStateFlow(9)

    /** Home: which sections show (1 shown, 0 hidden). */
    val showPicks = MutableStateFlow(1)
    val showSongMix = MutableStateFlow(1)
    val showMoods = MutableStateFlow(1)
    val showRecents = MutableStateFlow(1)
    val homeLyrics = MutableStateFlow(1)
    val showListenAgain = MutableStateFlow(1)
    val showGreeting = MutableStateFlow(1)

    /** Picks: 2 big cards across, or 3 smaller. */
    val picksAcross = MutableStateFlow(2)

    /** Song Mix length: 0 short (20), 1 normal (35), 2 long (50). */
    val songMixSize = MutableStateFlow(1)

    /** 0 only songs never played, 1 mostly new with some favourites. */
    val discovery = MutableStateFlow(0)

    /** Audiomix: radio and AutoPlay play 0 only songs never heard, 1 any. */
    val newOnlyRadio = MutableStateFlow(0)

    /** Album art corners: 0 square, 1 rounded, 2 very round. */
    val coverCorners = MutableStateFlow(1)

    /** Lyrics text: 0 small, 1 medium, 2 large, 3 huge. */
    val lyricsSize = MutableStateFlow(1)

    /** Lyrics letter spacing: 0 tight, 1 wide. */
    val lyricsSpacing = MutableStateFlow(1)

    /** How bright the lines not being sung are: 0 faint, 1 normal, 2 bright. */
    val lyricsDim = MutableStateFlow(1)

    /** Dark mode look: 0 pure black, 1 dim grey, 2 midnight blue. */
    val darkStyle = MutableStateFlow(0)

    /** Light mode look: 0 white, 1 warm, 2 cool. */
    val lightStyle = MutableStateFlow(5)

    /** 1 makes every piece of text a step bolder. */
    val boldText = MutableStateFlow(0)

    /** The bottom navigation bar: 0 tray, 1 glass, 2 tiles. */
    val navStyle = MutableStateFlow(17)

    /** How every Home section looks: 0 as each is, 1 lists, 2 cards, 3 tiles (two across, like Spotify). */
    val homeLayout = MutableStateFlow(0)

    /** How song lists on Home look: 0 rows, 1 cards. */
    val songStyle = MutableStateFlow(0)

    /** The "Your year in music" card on Home: 1 shown. */
    val showYear = MutableStateFlow(1)

    /** Its chart: 0 bars, 1 line, 2 dots, 3 rings. */
    val yearChart = MutableStateFlow(0)

    /** Its chart colours: 0 accent, 1 sunset, 2 ocean, 3 mint. */
    val yearColors = MutableStateFlow(1)

    /** Its card: 0 soft, 1 bold, 2 pastel (Prism), 3 dark, 4 glass, 5 compact. */
    val yearCard = MutableStateFlow(2)

    /** Glass look: 0 liquid, 1 frosted, 2 dark glass, 3 clear. */
    val glassStyle = MutableStateFlow(0)

    /** The mini player at the bottom: 1 shown. */
    val showMiniPlayer = MutableStateFlow(1)

    /** The progress bar: 0 glow, 1 wave, 2 plain, 3 squiggle, 4 none. 5..11 the newer looks.
     *  Used by the widget card, the mini player and the main player; 12 is the design's own. */
    val yearProgress = MutableStateFlow(12)

    /** Widget card: playback buttons shown (1). */
    val widgetControls = MutableStateFlow(1)

    /** Widget card: accent gradient behind the buttons (1). */
    val widgetGradient = MutableStateFlow(0)

    /** Widget card: song name and artist shown (1). */
    val widgetSong = MutableStateFlow(1)
    val widgetArtist = MutableStateFlow(1)

    /** Widget card: song and artist above (0) or below (1) the buttons. */
    val widgetPos = MutableStateFlow(0)

    /** Widget card text: 0 left, 1 centre, 2 right. */
    val widgetAlign = MutableStateFlow(0)

    /** Widget card fade: 0 changing colours, 1 accent, 2 still. */
    val widgetFade = MutableStateFlow(0)

    /** AI DJ mixing: fade length in tenths of a second (8 = 0.8s). */
    val djFade = MutableStateFlow(8)

    /** Soft drifting peach background (1) and a light fall of soft dots (1). */
    val softBackground = MutableStateFlow(1)
    val fallingDots = MutableStateFlow(1)

    /** Sing mode: 1 takes the lead vocal out of the song, for karaoke. */
    val karaoke = MutableStateFlow(0)

    /** Widget card size: height in dp, width as a percent of the page, corner radius in dp. */
    val widgetHeight = MutableStateFlow(430)
    val widgetWidth = MutableStateFlow(100)
    val widgetCorner = MutableStateFlow(36)

    /** The voice AI DJ: shown on Home (1), talks (1), listens (1). */
    val djHostShow = MutableStateFlow(1)
    val djVoice = MutableStateFlow(1)
    val djListen = MutableStateFlow(1)

    /** Lyric animation: 0 classic, 1 zoom, 2 slide, 3 focus fade, 4 rise, 5 tilt, 6 bounce, 7 soft blur. */

    /** Whole-app look: 0 Audiomix, 1 Spotify, 2 Apple Music, 3 Tidal, 4 Spotify on Prism's light page (the default). */
    val appLook = MutableStateFlow(0)

    /** 1: the bottom bar slides away while scrolling down; 0 keeps it in place. */
    val navAutoHide = MutableStateFlow(1)
    /** The bar and mini player take the colour of the cover that is playing. */
    val navDynamic = MutableStateFlow(1)
    /** Tab labels under the icons. */
    val navLabels = MutableStateFlow(1)
    /** Replay cards and the widget as glass, and how opaque. */
    val replayGlass = MutableStateFlow(0)
    /** Audiomix: the Library card's design: 0 the original, 1..20 the others. */
    val replayCardLook = MutableStateFlow(21)
    val glassOpacity = MutableStateFlow(60)
    /** Buttons on the widget. */
    val widgetButtons = MutableStateFlow(1)
    /** Which Replay page the card shows: -1 widget, 0 year, 1 artist, 2 song, 3 album, 4 genres. */
    val yearPage = MutableStateFlow(0)
    val festivalAnimals = MutableStateFlow(0)
    val hideAdult = MutableStateFlow(1)
    /** 1: leave Indian content, or AI-made content, out of suggestions. */
    val hideIndian = MutableStateFlow(1)
    val hideAi = MutableStateFlow(1)
    /** How round cards are, 0..100. */
    val cornerRound = MutableStateFlow(60)
    /** Playlists, search results and the Home filters: 0 grid, 1 list. */
    val listView = MutableStateFlow(0)
    /** Mini player and bar as one card. */
    val navMerge = MutableStateFlow(1)

    /** Audiomix: 0 = Spotify's see-through tabs with the mini player above; 1 = the two joined. */
    val barDesign = MutableStateFlow(0)
    /** Vertical padding of the mini player, in dp. */
    val miniHeight = MutableStateFlow(8)
    /** 0 off, 1 line, 2 glow, 3 dots. */
    val miniProgress = MutableStateFlow(1)

    /** Widget look: 0 cover fade, 1..12 the template designs. */
    val widgetStyle = MutableStateFlow(0)

    /** 1: swiping the year card brings the next card style instead of putting it away. */
    val widgetSwipe = MutableStateFlow(1)

    /** 1: the Home cards slide on their own, every [cardAutoSecs] seconds. */
    val cardAuto = MutableStateFlow(0)

    /** 1 while Liquid glass is on in Settings: the Home cards, widget and Explore cards take the glass look too. Set by the app. */
    val liquidAll = MutableStateFlow(0)

    /** The mini player's progress look that matches the widget's [yearProgress] choice, so the bars look the same everywhere. */
    fun miniFromYear(y: Int): Int = if (miniBar.value in 0..3) miniBar.value else when (y) {
        0, 3, 9, 11 -> 2
        4 -> 0
        7, 8, 10 -> 3
        else -> 1
    }

    /** Explore card look: 0 posters, 1 neon night, 2 aurora glass, 3 soft pastel, 4 outline, 5 story rings, 6 neon photo. */
    val exploreStyle = MutableStateFlow(0)
    val cardAutoSecs = MutableStateFlow(6)

    /** The widget's mode button: 0 shuffle, 1 repeat, 2 infinity (repeat one). Hold to change. */
    val widgetModeKind = MutableStateFlow(0)

    /** 1 keeps the bottom mini player on Home while the Widget card is shown. */
    val widgetKeepMini = MutableStateFlow(0)

    /** 1: the Replay cards take their colours from the cover they show; 0 keeps each design's own colours. */
    val replayDynamic = MutableStateFlow(1)

    /** The cover of the song playing now, for the glass Settings background. Set by the app. */
    val nowCover = MutableStateFlow<String?>(null)
    /** The cover of what was on last, so the background keeps its colours after playing stops. */
    val lastCover = MutableStateFlow<String?>(null)

    /** The line under the mini player: -1 same as the widget, 0 off, 1 line, 2 glow, 3 dots. */
    val miniBar = MutableStateFlow(-1)
    /** The player's background: 0 from the song's cover, 1 from the design's colours, 2 a blend of both. */
    val playerFadeSource = MutableStateFlow(0)
    /** How soft the player's colours are, 0..100 (higher is paler and creamier). */
    val playerSoftness = MutableStateFlow(55)
    /** 1 lets the player's colours drift slowly. */
    val playerMoving = MutableStateFlow(1)
    /** 1: the classic player also gets the soft, rich background made from the artwork. */
    val playerSoftBg = MutableStateFlow(1)
    /** Audiomix: 1 once a Player theme is picked in Settings, so it shows instead of the soft wash. */
    val playerThemeChosen = MutableStateFlow(0)
    /** Cover entrance: 0 off, 1 soft, 2 deep. The cover starts large in the upper half and settles down with a fade. */
    val playerCoverDrop = MutableStateFlow(0)
    // Audiomix: three of Prism's settings.
    val pauseOnMute = MutableStateFlow(0)
    val playerScreenOn = MutableStateFlow(0)
    val lockPortrait = MutableStateFlow(0)
    /** Recents: 0 latest played, 1 by title, 2 by artist; and 1 for a grid. */
    val recentsSort = MutableStateFlow(0)
    val recentsGrid = MutableStateFlow(0)
    /** The status bar hidden on every page: 1 on. */
    val hideStatusBarAll = MutableStateFlow(0)
    /** Grain over the whole screen: 0 off, 1 soft, 2 film, 3 heavy, 4 like the player, 5 fine, 6 coarse, 7 the theme's own. */
    val screenGrain = MutableStateFlow(0)
    /** Audiomix: the grain drifts like sand in the wind: 1 on, 0 still. */
    val grainMotion = MutableStateFlow(1)
    /** The little bar at the top of the main player: 1 shown. */
    val playerHandle = MutableStateFlow(0)
    /** Hold something to edit it — mark songs, change pictures: 1 on. */
    val holdToEdit = MutableStateFlow(1)
    /** The order of Home, Explore and Library on the nav bar: one of six (0 as they come). */
    val navOrder = MutableStateFlow(0)
    /** Orion Store's colour palettes: 0 Orion, 1 Ocean … ; -1 the app's own colours. */
    val orionPalette = MutableStateFlow(0)
    /** How dark the dark theme is: 0 dark, 1 dusk (softer), 2 OLED black. */
    val darkTone = MutableStateFlow(0)
    /** The order of lyrics, video and up next on the player: one of six. */
    val playerRowOrder = MutableStateFlow(0)
    /** True while the "Rearrange tabs" list is open. */
    val navRearranging = MutableStateFlow(false)
    /** The audio quality words under the progress bar ("Upgrading quality", "Lossless"): 1 shown. */
    val showQualityBadge = MutableStateFlow(0)
    /** A grey veil that quietens every colour: 0 off, 1 light, 2 deeper. */
    val screenGrey = MutableStateFlow(0)
    /** One of the 200 quiet backgrounds behind the app (see Backdrops), 0 for none. */
    val backdrop = MutableStateFlow(0)
    /** The main player design: -1 the one that goes with the Home design, 0 classic, 1..200 a chosen one. */
    val playerDesign = MutableStateFlow(-1)

    /** The Home design (1..200) that dresses the whole app; 0 keeps the classic look. */
    val homeDesign = MutableStateFlow(0)
    /** Changes to the chosen design; -1 keeps what the design itself says. */
    val hdPalette = MutableStateFlow(-1)
    val hdNav = MutableStateFlow(-1)
    val hdIcons = MutableStateFlow(-1)
    val hdShape = MutableStateFlow(-1)
    val hdMini = MutableStateFlow(-1)
    val hdBackground = MutableStateFlow(-1)
    val hdGrain = MutableStateFlow(-1)
    val hdAccent = MutableStateFlow(-1)
    val hdLayout = MutableStateFlow(-1)
    val hdExplore = MutableStateFlow(-1)
    val hdSections = MutableStateFlow(-1)
    /** Home's top with a design on: -1 the design's own, 1 the design's and your card/widget, 2 only your card/widget, 3 nothing. */
    val hdCard = MutableStateFlow(-1)
    /** The period Home's listening card covers: 0 this year, 1 today, 2 this week, 3 this month, 4 all time. */
    val homePeriod = MutableStateFlow(0)
    /** How strong the design's colours are, 0..100. */
    val hdStrength = MutableStateFlow(45)

    /** Every setting by its saved name. */
    val all: Map<String, MutableStateFlow<Int>> = mapOf(
        "mini_bar" to miniBar,
        "pause_on_mute" to pauseOnMute,
        "player_screen_on" to playerScreenOn,
        "lock_portrait" to lockPortrait,
        "recents_sort" to recentsSort,
        "recents_grid" to recentsGrid,
        "hide_status_bar_all" to hideStatusBarAll,
        "player_fade_source" to playerFadeSource,
        "player_softness" to playerSoftness,
        "player_moving" to playerMoving,
        "player_soft_bg" to playerSoftBg,
        "player_theme_chosen" to playerThemeChosen,
        "player_cover_drop2" to playerCoverDrop,
        "screen_grain" to screenGrain,
        "grain_motion" to grainMotion,
        "player_handle" to playerHandle,
        "hold_to_edit" to holdToEdit,
        "nav_order" to navOrder,
        "orion_palette" to orionPalette,
        "dark_tone" to darkTone,
        "player_row_order" to playerRowOrder,
        "quality_badge" to showQualityBadge,
        "screen_grey" to screenGrey,
        "backdrop" to backdrop,
        "player_design" to playerDesign,
        "home_design" to homeDesign,
        "hd_palette" to hdPalette,
        "hd_nav" to hdNav,
        "hd_icons" to hdIcons,
        "hd_shape" to hdShape,
        "hd_mini" to hdMini,
        "hd_background" to hdBackground,
        "hd_grain" to hdGrain,
        "hd_accent" to hdAccent,
        "hd_card" to hdCard,
        "home_period" to homePeriod,
        "hd_layout" to hdLayout,
        "hd_explore" to hdExplore,
        "hd_sections" to hdSections,
        "colour_strength" to hdStrength,
        "accent" to accent,
        "show_picks" to showPicks,
        "show_song_mix" to showSongMix,
        "show_moods" to showMoods,
        "show_recents" to showRecents,
        "home_lyrics" to homeLyrics,
        "show_listen_again" to showListenAgain,
        "show_greeting" to showGreeting,
        "picks_across" to picksAcross,
        "song_mix_size" to songMixSize,
        "discovery" to discovery,
        "new_only_radio" to newOnlyRadio,
        "cover_corners" to coverCorners,
        "lyrics_size" to lyricsSize,
        "lyrics_spacing" to lyricsSpacing,
        "lyrics_dim" to lyricsDim,
        "dark_style" to darkStyle,
        "light_style" to lightStyle,
        "bold_text" to boldText,
        "song_style" to songStyle,
        "show_year" to showYear,
        "year_chart" to yearChart,
        "year_colors" to yearColors,
        "year_card" to yearCard,
        "glass_style" to glassStyle,
        "show_mini_player" to showMiniPlayer,
        "year_progress" to yearProgress,
        "widget_controls" to widgetControls,
        "card_auto" to cardAuto,
        "explore_style" to exploreStyle,
        "card_auto_secs" to cardAutoSecs,
        "widget_gradient" to widgetGradient,
        "widget_song" to widgetSong,
        "widget_artist" to widgetArtist,
        "widget_pos" to widgetPos,
        "widget_align" to widgetAlign,
        "widget_fade" to widgetFade,
        "dj_fade" to djFade,
        "home_layout" to homeLayout,
        "nav_style2" to navStyle,
        "widget_style" to widgetStyle,
        "app_look" to appLook,
        "dj_host_show" to djHostShow,
        "dj_voice" to djVoice,
        "dj_listen" to djListen,
        "nav_auto_hide" to navAutoHide,
        "nav_dynamic" to navDynamic,
        "nav_labels" to navLabels,
        "replay_glass" to replayGlass,
        "replay_card_look" to replayCardLook,
        "glass_opacity" to glassOpacity,
        "widget_buttons" to widgetButtons,
        "year_page" to yearPage,
        "festival_animals" to festivalAnimals,
        // Audiomix: hiding adult, Indian and AI content is built in, so it is not a stored choice.
        "corner_round" to cornerRound,
        "list_view" to listView,
        "nav_merge" to navMerge,
        "bar_design" to barDesign,
        "mini_height" to miniHeight,
        "mini_progress" to miniProgress,
        "widget_swipe" to widgetSwipe,
        "widget_mode_kind" to widgetModeKind,
        "soft_background" to softBackground,
        "falling_dots" to fallingDots,
        "karaoke" to karaoke,
        "widget_height" to widgetHeight,
        "widget_width" to widgetWidth,
        "widget_corner" to widgetCorner,
        "widget_keep_mini" to widgetKeepMini,
        "replay_dynamic" to replayDynamic,
    )

    fun songMixLength(): Int = when (songMixSize.value) { 0 -> 20; 2 -> 50; else -> 35 }

    fun unsungAlpha(): Float = when (lyricsDim.value) { 0 -> 0.28f; 2 -> 0.62f; else -> 0.45f }
}

/** Album art corners as chosen in Customize, scaled from [base]; a Home design brings its own shape. */
@Composable
fun coverShape(base: Dp): androidx.compose.ui.graphics.Shape {
    val design = HomeDesigns.rememberActive()
    if (design != null) return when (design.shape) {
        1 -> androidx.compose.foundation.shape.CircleShape
        2 -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 12, bottomStartPercent = 12)
        3 -> RoundedCornerShape(base * 0.45f)
        4 -> RoundedCornerShape(topStartPercent = 42, topEndPercent = 50, bottomEndPercent = 45, bottomStartPercent = 38)
        5 -> RoundedCornerShape(topStartPercent = 50, topEndPercent = 8, bottomEndPercent = 50, bottomStartPercent = 8)
        else -> RoundedCornerShape(base * 1.3f)
    }
    return artCorner(base.value.toInt())
}

/** Audiomix: what the Home "Your year in music" card shows. */
data class YearInMusic(
    val year: Int,
    /** Audiomix: the listening period shown, empty for the whole year — "Today", "This week", "December", "All time". */
    val periodLabel: String = "",
    val minutes: Long,
    val topArtist: String?,
    /** Minutes per month, January first. */
    val months: List<Long>,
    val songs: Int = 0,
    val artists: Int = 0,
    val topArtistCover: String? = null,
    val topArtistMinutes: Long = 0,
    val topSong: String? = null,
    val topSongArtist: String? = null,
    val topSongCover: String? = null,
    val topAlbum: String? = null,
    val topAlbumArtist: String? = null,
    val topAlbumCover: String? = null,
    val topArtists: List<YearArtist> = emptyList(),
    /** Genre name and its share in percent. */
    val genres: List<Pair<String, Int>> = emptyList(),
    /** Minutes for Monday..Sunday. */
    val weekdays: List<Long> = List(7) { 0L },
    val nightPercent: Int = 0,
    /** The five most played songs. */
    val songList: List<StatSong> = emptyList(),
    /** The five most played artists, with minutes. */
    val artistList: List<StatArtist> = emptyList(),
    /** The last seven days, oldest first: a short day name and minutes. */
    val last7: List<Pair<String, Long>> = emptyList(),
    /** Minutes listened in each hour of the day, midnight first. */
    val hours: List<Long> = emptyList(),
    /** Up to six genres with their share in percent. */
    val genreList: List<Pair<String, Int>> = emptyList(),
    val topGenreMinutes: Long = 0,
    val topGenrePlays: Int = 0,
    /** True when no genres are known yet and [genreList] shows each top artist's share instead. */
    val genresFromArtists: Boolean = false,
    /** The month (1..12) with the most listening. */
    val bestMonth: Int = 0,
)

/** The card's heading: the year, or the period chosen ("Today", "This week"…). */
val YearInMusic.title: String get() = periodLabel.ifEmpty { year.toString() }

/** For a sentence: "this year", "today", "this week", "in December". */
val YearInMusic.inText: String get() = when {
    periodLabel.isEmpty() -> "this year"
    periodLabel == "All time" -> "of all time"
    periodLabel.startsWith("This") || periodLabel == "Today" -> periodLabel.lowercase()
    else -> "in $periodLabel"
}

/** The year story card to open on, set by the Home card that was tapped; read once. */
object YearStoryStart {
    @Volatile var slide: String? = null
}

data class YearArtist(val name: String, val cover: String?)
data class StatSong(val title: String, val artist: String, val cover: String?, val minutes: Long, val plays: Int, val song: com.music.bitchord.data.model.Song? = null)
data class StatArtist(val name: String, val cover: String?, val minutes: Long, val browseId: String? = null)

/** Audiomix: how shared screens save a setting (the app sets [save]); and Home sections you've hidden or moved. */
object CustomizeStore {
    @Volatile var save: ((String, Int) -> Unit)? = null
    @Volatile var saveText: ((String, String) -> Unit)? = null
    @Volatile var readText: ((String) -> String?)? = null
    fun set(name: String, value: Int) {
        Customize.all[name]?.value = value
        save?.invoke(name, value)
    }
}

object HomeEdits {
    private const val SEP = "\u001F"
    /** Section titles (lower case) you've hidden from Home. */
    val hidden = kotlinx.coroutines.flow.MutableStateFlow<Set<String>>(emptySet())
    /** Section titles you've moved, top first; negative weight sends one to the bottom. */
    val order = kotlinx.coroutines.flow.MutableStateFlow<Map<String, Int>>(emptyMap())

    fun load(hiddenText: String?, orderText: String?) {
        hidden.value = hiddenText.orEmpty().split(SEP).filter { it.isNotBlank() }.toSet()
        order.value = orderText.orEmpty().split(SEP).mapNotNull { e ->
            val k = e.substringBeforeLast('=', ""); val v = e.substringAfterLast('=').toIntOrNull()
            if (k.isBlank() || v == null) null else k to v
        }.toMap()
    }
    private fun persist() {
        CustomizeStore.saveText?.invoke("home_hidden", hidden.value.joinToString(SEP))
        CustomizeStore.saveText?.invoke("home_order", order.value.entries.joinToString(SEP) { "${it.key}=${it.value}" })
    }
    fun hide(title: String) { hidden.value = hidden.value + title.trim().lowercase(); persist() }
    fun showAll() { hidden.value = emptySet(); persist() }
    fun toTop(title: String) {
        val top = (order.value.values.maxOrNull() ?: 0) + 1
        order.value = order.value + (title.trim().lowercase() to top); persist()
    }
    fun toBottom(title: String) {
        val bottom = (order.value.values.minOrNull() ?: 0).coerceAtMost(0) - 1
        order.value = order.value + (title.trim().lowercase() to bottom); persist()
    }
    fun weight(title: String): Int = order.value[title.trim().lowercase()] ?: 0
    /** True while the "Rearrange sections" list is open. */
    val rearranging = kotlinx.coroutines.flow.MutableStateFlow(false)
    /** Saves [titles] as Home's order, first on top. */
    fun setOrder(titles: List<String>) {
        order.value = order.value + titles.mapIndexed { i, t -> t.trim().lowercase() to (titles.size - i) * 10 }
        persist()
    }
}

/** What the Home card pages can do: play songs and open an artist, set by the app. */
object StatActions {
    @Volatile var play: ((List<com.music.bitchord.data.model.Song>, Int) -> Unit)? = null
    @Volatile var openArtist: ((String, String) -> Unit)? = null
}

/** Interesting facts fetched online (artists, songs, charts) for the Did you know card. */
object OnlineFacts {
    val facts = MutableStateFlow<List<String>>(emptyList())
    /** What the Gemini fetch is doing, shown in Settings. */
    val status = MutableStateFlow("")
    @Volatile var day: Long = -1L
}

/**
 * Audiomix AI DJ: while it is on, [startMs] is where the 40-second window of the
 * current song begins, and the player's progress bar and times follow that
 * window instead of the whole song. Null when the DJ is off.
 */
object AiDjSegment {
    const val LENGTH_MS = 40_000L
    val startMs = MutableStateFlow<Long?>(null)
}

/** Audiomix: what the Widget year card needs to act as a mini player. */
class YearPlayerControls(
    /** 0..1 along the current song, read while drawing so it never recomposes Home. */
    val progress: () -> Float,
    /** Seconds played shown under the bar, and the end label ("0:40" for the DJ). */
    val elapsedLabel: () -> String = { "" },
    /** The heart: whether the playing song is liked, and the tap that likes the full song. */
    val liked: () -> Boolean = { false },
    val onLike: () -> Unit = {},
    val endLabel: () -> String = { "" },
    val onPlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    /** Drag on the widget's bar: the fraction (0..1) to jump to. */
    val onSeek: (Float) -> Unit = {},
    /** Whether shuffle (0), repeat (1) or infinity (2) is on, and the tap that toggles it. */
    val modeActive: (Int) -> Boolean = { false },
    val onMode: (Int) -> Unit = {},
)


/** Audiomix: what Home's lyric cards show — the lines of the song playing, with their start times. */
object HomeLive {
    val lyrics = MutableStateFlow<List<Pair<Long, String>>>(emptyList())
}
