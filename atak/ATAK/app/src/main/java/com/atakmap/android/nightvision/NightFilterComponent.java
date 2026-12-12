// Added by Faucon Systems, December 2026. Not part of the upstream ATAK-CIV release. See NIGHT_MODES.md.

package com.atakmap.android.nightvision;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inspector.WindowInspector;

import com.atakmap.android.maps.AbstractMapComponent;
import com.atakmap.android.maps.MapOverlayManager;
import com.atakmap.android.maps.MapView;
import com.atakmap.android.overlay.MapOverlayRenderer;
import com.atakmap.android.preference.AtakPreferences;
import com.atakmap.map.layer.opengl.GLLayerFactory;
import com.atakmap.map.opengl.GLMapSurface;

import java.util.WeakHashMap;

/**
 * Applies the selected {@link NightFilterMode} to the whole screen: a GL
 * pass over the map surface and a matching colour filter over the Android
 * views (toolbar, drop-downs, dialogs) that sit beside it.
 */
public class NightFilterComponent extends AbstractMapComponent implements
        SharedPreferences.OnSharedPreferenceChangeListener {

    private MapView mapView;
    private AtakPreferences prefs;
    private final NightFilterOverlay.FilterLayer layer = new NightFilterOverlay.FilterLayer();
    private final MapOverlayRenderer mapDim = new MapOverlayRenderer(
            MapView.RenderStack.RASTER_OVERLAYS, new NightMapDim());
    private boolean installed;

    private static final long SWEEP_MS = 200;

    private NightFilterMode viewMode = NightFilterMode.OFF;
    private Paint viewPaint;
    private final WeakHashMap<View, Boolean> watched = new WeakHashMap<>();

    @Override
    public void onCreate(Context context, Intent intent, MapView view) {
        mapView = view;
        prefs = AtakPreferences.getInstance(context);
        GLLayerFactory.register(NightFilterOverlay.SPI);
        prefs.registerListener(this);
        apply();
    }

    @Override
    protected void onDestroyImpl(Context context, MapView view) {
        if (prefs != null)
            prefs.unregisterListener(this);
        setMapFilter(NightFilterMode.OFF);
        setViewFilter(NightFilterMode.OFF);
        view.removeCallbacks(windowSweep);
        GLLayerFactory.unregister(NightFilterOverlay.SPI);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if (NightFilterMode.PREF_KEY.equals(key))
            apply();
    }

    private void apply() {
        final NightFilterMode mode = NightFilterMode
                .fromValue(prefs.get(NightFilterMode.PREF_KEY, "off"));
        setMapFilter(mode);
        mapView.post(new Runnable() {
            @Override
            public void run() {
                setViewFilter(mode);
            }
        });
    }

    /**
     * The layer is only in the render stack while a mode is active. It is
     * added last in the topmost bin so that it draws after the widgets.
     */
    private synchronized void setMapFilter(NightFilterMode mode) {
        layer.mode = mode;
        NightFilterMode.setCurrent(mode);
        if (mode != NightFilterMode.OFF && !installed) {
            mapView.addLayer(MapView.RenderStack.WIDGETS, layer);
            MapOverlayManager.installOverlayRenderer(mapView, mapDim);
            installed = true;
        } else if (mode == NightFilterMode.OFF && installed) {
            mapView.removeLayer(MapView.RenderStack.WIDGETS, layer);
            MapOverlayManager.uninstallOverlayRenderer(mapView, mapDim);
            installed = false;
        }
        final GLMapSurface surface = mapView
                .findViewWithTag(GLMapSurface.LOOKUP_TAG);
        if (surface != null)
            surface.requestRender();
    }

    private void setViewFilter(NightFilterMode mode) {
        viewMode = mode;
        if (!(mapView.getContext() instanceof Activity))
            return;
        final View content = ((Activity) mapView.getContext())
                .findViewById(android.R.id.content);
        if (content == null)
            return;

        if (mode == NightFilterMode.OFF) {
            viewPaint = null;
        } else {
            // A colour matrix cannot take the strongest channel the way the
            // map shader does, so the weights are lifted above true
            // luminance to keep saturated red and blue controls readable.
            final float wr = 0.45f, wg = 0.60f, wb = 0.35f;
            final ColorMatrix cm = new ColorMatrix(new float[] {
                    wr * mode.red, wg * mode.red, wb * mode.red, 0, 0,
                    wr * mode.green, wg * mode.green, wb * mode.green, 0, 0,
                    wr * mode.blue, wg * mode.blue, wb * mode.blue, 0, 0,
                    0, 0, 0, 1, 0
            });
            viewPaint = new Paint();
            viewPaint.setColorFilter(new ColorMatrixColorFilter(cm));
        }

        filterView(content);
        setSystemBarsHidden(content, mode != NightFilterMode.OFF);
        watch(content);
        filterOtherWindows(content);

        mapView.removeCallbacks(windowSweep);
        if (mode != NightFilterMode.OFF)
            mapView.postDelayed(windowSweep, SWEEP_MS);
    }

    /**
     * Backstop for windows that open without a focus change being seen,
     * such as dialogs raised during start-up before the map has focus.
     */
    private final Runnable windowSweep = new Runnable() {
        @Override
        public void run() {
            if (viewMode == NightFilterMode.OFF)
                return;
            final View content = ((Activity) mapView.getContext())
                    .findViewById(android.R.id.content);
            if (content != null) {
                setSystemBarsHidden(content, true);
                filterOtherWindows(content);
            }
            mapView.postDelayed(this, SWEEP_MS);
        }
    };

    private void filterView(View v) {
        if (viewPaint == null)
            v.setLayerType(View.LAYER_TYPE_NONE, null);
        else
            v.setLayerType(View.LAYER_TYPE_HARDWARE, viewPaint);
    }

    /**
     * Android draws the status and navigation bars itself, outside the
     * reach of the colour filter, so they are hidden while a mode is
     * active. A swipe from the screen edge still shows them briefly.
     */
    @SuppressWarnings("deprecation")
    private void setSystemBarsHidden(View v, boolean hidden) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            final WindowInsetsController c = v.getWindowInsetsController();
            if (c == null)
                return;
            if (hidden) {
                c.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                c.hide(WindowInsets.Type.systemBars());
            } else {
                c.show(WindowInsets.Type.systemBars());
            }
        } else {
            final View root = v.getRootView();
            final int flags = View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            final int cur = root.getSystemUiVisibility();
            root.setSystemUiVisibility(hidden ? (cur | flags)
                    : (cur & ~flags));
        }
    }

    /**
     * Dialogs and pop-ups are separate windows that the activity's content
     * view does not cover. A window losing focus is the cue that another
     * one has opened, so every window is watched and the set of windows is
     * re-filtered each time focus moves.
     */
    private void filterOtherWindows(View content) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)
            return;
        final View activityRoot = content.getRootView();
        for (View root : WindowInspector.getGlobalWindowViews()) {
            if (root == activityRoot)
                continue;
            filterView(root);
            setSystemBarsHidden(root, viewPaint != null);
            watch(root);
        }
    }

    private void watch(final View v) {
        if (watched.containsKey(v))
            return;
        watched.put(v, Boolean.TRUE);
        v.getViewTreeObserver().addOnWindowFocusChangeListener(
                new ViewTreeObserver.OnWindowFocusChangeListener() {
                    @Override
                    public void onWindowFocusChanged(boolean hasFocus) {
                        if (viewMode == NightFilterMode.OFF)
                            return;
                        final View content = ((Activity) mapView
                                .getContext())
                                        .findViewById(android.R.id.content);
                        if (content != null)
                            filterOtherWindows(content);
                    }
                });
    }
}
