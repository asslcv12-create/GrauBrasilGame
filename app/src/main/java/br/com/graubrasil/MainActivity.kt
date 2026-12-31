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
import android.opengl.GLSurfaceView
import android.widget.FrameLayout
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
        val root = FrameLayout(this)
        val scene3D = GLSurfaceView(this)
        scene3D.setEGLContextClientVersion(2)
        scene3D.setRenderer(Grau3DRenderer())
        scene3D.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        scene3D.setZOrderMediaOverlay(true)
        root.addView(scene3D, FrameLayout.LayoutParams(-1, -1))
        val controls = GameView()
        controls.setBackgroundColor(Color.TRANSPARENT)
        root.addView(controls, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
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
            Grau3DState.speed = speed
            Grau3DState.steering = steer
            Grau3DState.wheelie = wheelie
            // Cenário, trânsito e moto são renderizados em 3D pelo OpenGL ES.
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
            // Câmera baixa atrás do veículo: horizonte e objetos diminuem com a distância.
            val horizon = h * .34f
            val sky = android.graphics.LinearGradient(0f,0f,0f,horizon,
                Color.rgb(35,115,190),Color.rgb(205,225,238),android.graphics.Shader.TileMode.CLAMP)
            p.shader=sky; c.drawRect(0f,0f,w,horizon,p); p.shader=null
            p.color=Color.rgb(255,222,145); c.drawCircle(w*.82f,h*.13f,h*.055f,p)
            p.color=Color.rgb(75,125,82)
            val hills=Path().apply { moveTo(0f,horizon); lineTo(w*.18f,h*.18f); lineTo(w*.36f,horizon); lineTo(w*.62f,h*.20f); lineTo(w*.82f,horizon); lineTo(w,h*.22f); lineTo(w,h*.48f); lineTo(0f,h*.48f); close() }
            c.drawPath(hills,p)
            p.color=Color.rgb(55,125,68); c.drawRect(0f,horizon,w,h,p)
            // Prédios em perspectiva, maiores perto da câmera.
            for(i in 0..11) {
                val side=if(i%2==0) -1f else 1f
                val depth=(i/2)/5f
                val z=.12f+depth*.78f
                val y=horizon+(h*.28f)*z
                val x=w*.5f+side*(w*(.20f+.37f*z))
                val bw=w*(.045f+.09f*z); val bh=h*(.08f+.22f*z)
                val colors=listOf(Color.rgb(190,105,75),Color.rgb(205,175,125),Color.rgb(75,125,150),Color.rgb(175,175,160))
                p.color=colors[i%4]
                c.drawRect(x-bw/2,y-bh,x+bw/2,y,p)
                p.color=Color.rgb(45,65,78)
                val rows=2+(z*3).toInt()
                for(rr in 0 until rows) for(cc in 0..1) {
                    val wx=x-bw*.32f+cc*bw*.38f
                    val wy=y-bh+bh*(rr+1f)/(rows+1f)
                    c.drawRect(wx,wy,wx+bw*.20f,wy+bh*.10f,p)
                }
                p.color=Color.rgb(65,55,48); c.drawRect(x-bw*.12f,y-bh*.22f,x+bw*.12f,y,p)
            }
            // Calçadas e asfalto com linhas de fuga.
            val road=Path().apply { moveTo(w*.5f-w*.035f,horizon); lineTo(w*.5f+w*.035f,horizon); lineTo(w*1.05f,h); lineTo(-w*.05f,h); close() }
            p.color=Color.rgb(42,45,51); c.drawPath(road,p)
            val left=Path().apply { moveTo(w*.465f,horizon); lineTo(0f,h); lineTo(w*.08f,h); close() }
            val right=Path().apply { moveTo(w*.535f,horizon); lineTo(w,h); lineTo(w*.92f,h); close() }
            p.color=Color.rgb(190,185,170); c.drawPath(left,p); c.drawPath(right,p)
            // Faixas e acostamento convergem no horizonte.
            p.color=Color.rgb(245,205,55); p.strokeWidth=5f
            c.drawLine(w*.49f,horizon,w*.20f,h,p); c.drawLine(w*.51f,horizon,w*.80f,h,p)
            p.color=Color.WHITE
            for(i in 0..7) {
                val z=((i/7f+roadOffset/150f)%1f)
                val y=horizon+(h-horizon)*z
                val half=(w*.006f)+(w*.018f*z)
                val dash=(h*.012f)+(h*.045f*z)
                c.drawRoundRect(w*.5f-half,y,w*.5f+half,y+dash,half,half,p)
            }
            // Postes e palme com escala pela distância.
            for(i in 0..5) {
                val z=((i/5f+roadOffset/600f)%1f)
                val y=horizon+(h-horizon)*z
                val spread=w*(.10f+.43f*z)
                for(side in listOf(-1f,1f)) {
                    val x=w*.5f+side*spread
                    p.color=Color.rgb(75,55,40); p.strokeWidth=2f+5f*z
                    c.drawLine(x,y,x,y-(h*.07f+h*.12f*z),p)
                    p.color=Color.rgb(255,225,155); c.drawCircle(x,y-(h*.07f+h*.12f*z),3f+8f*z,p)
                }
            }
            if(policeActive) {
                val px=w*.80f; val py=h*.53f
                p.color=Color.rgb(18,25,34); c.drawRoundRect(px-42f,py-17f,px+42f,py+17f,12f,12f,p)
                p.color=Color.WHITE; c.drawRoundRect(px-35f,py-25f,px+35f,py+8f,9f,9f,p)
                p.color=Color.rgb(35,65,90); c.drawRect(px-20f,py-22f,px+20f,py-7f,p)
                p.color=Color.RED; c.drawRect(px-17f,py-30f,px,py-25f,p)
                p.color=Color.BLUE; c.drawRect(px,py-30f,px+17f,py-25f,p)
            }
            // Mini mapa permanece no HUD.
            p.color=Color.argb(225,12,22,30); c.drawRoundRect(16f,14f,132f,106f,12f,12f,p)
            p.color=Color.rgb(95,105,108); p.strokeWidth=8f
            c.drawLine(72f,24f,72f,96f,p); c.drawLine(24f,60f,124f,60f,p)
            p.color=Color.YELLOW; c.drawCircle(72f,60f,6f,p)
            p.color=Color.WHITE; p.textSize=11f; c.drawText("MAPA",88f,28f,p)
        }

        private fun drawPlayer(c: Canvas, w: Float, h: Float) {
            val x=w*(.5f+steer*.16f)
            val y=h*.82f
            val s=(h/700f).coerceIn(.75f,1.55f)
            // Sombra projetada no asfalto.
            p.color=Color.argb(100,0,0,0); c.drawOval(x-105*s,y+25*s,x+105*s,y+60*s,p)
            if(vehicleType=="MOTO") {
                val body=listOf(Color.rgb(205,25,35),Color.rgb(25,85,205),Color.rgb(235,165,20),Color.rgb(20,155,175))[vehicleIndex]
                // Pneu traseiro e aro em elipse para simular volume.
                p.color=Color.rgb(8,10,13); c.drawOval(x-31*s,y-5*s,x+31*s,y+78*s,p)
                p.color=Color.rgb(145,155,165); p.style=Paint.Style.STROKE; p.strokeWidth=5*s
                c.drawOval(x-20*s,y+5*s,x+20*s,y+68*s,p); p.style=Paint.Style.FILL
                p.color=Color.rgb(80,90,100); c.drawOval(x-8*s,y+24*s,x+8*s,y+50*s,p)
                // Chassi, balança, escapamento e carenagem traseira.
                p.color=Color.rgb(155,165,175); p.strokeWidth=9*s
                c.drawLine(x,y+35*s,x-43*s,y-8*s,p); c.drawLine(x,y+35*s,x+38*s,y-5*s,p)
                c.drawLine(x-43*s,y-8*s,x+38*s,y-5*s,p)
                p.color=Color.rgb(55,60,68); c.drawRoundRect(x-20*s,y+2*s,x+22*s,y+37*s,8*s,8*s,p)
                p.color=Color.rgb(115,120,125); c.drawRoundRect(x+18*s,y+22*s,x+76*s,y+33*s,5*s,5*s,p)
                p.color=body
                val fairing=Path().apply { moveTo(x-42*s,y-13*s); lineTo(x-27*s,y-48*s); lineTo(x+30*s,y-48*s); lineTo(x+48*s,y-8*s); lineTo(x+25*s,y+10*s); lineTo(x-28*s,y+8*s); close() }
                c.drawPath(fairing,p)
                p.color=Color.rgb(245,245,250); c.drawRoundRect(x-25*s,y-43*s,x+24*s,y-32*s,5*s,5*s,p)
                // Piloto visto por trás, com jaqueta, braços e capacete.
                p.color=Color.rgb(22,30,42); c.drawRoundRect(x-35*s,y-105*s,x+35*s,y-38*s,18*s,18*s,p)
                p.color=Color.rgb(35,45,58); c.drawRoundRect(x-42*s,y-95*s,x-25*s,y-48*s,8*s,8*s,p); c.drawRoundRect(x+25*s,y-95*s,x+42*s,y-48*s,8*s,8*s,p)
                p.color=Color.rgb(12,15,20); c.drawCircle(x,y-119*s,29*s,p)
                p.color=helmetColors[helmetIndex]; c.drawArc(x-29*s,y-148*s,x+29*s,y-90*s,180f,180f,true,p)
                p.color=Color.rgb(90,100,110); c.drawArc(x-25*s,y-143*s,x+25*s,y-94*s,195f,145f,false,p)
                p.color=Color.rgb(255,45,35); c.drawRoundRect(x-23*s,y-52*s,x+23*s,y-44*s,4*s,4*s,p)
                if(wheelie) { p.color=Color.argb(150,255,190,35); c.drawCircle(x,y+65*s,9*s,p) }
            } else {
                val body=listOf(Color.rgb(205,30,40),Color.rgb(30,90,205),Color.rgb(225,165,25),Color.rgb(100,110,120))[vehicleIndex]
                p.color=Color.rgb(8,10,13); c.drawOval(x-105*s,y-10*s,x-65*s,y+52*s,p); c.drawOval(x+65*s,y-10*s,x+105*s,y+52*s,p)
                p.color=body
                val car=Path().apply { moveTo(x-112*s,y+28*s); lineTo(x-90*s,y-45*s); lineTo(x-55*s,y-70*s); lineTo(x+55*s,y-70*s); lineTo(x+90*s,y-45*s); lineTo(x+112*s,y+28*s); close() }
                c.drawPath(car,p)
                p.color=Color.rgb(30,55,72); c.drawRoundRect(x-53*s,y-62*s,x+53*s,y-25*s,12*s,12*s,p)
                p.color=Color.rgb(180,220,235); c.drawLine(x,y-60*s,x,y-27*s,p)
                p.color=Color.rgb(255,240,175); c.drawRoundRect(x-98*s,y+5*s,x-75*s,y+20*s,5*s,5*s,p); c.drawRoundRect(x+75*s,y+5*s,x+98*s,y+20*s,5*s,5*s,p)
            }
        }

        private fun drawTraffic(c: Canvas, w: Float, h: Float) {
            if(!trafficEnabled) return
            val horizon=h*.34f
            for(i in 0..4) {
                val z=((i*.19f+trafficOffset/900f)%1f)
                val y=horizon+(h-horizon)*z
                val scale=.18f+.95f*z
                val lane=if(i%2==0) -.24f else .24f
                val x=w*(.5f+lane*(.35f+.65f*z))
                val cw=42f*scale; val ch=62f*scale
                p.color=Color.argb(80,0,0,0); c.drawOval(x-cw*.65f,y+ch*.35f,x+cw*.65f,y+ch*.55f,p)
                p.color=listOf(Color.rgb(30,110,190),Color.rgb(210,55,45),Color.rgb(235,190,45),Color.LTGRAY,Color.rgb(45,130,85))[i]
                val car=Path().apply { moveTo(x-cw*.55f,y+ch*.5f); lineTo(x-cw*.45f,y-ch*.35f); lineTo(x-cw*.28f,y-ch*.5f); lineTo(x+cw*.28f,y-ch*.5f); lineTo(x+cw*.45f,y-ch*.35f); lineTo(x+cw*.55f,y+ch*.5f); close() }
                c.drawPath(car,p)
                p.color=Color.rgb(30,55,70); c.drawRoundRect(x-cw*.32f,y-ch*.32f,x+cw*.32f,y-ch*.03f,5f*scale,5f*scale,p)
                p.color=Color.rgb(255,235,165); c.drawCircle(x-cw*.35f,y+ch*.35f,3f*scale,p); c.drawCircle(x+cw*.35f,y+ch*.35f,3f*scale,p)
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
