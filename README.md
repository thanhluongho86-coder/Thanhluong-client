# KingMode Server

Server-side Fabric mod for Minecraft Java 1.21.11 (Java 21).

## Initial server foundation
- Persistent accounts in `config/kingmode-data.json`.
- New players start with 10,000,000 VND.
- `/balance`, `/pay <player> <amount>`.
- Private messages: `/msg <player> <message>` and `/r <message>`.
- `/shard` displays shard balance.
- `/shop event` lists event-shop items; `/shop event buy <index> [quantity]` purchases them.
- Admin `MEO_NE208`: `/shop event add <item_id> <price>` and `/shop event remove <index>` manage event stock.
- Three home slots: `/sethome <1-3>`, `/home <1-3>`, `/delhome <1-3>`.

## Remaining planned systems
The event shop command system is implemented in this development branch; the category shop (SHARD/FOOD/GEAR/NETHER/END), auction house, sell commands, RTP, TPA, teams, full sidebar scoreboard and GUI menus are not yet complete. This is an initial development build, not the finished KingMode feature set.

Requires Fabric Loader, Fabric API and Java 21 on the server.
