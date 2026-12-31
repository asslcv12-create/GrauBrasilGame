package br.com.graubrasil

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import kotlin.math.max

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        setContentView(GameView())
    }

    inner class GameView : View(this@MainActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val buttons = mutableMapOf<String, RectF>()
        private var speed = 0f
        private var points = 0
        private var money = 2500
        private var wheelie = false
        private var admin = false
        private var vehicleType = "MOTO"
        private var vehicleIndex = 0
        private var helmetIndex = 0
        private var motoLicense = false
        private var carLicense = false
        private var policeActive = true
        private var wanted = 0
        private var steer = 0f
        private var roadOffset = 0f
        private var last = System.currentTimeMillis()
        private val motos = listOf("CG 160", "XRE 300", "MT-07", "BIZ 125")
        private val cars = listOf("HATCH", "SEDAN", "PICKUP", "SUV")
        private val helmets = listOf("PRETO", "AZUL", "VERMELHO", "BRANCO", "ROSA", "GRAFITE")
        private val helmetColors = listOf(Color.BLACK, Color.BLUE, Color.RED, Color.WHITE, Color.MAGENTA, Color.DKGRAY)

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val w = width.toFloat()
            val h = height.toFloat()
            val now = System.currentTimeMillis()
            val dt = ((now - last).coerceAtMost(50L)) / 1000f
            last = now
            if (speed > 0) roadOffset = (roadOffset + speed * dt * 1.6f) % 150f
            drawWorld(c, w, h)
            drawPlayer(c, w, h)
            drawHud(c, w, h)
            drawControls(c, w, h)
            if (wheelie && speed > 0) points += (dt * speed / 30f).toInt()
            postInvalidateDelayed(33)
        }

        private fun drawWorld(c: Canvas, w: Float, h: Float) {
            c.drawColor(Color.rgb(120, 190, 232))
            p.color = Color.rgb(100, 170, 92)
            c.drawRect(0f, h * .43f, w, h, p)
            // distant Brazilian hillside and neighborhood
            p.color = Color.rgb(68, 128, 76)
            val hill = Path().apply {
                moveTo(0f, h * .52f); lineTo(w * .18f, h * .28f); lineTo(w * .37f, h * .49f)
                lineTo(w * .58f, h * .25f); lineTo(w * .83f, h * .48f); lineTo(w, h * .31f)
                lineTo(w, h * .65f); lineTo(0f, h * .65f); close()
            }
            c.drawPath(hill, p)
            for (i in 0..17) {
                val x = i * w / 17f
                val y = h * (.34f + (i % 4) * .045f)
                p.color = listOf(Color.rgb(218,130,91), Color.rgb(235,190,125), Color.rgb(95,150,170), Color.rgb(224,220,190))[i % 4]
                c.drawRect(x, y, x + w * .055f, y + h * .16f, p)
                p.color = Color.rgb(65, 55, 48)
                p.strokeWidth = 2f
                c.drawRect(x, y, x + w * .055f, y + h * .16f, p)
                p.color = Color.rgb(45, 75, 95)
                c.drawRect(x + w * .012f, y + h * .035f, x + w * .027f, y + h * .075f, p)
                c.drawRect(x + w * .035f, y + h * .035f, x + w * .05f, y + h * .075f, p)
            }
            // sidewalks and road
            p.color = Color.rgb(190, 185, 168); c.drawRect(0f, h * .59f, w, h * .68f, p)
            p.color = Color.rgb(48, 51, 55); c.drawRect(0f, h * .68f, w, h, p)
            p.color = Color.rgb(240, 205, 70); p.strokeWidth = 5f
            c.drawLine(w * .5f, h * .69f, w * .5f, h, p)
            p.color = Color.WHITE; p.strokeWidth = 4f
            var y = h * .70f - roadOffset
            while (y < h) { c.drawLine(w * .25f, y, w * .25f, y + 45f, p); c.drawLine(w * .75f, y, w * .75f, y + 45f, p); y += 150f }
            // palms and street lights
            for (i in 0..5) {
                val x = if (i % 2 == 0) w * .08f else w * .91f
                val yy = h * (.52f + i * .07f) - (roadOffset * .18f)
                p.color = Color.rgb(105, 70, 42); p.strokeWidth = 7f
                c.drawLine(x, yy, x + 5f, yy - 52f, p)
                p.color = Color.rgb(30, 120, 58)
                for (a in -2..2) c.drawLine(x + 5f, yy - 52f, x + 5f + a * 18f, yy - 70f + kotlin.math.abs(a) * 5f, p)
            }
            // police vehicle in the rear lane
            if (policeActive) {
                val px = w * .78f
                val py = h * .57f + (roadOffset * .12f)
                p.color = Color.WHITE; c.drawRoundRect(px - 42f, py - 20f, px + 42f, py + 22f, 9f, 9f, p)
                p.color = Color.BLACK; c.drawRect(px - 42f, py + 4f, px + 42f, py + 15f, p)
                p.color = Color.RED; c.drawRect(px - 20f, py - 27f, px, py - 20f, p)
                p.color = Color.BLUE; c.drawRect(px, py - 27f, px + 20f, py - 20f, p)
                p.color = Color.WHITE; p.textSize = 10f; c.drawText("POLICIA", px - 22f, py + 12f, p)
            }
            // minimap
            p.color = Color.argb(220, 18, 25, 32); c.drawRoundRect(16f, 14f, 132f, 106f, 12f, 12f, p)
            p.color = Color.rgb(95, 105, 108); p.strokeWidth = 8f
            c.drawLine(72f, 24f, 72f, 96f, p); c.drawLine(24f, 60f, 124f, 60f, p)
            p.color = Color.YELLOW; c.drawCircle(72f, 60f, 6f, p)
            p.color = Color.WHITE; p.textSize = 11f; c.drawText("MAPA", 88f, 28f, p)
        }

        private fun drawPlayer(c: Canvas, w: Float, h: Float) {
            val x = w * (.50f + steer * .16f)
            val y = h * .79f
            if (vehicleType == "MOTO") {
                val bodyColor = listOf(Color.RED, Color.BLUE, Color.YELLOW, Color.CYAN)[vehicleIndex]
                p.color = Color.BLACK
                c.drawCircle(x - 55f, y + 20f, 24f, p); c.drawCircle(x + 55f, y + 20f, 24f, p)
                p.color = Color.LTGRAY; c.drawCircle(x - 55f, y + 20f, 10f, p); c.drawCircle(x + 55f, y + 20f, 10f, p)
                p.color = bodyColor
                c.drawRoundRect(x - 70f, y - 25f, x + 50f, y + 8f, 18f, 18f, p)
                p.color = Color.DKGRAY; p.strokeWidth = 7f
                c.drawLine(x + 30f, y - 8f, x + 50f, y - 54f, p)
                c.drawLine(x + 50f, y - 54f, x + 70f, y - 52f, p)
                p.color = Color.BLACK; c.drawCircle(x + 5f, y - 60f, 19f, p)
                p.color = helmetColors[helmetIndex]; c.drawCircle(x + 5f, y - 60f, 15f, p)
                p.color = Color.rgb(30, 30, 35); c.drawLine(x - 8f, y - 43f, x - 28f, y - 8f, p)
            } else {
                p.color = Color.BLACK; c.drawCircle(x - 65f, y + 20f, 20f, p); c.drawCircle(x + 65f, y + 20f, 20f, p)
                p.color = listOf(Color.RED, Color.BLUE, Color.YELLOW, Color.GRAY)[vehicleIndex]
                c.drawRoundRect(x - 105f, y - 50f, x + 105f, y + 10f, 18f, 18f, p)
                p.color = Color.rgb(160, 215, 235); c.drawRoundRect(x - 45f, y - 82f, x + 52f, y - 45f, 10f, 10f, p)
            }
        }

        private fun drawHud(c: Canvas, w: Float, h: Float) {
            p.color = Color.WHITE; p.textSize = 18f
            c.drawText("GRAU BRASIL  •  OFFLINE", 148f, 34f, p)
            p.textSize = 15f
            c.drawText("$vehicleType: ${if (vehicleType == "MOTO") motos[vehicleIndex] else cars[vehicleIndex]}", 148f, 58f, p)
            c.drawText("Vel: ${speed.toInt()} km/h   Pontos: $points   R$ $money", 148f, 80f, p)
            c.drawText("CNH Moto: ${if (motoLicense) "OK" else "PENDENTE"}  |  CNH Carro: ${if (carLicense) "OK" else "PENDENTE"}", 148f, 102f, p)
            if (admin) c.drawText("PODERES DO DONO ATIVOS", w * .68f, 32f, p)
            if (policeActive && wanted > 0) c.drawText("PROCURADO • MULTA R$ 250", w * .68f, 55f, p)
        }

        private fun drawControls(c: Canvas, w: Float, h: Float) {
            buttons.clear()
            val top = 18f
            addButton(c, "MOTO", 145f, top, 215f, top + 38f)
            addButton(c, "CARRO", 220f, top, 295f, top + 38f)
            addButton(c, "CAPACETE", 300f, top, 395f, top + 38f)
            addButton(c, "CNH", 400f, top, 455f, top + 38f)
            addButton(c, "POLICIA", 460f, top, 545f, top + 38f)
            addButton(c, "DONO", 550f, top, 625f, top + 38f)
            addButton(c, "ESQ", 22f, h * .82f, 105f, h * .96f)
            addButton(c, "DIR", 115f, h * .82f, 198f, h * .96f)
            addButton(c, "TROCAR", 22f, h * .64f, 125f, h * .77f)
            addButton(c, "FREIO", w - 205f, h * .82f, w - 112f, h * .96f)
            addButton(c, "GRAU", w - 105f, h * .62f, w - 22f, h * .77f)
            addButton(c, "ACELERAR", w - 105f, h * .82f, w - 22f, h * .96f)
        }

        private fun addButton(c: Canvas, label: String, l: Float, t: Float, r: Float, b: Float) {
            val rect = RectF(l, t, r, b)
            buttons[label] = rect
            p.color = Color.argb(220, 20, 30, 40)
            c.drawRoundRect(rect, 12f, 12f, p)
            p.color = Color.WHITE; p.textSize = 14f
            val tw = p.measureText(label)
            c.drawText(label, l + (r - l - tw) / 2f, t + (b - t) / 2f + 5f, p)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            val hit = buttons.entries.firstOrNull { it.value.contains(e.x, e.y) }?.key
            if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE) {
                when (hit) {
                    "ACELERAR" -> speed = (speed + 2f).coerceAtMost(180f)
                    "FREIO" -> speed = max(0f, speed - 6f)
                    "ESQ" -> steer = -1f
                    "DIR" -> steer = 1f
                    "GRAU" -> if (vehicleType == "MOTO" && speed > 5f) { wheelie = true; points += 1 }
                    "MOTO" -> { vehicleType = "MOTO"; speed = 0f }
                    "CARRO" -> { vehicleType = "CARRO"; speed = 0f; wheelie = false }
                    "CAPACETE" -> { helmetIndex = (helmetIndex + 1) % helmets.size; Toast.makeText(context, "Capacete: ${helmets[helmetIndex]}", Toast.LENGTH_SHORT).show() }
                    "TROCAR" -> { vehicleIndex = (vehicleIndex + 1) % 4; Toast.makeText(context, "Veiculo alterado", Toast.LENGTH_SHORT).show() }
                    "CNH" -> if (vehicleType == "MOTO") { motoLicense = true } else { carLicense = true }
                    "POLICIA" -> { policeActive = !policeActive; wanted = if (policeActive) 1 else 0; if (policeActive) money = max(0, money - 250) }
                    "DONO" -> { admin = !admin; if (admin) { speed = 180f; money += 5000 } }
                }
                invalidate(); return true
            }
            if (e.action == MotionEvent.ACTION_UP || e.action == MotionEvent.ACTION_CANCEL) {
                steer = 0f
                if (hit != "GRAU") wheelie = false
                invalidate(); return true
            }
            return true
        }
    }
}
