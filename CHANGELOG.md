# Changelog

## 1.0.0 (2026-12-01; Fabric, Forge, NeoForge)

First release. Install it on the server and on every client. On Fabric you also need Fabric API.

### Added
- Every source of an effect gets its own stack: two cave spiders poison you twice, Strength from two allies adds up, and each stack runs out on its own timer. When the same source applies an effect again, it refreshes its own stack, as in vanilla (unless `stack_same_source` is on)
- Setting `stack_same_source`: every hit from the same mob or player adds a stack (off by default)
- Limits per effect: most vanilla effects stack up to 8 times; Poison has no limit; Night Vision, Invisibility and similar effects keep one stack
- Extra stacks of Poison and Wither deal their damage too, even if you were hit a moment ago
- The stack count next to the effect in the HUD and the inventory: `Poison x3`
- Milk and `/effect clear` remove every stack
- `/effect give` takes the number of stacks as one more number at the end: `/effect give @s minecraft:poison 30 0 false 3`
- Five new effects: Warding and Immunity help you avoid effects; Vulnerability, Potency and Dissipation change how long effects last. There are no potions for them: give them with `/effect`, data packs or other mods
- Cleansing, an armor enchantment (I-IV): harmful effects wear off sooner, and a full set of Cleansing IV halves them
- Attributes for avoiding effects and for effect duration, for gear, mobs and other mods
- Stack limits and the other rules of each effect can be changed with a data pack; `/reload` applies the changes. The [README](https://github.com/UtherHel/effect-overload#readme) explains how
- If you remove the mod, the world keeps the strongest stack of each effect
