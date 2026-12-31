package br.com.graubrasil

import android.app.Activity
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.concurrent.thread
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import kotlin.math.max

class MainActivity : Activity() {
    private val engineAudio = EngineAudio()
    override fun onDestroy() {
        engineAudio.stop()
        super.onDestroy()
    }

    private class EngineAudio {
        @Volatile private var running = false
        @Volatile private var speed = 0f
        private var worker: Thread? = null
        fun setSpeed(value: Float) { speed = value }
        fun start() {
            if (running) return
            running = true
            worker = thread(name = "GrauBrasilEngine") {
                val rate = 22050
                val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                val track = AudioTrack(AudioManager.STREAM_MUSIC, rate, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 4096), AudioTrack.MODE_STREAM)
                val samples = ShortArray(1024)
                var phase = 0.0
                try {
                    track.play()
                    while (running) {
                        val v = speed.coerceIn(0f, 180f)
                        val base = 48.0 + v * 1.65
                        for (i in samples.indices) {
                            val rpm = base + if (v > 0f) 12.0 else 0.0
                            phase += 2.0 * Math.PI * rpm / rate
                            val pulse = kotlin.math.sin(phase) * 0.55 +
                                kotlin.math.sin(phase * 2.02) * 0.24 +
                                kotlin.math.sin(phase * 3.03) * 0.12 +
                                kotlin.math.sin(phase * 0.5) * 0.09
                            val volume = if (v > 0f) 0.22 else 0.035
                            samples[i] = (pulse * volume * Short.MAX_VALUE).toInt().toShort()
                        }
                        track.write(samples, 0, samples.size)
                    }
                } catch (_: Exception) {
                } finally {
                    try { track.stop() } catch (_: Exception) {}
                    track.release()
                }
            }
        }
        fun stop() {
            running = false
            worker?.join(400)
            worker = null
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        engineAudio.start()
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
        private var missionIndex = 0
        private var missionProgress = 0
        private var missionActive = false
        private var nitro = false
        private var showOwnerPanel = false
        private var stars = 0
        private var trafficEnabled = true
        private var trafficOffset = 0f
        private var weatherMode = 0
        private var nightMode = false
        private var garageLevel = 1
        private var distanceKm = 0f
        private var fuel = 100f
        private var bestCombo = 0
        private var crashFlash = 0f
        private var xp = 0
        private var playerLevel = 1
        private var combo = 0
        private var hornFlash = 0f
        private var raceMode = false
        private var raceTime = 0f
        private var raceBest = 0f
        private var checkpoint = 0
        private var rewardClaimed = false
        private val missions = listOf("Faça 3 graus", "Alcance 120 km/h", "Passeie por 30 segundos", "Faça 5 graus sem cair", "Fuja da polícia")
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
            if (speed > 0) {
                distanceKm += speed * dt / 3600f
                fuel = (fuel - speed * dt * 0.0009f).coerceAtLeast(0f)
                trafficOffset = (trafficOffset + speed * dt * 1.2f) % 900f
            }
            if (crashFlash > 0f) crashFlash = (crashFlash - dt).coerceAtLeast(0f)
            if (hornFlash > 0f) hornFlash = (hornFlash - dt).coerceAtLeast(0f)
            if (raceMode) { raceTime += dt; if (raceTime >= 60f) { raceMode = false; if (raceBest == 0f || raceTime < raceBest) raceBest = raceTime; money += 1200; xp += 250; Toast.makeText(context, "Corrida concluída! +R$ 1.200", Toast.LENGTH_SHORT).show() } }
            if (xp >= playerLevel * 500) { xp -= playerLevel * 500; playerLevel++; money += 750; Toast.makeText(context, "Nível $playerLevel alcançado! +R$ 750", Toast.LENGTH_SHORT).show() }
            if (fuel <= 0f) speed = 0f
            engineAudio.setSpeed(speed)
            drawWorld(c, w, h)
            drawTraffic(c, w, h)
            drawStreetDetails(c, w, h)
            drawPlayer(c, w, h)
            drawHud(c, w, h)
            drawControls(c, w, h)
            drawExtraEffects(c, w, h)
            drawWeather(c, w, h)
            drawDashboard(c, w, h)
            drawNewEffects(c, w, h)
            if (wheelie && speed > 0) { val earned = (dt * speed / 30f).toInt(); points += earned; xp += earned; combo++; bestCombo = max(bestCombo, combo); if (missionActive && (missionIndex == 0 || missionIndex == 3)) missionProgress++ } else combo = 0
            if (missionActive && missionIndex == 1 && speed >= 120f) missionProgress++
            if (missionActive && missionIndex == 2) missionProgress++
            if (missionActive && missionIndex == 4 && wanted > 0 && speed > 50f) missionProgress++
            if (missionActive && missionProgress >= 100) { missionActive = false; money += 2500; points += 500; stars++; Toast.makeText(context, "Missão concluída! +R$ 2.500", Toast.LENGTH_SHORT).show() }
            postInvalidateDelayed(33)
        }

        private fun drawWorld(c: Canvas, w: Float, h: Float) {
            val sky = android.graphics.LinearGradient(0f, 0f, 0f, h * .7f,
                Color.rgb(48, 145, 220), Color.rgb(205, 230, 242), android.graphics.Shader.TileMode.CLAMP)
            p.shader = sky
            c.drawRect(0f, 0f, w, h, p)
            p.shader = null
            // Sun and soft clouds
            p.color = Color.rgb(255, 225, 145); c.drawCircle(w * .83f, h * .14f, h * .065f, p)
            p.color = Color.argb(115, 255, 255, 255); 
            for (i in 0..3) {
                val cx = w * (.12f + i * .22f); val cy = h * (.13f + (i % 2) * .07f)
                c.drawOval(cx, cy, cx + 90f, cy + 24f, p)
                c.drawCircle(cx + 22f, cy, 19f, p); c.drawCircle(cx + 48f, cy - 5f, 24f, p)
            }
            p.color = Color.rgb(55, 125, 75)
            val hill = Path().apply {
                moveTo(0f, h * .53f); lineTo(w * .16f, h * .30f); lineTo(w * .34f, h * .48f)
                lineTo(w * .56f, h * .27f); lineTo(w * .78f, h * .49f); lineTo(w, h * .32f)
                lineTo(w, h * .72f); lineTo(0f, h * .72f); close()
            }
            c.drawPath(hill, p)
            p.color = Color.rgb(75, 165, 95); c.drawRect(0f, h * .48f, w, h, p)
            // Detailed neighborhood buildings with doors and windows
            for (i in 0..13) {
                val x = i * w / 13f - 10f
                val y = h * (.35f + (i % 4) * .035f)
                val bw = w * .072f; val bh = h * (.13f + (i % 3) * .035f)
                p.color = listOf(Color.rgb(218,139,94), Color.rgb(232,194,137), Color.rgb(105,159,177), Color.rgb(220,218,196))[i % 4]
                c.drawRect(x, y, x + bw, y + bh, p)
                p.color = Color.rgb(75, 60, 50); p.style = Paint.Style.STROKE; p.strokeWidth = 2f
                c.drawRect(x, y, x + bw, y + bh, p); p.style = Paint.Style.FILL
                p.color = Color.rgb(42, 70, 90)
                for (col in 0..1) for (row in 0..1) {
                    val wx = x + bw * (.16f + col * .48f); val wy = y + bh * (.16f + row * .34f)
                    c.drawRect(wx, wy, wx + bw * .22f, wy + bh * .19f, p)
                }
                p.color = Color.rgb(100, 65, 42)
                c.drawRect(x + bw * .42f, y + bh * .68f, x + bw * .64f, y + bh, p)
            }
            // Sidewalk, curb and asphalt
            p.color = Color.rgb(205, 199, 180); c.drawRect(0f, h * .59f, w, h * .70f, p)
            p.color = Color.rgb(150, 145, 132); c.drawRect(0f, h * .665f, w, h * .70f, p)
            p.color = Color.rgb(39, 42, 47); c.drawRect(0f, h * .70f, w, h, p)
            p.color = Color.rgb(240, 198, 55); p.strokeWidth = 5f
            c.drawLine(w * .5f, h * .70f, w * .5f, h, p)
            // Perspective lane markings and road texture
            p.color = Color.rgb(245, 245, 235); p.strokeWidth = 4f
            var y = h * .72f - roadOffset
            while (y < h) {
                val length = 18f + (y / h) * 48f
                c.drawLine(w * .25f, y, w * .25f, y + length, p)
                c.drawLine(w * .75f, y, w * .75f, y + length, p)
                y += 150f
            }
            p.color = Color.argb(30, 255, 255, 255)
            for (i in 0..18) c.drawCircle((i * 97f) % w, h * (.74f + (i % 4) * .06f), 2f, p)
            // Palm trees along the avenue
            for (i in 0..6) {
                val x = if (i % 2 == 0) w * .075f else w * .925f
                val yy = h * (.53f + i * .065f) - roadOffset * .18f
                p.color = Color.rgb(95, 61, 38); p.strokeWidth = 8f
                c.drawLine(x, yy, x + 4f, yy - 56f, p)
                p.color = Color.rgb(28, 116, 54); p.strokeWidth = 5f
                for (a in -3..3) c.drawLine(x + 4f, yy - 56f, x + 4f + a * 17f, yy - 76f + kotlin.math.abs(a) * 7f, p)
            }
            if (policeActive) {
                val px = w * .80f; val py = h * .59f + roadOffset * .12f
                p.color = Color.BLACK; c.drawRoundRect(px - 48f, py - 13f, px + 48f, py + 27f, 10f, 10f, p)
                p.color = Color.WHITE; c.drawRoundRect(px - 45f, py - 22f, px + 45f, py + 18f, 9f, 9f, p)
                p.color = Color.rgb(35, 45, 65); c.drawRect(px - 18f, py - 20f, px + 24f, py - 2f, p)
                p.color = Color.BLACK; c.drawRect(px - 45f, py + 5f, px + 45f, py + 14f, p)
                p.color = Color.RED; c.drawRect(px - 20f, py - 29f, px, py - 22f, p)
                p.color = Color.BLUE; c.drawRect(px, py - 29f, px + 20f, py - 22f, p)
                p.color = Color.WHITE; p.textSize = 10f; c.drawText("POLICIA", px - 22f, py + 12f, p)
            }
            // Minimap
            p.color = Color.argb(225, 12, 22, 30); c.drawRoundRect(16f, 14f, 132f, 106f, 12f, 12f, p)
            p.color = Color.rgb(95, 105, 108); p.strokeWidth = 8f
            c.drawLine(72f, 24f, 72f, 96f, p); c.drawLine(24f, 60f, 124f, 60f, p)
            p.color = Color.YELLOW; c.drawCircle(72f, 60f, 6f, p)
            p.color = Color.WHITE; p.textSize = 11f; c.drawText("MAPA", 88f, 28f, p)
        }

        private fun drawPlayer(c: Canvas, w: Float, h: Float) {
            val x = w * (.50f + steer * .16f)
            val y = h * .79f
            // Ground shadow
            p.color = Color.argb(95, 0, 0, 0)
            c.drawOval(x - 125f, y + 30f, x + 130f, y + 66f, p)
            if (vehicleType == "MOTO") {
                val bodyColor = listOf(Color.rgb(210,25,35), Color.rgb(25,90,210), Color.rgb(245,180,20), Color.rgb(25,170,190))[vehicleIndex]
                // Tires, rims and spokes
                for (wx in listOf(x - 62f, x + 62f)) {
                    p.color = Color.rgb(12, 14, 17); c.drawCircle(wx, y + 22f, 29f, p)
                    p.color = Color.rgb(145, 155, 160); p.style = Paint.Style.STROKE; p.strokeWidth = 5f
                    c.drawCircle(wx, y + 22f, 19f, p); p.strokeWidth = 2f
                    for (a in 0..7) {
                        val ang = a * Math.PI / 4.0
                        c.drawLine(wx, y + 22f, wx + (17f * kotlin.math.cos(ang)).toFloat(), y + 22f + (17f * kotlin.math.sin(ang)).toFloat(), p)
                    }
                    p.style = Paint.Style.FILL; p.color = Color.rgb(205, 210, 215); c.drawCircle(wx, y + 22f, 5f, p)
                }
                // Frame, engine and exhaust
                p.color = Color.rgb(160, 165, 170); p.strokeWidth = 8f
                c.drawLine(x - 62f, y + 22f, x - 10f, y - 18f, p)
                c.drawLine(x - 10f, y - 18f, x + 62f, y + 22f, p)
                c.drawLine(x + 62f, y + 22f, x + 28f, y - 28f, p)
                p.color = Color.rgb(48, 52, 58); c.drawRoundRect(x - 19f, y - 17f, x + 22f, y + 20f, 8f, 8f, p)
                p.color = Color.rgb(110, 115, 120); c.drawRoundRect(x + 16f, y + 3f, x + 78f, y + 13f, 5f, 5f, p)
                p.color = bodyColor; c.drawRoundRect(x - 55f, y - 39f, x + 42f, y - 12f, 14f, 14f, p)
                c.drawRoundRect(x - 43f, y - 49f, x + 8f, y - 35f, 8f, 8f, p)
                // Front fork, handlebar and headlight
                p.color = Color.rgb(190, 195, 200); p.strokeWidth = 6f
                c.drawLine(x + 30f, y - 20f, x + 62f, y + 18f, p)
                c.drawLine(x + 28f, y - 43f, x + 58f, y - 48f, p)
                p.color = Color.rgb(255, 240, 165); c.drawCircle(x + 39f, y - 35f, 7f, p)
                // Rider body and arms
                p.color = Color.rgb(28, 35, 45)
                c.drawRoundRect(x - 25f, y - 94f, x + 17f, y - 42f, 13f, 13f, p)
                p.color = Color.rgb(220, 175, 135)
                c.drawLine(x - 12f, y - 82f, x + 26f, y - 47f, p); c.drawLine(x + 10f, y - 82f, x + 48f, y - 48f, p)
                p.color = Color.rgb(30, 30, 35); c.drawCircle(x + 3f, y - 112f, 23f, p)
                p.color = helmetColors[helmetIndex]; c.drawArc(x - 20f, y - 135f, x + 26f, y - 89f, 180f, 180f, true, p)
                p.color = Color.rgb(30, 35, 40); c.drawRoundRect(x + 8f, y - 111f, x + 28f, y - 102f, 4f, 4f, p)
            } else {
                p.color = Color.rgb(12, 14, 17); c.drawCircle(x - 70f, y + 22f, 23f, p); c.drawCircle(x + 70f, y + 22f, 23f, p)
                p.color = Color.rgb(155, 160, 165); c.drawCircle(x - 70f, y + 22f, 10f, p); c.drawCircle(x + 70f, y + 22f, 10f, p)
                p.color = listOf(Color.rgb(205,30,40), Color.rgb(30,90,205), Color.rgb(225,165,25), Color.rgb(100,110,120))[vehicleIndex]
                c.drawRoundRect(x - 112f, y - 53f, x + 112f, y + 13f, 18f, 18f, p)
                p.color = Color.rgb(35, 55, 70); c.drawRoundRect(x - 53f, y - 85f, x + 58f, y - 48f, 10f, 10f, p)
                p.color = Color.rgb(255, 245, 180); c.drawCircle(x - 98f, y - 20f, 7f, p); c.drawCircle(x + 98f, y - 20f, 7f, p)
                p.color = Color.rgb(185, 25, 25); c.drawRect(x - 105f, y - 2f, x - 85f, y + 5f, p); c.drawRect(x + 85f, y - 2f, x + 105f, y + 5f, p)
            }
        }


        private fun drawTraffic(c: Canvas, w: Float, h: Float) {
            if (!trafficEnabled) return
            for (i in 0..3) {
                val lane = if (i % 2 == 0) w * .36f else w * .64f
                val yy = h * .58f + ((i * 245f + trafficOffset) % (h * .48f))
                val scale = .45f + ((yy / h) * .75f)
                val cw = 46f * scale; val ch = 76f * scale
                p.color = listOf(Color.rgb(30,110,190),Color.rgb(210,55,45),Color.rgb(235,190,45),Color.rgb(225,225,225))[i]
                c.drawRoundRect(lane-cw/2,yy-ch/2,lane+cw/2,yy+ch/2,9f*scale,9f*scale,p)
                p.color = Color.rgb(35,55,70)
                c.drawRoundRect(lane-cw*.36f,yy-ch*.32f,lane+cw*.36f,yy-ch*.02f,5f*scale,5f*scale,p)
                p.color = Color.rgb(255,235,160)
                c.drawCircle(lane-cw*.3f,yy+ch*.38f,3f*scale,p); c.drawCircle(lane+cw*.3f,yy+ch*.38f,3f*scale,p)
                p.color = Color.BLACK
                c.drawCircle(lane-cw*.55f,yy-ch*.2f,5f*scale,p); c.drawCircle(lane+cw*.55f,yy-ch*.2f,5f*scale,p)
            }
        }

        private fun drawStreetDetails(c: Canvas, w: Float, h: Float) {
            for (i in 0..5) {
                val x = if(i%2==0) w*.04f else w*.96f
                val yy = h*(.43f+i*.105f) - (roadOffset*.22f)
                p.color=Color.rgb(45,48,53); p.strokeWidth=5f
                c.drawLine(x,yy,x,yy-72f,p)
                p.color=Color.rgb(255,225,150); c.drawCircle(x,yy-75f,9f,p)
                p.color=Color.argb(45,255,235,170); c.drawCircle(x,yy-75f,25f,p)
                val sx=if(i%2==0) x+7f else x-82f
                p.color=listOf(Color.rgb(190,45,45),Color.rgb(35,90,160),Color.rgb(35,125,75))[i%3]
                c.drawRoundRect(sx,yy-42f,sx+75f,yy-19f,4f,4f,p)
                p.color=Color.WHITE; p.textSize=10f
                c.drawText(listOf("OFICINA","LANCHES","MERCADO")[i%3],sx+5f,yy-27f,p)
            }
            for(i in 0..4) {
                val x=w*(.13f+i*.18f); val yy=h*(.57f+(i%2)*.045f)
                p.color=Color.rgb(45,55,70); c.drawCircle(x,yy-17f,7f,p)
                p.color=listOf(Color.RED,Color.YELLOW,Color.CYAN,Color.MAGENTA)[i%4]
                c.drawRoundRect(x-6f,yy-10f,x+6f,yy+12f,4f,4f,p)
                p.color=Color.rgb(220,180,145); c.drawLine(x,yy-2f,x-9f,yy-12f,p); c.drawLine(x,yy-2f,x+9f,yy-12f,p)
            }
        }

        private fun drawWeather(c: Canvas, w: Float, h: Float) {
            when(weatherMode) {
                1 -> {
                    p.color=Color.argb(95,70,95,125); c.drawRect(0f,0f,w,h,p)
                    p.color=Color.argb(125,190,220,245); p.strokeWidth=2f
                    for(i in 0..65) { val x=(i*71f+roadOffset*1.7f)%w; val y=(i*43f+roadOffset*2.3f)%h; c.drawLine(x,y,x-12f,y+28f,p) }
                }
                2 -> { p.color=Color.argb(65,220,225,225); c.drawRect(0f,h*.25f,w,h,p) }
                3 -> { p.color=Color.argb(55,255,125,35); c.drawRect(0f,0f,w,h,p) }
            }
            if(nightMode) {
                p.color=Color.argb(145,5,12,35); c.drawRect(0f,0f,w,h,p)
                p.color=Color.rgb(255,240,170); c.drawCircle(w*.82f,h*.13f,25f,p)
                p.color=Color.argb(45,255,245,190); c.drawCircle(w*.82f,h*.13f,48f,p)
            }
        }

        private fun drawDashboard(c: Canvas, w: Float, h: Float) {
            val cx=w*.86f; val cy=h*.30f; val radius=h*.075f
            p.color=Color.argb(210,8,14,22); c.drawCircle(cx,cy,radius,p)
            p.color=Color.rgb(90,100,110); p.style=Paint.Style.STROKE; p.strokeWidth=4f
            c.drawCircle(cx,cy,radius*.82f,p); p.style=Paint.Style.FILL
            p.color=Color.WHITE; p.textSize=12f; p.textAlign=Paint.Align.CENTER
            c.drawText("KM/H",cx,cy-radius*.25f,p)
            p.color=Color.rgb(255,205,55); p.textSize=radius*.55f
            c.drawText(speed.toInt().toString(),cx,cy+radius*.38f,p)
            p.textAlign=Paint.Align.LEFT
            p.color=Color.argb(190,10,18,28); c.drawRoundRect(w*.72f,h*.40f,w*.98f,h*.46f,10f,10f,p)
            p.color=Color.WHITE; p.textSize=12f; c.drawText("MELHOR GRAU: $bestCombo",w*.735f,h*.438f,p)
        }

        private fun drawExtraEffects(c: Canvas, w: Float, h: Float) {
            if (nitro) { p.color = Color.argb(100,40,190,255); c.drawCircle(w*.5f,h*.88f,h*.12f,p); p.color = Color.rgb(120,225,255); p.strokeWidth=h*.008f; c.drawLine(w*.42f,h*.88f,w*.30f,h*.93f,p); c.drawLine(w*.58f,h*.88f,w*.70f,h*.93f,p) }
            if (speed > 100f) { p.color=Color.argb(85,255,255,255); for(i in 0..12) { val x=(i*w/13f+roadOffset*2f)%w; c.drawLine(x,h*.68f,x-18f,h*.78f,p) } }
            if (admin) { p.color=Color.argb(35,255,215,0); c.drawRect(0f,0f,w,h,p) }
            if (crashFlash > 0f) { p.color=Color.argb((crashFlash * 110).toInt(),255,35,20); c.drawRect(0f,0f,w,h,p) }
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
            p.color=Color.argb(225,10,18,28); c.drawRoundRect(w*.32f,h*.12f,w*.66f,h*.25f,18f,18f,p)
            p.color=Color.rgb(255,210,55); p.textSize=h*.027f; c.drawText("MISSÃO ESPECIAL ${missionIndex+1}/5",w*.345f,h*.16f,p)
            p.color=Color.WHITE; p.textSize=h*.023f; c.drawText(if(missionActive) missions[missionIndex] else "Toque em MISSÃO para começar",w*.345f,h*.195f,p)
            p.color=Color.rgb(90,220,145); c.drawRoundRect(w*.345f,h*.21f,w*.345f+(w*.29f)*(missionProgress.coerceAtMost(100)/100f),h*.225f,8f,8f,p)
            p.color=Color.WHITE; p.textSize=13f
            c.drawText("Combustível ${fuel.toInt()}%  •  ${"%.2f".format(distanceKm)} km  •  Garagem Lv.$garageLevel",148f,124f,p)
            p.color=Color.argb(205,8,14,22); c.drawRoundRect(w*.72f,h*.48f,w*.98f,h*.55f,10f,10f,p); p.color=Color.WHITE; p.textSize=12f; c.drawText("NÍVEL $playerLevel  •  XP $xp/${playerLevel*500}",w*.735f,h*.525f,p)
            if(raceMode) { p.color=Color.YELLOW; p.textSize=16f; c.drawText("CORRIDA: ${raceTime.toInt()}s / 60s",w*.72f,h*.58f,p) }
            if(showOwnerPanel && admin) { p.color=Color.argb(240,8,15,25); c.drawRoundRect(w*.68f,h*.31f,w*.985f,h*.59f,18f,18f,p); p.color=Color.YELLOW; p.textSize=h*.03f; c.drawText("PAINEL DO DONO",w*.70f,h*.355f,p); p.color=Color.WHITE; p.textSize=h*.024f; c.drawText("Dinheiro: R$ $money",w*.70f,h*.40f,p); c.drawText("Velocidade livre: 180 km/h",w*.70f,h*.445f,p); c.drawText("Poderes especiais habilitados",w*.70f,h*.49f,p); c.drawText("Estrelas: $stars",w*.70f,h*.535f,p) }
        }

        private fun drawControls(c: Canvas, w: Float, h: Float) {
            buttons.clear()
            val top = 18f
            addButton(c, "MOTO", 145f, top, 215f, top + 38f)
            addButton(c, "CARRO", 220f, top, 295f, top + 38f)
            addButton(c, "CAPACETE", 300f, top, 395f, top + 38f)
            addButton(c, "CLIMA", 635f, top + 45f, 710f, top + 82f)
            addButton(c, "NOITE", 718f, top + 45f, 793f, top + 82f)
            addButton(c, "TRÂNSITO", 801f, top + 45f, 895f, top + 82f)
            addButton(c, "GARAGEM", 903f, top + 45f, 995f, top + 82f)
            addButton(c, "POSTO", 635f, top + 90f, 710f, top + 127f)
            addButton(c, "BUZINA", 718f, top + 90f, 793f, top + 127f)
            addButton(c, "CORRIDA", 801f, top + 90f, 895f, top + 127f)
            addButton(c, "SALVAR", 903f, top + 90f, 995f, top + 127f)
            addButton(c, "CNH", 400f, top, 455f, top + 38f)
            addButton(c, "POLICIA", 460f, top, 545f, top + 38f)
            addButton(c, "DONO", 550f, top, 625f, top + 38f)
            addButton(c, "MISSÃO", 635f, top, 720f, top + 38f)
            addButton(c, "NITRO", 725f, top, 800f, top + 38f)
            if(admin) { addButton(c, "PAINEL", 810f, top, 885f, top + 38f); addButton(c, "+GRANA", 895f, top, 980f, top + 38f) }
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

        private fun drawNewEffects(c: Canvas, w: Float, h: Float) {
            if (hornFlash > 0f) {
                p.color = Color.argb((hornFlash * 150).toInt(), 255, 245, 120)
                p.textSize = 28f
                p.textAlign = Paint.Align.CENTER
                c.drawText("BEEP!", w * .5f, h * .66f, p)
                p.textAlign = Paint.Align.LEFT
            }
            if (combo > 4) {
                p.color = Color.rgb(255, 215, 55)
                p.textSize = 22f
                c.drawText("GRAU x$combo", w * .42f, h * .72f, p)
            }
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            val hit = buttons.entries.firstOrNull { it.value.contains(e.x, e.y) }?.key
            if (e.action == MotionEvent.ACTION_DOWN || e.action == MotionEvent.ACTION_MOVE) {
                when (hit) {
                    "ACELERAR" -> { if(fuel>0f) speed = (speed + 2f + garageLevel*0.15f).coerceAtMost(if(admin) 260f else 180f) }
                    "FREIO" -> speed = max(0f, speed - 6f)
                    "ESQ" -> steer = -1f
                    "DIR" -> steer = 1f
                    "GRAU" -> if (vehicleType == "MOTO" && speed > 5f) { wheelie = true; points += 1 }
                    "MISSÃO" -> { missionIndex=(missionIndex+1)%missions.size; missionProgress=0; missionActive=true; Toast.makeText(context,"Missão: ${missions[missionIndex]}",Toast.LENGTH_SHORT).show() }
                    "NITRO" -> { nitro=!nitro; if(nitro) speed=(speed+45f).coerceAtMost(220f) }
                    "CLIMA" -> { weatherMode=(weatherMode+1)%4; Toast.makeText(context, listOf("Tempo limpo","Chuva","Neblina","Pôr do sol")[weatherMode],Toast.LENGTH_SHORT).show() }
                    "NOITE" -> { nightMode=!nightMode }
                    "TRÂNSITO" -> { trafficEnabled=!trafficEnabled }
                    "GARAGEM" -> { if(money>=1500*garageLevel) { money-=1500*garageLevel; garageLevel++; Toast.makeText(context,"Garagem melhorada para nível $garageLevel",Toast.LENGTH_SHORT).show() } else Toast.makeText(context,"Dinheiro insuficiente para melhorar",Toast.LENGTH_SHORT).show() }
                    "PAINEL" -> { showOwnerPanel=!showOwnerPanel }
                    "+GRANA" -> { if(admin) { money+=100000; stars+=10; Toast.makeText(context,"Bônus do dono aplicado!",Toast.LENGTH_SHORT).show() } }
                    "MOTO" -> { vehicleType = "MOTO"; speed = 0f }
                    "CARRO" -> { vehicleType = "CARRO"; speed = 0f; wheelie = false }
                    "CAPACETE" -> { helmetIndex = (helmetIndex + 1) % helmets.size; Toast.makeText(context, "Capacete: ${helmets[helmetIndex]}", Toast.LENGTH_SHORT).show() }
                    "TROCAR" -> { vehicleIndex = (vehicleIndex + 1) % 4; Toast.makeText(context, "Veiculo alterado", Toast.LENGTH_SHORT).show() }
                    "CNH" -> if (vehicleType == "MOTO") { motoLicense = true } else { carLicense = true }
                    "POLICIA" -> { policeActive = !policeActive; wanted = if (policeActive) 1 else 0; if (policeActive) money = max(0, money - 250) }
                    "DONO" -> { admin=!admin; if(admin) { speed=180f; money+=5000; showOwnerPanel=true; Toast.makeText(context,"Painel e poderes do dono liberados!",Toast.LENGTH_SHORT).show() } else showOwnerPanel=false }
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
