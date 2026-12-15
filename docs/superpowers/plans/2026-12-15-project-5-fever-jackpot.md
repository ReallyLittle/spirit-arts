# Project 5 — Fever Jackpot (Hakari) Implementation Plan

**Goal:** a second technique, Fever Jackpot, whose dome is a 1:1 take on Hakari's Idle Death Gamble.
**Spec:** `docs/superpowers/specs/2026-12-14-spirit-arts-revamp-design.md` §8b, plus `reports/Jujutsu Kaisen domain mechanics.md` ("Hakari's Idle Death Gamble").
**Builds on:** Project 2 domes (branch `project-2-domes`). Branch `project-5-fever-jackpot`.
**Reuse:** reel animation adapted from Casino Rocket (MIT, AndresPR, github.com/AndresPR512/Casino-Rocket-1.21.1,
`SlotMachineScreen` reel strip: fixed scroll speed, staggered stop timers, snap to target) — credited in THIRD_PARTY_NOTICES.md.
Veil (already bundled) draws the arcade interior.

## Decisions (show first, owner's brief where the show is silent)
- Technique **Fever Jackpot**: abilities **Shutter Strike** (doors slam one target: damage + root) and **Pachinko Ricochet**
  (ball chains up to 3 enemies; each hit = 1 Fever stack, max 5, +3% jackpot chance each, cleared when your dome ends).
- **Temporal Rewind dropped** — not in Hakari's kit; its show equivalent, the Consecutive Effect, undoes damage in the dome.
- Dome **Idle Death Gamble**: radius 18, 30 s, 80% SE, like Sensory Void. Every 4 s the machine spins; using Shutter Strike
  or Pachinko Ricochet inside your dome forces a bonus spin (at most every 2 s).
- Each spin rolls an **effect** (Reserve Balls 45 / Shutter Doors 40 / Consecutive 15) and a **colour** (green 50 /
  red 30 / gold 17 / rainbow 3). Reserve Balls hit every trapped enemy; Shutter Doors slam the nearest; Consecutive heals
  back the damage you took since the last spin.
- **Jackpot chance** per spin = 15% + 5% per earlier spin + colour (green 0, red +5%, gold +15%) + 3% per Fever stack
  (+10% after an odd jackpot). Rainbow, four Consecutive effects in a row, or the 6th spin = guaranteed.
- Two matching digits = **reach**: shows a Riichi scenario (Transit Card / Seat Struggle / Potty Emergency / Friday Night
  Final Train — higher tiers when it hits).
- The **sure-hit forces the rules into minds**: everyone trapped sees the reels on their HUD. It does no damage by itself.
- **Jackpot:** dome vanishes, no Burnout. **Jackpot** effect for 4:11 (251 s, the show's song length): SE locked full,
  heals 2 hearts/s, clears bad effects, +20% speed, +30% attack speed, and only a single hit of at least your max health
  can kill you. A jackpot loop plays for its whole length (placeholder vanilla track; the real song can't be shipped).
  Odd jackpot → next dome +10% chance; even → next dome spins every 2 s.
- No jackpot by the time the dome ends → normal Burnout.

## Tasks (TDD on every pure rule)
1. Pure rules: `dome/gamble/GambleMachine` (spin roll from injected random), `GambleOdds`, `ReelAnimation` (adapted),
   `FeverRules` (lethal check, odd/even). Tests first.
2. Dome type `spiritarts:idle_death_gamble` (+ params, `CloseReason.JACKPOT`, spin loop, effects, bonus spins),
   `GambleSpinPayload` S2C to everyone trapped + caster.
3. Abilities `jackpot/shutter_strike`, `jackpot/pachinko_ricochet`, technique + dome JSON, Fever stacks.
4. Jackpot effect, Fever tick (SE lock, heal, cure), death guard, client jackpot music loop + countdown.
5. Client: reels HUD, arcade interior in the dome shader (style channel), icons via ArtGenerator, lang text.
6. Build, boot, one whole-branch review, fixes.
