package dev.utherhel.effectoverload.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Applies the self-test mixins (SelfTest*: the server and client tick hooks of the dev self-test, see dev/README.md)
 * only when -Deffect_overload.selftest is set, so in normal play they are not woven into the game at all. Every other
 * mixin of effect_overload.mixins.json applies as without a plugin.
 *
 * Plain Mixin API with the same signatures in every Mixin 0.8.x the variants run on (Fabric, Forge, NeoForge), so the
 * class needs no version-specific code.
 */
public final class EffectOverloadMixinPlugin implements IMixinConfigPlugin {
    private static final boolean SELF_TEST = System.getProperty("effect_overload.selftest") != null;

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return SELF_TEST || !mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1).startsWith("SelfTest");
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
