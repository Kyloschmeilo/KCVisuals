package com.kcvisuals.module.visual;

import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.BoolSetting;
import com.kcvisuals.module.setting.ColorSetting;
import com.kcvisuals.module.setting.NumberSetting;

/** Custom block outline that glides and resizes smoothly between blocks. (Round 2; see docs/superpowers/specs/2026-12-03-kc-visuals-neue-features-design.md.) */
public class BlockOutline extends Module {
    private static BlockOutline instance;

    public final ColorSetting color = add(new ColorSetting("color", "Colour", 0xCCFFFFFF));
    public final NumberSetting width = add(new NumberSetting("width", "Line width", 2.0, 1.0, 6.0, 0.5));
    public final BoolSetting fill = add(new BoolSetting("fill", "Fill", false));
    public final ColorSetting fillColor = add(new ColorSetting("fill_color", "Fill colour", 0x26FFFFFF));
    public final BoolSetting animated = add(new BoolSetting("animated", "Animated", true));
    public final NumberSetting glideMs = add(new NumberSetting("glide_ms", "Glide time (ms)", 80, 0, 300, 10));

    public BlockOutline() {
        super("block_outline", "Block Outline", "Custom block outline that glides and resizes smoothly between blocks.");
        instance = this;
    }

    public static BlockOutline instance() {
        return instance;
    }

    public static boolean active() {
        return instance != null && instance.enabled();
    }
}
