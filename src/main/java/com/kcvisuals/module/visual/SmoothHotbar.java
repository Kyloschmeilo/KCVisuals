package com.kcvisuals.module.visual;

import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.NumberSetting;

/** The hotbar selection frame slides to the new slot. (Round 2; see docs/superpowers/specs/2026-12-03-kc-visuals-neue-features-design.md.) */
public class SmoothHotbar extends Module {
    private static SmoothHotbar instance;

    public final NumberSetting speedMs = add(new NumberSetting("speed_ms", "Slide time (ms)", 80, 10, 300, 10));

    public SmoothHotbar() {
        super("smooth_hotbar", "Smooth Hotbar", "The hotbar selection frame slides to the new slot.");
        instance = this;
    }

    public static SmoothHotbar instance() {
        return instance;
    }

    public static boolean active() {
        return instance != null && instance.enabled();
    }
}
