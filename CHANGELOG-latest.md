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

Fixes before release:

- Stack sync works in single player on Fabric 1.20.2 - 1.20.4; stack packets stay under the size limit (the rest follows in further packets), broken packets are logged and ignored.
- The network protocol is versioned: the client and the server must run the same version of the mod.
- Attribute modifiers of effects from other mods are kept per stack as well; modifier ids saved by older builds are migrated, duplicate stacks in a save no longer leave modifiers behind.
- Loading saved effects (NBT): effects changed outside the mod become the ambient stack, duplicate stacks keep the stronger one.
- Effect settings and `config/effect_overload.json` are validated: a wrong field is skipped with a warning, a broken file keeps the defaults.
- `/effect` only gets the `<stacks>` branch added: vanilla's command and other mods' changes to it stay. `/effect give` without `<stacks>` up to 1.16 gives the shared stack without a source (vanilla passes no source there).
- The built-in self-test no longer applies to players' games.
- HUD and inventory: the stack count follows the vanilla, Forge and NeoForge layout and other mods that change the effect list.
