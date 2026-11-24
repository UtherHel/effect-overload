package dev.utherhel.effectoverload.client;

import dev.utherhel.effectoverload.dose.Dose;
import dev.utherhel.effectoverload.dose.DoseHolder;
import dev.utherhel.effectoverload.network.DosePackets;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Applies the server's dose packets to the client's entities, on the client thread. */
@Environment(EnvType.CLIENT)
public final class ClientDoses {
    private ClientDoses() {
    }

    public static void handle(DosePackets.Message m) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.level == null) return;
            Entity e = mc.level.getEntity(m.entityId());
            if (!(e instanceof LivingEntity living)) return;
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
            if (m.type().equals(DosePackets.ALL)) {
                holder.effectoverload$receiveAll(doses);
            } else {
                for (Dose d : doses) holder.effectoverload$receive(d);
            }
        });
    }
}
