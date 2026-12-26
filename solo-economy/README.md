# Solo Economy

Standalone Fabric mod project for Minecraft Java 1.21.11 (Java 21). This project is separate from the existing client mod.

## Implemented
- Per-world VND data stored in the save folder; new players start with 500 VND.
- `/money`, `/shop`, and `/sell`.
- Custom dark, gold and emerald menus; shop categories and quantity presets (1 / 16 / 64).
- VNG BUY mining confirmation panel displays the block name and price in VND.
- Explicit confirm/cancel step before buying or selling.
- Server-side checks for balance, inventory capacity and item counts.
- Selling items from the player inventory or the currently open container inventory.
- Selling Shulker Boxes includes the value of priced contents; contents are removed together with the box to avoid duplication.
- Paid block mining asks players to buy mining access for each targeted block; the integrated server validates distance, block state and VND balance before breaking it.
- Right-side VNG BUY scoreboard showing the VND balance and server name.
- First-time welcome screen per player and world.
- Dedicated servers and multiplayer servers are not supported; economy actions are restricted to an integrated singleplayer server.

## Build
Use Java 21 and run `gradle build` from this directory. The mod jar is created in `build/libs/`. The GitHub Actions workflow also uploads a `Solo-Economy` build artifact.

## Notes
- This source has been compile-checked by GitHub Actions. A successful compile does not replace an in-game runtime test on Minecraft 1.21.11 with Fabric.
- The shop catalog and prices are intentionally conservative and can be expanded.
- Selling items from a chest requires opening that chest before running `/sell`.
