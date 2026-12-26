# Solo Economy

Standalone Fabric mod project for Minecraft Java 1.21.11.

## Planned systems
- Singleplayer-only economy, saved per world
- Block-break purchase confirmation (buy / decline)
- `/shop` custom shop GUI
- `/sell` item-selection and confirmation GUI
- Coin balance and cumulative playtime scoreboard
- Rarity-based prices with buy prices higher than sell prices
- Custom dark charcoal / gold / emerald interface styling

## Build
Run `gradle build` from this directory with Java 21 installed. The mod jar is created in `build/libs/`.

This project is separate from the existing client mod source tree; it lives in its own directory and uses its own Gradle project.
