# Effect Overload

Minecraft 1.14.4 - 26.3: Fabric (with Fabric API) 1.14.4 - 26.3, Forge 1.17.1 - 1.20.1, NeoForge 1.20.2 - 26.3.
Formerly **Effects Overhaul**. What differs between versions (sources before 1.17, the Cleansing enchantment as data
from 1.21, ...) is listed in [docs/VERSIONS.md](docs/VERSIONS.md).

Every source of a mob effect is its own **stack**. Two spiders poison you twice, two allies' Strength adds up, and each
stack wears off on its own. Whatever re-applies its own effect (a beacon, a potion you drink, a wither rose, the same
spider biting again) refreshes its stack the way vanilla does, so nothing piles up.

## Stacks

- A stack belongs to the effect and to whoever applied it (`addEffect(instance, source)`). Effects without a source
  (potions, beacons, blocks, the console) share one **ambient** stack, exactly like vanilla.
- Stacks of the same effect add up: each carries its own attribute modifiers (Speed from two sources is x1.2 x1.2), its own
  Absorption hearts, its own ticks. Extra stacks of a damaging effect (Poison, Wither) hurt despite the 10-tick hurt
  cooldown that would otherwise swallow them (`stacks_bypass_hurt_cooldown`).
- An entity carries at most `max_stacks` stacks of one effect (its file's `max_stacks`: 8 for most vanilla effects, unlimited for Poison). A new one
  beyond that refreshes the stack that ends first.
- Effects whose file sets `single_stack` never take more than one stack (Night Vision, Invisibility, Water
  Breathing and the other effects whose level is all that matters, the omens and Hero of the Village); effects
  without a file stay vanilla.
- The HUD and the inventory show one icon per effect and level with a count: `Poison x3` next to `Poison II`.
- `/effect give <targets> <effect> <seconds|infinite> <amplifier> <hideParticles> <stacks>` gives several separate stacks
  at once (1-256). Without `<stacks>` the command behaves as in vanilla.
- Vanilla calls keep working for other mods: `getActiveEffects()` lists every stack, `getEffect` / `hasEffect` /
  `getActiveEffectsMap()` see the strongest stack of each effect, `removeEffect` and milk remove every stack. On Forge the
  `MobEffectEvent`s (`Added`, `Remove`, `Expired`, `Applicable`) fire per stack and effects that draw their own icons
  (`IClientMobEffectExtensions`) are drawn their way. `dev.utherhel.effectoverload.EffectOverloadApi` lists stacks and adds a stack under
  an explicit key.
- Saves: the stacks go into `effect_overload:stacks`, and the strongest stack of each effect is also written as vanilla
  `ActiveEffects`, so a world opened without the mod keeps its effects. Worlds from before the mod (vanilla) and from
  Effects Overhaul are imported.

## Avoidance and duration

Attributes on every living entity:

| Attribute | Default | Meaning |
|---|---|---|
| `effect_overload:effect_avoidance` | 0 | chance (0-1) to shrug off a new stack of any effect |
| `effect_overload:harmful_effect_avoidance`, `beneficial_...`, `neutral_...` | 0 | the same for one category; both chances roll independently |
| `effect_overload:effect_duration` | 1 | multiplier on the duration of every new or refreshed stack (0-64; 0 drops it) |
| `effect_overload:harmful_effect_duration`, `beneficial_...`, `neutral_...` | 1 | the same for one category; multiplied with the general one |

Refreshing a stack you already have is never avoided (a beacon's effect does not flicker). Effects set as not
`avoidable` are never avoided, effects without `duration_scaling` keep their duration.

Effects (attribute changes per level):

| Effect | Type | Per level |
|---|---|---|
| Warding | beneficial | +25% to avoid harmful effects (IV: immune) |
| Immunity | beneficial | +25% to avoid any effect |
| Vulnerability | harmful | harmful effects last x1.5 |
| Potency | beneficial | beneficial effects last x1.5 |
| Dissipation | harmful | beneficial effects last x0.5 |

Duration effects multiply once per level: Dissipation II is x0.25, Potency II x2.25. The per-level values are
`strength` in the effects' files.

**Cleansing** (armour enchantment, I-IV): harmful effects last 3.125% shorter per level per piece; a full set of IV
halves them (`cleansing_per_level` up to 1.20.6; from 1.21 the enchantment itself is data,
`data/effect_overload/enchantment/cleansing.json`).

## Settings

**General parameters**: `config/effect_overload.json` on the server, written with the defaults on the first start,
read again on every `/reload`:

```json
{
  "stacks_bypass_hurt_cooldown": true,
  "cleansing_per_level": -0.03125
}
```

| Field | Default | Meaning |
|---|---|---|
| `stacks_bypass_hurt_cooldown` | true | extra stacks of damaging effects hurt despite the 10-tick hurt cooldown (for effects whose file does not set `bypass_hurt_cooldown`) |
| `cleansing_per_level` | -0.03125 | Cleansing up to 1.20.6: harmful duration change per level per piece (from 1.21 the enchantment is data, `data/effect_overload/enchantment/cleansing.json`) |

**Each effect**: one data file per effect, `data/<effect namespace>/effect_overload/effect/<effect path>.json`, e.g.
`data/minecraft/effect_overload/effect/poison.json` for Poison. The mod ships one for every vanilla effect (all
versions' effects, up to 26.x) and for its own five; a data pack (`world/datapacks/<pack>/`) overrides them field by
field. **An effect without a file behaves as in vanilla**: one stack per effect, no avoidance, no duration change, the
hurt cooldown applies. That is where effects of other mods start; a data pack gives them a file to opt in.

```json
{
  "max_stacks": 8,
  "avoidable": true,
  "duration_scaling": true
}
```

| Field | Left out | Meaning |
|---|---|---|
| `max_stacks` | 1 (vanilla) | stacks of this effect an entity can carry: a number, or `"unlimited"` for no cap (the mod's `poison.json`) |
| `single_stack` | from `max_stacks` | true: one stack only, every source refreshes it (the mod's files: Night Vision, Invisibility, Water Breathing, Fire Resistance, Glowing, Slow Falling, Conduit Power, Dolphin's Grace, Bad Omen, Trial Omen, Raid Omen, Hero of the Village, Darkness, Levitation, Saturation, Breath of the Nautilus) |
| `avoidable` | false (vanilla) | the avoidance attributes can stop it |
| `duration_scaling` | false (vanilla) | the duration attributes change how long it lasts |
| `bypass_hurt_cooldown` | the general parameter | extra stacks hurt despite the hurt cooldown |
| `strength` | the mod's value | the mod's five effects only: the change per level (Warding and Immunity 0.25, Vulnerability and Potency 0.5, Dissipation -0.5) |

The mod's own file comes first, then every pack's copy, lowest pack first (the mod's copy always counts first, whichever
order a loader puts the packs in): a field a pack sets wins, `"replace": true` goes back to the mod's file. The mod
reads the files itself, the same way in every Minecraft version. Changed values apply to new and refreshed stacks;
stacks already running keep theirs until then. The server decides; clients only show what it sends.

## Building and testing

Fast build of the jars only, into `build/fast/`: `fastbuild` (the active Stonecutter version), `fastbuild
1.20.1-fabric,1.21.*`, `fastbuild all`; `--online` lets Gradle download, `--stop` stops its daemons. It runs
`:<variant>:fastJar` (no sources jar, no checks) offline with the build cache, one call and one warm daemon per loader
(see `dev/fastbuild.py`).

One source tree for every version and loader (Stonecutter, `settings.gradle.kts`; the variants come from the template
matrix). Gradle runs on JDK 25; every variant compiles with JDK 17+ and `--release` for its Java version. Build one
loader per Gradle call (`gradlew :1.20.1-fabric:build :1.21.1-fabric:build ...`): mixing loaders in one call trips a
Fletching Table class loader clash. `python dev/mt.py test|client|mp <targets>` runs the self-test on a real dedicated
server and a headless client, see `dev/README.md`; the scenes are in
`src/main/java/dev/utherhel/effectoverload/selftest/`.
