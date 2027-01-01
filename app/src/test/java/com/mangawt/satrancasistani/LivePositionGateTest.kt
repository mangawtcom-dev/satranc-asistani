package com.mangawt.satrancasistani
class LivePositionGateTest {
    @org.junit.Test
    fun requiresConsecutiveReliablePlacements() {
        val gate = LivePositionGate()
        val start = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w"
        val moved = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b"
        repeat(2) { check(!gate.confirmed(moved,true)) }
        check(!gate.confirmed(start,true))
        check(!gate.confirmed(null,true))
        check(!gate.confirmed(start,true))
        check(gate.confirmed(start,true))
        check(!gate.confirmed(moved,false))
        check(gate.confirmed(moved,false))
    }
}
