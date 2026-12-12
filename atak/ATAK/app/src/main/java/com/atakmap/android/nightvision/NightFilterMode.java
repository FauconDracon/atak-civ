// Added by Faucon Systems, December 2026. Not part of the upstream ATAK-CIV release. See NIGHT_MODES.md.

package com.atakmap.android.nightvision;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Night palettes for the final-pass colour filter.
 *
 * GOGGLE keeps the red channel dark, because image intensifiers are most
 * sensitive to red and near-infrared. DARK_ADAPTED keeps green and blue
 * dark, because rod vision is least sensitive to deep red.
 */
public enum NightFilterMode {
    OFF("off", 0f, 0f, 0f),
    GOGGLE("goggle", 0f, 1f, 0.25f),
    DARK_ADAPTED("red", 1f, 0f, 0f);

    /** Preference key holding the selected mode's {@link #value}. */
    public static final String PREF_KEY = "night_filter_mode";

    public final String value;
    public final float red;
    public final float green;
    public final float blue;

    NightFilterMode(String value, float red, float green, float blue) {
        this.value = value;
        this.red = red;
        this.green = green;
        this.blue = blue;
    }

    private static volatile NightFilterMode current = OFF;
    private static final Set<Runnable> listeners = new CopyOnWriteArraySet<>();

    /** The mode currently applied to the screen. */
    public static NightFilterMode current() {
        return current;
    }

    /** True while either night palette is applied. */
    public static boolean isActive() {
        return current != OFF;
    }

    static void setCurrent(NightFilterMode m) {
        final boolean wasActive = isActive();
        current = m;
        // restyling only depends on night versus day, not on which palette
        if (wasActive != isActive())
            for (Runnable l : listeners)
                l.run();
    }

    /** Called when the screen switches between day and night styling. */
    public static void addChangeListener(Runnable l) {
        listeners.add(l);
    }

    public static void removeChangeListener(Runnable l) {
        listeners.remove(l);
    }

    public static NightFilterMode fromValue(String v) {
        for (NightFilterMode m : values())
            if (m.value.equals(v))
                return m;
        return OFF;
    }
}
