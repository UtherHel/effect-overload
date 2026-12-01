## Effect Overload 1.0.0

First release.

- Each source of a mob effect gets its own stack: two cave spiders poison you twice, Strength from two allies adds up, and every stack runs out on its own. When the same source applies an effect again, it refreshes its stack, as in vanilla.
- Limits per effect: most vanilla effects stack up to 8 times, Poison has no limit, and Night Vision, Invisibility and similar effects keep one stack.
- The HUD and the inventory show the stack count, for example `Poison x3`. Milk and `/effect clear` remove every stack.
- `/effect give` takes the number of stacks as an extra last argument: `/effect give @s minecraft:poison 30 0 false 3`.
- Five new effects: Warding and Immunity make you avoid effects; Vulnerability, Potency and Dissipation change how long effects last. There are no potions for them: give them with `/effect`, data packs or other mods.
- Cleansing, an armour enchantment (I–IV) that makes harmful effects shorter. A full set of Cleansing IV halves them.
- Attributes for avoiding effects and for effect duration, for gear and mobs: `effect_overload:effect_avoidance`, `effect_overload:harmful_effect_duration` and others.
- Settings for each effect in data packs, `data/<namespace>/effect_overload/effect/<effect>.json`: `max_stacks`, `single_stack`, `avoidable`, `duration_scaling`, `bypass_hurt_cooldown`, `strength`, `replace`. General settings in `config/effect_overload.json`. Apply changes with `/reload`.
- If you remove the mod, the world keeps the strongest stack of each effect.
- Minecraft 1.14.3–26.3: Fabric 1.14.3–26.3, Forge 1.17.1–26.3, NeoForge 1.20.4–26.3.

Notes:

- Install the mod on the server and on every client. On Fabric it needs Fabric API.
- On Minecraft 1.14.3–1.16.5 (Fabric) the game does not tell the mod who applied an effect, so effects from mobs, potions and beacons share one stack. Separate stacks come from `/effect give ... <stacks>` and other mods.
