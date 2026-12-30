package br.com.graubrasil

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import kotlin.math.max

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(GameView())
    }

    inner class GameView : View(this@MainActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private var speed = 0f
        private var angle = 0f
        private var points = 0
        private var wheelie = false
        private var admin = false
        private var vehicleType = "MOTO"
        private var vehicleIndex = 0
        private var helmetIndex = 0
        private var motoLicense = false
        private var carLicense = false
        private var policeActive = true
        private var wanted = 0
        private var money = 2500
        private var last = System.currentTimeMillis()
        private val buttons = mutableMapOf<String, RectF>()
        private val motos = listOf("CG 160", "XRE 300", "MT-07", "BIZ 125")
        private val cars = listOf("HATCH", "SEDAN", "PICKUP", "SUV")
        private val helmets = listOf("PRETO", "AZUL", "VERMELHO", "BRANCO", "ROSA", "GRAFITE")

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val w = width.toFloat(); val h = height.toFloat()
            c.drawColor(Color.rgb(118, 190, 235))
            p.color = Color.rgb(70, 155, 75); c.drawRect(0f, h * .54f, w, h, p)
            p.color = Color.rgb(65, 65, 65); c.drawRect(0f, h * .68f, w, h * .91f, p)
            p.color = Color.WHITE; p.strokeWidth = 5f
            var x = 0f
            while (x < w) { c.drawLine(x, h * .80f, x + 55, h * .80f, p); x += 100 }

            val bx = w * .49f; val by = h * .68f
            if (vehicleType == "MOTO") {
                p.color = Color.BLACK
                c.drawCircle(bx - 68, by + 25, 27f, p); c.drawCircle(bx + 68, by + 25, 27f, p)
                p.color = listOf(Color.RED, Color.BLUE, Color.YELLOW, Color.CYAN)[vehicleIndex]
                c.save(); c.rotate(if (wheelie) -angle else 0f, bx, by)
                c.drawRoundRect(bx - 80, by - 36, bx + 66, by + 5, 22f, 22f, p)
                p.color = Color.DKGRAY; c.drawLine(bx - 10, by - 28, bx + 20, by - 78, p)
                c.drawLine(bx + 20, by - 78, bx + 55, by - 75, p)
                p.color = Color.BLACK; c.drawCircle(bx + 4, by - 85, 17f, p)
                p.color = listOf(Color.BLACK, Color.BLUE, Color.RED, Color.WHITE, Color.MAGENTA, Color.DKGRAY)[helmetIndex]
                c.drawCircle(bx + 4, by - 85, 13f, p)
                c.restore()
            } else {
                p.color = Color.BLACK
                c.drawCircle(bx - 75, by + 25, 22f, p); c.drawCircle(bx + 75, by + 25, 22f, p)
                p.color = listOf(Color.RED, Color.BLUE, Color.YELLOW, Color.GRAY)[vehicleIndex]
                c.drawRoundRect(bx - 115, by - 48, bx + 115, by + 12, 22f, 22f, p)
                p.color = Color.rgb(170, 220, 245)
                c.drawRoundRect(bx - 55, by - 83, bx + 55, by - 42, 12f, 12f, p)
            }

            p.color = Color.WHITE; p.textSize = 25f
            c.drawText("GRAU BRASIL  •  MODO OFFLINE", 22f, 35f, p)
            p.textSize = 20f
            c.drawText("${vehicleType}: ${if (vehicleType == "MOTO") motos[vehicleIndex] else cars[vehicleIndex]}", 22f, 65f, p)
            c.drawText("Capacete: ${helmets[helmetIndex]}   Velocidade: ${speed.toInt()} km/h   Pontos: $points", 22f, 92f, p)
            c.drawText("CNH Moto: ${if (motoLicense) "OK" else "PENDENTE"}   CNH Carro: ${if (carLicense) "OK" else "PENDENTE"}   R$ $money", 22f, 119f, p)
            if (admin) c.drawText("MODO DONO: poderes locais ativados", 22f, 147f, p)
            if (policeActive && wanted > 0) c.drawText("POLICIA: procurado nivel $wanted - multa R$ 250", w * .58f, 35f, p)

            buttons.clear()
            val top = h * .18f
            addButton(c, "MOTO", w * .02f, top, w * .13f, top + 48f)
            addButton(c, "CARRO", w * .14f, top, w * .25f, top + 48f)
            addButton(c, "CAPACETE", w * .26f, top, w * .43f, top + 48f)
            addButton(c, "CNH", w * .44f, top, w * .55f, top + 48f)
            addButton(c, "POLICIA", w * .56f, top, w * .70f, top + 48f)
            addButton(c, "DONO", w * .71f, top, w * .83f, top + 48f)
            addButton(c, "FREIO", w * .03f, h * .82f, w * .19f, h * .96f)
            addButton(c, "ACELERAR", w * .80f, h * .82f, w * .97f, h * .96f)
            addButton(c, "GRAU", w * .80f, h * .61f, w * .97f, h * .78f)
            addButton(c, "TROCAR", w * .03f, h * .61f, w * .19f, h * .78f)

            val now = System.currentTimeMillis(); val dt = ((now - last).coerceAtMost(50)) / 1000f; last = now
            if (wheelie && speed > 0) points += (dt * speed / 8).toInt()
            postInvalidateDelayed(33)
        }

        private fun addButton(c: Canvas, label: String, l: Float, t: Float, r: Float, b: Float) {
            val rect = RectF(l, t, r, b); buttons[label] = rect
            p.color = Color.rgb(25, 35, 45); c.drawRoundRect(rect, 14f, 14f, p)
            p.color = Color.WHITE; p.textSize = 18f
            c.drawText(label, l + 10f, t + (b - t) / 2 + 6f, p)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE) {
                val hit = buttons.entries.firstOrNull { it.value.contains(e.x, e.y) }?.key
                when (hit) {
                    "ACELERAR" -> {
                        if (vehicleType == "MOTO" && !motoLicense && speed > 80f) speed = 80f
                        else if (vehicleType == "CARRO" && !carLicense && speed > 80f) speed = 80f
                        else speed = (speed + 1.5f).coerceAtMost(180f)
                    }
                    "FREIO" -> speed = max(0f, speed - 4f)
                    "GRAU" -> if (vehicleType == "MOTO") { wheelie = true; angle = (angle + 3f).coerceAtMost(38f); points += 1 }
                    "MOTO" -> { vehicleType = "MOTO"; speed = 0f; Toast.makeText(context, "Categoria moto selecionada", Toast.LENGTH_SHORT).show() }
                    "CARRO" -> { vehicleType = "CARRO"; speed = 0f; wheelie = false; Toast.makeText(context, "Categoria carro selecionada", Toast.LENGTH_SHORT).show() }
                    "CAPACETE" -> { helmetIndex = (helmetIndex + 1) % helmets.size; Toast.makeText(context, "Capacete: ${helmets[helmetIndex]}", Toast.LENGTH_SHORT).show() }
                    "TROCAR" -> { vehicleIndex = (vehicleIndex + 1) % 4; Toast.makeText(context, "Veiculo: ${if (vehicleType == "MOTO") motos[vehicleIndex] else cars[vehicleIndex]}", Toast.LENGTH_SHORT).show() }
                    "CNH" -> {
                        if (vehicleType == "MOTO") { motoLicense = true; Toast.makeText(context, "Aprovado! CNH ficticia de moto liberada no jogo.", Toast.LENGTH_SHORT).show() }
                        else { carLicense = true; Toast.makeText(context, "Aprovado! CNH ficticia de carro liberada no jogo.", Toast.LENGTH_SHORT).show() }
                    }
                    "POLICIA" -> {
                        policeActive = !policeActive
                        if (policeActive) { wanted = 1; money = max(0, money - 250); Toast.makeText(context, "Policia em patrulha: multa de R$ 250 no jogo.", Toast.LENGTH_SHORT).show() }
                        else { wanted = 0; Toast.makeText(context, "Patrulha desativada no modo de teste.", Toast.LENGTH_SHORT).show() }
                    }
                    "DONO" -> { admin = !admin; if (admin) { speed = 180f; money += 5000; Toast.makeText(context, "Poderes locais do dono ativados", Toast.LENGTH_SHORT).show() } }
                }
                invalidate(); return true
            }
            if (e.action == MotionEvent.ACTION_UP) { wheelie = false; angle = 0f; return true }
            return true
        }
    }
}
