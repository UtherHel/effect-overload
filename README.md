![Effect Overload](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/banner.webp)

<p align="center">
<a href="https://www.curseforge.com/minecraft/mc-mods/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/assets/main/buttons/curseforge.webp" alt="CurseForge" height="40"></a>
<a href="https://modrinth.com/mod/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/assets/main/buttons/modrinth.webp" alt="Modrinth" height="40"></a>
<a href="https://github.com/UtherHel/effect-overload"><img src="https://raw.githubusercontent.com/UtherHel/assets/main/buttons/github.webp" alt="GitHub" height="40"></a>
</p>

**Two spiders, two poisons.** Every source of a mob effect gets its own stack: two cave spiders poison you twice, two allies' Strength adds up, and each stack wears off on its own.

Minecraft 1.14.3 - 26.3: Fabric 1.14.3 - 26.3, Forge 1.17.1 - 26.3, NeoForge 1.20.4 - 26.3. Install it on the server and on every client.

![Features](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-features.webp)

- **One stack per source.** The same source applying again only refreshes its stack, as in vanilla; different sources add up, each with its own timer.
- **Sensible defaults:** most vanilla effects stack up to 8 times, Poison without a cap; Night Vision, Invisibility and similar keep one stack.
- **The HUD and the inventory show the count:** `Poison x3`.
- **Five new effects:** Warding, Immunity, Vulnerability, Potency and Dissipation, plus **Cleansing**, an armour enchantment that makes harmful effects wear off sooner.
- **Attributes** to avoid effects or change how long they last, for gear, mobs and other mods.
- **Safe for worlds:** a world opened without the mod keeps its effects.

![How to use](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-how-to-use.webp)

Install it and play. Get bitten by two cave spiders and the HUD shows `Poison x2`.

`/effect give` takes one more number, the count of stacks: `/effect give @s minecraft:poison 30 0 false 3` gives three stacks of Poison.

![Settings](https://raw.githubusercontent.com/UtherHel/effect-overload/main/docs/desc/title-settings.webp)

Each effect has a data-pack file, `data/<namespace>/effect_overload/effect/<effect>.json`. Put one into a data pack with only the fields you want to change, for example `data/minecraft/effect_overload/effect/poison.json`:

```json
{
  "max_stacks": 3
}
```

| Field | What it does |
| --- | --- |
| `max_stacks` | how many stacks at most: a whole number of at least 1, or `"unlimited"` (a negative number also means unlimited) |
| `single_stack` | `true`: one stack, every source refreshes it |
| `avoidable` | the avoidance attributes can stop it |
| `duration_scaling` | the duration attributes change how long it lasts |
| `bypass_hurt_cooldown` | `true`: extra stacks of a damaging effect (Poison, Wither) hurt despite the short pause after each hit; without the field the general setting decides |
| `strength` | the mod's own five effects only: a strength multiplier, how much one level of the effect changes its attribute; for Vulnerability, Potency and Dissipation (they multiply) it must be above -1 |
| `replace` | `true`: start again from the mod's own file and drop what lower data packs set |

Effects of other mods stay vanilla until a data pack gives them a file.

General settings are in `config/effect_overload.json` on the server (written with the defaults on first start):

| Field | What it does |
| --- | --- |
| `stacks_bypass_hurt_cooldown` | `true` (default): extra stacks of damaging effects hurt despite the pause after each hit, for effects whose file does not set `bypass_hurt_cooldown` |
| `cleansing_per_level` | up to Minecraft 1.20.6: how much each level of Cleansing on each armour piece changes the duration of harmful effects, a number from -1 to 1 (default -0.03125; from 1.21 Cleansing is a data-pack enchantment) |

A field of the wrong type or out of range is skipped with a warning in the server log; the rest of its file still applies. Changes to the data files and to this config apply after `/reload`, to new and refreshed stacks.

On Fabric before 1.17 Minecraft does not tell who applied an effect, so there effects stack only through `/effect give` and other mods.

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
