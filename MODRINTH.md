# KC Visuals

**Summary (für das Feld "Summary", max. 256 Zeichen):**
Client-side Fabric mod that composes your own resource pack from PvP packs, category by category, plus visual modules and a movable HUD.

---

## Beschreibung (in Modrinth einfügen)

# KC Visuals

Build your own PvP resource pack out of many: pick **one pack per category** (swords from pack A, totem from pack B, end crystal from pack C) and KC Visuals merges them into a single pack. On top of that you get a set of cosmetic visual modules and a freely movable HUD.

Purely client-side. Fabric, Minecraft 1.21.11.

## Features

### Pack composer
- Mix up to 82 resource packs, one pack per category (or Vanilla)
- Live previews, including 3D model previews
- Profiles: create, duplicate, rename and switch setups; the active profile is applied on startup
- Share profiles via clipboard export/import

### Visual modules
- Jump circles: glowing rings on jump and landing
- Chinese hat, death marker, hit colour, damage numbers, hit particles
- Hit sounds, kill effect (lightning or burst) and totem pop effects with a pop counter
- Hitbox style (colour and line width of F3+B)
- Custom hand: position, size, rotation and swing speed
- Custom sky: sky colours, stars, fog off (overworld only) and fixed time
- Fullbright, crosshair styles, aspect ratio
- Render tweaks: fire, totem, pumpkin, damage shake and explosion particles

### HUD
- Watermark (name, FPS, ping, server)
- Status effects with icon and time left
- Keystrokes with CPS
- Armor and totem counter
- Coordinates and facing direction
- Combo counter
- Drag-and-drop HUD editor

## Usage

Open the menu with `/kcv` or via Mod Menu. Tabs: **Packs**, **Visuals**, **HUD**, **Profiles**.

Put your resource pack zips (or folders) into `.minecraft/kcvisuals/packs`, then click "Reload packs" in the menu.

## Requirements

- Fabric Loader 0.20.1+
- [Fabric API](https://modrinth.com/mod/fabric-api)
- Minecraft 1.21.11, Java 21
- [Mod Menu](https://modrinth.com/mod/modmenu) (optional)

## Notes

- Everything is cosmetic and client-side. It changes nothing on the server. Check the rules of your server before using modules like Fullbright.
- **No resource packs are included.** Packs belong to their authors; you bring your own.

---

## Deutsch

KC Visuals setzt aus vielen PvP-Resource-Packs dein eigenes Pack zusammen: pro Kategorie ein Pack deiner Wahl (Schwerter von Pack A, Totem von Pack B, Endkristall von Pack C). Dazu kommen optische Module (Sprungkreise, Schadenszahlen, eigener Himmel, eigene Hand, Fadenkreuz u. v. m.) und ein verschiebbares HUD. Rein clientseitig. Menü mit `/kcv` oder über Mod Menu. Es sind keine Packs enthalten, eigene Pack-Zips kommen nach `.minecraft/kcvisuals/packs`.
