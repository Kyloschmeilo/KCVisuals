# KC Visuals – Neue Features (Runde 2) – Design

Stand: 2026-12-03 · Minecraft 1.21.11 · Fabric · baut auf `docs/2026-11-15-kc-visuals-design.md` auf

## Warum

Der Nutzer will KC Visuals um sechs weitere, rein optische Features erweitern. Roter Faden
aus dem Gespräch: **flüssige Animationen statt harter Sprünge** (Outline gleitet, Hotbar
gleitet) und mehr Kontrolle über die Crystal-PvP-Optik.

## Ziele (vom Nutzer gewählt)

1. **Enchant Glint** – neues Modul; Glint-Texturen aus den Packs werden *hier* gewählt.
2. **Block Outline** – Farbe/Dicke/Füllung plus animierter Modus (gleitet und passt die
   Größe mit kurzer Verzögerung an, statt zu springen).
3. **Smooth Hotbar** – Auswahlrahmen gleitet zum neuen Slot.
4. **Old Animations** – Schwert-/Item-Animationen wie in 1.7/1.8.
5. **Attack Cooldown** – neu gestylte Angriffs-Abklingzeit-Anzeige am Fadenkreuz.
6. **Crystal Look** – Größe, Drehung, Hüpfen und Farbe der End-Kristalle.

## Nicht-Ziele / Anti-Ziele

- Weiterhin **nur Optik, nur Client**: nichts darf Treffer, Reichweite, Timing oder Infos über
  andere Spieler verändern, die man ohne Mod nicht hätte (kein Bann-Risiko). Insbesondere
  zeigt Attack Cooldown nur die eigene, vanilla-sichtbare Abklingzeit.
- Kein Freelook (auf manchen Servern verboten).
- Trajectories und Target-HUD bleiben entfernt.
- Bestehende Module (Crosshair, Custom Hand) dürfen in ihrem Verhalten nicht kaputtgehen.

## Rahmen

- Gleicher Stack wie bisher (MC 1.21.11, Yarn 1.21.11+build.6, Fabric API 0.141.6, Java 21).
- Jedes Feature ist ein eigenes `Module` mit Settings (Bool/Number/Color/Mode), erscheint im
  Visuals-Tab, wird über `KCConfig` gespeichert wie die anderen.
- Default aller neuen Module: **aus**.

## Ansatz der Umsetzung (gewählt: A)

| | A) Gerüst, dann 6 Agents (**gewählt**) | B) 6 Agents sofort | C) 3 Agents nach Bereich |
|---|---|---|---|
| Ablauf | Opus legt Modul-Klassen, Registrierung und Mixin-Einträge an; danach baut je ein Sonnet-Agent ein Feature in eigenem Git-Worktree | je Feature ein Agent ohne Vorbereitung | Hand / HUD / Welt |
| Konflikte | praktisch keine | 6× gleiche Dateien händisch mergen | keine |
| Tempo | maximal parallel nach kurzem Vorlauf | schnellster Start | langsamer |

Gewählt vom Nutzer: **A**. Sonnet-Agents sollen Opus als Advisor nutzen; falls das Advisor-Tool
in Subagents fehlt, prüft Opus (Hauptsession) jedes Ergebnis vor dem Merge. In-Game-Tests
macht Opus nacheinander (nicht 6 Clients parallel).

**Konfliktregeln für die Agents:**
- Jedes Feature bekommt **eigene Mixin-Klassen**. Keine bestehende Mixin-Datei wird geändert
  (`InGameHudCrosshairMixin`, `HeldItemRendererMixin`, `LivingEntitySwingMixin` bleiben, wie sie sind).
- `KCVisuals.java`, `kcvisuals.mixins.json` und `categories.json` ändert nur das Gerüst.
- Jeder Agent berührt nur seine Modul-Klasse, seine Mixins, ggf. eigene Helfer unter
  `render/<feature>/` und eigene Tests.

## Die Features im Detail

Alles mit „Default" ist Claudes Vorschlag (zur Prüfung), nicht vom Nutzer festgelegt.

### 1. Enchant Glint (`enchant_glint`)

- **Textur-Auswahl**: Mode/Liste „Vanilla" + jedes Pack, das Glint-Texturen enthält
  (`textures/misc/enchanted_glint_item.png`, `enchanted_glint_armor.png`, plus `.mcmeta`).
  Die Glint-Pfade werden **aus der Pack-Kategorie „Other Armor & Glint" entfernt**
  (Kategorie heißt danach „Other Armor") und als versteckte Kategorie `glint` geführt, die
  nicht im Packs-Tab erscheint, sondern vom Glint-Modul befüllt wird. Mechanik bleibt Weg A:
  die gewählten Dateien landen im generierten Pack.
- **Farbe** (Default: Vanilla-Lila, Alpha 100 %): Die gewählte Glint-Textur wird beim
  Pack-Bau eingefärbt und ins generierte Pack geschrieben. Folge: Farbwechsel braucht ein
  Neuladen der Ressourcen (kurzer Ladebalken); der Button „Anwenden" im Modul löst das aus.
- **Geschwindigkeit** (Default 1.0, 0–3) und **Stärke** (Default 1.0, 0–1): live, ohne Neuladen.
- Getrennt für Items und Rüstung? Default: eine Einstellung für beides; Builder darf trennen,
  wenn es billig ist.
- *Claudes Entscheidung nach Builder-Check:*
  - Die Pack-Wahl ist ein normaler `Selection`-Eintrag der versteckten Kategorie `glint`.
    Sie wandert also mit Profilen mit. Der Packs-Tab blendet versteckte Kategorien nur aus.
  - Modul aus = Glint komplett vanilla. Die Kategorie `glint` wird dann beim Pack-Bau
    übersprungen, die gespeicherte Wahl bleibt erhalten.
  - Migration: Hat ein Profil ein Pack für `armor_layers`, aber keine `glint`-Wahl, wird dieses
    Pack beim Laden als `glint`-Wahl übernommen. So verliert niemand still seinen Glint.
  - Einfärben: Bei „Vanilla" wird die Vanilla-Glint-Textur aus dem Spiel gelesen, eingefärbt und
    ins generierte Pack geschrieben. Bei animierten Texturen wird jedes Frame eingefärbt, die
    `.mcmeta` wird unverändert mitkopiert.
  - Es gibt keinen eigenen Alpha-Regler. Die Farbe ist RGB, die Deckkraft steuert der Regler
    „Stärke" (live).
  - „Anwenden" nutzt den bestehenden `ApplyQueue`/`PackApplier`-Ablauf.

### 2. Block Outline (`block_outline`)

- Farbe + Alpha (Default Weiß 80 %), Linienstärke (Default 2), Füllung an/aus mit eigener
  Farbe (Default aus, 15 % Alpha).
- **Animiert** (Default an, wenn Modul an): Die angezeigte Box (min/max-Ecken der Outline-Form)
  läuft dem Ziel per exponentieller Glättung hinterher. Setting „Glide time" Default 80 ms
  (0 = sofort, wie vanilla). Wechsel auf einen anders geformten Block (Stufe, Zaun, Glas)
  lässt die Box weich wachsen/schrumpfen.
- Schaut man auf keinen Block mehr: Box blendet über die Glide-Zeit aus. Beim Wiederfinden
  eines Blocks nach Pause > 300 ms erscheint sie direkt am Ziel (kein Flug quer durch den Raum).
- Mehrteilige Formen (z. B. Zaun mit Verbindungen): animiert wird die Bounding-Box der Form;
  im Ruhezustand wird die echte Form gezeichnet. Builder entscheidet, ob sich das gut anfühlt.
- *Claudes Entscheidung nach Builder-Check:*
  - Gilt nur für Block-Ziele. Entity-Ziele bleiben unverändert.
  - Die Vanilla-Outline wird ersetzt: abbrechen und selbst zeichnen. Ist das Modul an, gewinnt
    es auch über die Vanilla-Option „High Contrast Outline".
  - Füllung und Linien nutzen den Tiefentest wie die Vanilla-Outline, sind also nicht durch
    Blöcke sichtbar.
  - Glide-Default 80 ms, gleich wie Smooth Hotbar.

### 3. Smooth Hotbar (`smooth_hotbar`)

- Der Auswahlrahmen der Hotbar gleitet zum neuen Slot (Setting „Speed", Default 80 ms).
- Mausrad über den Rand (Slot 9 → 1): Rahmen springt direkt, gleitet nicht quer über die Leiste.
- Nur Optik: die echte Slot-Auswahl wechselt sofort wie vanilla.

### 4. Old Animations (`old_animations`)

Einzelne Toggles, Default alle an, wenn Modul an:
- **Kein Absenken nach Schlag/Wechsel**: Das Item sinkt nach einem Schlag (Attack-Cooldown)
  nicht mehr ab; Equip-Progress optisch immer voll.
- **1.7-Haltung**: Schwert-/Item-Position und -Winkel in der Hand wie in 1.7/1.8.
- **Block-Hit-Optik**: Hält man Rechtsklick mit Schwert (und Schild/Item in der Offhand), wird
  die alte Block-Pose des Schwerts gezeigt; Schlagen während dieser Pose zeigt den
  Block-Hit-Schwung. Rein optisch: welches Item tatsächlich benutzt wird, ändert sich nicht.
- *Vom Nutzer entschieden:* Die Block-Pose erscheint **nur**, wenn wirklich ein Schild in der
  Offhand hochgehalten wird (`isUsingItem` mit Schild). In dieser Zeit wird der hochgehaltene
  Schild in First Person optisch ausgeblendet. Mit leerer Offhand passiert bei Rechtsklick nichts.
- Zusammenspiel mit Custom Hand: Old Animations setzt die Basis-Pose, Custom Hand verschiebt/
  skaliert danach obendrauf. Beides gleichzeitig an muss funktionieren.

### 5. Attack Cooldown (`attack_cooldown`)

- Ersetzt den Vanilla-Angriffsindikator am Fadenkreuz (und blendet ihn aus, solange das Modul
  an ist), unabhängig von der Vanilla-Option.
- Stil (Mode): **Ring** um das Fadenkreuz (Default) oder **Balken** darunter.
- Füllt sich flüssig (pro Frame interpoliert, nicht pro Tick), Farbe läuft von Farbe A
  (Default Rot) zu Farbe B (Default Grün); Größe/Dicke einstellbar.
- „Bei voll ausblenden" (Default an, kurzes Ausfaden).
- Funktioniert mit Vanilla-Fadenkreuz und dem Crosshair-Modul.
- *Claudes Entscheidung nach Builder-Check:*
  - Der Ring sitzt in der Bildschirmmitte. Beide Fadenkreuze sind dort zentriert, das
    Crosshair-Modul hat keinen Versatz.
  - Der Ring-Radius ist ein eigenes Setting.
  - Ist das Modul an, werden beide Vanilla-Indikatoren ausgeblendet: der am Fadenkreuz und der
    an der Hotbar.

### 6. Crystal Look (`crystal_look`)

- Gilt für End-Kristalle in der Welt (Entity-Renderer), nur clientseitig gezeichnet:
  - **Größe** (Default 1.0, 0.3–1.5)
  - **Drehgeschwindigkeit** (Default 1.0, 0–3)
  - **Hüpfhöhe** (Default 1.0, 0–2; 0 = schwebt still)
  - **Farbe** (Tint) für den inneren Kern und den Rahmen getrennt, Default Weiß = unverändert
  - **Bodenplatte aus** (Default aus)
- Hitbox und Position des Kristalls ändern sich nicht (Treffen bleibt vanilla).

## Gerüst (macht Opus vor den Agents)

- 6 Modul-Klassen mit allen Settings oben, `instance()`/`active()` wie bei den bestehenden.
- Registrierung in `KCVisuals.java` nach `RenderTweaks` in dieser Reihenfolge: Enchant Glint,
  Block Outline, Smooth Hotbar, Old Animations, Attack Cooldown, Crystal Look.
- Leere Mixin-Klassen je Feature, in `kcvisuals.mixins.json` eingetragen.
- `categories.json`: Glint-Pfade raus aus `armor_layers`, neue versteckte Kategorie `glint`.
- Vorher: aktuellen, noch nicht committeten Stand committen (sonst sehen die Worktrees ihn nicht).

## Vom Nutzer entschieden

- Diese sechs Features; Glint-Texturen aus den Packs ins Glint-Modul verschieben.
- Outline mit Gleit-/Größen-Animation.
- Umsetzung A mit Sonnet-Agents und Opus als Advisor.

## Von Claude entschieden – zur Prüfung

- Alle Default-Werte oben.
- Glint-Farbe über eingefärbte Textur im generierten Pack (braucht Neuladen), Tempo/Stärke live.
- Attack Cooldown: Ring als Default, blendet bei voll aus.
- Old Animations: drei Einzel-Toggles.
- Crystal Look ändert nie Hitbox oder Position.

## Spielraum für den Builder

- Konkrete Mixin-Ziele und Injektionspunkte in 1.21.11.
- Ob Glint für Items und Rüstung getrennt einstellbar wird.
- Genaue 1.7-Werte für Haltung und Block-Pose (an Referenzen alter Clients orientieren).
- Wie die Outline bei mehrteiligen Formen animiert wird, solange es flüssig wirkt.
- Eine zweite Mixin-Klasse auf derselben Methode wie ein bestehender Mixin ist erlaubt. Die
  Reihenfolge wird über die Mixin-Priorität geregelt.
- Jeder Agent liefert eine kurze In-Game-Checkliste für sein Feature. Opus spielt sie durch.
- Sodium und Iris werden nicht vorausgesetzt. Es muss nur ohne sie funktionieren.
- Tests: reine Mathe (Glättung, Hotbar-Interpolation, Ring-Geometrie, Farbverlauf) als Unit-Tests.
