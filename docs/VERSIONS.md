# Effect Overload: Minecraft versions

One source tree (`src/main`), one jar per variant `<mc>-<loader>`, built by Stonecutter (`settings.gradle.kts`). The
variant list and the dependency versions come from the Stonecutter template matrix
(`C:\MCProjects\template.zip`, regenerated with `.mc-audit/eo_matrix.py`). Version-specific code sits in `//? if`
blocks; most of it is gathered in `Compat` (common) and `selftest/TestCompat` / `selftest/ClientCompat` (self-test), so
the rest of the mod works with plain `MobEffect` / `Attribute` values in every version.

## Variants (65)

**From 1.0.0 only Minecraft 1.20+ is built and published.** The variants for 1.14.3 - 1.19.4 (Fabric 1.14.4 - 1.19.4,
which also covered 1.14.3, and Forge 1.17.1 - 1.19.4; 29 jars) were removed from the matrix. The last tree that builds
them is the local tag `legacy-pre-1.20` (`2653cd6`); their `//? if` branches are still in the code but are no longer
compiled.

| Loader | Minecraft | Count |
|---|---|---|
| Fabric | 1.20, 1.20.1, 1.20.2, 1.20.3, 1.20.4, 1.20.5, 1.20.6, 1.21 - 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 | 24 |
| Forge | the Fabric list without 1.20.5 and 1.21.2 (Forge has no release for them) | 22 |
| NeoForge | 1.20.4, 1.20.6 (its jar is also declared for 1.20.5), 1.21 - 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 | 19 |

## What can be built

| Range | Fabric | Forge | NeoForge | Why |
|---|---|---|---|---|
| 1.20 - 1.20.1 | yes | yes (ModDevGradle `legacyforge`, `build.forge.gradle.kts`) | no | NeoForge starts at 1.20.2 |
| 1.20.2 - 26.x | yes | yes (ForgeGradle 7), except 1.20.5 and 1.21.2, for which Forge has no release | yes, except 1.20.2 / 1.20.3; 1.20.5 runs the 1.20.6 jar | ModDevGradle's `legacyforge` stops at Forge 1.20.1, so Forge 1.20.2+ builds with ForgeGradle 7 (`build.forgegradle.gradle.kts`; up to 1.20.4 reobfuscated to SRG by Renamer Gradle, with a Mixin refmap). NeoForge's 1.20.2 / 1.20.3 / 1.20.5 builds publish no ModDevGradle bundle. The 1.20.6 NeoForge jar passes the self-test on 1.20.5 (20.5.21-beta); the 1.20.4 jar does not load on 1.20.2 / 1.20.3 (their mods.toml needs `mandatory`, and they have no `EffectCure`) |

Every variant compiles with JDK 17+ (`--release` 17 / 21 / 25 by Minecraft version).

Before 1.0.0 (historical, tag `legacy-pre-1.20`; `--release` 8 / 16 there):

| Range | Fabric | Forge | NeoForge | Why |
|---|---|---|---|---|
| 1.13.x - 1.14.2 | no | no | no | No Mojang mappings before 1.14.4 to build against; the 1.14.4 jar does not work there (1.14 has no modular Fabric API, on 1.14.1 / 1.14.2 the stacks do not tick); Forge 1.13.2 has no Mixin, which the mod is built on |
| 1.14.3 | yes (the 1.14.4 jar) | no | no | No variant of its own; the 1.14.4 jar passes the self-test there |
| 1.14.4 - 1.16.5 | yes | no | no | Forge before 1.17 needs ForgeGradle + MixinBootstrap, outside this toolchain |
| 1.17.1 - 1.20.1 | yes | yes (ModDevGradle `legacyforge`) | no | |

## Tested variants

`python dev/mt.py <stage> <targets>`: `test` = dedicated server with every server scene, `client` = headless client
to the title screen (mixin audit), `mp` = server + client over the network with the client scenes.

### Release run 2026-12-02, commit `be83676` (stack_same_source)

All 65 jars rebuilt by `dev/fastbuild.py all` on that commit and checked to be newer than it before and after the dry
publish (local logs `ss-*.log`, summary `ss-status.txt`). The `test` stage now has the `same_source` and
`same_source_global` scenes of `stack_same_source`: 65 checks, 64 on 1.20 - 1.20.1, which have no
`absorption/absorption_cap` (no max absorption attribute before 1.20.2).

| Stage | Variants | Result |
|---|---|---|
| jar check (before and after the dry publish) | all 65 | PASS |
| `publishMods`, dry run | all 65 | 65/65 OK |
| `test` | all 65 (Fabric 24, Forge 22, NeoForge 19) | 65/65 PASS (65 checks on 1.20.2+, 64 on 1.20 - 1.20.1) |
| `client` (title screen, mixin audit) | Fabric 1.20.6, 1.21.11; Forge 1.20.1; NeoForge 1.20.4, 26.3 | 5/5 PASS (4 checks each) |
| `mp --case both` (server + client) | Fabric 1.20.4; Forge 26.3; NeoForge 1.20.6, 1.21.1 | 4/4 PASS (17 checks each) |
| `dev/cross.py test` | NeoForge 1.20.5 (the 1.20.6 jar on 20.5.21-beta) | PASS (65 checks) |
| `dev/cross.py mp` | NeoForge 1.20.5 (the 1.20.6 jar on 20.5.21-beta) | PASS (17 checks) |

Forge 1.21.9 and Forge 1.21 again did not exit the JVM after `stop` (`pool-N-thread-1`, not the mod's, see below);
`known_exit_hangs` matched it and both runs passed.

### Release run 2026-12-02, commit `27e6dcd` (the 65-variant matrix of 1.0.0, before `stack_same_source`)

All 65 jars rebuilt by `dev/fastbuild.py all` on that commit (local logs `v2-*.log`, summary `v2-status.txt`). The next
commit `2700036` changed only the README, the changelogs and the CurseForge description, none of which go into the jars.

| Stage | Variants | Result |
|---|---|---|
| jar check (before and after the dry publish) | all 65 | PASS |
| `publishMods`, dry run | all 65 | 65/65 OK |
| `test` | all 65 (Fabric 24, Forge 22, NeoForge 19) | 65/65 PASS (43 checks then on 1.20.2+, 42 on 1.20 - 1.20.1) |
| `client` (title screen, mixin audit) | Fabric 1.20.6, 1.21.11; Forge 1.20.1; NeoForge 1.20.4, 26.3 | 5/5 PASS (4 checks each) |
| `mp --case both` (server + client) | Fabric 1.20.4; Forge 26.3; NeoForge 1.20.6, 1.21.1 | 4/4 PASS (17 checks each) |
| `dev/cross.py test` | NeoForge 1.20.5 (the 1.20.6 jar on 20.5.21-beta) | PASS (43 checks then) |
| `dev/cross.py mp` | NeoForge 1.20.5 (the 1.20.6 jar; the 20.5.21-beta client was downloaded) | PASS (17 checks) |

Forge 1.21.9 (59.0.5, a bare server too) and once Forge 1.21 (51.0.33) did not exit the JVM after `stop`: an idle
non-daemon `pool-N-thread-1` stays, not created by the mod (it has no thread pools); `known_exit_hangs` matches it and
the harness ends the process, the world is saved.

### Release run 2026-12-01, commit `2653cd6` (the 94-variant matrix, before the variants below 1.20 were dropped)

All 94 jars rebuilt by `dev/fastbuild.py all` on that commit and checked to be newer than it before the runs
(local logs `rc-*.log`, summary `rc-status.txt`).

| Stage | Variants | Result |
|---|---|---|
| `test` | all 94 (65 of them are the current matrix: Fabric 24, Forge 22, NeoForge 19) | 94/94 PASS (42-43 checks each) |
| `client` (title screen, mixin audit) | Fabric 1.16.5, 1.21.11; Forge 1.20.1; NeoForge 1.20.4, 26.3 | 5/5 PASS (4 checks each) |
| `mp --case both` (server + client) | Fabric 1.20.4; Forge 26.3; NeoForge 1.20.6, 1.21.1 | 4/4 PASS (17 checks each) |
| `dev/cross.py test` | 1.14.3 (the 1.14.4 Fabric jar), NeoForge 1.20.5 (the 1.20.6 jar on 20.5.21-beta) | 2/2 PASS (42 and 43 checks) |
| `dev/cross.py mp` | - | not run: no cached 1.14.3 / 1.20.5 client, it would have to download |

### Earlier runs (historical: older commits, including the variants dropped in 1.0.0)

Latest run then (all 74 variants build):

| Stage | Variants | Result |
|---|---|---|
| `test` | all 74 | PASS (34-35 checks each) |
| `mp` (server + client) | Fabric 1.14.4, 1.16.1, 1.16.5, 1.17.1, 1.18.2, 1.19.4, 1.20.1, 1.21.1, 1.21.11, 26.1, 26.2, 26.3; Forge 1.17.1, 1.18.2, 1.19.2, 1.19.3, 1.20.1; NeoForge 1.21.1, 1.21.11, 26.2, 26.3 | PASS (17 checks each) |
| `test`, Forge 1.20.2 - 26.3 (ForgeGradle 7, 20 variants, 26.11.2026) | all 20 | PASS (43 checks; 26.1 - 26.1.2 failed only the harness's `boot/mod_loaded` until it learnt Forge 26's static `ModList`, re-checked on 26.2 / 26.3). Forge 1.21.9 itself does not exit after `stop` (a bare server too): `known_exit_hangs` |
| `mp` (server + client), Forge 1.20.2, 1.21.1 | 2 | PASS (17 checks each) |
| `client` (title screen, mixin audit) | Fabric 1.14.4, 1.16.5, 1.18.2, 1.21.11; Forge 1.17.1, 1.19.2, 1.20.1; NeoForge 1.21.1, 1.21.11 | PASS (4 checks each) |

The HUD and inventory stack count was checked by eye on the `mp --visible` screenshots (`out/shots/hud_two_stacks.png`,
`inventory_two_stacks.png`): Fabric 1.16.5 (xN on the icon), 1.18.2, 26.3; Forge 1.20.1; NeoForge 1.21.11 ("Speed x2" in the
name, xN on the HUD icon).

Harness notes for the old clients (historical, variants dropped in 1.0.0): before 1.20 the client connects from the title screen (`-Dmodtest.join`), since
`--server` connects while the resources still load (1.14.4 and 1.18.2 crashed in the world renderer); 1.16.4-1.16.5 get unreachable Mojang API hosts, so the offline
test account may join servers.

## Behaviour that differs by version

Notes about versions before 1.20 describe the legacy variants (tag `legacy-pre-1.20`); their code is kept but not built.

- **Up to 1.16** vanilla passes no source to `addEffect`: every effect vanilla applies is the ambient stack there.
  `EffectOverloadApi.addStack` and `/effect give ... <stacks>` still give separate stacks.
- The per-effect data files are read from the server's data by the mod itself in every version. Effects that only some
  versions have (Darkness from 1.19, the trial and omen effects from 1.20.5/1.21) simply find no file elsewhere. Up to 1.15 `/reload` refills the same
  resource manager, so a hook on `reloadResources` marks the settings stale; from 1.16 every reload makes a new one.
- **Up to 1.20.6** Cleansing is a code enchantment that keeps one modifier per armour slot; **from 1.21** it is data
  (`data/effect_overload/enchantment/cleansing.json`, an attribute effect vanilla applies).
- **Up to 1.17** the inventory list is always wide and has no name hook: the stack count is drawn on the icon. From
  1.18 the count is part of the effect's name (and on compact icons). From 1.21.11 the inventory list has a new layout;
  the count is in the name only.
- The HUD and the inventory are drawn by vanilla (and Forge / NeoForge's patches of it) in every version: while one
  of these lists is drawn, `getActiveEffects()` returns one instance per stack group (`StackView`).

## API changes the code follows

Rows before 1.20 are the code paths of the legacy variants (tag `legacy-pre-1.20`), kept in `//? if` blocks but no
longer compiled.

| Since | What | Where |
|---|---|---|
| 1.15 | `MobEffectInstance.tick` takes the update callback | `Compat.tick` |
| 1.16 | attribute registry, `createLivingAttributes`, `AttributeMap`, permanent/transient modifiers, `PoseStack` GUI | `EffectOverloadAttributes`, `ModifierEffect`, `AttributeInstanceMixin`, `LivingEntityContentMixin`, `StackHud` |
| 1.16 | the server's data resources sit in `ServerResources` without a getter (1.17: `getResourceManager()`) | `Compat.serverResources`, `MinecraftServerAccessor` |
| 1.17 | `addEffect` / `forceAddEffect` / `onEffectAdded/Updated` take the source; marker entities | `LivingEntityMixin`, `Compat.addEffect`, `TestCompat` |
| 1.18 | inventory list on the right with compact icons, `getEffectName`; slf4j logger; world bottom at -64 | `StackHud`, `EffectRenderingInventoryScreenMixin`, `EffectOverload` |
| 1.19 | `getResourceStack` / `Resource.open()` (was `getResources` / `getInputStream`); `Component.translatable/literal`; Forge `MobEffectEvent` (was `PotionEvent`), `IClientMobEffectExtensions` | `Compat.text`, `forge/*` |
| 1.19.3 | `BuiltInRegistries` (frozen after bootstrap), `ResourceArgument`, command build context | `Compat.EFFECTS`..., `BuiltInRegistriesMixin`, `EffectCommand` |
| 1.19.4 | infinite effects | `Compat.infinite`, `EffectCommand` |
| 1.20 | `Entity.level()`, `GuiGraphics`, `sendSuccess(Supplier)` | `Compat.level`, `StackHud`, `EffectCommand` |
| 1.20.2 | custom payloads through the loader's networking API; snake_case NBT; `onEffectStarted`; Forge's `ChannelBuilder` channels, which also build the server's packets (Forge does not encode a custom payload it does not know) | `network/StackPackets`, `fabric/*Client`, `neoforge/NeoForgeNetwork`, `forge/ForgeNetwork`, `EffectOverloadPlatform.stackPacket` |
| 1.20.5 | `Holder<MobEffect>` / `Holder<Attribute>`, effect NBT by codec, renamed modifier operations, enchantment definitions; Forge drops curative items (milk calls `removeAllEffects`) and runs on Mojang's names | `Compat.ref/effect/save/load`, Stonecutter replacements, `Cleansing`, `mixin/forge/LivingEntityForgeMixin` (up to 1.20.4) |
| 1.21 | `AttributeModifier` ids are resource locations; data-driven enchantments | `StackContext`, `ModifierEffect`, `Cleansing`, `cleansing.json` |
| 1.21.2 | `onEffectsRemoved`, `EffectsInInventory`, `EntitySpawnReason`; NeoForge dropped effect cures | `LivingEntityMixin`, `EffectsInInventoryMixin`, `neoforge/*` |
| 1.21.5 | `tickServer` / `tickClient`, `Optional` NBT getters, `MobEffects.SPEED` / `STRENGTH` | `Compat.tick`, `Compat.string/list`, Stonecutter replacements |
| 1.21.6 | `ValueOutput` / `ValueInput` saving, deferred GUI (no z); Forge's EventBus 7 (one bus per event: `MobEffectEvent.Added.BUS`) | `LivingEntityMixin`, `StackHud`, `forge/EffectOverloadForge` |
| 1.21.9 | `sendToTrackingPlayersAndSelf` | `Compat.broadcast` |
| 1.21.11 | `Identifier`, permission checks, new inventory layout | Stonecutter replacement, `EffectCommand`, `EffectsInInventoryMixin` |
| 26.1 | `GuiGraphicsExtractor` / `extract*`, Fabric's `clientboundPlay()` | Stonecutter replacement, `GuiMixin`, `EffectOverloadFabric` |
| 26.2 | the HUD is `Hud` (was `Gui`) | `GuiMixin` |
| 26.3 | `isInstantaneous`, the hurt cooldown is `damageCooldownTime` | Stonecutter replacement, `Compat.invulnerableTime` |