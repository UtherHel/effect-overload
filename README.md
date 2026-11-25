![Effect Overload](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/banner.webp)

**Two spiders, two poisons.** Every source of a mob effect can be its own stack. Two cave spiders poison you twice, two allies' Strength adds up, and each stack wears off on its own. How each effect behaves is up to you: every effect has its own settings file. Minecraft Java 1.14.3 to 26.3: Fabric 1.14.3 - 26.3, Forge 1.17.1 - 1.20.1, NeoForge 1.20.4 - 26.3. Put it on the server; players can join with an unmodified game.

![Features](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-features.webp)

- **One stack per source.** A stack belongs to the effect and to whoever applied it. Speed from two sources is x1.2 x1.2, two sources of Absorption give both sets of hearts, and every stack keeps its own timer.
- **Nothing piles up by accident.** A beacon, a potion you drink again, a wither rose or the same spider biting again refreshes its own stack the way vanilla does. Effects without a source (potions, beacons, blocks, the console) share one stack, exactly like vanilla.
- **Every effect is configurable.** Each one has its own file: how many stacks it can have, whether it stays single, whether the avoidance and duration attributes touch it, whether extra stacks hurt through the hurt cooldown. Change any of it with a data pack, per world, and apply it with `/reload`.
- **Sensible defaults.** Out of the box most vanilla effects stack up to 8 times and Poison has no cap at all. A new stack beyond a cap refreshes the one that ends first. Any effect can be given a cap of its own or none. Effects whose level is all that matters (Night Vision, Invisibility, Water Breathing, Fire Resistance, Glowing, Slow Falling, Conduit Power, Dolphin's Grace, Levitation, Saturation, Darkness, Breath of the Nautilus) and the omens (Bad Omen, Trial Omen, Raid Omen, Hero of the Village) keep a single stack.
- **Every stack hurts.** By default extra stacks of Poison and Wither deal their damage even inside the 10-tick hurt cooldown that would otherwise swallow them. One switch turns it off, or set it per effect.
- **Other mods' effects stay vanilla** until a data pack gives them a file, so nothing changes behind your back.
- **A clear HUD.** One icon per effect and level, with a count: `Poison x3` next to `Poison II`, on the HUD and in the inventory.
- **Avoidance and duration attributes** on every living entity, for gear, mobs, commands and other mods to use (see below).
- **Five new effects** that move those attributes: Warding, Immunity, Vulnerability, Potency and Dissipation. How strong each level is, is set in their files.
- **Cleansing,** an armour enchantment from the enchanting table: harmful effects wear off sooner. Its strength is a setting too.
- **Safe for worlds.** The strongest stack of each effect is also saved the vanilla way, so a world opened without the mod keeps its effects. Effects in worlds made without the mod are kept.

![How to use](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-how-to-use.webp)

Install it and play. Get bitten by two cave spiders and the HUD shows `Poison x2`: two stacks, each with its own time left.

To give several stacks at once, the vanilla command takes one more number:

`/effect give <targets> <effect> <seconds|infinite> <amplifier> <hideParticles> <stacks>`

For example `/effect give @s minecraft:poison 30 0 false 3` gives three separate stacks of Poison (up to the effect's cap). Without `<stacks>` the command works as in vanilla.

**Attributes** (on every living entity):

| Attribute | Default | What it does |
| --- | --- | --- |
| `effect_overload:effect_avoidance` | 0 | chance (0-1) to shrug off a new stack of any effect |
| `effect_overload:harmful_effect_avoidance`, `beneficial_...`, `neutral_...` | 0 | the same for one category; both chances roll on their own |
| `effect_overload:effect_duration` | 1 | multiplier on the duration of every new or refreshed stack (0-64; 0 drops it) |
| `effect_overload:harmful_effect_duration`, `beneficial_...`, `neutral_...` | 1 | the same for one category, multiplied with the general one |

They act on effects whose file allows it (`avoidable`, `duration_scaling`: every vanilla effect by default). Refreshing a stack you already have is never avoided, so a beacon's effect doesn't flicker.

**Effects** (default strength per level, each set by `strength` in its file):

| Effect | Type | Per level |
| --- | --- | --- |
| Warding | beneficial | +25% to avoid harmful effects (IV: immune) |
| Immunity | beneficial | +25% to avoid any effect |
| Vulnerability | harmful | harmful effects last x1.5 |
| Potency | beneficial | beneficial effects last x1.5 |
| Dissipation | harmful | beneficial effects last x0.5 |

Duration effects multiply once per level: Potency II is x2.25, Dissipation II is x0.25. The mod adds no potions for them; they are there for commands, data packs and other mods.

**Cleansing** (armour, I-IV): by default harmful effects last 3.125% shorter per level on each piece, so a full set of Cleansing IV halves them.

![Settings](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-settings.webp)

**General parameters** live in `config/effect_overload.json` on the server, written with the defaults on the first start. `/reload` applies a change:

```json
{
  "stacks_bypass_hurt_cooldown": true,
  "cleansing_per_level": -0.03125
}
```

| Setting | Default | What it does |
| --- | --- | --- |
| `stacks_bypass_hurt_cooldown` | true | extra stacks of damaging effects hurt through the hurt cooldown; false gives vanilla's cooldown (an effect's file can choose for itself) |
| `cleansing_per_level` | -0.03125 | Cleansing's change per level per piece, up to Minecraft 1.20.6; from 1.21 the enchantment is a data file of its own (`data/effect_overload/enchantment/cleansing.json`) |

**Every effect has a file of its own:** `data/<namespace>/effect_overload/effect/<effect>.json`, for Poison `data/minecraft/effect_overload/effect/poison.json`. The mod ships one for every vanilla effect and for its own five. To change an effect, put a data pack in `world/datapacks/` with that file and only the fields you want to change; the rest keeps the mod's values. Poison comes without a cap; to give it one of three stacks:

```json
{
  "max_stacks": 3
}
```

| Field | Left out | What it does |
| --- | --- | --- |
| `max_stacks` | 1 | how many stacks of the effect an entity can carry: a number, or `"unlimited"` for no cap |
| `single_stack` | false | true: one stack only, every source refreshes it |
| `avoidable` | false | the avoidance attributes can stop it |
| `duration_scaling` | false | the duration attributes change how long it lasts |
| `bypass_hurt_cooldown` | the general setting | extra stacks hurt through the hurt cooldown |
| `strength` | the mod's value | Warding, Immunity, Vulnerability, Potency and Dissipation: what each level does |

"Left out" is what a field means when no file sets it, which is vanilla behaviour. `"replace": true` in a pack's file goes back to the mod's file first.

**An effect without a file plays as in vanilla:** one stack, no avoidance, no duration change, the usual hurt cooldown. Effects added by other mods start that way; give one a file in a data pack and it stacks like the rest. The files work the same in every Minecraft version the mod supports.

<!-- promo:start -->
<!-- More from UtherHel: promo cards of other mods go here, two per row, as in the other pages. -->
<!-- promo:end -->

![License](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-license.webp)

MIT License: free to use, modify, share and include in modpacks, as long as the copyright notice stays with it. See [LICENSE](https://github.com/UtherHel/effect-overload/blob/main/LICENSE).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

**More from UtherHel:** [GitHub](https://github.com/UtherHel/effect-overload) (source and issues)

![](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/divider.webp)