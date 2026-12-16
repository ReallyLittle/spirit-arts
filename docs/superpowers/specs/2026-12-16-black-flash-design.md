# Black Flash rework: design

Project 11, branch `project-11-black-flash` (on `project-10-talisman-ui`).

## Why
The owner's words: the Critical Soul Strike "feels inconsistent, and it doesn't really feel like a big moment or even coherent on what it does. Earlier I had to ask what in the zone is."
Today it works like this:
- Trigger: a 3-tick window after the swing recharges, or a 1% random chance.
- Effect: damage max(2.5×, dmg^1.6) and 20% SE back.
- In the Zone: 60 s of faster SE.

## Approaches
- A. Pure timing: a visible cue and a wider window, no luck. Consistent, but it drops the zone.
- **B. Timing plus a canon zone (chosen).** Same as A, and In the Zone means one thing: the next Black Flash is easier. In the show, a Black Flash puts you in the zone and chains follow (Yuji lands 4 in a row).

## Rules
- **Name:** Black Flash everywhere in game text, which replaces "Critical Soul Strike". The code is renamed to `BlackFlash` and the config key to `black_flash`.
- **Trigger:** a hit with a full charge that lands within the window after the swing recharges. **The random chance is removed.**
- **Window:**
  - 5 ticks (0.25 s) normally;
  - +2 ticks for each Black Flash in the current chain;
  - the extra stops growing at a chain of 4 (13 ticks).
- **Effect** (unchanged numbers): damage max(2.5×, dmg^1.6), and 20% of max SE back.
- **In the Zone** (canon meaning):
  - Each Black Flash starts or extends the zone, which lasts **10 s**, and raises the chain by 1.
  - When the zone runs out, the chain is back to 0.
  - It no longer speeds up SE; the zone only widens the window.
  - It's shown as a status effect whose level is the chain, so the client knows it without new syncing.
- **Cue:**
  - The crosshair sparks black and red for as long as the window is open.
  - While you're in the zone, the crosshair keeps a faint black-red glow and shows "×N" for the chain.
  - It's drawn client-side from the vanilla attack cooldown and the zone level.

## The big moment (on a Black Flash)
- **Hit-pause:** about 0.1 s in which the target freezes in place (knockback comes after), plus a short camera shake for the attacker.
- **Screen flash:** a black-red vignette for the attacker, about 0.3 s.
- **Space warp:** a brief ripple at the hit point, drawn with Veil. Everyone nearby sees it.
- **Effects:** the existing black-and-red lightning, made larger, plus a heavier sound. The chain count raises the pitch slightly with each hit.

## Text and goals
- The hint becomes "Black Flash!", which tells you that the next one is easier while you're in the zone.
- The "Critical" goal is renamed "Black Flash". A new goal, **"Four in a Row"**, is for a chain of 4.
- The Basics entries are rewritten in one line each:
  - Black Flash: "Hit just as your swing recharges."
  - In the Zone: "Your next Black Flash is easier."

## Rules for the builder
- Pure timing and chain rules go in a testable `BlackFlashRules`: the window for a chain, the cap, and zone extension.
- Lag: the window is checked on the server, so on a laggy server the cue and the hit can disagree by your ping. The wider 5-tick base window is meant to absorb that. Note it for the multiplayer test.
- The planned dome unlock ("a Soul Strike near death") becomes "a Black Flash near death".

## Not doing
- No random chance and no SE regen in the zone.
- No body animation.
- No text popup saying "BLACK FLASH" on screen. The flash and warp carry the moment, as in the show.

Left to the builder: the exact vignette colour, how strong the shake and ripple are, and the sound mix.

---

# Revision 2 (after the first playtest, 2026-12-16)

The owner's verdict: "pretty impressed… with the black flash itself, just not the experience of doing it". The impact frames are kept. Two complaints:
- "The timing indicator feels really bad."
- "There should be some kind of barrier of entry before you can just do a really strong attack for little to no cost."

The owner picked **A: build-up in the fight** over spending SE (B) or a one-time unlock (C).

## Focus (the barrier)
- A hidden focus, from 0 to 2 (first 4; the owner found 4 "takes way too long"). Each **fully charged** melee hit on a living enemy adds 1. Weaker hits add nothing.
- It drains to 0 after **5 s** with no clean hit.
- At 2 you're **primed**:
  - black-red sparks crackle on your fist, which everyone can see, with a faint crackle sound;
  - priming lasts **8 s** with no swing before it fades.
- Only a primed hit can be a Black Flash:
  - inside the window, it's a Black Flash;
  - outside the window, it fizzles: a small puff and a sound, and focus goes back to 0.

## In the Zone (chaining)
- After a Black Flash you **stay primed** for the zone (10 s, reset by each one).
- Each one in a row widens the window, by the same rules as before.
- A mistimed hit while in the zone ends both the zone and the chain.

## Timing cue (replaces the crosshair sparks and the zone corners)
- This uses vanilla's attack indicator (the crosshair mode, or the hotbar mode if the player chose it).
- While primed, a small **black-and-red line** sits at the bar's right end, marking "click here".
- When the bar fills, the line **lights up red** for the whole window. Vanilla hides a full bar, so the full bar is drawn by us until the window closes.
- When you're not primed, nothing extra is drawn.
- The small ×N counter by the crosshair stays while In the Zone.

## Unchanged
Damage, 20% SE back, all impact effects, hit-pause, shake, sounds, and the Four in a Row goal. The hint text becomes "Your fist crackles: hit right as your swing recharges."
