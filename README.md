# KingMode Server

Server-side Fabric mod for Minecraft Java 1.21.11 (Java 21).

## Implemented commands
- Economy: /balance, /pay <player> <amount>; new accounts start with 10,000,000 VND and balances persist using arbitrary-precision integers (no configured VND cap).
- Private chat: /msg <player> <message>, /r <message>.
- Regular shop: /shop, /shop buy <item_id> [quantity]. Owner MEO_NE208 sets arbitrary-size positive integer prices with /shop price <item_id> <price>. The current text menu groups configured vanilla item IDs heuristically into SHARD/FOOD/GEAR/NETHER/END.
- Event shop: /shop event; players click to purchase. Owner-only stock controls (arbitrary-size positive integer prices): /shop event add <item_id> <price>, /shop event remove <index>, /shop event on, /shop event off. Empty stock displays “Chưa có sự kiện nào!”.
- System buyback: /sell sells the held stack at its configured unit price. Owner sets arbitrary-size buyback prices with /sell price <item_id> <unit_price>.
- Auction house: /ah to browse, click to buy; /sellmulti <total_price> lists the held stack for a single total price (arbitrary-size positive integer).
- Homes: /sethome <1-3>, /home <1-3>, /delhome <1-3>.
- Random teleport: /rtp searches for a safe Overworld location within 2,500 blocks of spawn.
- Teleport requests: /tpa <player>, /tpaccept, /tpdeny, /tpcancel (requests expire after 60 seconds).
- Teams: /team create <name>, /team invite <player>, /team accept, /team leave, /team info.
- Shards: /shard displays balance; owner MEO_NE208 can grant shards with /shard give <player> <amount>.
- Keys: /key displays the account's key count.
- Stats: /stats displays money, shards, kills, deaths, keys, playtime and team. Player kills are tracked when one player defeats another.
- Playtime is tracked and account data autosaves every minute.

## Data files
- config/kingmode-data.json: player accounts, VND, homes, team and statistics.
- config/kingmode-market.json: auction listings, regular shop prices and system buyback prices.
- config/kingmode-event-shop.json and config/kingmode-event-shop-open.txt: event shop stock and open/closed state.

## Known incomplete features
- Menus are clickable chat messages, not native Minecraft inventory GUIs.
- The requested full sidebar scoreboard (MONEY, SHARD, KILLS, DEATHS, KEY, PLAYED, TEAM) is not implemented yet; kills and key earning logic are also not implemented.
- The five shop sections are currently inferred from vanilla item IDs. Custom SHARD items and exact screenshot-based product catalogs/prices need the actual server item definitions and catalog.
- Auction listings currently serialize item ID and count only; enchantments and custom item data are not retained.
- Team invitations are saved with player account data; team leadership/roles are not implemented.
- This branch is awaiting a successful CI build after the recent unlimited-currency changes.

Requires Fabric Loader, Fabric API and Java 21 on the server.