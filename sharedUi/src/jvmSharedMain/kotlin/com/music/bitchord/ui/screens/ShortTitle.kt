package com.music.bitchord.ui.screens

private const val LONGEST = 34
private val brackets = Regex("\\([^)]*\\)|\\[[^\\]]*]|\u3010[^\u3011]*\u3011")
private val noise = Regex("(?i)\\b(full (length )?(audio ?books?|audio|book|album|episode)|audio ?books?|official (music )?(video|audio)|lyrics? video|unabridged)\\b")
private val basedOn = Regex("(?i)^.*\\bbased on\\s+")
private val author = Regex("(\\s+[Bb]y)?\\s+[A-Z][a-z]+\\s+[A-Z]\\.\\s*[A-Z][a-z]+\\s*$")
private val breaks = Regex("\\s*[|\u2022\u2013\u2014:]\\s*|\\s+-\\s+|\\s+[Bb][Yy]\\s+(?=[A-Z])")

/** Audiomix: the name a card wears. An upload's long title is cut down to the work's own name. */
fun shortTitle(title: String): String {
    if (title.length <= LONGEST) return title
    var name = title.replace(brackets, " ").replace(noise, " ").replace(basedOn, "").replace(Regex("\\s+"), " ").trim()
    name = name.split(breaks).firstOrNull { it.trim().length >= 3 }?.trim() ?: name
    name = name.replace(author, "").trim().trimEnd(',', '.', '-', '&').trim()
    if (name.isEmpty()) name = title
    if (name.length <= LONGEST) return name
    val cut = name.take(LONGEST)
    return cut.substringBeforeLast(' ', cut).trimEnd(',', '.', '-', '&', ' ') + "\u2026"
}
