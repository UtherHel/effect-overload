package dev.utherhel.effectoverload.client;

import dev.utherhel.effectoverload.dose.Dose;
import dev.utherhel.effectoverload.dose.DoseHolder;
import dev.utherhel.effectoverload.network.DosePackets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Applies the server's dose packets to the client's entities, on the client thread. The first packet also marks the
 * connection as one to a server with Effect Overload: only then are vanilla's effect packets dropped (on a server
 * without the mod they are all the client gets).
 */
public final class ClientDoses {
    private static volatile Object modConnection;

    private ClientDoses() {
    }

    /** Is {@code connection} (the client's packet listener) a connection to a server with Effect Overload? */
    public static boolean serverHasMod(Object connection) {
        return connection != null && connection == modConnection;
    }

    public static void handle(byte[] message) {
        handle(DosePackets.Message.read(message));
    }

    public static void handle(DosePackets.Message m) {
        Minecraft mc = Minecraft.getInstance();
        modConnection = mc.getConnection();
        mc.execute(() -> {
            if (mc.level == null) return;
            Entity e = mc.level.getEntity(m.entityId());
            if (!(e instanceof LivingEntity)) return;
            LivingEntity living = (LivingEntity) e;
            DoseHolder holder = DoseHolder.of(living);
            if (m.removed() != null) {
                holder.effectoverload$forget(m.removed());
                return;
            }
            List<Dose> doses = new ArrayList<>(m.doses().size());
            for (CompoundTag t : m.doses()) {
                Dose d = t == null ? null : Dose.load(t);
                if (d != null) doses.add(d);
            }
            if (m.all()) {
                holder.effectoverload$receiveAll(doses);
            } else {
                for (Dose d : doses) holder.effectoverload$receive(d);
            }
        });
    }
}
