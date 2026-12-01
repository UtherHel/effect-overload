package dev.utherhel.effectoverload.client;

import dev.utherhel.effectoverload.LogText;
import dev.utherhel.effectoverload.network.StackPackets;
import dev.utherhel.effectoverload.stack.EffectStack;
import dev.utherhel.effectoverload.stack.StackHolder;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Applies the server's stack packets to the client's entities, on the client thread. The first packet also marks the
 * connection as one to a server with Effect Overload: only then are vanilla's effect packets dropped (on a server
 * without the mod they are all the client gets). The mark is weak, so a closed connection is not kept alive by it, and
 * a new connection starts unmarked.
 */
public final class ClientStacks {
    // written and read on the client thread only
    private static WeakReference<Object> modConnection = new WeakReference<>(null);

    private ClientStacks() {
    }

    /** Is {@code connection} (the client's packet listener) a connection to a server with Effect Overload? */
    public static boolean serverHasMod(Object connection) {
        return connection != null && connection == modConnection.get();
    }

    public static void handle(byte[] message) {
        StackPackets.Message m = StackPackets.Message.tryRead(message);
        if (m != null) handle(m);
    }

    public static void handle(StackPackets.Message m) {
        Minecraft mc = Minecraft.getInstance();
        Object connection = mc.getConnection();
        mc.execute(() -> {
            // only the connection the packet came on, if it is still the current one
            if (connection != null && connection == mc.getConnection() && modConnection.get() != connection) {
                modConnection = new WeakReference<>(connection);
            }
            if (mc.level == null) return;
            try {
                apply(mc, m);
            } catch (RuntimeException e) {
                StackPackets.warn("A stack update from the server for entity {} could not be applied and was ignored: {}. "
                    + "Its effects may show wrong on this client until the server sends them again.", m.entityId(),
                    LogText.reason(e));
                LogText.debug("the stack update that could not be applied", e);
            }
        });
    }

    private static void apply(Minecraft mc, StackPackets.Message m) {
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
            if (t == null) continue;
            try {
                EffectStack d = EffectStack.load(t);
                if (d != null) stacks.add(d);
            } catch (RuntimeException ex) {
                StackPackets.warn("A stack from the server for entity {} could not be read and was ignored: {}. This usually "
                    + "means that the client and the server have different versions of Effect Overload: install the same "
                    + "version on both.", m.entityId(), LogText.reason(ex));
                LogText.debug("the stack that could not be read", ex);
            }
        }
        if (m.all()) {
            holder.effectoverload$receiveAll(stacks);
        } else {
            for (EffectStack d : stacks) holder.effectoverload$receive(d);
        }
    }
}
