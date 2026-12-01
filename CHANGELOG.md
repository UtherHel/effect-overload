# Changelog

## 1.0.0 (2026-12-01; Fabric, Forge, NeoForge; 1.20 - 26.3)

First release. Install it on the server and on every client. On Fabric you also need Fabric API.

### Added
- Every source of a mob effect gets its own stack: two cave spiders poison you twice, Strength from two allies adds up, and each stack runs out on its own timer. When the same source applies an effect again, it refreshes its own stack, as in vanilla
- Limits per effect: most vanilla effects stack up to 8 times, Poison has no limit, and Night Vision, Invisibility and similar effects keep one stack
- Extra stacks of Poison and Wither deal their damage too, even right after another hit
- The stack count next to the effect in the HUD and the inventory: `Poison x3`
- Milk and `/effect clear` remove every stack
- `/effect give` takes the number of stacks as one more number at the end: `/effect give @s minecraft:poison 30 0 false 3`
- Five new effects: Warding and Immunity help you avoid effects; Vulnerability, Potency and Dissipation change how long effects last. There are no potions for them: give them with `/effect`, data packs or other mods
- Cleansing, an armour enchantment (I-IV): harmful effects wear off sooner, and a full set of Cleansing IV halves them
- Attributes for avoiding effects and for effect duration, for gear, mobs and other mods
- Stack limits and the other rules of each effect can be changed with a data pack; `/reload` applies the changes. The [mod page](https://github.com/UtherHel/effect-overload#readme) explains how
- If you remove the mod, the world keeps the strongest stack of each effect
- Minecraft versions: Fabric 1.20 - 26.3; Forge 1.20 - 1.20.4, 1.20.6 - 1.21.1 and 1.21.3 - 26.3; NeoForge 1.20.4 - 26.3
