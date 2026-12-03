# KC Visuals Round 2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add six visual-only modules to KC Visuals: Enchant Glint, Block Outline, Smooth Hotbar, Old Animations, Attack Cooldown and Crystal Look.

**Architecture:** Task 0 (Opus, on `feature/visuals-round2`) creates the six `Module` classes with all their settings and registers them. Tasks 1–6 then run in parallel, each in its own git worktree branched from the Task 0 commit. Every task owns its module class, its own new mixin classes, its own helpers under `render/<feature>/`, and its own tests. Opus merges the branches one by one.

**Tech Stack:** Minecraft 1.21.11, Fabric Loader 0.20.1, Fabric API 0.141.6+1.21.11, Yarn 1.21.11+build.6, Java 21, JUnit 5 (`./gradlew test`).

**Spec:** `docs/superpowers/specs/2026-12-03-kc-visuals-neue-features-design.md`. Read it fully. The "Claudes Entscheidung" and "Vom Nutzer entschieden" lines are binding.

## Global Constraints

- Visual and client-only. Nothing may change hits, reach, timing, hitboxes or information about other players.
- New modules are off by default (`Module.enabled` starts false; nothing to do).
- Do **not** edit existing mixin classes. In particular `InGameHudCrosshairMixin`, `HeldItemRendererMixin` and `LivingEntitySwingMixin` stay untouched. Create new mixin classes. A second mixin on the same method is fine; set its order with `@Mixin(value = X.class, priority = N)`.
- Register new mixins by **appending** your class names to the end of the `client` array in `src/main/resources/kcvisuals.mixins.json`. That is the only shared file you may touch, apart from the files your task lists.
- Follow the existing module pattern: a static `instance`, plus `instance()` and `active()`, exactly as in `CustomHand`.
- Settings use the existing types: `NumberSetting(key, name, def, min, max, step)`, `ColorSetting(key, name, argb)`, `BoolSetting(key, name, def)`, `ModeSetting(key, name, def, modes...)`.
- Must work without Sodium or Iris.
- Verify with `./gradlew build` (compiles, runs all tests). Expected: `BUILD SUCCESSFUL`.
- Advisor: if the `advisor` tool is available to you, call it once before writing code and once before your final report.
- Final report: what you built, files touched, the test results, and an **in-game checklist** of 4–8 lines (what to do in game, what should be seen) for Opus to run.

## Review Focus

1. Block Outline: target changes while the game is paused or the window is unfocused. Expect no long fly-across on resume (the >300 ms snap rule). Test: `OutlineAnimatorTest.snapsAfterGap`.
2. Smooth Hotbar: wrap-around scroll from slot 9 to 1. Expect a jump, not a slide across the bar. Test: `HotbarSlideTest.wrapJumps`.
3. Attack Cooldown: progress values outside 0–1 (vanilla can return slightly over 1). Expect clamping and no overdraw. Test: `CooldownRingTest.clampsProgress`.
4. Glint: an old profile that only picked a pack for `armor_layers`. Expect that pack to become the `glint` pick on load. Test: `GlintMigrationTest.armorLayersPickBecomesGlint`.
5. Old Animations together with Custom Hand. Expect both to apply, with Custom Hand on top. This is an in-game checklist item, because there is no unit seam.

---

### Task 0: Scaffold (Opus, before dispatch)

**Files:**
- Create: `src/main/java/com/kcvisuals/module/visual/{EnchantGlint,BlockOutline,SmoothHotbar,OldAnimations,AttackCooldown,CrystalLook}.java`
- Modify: `src/main/java/com/kcvisuals/KCVisuals.java` (registerModules: append the six after `RenderTweaks`, in that order)

**Produces:** each class has `public static X instance()` and `public static boolean active()`, plus these public final settings (key, name, default, range/step):

- `EnchantGlint("enchant_glint")`:
  - `color` ColorSetting `0xFF8040CC`
  - `speed` 1.0 in 0–3, step 0.1
  - `strength` 1.0 in 0–1, step 0.05
- `BlockOutline("block_outline")`:
  - `color` `0xCCFFFFFF`
  - `width` 2.0 in 1–6, step 0.5
  - `fill` false
  - `fillColor` `0x26FFFFFF`
  - `animated` true
  - `glideMs` 80 in 0–300, step 10
- `SmoothHotbar("smooth_hotbar")`:
  - `speedMs` 80 in 10–300, step 10
- `OldAnimations("old_animations")`:
  - `noReequip` true
  - `oldPose` true
  - `blockHit` true
- `AttackCooldown("attack_cooldown")`:
  - `style` mode `Ring` | `Bar`, default `Ring`
  - `colorStart` `0xFFFF4040`
  - `colorEnd` `0xFF40FF60`
  - `radius` 8 in 4–20, step 1
  - `thickness` 2 in 1–5, step 0.5
  - `hideWhenFull` true
- `CrystalLook("crystal_look")`:
  - `scale` 1.0 in 0.3–1.5, step 0.05
  - `spin` 1.0 in 0–3, step 0.1
  - `bounce` 1.0 in 0–2, step 0.1
  - `coreColor` `0xFFFFFFFF`
  - `frameColor` `0xFFFFFFFF`
  - `hidePlate` false

The descriptions are short English sentences, like the existing modules.

- [ ] **Step 1:** Write the six classes and register them.
- [ ] **Step 2:** Run `./gradlew build`. Expected: `BUILD SUCCESSFUL`. Open the game, check that the six modules appear in the Visuals tab, and toggle each without a crash.
- [ ] **Step 3:** Commit `feat: scaffold round-2 visual modules`.

---

### Task 1: Enchant Glint

**Files:**
- Modify: `EnchantGlint.java`, `src/main/resources/assets/kcvisuals/categories.json`, `pack/Category.java`, `pack/CategoryRegistry.java`, `pack/PackBuilder.java`, `pack/ProfileStore.java`, `gui/packs/CategoryList.java`, and the Glint UI entry point in `gui/visuals/VisualsTab.java` (an "Apply" button and a pack picker only for this module)
- Create: `render/glint/GlintTint.java`, your glint mixin(s)
- Test: `src/test/java/com/kcvisuals/render/glint/GlintTintTest.java`, `src/test/java/com/kcvisuals/pack/GlintMigrationTest.java`

**Interfaces:**
- `Category` gets a `boolean hidden` component. It reads the JSON key `"hidden"`, with default false. Update every constructor call.
- `categories.json`:
  - Remove `textures/misc/enchanted_glint_armor.png*` from `armor_layers` and rename it to "Other Armor".
  - Add the category `{"id":"glint","group":"Armor","displayName":"Glint","hidden":true,"previewPath":"textures/misc/enchanted_glint_item.png","paths":["textures/misc/enchanted_glint_item.png*","textures/misc/enchanted_glint_armor.png*","textures/misc/enchanted_glint_entity.png*"]}`.
- `CategoryList` skips hidden categories.
- `GlintTint.tint(int[] argb, int rgb, ...)`: a pure function that multiplies each pixel's RGB by the tint and keeps alpha. It tints every frame of an animated strip, because it is per pixel.
- `PackBuilder`:
  - Module off: the `glint` category is skipped.
  - Module on: the chosen pack's glint files are copied (or the vanilla ones are read from the game when the pick is Vanilla). The PNGs are tinted with `EnchantGlint.color` RGB and `.mcmeta` is copied unchanged.
  - Keep `PackBuilder` testable: pass the tint in as a parameter, and do not read the module from inside the pure path.
- `ProfileStore.load`: if the selection has `armor_layers` but no `glint`, set `glint` to the same pack.
- Speed and strength are live: a mixin scales the glint texturing speed and alpha (vanilla's glint-speed and glint-strength paths).
- "Apply" calls the existing `PackApplier.apply(selection)`.

- [ ] **Step 1:** Write `GlintTintTest`:
  - white `0xFFFFFFFF` tinted with `0x8040CC` gives `0xFF8040CC`
  - alpha is preserved for `0x80FFFFFF`
  - a black pixel stays black
- [ ] **Step 2:** Write `GlintMigrationTest.armorLayersPickBecomesGlint`, and a second test where an existing `glint` pick is not overwritten.
- [ ] **Step 3:** Run `./gradlew test`. Expected: the new tests fail.
- [ ] **Step 4:** Implement the interfaces above.
- [ ] **Step 5:** Run `./gradlew build`. Expected: `BUILD SUCCESSFUL`, including `CategoryRegistryTest`, `RealPackCoverageTest` and `PackBuilderTest`. Update them only where the glint move requires it.
- [ ] **Step 6:** Commit `feat: enchant glint module with pack glint picker`.

### Task 2: Block Outline

**Files:**
- Modify: `BlockOutline.java`
- Create: `render/outline/OutlineAnimator.java`, your outline mixin(s)
- Test: `src/test/java/com/kcvisuals/render/outline/OutlineAnimatorTest.java`

**Interfaces:**
- `OutlineAnimator`:
  - `void update(Box target /* null = none */, long nowMs, double glideMs)`
  - `Box current()`
  - `float alpha()`
- Smoothing is exponential: `k = 1 - exp(-dt / (glideMs/3))`, applied per corner.
- `glideMs == 0` sets the box to the target immediately.
- When the target is null, alpha fades to 0 over `glideMs`.
- When a target appears after more than 300 ms of no target, or after a gap of more than 300 ms in `update` calls, the box snaps to the target.
- Block targets only. The mixin cancels the vanilla block outline when the module is active and draws its own lines, plus the optional fill, depth-tested. When the animation has settled (corner distance < 0.001), draw the real `VoxelShape`; otherwise draw the animated box.

- [ ] **Step 1:** Write the tests:
  - `glideZeroIsInstant`
  - `movesTowardTarget` (after 80 ms, more than 90 % of the way there)
  - `snapsAfterGap`
  - `fadesWhenNoTarget`
  - `resizesBetweenShapes` (full block to slab; the height shrinks monotonically)
- [ ] **Step 2:** Run `./gradlew test`. Expected: FAIL.
- [ ] **Step 3:** Implement `OutlineAnimator` and the mixin.
- [ ] **Step 4:** Run `./gradlew build`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 5:** Commit `feat: block outline module with glide animation`.

### Task 3: Smooth Hotbar

**Files:**
- Modify: `SmoothHotbar.java`
- Create: `render/hotbar/HotbarSlide.java`, your hotbar mixin
- Test: `src/test/java/com/kcvisuals/render/hotbar/HotbarSlideTest.java`

**Interfaces:**
- `HotbarSlide`:
  - `float position(int selectedSlot, long nowMs, double speedMs)` returns the fractional slot index that the selection frame is drawn at.
  - Exponential smoothing, the same formula as Task 2.
  - If the slot changed by 8 (wrap from 0 to 8 or 8 to 0), it jumps.
  - The mixin only changes the x of the selection-frame texture draw in `InGameHud`'s hotbar rendering. The real selected slot is untouched.

- [ ] **Step 1:** Write the tests:
  - `settlesOnSlot`
  - `slidesBetweenNeighbours` (position strictly between 2 and 3 mid-slide)
  - `wrapJumps`
- [ ] **Step 2:** Run `./gradlew test`. Expected: FAIL.
- [ ] **Step 3:** Implement `HotbarSlide` and the mixin.
- [ ] **Step 4:** Run `./gradlew build`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 5:** Commit `feat: smooth hotbar selection`.

### Task 4: Old Animations

**Files:**
- Modify: `OldAnimations.java`
- Create: your held-item mixin(s), plus `render/oldanim/OldPose.java` if you want testable constants
- Test: in-game checklist only (there are no pure seams), unless you extract math

**Interfaces / behaviour:**
- `noReequip`: the first-person item never dips after an attack or a switch (equip progress is visually held at full).
- `oldPose`: 1.7/1.8 item position and angle for swords and tools. Choose the values from references of old clients.
- `blockHit`:
  - Only while the player `isUsingItem()` **and** the active item is a shield in the off hand **and** the main hand holds a sword.
  - Draw the main-hand sword in the old block pose, and skip rendering the off-hand shield in first person during that time.
  - Swinging in this pose shows the block-hit swing.
  - With an empty offhand, nothing happens.
- Ordering: set this mixin's priority so that Custom Hand's offset, rotation and scale apply after (on top of) the old pose.

- [ ] **Step 1:** Implement the three toggles.
- [ ] **Step 2:** Run `./gradlew build`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 3:** Write the in-game checklist, including the Custom Hand combination and the shield cases.
- [ ] **Step 4:** Commit `feat: old animations module`.

### Task 5: Attack Cooldown

**Files:**
- Modify: `AttackCooldown.java`
- Create: `render/cooldown/CooldownRing.java`, your indicator mixin
- Test: `src/test/java/com/kcvisuals/render/cooldown/CooldownRingTest.java`

**Interfaces:**
- `CooldownRing`:
  - `static float clamp(float progress)`
  - `static int color(float progress, int argbStart, int argbEnd)` is a per-channel linear blend.
  - `static float fadeAlpha(float progress, long msSinceFull)` fades out over 150 ms once progress reaches 1. It returns 1 while the progress is below 1.
- Progress comes from `player.getAttackCooldownProgress(tickDelta)`, using frame `tickDelta`.
- Ring: an arc from 12 o'clock clockwise around the screen centre with `radius` and `thickness`. Bar: a horizontal bar centred under the crosshair.
- When the module is active, suppress both vanilla attack indicators (the crosshair one and the hotbar one) with a new mixin. Do not touch `InGameHudCrosshairMixin`.

- [ ] **Step 1:** Write the tests:
  - `clampsProgress` (-0.2 gives 0, 1.05 gives 1)
  - `colorEnds` (0 gives start, 1 gives end)
  - `colorMid`
  - `fadeAlpha` (1 below full; about 0 after 150 ms)
- [ ] **Step 2:** Run `./gradlew test`. Expected: FAIL.
- [ ] **Step 3:** Implement `CooldownRing`, the rendering and the suppression mixin.
- [ ] **Step 4:** Run `./gradlew build`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 5:** Commit `feat: attack cooldown indicator`.

### Task 6: Crystal Look

**Files:**
- Modify: `CrystalLook.java`
- Create: your end-crystal renderer mixin(s)
- Test: in-game checklist (plus a pure helper test if you extract math)

**Interfaces / behaviour:**
- In the end-crystal entity renderer, apply these render transforms only:
  - scale the model
  - multiply the spin angle by `spin`
  - multiply the bob offset by `bounce`
  - tint the core and the frame with `coreColor` and `frameColor`
  - skip the bottom plate when `hidePlate` is on
- The entity's hitbox and position are never changed.
- If the 1.21.11 render-state split makes it necessary, hook the render-state update for the age-based values.

- [ ] **Step 1:** Implement.
- [ ] **Step 2:** Run `./gradlew build`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 3:** Write the in-game checklist. It must confirm that hitting a scaled crystal still works exactly like vanilla.
- [ ] **Step 4:** Commit `feat: crystal look module`.

---

### Task 7: Merge and verify (Opus)

- [ ] **Step 1:** Merge the branches into `feature/visuals-round2` one at a time, in the order 0 → 5, 3, 2, 6, 4, 1 (the riskiest last). Resolve conflicts in `kcvisuals.mixins.json` by keeping all entries.
- [ ] **Step 2:** After each merge, run `./gradlew build`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 3:** Run every agent's in-game checklist with `./gradlew runClient`, and take screenshots to `run/screenshots/kcv_r2_*.png`.
- [ ] **Step 4:** Commit any fixes, then report to the user.
