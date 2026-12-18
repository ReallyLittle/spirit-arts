# Contributing

Thanks for helping. Spirit Arts is a small fan project, so the bar is simple: it must build, pass its tests, and feel like the show.

## Reporting
- **Bugs:** use the *Bug report* form. Attach `logs/latest.log` (or the crash report); without it most bugs can't be traced.
- **Ideas and balance:** use the *Idea* form.

## Building
Java 21. `./gradlew test build` builds the jar into `build/libs/` and runs the tests. See the README's *Building from source*.

## Code
- Fabric, Yarn mappings, Minecraft 1.21.1.
- Pure rules (damage, odds, costs, timings) live in small classes with JUnit tests under `src/test`. New rules get a test.
- **The server decides.** Anything a key press triggers is re-checked on the server (cost, cooldown, range, owner). Never trust the client.
- Balance numbers belong in the data files under `src/main/resources/data/spiritarts/`, not in code.
- Player-facing text goes through the language file; keep it plain and short.
- Effects should work like the show, not like a vanilla stand-in.

## Pull requests
Branch from `main`, keep one change per pull request, describe what you tested in game, and add a line to `CHANGELOG.md` under *Unreleased*.
