package com.fabringo.mobile

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.math.*

/** Runs on the camera's single analysis thread. No image survives a frame. */
internal class BingoCardScanner : AutoCloseable {
    private val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val readings = StableReadings()
    internal var matched = 0
        private set
    private var orientation = 0

    fun read(image: ImageProxy): String? {
        val plane = image.planes[0]
        val data = plane.buffer.duplicate()
        val offset = data.position()
        val step = max(1, min(image.width, image.height) / 400)
        val w = image.width / step
        val h = image.height / step
        val pixels = IntArray(w*h) { i ->
            data.get(offset + (i/w * plane.rowStride + i%w * plane.pixelStride)*step).toInt() and 255
        }
        return recognize(pixels, w, h, image.imageInfo.rotationDegrees)
    }

    internal fun recognize(pixels: IntArray, w: Int, h: Int, rotation: Int): String? {
        matched = 0
        val grid = findGrid(pixels, w, h)
        val code = if (grid == null) null else {
            val turn = (rotation / 90 + orientation) % 4
            val sheet = renderSheet(pixels, w, h, grid, turn)
            try {
                val result = Tasks.await(reader.process(InputImage.fromBitmap(sheet, 0)))
                val digits = Array(25) { mutableListOf<Pair<Int,String>>() }
                for (block in result.textBlocks) for (line in block.lines) for (word in line.elements) {
                    for (symbol in word.symbols) {
                        val rect = symbol.boundingBox ?: continue
                        val x = rect.centerX() / Tile
                        val y = rect.centerY() / Tile
                        if (x in 0..4 && y in 0..4 && symbol.text.toIntOrNull() != null) {
                            digits[y*5+x].add(rect.centerX() to symbol.text)
                        }
                    }
                }
                val numbers = digits.mapIndexed { i, cell ->
                    val n = cell.sortedBy { it.first }.joinToString("") { it.second }.toIntOrNull()
                    if (n != null && cell.size <= 2 && n in (i%5*15+1)..(i%5*15+15)) n else 0
                }
                matched = numbers.count { it > 0 }
                if (matched < 10) orientation = (orientation + 1) % 4
                decodeCardQr(BingoCard(numbers).qrText)?.qrText
            } catch (_: java.util.concurrent.ExecutionException) {
                null
            } finally {
                sheet.recycle()
            }
        }
        return readings.observe(code, matched, android.os.SystemClock.elapsedRealtime())
    }

    override fun close() = reader.close()
}

// A briefly unreadable digit should not discard a complete candidate.
internal class StableReadings {
    private var candidate: String? = null
    private var lastComplete = 0L

    fun observe(code: String?, matched: Int, now: Long): String? {
        if (matched < 20 || now - lastComplete > 1200) candidate = null
        if (code == null) return null
        val stable = code.takeIf { it == candidate }
        candidate = code
        lastComplete = now
        return stable
    }
}

private const val Tile = 120
private data class Patch(val x: Float, val y: Float, val size: Int)

// Find light cell backgrounds separated by the colored paper. Ignore small
// decorations, the frame and very elongated components.
private fun patches(gray: IntArray, w: Int, h: Int, threshold: Int): List<Patch> {
    val seen = BooleanArray(gray.size)
    val queue = IntArray(gray.size)
    val cells = mutableListOf<Patch>()
    val side = min(w,h)
    for (p in gray.indices) {
        if (seen[p] || gray[p] < threshold) continue
        var left = w
        var right = 0
        var top = h
        var bottom = 0
        var tail = 1
        var head = 0
        queue[0] = p
        seen[p] = true
        while (head < tail) {
            val i = queue[head++]
            val x = i%w
            val y = i/w
            left = min(left,x)
            right = max(right,x)
            top = min(top,y)
            bottom = max(bottom,y)
            for (dir in 0..3) {
                val j = when (dir) {
                    0 -> if (x > 0) i-1 else continue
                    1 -> if (x+1 < w) i+1 else continue
                    2 -> i-w
                    else -> i+w
                }
                if (j in gray.indices && !seen[j] && gray[j] >= threshold) {
                    queue[tail++] = j
                    seen[j] = true
                }
            }
        }
        val dx = right-left+1
        val dy = bottom-top+1
        if (dx in side/16..side/3 && dy in side/16..side/3 &&
            dx in (dy*.6f).toInt()..(dy*1.65f).toInt() && tail > dx*dy*.32f) {
            cells.add(Patch((left+right)/2f, (top+bottom)/2f, (dx+dy)/2))
        }
    }
    return cells
}

// Fit a projective transform from the four outer cell centers. Require
// support from the interior cells too, so unrelated white areas are ignored.
private fun findGrid(gray: IntArray, w: Int, h: Int): Matrix? {
    val hist = IntArray(256)
    for (v in gray) hist[v]++
    var count = 0
    val high = (255 downTo 0).first { count += hist[it]; count > gray.size/12 }
    var best: Matrix? = null
    var bestScore = 19f
    for (fraction in listOf(.78f,.88f,.68f)) {
        val cells = patches(gray,w,h,(high*fraction).toInt())
        if (cells.size !in 21..80) continue
        val matrix = Matrix()
        val src = floatArrayOf(0f,0f,4f,0f,4f,4f,0f,4f)
        val points = FloatArray(50)
        for (a in cells) {
            val far = cells.filter {
                val d = hypot(it.x-a.x,it.y-a.y)
                d > min(w,h)*.32f && d in a.size*2.7f..a.size*6.2f && it.size.toFloat() in a.size*.58f..a.size*1.65f
            }
            for (b in far) {
                if (b.x-a.x <= abs(b.y-a.y)) continue
                for (d in far) {
                    if (d.y-a.y <= abs(d.x-a.x)) continue
                    val cx = b.x+d.x-a.x
                    val cy = b.y+d.y-a.y
                    val c = cells.minBy { (it.x-cx).pow(2)+(it.y-cy).pow(2) }
                    if (hypot(c.x-cx,c.y-cy) > a.size*1.35f) continue
                    if (!matrix.setPolyToPoly(src,0,floatArrayOf(a.x,a.y,b.x,b.y,c.x,c.y,d.x,d.y),0,4)) continue
                    for (i in 0..24) {
                        points[2*i] = (i%5).toFloat()
                        points[2*i+1] = (i/5).toFloat()
                    }
                    matrix.mapPoints(points)
                    var score = 0f
                    for (i in 0..24) {
                        val cell = cells.minBy {
                            abs(it.x-points[i*2]) + abs(it.y-points[i*2+1])
                        }
                        val error = hypot(cell.x-points[i*2],cell.y-points[i*2+1]) / cell.size
                        score += max(0f, 1f - error * 2f)
                        if (score + 24-i <= bestScore) break
                    }
                    if (score > bestScore) {
                        bestScore = score
                        best = Matrix(matrix)
                    }
                }
            }
        }
        if (bestScore >= 23f) break
    }
    return best
}

// Rectify each cell separately and add white gutters so OCR separates
// neighboring numbers. Never send the central control label to the reader.
private fun renderSheet(gray: IntArray, w: Int, h: Int, grid: Matrix, turn: Int): Bitmap {
    val side = Tile*5
    val output = IntArray(side*side) { -1 }
    val transform = Matrix(grid).apply { preRotate(-90f*turn,2f,2f) }
    val points = FloatArray(2*Tile)
    for (i in 0..24) {
        if (i == FreeCell) continue
        for (y in 25 until 99) {
            for (x in 16 until 104) {
                points[2*x] = i%5 + (x-60)/104f
                points[2*x+1] = i/5 + (y-60)/104f
            }
            transform.mapPoints(points)
            for (x in 16 until 104) {
                val u = points[2*x].roundToInt().coerceIn(0,w-1)
                val v = points[2*x+1].roundToInt().coerceIn(0,h-1)
                val value = gray[v*w+u]
                output[(i/5*Tile+y)*side+i%5*Tile+x] = -16777216 or (value*65793)
            }
        }
    }
    return Bitmap.createBitmap(output,side,side,Bitmap.Config.ARGB_8888)
}
