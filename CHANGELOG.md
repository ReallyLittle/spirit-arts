# Changelog

All notable changes to Spirit Arts. Versions follow [Semantic Versioning](https://semver.org/); while the mod is `0.x`, minor versions may change saves or balance.

## [Unreleased]

## [0.3.0] - 2026-12-17 - Ready for servers
### Added
- Version check on join: a client with a different Spirit Arts version is turned away with a message naming the server's version.
- Continuous integration: every push is built and tested on GitHub.
- Issue templates, contributing guide and this changelog.
- **Settings screen** (Mod Menu's Configure button, or `/spiritsettings`): camera shake and screen flash strength, screen warp, tips and the roll screen mascot on or off. Saved per player in `config/spiritarts-client.json`.
- Admin commands: `/spirit who` (who holds each character), `/spirit reload` (re-read the config files; vanilla `/reload` does too), `/spirit fingers <player> <count>`; `/spirit technique <id> [player]` and `/spirit cooldowns reset [player]` can target another player.
- Icons for every Vessel and Idle Transfiguration ability, both techniques, Self-Embodiment of Perfection and Express Line (they used vanilla item pictures).
### Changed
- **Shutter Strike** reworked: two flat train doors slide in from either side at waist height and slam their edges shut on the target, pinning it.
- **Express Line** flows better: you step off the train still moving, the ride climbs 1-block steps, and a countdown shows the ride-back window. Anyone it runs over is Shutter Strike's target for 2 seconds (even behind you, at double range).
- The mascot now also leans on tip pop-ups and sits on the Fever Jackpot page of your technique menu (the "Mascot" setting turns all of it off).
### Fixed
- Mahoraga's Wheel slashes and the Flame Arrow explosion no longer break blocks inside spawn protection.
- Transfigured humans no longer make the server scan every entity in every world twice a second.

## [0.2.0] - 2026-12-17 - The Roll
### Added
- **The Roll**: new players browse every character, then press Roll; a slot-style reel picks one, weighted by rarity (common / uncommon / rare).
- One player per character on a server (configurable). Each page shows its odds, or who already has it.
- `config/spiritarts-roll.json`: odds, tiers and the one-per-character rule, with a help note inside.
- `/spirit technique clear [player]` frees a player's character so they can roll again.
- Roll screen mascot: perches on the window, rises from behind the frame, talks in speech bubbles. Pictures and lines can be replaced by a resource pack (template attached to the release).
- Vessel: Dismantle, Cleave (sneak + Dismantle), Flame Arrow and passive healing, unlocked by fingers.
### Changed
- Finger Bearers only appear in large structures (Ancient Cities, Strongholds, Mansions, Fortresses, Bastions, End Cities, Trial Chambers).

## [0.1.0] - 2026-12-16
### Added
- First public release: Spatial Manipulation, Fever Jackpot, Straw Doll, Mahoraga's Wheel, Idle Transfiguration and Vessel (in progress), Domain Expansions, Black Flash, Simple Domain, the HUD and the technique screens.

[Unreleased]: https://github.com/ReallyLittle/spirit-arts/compare/v0.3.0...HEAD
[0.3.0]: https://github.com/ReallyLittle/spirit-arts/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/ReallyLittle/spirit-arts/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/ReallyLittle/spirit-arts/releases/tag/v0.1.0
