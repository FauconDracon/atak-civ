// Added by Faucon Systems, December 2026. Not part of the upstream ATAK-CIV release. See NIGHT_MODES.md.

package com.atakmap.android.nightvision;

import android.graphics.Bitmap;
import android.graphics.Color;

/**
 * Night restyling of point symbols. With the screen reduced to one colour,
 * affiliation can no longer be read from the fill colour, so symbols are
 * redrawn as a bright outline on a black body (the frame shape carries the
 * affiliation) and given a brightness tier by affiliation.
 */
public final class NightSymbols {

    private NightSymbols() {
    }

    /**
     * Brightness tier for a CoT type; hostile is brightest, neutral dimmest.
     */
    public static float level(String cotType) {
        if (cotType == null || cotType.length() < 3)
            return 0.8f;
        switch (cotType.charAt(2)) {
            case 'h':
            case 's': // suspect
            case 'j': // joker
            case 'k': // faker
                return 1.0f;
            case 'u':
            case 'p': // pending
                return 0.8f;
            case 'f':
            case 'a': // assumed friend
                return 0.65f;
            case 'n':
                return 0.45f;
            default:
                return 0.8f;
        }
    }

    /**
     * Turns a filled symbol into an outline: dark frame and glyph strokes
     * become bright, the light fill becomes black. Transparency is kept, so
     * the black body still masks the map behind the symbol.
     *
     * @param src   the symbol as normally drawn
     * @param level peak brightness of the result, 0..1
     */
    public static Bitmap outline(Bitmap src, float level) {
        final int w = src.getWidth();
        final int h = src.getHeight();
        final int[] px = new int[w * h];
        src.getPixels(px, 0, w, 0, 0, w, h);
        for (int i = 0; i < px.length; i++) {
            final int c = px[i];
            final int a = Color.alpha(c);
            if (a == 0)
                continue;
            final float lum = (0.2126f * Color.red(c)
                    + 0.7152f * Color.green(c)
                    + 0.0722f * Color.blue(c)) / 255f;
            // strokes are near black, fills are pastel; anything lighter
            // than mid grey is treated as fill
            float v = (0.5f - lum) / 0.4f;
            v = Math.max(0f, Math.min(1f, v)) * level;
            final int g = (int) (v * 255f + 0.5f);
            px[i] = Color.argb(a, g, g, g);
        }
        final Bitmap out = Bitmap.createBitmap(w, h,
                Bitmap.Config.ARGB_8888);
        out.setPixels(px, 0, w, 0, 0, w, h);
        return out;
    }
}
