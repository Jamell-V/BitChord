package com.music.bitchord.data

import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song

/**
 * Audiomix: what is left out of suggestions unless you search for it — Indian, AI-made and
 * adult music, podcasts and audiobooks. It goes by the words and names on each item, so it
 * catches most of them rather than every one.
 */
object ContentFilter {
    @Volatile var hideIndian = true
    @Volatile var hideAi = true
    @Volatile var hideAdult = true

    // Devanagari through Sinhala: the scripts of the subcontinent.
    private val indianScript = Regex("[\\u0900-\\u0DFF]")
    private val indianWords = Regex(
        "\\b(bhagavad|gita|krishna|bhakti|vedanta|indian|hindi|bollywood|tollywood|kollywood|punjabi|tamil|telugu|bhojpuri|malayalam|kannada|marathi|gujarati|haryanvi|bengali|" +
            "bhajan|aarti|desi|t-series|tseries|zee music|saregama|sony music india|tips official|speed records|aditya music|yrf|" +
            "kuku fm|pocket fm|beerbiceps|ranveer allahbadia|raj shamani|" +
            "mika singh|gurlez akhtar|karamjit anmol|gulab sidhu|kambi|sidhu moose ?wala|diljit|karan aujla|ap dhillon|arijit|neha kakkar|badshah|yo yo honey|guru randhawa|jass manak|parmish verma|ammy virk|shreya ghoshal|anirudh|pritam|a\\.? ?r\\.? rahman|sidhu|jatt|sardaar|sarpanch|" +
            "india|hindustani|sandeep maheshwari|sadhguru|gaur gopal|vivek bindra|josh talks|kahani|akshar|" +
            "arijit singh|neha kakkar|badshah|shreya ghoshal|pritam|jubin nautiyal|diljit|ap dhillon|karan aujla|sidhu moose ?wala|" +
            "jio|dhurandhar|jiosaavn|saavn|sony liv|zee ?5|eros now|shemaroo|lahari|think music|mango music|white hill|geet mp3|desi melodies|" +
            "ishq|pyaar|mohabbat|zindagi|deewana|saiyaara|saiyara|kesariya|qawwali|filmi|mumbai|delhi|bharat\\w*|hindustan|" +
            "shashwat sachdev|sachin[- ]jigar|vishal[- ]shekhar|shankar[- ]ehsaan[- ]loy|ajay[- ]atul|amit trivedi|himesh reshammiya|mithoon|tanishk bagchi|" +
            "b praak|jasmine sandlas|hanumankind|anuv jain|prateek kuhad|faheem abdullah|sunidhi chauhan|armaan malik|raftaar|krsna|" +
            "devi sri prasad|thaman|ilaiyaraaja|yuvan shankar raja|harris jayaraj|g\\.? ?v\\.? prakash|hesham abdul wahab|" +
            "shah rukh khan|salman khan|aamir khan|amitabh bachchan|deepika padukone|ranveer singh|" +
            "anirudh ravichander|sid sriram|lata mangeshkar|kishore kumar|sonu nigam|alka yagnik|udit narayan|kumar sanu|honey singh|" +
            "guru randhawa|darshan raval|vishal mishra|sachet tandon|a\\.? ?r\\.? rahman)\\b",
        RegexOption.IGNORE_CASE,
    )
    // "AI" in capitals only, so names like Ai or Aiden stay.
    private val aiCapitals = Regex("(?<![\\w'])A\\.?I\\.?(?![\\w'])")
    private val aiWords = Regex("\\b(ai[- ](generated|cover|music|song|version|voice)|suno|udio|made with ai)\\b", RegexOption.IGNORE_CASE)
    private val adultWords = Regex(
        "\\b(porn\\w*|xxx|nsfw|18\\+|onlyfans|nude\\w*|naked|erotic\\w*|hentai|strip ?club|striptease|sex tape|sex stor\\w+|asmr kissing)\\b",
        RegexOption.IGNORE_CASE,
    )

    fun blocked(vararg texts: String?): Boolean {
        val text = texts.filterNotNull().joinToString(" \u2022 ")
        // Asked of every card on every redraw, so each answer is worked out once.
        val key = "${if (hideIndian) 1 else 0}${if (hideAi) 1 else 0}${if (hideAdult) 1 else 0}$text"
        answers[key]?.let { return it }
        if (answers.size > 20_000) answers.clear()
        return judge(text).also { answers[key] = it }
    }

    private val answers = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

    private fun judge(text: String): Boolean {
        return (hideIndian && (indianScript.containsMatchIn(text) || indianWords.containsMatchIn(text))) ||
            (hideAi && (aiCapitals.containsMatchIn(text) || aiWords.containsMatchIn(text))) ||
            (hideAdult && adultWords.containsMatchIn(text))
    }

    fun songs(list: List<Song>): List<Song> = list.filterNot { blocked(it.title, it.artist) }

    fun results(list: List<SearchResult>): List<SearchResult> = list.filterNot {
        when (it) {
            is SearchResult.Track -> blocked(it.song.title, it.song.artist)
            is SearchResult.TopTrack -> blocked(it.song.title, it.song.artist)
            is SearchResult.Browse -> blocked(it.item.title, it.item.subtitle)
        }
    }

    fun shelves(list: List<HomeShelf>): List<HomeShelf> = list.mapNotNull { shelf ->
        if (blocked(shelf.title)) return@mapNotNull null
        val items = shelf.items.filterNot { blocked(it.title, it.subtitle) }
        if (items.isEmpty()) null else shelf.copy(items = items)
    }

    /** The searches that Browse's tiles run: what they list is a suggestion, so it is filtered too. */
    private val categories = setOf(
        "podcast", "audiobook", "daily mix", "new releases", "fresh finds", "upcoming releases", "top charts", "trending",
        "mood", "workout", "chill", "sleep", "party", "at home", "discover weekly", "radio", "surround sound",
    )

    fun isCategory(query: String) = query.trim().lowercase() in categories
}
