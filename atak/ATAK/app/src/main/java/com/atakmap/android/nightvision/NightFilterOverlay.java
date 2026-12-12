// Added by Faucon Systems, December 2026. Not part of the upstream ATAK-CIV release. See NIGHT_MODES.md.

package com.atakmap.android.nightvision;

import android.opengl.GLES30;

import android.util.Pair;

import com.atakmap.coremap.log.Log;
import com.atakmap.map.MapRenderer;
import com.atakmap.map.layer.AbstractLayer;
import com.atakmap.map.layer.Layer;
import com.atakmap.map.layer.opengl.GLLayer2;
import com.atakmap.map.layer.opengl.GLLayer3;
import com.atakmap.map.layer.opengl.GLLayerSpi2;
import com.atakmap.map.opengl.GLMapView;
import com.atakmap.math.MathUtils;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * Final-pass colour filter for the map surface. Copies the finished frame
 * into a texture and redraws it as brightness in a single tint, so that no
 * pixel lights a colour channel outside the chosen night palette regardless
 * of what imagery, icons or plugins drew underneath.
 *
 * Runs in the UI render pass, which is the last one, so that map widgets
 * are filtered along with the map.
 */
class NightFilterOverlay implements GLLayer3 {

    /** The layer added to the render stack; carries the selected mode. */
    static final class FilterLayer extends AbstractLayer {
        volatile NightFilterMode mode = NightFilterMode.OFF;

        FilterLayer() {
            super("Night Filter");
        }
    }

    static final GLLayerSpi2 SPI = new GLLayerSpi2() {
        @Override
        public int getPriority() {
            return 1;
        }

        @Override
        public GLLayer2 create(Pair<MapRenderer, Layer> arg) {
            if (arg.second instanceof FilterLayer)
                return new NightFilterOverlay((FilterLayer) arg.second);
            return null;
        }
    };

    private static final String TAG = "NightFilterOverlay";

    private static final String VERT = ""
            + "attribute vec2 aPos;\n"
            + "varying vec2 vUv;\n"
            + "void main() {\n"
            + "  vUv = aPos * 0.5 + 0.5;\n"
            + "  gl_Position = vec4(aPos, 0.0, 1.0);\n"
            + "}\n";

    // Brightness is a blend of luminance and the strongest channel, so that
    // saturated red or blue content does not vanish the way it would with
    // luminance alone.
    private static final String FRAG = ""
            + "precision mediump float;\n"
            + "uniform sampler2D uTex;\n"
            + "uniform vec3 uTint;\n"
            + "varying vec2 vUv;\n"
            + "void main() {\n"
            + "  vec3 c = texture2D(uTex, vUv).rgb;\n"
            + "  float lum = dot(c, vec3(0.2126, 0.7152, 0.0722));\n"
            + "  float peak = max(c.r, max(c.g, c.b));\n"
            + "  float v = mix(lum, peak, 0.5);\n"
            + "  gl_FragColor = vec4(uTint * v, 1.0);\n"
            + "}\n";

    private final FloatBuffer quad;
    private final FilterLayer subject;

    private int program;
    private int aPos;
    private int uTex;
    private int uTint;
    private int texture;
    private int texW;
    private int texH;
    private boolean failed;

    private final int[] scratch = new int[4];

    NightFilterOverlay(FilterLayer subject) {
        this.subject = subject;
        ByteBuffer b = ByteBuffer.allocateDirect(8 * 4);
        b.order(ByteOrder.nativeOrder());
        quad = b.asFloatBuffer();
        quad.put(new float[] {
                -1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f
        });
        quad.position(0);
    }

    @Override
    public Layer getSubject() {
        return subject;
    }

    @Override
    public void start() {
    }

    @Override
    public void stop() {
    }

    @Override
    public int getRenderPass() {
        return GLMapView.RENDER_PASS_UI;
    }

    @Override
    public void draw(GLMapView view) {
        draw(view, GLMapView.RENDER_PASS_UI);
    }

    @Override
    public void draw(GLMapView view, int renderPass) {
        if (!MathUtils.hasBits(renderPass, GLMapView.RENDER_PASS_UI))
            return;
        final NightFilterMode m = subject.mode;
        if (m == NightFilterMode.OFF || failed)
            return;

        if (program == 0 && !init())
            return;

        // remember the state this pass disturbs
        GLES30.glGetIntegerv(GLES30.GL_CURRENT_PROGRAM, scratch, 0);
        final int prevProgram = scratch[0];
        GLES30.glGetIntegerv(GLES30.GL_ACTIVE_TEXTURE, scratch, 0);
        final int prevActive = scratch[0];
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
        GLES30.glGetIntegerv(GLES30.GL_TEXTURE_BINDING_2D, scratch, 0);
        final int prevTex = scratch[0];
        GLES30.glGetIntegerv(GLES30.GL_ARRAY_BUFFER_BINDING, scratch, 0);
        final int prevArrayBuffer = scratch[0];
        final boolean depth = GLES30.glIsEnabled(GLES30.GL_DEPTH_TEST);
        final boolean blend = GLES30.glIsEnabled(GLES30.GL_BLEND);
        final boolean scissor = GLES30.glIsEnabled(GLES30.GL_SCISSOR_TEST);
        final boolean cull = GLES30.glIsEnabled(GLES30.GL_CULL_FACE);

        GLES30.glGetIntegerv(GLES30.GL_VIEWPORT, scratch, 0);
        final int vx = scratch[0];
        final int vy = scratch[1];
        final int vw = scratch[2];
        final int vh = scratch[3];
        if (vw <= 0 || vh <= 0)
            return;

        // grab the frame as drawn so far
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture);
        if (vw != texW || vh != texH) {
            GLES30.glCopyTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGB,
                    vx, vy, vw, vh, 0);
            texW = vw;
            texH = vh;
        } else {
            GLES30.glCopyTexSubImage2D(GLES30.GL_TEXTURE_2D, 0, 0, 0,
                    vx, vy, vw, vh);
        }

        GLES30.glDisable(GLES30.GL_DEPTH_TEST);
        GLES30.glDisable(GLES30.GL_BLEND);
        GLES30.glDisable(GLES30.GL_SCISSOR_TEST);
        GLES30.glDisable(GLES30.GL_CULL_FACE);

        GLES30.glUseProgram(program);
        GLES30.glUniform1i(uTex, 0);
        GLES30.glUniform3f(uTint, m.red, m.green, m.blue);
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0);
        GLES30.glEnableVertexAttribArray(aPos);
        GLES30.glVertexAttribPointer(aPos, 2, GLES30.GL_FLOAT, false, 0,
                quad);
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4);
        GLES30.glDisableVertexAttribArray(aPos);

        // put everything back
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, prevArrayBuffer);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, prevTex);
        GLES30.glActiveTexture(prevActive);
        GLES30.glUseProgram(prevProgram);
        if (depth)
            GLES30.glEnable(GLES30.GL_DEPTH_TEST);
        if (blend)
            GLES30.glEnable(GLES30.GL_BLEND);
        if (scissor)
            GLES30.glEnable(GLES30.GL_SCISSOR_TEST);
        if (cull)
            GLES30.glEnable(GLES30.GL_CULL_FACE);
    }

    @Override
    public void release() {
        if (program != 0) {
            GLES30.glDeleteProgram(program);
            program = 0;
        }
        if (texture != 0) {
            scratch[0] = texture;
            GLES30.glDeleteTextures(1, scratch, 0);
            texture = 0;
        }
        texW = 0;
        texH = 0;
    }

    private boolean init() {
        final int vs = compile(GLES30.GL_VERTEX_SHADER, VERT);
        final int fs = compile(GLES30.GL_FRAGMENT_SHADER, FRAG);
        if (vs == 0 || fs == 0) {
            failed = true;
            return false;
        }
        final int p = GLES30.glCreateProgram();
        GLES30.glAttachShader(p, vs);
        GLES30.glAttachShader(p, fs);
        GLES30.glLinkProgram(p);
        GLES30.glDeleteShader(vs);
        GLES30.glDeleteShader(fs);
        GLES30.glGetProgramiv(p, GLES30.GL_LINK_STATUS, scratch, 0);
        if (scratch[0] == 0) {
            Log.e(TAG, "link failed: " + GLES30.glGetProgramInfoLog(p));
            GLES30.glDeleteProgram(p);
            failed = true;
            return false;
        }
        program = p;
        aPos = GLES30.glGetAttribLocation(p, "aPos");
        uTex = GLES30.glGetUniformLocation(p, "uTex");
        uTint = GLES30.glGetUniformLocation(p, "uTint");

        GLES30.glGetIntegerv(GLES30.GL_TEXTURE_BINDING_2D, scratch, 0);
        final int prevTex = scratch[0];
        GLES30.glGenTextures(1, scratch, 0);
        texture = scratch[0];
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,
                GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,
                GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,
                GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D,
                GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, prevTex);
        return true;
    }

    private static int compile(int type, String src) {
        final int s = GLES30.glCreateShader(type);
        GLES30.glShaderSource(s, src);
        GLES30.glCompileShader(s);
        final int[] ok = new int[1];
        GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) {
            Log.e(TAG, "compile failed: " + GLES30.glGetShaderInfoLog(s));
            GLES30.glDeleteShader(s);
            return 0;
        }
        return s;
    }
}
