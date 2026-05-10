package com.cognition.tiltball;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.SystemClock;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Minimal OpenGL ES 2.0 renderer. Draws:
 *
 * <ul>
 *   <li>A flat tilting floor (a single quad, two triangles).</li>
 *   <li>An icosphere-ish ball (a procedurally generated UV sphere with low
 *       subdivision so it stays cheap on Adreno 200).</li>
 * </ul>
 *
 * The renderer steps {@link World} on the GL thread before each frame, which
 * is fine for this starter — once you add a fixed-step physics loop you'll
 * want to move the {@code world.step()} call to a dedicated worker thread.
 */
public class GameRenderer implements GLSurfaceView.Renderer {

    private final World world;

    private int program;
    private int aPosition;
    private int aNormal;
    private int uMvp;
    private int uModel;
    private int uColor;
    private int uLightDir;

    private FloatBuffer floorVerts;
    private FloatBuffer ballVerts;
    private int ballVertCount;

    private final float[] proj = new float[16];
    private final float[] view = new float[16];
    private final float[] model = new float[16];
    private final float[] mvp = new float[16];
    private final float[] tmp = new float[16];

    private long lastFrameNanos;

    public GameRenderer(World world) {
        this.world = world;
    }

    @Override
    public void onSurfaceCreated(GL10 gl10, EGLConfig config) {
        GLES20.glClearColor(0.10f, 0.12f, 0.18f, 1.0f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);

        program = buildProgram(VERT_SRC, FRAG_SRC);
        aPosition = GLES20.glGetAttribLocation(program, "aPosition");
        aNormal   = GLES20.glGetAttribLocation(program, "aNormal");
        uMvp      = GLES20.glGetUniformLocation(program, "uMvp");
        uModel    = GLES20.glGetUniformLocation(program, "uModel");
        uColor    = GLES20.glGetUniformLocation(program, "uColor");
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir");

        floorVerts = buildFloor(World.HALF_X, World.HALF_Z);
        ballVerts = buildSphere(0.35f, 12, 12);
        ballVertCount = ballVerts.capacity() / 6;

        lastFrameNanos = System.nanoTime();
    }

    @Override
    public void onSurfaceChanged(GL10 gl10, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        float aspect = (float) width / Math.max(1, height);
        Matrix.perspectiveM(proj, 0, 50f, aspect, 0.1f, 100f);
        Matrix.setLookAtM(view, 0,
                0f, 8f, 8f,
                0f, 0f, 0f,
                0f, 1f, 0f);
    }

    @Override
    public void onDrawFrame(GL10 gl10) {
        long now = System.nanoTime();
        float dt = (now - lastFrameNanos) / 1_000_000_000f;
        lastFrameNanos = now;
        if (dt > 0.1f) dt = 0.1f; // clamp catch-up frames

        world.step(dt);

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        GLES20.glUseProgram(program);
        GLES20.glUniform3f(uLightDir, -0.4f, -0.8f, -0.4f);

        // ---- floor ----
        Matrix.setIdentityM(model, 0);
        // tilt around Z (left/right) and X (forward/back)
        Matrix.rotateM(model, 0, world.tiltX() * 30f, 0f, 0f, 1f);
        Matrix.rotateM(model, 0, world.tiltZ() * 30f, 1f, 0f, 0f);
        Matrix.multiplyMM(tmp, 0, view, 0, model, 0);
        Matrix.multiplyMM(mvp, 0, proj, 0, tmp, 0);
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0);
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0);
        GLES20.glUniform4f(uColor, 0.45f, 0.55f, 0.30f, 1.0f);
        drawBuffer(floorVerts, 6);

        // ---- ball ----
        Ball b = world.ball();
        Matrix.setIdentityM(model, 0);
        Matrix.rotateM(model, 0, world.tiltX() * 30f, 0f, 0f, 1f);
        Matrix.rotateM(model, 0, world.tiltZ() * 30f, 1f, 0f, 0f);
        Matrix.translateM(model, 0, b.x, b.radius, b.z);
        Matrix.multiplyMM(tmp, 0, view, 0, model, 0);
        Matrix.multiplyMM(mvp, 0, proj, 0, tmp, 0);
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0);
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0);
        GLES20.glUniform4f(uColor, 0.95f, 0.80f, 0.20f, 1.0f);
        drawBuffer(ballVerts, ballVertCount);
    }

    private void drawBuffer(FloatBuffer buf, int vertexCount) {
        buf.position(0);
        GLES20.glEnableVertexAttribArray(aPosition);
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, 6 * 4, buf);
        buf.position(3);
        GLES20.glEnableVertexAttribArray(aNormal);
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, 6 * 4, buf);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount);
        GLES20.glDisableVertexAttribArray(aPosition);
        GLES20.glDisableVertexAttribArray(aNormal);
    }

    // ------------------------------------------------------------------ mesh

    private static FloatBuffer buildFloor(float hx, float hz) {
        float[] data = {
                // x, y, z,   nx, ny, nz
                -hx, 0f, -hz,  0f, 1f, 0f,
                 hx, 0f, -hz,  0f, 1f, 0f,
                 hx, 0f,  hz,  0f, 1f, 0f,
                -hx, 0f, -hz,  0f, 1f, 0f,
                 hx, 0f,  hz,  0f, 1f, 0f,
                -hx, 0f,  hz,  0f, 1f, 0f,
        };
        return toBuffer(data);
    }

    /** Builds a UV sphere as an interleaved (position, normal) triangle list. */
    private static FloatBuffer buildSphere(float radius, int slices, int stacks) {
        int triCount = slices * stacks * 2;
        float[] data = new float[triCount * 3 * 6];
        int p = 0;
        for (int i = 0; i < stacks; i++) {
            float v0 = (float) i / stacks;
            float v1 = (float) (i + 1) / stacks;
            float phi0 = (float) (Math.PI * v0);
            float phi1 = (float) (Math.PI * v1);
            for (int j = 0; j < slices; j++) {
                float u0 = (float) j / slices;
                float u1 = (float) (j + 1) / slices;
                float th0 = (float) (2.0 * Math.PI * u0);
                float th1 = (float) (2.0 * Math.PI * u1);

                float[] a = sphereVert(radius, phi0, th0);
                float[] b = sphereVert(radius, phi1, th0);
                float[] c = sphereVert(radius, phi1, th1);
                float[] d = sphereVert(radius, phi0, th1);

                p = pushVert(data, p, a);
                p = pushVert(data, p, b);
                p = pushVert(data, p, c);
                p = pushVert(data, p, a);
                p = pushVert(data, p, c);
                p = pushVert(data, p, d);
            }
        }
        return toBuffer(data);
    }

    private static float[] sphereVert(float r, float phi, float theta) {
        float sp = (float) Math.sin(phi);
        float cp = (float) Math.cos(phi);
        float st = (float) Math.sin(theta);
        float ct = (float) Math.cos(theta);
        float x = sp * ct;
        float y = cp;
        float z = sp * st;
        return new float[]{ x * r, y * r, z * r, x, y, z };
    }

    private static int pushVert(float[] dst, int off, float[] v) {
        System.arraycopy(v, 0, dst, off, 6);
        return off + 6;
    }

    private static FloatBuffer toBuffer(float[] arr) {
        ByteBuffer bb = ByteBuffer.allocateDirect(arr.length * 4);
        bb.order(ByteOrder.nativeOrder());
        FloatBuffer fb = bb.asFloatBuffer();
        fb.put(arr);
        fb.position(0);
        return fb;
    }

    // ----------------------------------------------------------------- shaders

    private static int buildProgram(String vert, String frag) {
        int v = compile(GLES20.GL_VERTEX_SHADER, vert);
        int f = compile(GLES20.GL_FRAGMENT_SHADER, frag);
        int prog = GLES20.glCreateProgram();
        GLES20.glAttachShader(prog, v);
        GLES20.glAttachShader(prog, f);
        GLES20.glLinkProgram(prog);
        int[] linked = new int[1];
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linked, 0);
        if (linked[0] == 0) {
            String log = GLES20.glGetProgramInfoLog(prog);
            GLES20.glDeleteProgram(prog);
            throw new RuntimeException("link failed: " + log);
        }
        return prog;
    }

    private static int compile(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) {
            String log = GLES20.glGetShaderInfoLog(s);
            GLES20.glDeleteShader(s);
            throw new RuntimeException("compile failed: " + log);
        }
        return s;
    }

    private static final String VERT_SRC =
            "uniform mat4 uMvp;\n" +
            "uniform mat4 uModel;\n" +
            "attribute vec3 aPosition;\n" +
            "attribute vec3 aNormal;\n" +
            "varying vec3 vNormalWorld;\n" +
            "void main() {\n" +
            "  gl_Position = uMvp * vec4(aPosition, 1.0);\n" +
            "  vNormalWorld = mat3(uModel) * aNormal;\n" +
            "}\n";

    private static final String FRAG_SRC =
            "precision mediump float;\n" +
            "uniform vec4 uColor;\n" +
            "uniform vec3 uLightDir;\n" +
            "varying vec3 vNormalWorld;\n" +
            "void main() {\n" +
            "  vec3 n = normalize(vNormalWorld);\n" +
            "  float d = max(dot(n, -normalize(uLightDir)), 0.0);\n" +
            "  vec3 c = uColor.rgb * (0.35 + 0.65 * d);\n" +
            "  gl_FragColor = vec4(c, uColor.a);\n" +
            "}\n";
}
