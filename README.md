![Effect Overload](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/banner.webp)

<p align="center">
<a href="https://www.curseforge.com/minecraft/mc-mods/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/assets/main/buttons/curseforge.webp" alt="CurseForge" height="40"></a>
<a href="https://modrinth.com/mod/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/assets/main/buttons/modrinth.webp" alt="Modrinth" height="40"></a>
<a href="https://github.com/UtherHel/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/assets/main/buttons/github.webp" alt="GitHub" height="40"></a>
</p>

**Two spiders, two poisons.** Each source of a mob effect gets its own stack. Two cave spiders poison you twice, Strength from two allies adds up, and every stack runs out on its own timer.

Minecraft 1.14.3–26.3: Fabric 1.14.3–26.3, Forge 1.17.1–26.3, NeoForge 1.20.4–26.3. Install it on the server and on every client. On Fabric it needs Fabric API.

![Features](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-features.webp)

- **One stack per source.** When the same source applies an effect again, it refreshes its own stack, as in vanilla. A different source adds a new stack.
- **Limits per effect.** Most vanilla effects stack up to 8 times, Poison has no limit. Effects where a second copy would change nothing, such as Night Vision, Invisibility and Fire Resistance, keep one stack.
- **Stack count on screen.** The HUD and the inventory show it next to the effect: `Poison x3`.
- **Milk and `/effect clear`** remove every stack at once.
- **Five new effects** that change how other effects work:
  - Warding: +25% chance per level to avoid harmful effects (level IV blocks them).
  - Immunity: +25% chance per level to avoid any effect.
  - Vulnerability: harmful effects last 1.5 times longer per level.
  - Potency: beneficial effects last 1.5 times longer per level.
  - Dissipation: beneficial effects last half as long per level.

  The mod adds no potions for them: give them with `/effect`, data packs or other mods.
- **Cleansing**, an armour enchantment (I–IV) from the enchanting table. Each level on each armour piece makes harmful effects about 3% shorter; a full set of Cleansing IV halves them.
- **Attributes** for avoiding effects and changing their duration, for gear, mobs and other mods (see below).
- **Safe to remove.** If you remove the mod, the world keeps the strongest stack of each effect.

![How to use](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-how-to-use.webp)

Install it and play. Get bitten by two cave spiders and the HUD shows `Poison x2`.

`/effect give` takes one more number at the end, the number of stacks (1–256):

```
/effect give @s minecraft:poison 30 0 false 3
```

This gives you three stacks of Poison for 30 seconds. Without the number the command works as in vanilla.

On Minecraft 1.14.3–1.16.5 (Fabric) the game does not tell the mod who applied an effect. There, effects from mobs, potions and beacons share one stack, and separate stacks come only from `/effect give ... <stacks>` and other mods.

**Attributes.** Every mob and player has them. Change them with `/attribute` (Minecraft 1.16 and later), gear or other mods, for example:

```
/attribute @s effect_overload:harmful_effect_duration base set 0.5
```

| Attribute | Default | What it does |
| --- | --- | --- |
| `effect_overload:effect_avoidance` | 0 | chance from 0 to 1 to avoid a new stack of any effect |
| `effect_overload:harmful_effect_avoidance`, `beneficial_effect_avoidance`, `neutral_effect_avoidance` | 0 | the same for one kind of effect; rolled separately from the general chance |
| `effect_overload:effect_duration` | 1 | multiplies the duration of every new or refreshed stack, from 0 to 64; at 0 the stack is not added |
| `effect_overload:harmful_effect_duration`, `beneficial_effect_duration`, `neutral_effect_duration` | 1 | the same for one kind of effect; multiplied with the general one |

Refreshing a stack you already have is never avoided, so a beacon's effect does not flicker. The attributes only affect effects whose settings file allows it (`avoidable`, `duration_scaling`); every vanilla effect does.

![Settings](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-settings.webp)

Each effect has a settings file in the data: `data/<namespace>/effect_overload/effect/<effect>.json`. To change an effect, put a file with the same path into a data pack and write only the fields you want to change. For example, `data/minecraft/effect_overload/effect/poison.json` that limits Poison to 3 stacks:

```json
{
  "max_stacks": 3
}
```

| Field | What it does |
| --- | --- |
| `max_stacks` | the maximum number of stacks at once: a whole number, 1 or more, or `"unlimited"` (a negative number also means unlimited). Without this field the effect keeps one stack (this matters for effects from other mods) |
| `single_stack` | `true`: one stack only, every source refreshes it |
| `avoidable` | `true`: the avoidance attributes, Warding and Immunity can block the effect |
| `duration_scaling` | `true`: the duration attributes, Vulnerability, Potency, Dissipation and Cleansing change how long it lasts |
| `bypass_hurt_cooldown` | for damaging effects such as Poison and Wither. After a hit, a mob or player cannot be hurt again for half a second; `true` lets the extra stacks deal damage anyway. Without the field the general setting below decides |
| `strength` | only for the mod's five effects: how much one level changes its attribute. Defaults: Warding and Immunity `0.25` (+25% chance), Vulnerability and Potency `0.5` (1.5 times longer), Dissipation `-0.5` (half as long). For Vulnerability, Potency and Dissipation it must be greater than -1 |
| `replace` | `true`: ignore what lower data packs set for this effect and start again from the mod's own file |

A data pack only changes the fields it lists; the rest come from the mod's file or from lower data packs. Effects from other mods work as in vanilla until a data pack gives them a file.

General settings are in `config/effect_overload.json` (in the server folder, or in the game folder for single player). The file is created with the defaults on first start:

```json
{
  "stacks_bypass_hurt_cooldown": true,
  "cleansing_per_level": -0.03125
}
```

| Field | What it does |
| --- | --- |
| `stacks_bypass_hurt_cooldown` | the value of `bypass_hurt_cooldown` for effect files that do not set it. Default `true` |
| `cleansing_per_level` | Minecraft 1.20.6 and older: how much one level of Cleansing on one armour piece changes the duration of harmful effects, a number from -1 to 1. Default `-0.03125` (3.125% shorter). From 1.21 Cleansing is a data-pack enchantment: change `data/effect_overload/enchantment/cleansing.json` instead |

Run `/reload` to apply changes to the effect files and to the config. They apply to stacks added or refreshed after that. If a field has the wrong type or value, the server log shows a warning and only that field is ignored. If the config file cannot be read at all, the defaults are used.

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
