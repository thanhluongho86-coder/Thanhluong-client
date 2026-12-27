# KingMode Server

Server-side Fabric mod for Minecraft Java 1.21.11 (Java 21).

## Initial server foundation
- Persistent accounts in `config/kingmode-data.json`.
- New players start with 10,000,000 VND.
- `/balance`, `/pay <player> <amount>`.
- Private messages: `/msg <player> <message>` and `/r <message>`.
- `/shard` displays shard balance.
- Three home slots: `/sethome <1-3>`, `/home <1-3>`, `/delhome <1-3>`.

## Remaining planned systems
Shop categories and event shop, auction house, sell commands, RTP, TPA, teams, full sidebar scoreboard and GUI menus are not yet complete. This is an initial development build, not the finished KingMode feature set.

Requires Fabric Loader, Fabric API and Java 21 on the server.
