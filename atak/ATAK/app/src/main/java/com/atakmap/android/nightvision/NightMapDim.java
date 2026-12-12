// Added by Faucon Systems, December 2026. Not part of the upstream ATAK-CIV release. See NIGHT_MODES.md.

package com.atakmap.android.nightvision;

import com.atakmap.map.opengl.GLMapRenderable;
import com.atakmap.map.opengl.GLMapView;
import com.atakmap.opengl.GLES20FixedPipeline;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * Darkens the map imagery while a night mode is active. Drawn above the
 * imagery and below map items, so symbols and lines keep their brightness
 * while the lit area behind them shrinks.
 */
class NightMapDim implements GLMapRenderable {

    /** Share of the imagery's brightness that is removed. */
    static final float DIM = 0.8f;

    private final FloatBuffer verts;

    NightMapDim() {
        ByteBuffer b = ByteBuffer.allocateDirect(8 * 4);
        b.order(ByteOrder.nativeOrder());
        verts = b.asFloatBuffer();
    }

    @Override
    public void draw(GLMapView view) {
        GLES20FixedPipeline.glPushMatrix();
        GLES20FixedPipeline.glLoadIdentity();
        GLES20FixedPipeline.glEnable(GLES20FixedPipeline.GL_BLEND);
        GLES20FixedPipeline.glBlendFunc(GLES20FixedPipeline.GL_SRC_ALPHA,
                GLES20FixedPipeline.GL_ONE_MINUS_SRC_ALPHA);
        GLES20FixedPipeline
                .glEnableClientState(GLES20FixedPipeline.GL_VERTEX_ARRAY);

        verts.put(0, view.getLeft());
        verts.put(1, view.getBottom());
        verts.put(2, view.getLeft());
        verts.put(3, view.getTop());
        verts.put(4, view.getRight());
        verts.put(5, view.getTop());
        verts.put(6, view.getRight());
        verts.put(7, view.getBottom());

        GLES20FixedPipeline.glVertexPointer(2, GLES20FixedPipeline.GL_FLOAT,
                0, verts);
        GLES20FixedPipeline.glColor4f(0f, 0f, 0f, DIM);
        GLES20FixedPipeline.glDrawArrays(GLES20FixedPipeline.GL_TRIANGLE_FAN,
                0, 4);

        GLES20FixedPipeline
                .glDisableClientState(GLES20FixedPipeline.GL_VERTEX_ARRAY);
        GLES20FixedPipeline.glDisable(GLES20FixedPipeline.GL_BLEND);
        GLES20FixedPipeline.glPopMatrix();
    }

    @Override
    public void release() {
    }
}
