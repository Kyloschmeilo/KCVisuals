package com.kcvisuals.module.visual;

import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.ColorSetting;
import com.kcvisuals.module.setting.NumberSetting;

/** Colour, speed and strength of the enchantment glint, with glint textures from your packs. (Round 2; see docs/superpowers/specs/2026-12-03-kc-visuals-neue-features-design.md.) */
public class EnchantGlint extends Module {
    private static EnchantGlint instance;

    public final ColorSetting color = add(new ColorSetting("color", "Colour", 0xFF8040CC));
    public final NumberSetting speed = add(new NumberSetting("speed", "Speed", 1.0, 0.0, 3.0, 0.1));
    public final NumberSetting strength = add(new NumberSetting("strength", "Strength", 1.0, 0.0, 1.0, 0.05));

    public EnchantGlint() {
        super("enchant_glint", "Enchant Glint", "Colour, speed and strength of the enchantment glint, with glint textures from your packs.");
        instance = this;
    }

    public static EnchantGlint instance() {
        return instance;
    }

    public static boolean active() {
        return instance != null && instance.enabled();
    }
}
