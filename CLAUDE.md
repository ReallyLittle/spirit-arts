# Spirit Arts — working notes for Claude

Minecraft 1.21.1 Fabric mod (Yarn mappings, Java 21), a Jujutsu Kaisen fan mod. Rendering via Veil (LGPL, bundled).

## Knowledge vault (read first)
- Everything learned about this project is in the Obsidian vault at `C:\Users\pudon\Documents\Spirit Arts Vault`. Read `Home.md`, then only the notes the task needs, before exploring code.
- When you change something the vault describes, update that note in the same turn.

## Save tokens
- Owner's token budget is tight. Be brief: one line between tool calls, no recaps of what tools already show.
- Read only what you need: grep / `sed -n 'a,bp'` for line ranges, never whole large files or whole diffs.
- Redirect build/test output to a file and grep it: `./gradlew test build > "$TEMP/b.txt" 2>&1; grep -E "error:|FAILED|BUILD" "$TEMP/b.txt"`.
- Test count: `grep -h -o 'tests="[0-9]*"' build/test-results/test/*.xml`.
- Don't read `logs/`, `run/`, `build/`, `.gradle/`, generated PNGs, or `.superpowers/sdd/*/review-*.diff`.
- Batch independent edits into one script; skip ceremony (no per-task reviewers, no prototypes) unless asked.
- One whole-branch review at the end is enough.

## Reuse before building
- Before writing a big system, search for an open-source (MIT/Apache/LGPL) mod or library that already does it and build on it. Check the license file; record third-party code in THIRD_PARTY_NOTICES.md.

## Layout
- Code: `src/main/java/dev/spiritarts/` — `dome/` (domains), `combat/`, `ability/`, `client/` (client-only), `mixin/`, `registry/`.
- Data: `src/main/resources/data/spiritarts/spiritarts/{ability,technique,dome}/*.json` + `basics.json`.
- Text: `assets/spiritarts/lang/en_us.json`; every ability is explained in-game with `{placeholders}` filled from data.
- Veil shaders/render types: `assets/spiritarts/pinwheel/`.
- Plans/specs: `docs/superpowers/`. Design spec section 6 = domes; Project 5 = Fever Jackpot (Hakari domain, 1:1 with the show).

## Rules
- Tests: `./gradlew test build` must pass. Pure rules go in small testable classes (see `dome/*Rules.java`).
- Never `git add logs/` or `run/`. Merges into main need the owner's OK.
- Vanilla-styled, plain-language UI. Follow the show unless there's a gameplay problem.
- Launch the game for the owner: `.\gradlew.bat runClient` in a terminal tab.
