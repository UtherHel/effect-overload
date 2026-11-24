# Effect Overload: Minecraft versions

One source tree (`src/main`), one jar per variant `<mc>-<loader>`, built by Stonecutter (`settings.gradle.kts`).
Version-specific code sits in `//? if` blocks; `docs/VERSIONS.md` is the map of what exists and why.

## What can be built at all

| Range | Fabric | Forge | NeoForge | Why |
|---|---|---|---|---|
| 1.13.x | no | no | no | No Fabric for 1.13; Forge 1.13.2 has no Mixin, which the whole mod is built on; no Mojang mappings |
| 1.14.4 - 1.16.5 | possible | no | no | Mojang mappings start at 1.14.4; Forge before 1.17 needs ForgeGradle + MixinBootstrap, outside this toolchain |
| 1.17.1 - 1.20.1 | possible | possible (ModDevGradle `legacyforge`) | no | |
| 1.20.2 - 26.x | possible | no (ModDevGradle has no modern Forge) | possible | NeoForge took over from 1.20.2 |

## Variants

Status: **done** = builds and passes `python dev/mt.py all` (server scenes, headless client, mp); **planned** = not
added yet.

| Variant | Covers | Fabric | Forge | NeoForge |
|---|---|---|---|---|
| 1.20.1 | 1.20.1 | done | done | - |
| 1.20.4 | 1.20.4 | in progress | - | in progress |

## API changes the code follows

| Since | What | Where |
|---|---|---|
| 1.20.2 | custom payloads are `CustomPacketPayload`s handed over by the loader's networking API | `network/DosePackets`, `fabric/*Client`, `neoforge/NeoForgeNetwork` |
| 1.20.2 | effect attribute modifiers come from templates; `addAttributeModifiers(AttributeMap, int)` | `effect/ModifierEffect` (adds its own), per-dose ids on the `AttributeInstance` side (`DoseContext`) |
| 1.20.2 | `AttributeModifier` lost its name getter, `removeModifier(AttributeModifier)` | `DoseContext`, `AttributeInstanceMixin` |
| 1.20.3 | `MobEffectUtil.formatDuration` takes the tick rate | `client/DoseHud` |
| 1.20.4 (NeoForge) | `EffectCure` instead of curative items; `MobEffectEvent.Remove` takes the cure | `neoforge/*`, `mixin/neoforge/*` |
