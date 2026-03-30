package com.example.flappynhan.ui

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.media.MediaPlayer
import kotlin.random.Random
import com.example.flappynhan.R
import androidx.core.graphics.scale
import android.util.Log

class GameView(context: Context, private val isAi: Boolean = false) : View(context) {

    private val bird: Bitmap by lazy {
        val original = BitmapFactory.decodeResource(resources, R.drawable.nhanbayern)
        val scaled = original.scale(150, 150, false)
        getCircularBitmap(scaled)
    }
    private val background: Bitmap? by lazy {
        BitmapFactory.decodeResource(resources, R.drawable.background)
    }
    private val playButton: Bitmap? by lazy {
        BitmapFactory.decodeResource(resources, R.drawable.play)
    }
    private val pipeGreen: Bitmap? by lazy {
        BitmapFactory.decodeResource(resources, R.drawable.pipegreen)
    }

    // Sound effects
    private val wingSound: MediaPlayer by lazy { MediaPlayer.create(context, R.raw.wing) }
    private val pointSound: MediaPlayer by lazy { MediaPlayer.create(context, R.raw.point) }
    private val hitSound: MediaPlayer by lazy { MediaPlayer.create(context, R.raw.hit) }
    private val dieSound: MediaPlayer by lazy { MediaPlayer.create(context, R.raw.die) }

    // Pre-allocated objects for performance
    private val paint = Paint()
    private val backgroundRect = Rect()

    private var birdX = 300f
    private var birdY = 500f
    private var velocity = 0f

    private var pipeX = 0f
    private var pipeGap = 400f
    private var pipeTop = 0f
    private var pipeWidth = 200f  // Increased from 150f

    private var score = 0
    private var gameOver = false
    private var passedPipe = false
    private var soundPlayed = false  // Track if die sound has been played

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val screenWidth = width
        val screenHeight = height

        // Check if canvas is ready
        if (screenWidth <= 0 || screenHeight <= 0) {
            invalidate()
            return
        }

        // Check if bitmaps are loaded
        if (background == null || bird == null) {
            invalidate()
            return
        }

        val bgBitmap = background // Get reference to avoid smart cast issues
        val birdBitmap = bird     // Get reference to avoid smart cast issues

        // Background
        backgroundRect.set(0, 0, screenWidth, screenHeight)
        canvas.drawBitmap(bgBitmap!!, null, backgroundRect, null)

        if (!gameOver) {

            // Physics
            velocity += 1.5f
            birdY += velocity

            // Init pipe
            if (pipeX == 0f) {
                pipeX = screenWidth.toFloat()
                pipeTop = Random.nextInt(200, 800).toFloat()
                passedPipe = false
            }

            // Draw pipes using bitmap instead of rectangles
            pipeGreen?.let { pipeBitmap ->
                // Top pipe (rotated 180 degrees)
                val topPipeHeight = pipeTop.toInt()
                if (topPipeHeight > 0) {
                    val scaledTopPipe = Bitmap.createScaledBitmap(pipeBitmap, pipeWidth.toInt(), topPipeHeight, false)
                    val rotatedTopPipe = rotateBitmap(scaledTopPipe, 180f)
                    canvas.drawBitmap(rotatedTopPipe, pipeX, 0f, null)
                }

                // Bottom pipe
                val bottomPipeY = pipeTop + pipeGap
                val bottomPipeHeight = (screenHeight - bottomPipeY).toInt()
                if (bottomPipeHeight > 0) {
                    val scaledBottomPipe = Bitmap.createScaledBitmap(pipeBitmap, pipeWidth.toInt(), bottomPipeHeight, false)
                    canvas.drawBitmap(scaledBottomPipe, pipeX, bottomPipeY, null)
                }
            }

            pipeX -= 10

            // Check if bird passed the pipe
            if (!passedPipe && birdX > pipeX + pipeWidth) {
                passedPipe = true
                score++
                pointSound.start() // Play point sound
            }

            // Reset pipe
            if (pipeX < -pipeWidth) { // Wait until pipe is completely off screen
                pipeX = screenWidth.toFloat()
                pipeTop = Random.nextInt(200, 800).toFloat()
                passedPipe = false
            }

            // Collision
            birdBitmap.let { b ->
                if (birdX + b.width > pipeX && birdX < pipeX + pipeWidth) {
                    if (birdY < pipeTop || birdY + b.height > pipeTop + pipeGap) {
                        gameOver = true
                        hitSound.start() // Play hit sound
                    }
                }

                // Ground collision
                if (birdY > screenHeight) {
                    gameOver = true
                    hitSound.start() // Play hit sound
                }
            }

            // Draw bird
            canvas.drawBitmap(birdBitmap, birdX, birdY, null)

            // Score
            paint.color = Color.WHITE
            paint.textSize = 100f
            canvas.drawText(score.toString(), screenWidth / 2f, 150f, paint)

        }

        // Game over text
        if (gameOver) {
            if (!soundPlayed) {
                dieSound.start() // Play die sound once
                soundPlayed = true
            }
            paint.textSize = 80f
            canvas.drawText("Game Over", screenWidth / 2f - 200, screenHeight / 2f, paint)

            // Draw play button instead of "Tap to Restart" text
            playButton?.let {
                val playButtonX = screenWidth / 2f - it.width / 2f
                val playButtonY = screenHeight / 2f + 50f
                canvas.drawBitmap(it, playButtonX, playButtonY, null)
            }
        }

        // AI decision
        if (isAi) {
            Log.d("GameView", "AI mode active, birdY: $birdY, pipeTop: $pipeTop")
            val input0 = birdY.toDouble() / screenHeight
            val input1 = Math.abs(birdY - pipeTop).toDouble() / screenHeight
            val input2 = Math.abs(birdY - (pipeTop + pipeGap)).toDouble() / screenHeight

            // Hidden node 35
            val hidden = sigmoid(input2 * 1.1414232973605731 + 0.6871948291724965)

            // Output node 0
            val sum = input0 * (-1.9480224929598982) + input1 * 1.0819601338161697 + hidden * (-0.5480772483741768) + (-4.00648477287482)
            val output = sigmoid(sum)
            Log.d("GameView", "AI sum: $sum, output: $output")
            if (output < 0.007) { // Adjusted threshold for better performance
                Log.d("GameView", "AI jumping")
                velocity = -20f
                wingSound.start()
            }
        }

        invalidate()
    }

    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix()
        matrix.postRotate(degrees)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun getCircularBitmap(bitmap: Bitmap): Bitmap {
        val size = minOf(bitmap.width, bitmap.height)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val paint = Paint()
        paint.isAntiAlias = true

        val rect = Rect(0, 0, size, size)
        val rectF = RectF(rect)

        canvas.drawARGB(0, 0, 0, 0)
        paint.color = Color.WHITE
        canvas.drawOval(rectF, paint)

        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(bitmap, rect, rect, paint)

        return output
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            performClick()
            if (gameOver) {
                // Reset game
                birdY = 500f
                velocity = 0f
                pipeX = 0f
                score = 0
                gameOver = false
                passedPipe = false
                soundPlayed = false  // Reset sound flag
            } else if (!isAi) {
                velocity = -20f
                wingSound.start() // Play wing sound when flapping
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        // Release MediaPlayer resources to prevent memory leaks
        wingSound.release()
        pointSound.release()
        hitSound.release()
        dieSound.release()
    }

    // Sigmoid function for AI decision
    private fun sigmoid(x: Double): Double {
        return 1 / (1 + Math.exp(-x))
    }
}
