package com.mangawt.satrancasistani

import android.content.Context
import com.github.bhlangonijr.chesslib.Board
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

data class StockfishVariation(
    val multiPv: Int,
    val depth: Int?,
    val scoreCentipawns: Int?,
    val scoreMate: Int?,
    val moves: List<String>
)

data class StockfishAnalysis(
    val bestMove: String,
    val ponderMove: String?,
    val variations: List<StockfishVariation>
)

/**
 * Runs Stockfish as a separate process and communicates over UCI.
 * Call analyze() from a worker thread, never from the UI thread.
 */
class StockfishUciEngine(context: Context) {
    private val appContext = context.applicationContext

    fun analyze(
        fen: String,
        depth: Int = 15,
        multiPv: Int = 3,
        timeoutMs: Long = 30_000L
    ): StockfishAnalysis {
        require(depth in 1..40) { "Analiz derinliği 1 ile 40 arasında olmalı." }
        require(multiPv in 1..5) { "Varyasyon sayısı 1 ile 5 arasında olmalı." }

        // Validate the position before giving it to Stockfish.
        val board = Board()
        board.loadFromFen(fen.trim())
        val normalizedFen = board.getFen()

        val engineBinary = File(appContext.applicationInfo.nativeLibraryDir, ENGINE_FILE)
        check(engineBinary.isFile) {
            "Stockfish motoru bu cihaz için APK içine eklenmemiş (${engineBinary.name})."
        }
        check(engineBinary.setExecutable(true, false) || engineBinary.canExecute()) {
            "Stockfish motor dosyası çalıştırılabilir değil."
        }

        val workingDirectory = File(appContext.filesDir, "stockfish").apply {
            if (!exists() && !mkdirs()) error("Stockfish çalışma klasörü oluşturulamadı.")
        }
        ensureNetwork(workingDirectory)

        val process = ProcessBuilder(engineBinary.absolutePath)
            .directory(workingDirectory)
            .redirectErrorStream(true)
            .start()

        val outputQueue = LinkedBlockingQueue<String>()
        val readerThread = Thread({
            try {
                BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                    while (!Thread.currentThread().isInterrupted) {
                        val line = reader.readLine() ?: break
                        outputQueue.offer(line)
                    }
                }
            } catch (_: Exception) {
                // Process teardown closes the stream.
            }
        }, "stockfish-uci-reader").apply {
            isDaemon = true
            start()
        }

        val writer = process.outputStream.bufferedWriter()
        fun send(command: String) {
            writer.write(command)
            writer.newLine()
            writer.flush()
        }

        fun readUntil(timeout: Long, predicate: (String) -> Boolean): List<String> {
            val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeout)
            val lines = mutableListOf<String>()
            while (System.nanoTime() < deadline) {
                val remaining = deadline - System.nanoTime()
                val line = outputQueue.poll(remaining, TimeUnit.NANOSECONDS)
                    ?: throw IllegalStateException("Stockfish yanıt süresi doldu.")
                lines += line
                if (predicate(line)) return lines
                check(process.isAlive) { "Stockfish motoru beklenmedik şekilde kapandı." }
            }
            throw IllegalStateException("Stockfish yanıt süresi doldu.")
        }

        try {
            send("uci")
            readUntil(10_000L) { it == "uciok" }

            send("setoption name Threads value 1")
            send("setoption name Hash value 64")
            send("setoption name MultiPV value $multiPv")
            send("isready")
            readUntil(10_000L) { it == "readyok" }

            send("ucinewgame")
            send("position fen $normalizedFen")
            send("go depth $depth")

            val infoLines = mutableListOf<String>()
            var bestMoveLine: String? = null
            val deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs)
            while (System.nanoTime() < deadline) {
                val remaining = deadline - System.nanoTime()
                val line = outputQueue.poll(remaining, TimeUnit.NANOSECONDS)
                    ?: throw IllegalStateException("Stockfish analiz süresi doldu.")
                if (line.startsWith("info ") && " score " in line && " pv " in line) {
                    infoLines += line
                }
                if (line.startsWith("bestmove ")) {
                    bestMoveLine = line
                    break
                }
                check(process.isAlive) { "Stockfish analiz sırasında kapandı." }
            }

            val bestLine = bestMoveLine
                ?: throw IllegalStateException("Stockfish geçerli bir en iyi hamle döndürmedi.")
            val (bestMove, ponderMove) = StockfishUciParser.parseBestMove(bestLine)
            check(bestMove != "0000" && bestMove != "(none)") {
                "Bu konumda oynanabilir hamle bulunamadı."
            }

            val variations = infoLines
                .mapNotNull(StockfishUciParser::parseInfo)
                .groupBy { it.multiPv }
                .mapNotNull { (_, lines) -> lines.maxByOrNull { it.depth ?: 0 } }
                .sortedBy { it.multiPv }

            return StockfishAnalysis(
                bestMove = bestMove,
                ponderMove = ponderMove,
                variations = variations
            )
        } finally {
            try {
                send("quit")
            } catch (_: Exception) {
            }
            try {
                writer.close()
            } catch (_: Exception) {
            }
            if (!process.waitFor(750, TimeUnit.MILLISECONDS)) {
                process.destroy()
                if (!process.waitFor(750, TimeUnit.MILLISECONDS)) process.destroyForcibly()
            }
            readerThread.interrupt()
        }
    }

    private fun ensureNetwork(directory: File) {
        val network = File(directory, NNUE_FILE)
        if (network.isFile && network.length() > 0L) return

        val temp = File(directory, "${NNUE_FILE}.tmp")
        appContext.assets.open("stockfish/$NNUE_FILE").use { input ->
            temp.outputStream().use { output -> input.copyTo(output) }
        }
        check(temp.renameTo(network)) { "Stockfish NNUE dosyası yerleştirilemedi." }
    }

    private companion object {
        const val ENGINE_FILE = "libstockfish.so"
        const val NNUE_FILE = "nn-1a298aa575a0.nnue"
    }
}

internal object StockfishUciParser {
    fun parseBestMove(line: String): Pair<String, String?> {
        val tokens = line.trim().split(Regex("\\s+"))
        require(tokens.size >= 2 && tokens[0] == "bestmove") { "Geçersiz bestmove satırı." }
        val ponderIndex = tokens.indexOf("ponder")
        val ponder = if (ponderIndex >= 0) tokens.getOrNull(ponderIndex + 1) else null
        return tokens[1] to ponder
    }

    fun parseInfo(line: String): StockfishVariation? {
        if (!line.startsWith("info ")) return null
        val tokens = line.trim().split(Regex("\\s+"))
        fun valueAfter(key: String): String? {
            val index = tokens.indexOf(key)
            return if (index >= 0) tokens.getOrNull(index + 1) else null
        }

        val pvIndex = tokens.indexOf("pv")
        if (pvIndex < 0 || pvIndex == tokens.lastIndex) return null
        val scoreIndex = tokens.indexOf("score")
        if (scoreIndex < 0 || scoreIndex + 2 >= tokens.size) return null

        val depth = valueAfter("depth")?.toIntOrNull()
        val multiPv = valueAfter("multipv")?.toIntOrNull() ?: 1
        val scoreType = tokens[scoreIndex + 1]
        val scoreValue = tokens[scoreIndex + 2].toIntOrNull()
        val cp = if (scoreType == "cp") scoreValue else null
        val mate = if (scoreType == "mate") scoreValue else null
        if (cp == null && mate == null) return null

        return StockfishVariation(
            multiPv = multiPv,
            depth = depth,
            scoreCentipawns = cp,
            scoreMate = mate,
            moves = tokens.drop(pvIndex + 1)
        )
    }
}
