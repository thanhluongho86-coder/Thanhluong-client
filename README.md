# Thanhluong Client — source v0.2

Target: Minecraft Java 1.21.11, Fabric Loader 0.18.4, Fabric API 0.141.3+1.21.11, Yarn 1.21.11+build.4, Java 21.

## Implemented in this source revision
- J key opens the client menu.
- Menu buttons with ON/OFF state for the six planned features.
- Auto Totem attempts to move a Totem of Undying from inventory to offhand when the offhand is empty.
- Health Display shows current/max health in the action bar.
- FPS Booster lowers view distance to at most 8 while enabled, then restores the prior value.
- Fly enables flight only in singleplayer and restores the previous ability flags when disabled.

## Not implemented yet
- Chest ESP and Item ESP currently have toggle state only; they do not render outlines/highlights yet.
- Pixel Cat icon/visual theme and settings page are not included yet.
- Multiplayer flight is not enabled; a server controls player abilities.

## Build
Requires Java 21 and Gradle. Run `gradle build`; output should be under `build/libs/`.

## Important verification note
This source package has not been compiled or tested in Minecraft in this environment. Treat it as a development revision, not a ready-to-install JAR. API or mapping adjustments may be needed after the first Gradle build.
