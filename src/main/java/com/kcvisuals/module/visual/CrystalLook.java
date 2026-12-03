package com.kcvisuals.module.visual;

import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.BoolSetting;
import com.kcvisuals.module.setting.ColorSetting;
import com.kcvisuals.module.setting.NumberSetting;

/** Size, spin, bounce and colour of end crystals (visual only). (Round 2; see docs/superpowers/specs/2026-12-03-kc-visuals-neue-features-design.md.) */
public class CrystalLook extends Module {
    private static CrystalLook instance;

    public final NumberSetting scale = add(new NumberSetting("scale", "Size", 1.0, 0.3, 1.5, 0.05));
    public final NumberSetting spin = add(new NumberSetting("spin", "Spin speed", 1.0, 0.0, 3.0, 0.1));
    public final NumberSetting bounce = add(new NumberSetting("bounce", "Bounce", 1.0, 0.0, 2.0, 0.1));
    public final ColorSetting coreColor = add(new ColorSetting("core_color", "Core colour", 0xFFFFFFFF));
    public final ColorSetting frameColor = add(new ColorSetting("frame_color", "Frame colour", 0xFFFFFFFF));
    public final BoolSetting hidePlate = add(new BoolSetting("hide_plate", "Hide bottom plate", false));

    public CrystalLook() {
        super("crystal_look", "Crystal Look", "Size, spin, bounce and colour of end crystals (visual only).");
        instance = this;
    }

    public static CrystalLook instance() {
        return instance;
    }

    public static boolean active() {
        return instance != null && instance.enabled();
    }
}
