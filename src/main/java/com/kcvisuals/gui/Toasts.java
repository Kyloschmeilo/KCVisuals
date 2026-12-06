package com.kcvisuals.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;

/** Toast notifications. Call on the client thread. */
public final class Toasts {
    /** Progress → result of an apply; same type so the result replaces the progress toast in place. */
    public static final SystemToast.SystemToastId APPLY = new SystemToast.SystemToastId(5000L);
    public static final SystemToast.SystemToastId MISSING = new SystemToast.SystemToastId(8000L);
    public static final SystemToast.SystemToastId SKIPPED = new SystemToast.SystemToastId(6000L);
    public static final SystemToast.SystemToastId DROPPED = new SystemToast.SystemToastId(8000L);
    public static final SystemToast.SystemToastId INFO = new SystemToast.SystemToastId(4000L);

    private Toasts() {}

    /** Shows or updates the single toast of {@code type} (one-line description). */
    public static void show(SystemToast.SystemToastId type, String title, String description) {
        SystemToast.addOrUpdate(Minecraft.getInstance().gui.toastManager(), type, Component.literal(title),
                description == null ? null : Component.literal(description));
    }

    /** A new toast whose description wraps over several lines (for lists of names). */
    public static void multiline(SystemToast.SystemToastId type, String title, String description) {
        Minecraft mc = Minecraft.getInstance();
        SystemToast.forceHide(mc.gui.toastManager(), type);
        mc.gui.toastManager().addToast(new SystemToast(type, Component.literal(title), Component.literal(description)));
    }
}
