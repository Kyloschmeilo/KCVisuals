package com.kcvisuals.gui.profiles;

import com.kcvisuals.KCVisuals;
import com.kcvisuals.gui.TabPanel;
import com.kcvisuals.gui.Theme;
import com.kcvisuals.gui.packs.PackNames;
import com.kcvisuals.gui.packs.PackSession;
import com.kcvisuals.gui.widget.Button;
import com.kcvisuals.gui.widget.Draw;
import com.kcvisuals.gui.widget.ScrollPanel;
import com.kcvisuals.gui.widget.TextField;
import com.kcvisuals.pack.Category;
import com.kcvisuals.pack.PackIndex;
import com.kcvisuals.pack.ProfileStore;
import com.kcvisuals.pack.Selection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;
import com.mojang.blaze3d.platform.InputConstants;

/** Profiles tab: list of saved profiles with New / Duplicate / Rename / Delete / Activate. */
public class ProfilesTab implements TabPanel {
    private static final int BAR_H = 20;
    private static final int ROW_H = 24;
    private static final int HEAD_BTN_H = 18;
    private static final long CONFIRM_MS = 3000;

    private record Info(String name, Selection selection, int dropped) {}

    private final PackSession session;
    private final TextField name;
    private final Button create, duplicate, rename, activate, delete, export, importBtn;
    private final ProfileList list;
    private final PickList picks;
    private final List<Info> profiles = new ArrayList<>();
    private String selected;
    private int builtRevision = -1;
    private long confirmDeleteUntil;
    private long confirmActivateUntil;
    private boolean storeBusy;
    private String message;
    private int messageColor;
    private long messageUntil;
    private int x, y, w, h;
    private int listX, listY, listW, listH, detX, detY, detW, detH;

    public ProfilesTab(PackSession session) {
        this.session = session;
        this.name = new TextField(0, 0, 0, BAR_H, "Profile name…").maxLength(40).onEnter(this::doCreate);
        this.create = new Button(0, 0, 0, BAR_H, "New", Button.Style.SECONDARY, this::doCreate);
        this.duplicate = new Button(0, 0, 0, BAR_H, "Duplicate", Button.Style.SECONDARY, this::doDuplicate);
        this.rename = new Button(0, 0, 0, BAR_H, "Rename", Button.Style.SECONDARY, this::doRename);
        this.activate = new Button(0, 0, 0, BAR_H, "Activate", Button.Style.PRIMARY, this::doActivate);
        this.delete = new Button(0, 0, 0, BAR_H, "Delete", Button.Style.DANGER, this::doDelete);
        this.export = new Button(0, 0, 0, HEAD_BTN_H, "Export", Button.Style.GHOST, this::doExport)
                .tooltip("Copy this profile to the clipboard to share it");
        this.importBtn = new Button(0, 0, 0, HEAD_BTN_H, "Import", Button.Style.GHOST, this::doImport)
                .tooltip("Create a profile from the clipboard (name from the field above, if set)");
        this.list = new ProfileList();
        this.picks = new PickList();
    }

    @Override
    public void init(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        int bw1 = Button.widthFor("New") + 6, bw2 = Button.widthFor("Duplicate"), bw3 = Button.widthFor("Rename");
        int right = x + w;
        rename.setBounds(right - bw3, y, bw3, BAR_H);
        duplicate.setBounds(rename.x - 4 - bw2, y, bw2, BAR_H);
        create.setBounds(duplicate.x - 4 - bw1, y, bw1, BAR_H);
        name.setBounds(x, y, Math.max(60, Math.min(180, create.x - 8 - x)), BAR_H);

        int bodyY = y + BAR_H + 8;
        int bodyH = h - BAR_H - 8;
        listX = x;
        listY = bodyY;
        listW = Math.max(130, w * 42 / 100);
        listH = bodyH;
        list.setBounds(listX + 2, listY + 4, listW - 4, listH - 8);
        detX = listX + listW + 8;
        detY = bodyY;
        detW = w - listW - 8;
        detH = bodyH;
        int aw = Math.min(Button.widthFor("Discard changes?"), Math.max(Button.widthFor("Activate") + 6, (w - Math.max(130, w * 42 / 100) - 8) / 2 - 12));
        int dw = Button.widthFor("Really delete?");
        activate.setBounds(detX + detW - 8 - aw, detY + detH - 8 - BAR_H, aw, BAR_H);
        delete.setBounds(activate.x - 4 - dw, activate.y, dw, BAR_H);
        picks.setBounds(detX + 6, detY + 34, detW - 10, detH - 34 - BAR_H - 16);
        int iw = Button.widthFor("Import"), ew = Button.widthFor("Export");
        importBtn.setBounds(detX + detW - 6 - iw, detY + 6, iw, HEAD_BTN_H);
        export.setBounds(importBtn.x - 4 - ew, detY + 6, ew, HEAD_BTN_H);
    }

    private void doExport() {
        Info sel = find(selected);
        if (sel == null) {
            return;
        }
        net.minecraft.client.Minecraft.getInstance().keyboardHandler
                .setClipboard(ProfileStore.exportString(sel.name(), sel.selection()));
        flash("“" + sel.name() + "” copied to the clipboard", Theme.SUCCESS);
    }

    private void doImport() {
        ProfileStore.Shared shared;
        try {
            shared = ProfileStore.parseShared(net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard());
        } catch (IllegalArgumentException e) {
            flash("The clipboard does not contain a KC Visuals profile", Theme.WARNING);
            return;
        }
        String n;
        if (!name.text().isBlank()) {
            n = newName();
            if (n == null) {
                return;
            }
        } else {
            n = uniqueName(shared.name() != null ? shared.name() : "Imported");
        }
        ProfileStore store = session.store();
        String target = n;
        runStore(() -> store.save(target, shared.selection()), "Imported “" + n + "”", "Import failed", () -> {
            selected = target;
            name.setText("");
        });
    }

    private String uniqueName(String base) {
        String n = base;
        int i = 2;
        while (exists(n)) {
            n = base + " " + i++;
        }
        return n;
    }

    private void refresh() {
        profiles.clear();
        ProfileStore store = session.store();
        PackIndex idx = session.index() != null ? session.index() : new PackIndex(Map.of());
        List<String> names = new ArrayList<>(store.list());
        String active = activeName();
        if (names.stream().noneMatch(n -> n.equalsIgnoreCase(active))) {
            names.add(0, active);
        }
        for (String n : names) {
            try {
                ProfileStore.LoadResult r = store.load(n, idx);
                profiles.add(new Info(n, r.selection(), r.droppedCategories().size()));
            } catch (RuntimeException e) {
                KCVisuals.LOGGER.warn("Skipping profile '{}'", n, e);
            }
        }
        if (selected == null || find(selected) == null) {
            selected = active;
        }
        builtRevision = session.revision();
    }

    private String activeName() {
        String a = session.activeProfile();
        return a != null ? a : session.store().active();
    }

    private Info find(String n) {
        for (Info i : profiles) {
            if (i.name().equals(n)) {
                return i;
            }
        }
        return null;
    }

    private boolean exists(String n) {
        return profiles.stream().anyMatch(i -> i.name().equalsIgnoreCase(n));
    }

    private void flash(String msg, int color) {
        message = msg;
        messageColor = color;
        messageUntil = Util.getMillis() + 3500;
    }

    /** Validated name from the text field, or null (with an error message shown). */
    private String newName() {
        String n = name.text().strip();
        if (n.isEmpty()) {
            flash("Bitte oben einen Namen eingeben", Theme.WARNING);
            name.setFocused(true);
            return null;
        }
        if (exists(n)) {
            flash("A profile “" + n + "” already exists", Theme.DANGER);
            return null;
        }
        return n;
    }

    private void doCreate() {
        String n = newName();
        if (n == null) {
            return;
        }
        ProfileStore store = session.store();
        runStore(() -> store.save(n, Selection.empty()), "Profile “" + n + "” created", "Saving failed", () -> {
            selected = n;
            name.setText("");
        });
    }

    /**
     * Runs a profile file operation on the IO thread; the UI part ({@code onSuccess}, touch, message) happens back on
     * the client thread. Further file actions are ignored until it finished.
     */
    private void runStore(Runnable work, String okMessage, String failMessage, Runnable onSuccess) {
        if (storeBusy) {
            flash("Bitte kurz warten…", Theme.WARNING);
            return;
        }
        storeBusy = true;
        session.runIO(work).whenComplete((v, err) -> {
            storeBusy = false;
            Throwable cause = err instanceof java.util.concurrent.CompletionException && err.getCause() != null ? err.getCause() : err;
            if (cause == null) {
                onSuccess.run();
                session.touch();
                flash(okMessage, Theme.SUCCESS);
            } else if (cause instanceof IllegalArgumentException) {
                flash("Invalid name (not allowed: / \\ : * ? \" < > |)", Theme.DANGER);
            } else {
                KCVisuals.LOGGER.error("Profile operation failed", cause);
                flash(failMessage, Theme.DANGER);
            }
        });
    }

    private void doDuplicate() {
        Info src = find(selected);
        if (src == null) {
            return;
        }
        String n = name.text().isBlank() ? uniqueCopyName(src.name()) : newName();
        if (n == null) {
            return;
        }
        // save (not file copy) so a profile that only exists implicitly can be duplicated too
        ProfileStore store = session.store();
        Selection sel = src.selection();
        runStore(() -> store.save(n, sel), "Copy “" + n + "” created", "Duplicating failed", () -> {
            selected = n;
            name.setText("");
        });
    }

    private String uniqueCopyName(String base) {
        String n = base + " Kopie";
        int i = 2;
        while (exists(n)) {
            n = base + " Kopie " + i++;
        }
        return n;
    }

    private void doRename() {
        Info src = find(selected);
        if (src == null) {
            return;
        }
        String n = name.text().strip();
        if (!n.isEmpty() && !n.equals(src.name()) && n.equalsIgnoreCase(src.name())) {
            // case-only rename: fine on any file system via a temporary name below
        } else {
            n = newName();
            if (n == null) {
                return;
            }
        }
        ProfileStore store = session.store();
        Selection sel = src.selection();
        String oldName = src.name();
        String newName = n;
        boolean wasActive = oldName.equals(activeName());
        runStore(() -> {
            store.save(newName, sel);
            if (!newName.equalsIgnoreCase(oldName)) {
                store.delete(oldName);
            }
            if (wasActive) {
                store.setActive(newName);
            }
        }, "Renamed to “" + n + "”", "Renaming failed", () -> {
            if (wasActive) {
                session.setActiveProfileName(newName);
            }
            selected = newName;
            name.setText("");
        });
    }

    private void doDelete() {
        Info src = find(selected);
        if (src == null) {
            return;
        }
        if (src.name().equals(activeName())) {
            flash("The active profile cannot be deleted", Theme.WARNING);
            return;
        }
        long now = Util.getMillis();
        if (now > confirmDeleteUntil) {
            confirmDeleteUntil = now + CONFIRM_MS;
            return;
        }
        confirmDeleteUntil = 0;
        ProfileStore store = session.store();
        String victim = src.name();
        runStore(() -> store.delete(victim), "Profile “" + victim + "” deleted", "Deleting failed",
                () -> selected = activeName());
    }

    private void doActivate() {
        if (selected == null) {
            return;
        }
        long now = Util.getMillis();
        if (session.isDirty() && now > confirmActivateUntil) {
            // un-applied picks in the Packs tab would be replaced by the profile: ask once more
            confirmActivateUntil = now + CONFIRM_MS;
            return;
        }
        confirmActivateUntil = 0;
        session.activate(selected);
    }

    /** Selects a profile row programmatically (dev checks / keyboard). */
    public void selectProfile(String n) {
        selected = n;
        confirmDeleteUntil = 0;
        confirmActivateUntil = 0;
    }

    @Override
    public void render(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
        session.ensureLoaded();
        if (builtRevision != session.revision()) {
            refresh();
        }
        Info sel = find(selected);
        boolean confirming = Util.getMillis() < confirmDeleteUntil;
        delete.label(confirming ? "Really delete?" : "Delete");
        delete.style = confirming ? Button.Style.DANGER : Button.Style.SECONDARY;
        boolean isActive = sel != null && sel.name().equals(activeName());
        delete.enabled = sel != null && !isActive;
        activate.enabled = sel != null && session.index() != null && !session.isApplying() && !session.isSelectionUnknown();
        boolean confirmActivate = Util.getMillis() < confirmActivateUntil;
        activate.label(session.isApplying() ? "Applying…"
                : confirmActivate ? "Discard changes?" : (isActive ? "Re-apply" : "Activate"));
        activate.style = confirmActivate ? Button.Style.DANGER : Button.Style.PRIMARY;
        duplicate.enabled = rename.enabled = sel != null;

        name.render(ctx, mx, my, delta);
        create.render(ctx, mx, my, delta);
        duplicate.render(ctx, mx, my, delta);
        rename.render(ctx, mx, my, delta);

        Draw.roundRect(ctx, listX, listY, listW, listH, 6, Theme.withAlpha(Theme.SURFACE, 0.55f));
        Draw.roundRect(ctx, detX, detY, detW, detH, 6, Theme.withAlpha(Theme.SURFACE, 0.55f));
        list.render(ctx, mx, my, delta);

        export.enabled = sel != null;
        importBtn.enabled = !storeBusy;
        export.render(ctx, mx, my, delta);
        importBtn.render(ctx, mx, my, delta);
        if (sel != null) {
            int hx = detX + 10, hy = detY + 9;
            String title = Draw.ellipsize(sel.name(), Math.max(20, export.x - hx - 50));
            Draw.text(ctx, title, hx, hy, Theme.TEXT);
            if (isActive) {
                int bx = hx + Draw.font().width(title) + 8;
                Draw.roundRect(ctx, bx - 1, hy - 3, Draw.font().width("Active") + 10, 14, 7, Theme.withAlpha(Theme.ACCENT, 0.3f));
                Draw.text(ctx, "Active", bx + 4, hy, 0xFFFFFFFF);
            }
            int n = sel.selection().picks().size();
            String sub = n == 0 ? "All Vanilla" : (n == 1 ? "1 category customized" : n + " categories customized");
            if (sel.dropped() > 0) {
                sub += " · " + sel.dropped() + " with missing pack";
            }
            Draw.text(ctx, Draw.ellipsize(sub, detW - 20), hx, hy + 12, sel.dropped() > 0 ? Theme.WARNING : Theme.TEXT_FAINT);
            Draw.hairline(ctx, detX + 8, detX + detW - 8, detY + 31, Theme.BORDER);
            picks.render(ctx, mx, my, delta);
        }
        delete.render(ctx, mx, my, delta);
        activate.render(ctx, mx, my, delta);

        if (message != null && Util.getMillis() < messageUntil) {
            Draw.text(ctx, Draw.ellipsize(message, detW - 16 - activate.w - delete.w),
                    detX + 10, activate.y + 6, messageColor);
        } else if (session.isSelectionUnknown()) {
            Draw.text(ctx, Draw.ellipsize("Packs not scanned – rescan in the Packs tab", detW - 24 - activate.w - delete.w),
                    detX + 10, activate.y + 6, Theme.DANGER);
        } else if (session.isDirty()) {
            Draw.text(ctx, Draw.ellipsize("Unsaved changes in the Packs tab", detW - 24 - activate.w - delete.w),
                    detX + 10, activate.y + 6, Theme.TEXT_FAINT);
        }
    }

    /** Left column: one row per profile with pick count and an "active" marker. */
    private final class ProfileList extends ScrollPanel {
        private final Map<String, Float> hover = new HashMap<>();

        ProfileList() {
            super(0, 0, 0, 0);
        }

        @Override
        protected int contentHeight() {
            return profiles.size() * (ROW_H + 2) + 2;
        }

        @Override
        protected void renderContent(GuiGraphicsExtractor ctx, int mx, int my, float delta, int top, boolean inside) {
            String active = activeName();
            for (int i = 0; i < profiles.size(); i++) {
                Info p = profiles.get(i);
                int ry = top + 2 + i * (ROW_H + 2);
                boolean sel = p.name().equals(selected);
                boolean over = inside && Draw.inside(mx, my, x + 2, ry, w - 9, ROW_H);
                float hv = Draw.approach(hover.getOrDefault(p.name(), 0f), over && !sel ? 1f : 0f);
                hover.put(p.name(), hv);
                int rx = x + 2, rw = w - 9;
                if (sel) {
                    Draw.roundRect(ctx, rx, ry, rw, ROW_H, 5, Theme.withAlpha(Theme.ACCENT, 0.20f));
                    Draw.roundRect(ctx, rx, ry + 6, 2, ROW_H - 12, 1, Theme.ACCENT);
                } else if (hv > 0.01f) {
                    Draw.roundRect(ctx, rx, ry, rw, ROW_H, 5, Theme.withAlpha(Theme.SURFACE_HOVER, hv));
                }
                boolean act = p.name().equals(active);
                // avatar circle with the initial
                int ax = rx + 6, ay = ry + 4;
                Draw.roundRect(ctx, ax, ay, 16, 16, 8, act ? Theme.ACCENT : Theme.BORDER);
                String initial = p.name().isEmpty() ? "?" : p.name().substring(0, 1).toUpperCase(Locale.ROOT);
                Draw.textCentered(ctx, initial, ax + 8, ay + 4, 0xFFFFFFFF);
                int tx = ax + 22;
                int n = p.selection().picks().size();
                String sub = n == 0 ? "Vanilla" : (n == 1 ? "1 category" : n + " categories");
                Draw.text(ctx, Draw.ellipsize(p.name(), rw - (tx - rx) - (act ? 40 : 8)), tx, ry + 3,
                        sel ? 0xFFFFFFFF : Theme.mix(Theme.TEXT_DIM, Theme.TEXT, hv));
                Draw.text(ctx, sub, tx, ry + 13, Theme.TEXT_FAINT);
                if (act) {
                    String a = "Active";
                    int aw = Draw.font().width(a);
                    Draw.roundRect(ctx, rx + rw - aw - 14, ry + 6, aw + 8, 12, 6, Theme.withAlpha(Theme.SUCCESS, 0.25f));
                    Draw.text(ctx, a, rx + rw - aw - 10, ry + 8, Theme.SUCCESS);
                }
            }
        }

        @Override
        protected boolean contentClicked(double mx, double cy, int button) {
            int i = (int) ((cy - 2) / (ROW_H + 2));
            if (button == 0 && cy >= 2 && i >= 0 && i < profiles.size()) {
                selected = profiles.get(i).name();
                confirmDeleteUntil = 0;
                confirmActivateUntil = 0;
                return true;
            }
            return false;
        }
    }

    /** Right column: what the selected profile picks, per category. */
    private final class PickList extends ScrollPanel {
        PickList() {
            super(0, 0, 0, 0);
        }

        private List<String[]> rows() {
            Info sel = find(selected);
            List<String[]> rows = new ArrayList<>();
            if (sel == null) {
                return rows;
            }
            PackIndex idx = session.index();
            for (Category c : session.registry().all()) {
                String pack = sel.selection().packFor(c.id());
                if (pack != null) {
                    PackIndex.PackInfo info = idx == null ? null : idx.packs().get(pack);
                    rows.add(new String[] {c.displayName(), PackNames.clean(info == null ? pack : info.displayName())});
                }
            }
            return rows;
        }

        @Override
        protected int contentHeight() {
            return rows().size() * 12 + 4;
        }

        @Override
        protected void renderContent(GuiGraphicsExtractor ctx, int mx, int my, float delta, int top, boolean inside) {
            List<String[]> rows = rows();
            if (rows.isEmpty()) {
                Draw.text(ctx, "No category customized – choose one in the Packs tab.", x + 4, top + 4, Theme.TEXT_FAINT);
                return;
            }
            int col = Math.min(w / 2, 100);
            for (int i = 0; i < rows.size(); i++) {
                int ry = top + 2 + i * 12;
                Draw.text(ctx, Draw.ellipsize(rows.get(i)[0], col - 6), x + 4, ry, Theme.TEXT_DIM);
                Draw.text(ctx, Draw.ellipsize(rows.get(i)[1], w - col - 10), x + col, ry, Theme.TEXT);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (name.mouseClicked(mx, my, button)) {
            return true;
        }
        for (Button b : List.of(create, duplicate, rename, activate, delete, export, importBtn)) {
            if (b.mouseClicked(mx, my, button)) {
                return true;
            }
        }
        if (!delete.isMouseOver(mx, my)) {
            confirmDeleteUntil = 0;
        }
        if (!activate.isMouseOver(mx, my)) {
            confirmActivateUntil = 0;
        }
        return list.mouseClicked(mx, my, button) || picks.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        return list.mouseReleased(mx, my, button) | picks.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        return list.mouseDragged(mx, my, button, dx, dy) || picks.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double amount) {
        return list.mouseScrolled(mx, my, amount) || picks.mouseScrolled(mx, my, amount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (name.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (keyCode == InputConstants.KEY_UP || keyCode == InputConstants.KEY_DOWN) {
            int i = 0;
            for (int k = 0; k < profiles.size(); k++) {
                if (profiles.get(k).name().equals(selected)) {
                    i = k;
                }
            }
            if (!profiles.isEmpty()) {
                i = Math.floorMod(i + (keyCode == InputConstants.KEY_UP ? -1 : 1), profiles.size());
                selectProfile(profiles.get(i).name());
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        return name.charTyped(chr, modifiers);
    }
}
