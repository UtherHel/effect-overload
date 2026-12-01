# Effect Overload: Minecraft versions

One source tree (`src/main`), one jar per variant `<mc>-<loader>`, built by Stonecutter (`settings.gradle.kts`). The
variant list and the dependency versions come from the Stonecutter template matrix
(`C:\MCProjects\template.zip`, regenerated with `.mc-audit/eo_matrix.py`). Version-specific code sits in `//? if`
blocks; most of it is gathered in `Compat` (common) and `selftest/TestCompat` / `selftest/ClientCompat` (self-test), so
the rest of the mod works with plain `MobEffect` / `Attribute` values in every version.

## What can be built at all

| Range | Fabric | Forge | NeoForge | Why |
|---|---|---|---|---|
| 1.13.x - 1.14.2 | no | no | no | No Mojang mappings before 1.14.4 to build against; the 1.14.4 jar does not work there (1.14 has no modular Fabric API, on 1.14.1 / 1.14.2 the stacks do not tick); Forge 1.13.2 has no Mixin, which the mod is built on |
| 1.14.3 | yes (the 1.14.4 jar) | no | no | No variant of its own; the 1.14.4 jar passes the self-test there |
| 1.14.4 - 1.16.5 | yes | no | no | Forge before 1.17 needs ForgeGradle + MixinBootstrap, outside this toolchain |
| 1.17.1 - 1.20.1 | yes | yes (ModDevGradle `legacyforge`) | no | |
| 1.20.2 - 26.x | yes | yes (ForgeGradle 7), except 1.20.5 and 1.21.2, for which Forge has no release | yes, except 1.20.2 / 1.20.3; 1.20.5 runs the 1.20.6 jar | ModDevGradle's `legacyforge` stops at Forge 1.20.1, so Forge 1.20.2+ builds with ForgeGradle 7 (`build.forgegradle.gradle.kts`; up to 1.20.4 reobfuscated to SRG by Renamer Gradle, with a Mixin refmap). NeoForge's 1.20.2 / 1.20.3 / 1.20.5 builds publish no ModDevGradle bundle. The 1.20.6 NeoForge jar passes the self-test on 1.20.5 (20.5.21-beta); the 1.20.4 jar does not load on 1.20.2 / 1.20.3 (their mods.toml needs `mandatory`, and they have no `EffectCure`) |

Every variant compiles with JDK 17+ (`--release` 8 / 16 / 17 / 21 / 25 by Minecraft version), so no JDK 8 or 16 has
to be installed.

## Tested variants

`python dev/mt.py <stage> <targets>`: `test` = dedicated server with every server scene, `client` = headless client
to the title screen (mixin audit), `mp` = server + client over the network with the client scenes.

Latest run (all 74 variants build):

**Before a release:** these results come from earlier commits, and no single run covered all 94 variants of the
current tree. Run the whole matrix once on the release commit: `test` on every variant (`python dev/mt.py all --build`)
and `python dev/cross.py test` for 1.14.3 / NeoForge 1.20.5, and record the result here.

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

Harness notes for the old clients: before 1.20 the client connects from the title screen (`-Dmodtest.join`), since
`--server` connects while the resources still load (1.14.4 and 1.18.2 crashed in the world renderer); 1.16.4-1.16.5 get unreachable Mojang API hosts, so the offline
test account may join servers.

## Behaviour that differs by version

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
