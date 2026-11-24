# Effect Overload

Minecraft 1.14.4 - 26.3: Fabric (with Fabric API) 1.14.4 - 26.3, Forge 1.17.1 - 1.20.1, NeoForge 1.20.2 - 26.3.
Formerly **Effects Overhaul**. What differs between versions (sources before 1.17, the Cleansing enchantment as data
from 1.21, ...) is listed in [docs/VERSIONS.md](docs/VERSIONS.md).

Every source of a mob effect is its own **dose**. Two spiders poison you twice, two allies' Strength adds up, and each
dose wears off on its own. Whatever re-applies its own effect (a beacon, a potion you drink, a wither rose, the same
spider biting again) refreshes its dose the way vanilla does, so nothing piles up.

## Doses

- A dose belongs to the effect and to whoever applied it (`addEffect(instance, source)`). Effects without a source
  (potions, beacons, blocks, the console) share one **ambient** dose, exactly like vanilla.
- Doses of the same effect stack: each carries its own attribute modifiers (Speed from two sources is x1.2 x1.2), its own
  Absorption hearts, its own ticks. Extra doses of a damaging effect (Poison, Wither) hurt despite the 10-tick hurt
  cooldown that would otherwise swallow them (`doses_bypass_hurt_cooldown`).
- An entity carries at most `max_doses` doses of one effect (default 8). A new one beyond that refreshes the dose that
  ends first.
- Effects in the tag `#effect_overload:single_dose` never take more than one dose: Night Vision, Invisibility, Water Breathing,
  Fire Resistance, Glowing, Slow Falling, Conduit Power, Dolphin's Grace, Bad Omen, Hero of the Village, Darkness,
  Levitation, Saturation. Data packs can add more.
- The HUD and the inventory show one icon per effect and level with a count: `Poison x3` next to `Poison II`.
- `/effect give <targets> <effect> <seconds|infinite> <amplifier> <hideParticles> <doses>` gives several separate doses
  at once (1-256). Without `<doses>` the command behaves as in vanilla.
- Vanilla calls keep working for other mods: `getActiveEffects()` lists every dose, `getEffect` / `hasEffect` /
  `getActiveEffectsMap()` see the strongest dose of each effect, `removeEffect` and milk remove every dose. On Forge the
  `MobEffectEvent`s (`Added`, `Remove`, `Expired`, `Applicable`) fire per dose and effects that draw their own icons
  (`IClientMobEffectExtensions`) are drawn their way. `dev.utherhel.effectoverload.EffectOverloadApi` lists doses and adds a dose under
  an explicit key.
- Saves: the doses go into `effect_overload:doses`, and the strongest dose of each effect is also written as vanilla
  `ActiveEffects`, so a world opened without the mod keeps its effects. Worlds from before the mod (vanilla) and from
  Effects Overhaul are imported.

## Avoidance and duration

Attributes on every living entity:

| Attribute | Default | Meaning |
|---|---|---|
| `effect_overload:effect_avoidance` | 0 | chance (0-1) to shrug off a new dose of any effect |
| `effect_overload:harmful_effect_avoidance`, `beneficial_...`, `neutral_...` | 0 | the same for one category; both chances roll independently |
| `effect_overload:effect_duration` | 1 | multiplier on the duration of every new or refreshed dose (0-64; 0 drops it) |
| `effect_overload:harmful_effect_duration`, `beneficial_...`, `neutral_...` | 1 | the same for one category; multiplied with the general one |

Refreshing a dose you already have is never avoided (a beacon's effect does not flicker).

Effects (attribute changes per level):

| Effect | Type | Per level |
|---|---|---|
| Warding | beneficial | +25% to avoid harmful effects (IV: immune) |
| Immunity | beneficial | +25% to avoid any effect |
| Vulnerability | harmful | harmful effects last x1.5 |
| Potency | beneficial | beneficial effects last x1.5 |
| Dissipation | harmful | beneficial effects last x0.5 |

Duration effects multiply once per level: Dissipation II is x0.25, Potency II x2.25.

**Cleansing** (armour enchantment, I-IV): harmful effects last 3.125% shorter per level per piece; a full set of IV
halves them.

## Config

`config/effect_overload.json` (server side; written with the defaults on first start):

```json
{
  "max_doses": 8,
  "doses_bypass_hurt_cooldown": true
}
```

`max_doses: 1` gives vanilla stacking with the rest of the mod (attributes, effects, enchantment) still in place.

## Building and testing

One source tree for every version and loader (Stonecutter, `settings.gradle.kts`; the variants come from the template
matrix). Gradle runs on JDK 25; every variant compiles with JDK 17+ and `--release` for its Java version. Build one
loader per Gradle call (`gradlew :1.20.1-fabric:build :1.21.1-fabric:build ...`): mixing loaders in one call trips a
Fletching Table class loader clash. `python dev/mt.py test|client|mp <targets>` runs the self-test on a real dedicated
server and a headless client, see `dev/README.md`; the scenes are in
`src/main/java/dev/utherhel/effectoverload/selftest/`.
