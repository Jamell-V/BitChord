package com.music.bitchord.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.music.bitchord.ui.CustomizeStore

/**
 * Audiomix: real, well-known artists by kind of music, and the ones the listener picked. Nothing
 * a machine can hear tells an invented singer from a real one, so what is offered unasked comes
 * only from names on these lists or ones the listener plays.
 */
object TasteArtists {
    val kinds: List<Pair<String, List<String>>> = listOf(
        "Pop" to "Taylor Swift|Ed Sheeran|Adele|Bruno Mars|Billie Eilish|Ariana Grande|The Weeknd|Dua Lipa|Olivia Rodrigo|Sabrina Carpenter|Harry Styles|Justin Bieber|Rihanna|Lady Gaga|Sam Smith|Lewis Capaldi|Teddy Swims|Benson Boone|Michael Jackson|Whitney Houston|Mariah Carey|Shawn Mendes|Charlie Puth|Tate McRae",
        "Hip-Hop/Rap" to "Kendrick Lamar|Drake|J. Cole|Travis Scott|Nicki Minaj|Eminem|Kanye West|Cardi B|21 Savage|Future|Post Malone|Doechii|Megan Thee Stallion|Nas|JAY-Z|2Pac|The Notorious B.I.G.|Lil Wayne|Tyler, The Creator|GloRilla|Gunna|Lil Baby",
        "R&B/Soul" to "SZA|Beyoncé|Usher|Chris Brown|Alicia Keys|Frank Ocean|H.E.R.|Summer Walker|Brent Faiyaz|Daniel Caesar|Victoria Monét|Muni Long|Marvin Gaye|Stevie Wonder|Aretha Franklin|Luther Vandross|Toni Braxton|Boyz II Men|Ne-Yo|John Legend|Leon Thomas|Coco Jones",
        "Afrobeats" to "Burna Boy|Wizkid|Davido|Rema|Tems|Ayra Starr|Fireboy DML|Omah Lay|Ckay|Joeboy|Tiwa Savage|Yemi Alade|Mr Eazi|Kizz Daniel|Ruger|Tyla|Black Sherif|Oxlade",
        "Country/Folk" to "Luke Combs|Morgan Wallen|Chris Stapleton|Zach Bryan|Dolly Parton|George Strait|Alan Jackson|Kenny Rogers|Don Williams|Johnny Cash|Willie Nelson|Reba McEntire|Randy Travis|Brooks & Dunn|Vince Gill|Garth Brooks|Tim McGraw|Carrie Underwood|Lainey Wilson|Jelly Roll|Cody Johnson|George Jones|Conway Twitty|Keith Urban",
        "Rock" to "Queen|The Beatles|The Rolling Stones|Fleetwood Mac|Coldplay|Imagine Dragons|Linkin Park|Nirvana|Pink Floyd|Led Zeppelin|Eagles|Bon Jovi|U2|Arctic Monkeys|The Killers|Foo Fighters|Green Day|AC/DC|Guns N' Roses|OneRepublic",
        "Gospel" to "Kirk Franklin|CeCe Winans|Tasha Cobbs Leonard|Maverick City Music|Brandon Lake|Elevation Worship|Hillsong Worship|Sinach|Nathaniel Bassey|Donnie McClurkin|Yolanda Adams|Fred Hammond|Marvin Sapp|Travis Greene|Don Moen|Lauren Daigle|Forrest Frank|Mercy Chinwo",
        "Reggae/Dancehall" to "Bob Marley & The Wailers|Lucky Dube|Sean Paul|Shaggy|Koffee|Chronixx|Protoje|Vybz Kartel|Popcaan|Buju Banton|Beres Hammond|Gregory Isaacs|UB40|Damian Marley|Shenseea|Alaine",
        "Electronic" to "David Guetta|Calvin Harris|Avicii|Kygo|Martin Garrix|Marshmello|Daft Punk|The Chainsmokers|Alan Walker|Tiësto|Disclosure|Fred again..|Black Coffee|Zedd|Skrillex|Swedish House Mafia",
        "Jazz" to "Louis Armstrong|Ella Fitzgerald|Nina Simone|Miles Davis|John Coltrane|Frank Sinatra|Nat King Cole|Billie Holiday|Norah Jones|Gregory Porter|Laufey|Samara Joy|George Benson|Sade|Michael Bublé|Diana Krall",
    ).map { (kind, names) -> kind to names.split("|") }

    private fun tidy(name: String) = name.lowercase().filter { it.isLetterOrDigit() }

    private val known: Set<String> by lazy { kinds.flatMap { it.second }.map(::tidy).toSet() }

    private var held by mutableStateOf<List<String>?>(null)

    /** The artists picked on first opening; kept on the phone, so signing in changes nothing. */
    val picked: List<String>
        get() = held ?: CustomizeStore.readText?.invoke("taste_artists")?.split("\n")?.filter { it.isNotBlank() }.orEmpty()

    fun pick(names: List<String>) {
        held = names
        CustomizeStore.saveText?.invoke("taste_artists", names.joinToString("\n"))
    }

    /** Whether [credit] ("A, B & C") is led by a known name or one of the listener's [own]. */
    fun trusted(credit: String?, own: Collection<String> = emptyList()): Boolean {
        val whole = credit?.trim().orEmpty()
        if (whole.isEmpty()) return false
        val mine = (own + picked).map(::tidy).toSet()
        val names = listOf(whole, whole.substringBefore(','), whole.substringBefore(" & "), whole.substringBefore(" feat")).map(::tidy)
        return names.any { it.isNotEmpty() && (it in known || it in mine) }
    }
}
