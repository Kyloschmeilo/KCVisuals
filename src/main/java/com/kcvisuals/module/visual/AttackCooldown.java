package com.kcvisuals.module.visual;

import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.BoolSetting;
import com.kcvisuals.module.setting.ColorSetting;
import com.kcvisuals.module.setting.ModeSetting;
import com.kcvisuals.module.setting.NumberSetting;

/** Restyled attack cooldown indicator at the crosshair. (Round 2; see docs/superpowers/specs/2026-12-03-kc-visuals-neue-features-design.md.) */
public class AttackCooldown extends Module {
    private static AttackCooldown instance;

    public final ModeSetting style = add(new ModeSetting("style", "Style", "Ring", "Ring", "Bar"));
    public final ColorSetting colorStart = add(new ColorSetting("color_start", "Colour (charging)", 0xFFFF4040));
    public final ColorSetting colorEnd = add(new ColorSetting("color_end", "Colour (ready)", 0xFF40FF60));
    public final NumberSetting radius = add(new NumberSetting("radius", "Size", 8, 4, 20, 1));
    public final NumberSetting thickness = add(new NumberSetting("thickness", "Thickness", 2, 1, 5, 0.5));
    public final BoolSetting hideWhenFull = add(new BoolSetting("hide_when_full", "Hide when ready", true));

    public AttackCooldown() {
        super("attack_cooldown", "Attack Cooldown", "Restyled attack cooldown indicator at the crosshair.");
        instance = this;
    }

    public static AttackCooldown instance() {
        return instance;
    }

    public static boolean active() {
        return instance != null && instance.enabled();
    }
}
