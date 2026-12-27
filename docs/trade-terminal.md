# Trade terminal (prototype)

Available in the **Wahacraft - Trade** Creative tab, together with stackable Imperial Credits. Place the terminal and right-click it. The front faces the player on placement. The prototype has no recipe, natural generation or survival block drop.

Buy and sell directly from the 36 normal inventory slots. Only matching default item components are accepted. The server checks the offer, distance, funds, stock and free inventory space before committing an exchange. Both players' inventory and shared per-terminal stock are authoritative server-side. No automation, reputation, different terminal profiles or NPC trading yet.

## Catalog

`src/main/resources/data/wahacraft/trading/terminal.json` specifies the preliminary offers. A datapack can replace this resource at the same location. Reload server resources with `/reload` to apply updates; reopen the terminal afterwards.

- `restock_ticks`: cooldown in game ticks; 24000 = one Minecraft day at 20 TPS. Stock replenishes lazily when a terminal is used/open, not by ticking every terminal.
- `offers`: up to 64 rows. Each row has a unique stable `id`, `direction` (buy/sell from the player's perspective), namespaced `item`, `count`, `credits`, and `max_uses` per restock. Use default unmodified item stacks. Costs and quantities are positive and must fit one stack.
- Each terminal saves its own usage counters and last restock time; simultaneous players share those counts. The currency itself is an ordinary item. Rates are placeholders for balancing.

## Replace placeholder textures

`src/main/resources/assets/wahacraft/textures/block/trade_terminal_front.png`
`src/main/resources/assets/wahacraft/textures/block/trade_terminal_side.png`
`src/main/resources/assets/wahacraft/textures/block/trade_terminal_top.png`
`src/main/resources/assets/wahacraft/textures/item/imperial_credit.png`

## Test in game

1. Place the terminal and sell iron/copper/redstone to obtain credits.
2. Use credits to buy resources or an armor paint template.
3. Confirm that insufficient funds/items or inventory space cannot consume items.
4. Exhaust an offer and verify the same stock after reopening and saving/reloading the world.
5. Advance game time by the configured interval and return to the terminal; stock should replenish.
6. Open the same terminal from two clients and make a purchase; both should see the reduced stock.
7. Try to interact after moving away or destroying the terminal; transactions must no longer be accepted.
