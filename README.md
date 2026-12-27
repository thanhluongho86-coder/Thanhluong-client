# KingMode Server

Server-side Fabric mod for Minecraft Java 1.21.11 (Java 21).

## Initial server foundation
- Persistent accounts in `config/kingmode-data.json`.
- New players start with 10,000,000 VND.
- `/balance`, `/pay <player> <amount>`.
- Private messages: `/msg <player> <message>` and `/r <message>`.
- Teleport requests: `/tpa <player>`, `/tpaccept`, `/tpdeny`, `/tpcancel` (requests expire after 60 seconds).
- Online playtime is tracked and saved with player account data; account data autosaves every minute.
- Basic persistent teams: `/team create <name>`, `/team join <name>`, `/team leave`, `/team info`.
- `/shard` displays shard balance.
- `/shop event` opens the player-facing event menu. Click an item to purchase; an empty shop displays “Chưa có sự kiện nào!”.
- Owner `MEO_NE208` controls event stock with `/shop event add <item_id> <price>` and `/shop event remove <index>`, and opens/closes it with `/shop event on` and `/shop event off`. Players cannot manage stock.
- Three home slots: `/sethome <1-3>`, `/home <1-3>`, `/delhome <1-3>`.

## Remaining planned systems
The event shop and basic TPA command systems are implemented in this development branch. The category shop (SHARD/FOOD/GEAR/NETHER/END), auction house, sell commands, RTP, team invitations/roles, full sidebar scoreboard and native inventory GUI menus are not yet complete. This is an initial development build, not the finished KingMode feature set.

Requires Fabric Loader, Fabric API and Java 21 on the server.
