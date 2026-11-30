package dev.utherhel.effectoverload.selftest;

import dev.utherhel.effectoverload.EffectOverloadApi;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;

/**
 * Client scenes of EffectOverload (client-only class). In the world of a dedicated server the server gives the player two
 * stacks of Speed, sends the player to the Nether and back (the client gets a new local player each time) and then
 * clears them: the client has to show both stacks all along and none at the end. On a server without Effect Overload the
 * client gives itself an effect by command and has to see vanilla's effect packets applied.
 */
final class ClientScenarios {
    private ClientScenarios() {
    }

    static void title(Script<Minecraft> s) {
    }

    private static int speedStacks(Minecraft mc) {
        return mc.player == null ? -1 : EffectOverloadApi.count(mc.player, TestCompat.effect(MobEffects.MOVEMENT_SPEED));
    }

    static void client(Script<Minecraft> s) {
        if (!ClientSelfTest.serverMod()) {
            // a server without Effect Overload: vanilla's effect packets must still reach the player
            if (s.scene("vanilla_server")) {
                s.run(mc -> ClientCompat.command(mc, "effect give @s minecraft:speed 60 1"))
                    .eventually("vanilla_effect_shown", 20 * 15, mc -> mc.player.hasEffect(MobEffects.MOVEMENT_SPEED)
                        && speedStacks(mc) == 1 ? null : "speed on the client: " + mc.player.getActiveEffects())
                    .run(mc -> ClientCompat.command(mc, "effect clear @s"))
                    .eventually("vanilla_effect_removed", 20 * 15, mc -> !mc.player.hasEffect(MobEffects.MOVEMENT_SPEED)
                        && speedStacks(mc) == 0 ? null : "speed still on the client: " + mc.player.getActiveEffects());
            }
            return;
        }
        if (s.scene("client_stacks")) {
            s.eventually("two_stacks_arrive", 20 * 30, mc -> speedStacks(mc) == 2 ? null : "speed stacks on the client: " + speedStacks(mc))
                .check("vanilla_view", mc -> mc.player.hasEffect(MobEffects.MOVEMENT_SPEED)
                    && mc.player.getActiveEffects().size() == 2 ? null : "hasEffect / getActiveEffects disagree: " + mc.player.getActiveEffects())
                .eventually("in_the_nether", 20 * 20, mc -> mc.level != null && TestCompat.dimension(mc.level).equals("minecraft:the_nether")
                    && speedStacks(mc) == 2 ? null : "dimension " + (mc.level == null ? null : TestCompat.dimension(mc.level))
                    + ", speed stacks " + speedStacks(mc))
                .eventually("back_in_the_overworld", 20 * 20, mc -> mc.level != null && TestCompat.dimension(mc.level).equals("minecraft:overworld")
                    && speedStacks(mc) == 2 ? null : "dimension " + (mc.level == null ? null : TestCompat.dimension(mc.level))
                    + ", speed stacks " + speedStacks(mc))
                // screenshots for a look at the stack count (--visible only; a headless client still opens the screen)
                .waitTicks(20)
                .run(mc -> ClientSelfTest.shot(mc, "hud_two_stacks"))
                .waitTicks(100) // the advancement toast of the Nether trip covers the inventory's effect list
                .run(mc -> ClientCompat.setScreen(mc, new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)))
                .waitTicks(10)
                .run(mc -> ClientSelfTest.shot(mc, "inventory_two_stacks"))
                .run(mc -> ClientCompat.setScreen(mc, null))
                .eventually("cleared", 20 * 20, mc -> speedStacks(mc) == 0 ? null : "speed stacks left: " + speedStacks(mc));
        }
    }
}
