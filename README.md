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


## Market commands
- `/ah`: xem các tin đăng đấu giá; nhấn `MUA` để mua.
- `/sellmulti <giá>`: đăng toàn bộ stack đang cầm lên `/ah` với giá tổng đã nhập.
- `/sell`: bán stack đang cầm cho hệ thống theo giá thu mua đã cấu hình.
- Chủ shop `MEO_NE208` cấu hình giá thu mua bằng `/sell price <item_id> <giá_mỗi_món>`.
- Tin đăng đấu giá và bảng giá thu mua được lưu trong `config/kingmode-market.json`.

## Team invitations
- `/team invite <player>`: mời người chơi vào team hiện tại.
- `/team accept`: chấp nhận lời mời đang chờ.
- Tham gia team hiện yêu cầu lời mời; `/team create`, `/team leave`, `/team info` vẫn hoạt động.

Lưu ý: chợ và danh sách vật phẩm hiện được hiển thị bằng tin nhắn chat có nút bấm, chưa phải giao diện inventory GUI. Các tin đăng hiện lưu ID vật phẩm và số lượng; dữ liệu thành phần tùy biến/enchants chưa được serialize.
