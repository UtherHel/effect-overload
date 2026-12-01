## Effect Overload 1.0.0

First release (formerly Effects Overhaul).

- Every source of a mob effect is its own stack: two spiders poison you twice, two allies' Strength adds up, and each stack wears off on its own. Re-applying from the same source refreshes its stack, as in vanilla.
- Per-effect settings in data packs: `data/<namespace>/effect_overload/effect/<effect>.json` (`max_stacks`, `single_stack`, `avoidable`, `duration_scaling`, `bypass_hurt_cooldown`, `strength`). The mod ships a file for every vanilla effect; effects without a file stay vanilla.
- General parameters in `config/effect_overload.json` (`stacks_bypass_hurt_cooldown`, `cleansing_per_level`), applied with `/reload`.
- Effect avoidance and duration attributes, the effects Warding, Immunity, Vulnerability, Potency and Dissipation, and the Cleansing armour enchantment.
- `/effect give ... <stacks>` gives several stacks at once; the HUD and the inventory show a stack count.
- Worlds stay safe without the mod: the strongest stack of each effect is also saved the vanilla way.
- Minecraft 1.14.3 - 26.3: Fabric 1.14.3 - 26.3, Forge 1.17.1 - 26.3, NeoForge 1.20.4 - 26.3. Required on both the server and the client.
- The jars declare what they need: the minimum Java, and the minimum Fabric Loader, Forge or NeoForge.
