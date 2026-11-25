package dev.utherhel.effectoverload.selftest;

import dev.utherhel.effectoverload.EffectOverloadApi;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;

/**
 * Client scenes of EffectOverload (client-only class). In the world of a dedicated server the server gives the player two
 * doses of Speed, sends the player to the Nether and back (the client gets a new local player each time) and then
 * clears them: the client has to show both doses all along and none at the end. On a server without Effect Overload the
 * client gives itself an effect by command and has to see vanilla's effect packets applied.
 */
final class ClientScenarios {
    private ClientScenarios() {
    }

    static void title(Script<Minecraft> s) {
    }

    private static int speedDoses(Minecraft mc) {
        return mc.player == null ? -1 : EffectOverloadApi.count(mc.player, TestCompat.effect(MobEffects.MOVEMENT_SPEED));
    }

    static void client(Script<Minecraft> s) {
        if (!ClientSelfTest.serverMod()) {
            // a server without Effect Overload: vanilla's effect packets must still reach the player
            if (s.scene("vanilla_server")) {
                s.run(mc -> ClientCompat.command(mc, "effect give @s minecraft:speed 60 1"))
                    .eventually("vanilla_effect_shown", 20 * 15, mc -> mc.player.hasEffect(MobEffects.MOVEMENT_SPEED)
                        && speedDoses(mc) == 1 ? null : "speed on the client: " + mc.player.getActiveEffects())
                    .run(mc -> ClientCompat.command(mc, "effect clear @s"))
                    .eventually("vanilla_effect_removed", 20 * 15, mc -> !mc.player.hasEffect(MobEffects.MOVEMENT_SPEED)
                        && speedDoses(mc) == 0 ? null : "speed still on the client: " + mc.player.getActiveEffects());
            }
            return;
        }
        if (s.scene("client_doses")) {
            s.eventually("two_doses_arrive", 20 * 30, mc -> speedDoses(mc) == 2 ? null : "speed doses on the client: " + speedDoses(mc))
                .check("vanilla_view", mc -> mc.player.hasEffect(MobEffects.MOVEMENT_SPEED)
                    && mc.player.getActiveEffects().size() == 2 ? null : "hasEffect / getActiveEffects disagree: " + mc.player.getActiveEffects())
                .eventually("in_the_nether", 20 * 20, mc -> mc.level != null && TestCompat.dimension(mc.level).equals("minecraft:the_nether")
                    && speedDoses(mc) == 2 ? null : "dimension " + (mc.level == null ? null : TestCompat.dimension(mc.level))
                    + ", speed doses " + speedDoses(mc))
                .eventually("back_in_the_overworld", 20 * 20, mc -> mc.level != null && TestCompat.dimension(mc.level).equals("minecraft:overworld")
                    && speedDoses(mc) == 2 ? null : "dimension " + (mc.level == null ? null : TestCompat.dimension(mc.level))
                    + ", speed doses " + speedDoses(mc))
                // screenshots for a look at the dose count (--visible only; a headless client still opens the screen)
                .waitTicks(20)
                .run(mc -> ClientSelfTest.shot(mc, "hud_two_doses"))
                .waitTicks(100) // the advancement toast of the Nether trip covers the inventory's effect list
                .run(mc -> ClientCompat.setScreen(mc, new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)))
                .waitTicks(10)
                .run(mc -> ClientSelfTest.shot(mc, "inventory_two_doses"))
                .run(mc -> ClientCompat.setScreen(mc, null))
                .eventually("cleared", 20 * 20, mc -> speedDoses(mc) == 0 ? null : "speed doses left: " + speedDoses(mc));
        }
    }
}
