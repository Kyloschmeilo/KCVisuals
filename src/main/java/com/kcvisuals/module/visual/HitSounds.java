package com.kcvisuals.module.visual;

import com.kcvisuals.module.Module;
import com.kcvisuals.module.setting.ModeSetting;
import com.kcvisuals.module.setting.NumberSetting;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/**
 * Plays an extra sound only for yourself when you hit a living entity. Vanilla hit sounds are unchanged; nothing is
 * sent to the server.
 */
public class HitSounds extends Module {
    public static final String CLICK = "Click", CRIT = "Crit", ORB = "Orb", BELL = "Bell", BASS = "Bass",
            CHIME = "Chime", HAT = "Hat";

    public final ModeSetting sound = add(new ModeSetting("sound", "Sound", ORB, CLICK, CRIT, ORB, BELL, BASS, CHIME, HAT));
    public final NumberSetting volume = add(new NumberSetting("volume", "Volume", 0.6, 0.1, 1.0, 0.05));
    public final NumberSetting pitch = add(new NumberSetting("pitch", "Pitch", 1.0, 0.5, 2.0, 0.05));

    public HitSounds() {
        super("hit_sounds", "Hit Sounds", "Extra sound for you when you hit something.");
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            Minecraft mc = Minecraft.getInstance();
            if (enabled() && world.isClientSide() && player == mc.player && entity instanceof LivingEntity le && le.isAlive()) {
                play(mc);
            }
            return InteractionResult.PASS;
        });
    }

    /** Plays the selected sound once (also used as a preview). */
    public void play(Minecraft mc) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(event(), pitch.getFloat(), volume.getFloat()));
    }

    private SoundEvent event() {
        return switch (sound.get()) {
            case CLICK -> SoundEvents.UI_BUTTON_CLICK.value();
            case CRIT -> SoundEvents.PLAYER_ATTACK_CRIT;
            case BELL -> SoundEvents.NOTE_BLOCK_BELL.value();
            case BASS -> SoundEvents.NOTE_BLOCK_BASS.value();
            case CHIME -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case HAT -> SoundEvents.NOTE_BLOCK_HAT.value();
            default -> SoundEvents.EXPERIENCE_ORB_PICKUP;
        };
    }
}
