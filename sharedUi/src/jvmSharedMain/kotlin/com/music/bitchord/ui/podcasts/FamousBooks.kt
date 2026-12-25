package com.music.bitchord.ui.podcasts

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import kotlinx.coroutines.sync.withPermit
import androidx.compose.runtime.LaunchedEffect
import com.music.bitchord.data.Podcasts
import com.music.bitchord.ui.components.Busy
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.LibriVox
import com.music.bitchord.ui.appCorner
import com.music.bitchord.ui.components.Cover
import com.music.bitchord.ui.components.officialArt
import kotlinx.coroutines.launch

internal class Book(val title: String, val author: String)

private fun books(vararg list: String) = list.map { Book(it.substringBefore(" / "), it.substringAfter(" / ")) }

/** The best known books of each shelf, the most famous first. */
private val Shelves: Map<String, List<Book>> = mapOf(
    "Classics" to books("Pride and Prejudice / Jane Austen", "The Adventures of Sherlock Holmes / Arthur Conan Doyle", "The Great Gatsby / F. Scott Fitzgerald", "Alice's Adventures in Wonderland / Lewis Carroll", "Frankenstein / Mary Shelley", "Dracula / Bram Stoker", "Jane Eyre / Charlotte Bronte", "Moby Dick / Herman Melville", "Great Expectations / Charles Dickens", "Crime and Punishment / Fyodor Dostoyevsky", "War and Peace / Leo Tolstoy", "The Count of Monte Cristo / Alexandre Dumas"),
    "Fiction & Literature" to books("A Tale of Two Cities / Charles Dickens", "Wuthering Heights / Emily Bronte", "The Picture of Dorian Gray / Oscar Wilde", "Anna Karenina / Leo Tolstoy", "Les Miserables / Victor Hugo", "Don Quixote / Miguel de Cervantes", "The Brothers Karamazov / Fyodor Dostoyevsky", "Oliver Twist / Charles Dickens", "The Scarlet Letter / Nathaniel Hawthorne", "Heart of Darkness / Joseph Conrad"),
    "Mystery & Thriller" to books("The Adventures of Sherlock Holmes / Arthur Conan Doyle", "The Hound of the Baskervilles / Arthur Conan Doyle", "The Mysterious Affair at Styles / Agatha Christie", "A Study in Scarlet / Arthur Conan Doyle", "The Moonstone / Wilkie Collins", "The Secret Adversary / Agatha Christie", "The Woman in White / Wilkie Collins", "The Thirty-Nine Steps / John Buchan"),
    "Romance" to books("Pride and Prejudice / Jane Austen", "Jane Eyre / Charlotte Bronte", "Sense and Sensibility / Jane Austen", "Emma / Jane Austen", "Persuasion / Jane Austen", "Wuthering Heights / Emily Bronte", "North and South / Elizabeth Gaskell", "A Room with a View / E. M. Forster"),
    "Sci-Fi & Fantasy" to books("The War of the Worlds / H. G. Wells", "The Time Machine / H. G. Wells", "Twenty Thousand Leagues Under the Sea / Jules Verne", "The Wonderful Wizard of Oz / L. Frank Baum", "A Princess of Mars / Edgar Rice Burroughs", "Journey to the Center of the Earth / Jules Verne", "The Invisible Man / H. G. Wells", "The Lost World / Arthur Conan Doyle"),
    "Horror" to books("Dracula / Bram Stoker", "Frankenstein / Mary Shelley", "The Strange Case of Dr. Jekyll and Mr. Hyde / Robert Louis Stevenson", "The Turn of the Screw / Henry James", "Carmilla / Le Fanu", "The Call of Cthulhu / Lovecraft"),
    "Comedy & Humor" to books("Three Men in a Boat / Jerome K. Jerome", "The Importance of Being Earnest / Oscar Wilde", "My Man Jeeves / P. G. Wodehouse", "The Diary of a Nobody / George Grossmith", "Right Ho, Jeeves / P. G. Wodehouse"),
    "Young Adult" to books("Treasure Island / Robert Louis Stevenson", "Little Women / Louisa May Alcott", "The Adventures of Tom Sawyer / Mark Twain", "The Adventures of Huckleberry Finn / Mark Twain", "Anne of Green Gables / Montgomery", "The Call of the Wild / Jack London"),
    "Kids & Family" to books("Alice's Adventures in Wonderland / Lewis Carroll", "The Wonderful Wizard of Oz / L. Frank Baum", "Peter Pan / J. M. Barrie", "The Secret Garden / Frances Hodgson Burnett", "The Jungle Book / Rudyard Kipling", "The Wind in the Willows / Kenneth Grahame", "Black Beauty / Anna Sewell"),
    "Self-Help" to books("As a Man Thinketh / James Allen", "The Science of Getting Rich / Wattles", "Meditations / Marcus Aurelius", "Self-Reliance / Emerson", "Up from Slavery / Booker T. Washington"),
    "Business & Careers" to books("The Art of War / Sun Tzu", "The Art of Money Getting / Barnum", "The Science of Getting Rich / Wattles", "The Prince / Machiavelli"),
    "Money & Investing" to books("The Science of Getting Rich / Wattles", "The Art of Money Getting / Barnum", "The Wealth of Nations / Adam Smith", "Acres of Diamonds / Conwell"),
    "Biography & Memoir" to books("Narrative of the Life of Frederick Douglass / Frederick Douglass", "The Autobiography of Benjamin Franklin / Benjamin Franklin", "Up from Slavery / Booker T. Washington", "The Story of My Life / Helen Keller", "Twelve Years a Slave / Solomon Northup"),
    "Nonfiction" to books("The Art of War / Sun Tzu", "Meditations / Marcus Aurelius", "The Souls of Black Folk / Du Bois", "Walden / Thoreau", "On the Origin of Species / Charles Darwin"),
    "History" to books("The Histories / Herodotus", "The History of the Peloponnesian War / Thucydides", "The History of the Decline and Fall of the Roman Empire / Gibbon"),
    "Philosophy" to books("Meditations / Marcus Aurelius", "The Republic / Plato", "Beyond Good and Evil / Nietzsche", "Thus Spake Zarathustra / Nietzsche", "Nicomachean Ethics / Aristotle"),
    "Science & Technology" to books("On the Origin of Species / Charles Darwin", "Relativity / Einstein", "The Voyage of the Beagle / Charles Darwin"),
    "Religion & Spirituality" to books("The Pilgrim's Progress / John Bunyan", "Confessions / Augustine", "The Imitation of Christ / Kempis", "Orthodoxy / Chesterton"),
    "Poetry" to books("The Raven / Edgar Allan Poe", "Leaves of Grass / Walt Whitman", "The Odyssey / Homer", "The Iliad / Homer", "Paradise Lost / John Milton"),
    "Politics" to books("The Prince / Machiavelli", "Common Sense / Thomas Paine", "The Communist Manifesto / Marx", "On Liberty / John Stuart Mill"),
)

/** The famous books for a category; "All audiobooks" holds the head of the big shelves. */
internal fun famousBooks(category: String): List<Book> = Shelves[category] ?: if (category == "All audiobooks") {
    listOf("Classics", "Mystery & Thriller", "Sci-Fi & Fantasy", "Kids & Family", "Self-Help", "Biography & Memoir")
        .flatMap { Shelves.getValue(it).take(4) }.distinctBy { it.title }
} else emptyList()

private fun Modifier.coverShape() = this.fillMaxWidth().aspectRatio(1f)

/** A book under its own published cover; a tap opens its chapters. */
/** A couple at a time, so finding books never crowds out what was asked for. */
private val preloading = kotlinx.coroutines.sync.Semaphore(2)

@Composable
internal fun BookCard(book: Book, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var state by remember(book.title) { mutableStateOf("") }
    val art = officialArt(null, "${book.title} by ${book.author}", "", "audiobook")
    // Found while the cover is on screen, so a tap opens it at once.
    LaunchedEffect(book.title, art) {
        if (art == null) return@LaunchedEffect
        kotlinx.coroutines.delay(700)
        preloading.withPermit { runCatching { LibriVox.book(book.title, book.author, art)?.let { Podcasts.feed(it) } } }
    }
    Column(
        modifier.clickable {
            if (state == "Opening\u2026") return@clickable
            state = "Opening\u2026"
            scope.launch {
                val show = LibriVox.book(book.title, book.author, art)
                state = if (show == null) "Couldn't open. Tap to retry." else ""
                if (show != null) PodcastNav.open(PodcastPage.Show(show))
            }
        },
    ) {
        Box(
            Modifier.coverShape().clip(appCorner(8)).background(Color(0xFF1E3264)),
            contentAlignment = Alignment.Center,
        ) {
            // The title stands in until, or unless, the cover is found.
            if (art == null) Text(book.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(10.dp))
            else FramedCover(art, book.title, Modifier.coverShape())
            if (state == "Opening\u2026") Box(Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xB3000000)), contentAlignment = Alignment.Center) {
                Busy(24.dp, Color.White)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(book.title, color = MaterialTheme.colorScheme.onBackground, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(state.ifEmpty { book.author }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** An audiobook as one line among the new episodes; a tap opens its chapters. */
@Composable
internal fun BookLine(book: Book) {
    val scope = rememberCoroutineScope()
    var state by remember(book.title) { mutableStateOf("") }
    val art = officialArt(null, "${book.title} by ${book.author}", "", "audiobook")
    Row(
        Modifier.fillMaxWidth().clickable {
            if (state == "Opening\u2026") return@clickable
            state = "Opening\u2026"
            scope.launch {
                val show = LibriVox.book(book.title, book.author, art)
                state = if (show == null) "Couldn't open. Tap to retry." else ""
                if (show != null) PodcastNav.open(PodcastPage.Show(show))
            }
        }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FramedCover(art, book.title, Modifier.size(56.dp), 226, 4.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(book.title, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(state.ifEmpty { "Audiobook \u2022 ${book.author}" }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
