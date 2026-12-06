package com.kcvisuals.gametest;

import com.kcvisuals.module.visual.AttackCooldown;
import com.kcvisuals.module.visual.BlockOutline;
import com.kcvisuals.module.visual.CrystalLook;
import com.kcvisuals.module.visual.EnchantGlint;
import com.kcvisuals.module.visual.OldAnimations;
import com.kcvisuals.module.visual.SmoothHotbar;
import com.kcvisuals.pack.PackApplier;
import com.kcvisuals.pack.Selection;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Screenshot run for the round-2 visual modules (not an assertion test): builds small scenes and saves screenshots
 * named r2_* so the result can be looked at. Run with ./gradlew runClientGameTest.
 */
public class Round2ScreenshotTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            TestServerContext srv = sp.getServer();
            sp.getConnection().waitForChunksRender();
            for (String c : new String[] {
                    "gamerule advance_time false", "time set noon", "weather clear", "gamerule advance_weather false",
                    "gamemode creative @p", "fill -8 150 -8 8 160 12 air", "fill -8 149 -8 8 149 12 stone",
                    "tp @p 0.5 150 0.5 0 24"}) {
                srv.runCommand(c);
            }
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();

            blockOutline(ctx, srv);
            smoothHotbar(ctx, srv);
            attackCooldown(ctx, srv);
            oldAnimations(ctx, srv);
            crystalLook(ctx, srv);
            enchantGlint(ctx, srv);
        }
    }

    private static void blockOutline(ClientGameTestContext ctx, TestServerContext srv) {
        srv.runCommand("setblock 0 150 3 oak_planks");
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_outline_0_vanilla");
        ctx.runOnClient(c -> {
            BlockOutline m = BlockOutline.instance();
            m.color.set(0xFFFF40C0);
            m.width.set(4.0);
            m.fill.set(true);
            m.fillColor.set(0x40FF40C0);
            m.glideMs.set(300.0);
            m.setEnabled(true);
        });
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_outline_1_full_block");
        srv.runCommand("setblock 0 150 3 oak_slab");
        ctx.waitTick();
        ctx.takeScreenshot("r2_outline_2_shrinking_tick1");
        ctx.waitTicks(2);
        ctx.takeScreenshot("r2_outline_3_shrinking_tick3");
        ctx.waitTicks(20);
        ctx.takeScreenshot("r2_outline_4_slab_settled");
        srv.runCommand("setblock 0 150 3 oak_fence");
        ctx.waitTicks(20);
        ctx.takeScreenshot("r2_outline_5_fence_settled");
        srv.runCommand("setblock 0 150 3 air");
        ctx.runOnClient(c -> BlockOutline.instance().setEnabled(false));
    }

    private static void smoothHotbar(ClientGameTestContext ctx, TestServerContext srv) {
        srv.runCommand("give @p diamond_sword");
        srv.runCommand("give @p totem_of_undying");
        srv.runCommand("give @p end_crystal 64");
        srv.runCommand("give @p obsidian 64");
        ctx.getInput().pressKey(o -> o.keyHotbarSlots[0]);
        ctx.runOnClient(c -> {
            SmoothHotbar.instance().speedMs.set(300.0);
            SmoothHotbar.instance().setEnabled(true);
        });
        ctx.waitTicks(10);
        ctx.getInput().pressKey(o -> o.keyHotbarSlots[6]);
        ctx.waitTick();
        ctx.takeScreenshot("r2_hotbar_1_slide_tick1");
        ctx.waitTicks(2);
        ctx.takeScreenshot("r2_hotbar_2_slide_tick3");
        ctx.waitTicks(20);
        ctx.takeScreenshot("r2_hotbar_3_settled_slot7");
        ctx.getInput().pressKey(o -> o.keyHotbarSlots[0]);
        ctx.waitTicks(20);
        ctx.runOnClient(c -> SmoothHotbar.instance().setEnabled(false));
    }

    private static void attackCooldown(ClientGameTestContext ctx, TestServerContext srv) {
        srv.runCommand("gamemode survival @p");
        ctx.getInput().pressKey(o -> o.keyHotbarSlots[0]);
        ctx.waitTicks(30);
        ctx.getInput().pressKey(o -> o.keyAttack);
        ctx.waitTicks(3);
        ctx.takeScreenshot("r2_cooldown_0_vanilla_charging");
        ctx.runOnClient(c -> AttackCooldown.instance().setEnabled(true));
        ctx.waitTicks(30);
        ctx.getInput().pressKey(o -> o.keyAttack);
        ctx.waitTicks(3);
        ctx.takeScreenshot("r2_cooldown_1_ring_charging");
        ctx.waitTicks(5);
        ctx.takeScreenshot("r2_cooldown_2_ring_later");
        ctx.runOnClient(c -> AttackCooldown.instance().style.set("Bar"));
        ctx.getInput().pressKey(o -> o.keyAttack);
        ctx.waitTicks(4);
        ctx.takeScreenshot("r2_cooldown_3_bar_charging");
        ctx.runOnClient(c -> AttackCooldown.instance().setEnabled(false));
        srv.runCommand("gamemode creative @p");
    }

    private static void oldAnimations(ClientGameTestContext ctx, TestServerContext srv) {
        srv.runCommand("item replace entity @p weapon.offhand with shield");
        ctx.getInput().pressKey(o -> o.keyHotbarSlots[0]);
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_oldanim_0_vanilla_idle");
        ctx.getInput().holdKey(o -> o.keyUse);
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_oldanim_1_vanilla_shield_up");
        ctx.getInput().releaseKey(o -> o.keyUse);
        ctx.runOnClient(c -> OldAnimations.instance().setEnabled(true));
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_oldanim_2_old_idle");
        ctx.getInput().holdKey(o -> o.keyUse);
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_oldanim_3_old_blockhit");
        ctx.getInput().releaseKey(o -> o.keyUse);
        srv.runCommand("item replace entity @p weapon.offhand with air");
        ctx.waitTicks(5);
        ctx.getInput().holdKey(o -> o.keyUse);
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_oldanim_4_old_empty_offhand_rightclick");
        ctx.getInput().releaseKey(o -> o.keyUse);
        ctx.runOnClient(c -> OldAnimations.instance().setEnabled(false));
    }

    private static void crystalLook(ClientGameTestContext ctx, TestServerContext srv) {
        srv.runCommand("summon end_crystal -1.5 150 4.5 {ShowBottom:1b}");
        srv.runCommand("summon end_crystal 2.5 150 4.5 {ShowBottom:1b}");
        srv.runCommand("tp @p 0.5 150 -1.5 0 15");
        ctx.getInput().pressKey(o -> o.keyHotbarSlots[3]);
        ctx.waitTicks(20);
        ctx.takeScreenshot("r2_crystal_0_vanilla");
        ctx.runOnClient(c -> {
            CrystalLook m = CrystalLook.instance();
            m.scale.set(0.6);
            m.coreColor.set(0xFF40FF60);
            m.frameColor.set(0xFFFF40C0);
            m.setEnabled(true);
        });
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_crystal_1_small_tinted");
        ctx.runOnClient(c -> {
            CrystalLook m = CrystalLook.instance();
            m.scale.set(1.5);
            m.hidePlate.set(true);
            m.coreColor.set(0xFFFFFFFF);
            m.frameColor.set(0xFFFFFFFF);
        });
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_crystal_2_big_noplate");
        ctx.runOnClient(c -> CrystalLook.instance().setEnabled(false));
        srv.runCommand("kill @e[type=end_crystal]");
        srv.runCommand("tp @p 0.5 150 0.5 0 24");
    }

    private static void thirdPerson(ClientGameTestContext ctx, boolean front) {
        ctx.runOnClient(c -> c.options.setCameraType(
                front ? net.minecraft.client.CameraType.THIRD_PERSON_FRONT : net.minecraft.client.CameraType.FIRST_PERSON));
        ctx.waitTicks(5);
    }

    private static void enchantGlint(ClientGameTestContext ctx, TestServerContext srv) {
        srv.runCommand("item replace entity @p weapon.mainhand with diamond_sword[enchantments={sharpness:5}]");
        srv.runCommand("item replace entity @p armor.chest with diamond_chestplate[enchantments={protection:1}]");
        srv.runCommand("tp @p 0.5 150 0.5 0 60");
        ctx.waitTicks(10);
        ctx.takeScreenshot("r2_glint_0_vanilla");
        thirdPerson(ctx, true);
        ctx.takeScreenshot("r2_glint_0b_vanilla_front");
        thirdPerson(ctx, false);
        AtomicReference<CompletableFuture<?>> apply = new AtomicReference<>();
        ctx.runOnClient(c -> {
            EnchantGlint m = EnchantGlint.instance();
            m.color.set(0xFF20FF40);
            m.setEnabled(true);
            apply.set(PackApplier.apply(Selection.empty()));
        });
        ctx.waitFor(c -> apply.get().isDone() && c.gui.overlay() == null, 2400);
        ctx.waitTicks(40);
        ctx.takeScreenshot("r2_glint_1_green");
        thirdPerson(ctx, true);
        ctx.takeScreenshot("r2_glint_1b_green_front");
        thirdPerson(ctx, false);
        ctx.runOnClient(c -> EnchantGlint.instance().strength.set(0.0));
        ctx.waitTicks(5);
        ctx.takeScreenshot("r2_glint_2_strength0");
        ctx.runOnClient(c -> {
            EnchantGlint.instance().strength.set(1.0);
            EnchantGlint.instance().setEnabled(false);
        });
    }
}
