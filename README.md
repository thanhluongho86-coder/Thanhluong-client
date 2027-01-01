# KingMode Server

KingMode is a **server-side Fabric mod** for Minecraft Java **1.21.11**. It is built for a dedicated Fabric server; it is not a Paper/Spigot plugin.

## Requirements

- Minecraft Java Edition 1.21.11
- Fabric Loader 0.18.4 or newer
- Fabric API for Minecraft 1.21.11 (the build currently targets 0.141.3+1.21.11)
- Java 21 or newer

## Install on a dedicated server

1. Back up the entire server world and the `config` directory first.
2. Install a Fabric 1.21.11 server and start it once.
3. Put the KingMode JAR and the matching Fabric API JAR in the server's `mods` folder.
4. Start the server. Check the console for the `[KingMode]` messages and verify the server reaches the `Done` state.
5. Player account and market data are stored in the server's `config` directory.

The mod is marked with Fabric environment `server`; players should not need to install KingMode on their clients for the server-side commands and vanilla inventory interfaces.

## Important world-layout warning

This branch contains a custom, hard-coded login area and lobby in the Overworld (around X/Z 256 and 360, Y 186–200). On server start, the lobby builder clears and rebuilds a fixed area around the lobby coordinates. On player join, the login room is also built at its fixed coordinates. **Use a fresh test world or back up your world before the first start.** Do not install this branch into an existing survival world until you have checked those coordinates and accepted the changes.

The administrator-only features currently identify the owner by the hard-coded Minecraft name `MEO_NE208`. Change the source constant before building if the server owner uses a different account name.

## Build from source

Use Java 21 and run:

```sh
gradle build
```

The JAR is produced in `build/libs/`. GitHub Actions also builds the JAR on pushes to the `KingMode-server` branch and uploads it as the `KingMode-Server` artifact.

## Persistent data

KingMode writes its data under the server's `config` directory, including player accounts, market listings/prices, event shop state, and spawner-cage data. Back up this directory together with the world.
