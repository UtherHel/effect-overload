package dev.utherhel.effectoverload.forge;

//? if forge && <1.19.3 {
/*import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.EffectOverload;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
//? if >=1.19 {
import net.minecraftforge.registries.RegisterEvent;
//?} else {
/^import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.registries.IForgeRegistryEntry;
^///?}

// Forge before 1.19.3 locks the vanilla registries outside its registry events: the content created during vanilla's
// bootstrap (Compat.PENDING) is registered here, attributes first (the effects refer to them).
final class ForgeRegistration {
    private ForgeRegistration() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void register(IEventBus modBus) {
        //? if >=1.19 {
        modBus.addListener((RegisterEvent event) -> {
            EffectOverload.registerContent();
            for (Object[] e : Compat.PENDING) {
                Registry registry = (Registry) e[0];
                if (!event.getRegistryKey().equals(registry.key())) continue;
                Object value = e[2];
                event.register(registry.key(), (ResourceLocation) e[1], () -> value);
            }
        });
        //?} else {
        /^modBus.addGenericListener(Attribute.class, (RegistryEvent.Register<Attribute> event) -> register(event, Compat.ATTRIBUTES));
        modBus.addGenericListener(MobEffect.class, (RegistryEvent.Register<MobEffect> event) -> register(event, Compat.EFFECTS));
        modBus.addGenericListener(Enchantment.class, (RegistryEvent.Register<Enchantment> event) -> register(event, Compat.ENCHANTMENTS));
        ^///?}
    }

    //? if <1.19 {
    /^@SuppressWarnings({"unchecked", "rawtypes"})
    private static void register(RegistryEvent.Register event, Registry<?> registry) {
        EffectOverload.registerContent();
        for (Object[] e : Compat.PENDING) {
            if (e[0] != registry) continue;
            IForgeRegistryEntry value = (IForgeRegistryEntry) e[2];
            if (value.getRegistryName() == null) value.setRegistryName((ResourceLocation) e[1]);
            event.getRegistry().register(value);
        }
    }
    ^///?}
}
*///?}
