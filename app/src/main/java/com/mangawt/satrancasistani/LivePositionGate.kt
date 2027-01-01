package com.mangawt.satrancasistani

/** An unreadable sample breaks the sequence, even if the next placement matches. */
internal class LivePositionGate {
    private var previous: String? = null

    fun confirmed(fen: String?, starting: Boolean): Boolean {
        val placement = fen?.substringBefore(' ')
        val matches = placement != null && previous == placement &&
            (!starting || placement == "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR")
        previous = placement
        return matches
    }
}
