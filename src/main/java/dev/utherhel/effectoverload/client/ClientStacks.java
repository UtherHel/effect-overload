package dev.utherhel.effectoverload.client;

import dev.utherhel.effectoverload.stack.EffectStack;
import dev.utherhel.effectoverload.stack.StackHolder;
import dev.utherhel.effectoverload.network.StackPackets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Applies the server's stack packets to the client's entities, on the client thread. The first packet also marks the
 * connection as one to a server with Effect Overload: only then are vanilla's effect packets dropped (on a server
 * without the mod they are all the client gets).
 */
public final class ClientStacks {
    private static volatile Object modConnection;

    private ClientStacks() {
    }

    /** Is {@code connection} (the client's packet listener) a connection to a server with Effect Overload? */
    public static boolean serverHasMod(Object connection) {
        return connection != null && connection == modConnection;
    }

    public static void handle(byte[] message) {
        handle(StackPackets.Message.read(message));
    }

    public static void handle(StackPackets.Message m) {
        Minecraft mc = Minecraft.getInstance();
        modConnection = mc.getConnection();
        mc.execute(() -> {
            if (mc.level == null) return;
            Entity e = mc.level.getEntity(m.entityId());
            if (!(e instanceof LivingEntity)) return;
            LivingEntity living = (LivingEntity) e;
            StackHolder holder = StackHolder.of(living);
            if (m.removed() != null) {
                holder.effectoverload$forget(m.removed());
                return;
            }
            List<EffectStack> stacks = new ArrayList<>(m.stacks().size());
            for (CompoundTag t : m.stacks()) {
                EffectStack d = t == null ? null : EffectStack.load(t);
                if (d != null) stacks.add(d);
            }
            if (m.all()) {
                holder.effectoverload$receiveAll(stacks);
            } else {
                for (EffectStack d : stacks) holder.effectoverload$receive(d);
            }
        });
    }
}
