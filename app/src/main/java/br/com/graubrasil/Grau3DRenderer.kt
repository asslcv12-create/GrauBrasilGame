package br.com.graubrasil

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.sin

object Grau3DState { @Volatile var speed=0f; @Volatile var steering=0f; @Volatile var wheelie=false }

class Grau3DRenderer : GLSurfaceView.Renderer {
    @Volatile var speed = 0f
    @Volatile var steering = 0f
    @Volatile var wheelie = false
    private var program = 0
    private lateinit var vertices: FloatBuffer
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private var frame = 0f
    private var scroll = 0f
    private var smoothSteering = 0f
    private var lastFrameNs = 0L
    private val vertexShader = """
        uniform mat4 uMVP;
        attribute vec3 aPosition;
        void main(){ gl_Position=uMVP*vec4(aPosition,1.0); }
    """
    private val fragmentShader = """
        precision mediump float;
        uniform vec4 uColor;
        void main(){ gl_FragColor=uColor; }
    """
    private val cube = floatArrayOf(
        -0.5f,-0.5f,0.5f, 0.5f,-0.5f,0.5f, 0.5f,0.5f,0.5f, -0.5f,-0.5f,0.5f, 0.5f,0.5f,0.5f, -0.5f,0.5f,0.5f,
        0.5f,-0.5f,-0.5f, -0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f, 0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f, 0.5f,0.5f,-0.5f,
        -0.5f,-0.5f,-0.5f, -0.5f,-0.5f,0.5f, -0.5f,0.5f,0.5f, -0.5f,-0.5f,-0.5f, -0.5f,0.5f,0.5f, -0.5f,0.5f,-0.5f,
        0.5f,-0.5f,0.5f, 0.5f,-0.5f,-0.5f, 0.5f,0.5f,-0.5f, 0.5f,-0.5f,0.5f, 0.5f,0.5f,-0.5f, 0.5f,0.5f,0.5f,
        -0.5f,0.5f,0.5f, 0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f, -0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f, -0.5f,0.5f,-0.5f,
        -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, -0.5f,-0.5f,0.5f
    )
    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.38f,0.68f,0.91f,1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        program=GLES20.glCreateProgram()
        val vs=shader(GLES20.GL_VERTEX_SHADER,vertexShader)
        val fs=shader(GLES20.GL_FRAGMENT_SHADER,fragmentShader)
        GLES20.glAttachShader(program,vs); GLES20.glAttachShader(program,fs); GLES20.glLinkProgram(program)
        vertices=ByteBuffer.allocateDirect(cube.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vertices.put(cube).position(0)
    }
    private fun shader(type:Int, source:String):Int {
        val s=GLES20.glCreateShader(type); GLES20.glShaderSource(s,source); GLES20.glCompileShader(s); return s
    }
    override fun onSurfaceChanged(gl:GL10?,width:Int,height:Int) {
        GLES20.glViewport(0,0,width,height)
        Matrix.perspectiveM(projection,0,62f,width.toFloat()/height.coerceAtLeast(1),0.1f,120f)
    }
    override fun onDrawFrame(gl:GL10?) {
        speed=Grau3DState.speed; steering=Grau3DState.steering; wheelie=Grau3DState.wheelie
        val now = System.nanoTime()
        val dt = if (lastFrameNs == 0L) 0.016f else ((now-lastFrameNs)/1_000_000_000f).coerceIn(0.001f,0.05f)
        lastFrameNs = now
        frame += dt
        smoothSteering += (steering.coerceIn(-1f,1f)-smoothSteering) * (1f-kotlin.math.exp(-dt*7f))
        scroll = (scroll + speed.coerceIn(0f,180f) * dt * 0.055f) % 4.2f
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)
        Matrix.setLookAtM(view,0,smoothSteering*0.65f,4.1f,9.5f,0f,0.8f,-5f,0f,1f,0f)
        // Asfalto e calçadas
        box(0f,-0.18f,-28f,8f,0.25f,65f,0.13f,0.14f,0.16f)
        box(-5f,-0.08f,-28f,2f,0.35f,65f,0.55f,0.52f,0.46f)
        box(5f,-0.08f,-28f,2f,0.35f,65f,0.55f,0.52f,0.46f)
        for(i in 0..15) {
            val z= -i*4.2f + scroll
            box(0f,-0.035f,z,0.13f,0.025f,1.8f,0.95f,0.82f,0.2f)
            for(side in listOf(-1f,1f)) {
                val x=side*(6.2f+(i%3)*0.55f)
                val height=2.4f+(i%4)*0.65f
                box(x,height/2f,z-1.8f,2.6f,height,3.2f,
                    if(i%2==0) 0.72f else 0.62f,if(i%3==0) 0.39f else 0.56f,0.34f)
                box(x,height+0.08f,z-1.8f,2.75f,0.16f,3.35f,0.28f,0.20f,0.18f)
                box(x,height*0.22f,z-0.10f,2.48f,0.055f,0.08f,0.48f,0.39f,0.30f)
                box(x,height*0.72f,z-0.10f,2.48f,0.045f,0.08f,0.50f,0.42f,0.34f)
                box(x+side*0.98f,height*0.48f,z-0.11f,0.12f,0.75f,0.09f,0.36f,0.31f,0.27f)
                for(row in 0..2) for(col in 0..1) box(x+side*(col*0.82f-0.38f),0.55f+row*0.62f,z-0.14f,0.42f,0.38f,0.10f,0.12f,0.28f,0.38f)
                for(win in 0..2) box(x+side*0.25f,height*.35f,z-0.12f,0.22f,0.28f,0.08f,0.18f,0.32f,0.39f)
                box(x-side*0.62f,height+0.9f,z-1.8f,0.10f,1.8f,0.10f,0.23f,0.22f,0.18f)
            }
        }
        // Trânsito tridimensional
        for(i in 0..4) {
            val z=-9f-i*9f+(scroll*2.14f)%(9f)
            val x=if(i%2==0) -2.1f else 2.1f
            car(x,0.45f,z,if(i%2==0) 0.75f else 0.2f,0.28f,0.22f)
        }
        // Moto do jogador: rodas, quadro, tanque, banco, guidão e piloto.
        val lean=smoothSteering*0.20f
        val frontLift=if(wheelie) 0.82f else 0f
        wheel(0f,0.55f,1.18f,0.34f)
        wheel(0f,0.55f+frontLift,-0.72f,0.34f)
        box(0f,0.83f,0.20f,0.20f,0.22f,1.20f,0.12f,0.13f,0.15f)
        box(0f,0.90f,0.55f,0.52f,0.46f,0.62f,0.22f,0.24f,0.27f)
        box(0f,1.05f,-0.12f,0.68f,0.36f,0.70f,0.78f,0.035f,0.06f)
        box(0f,1.28f,0.88f,0.54f,0.14f,0.62f,0.07f,0.08f,0.1f)
        box(0f,1.12f,0.88f,0.42f,0.035f,0.38f,0.95f,0.16f,0.10f)
        box(0f,0.98f,0.90f,0.36f,0.035f,0.30f,0.95f,0.82f,0.18f)
        box(0f,1.58f,0.60f,0.43f,0.55f,0.34f,0.08f,0.10f,0.14f)
        box(0f,1.98f,0.57f,0.34f,0.34f,0.34f,0.035f,0.04f,0.05f)
        box(0f,2.12f,-0.34f,0.58f,0.10f,0.12f,0.9f,0.08f,0.05f)
        box(-0.15f,0.82f+frontLift*0.48f,-0.52f,0.09f,0.78f,0.09f,0.72f,0.73f,0.75f)
        box(0.15f,0.82f+frontLift*0.48f,-0.52f,0.09f,0.78f,0.09f,0.72f,0.73f,0.75f)
        box(0f,0.72f,1.48f,0.13f,0.13f,0.62f,0.55f,0.57f,0.60f)
        box(-0.42f,1.82f,-0.25f,0.13f,0.5f,0.15f,0.08f,0.10f,0.14f)
        box(0.42f,1.82f,-0.25f,0.13f,0.5f,0.15f,0.08f,0.10f,0.14f)
        // Viatura e postes ao longe
        car(5.2f,0.48f,-17f,0.04f,0.05f,0.07f)
        val siren=if((frame.toInt()/8)%2==0) 1f else 0.15f
        box(5.2f,1.02f,-17f,0.48f,0.12f,0.18f,0.10f,0.18f,1f*siren)
        box(4.95f,1.02f,-17f,0.18f,0.14f,0.20f,1f,0.08f,0.06f)
        for(i in 0..7) {
            val z=-i*7f-2f
            for(side in listOf(-1f,1f)) {
                box(side*7f,2.1f,z,0.09f,4.2f,0.09f,0.22f,0.20f,0.16f)
                box(side*7f,4.15f,z,0.9f,0.10f,0.12f,0.95f,0.82f,0.52f)
            }
        }
    }
    // Rodas redondas com pneus segmentados, cubo e aro metálico.
    private fun wheel(x:Float,y:Float,z:Float,r:Float) {
        val n=20
        for(i in 0 until n) {
            val a=i*2f*Math.PI.toFloat()/n; val b=(i+1)*2f*Math.PI.toFloat()/n
            val y1=y+kotlin.math.cos(a)*r; val z1=z+kotlin.math.sin(a)*r
            val y2=y+kotlin.math.cos(b)*r; val z2=z+kotlin.math.sin(b)*r
            val x0=x-0.11f; val x1=x+0.11f
            triangle(x0,y1,z1,x1,y1,z1,x1,y2,z2,0.025f,0.027f,0.03f)
            triangle(x0,y1,z1,x1,y2,z2,x0,y2,z2,0.018f,0.020f,0.023f)
            triangle(x0,y,z,x0,y2,z2,x0,y1,z1,0.12f,0.13f,0.14f)
            triangle(x1,y,z,x1,y1,z1,x1,y2,z2,0.52f,0.54f,0.56f)
        }
        cylinderX(x,y,z,0.205f,0.23f,0.50f,0.53f,0.56f)
        cylinderX(x,y,z,0.075f,0.245f,0.78f,0.80f,0.82f)
    }
    private fun cylinderX(x:Float,y:Float,z:Float,r:Float,w:Float,cr:Float,cg:Float,cb:Float) {
        val n=20
        for(i in 0 until n) {
            val a=i*2f*Math.PI.toFloat()/n; val b=(i+1)*2f*Math.PI.toFloat()/n
            val y1=y+kotlin.math.cos(a)*r; val z1=z+kotlin.math.sin(a)*r
            val y2=y+kotlin.math.cos(b)*r; val z2=z+kotlin.math.sin(b)*r
            val x0=x-w/2f; val x1=x+w/2f
            triangle(x0,y1,z1,x1,y1,z1,x1,y2,z2,cr,cg,cb)
            triangle(x0,y1,z1,x1,y2,z2,x0,y2,z2,cr*.82f,cg*.82f,cb*.82f)
        }
    }
    private fun triangle(ax:Float,ay:Float,az:Float,bx:Float,by:Float,bz:Float,cx:Float,cy:Float,cz:Float,r:Float,g:Float,b:Float) {
        val data=floatArrayOf(ax,ay,az,bx,by,bz,cx,cy,cz)
        val pos=GLES20.glGetAttribLocation(program,"aPosition")
        val buf=ByteBuffer.allocateDirect(data.size*4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buf.put(data).position(0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program,"uMVP"),1,false,projectionViewModel(),0)
        GLES20.glUniform4f(GLES20.glGetUniformLocation(program,"uColor"),r,g,b,1f)
        GLES20.glEnableVertexAttribArray(pos); GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,buf)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,3); GLES20.glDisableVertexAttribArray(pos)
    }
    private fun projectionViewModel():FloatArray { val out=FloatArray(16); Matrix.multiplyMM(out,0,projection,0,view,0); return out }
    private fun car(x:Float,y:Float,z:Float,r:Float,g:Float,b:Float) {
        box(x,y,z,1.55f,0.65f,2.5f,r,g,b)
        box(x,y+0.48f,z-0.1f,1.25f,0.42f,1.15f,0.12f,0.22f,0.29f)
        box(x-0.53f,y-0.25f,z+0.82f,0.22f,0.24f,0.12f,0.03f,0.03f,0.03f)
        box(x+0.53f,y-0.25f,z+0.82f,0.22f,0.24f,0.12f,0.03f,0.03f,0.03f)
        box(x,y+0.03f,z-1.18f,1.25f,0.10f,0.08f,0.12f,0.14f,0.16f)
        box(x-0.48f,y-0.05f,z+1.27f,0.20f,0.12f,0.08f,1f,0.82f,0.42f)
        box(x+0.48f,y-0.05f,z+1.27f,0.20f,0.12f,0.08f,1f,0.82f,0.42f)
    }
    private fun box(x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,r:Float,g:Float,b:Float) {
        Matrix.setIdentityM(model,0); Matrix.translateM(model,0,x,y,z); Matrix.scaleM(model,0,sx,sy,sz)
        Matrix.multiplyMM(mvp,0,view,0,model,0)
        val final=FloatArray(16); Matrix.multiplyMM(final,0,projection,0,mvp,0)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program,"uMVP"),1,false,final,0)
        GLES20.glUniform4f(GLES20.glGetUniformLocation(program,"uColor"),r,g,b,1f)
        val pos=GLES20.glGetAttribLocation(program,"aPosition")
        GLES20.glEnableVertexAttribArray(pos); vertices.position(0)
        GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,vertices)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES,0,36); GLES20.glDisableVertexAttribArray(pos)
    }
}
