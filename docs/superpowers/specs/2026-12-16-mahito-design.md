# Project 14: Mahito — Idle Transfiguration (design)

## Why
The owner and their brother brainstormed new techniques for their homelab server; Mahito was the one the owner found most interesting. The fantasy: touch things to reshape their souls, carry mobs around as heads, and throw them back out as a disposable army. Canon match: Mahito reshapes people by touch, shrinks them, keeps them on him and throws them out to grow back and fight. His domain reshapes the soul of anyone inside.

## Goals
- A new technique, **Idle Transfiguration**, with three abilities and a domain. The abilities:
  - **Soul Grab:** touch a mob to get its head.
  - **Release:** turn a head back into a mob that fights for you.
  - **Reshape:** turn a harmless animal into a fighter.
- Players are never turned into heads. Outside the domain, a touch twists a player's limb. Inside the domain, it's soul damage.
- Allies are temporary and few, so fights with the brother stay fair.

## Non-goals
- No new mob models and no curses as mobs.
- No body animations, hand signs or poses.
- No soul-protection counter yet; a possible later Yuji tie-in.
- No permanent army.

## Anti-goals
- Allies that turn on Mahito.
- Allies that survive a restart.
- Heads that duplicate mobs, e.g. by placing and breaking the block.
- Soul damage outside the domain.

## Decided by the owner
- Touching a mob turns it into its **head**. Use a real head mod for heads of all mobs.
- A second ability turns a head (carried or placed) back into that mob, fighting for Mahito.
- **Reshape is its own ability**: a pig becomes a piglin, and so on.
- **Players:** a touch outside the domain **twists a limb**. **Soul damage is domain-only.**
- Allies are **temporary**.

## Approaches
- **Picked: a new data-driven technique** (like the others). Heads come from **All the Heads** (Modrinth, MPL-2.0, Fabric 1.21.1), bundled jar-in-jar. Ally behaviour is added to vanilla mobs when they're released or reshaped.
- Rejected: our own head item that remembers the mob. It's not needed now that a head mod covers all mobs.
- Rejected: a companion/minion library. Heavier, and it adds nothing over vanilla goals.
- Fallback if All the Heads misses mobs or won't load: the "Mob Heads" mod (MIT). Mobs with no head in either mod can't be grabbed (actionbar says so).

## The kit (my calls, marked; numbers in data JSON so they can be tuned)

### Soul Grab (touch)
- Range 3 blocks, the mob under the crosshair.
- On a mob: it must have max health ≤ 40 (20 hearts), and not be a boss (Wither, Ender Dragon, Warden, Elder Guardian). It vanishes in soul particles and its **All the Heads head** goes to your inventory, or drops at your feet if the inventory is full. *(my call)*
- On a player: **Twisted** for 4 s, which is Slowness II plus Weakness I, with a bone-crack sound. *(my call)*
- About 40 SE, 3 s cooldown. *(my call)*

### Release
- Uses the head you're looking at within 5 blocks (placed) if there is one, otherwise the head in your main hand.
- The head is used up and the mob grows out of it as your ally.
- About 30 SE, 1 s cooldown. *(my call)*

### Reshape (touch)
- Range 3 blocks. It turns a harmless animal into a fighter on the spot, as your ally. *(my call)*

  | Animal | Becomes |
  |---|---|
  | pig | piglin brute |
  | cow | ravager (baby-sized look not needed; a normal ravager with reduced health) |
  | sheep | vindicator |
  | chicken | vex |
  | villager | pillager |

- Anything else gets the actionbar message "Can't reshape that".
- About 50 SE, 5 s cooldown. *(my call)*

### Allies (from Release or Reshape)
- **Temporary (owner):**
  - each one lasts **60 s**, then crumbles into soul particles;
  - **at most 3** at once, so a 4th makes the oldest crumble. *(numbers: my call)*
- **Targets:** whatever Mahito last hit, or whatever last hit Mahito. They never target Mahito or his other allies. They follow Mahito when more than 10 blocks away.
- No drops or XP when they die.
- Removed when Mahito dies or logs out, and never saved: any found on load are removed.

### Domain: Self-Embodiment of Perfection
- Same frame as the other domains: 100% SE, radius 18, 30 s, wall 200.
- **Sure-hit = soul damage** to everyone trapped. Mahito's own allies are spared.
  - 1 heart per second, ignoring armour;
  - −1 max heart every 2 s, down to a floor of 3 max hearts;
  - the lost max health returns 60 s after leaving. *(numbers: my call)*
- **Look:** dark interior with many pale hands reaching from the walls (new style in the dome shader). Outside: a dark grey ball. *(my call)*

## In-game text
- Every ability is explained in-game with `{placeholders}` filled from data, in plain language like the others.
- Gojo stays unnamed; Mahito's name is fine in descriptions.

## Left to the builder
- Exact reshape mobs and their health.
- Particles and sounds.
- The hand pattern in the shader.
- How ally goals are attached (goal selector on release).
- Pure rules go in small testable classes:
  - grab eligibility;
  - the reshape table;
  - the ally cap and expiry;
  - the soul-damage max-health floor.
- Check All the Heads' mob coverage before building on it, and record it in THIRD_PARTY_NOTICES.md.
