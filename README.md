![Effect Overload](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/banner.webp)

<p align="center">
<a href="https://www.curseforge.com/minecraft/mc-mods/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/button-curseforge.webp" alt="CurseForge" height="40"></a>
<a href="https://modrinth.com/mod/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/button-modrinth.webp" alt="Modrinth" height="40"></a>
<a href="https://github.com/UtherHel/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/button-github.webp" alt="GitHub" height="40"></a>
</p>

**Two spiders, two poisons.** Every source of a mob effect gets its own stack: two cave spiders poison you twice, two allies' Strength adds up, and each stack wears off on its own. How each effect stacks is set per effect, in data-pack files.

Minecraft 1.14.3 - 26.3: Fabric 1.14.3 - 26.3, Forge 1.17.1 - 26.3, NeoForge 1.20.4 - 26.3. Install it on the server and on every client. On Fabric before 1.17 Minecraft does not tell who applied an effect, so there effects only stack through `/effect give` and other mods.

![Features](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-features.webp)

- **One stack per source.** The same source applying again refreshes its own stack, as in vanilla. Potions, beacons and commands share one stack, as in vanilla.
- **Stacks add up:** Speed from two sources is x1.2 x1.2, two Absorptions give both sets of hearts, and every stack has its own timer.
- **Sensible defaults:** most vanilla effects stack up to 8 times, Poison without a cap. Effects where only the level matters (Night Vision, Invisibility, Fire Resistance, Water Breathing and similar) and the omens keep one stack. Past the cap a new stack refreshes the one that ends first.
- **Every stack hurts:** extra stacks of Poison and Wither damage you even inside the short hurt cooldown that would swallow them.
- **Other mods' effects stay vanilla** until a data pack gives them a file.
- **The HUD and the inventory show the count:** `Poison x3`.
- **Attributes for avoiding effects and changing their duration,** on every living entity, for gear, mobs, commands and other mods.
- **Five new effects** that use them: Warding, Immunity, Vulnerability, Potency and Dissipation.
- **Cleansing,** an armour enchantment from the enchanting table: harmful effects wear off sooner.
- **Safe for worlds:** the strongest stack of each effect is also saved the vanilla way, so a world opened without the mod keeps its effects.

![How to use](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-how-to-use.webp)

Install it and play. Get bitten by two cave spiders and the HUD shows `Poison x2`.

`/effect give` takes one more number, the count of separate stacks:

`/effect give <targets> <effect> <seconds|infinite> <amplifier> <hideParticles> <stacks>`

`/effect give @s minecraft:poison 30 0 false 3` gives three stacks of Poison. Without `<stacks>` the command works as in vanilla.

**Attributes:**

| Attribute | Default | What it does |
| --- | --- | --- |
| `effect_overload:effect_avoidance` | 0 | chance (0 - 1) to shrug off a new stack of any effect |
| `effect_overload:harmful_effect_avoidance`, `beneficial_...`, `neutral_...` | 0 | the same for one kind of effect |
| `effect_overload:effect_duration` | 1 | multiplies the duration of every new or refreshed stack (0 - 64) |
| `effect_overload:harmful_effect_duration`, `beneficial_...`, `neutral_...` | 1 | the same for one kind of effect |

A stack you already have is never avoided when it is refreshed, so a beacon's effect does not flicker.

**Effects** (strength per level):

| Effect | Type | Per level |
| --- | --- | --- |
| Warding | beneficial | +25% to avoid harmful effects (IV: immune) |
| Immunity | beneficial | +25% to avoid any effect |
| Vulnerability | harmful | harmful effects last x1.5 |
| Potency | beneficial | beneficial effects last x1.5 |
| Dissipation | harmful | beneficial effects last x0.5 |

Duration effects multiply per level: Potency II is x2.25. The mod adds no potions for them; they are for commands, data packs and other mods.

**Cleansing** (armour, I - IV): harmful effects last 3.125% shorter per level on each piece, so a full set of Cleansing IV halves them.

![Settings](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-settings.webp)

**General settings** are in `config/effect_overload.json` on the server; `/reload` applies a change:

| Setting | Default | What it does |
| --- | --- | --- |
| `stacks_bypass_hurt_cooldown` | true | extra stacks of damaging effects hurt through the hurt cooldown; false keeps vanilla's cooldown |
| `cleansing_per_level` | -0.03125 | Cleansing's change per level and piece (up to Minecraft 1.20.6; from 1.21 the enchantment is the data file `data/effect_overload/enchantment/cleansing.json`) |

**Every effect has its own file:** `data/<namespace>/effect_overload/effect/<effect>.json`, for Poison `data/minecraft/effect_overload/effect/poison.json`. To change an effect, put that file into a data pack with only the fields you want to change. To give Poison a cap of three stacks:

```json
{
  "max_stacks": 3
}
```

| Field | If left out | What it does |
| --- | --- | --- |
| `max_stacks` | 1 | how many stacks an entity can have: a number, or `"unlimited"` |
| `single_stack` | false | true: one stack only, every source refreshes it |
| `avoidable` | false | the avoidance attributes can stop it |
| `duration_scaling` | false | the duration attributes change how long it lasts |
| `bypass_hurt_cooldown` | the general setting | extra stacks hurt through the hurt cooldown |
| `strength` | the mod's value | Warding, Immunity, Vulnerability, Potency and Dissipation: what each level does |

The mod ships a file for every vanilla effect and for its own five. An effect without a file plays as in vanilla. `"replace": true` in a file goes back to the mod's values first.

<!-- promo:start -->
<!-- More from UtherHel: promo cards of other mods go here, two per row, as in the other pages. -->
<!-- promo:end -->

![License](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-license.webp)

MIT License: free to use, modify, share and include in modpacks, as long as the copyright notice stays with it. See [LICENSE](https://github.com/UtherHel/effect-overload/blob/main/LICENSE).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

![](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/divider.webp)
