# Third-party software

Spirit Arts bundles the following library, unmodified, inside its jar:

- **Veil** by FoundryMC — https://github.com/FoundryMC/Veil
  Licensed under the GNU Lesser General Public License v3.0 (LGPL-3.0-only).
  The bundled jar can be replaced with any compatible Veil build; its source is available at the link above.

## Casino Rocket (adapted code)

`dev.spiritarts.dome.gamble.ReelAnimation` adapts the reel-strip animation from Casino Rocket's `SlotMachineScreen`
(https://github.com/AndresPR512/Casino-Rocket-1.21.1).

MIT License — Copyright (c) 2025 AndresPR

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated
documentation files (the "Software"), to deal in the Software without restriction, including without limitation the
rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit
persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the
Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE
WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR
OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

## Fantasy (NucleoidMC)
- Source: https://github.com/NucleoidMC/fantasy, version `0.6.4+1.21`, bundled in the jar (jar-in-jar).
- License: GNU LGPL-3.0. Used unmodified as a library.
- Used for: the temporary void world that the Idle Death Gamble standoff runs in.

## All the Heads, Puzzles Lib, Forge Config API Port (Fuzss)
- All the Heads 21.1.2 (https://github.com/Fuzss/alltheheads), Puzzles Lib 21.1.66 (https://github.com/Fuzss/puzzleslib) and Forge Config API Port 21.1.6 (https://github.com/Fuzss/forgeconfigapiport), all MPL-2.0, bundled unmodified (jar-in-jar) from Modrinth. Used by Idle Transfiguration for a head for every mob. Source is available at the links above.
- Forge Config API Port itself bundles NightConfig 3.8.0 (https://github.com/TheElectronWill/night-config, LGPL-3.0), unmodified.
- Side effect: All the Heads also gives mobs killed by players a small chance to drop their head.

## Pehkui and KanosConfig (Virtuoel)
- Pehkui 3.8.3 (https://github.com/Virtuoel/Pehkui), MIT, bundled unmodified (jar-in-jar) from Modrinth. Resizes the player for Self-Transfiguration.
- Pehkui bundles KanosConfig 0.4.1 (https://github.com/Virtuoel/KanosConfig), MIT. `libs/KanosConfig-0.4.1.jar` is that same jar, used only so the dev game and tests can load Pehkui.

## Mod Menu (optional, not bundled)
TerraformersMC, MIT License. https://github.com/TerraformersMC/ModMenu
Used only at compile time to add a "Configure" button that opens the Spirit Arts settings screen when Mod Menu is installed. No Mod Menu code ships in the Spirit Arts jar.
