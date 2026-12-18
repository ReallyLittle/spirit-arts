<p align="center">
  <img src="docs/images/banner.png" alt="Spirit Arts" width="100%">
</p>

<p align="center">
  <img alt="Minecraft 1.21.1" src="https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=for-the-badge">
  <img alt="Fabric Loader 0.19.4+" src="https://img.shields.io/badge/Fabric%20Loader-0.19.4%2B-DBD0B4?style=for-the-badge">
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-E76F00?style=for-the-badge">
  <a href="https://github.com/ReallyLittle/spirit-arts/actions/workflows/build.yml"><img alt="Build" src="https://img.shields.io/github/actions/workflow/status/ReallyLittle/spirit-arts/build.yml?branch=main&style=for-the-badge"></a>
  <a href="https://github.com/ReallyLittle/spirit-arts/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/ReallyLittle/spirit-arts?style=for-the-badge&color=8A4FFF"></a>
  <img alt="License: All Rights Reserved" src="https://img.shields.io/badge/license-All%20Rights%20Reserved-555555?style=for-the-badge">
</p>

**Spirit Arts** is a Fabric mod that brings *Jujutsu Kaisen*-style combat to Minecraft: spirit energy, innate cursed techniques, Domain Expansions, Black Flash and Simple Domain. Every technique is built to play like the show, with vanilla-styled UI and plain-language, in-game explanations of every ability.

> **Fan project.** Spirit Arts is an unofficial fan mod. It is not affiliated with or endorsed by Gege Akutami, Shueisha, MAPPA or Mojang Studios. *Jujutsu Kaisen* and its characters belong to their respective owners.

---

## Contents
- [Features](#features)
- [Techniques](#techniques)
- [Items](#items)
- [Controls](#controls)
- [Installation](#installation)
- [Building from source](#building-from-source)
- [Project layout](#project-layout)
- [Contributing](#contributing)
- [Credits](#credits)

## Features

| | |
|---|---|
| **Spirit Energy** | A personal energy bar (shown as pips on the HUD) that every ability draws from, regenerating over time. |
| **The Roll** | On first join you browse every character, then press **Roll**. Rare characters (Spatial Manipulation, Idle Transfiguration, Vessel) come up less often, and on a server nobody shares a character. |
| **Domain Expansions** | Real barrier domes that trap everyone inside with a sure-hit effect. Domains clash by refinement, and casting one leaves you burnt out. |
| **Black Flash** | Time a fully charged punch perfectly to land a Black Flash: distorted impact frames, a camera shake, and a chain that widens the timing window. |
| **Simple Domain & Reinforcement** | Hold back an enemy's sure-hit with Simple Domain, or channel energy into your fists. |
| **Learn by playing** | First-time hints, goal advancements and an in-game technique screen explain every system as you meet it. |
| **Data-driven** | Every number (costs, cooldowns, damage, ranges) lives in JSON under `data/spiritarts/spiritarts/`, so balance can be tuned without code. |

## Techniques

<p align="center"><img src="docs/images/techniques.png" alt="Techniques" width="100%"></p>

### Spatial Manipulation
Overwhelming, but paid for in **Strain**: push it too far and you're Strained, with no Infinity and no technique.
- **Infinity** (passive): projectiles slow and hang frozen in mid-air; bodies can't reach you.
- **Blue**: a crushing gravity orb. Sneak to dash yourself toward your aim.
- **Red**: a repelling burst that also flings every frozen projectile back at its owner.
- **Hollow Purple**: the strongest, rarest move. Blue and Red spiral together and collide, then a glowing sphere erases everything in a straight line. Costs 90 % of your energy bar.
- **Sensory Void** (domain): everyone inside is frozen by infinite information.
- **Six Eyes**: until you craft and wear a **Blindfold**, the Six Eyes overwhelm you with static, glowing outlines and ringing.

### Fever Jackpot
A gambler who is only overpowered while his luck holds.
- **Shutter Strike**: two trains rush in from both sides and slam shut on an enemy.
- **Express Line**: ride a train in, clipping everyone in the way, then snap back out. Luck can skip the cooldown.
- **Idle Death Gamble** (domain): an all-or-nothing standoff. Win the jackpot and you're nearly unstoppable; go bust and you're wide open.

### Straw Doll
- **Hammer and nails**: fling nails and drive them home.
- **Resonance**: hurt an enemy through a straw doll and their own blood.

### Mahoraga's Wheel
- Turn the wheel to **adapt** to whatever hurts you: fire, explosions, a mob's attacks, even Infinity. Press **K** for the adaptation list.

### Idle Transfiguration
Scary on purpose.
- **Soul Grab**: touch a mob to turn it into its head; use the head to grow it back as an ally. Touching a badly hurt player kills them outright.
- **Reshape**: twist an animal into a fighter. Villagers become grey, stretched **Transfigured Humans**.
- **Self-Transfiguration**: grow huge and strong, or small and fast.
- **Self-Embodiment of Perfection** (domain): a cage of reaching hands that wounds souls.
- Villagers panic and flee from you.

### Vessel *(in progress)*
Start as **Yuji Itadori**, a fighter with no technique, and grow into **Sukuna** by eating his twenty **Cursed Fingers**.
- **Divergent Fist**, a stronger body and a Black Flash window twice as wide.
- Fingers unlock **Dismantle** (1), **Healing** (4), **Cleave** (8, sneak + Dismantle), **Flame Arrow** (12), **Malevolent Shrine** (16) and, at 20, a **Sukuna takeover**.
- Fingers are very rare and never craftable: **Finger Bearers** lurking in big structures (Ancient Cities, Strongholds, Mansions, Fortresses, Bastions, End Cities, Trial Chambers), first boss kills and the best chests, never more than 20 in a world. Press **K** to see your fingers and sense the nearest one.

## Items

<p align="center"><img src="docs/images/items.png" alt="Items" width="100%"></p>

| Item | Use |
|---|---|
| Cursed Finger | One of Sukuna's twenty fingers. Only a Vessel can eat one. 3D model. |
| Blindfold | Calms the Six Eyes. Crafted from 3 string; worn on the head. |
| Straw Doll, Nail, Blood Nail | Tools of the Straw Doll technique. |
| Wheel Seal | Mahoraga's Wheel. |

## Controls

All keys can be rebound in *Options → Controls*.

| Key | Action |
|---|---|
| `V` | Use the selected ability |
| `R` | Switch ability |
| `G` | Domain Expansion (ultimate) |
| `C` | Channel Reinforcement (hold) |
| `J` | Technique screen: every ability explained |
| `K` | Technique info: adaptations (Mahoraga's Wheel) or fingers (Vessel) |

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) **0.19.4 or newer** for Minecraft **1.21.1**.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) in your `mods` folder.
3. Put `spirit-arts-<version>.jar` in your `mods` folder.

Everything else ships inside the jar: Veil, Fantasy, Pehkui, All the Heads and their libraries. Install the mod on **both the server and every client**.

### Settings anyone can edit
| File | What it changes |
|---|---|
| `config/spiritarts.json` (server) | `abilities_break_blocks`, awakening XP, domain burnout time |
| `config/spiritarts-roll.json` (server) | Roll odds per tier, which tier each character is in, one player per character on/off. A help note is inside. |
| `Spirit-Arts-Roll-Mascot-Template.zip` (optional, on the Releases page) | A resource pack template for the roll screen's mascot: five labeled picture slots and the speech-bubble lines, with a how-to. Put in your own art; set it as a server resource pack so every player sees it. |
| `config/spiritarts/images/` (each player) | Your own pictures beside the Roll button: `roll_idle.png`, `roll_spin.png`, `roll_win.png`. See the README.txt there. |

An op can free a player's character with `/spirit technique clear <player>`; that player rolls again.

## Building from source

Requires **JDK 21**.

```bash
./gradlew test build          # run the test suite and build the jar
./gradlew runClient           # launch a development client
```

The jar is written to `build/libs/`. On Windows, `tools/make-prism-instance.ps1` copies a fresh build into a Prism Launcher instance.

README art is generated from the mod's own textures: `java tools/art/ReadmeArt.java`.

## Project layout

```
src/main/java/dev/spiritarts/
  ability/      techniques and their abilities (spatial, jackpot, doll, wheel, soul, vessel, ...)
  dome/         Domain Expansions, barriers, clashes, sure-hits
  combat/       Black Flash, Simple Domain, Reinforcement, targeting
  client/       HUD, screens, renderers, shaders, keybinds (client only)
  entity/       orbs, nails, trains, Transfigured Humans, Finger Bearers, ...
  mixin/        the small set of vanilla hooks
src/main/resources/
  data/spiritarts/spiritarts/   techniques, abilities and domes as JSON
  assets/spiritarts/            lang, models, textures, Veil shaders
docs/superpowers/               design specs and implementation plans
```

Pure game rules live in small classes (`*Rules.java`) with JUnit tests under `src/test/`.

## Contributing

Found a bug or have an idea? Open an [issue](https://github.com/ReallyLittle/spirit-arts/issues/new/choose); the forms ask for what's needed. See [CONTRIBUTING.md](CONTRIBUTING.md) for building and code rules, and [CHANGELOG.md](CHANGELOG.md) for what changed in each version.

## Credits

Spirit Arts bundles or adapts these open-source projects; see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for licences.

- [Veil](https://github.com/FoundryMC/Veil) (FoundryMC): rendering and shaders
- [Fantasy](https://github.com/NucleoidMC/fantasy) (NucleoidMC): temporary dimensions
- [Pehkui](https://github.com/Virtuoel/Pehkui) and KanosConfig (Virtuoel): entity scaling
- [All the Heads](https://modrinth.com/mod/all-the-heads), Puzzles Lib and Forge Config API Port (Fuzss): mob heads
- [Casino Rocket](https://github.com/AndresPR512/Casino-Rocket-1.21.1) (AndresPR): slot-reel animation adapted for Idle Death Gamble

## License

All rights reserved. This is a fan project shared for players; third-party components keep their own licences as listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
