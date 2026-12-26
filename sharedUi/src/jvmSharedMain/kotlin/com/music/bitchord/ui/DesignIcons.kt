package com.music.bitchord.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.sharp.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Audiomix: library and folder icons that change with the Home design's icon set (0..7).
 * Each set picks both a different glyph and a different line weight, so a design's
 * Liked, Downloads and folders look different from every other design's.
 */
object DesignIcons {
    /** Audiomix's own drawn marks for Liked, Downloads and the folders: a different one per icon set. */
    fun forBrowseId(id: String, set: Int): ImageVector? {
        val w = AudiomixGlyphs.weightFor(set)
        val name = when (id) {
            "LM", "VLLM" -> "liked${set.mod(8)}"
            "local:downloads" -> "down${set.mod(4)}"
            "local:all" -> "folder${set.mod(4)}"
            "local:cache" -> "cache${set.mod(4)}"
            "local:webdav" -> "cloud"
            "local:smb" -> "network"
            else -> return null
        }
        return AudiomixGlyphs.glyph(name, w)
    }

    fun heart(s: Int): ImageVector = when (s % 8) {
        0 -> com.music.bitchord.ui.icons.PrismGlyphs.HeartFilled
        1 -> com.music.bitchord.ui.icons.PrismGlyphs.Heart
        2 -> Icons.Sharp.Favorite
        3 -> Icons.Outlined.VolunteerActivism
        4 -> com.music.bitchord.ui.icons.PrismGlyphs.Heart
        5 -> com.music.bitchord.ui.icons.PrismGlyphs.HeartFilled
        6 -> Icons.Outlined.ThumbUp
        else -> com.music.bitchord.ui.icons.PrismGlyphs.HeartFilled
    }

    fun download(s: Int): ImageVector = when (s % 8) {
        0 -> Icons.Rounded.Download
        1 -> Icons.Outlined.FileDownload
        2 -> Icons.Sharp.DownloadForOffline
        3 -> Icons.Outlined.CloudDownload
        4 -> Icons.Rounded.DownloadForOffline
        5 -> Icons.Filled.ArrowCircleDown
        6 -> Icons.Outlined.Download
        else -> Icons.Rounded.SaveAlt
    }

    fun folder(s: Int): ImageVector = when (s % 8) {
        0 -> com.music.bitchord.ui.icons.PrismGlyphs.Folder
        1 -> Icons.Outlined.FolderOpen
        2 -> Icons.Sharp.LibraryMusic
        3 -> com.music.bitchord.ui.icons.PrismGlyphs.Album
        4 -> com.music.bitchord.ui.icons.PrismGlyphs.QueueMusic
        5 -> Icons.Filled.FolderSpecial
        6 -> com.music.bitchord.ui.icons.PrismGlyphs.Library
        else -> com.music.bitchord.ui.icons.PrismGlyphs.Album
    }

    fun cache(s: Int): ImageVector = when (s % 8) {
        0 -> Icons.Rounded.Storage
        1 -> com.music.bitchord.ui.icons.PrismGlyphs.History
        2 -> Icons.Sharp.Cached
        3 -> Icons.Outlined.Inventory2
        4 -> com.music.bitchord.ui.icons.PrismGlyphs.Sync
        5 -> Icons.Filled.Bolt
        6 -> Icons.Outlined.Storage
        else -> com.music.bitchord.ui.icons.PrismGlyphs.History
    }

    fun cloud(s: Int): ImageVector = when (s % 8) {
        0 -> Icons.Rounded.Cloud
        1 -> Icons.Outlined.Cloud
        2 -> Icons.Sharp.CloudQueue
        3 -> Icons.Outlined.CloudQueue
        4 -> Icons.Rounded.CloudCircle
        5 -> Icons.Filled.Cloud
        6 -> Icons.Outlined.FilterDrama
        else -> Icons.Rounded.CloudQueue
    }

    fun network(s: Int): ImageVector = when (s % 8) {
        0 -> Icons.Rounded.Lan
        1 -> Icons.Outlined.Lan
        2 -> Icons.Sharp.Dns
        3 -> Icons.Outlined.Router
        4 -> Icons.Rounded.Dns
        5 -> Icons.Filled.Hub
        6 -> Icons.Outlined.Hub
        else -> Icons.Rounded.Router
    }

    fun plus(s: Int): ImageVector = when (s % 4) {
        0 -> com.music.bitchord.ui.icons.PrismGlyphs.Add
        1 -> Icons.Outlined.AddCircleOutline
        2 -> Icons.Sharp.Add
        else -> Icons.Rounded.AddCircle
    }

    fun chevron(s: Int): ImageVector = when (s % 4) {
        0 -> Icons.Rounded.ChevronRight
        1 -> Icons.Outlined.ArrowForwardIos
        2 -> Icons.Sharp.ArrowForward
        else -> Icons.Rounded.KeyboardArrowRight
    }

    /** Previous / play / pause / next in three more glyph families (set 1..3). */
    fun transport(k: String, set: Int): ImageVector = when (set) {
        1 -> when (k) { "prev" -> com.music.bitchord.ui.icons.PrismGlyphs.Previous; "next" -> com.music.bitchord.ui.icons.PrismGlyphs.Next; "pause" -> com.music.bitchord.ui.icons.PrismGlyphs.Pause; else -> com.music.bitchord.ui.icons.PrismGlyphs.Play }
        2 -> when (k) { "prev" -> Icons.Sharp.FastRewind; "next" -> Icons.Sharp.FastForward; "pause" -> Icons.Sharp.Pause; else -> Icons.Sharp.PlayArrow }
        else -> when (k) { "prev" -> Icons.Rounded.KeyboardDoubleArrowLeft; "next" -> Icons.Rounded.KeyboardDoubleArrowRight; "pause" -> Icons.Outlined.PauseCircle; else -> com.music.bitchord.ui.icons.PrismGlyphs.PlayCircle }
    }

    fun lyrics(set: Int): ImageVector = when (set % 4) {
        0 -> Icons.Rounded.Lyrics
        1 -> Icons.Outlined.Lyrics
        2 -> Icons.Sharp.FormatQuote
        else -> Icons.Outlined.ChatBubbleOutline
    }

    fun queue(set: Int): ImageVector = when (set % 4) {
        0 -> com.music.bitchord.ui.icons.PrismGlyphs.QueueMusic
        1 -> com.music.bitchord.ui.icons.PrismGlyphs.PlaylistPlay
        2 -> Icons.Sharp.FormatListBulleted
        else -> Icons.Outlined.ViewList
    }

    fun video(set: Int): ImageVector = when (set % 4) {
        0 -> com.music.bitchord.ui.icons.PrismGlyphs.Video
        1 -> com.music.bitchord.ui.icons.PrismGlyphs.Video
        2 -> Icons.Sharp.Movie
        else -> Icons.Outlined.OndemandVideo
    }
}
