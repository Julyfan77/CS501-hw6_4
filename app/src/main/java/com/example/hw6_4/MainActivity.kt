package com.example.hw6_4

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.widget.Toast
import kotlin.math.abs

class MainActivity : Activity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var gyroscope: Sensor? = null
    private lateinit var gameView: GameView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        gameView = GameView(this)
        setContentView(gameView)

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        if (gyroscope == null) {
            Toast.makeText(this, "Gyroscope not available", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        gyroscope?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_GYROSCOPE) {
                val rotationRateX = it.values[0]
                val rotationRateY = it.values[1]
                gameView.updateBallPosition(rotationRateX, rotationRateY)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }
}

class GameView(context: Context) : View(context) {

    private val ballPaint = Paint().apply {
        color = 0xFF00D9FF.toInt()
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private val wallPaint = Paint().apply {
        color = 0xFF2D2D44.toInt()
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private val obstaclePaint = Paint().apply {
        color = 0xFFFF6B6B.toInt()
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private val goalPaint = Paint().apply {
        color = 0xFF4CAF50.toInt()
        isAntiAlias = true
        style = Paint.Style.FILL
    }

    private val bgPaint = Paint().apply {
        color = 0xFF1A1A2E.toInt()
    }

    private var ballX = 150f
    private var ballY = 150f
    private val ballRadius = 30f
    private var velocityX = 0f
    private var velocityY = 0f

    private val walls = mutableListOf<RectF>()
    private val obstacles = mutableListOf<RectF>()
    private var goal = RectF()

    init {
        setupMaze()
    }

    private fun setupMaze() {
        walls.add(RectF(0f, 0f, 50f, 1000f))
        walls.add(RectF(0f, 0f, 1000f, 50f))

        obstacles.add(RectF(200f, 150f, 250f, 500f))
        obstacles.add(RectF(400f, 300f, 450f, 700f))
        obstacles.add(RectF(600f, 150f, 650f, 450f))
        obstacles.add(RectF(300f, 600f, 700f, 650f))
        obstacles.add(RectF(150f, 800f, 500f, 850f))

        goal = RectF(700f, 850f, 800f, 950f)
    }

    fun updateBallPosition(rotationX: Float, rotationY: Float) {
        velocityX += rotationY * 2
        velocityY += rotationX * 2

        velocityX *= 0.98f
        velocityY *= 0.98f

        val maxVelocity = 20f
        velocityX = velocityX.coerceIn(-maxVelocity, maxVelocity)
        velocityY = velocityY.coerceIn(-maxVelocity, maxVelocity)

        val newX = ballX + velocityX
        val newY = ballY + velocityY

        if (!checkCollision(newX, ballY)) {
            ballX = newX
        } else {
            velocityX = 0f
        }

        if (!checkCollision(ballX, newY)) {
            ballY = newY
        } else {
            velocityY = 0f
        }

        ballX = ballX.coerceIn(50f + ballRadius, width.toFloat() - 50f - ballRadius)
        ballY = ballY.coerceIn(50f + ballRadius, height.toFloat() - 50f - ballRadius)

        if (checkGoal()) {
            resetBall()
            Toast.makeText(context, "You Win! Restarting...", Toast.LENGTH_SHORT).show()
        }

        invalidate()
    }

    private fun checkCollision(x: Float, y: Float): Boolean {
        for (wall in walls) {
            if (circleRectCollision(x, y, ballRadius, wall)) {
                return true
            }
        }

        for (obstacle in obstacles) {
            if (circleRectCollision(x, y, ballRadius, obstacle)) {
                return true
            }
        }

        return false
    }

    private fun circleRectCollision(cx: Float, cy: Float, radius: Float, rect: RectF): Boolean {
        val closestX = cx.coerceIn(rect.left, rect.right)
        val closestY = cy.coerceIn(rect.top, rect.bottom)

        val distanceX = cx - closestX
        val distanceY = cy - closestY

        return (distanceX * distanceX + distanceY * distanceY) < (radius * radius)
    }

    private fun checkGoal(): Boolean {
        return circleRectCollision(ballX, ballY, ballRadius, goal)
    }

    private fun resetBall() {
        ballX = 150f
        ballY = 150f
        velocityX = 0f
        velocityY = 0f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        for (wall in walls) {
            canvas.drawRect(wall, wallPaint)
        }

        for (obstacle in obstacles) {
            canvas.drawRect(obstacle, obstaclePaint)
        }

        canvas.drawRect(goal, goalPaint)

        canvas.drawCircle(ballX, ballY, ballRadius, ballPaint)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        walls.clear()
        obstacles.clear()

        walls.add(RectF(0f, 0f, 50f, h.toFloat()))
        walls.add(RectF(0f, 0f, w.toFloat(), 50f))
        walls.add(RectF(w - 50f, 0f, w.toFloat(), h.toFloat()))
        walls.add(RectF(0f, h - 50f, w.toFloat(), h.toFloat()))

        val wf = w.toFloat()
        val hf = h.toFloat()

        obstacles.add(RectF(wf * 0.2f, hf * 0.15f, wf * 0.25f, hf * 0.5f))
        obstacles.add(RectF(wf * 0.4f, hf * 0.3f, wf * 0.45f, hf * 0.7f))
        obstacles.add(RectF(wf * 0.6f, hf * 0.15f, wf * 0.65f, hf * 0.45f))
        obstacles.add(RectF(wf * 0.3f, hf * 0.6f, wf * 0.7f, hf * 0.65f))
        obstacles.add(RectF(wf * 0.15f, hf * 0.8f, wf * 0.5f, hf * 0.85f))

        goal = RectF(wf * 0.7f, hf * 0.85f, wf * 0.85f, hf * 0.95f)

        resetBall()
    }
}