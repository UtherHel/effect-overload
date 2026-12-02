![Effect Overload](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/banner.webp)

<p align="center">
<a href="https://www.curseforge.com/minecraft/mc-mods/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/assets/main/buttons/curseforge.webp" alt="CurseForge" height="40"></a>
<a href="https://modrinth.com/mod/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/assets/main/buttons/modrinth.webp" alt="Modrinth" height="40"></a>
<a href="https://github.com/UtherHel/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/assets/main/buttons/github.webp" alt="GitHub" height="40"></a>
</p>

**Two spiders, two poisons.** Each source of an effect gets its own stack, and every stack runs out on its own timer.

![Features](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-features.webp)

- **One stack per source.** The source is whoever applied the effect: a cave spider, a witch's potion, a friend's arrow. The same source refreshes its own stack, as in vanilla. A different source adds a new stack. You can also make every hit from the same source add a stack (see Settings). Effects without a source, such as a potion you drink or a beacon, share one stack.
- **Limits per effect.** Most vanilla effects stack up to 8 times, and Poison has no limit. Effects where a second stack would change nothing, such as Night Vision, Invisibility and Fire Resistance, keep one stack. At the limit, a new source refreshes the stack that ends first.
- **Damage stacks too.** Extra stacks of Poison and Wither deal damage even during the hurt cooldown: the half second after a hit, when vanilla ignores new damage. You can turn this off in the settings.
- **Stack count on screen.** The HUD and the inventory show it next to the effect: `Poison x3`.
- **Milk and `/effect clear`** remove all stacks at once.
- **Five new effects** that change how other effects work:
  - Warding: +25% chance per level to avoid harmful effects (level IV blocks them all).
  - Immunity: +25% chance per level to avoid any effect.
  - Vulnerability: harmful effects last 1.5 times longer per level (level II: 2.25 times).
  - Potency: beneficial effects last 1.5 times longer per level (level II: 2.25 times).
  - Dissipation: beneficial effects last half as long per level (level II: a quarter).

  The mod adds no potions for them: give them with `/effect`, data packs or other mods.
- **Cleansing**, an armor enchantment (I-IV) from the enchanting table. Each level on each armor piece makes harmful effects about 3% shorter. A full set of Cleansing IV halves them.
- **Attributes** for avoiding effects and changing how long they last. Gear, mobs and other mods can use them (see below).
- **Safe to remove.** After you remove the mod, the world keeps the strongest stack of each effect.

![How to use](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-how-to-use.webp)

Install it on the server and on every client (on Fabric, also install Fabric API). Then just play: get bitten by two cave spiders and the HUD shows `Poison x2`.

`/effect give` takes one more number at the end: the number of stacks (1-256).

```
/effect give @s minecraft:poison 30 0 false 3
```

This gives you three stacks of Poison for 30 seconds. Without the number, the command works as in vanilla.

**Attributes.** Every mob and player has them. Change them with `/attribute`, gear or other mods, for example:

```
/attribute @s effect_overload:harmful_effect_duration base set 0.5
```

| Attribute | Default | What it does |
| --- | --- | --- |
| `effect_overload:effect_avoidance` | 0 | chance to avoid a new stack of any effect, from 0 to 1 |
| `effect_overload:harmful_effect_avoidance`, `beneficial_effect_avoidance`, `neutral_effect_avoidance` | 0 | the same for one kind of effect. Each chance is checked on its own, so either one can block the stack |
| `effect_overload:effect_duration` | 1 | multiplies the duration of each new or refreshed stack, from 0 to 64. At 0 the stack is not added |
| `effect_overload:harmful_effect_duration`, `beneficial_effect_duration`, `neutral_effect_duration` | 1 | the same for one kind of effect, multiplied by `effect_duration` |

Refreshing a stack you already have is never avoided, so a beacon's effect does not flicker. The attributes work only on effects whose effect settings file allows it (`avoidable`, `duration_scaling`). Every vanilla effect allows it.

![Settings](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-settings.webp)

**Effect settings files.** Each effect has one in the mod's data: `data/<namespace>/effect_overload/effect/<effect>.json`. To change an effect, add a file with the same path to a data pack and write only the fields you want to change. For example, this `data/minecraft/effect_overload/effect/poison.json` limits Poison to 3 stacks:

```json
{
  "max_stacks": 3
}
```

| Field | If left out | What it does |
| --- | --- | --- |
| `max_stacks` | 1 | how many stacks the effect can have at once: a whole number from 1 up, or `"unlimited"` |
| `single_stack` | `false` | `true`: one stack only; every source refreshes it |
| `stack_same_source` | the general setting | `true`: each hit from the same mob or player (a melee hit, an arrow, a splash potion) adds a new stack. Other applications from it, such as an aura, refresh its latest stack. Each lingering cloud keeps its own stack |
| `avoidable` | `false` | `true`: the avoidance attributes, Warding and Immunity can block the effect |
| `duration_scaling` | `false` | `true`: the duration attributes, Vulnerability, Potency, Dissipation and Cleansing change how long the effect lasts |
| `bypass_hurt_cooldown` | the general setting | for damaging effects such as Poison and Wither: `true` lets extra stacks deal damage during the hurt cooldown |
| `strength` | the mod's value | only for the mod's five effects: the change per level. The mod's values: Warding and Immunity `0.25` (+25% chance), Vulnerability and Potency `0.5` (1.5 times longer), Dissipation `-0.5` (half as long). For Vulnerability, Potency and Dissipation, it must be greater than -1 |
| `replace` | `false` | `true`: drop what data packs listed before this one in `/datapack list` set for this effect and start from the mod's own file |

A data pack changes only the fields it lists. The rest come from the mod's file or from data packs loaded before it. An effect from another mod has no effect settings file until a data pack adds one, so it keeps one stack, as in vanilla.

**General settings** are in `config/effect_overload.json`: in the server folder, or in the game folder in single player. The mod creates the file with the defaults on first start:

```json
{
  "stacks_bypass_hurt_cooldown": true,
  "stack_same_source": false,
  "cleansing_per_level": -0.03125
}
```

| Field | Default | What it does |
| --- | --- | --- |
| `stacks_bypass_hurt_cooldown` | `true` | the value of `bypass_hurt_cooldown` for effects whose effect settings file does not set it |
| `stack_same_source` | `false` | the value of `stack_same_source` for effects whose effect settings file does not set it. Poison has no limit, so with this on its stacks add up fast: you may want to give it a `max_stacks` |
| `cleansing_per_level` | `-0.03125` | Minecraft 1.20.6 and older: how much one level of Cleansing on one armor piece changes the duration of harmful effects, from -1 to 1 (`-0.03125` is 3.125% shorter). From 1.21, Cleansing is a data pack enchantment: edit `data/effect_overload/enchantment/cleansing.json` instead |

Run `/reload` to apply changes to the effect settings files and the general settings. Changes apply to stacks added or refreshed after that. The hurt cooldown settings apply at once. If a field has the wrong type or value, the server log shows a warning and the mod ignores only that field. If the mod can't read `config/effect_overload.json` at all, it uses the defaults.

<!-- promo:start -->
<!-- More from UtherHel: promo cards of other mods go here, two per row, as in the other pages. -->
<!-- promo:end -->

![Support](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-support.webp)

Want your own server to play on with friends? BisectHosting gives you 25% off your first purchase through my link, and I get a small commission.

[![BisectHosting: 25% off your first purchase](https://raw.githubusercontent.com/UtherHel/assets/main/hosting/bisecthosting.gif)](https://url-shortener.curseforge.com/E6jmh)

![License](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-license.webp)

MIT License: free to use, modify, share and include in modpacks, as long as the copyright notice stays with it. See [LICENSE](https://github.com/UtherHel/effect-overload/blob/main/LICENSE).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

![Divider](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/divider.webp)
