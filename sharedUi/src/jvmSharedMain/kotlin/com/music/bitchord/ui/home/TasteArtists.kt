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

    // Known names that are not offered in the first picker.
    private val others: List<String> = (
        "Charley Pride|Dwight Yoakam|Daryle Singletary|Drew Baldridge|Merle Haggard|Waylon Jennings|Loretta Lynn|Tammy Wynette|Patsy Cline|Hank Williams|Hank Williams Jr.|Ronnie Milsap|Alabama|Clint Black|Travis Tritt|Joe Diffie|Mark Chesnutt|Tracy Lawrence|Sammy Kershaw|Collin Raye|John Michael Montgomery|Toby Keith|Kenny Chesney|Brad Paisley|Blake Shelton|Jason Aldean|Luke Bryan|Thomas Rhett|Chris Young|Josh Turner|Trace Adkins|Gary Allan|Dierks Bentley|Joe Nichols|Easton Corbin|Scotty McCreery|Kane Brown|Parker McCollum|Riley Green|Bailey Zimmerman|Ella Langley|Megan Moroney|Tyler Childers|Sturgill Simpson|Shania Twain|Faith Hill|Martina McBride|Trisha Yearwood|Miranda Lambert|Kelsea Ballerini|Gene Watson|Vern Gosdin|Keith Whitley|Ricky Van Shelton|Ricky Skaggs|The Judds|Restless Heart|Diamond Rio|Lonestar|Rascal Flatts|Zac Brown Band|Old Dominion|Dan + Shay|Lady A|Little Big Town|The Oak Ridge Boys|The Statler Brothers|Glen Campbell|John Denver|Eddie Rabbitt|Don Gibson|Jim Reeves|" +
        "Marty Robbins|Lee Greenwood|Earl Thomas Conley|T.G. Sheppard|Hal Ketchum|Aaron Tippin|Billy Currington|Craig Morgan|Darryl Worley|Jamey Johnson|Russell Dickerson|Warren Zeiders|Shaboozey|Nate Smith|Zach Top|Jon Pardi|Midland|Tucker Wetmore|Elton John|Billy Joel|Phil Collins|George Michael|Madonna|Prince|ABBA|Bee Gees|Lionel Richie|Celine Dion|Britney Spears|Backstreet Boys|Westlife|Boyzone|*NSYNC|Spice Girls|Katy Perry|Miley Cyrus|Selena Gomez|Demi Lovato|Halsey|Camila Cabello|Niall Horan|Zayn|Louis Tomlinson|One Direction|Maroon 5|James Arthur|James Blunt|Ellie Goulding|Jess Glynne|Anne-Marie|Rag'n'Bone Man|George Ezra|Hozier|Noah Kahan|Gracie Abrams|Chappell Roan|Myles Smith|Alex Warren|Gigi Perez|Lorde|Lana Del Rey|Doja Cat|Lizzo|SIA|P!nk|Kelly Clarkson|Christina Aguilera|Jennifer Lopez|Shakira|Enrique Iglesias|Phil Wickham|Rod Stewart|Bryan Adams|Cher|Tina Turner|The Police|Sting|Bruce Springsteen|Tom Petty|Aerosmith|Metallica|Red Hot Chili Peppers|Radiohead|Oasis|The Cranberries|Paramore|Fall Out Boy|My Chemical Romance|The 1975|Twenty One Pilots|Lukas Graham|Train|The Script|Snow Patrol|Keane|Creed|Nickelback|3 Doors Down|Goo Goo Dolls|Matchbox Twenty|Snoop Dogg|Dr. Dre|50 Cent|Ludacris|T.I.|Rick Ross|A\$AP Rocky|Kid Cudi|Lil Durk|Polo G|Roddy Ricch|DaBaby|Latto|Ice Spice|Central Cee|Stormzy|Dave|NF|Macklemore|Logic|Big Sean|Meek Mill|Wale|Offset|Quavo|Migos|OutKast|Missy Elliott|Lauryn Hill|Ja Rule|Nelly|Akon|T-Pain|Jason Derulo|Trey Songz|Omarion|Mario|Ciara|Keyshia Cole|Mary J. Blige|Monica|Brandy|Aaliyah|TLC|Destiny's Child|R. Kelly|Joe|Jagged Edge|Jodeci|K-Ci & JoJo|Babyface|Anita Baker|Barry White|Al Green|Smokey Robinson|The Temptations|Four Tops|The Isley Brothers|Earth, Wind & Fire|Kool & The Gang|Teyana Taylor|Jhene Aiko|Kehlani|Giveon|Lucky Daye|PARTYNEXTDOOR|Bryson Tiller|6LACK|Khalid|Ella Mai|Snoh Aalegra|October London|Asake|Ayra Starr|Victony|BNXN|Shallipopi|Seyi Vibez|Young Jonn|Pheelz|Focalistic|Uncle Waffles|Kabza De Small|DJ Maphorisa|Tyler ICU|Titom|Yuppe|Mas Musiq|Makhadzi|Master KG|Nasty C|Cassper Nyovest|AKA|Sjava|Ami Faku|Nomcebo Zikode|Zahara|Brenda Fassie|Yvonne Chaka Chaka|Oliver Mtukudzi|Diamond Platnumz|Harmonize|Zuchu|Rayvanny|Ali Kiba|Sauti Sol|Nyashinski|Eddy Kenzo|Jose Chameleone|Fally Ipupa|Koffi Olomide|Awilo Longomba|Papa Wemba|Angelique Kidjo|Youssou N'Dour|2Baba|P-Square|D'banj|Flavour|Phyno|Olamide|Zlatan|Naira Marley|Simi|Adekunle Gold|Johnny Drille|Sarkodie|Stonebwoy|Shatta Wale|KiDi|Kuami Eugene|King Promise|Gyakie|Amaarae|Winky D|Jah Prayzah|Lucius Banda|Yo Maps|Chile One Mr Zambia|Macky 2|Chef 187|Slapdee|Mampi|Pompi|T-Sean|Bobby East|Jemax|Y Celeb|Drifta Trek|Neo Slayer|Towela Kaira|Cleo Ice Queen|Kaladoshas|Roberto|JK|K'Millian|Danny|PK Chishala|Mordecaii zm|Kanina Kandalama|Ephraim|Kings Malembe Malembe|Abel Chungu|Suwilanji|James Sakala|Dizmo|Xaven|Triple M|Vinchenzo|Nez Long|F Jay|Blake|Brisky|Umusepela Crown|Coziem|4 Na 5|Muzo AKA Alphonso|Izrael|Tiye P|Wezi|Kayombo|Mic Burner|Ruff Kid|Stevo|Dandy Krazy|Nathaniel Bassey|Ada Ehi|Frank Edwards|Tope Alabi|Joe Mettle|Benjamin Dube|Joyous Celebration|Rebecca Malope|Spirit Of Praise|Ntokozo Mbambo|Minister Michael Mahendere|CeCe Winans|Marvin Sapp|Smokie Norful|Hezekiah Walker|Israel Houghton|William McDowell|Chris Tomlin|Casting Crowns|MercyMe|TobyMac|Zach Williams|Phil Wickham|Matt Redman|Michael W. Smith|Don Moen|Ron Kenoly|Bethel Music|Passion|Kari Jobe|Cody Carnes|Jeremy Camp|for KING & COUNTRY|Skillet|Big Daddy Weave|Third Day|Selah|Alan Jackson|Jimmy Cliff|Peter Tosh|Burning Spear|Culture|Dennis Brown|Sizzla|Capleton|Anthony B|Richie Spice|Tarrus Riley|Romain Virgo|Busy Signal|Konshens|Mavado|Gyptian|Jah Cure|Morgan Heritage|Ziggy Marley|Stephen Marley|Skip Marley|Valiant|Skillibeng|Byron Messia|Masicka|Spice"
    ).split("|")

    private fun tidy(name: String) = name.lowercase().filter { it.isLetterOrDigit() }

    private val known: Set<String> by lazy { (kinds.flatMap { it.second } + others).map(::tidy).toSet() }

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
