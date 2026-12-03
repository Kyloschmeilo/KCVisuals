package com.kcvisuals.module.visual;

import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.BoolSetting;

/** 1.7/1.8 style first-person item animations. (Round 2; see docs/superpowers/specs/2026-12-03-kc-visuals-neue-features-design.md.) */
public class OldAnimations extends Module {
    private static OldAnimations instance;

    public final BoolSetting noReequip = add(new BoolSetting("no_reequip", "No re-equip dip", true));
    public final BoolSetting oldPose = add(new BoolSetting("old_pose", "1.7 item pose", true));
    public final BoolSetting blockHit = add(new BoolSetting("block_hit", "Block-hit pose (shield)", true));

    public OldAnimations() {
        super("old_animations", "Old Animations", "1.7/1.8 style first-person item animations.");
        instance = this;
    }

    public static OldAnimations instance() {
        return instance;
    }

    public static boolean active() {
        return instance != null && instance.enabled();
    }
}
