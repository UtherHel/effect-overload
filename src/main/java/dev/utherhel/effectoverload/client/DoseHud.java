package dev.utherhel.effectoverload.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.MobEffectTextureManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.player.Player;

/**
 * The vanilla HUD and inventory effect lists, one icon per {@link DoseGroup} with an {@code xN} count. Layout, sorting,
 * blinking and tooltips follow vanilla 1.20.1 ({@code Gui.renderEffects},
 * {@code EffectRenderingInventoryScreen.renderEffects}).
 */
public final class DoseHud {
    private static final Comparator<DoseGroup> ORDER = Comparator.comparing(DoseGroup::shown);

    private DoseHud() {
    }

    public static void renderHud(Gui gui, GuiGraphics g, int screenWidth) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || player.getActiveEffects().isEmpty()) return;
        if (mc.screen instanceof EffectRenderingInventoryScreen
            && ((EffectRenderingInventoryScreen<?>) mc.screen).canSeeEffects()) return; // the inventory shows them
        EffectRendering rendering = EffectRendering.Holder.current;
        List<DoseGroup> groups = DoseGroup.of(player.getActiveEffects());
        groups.sort(ORDER.reversed());

        RenderSystem.enableBlend();
        int beneficial = 0;
        int harmful = 0;
        MobEffectTextureManager textures = mc.getMobEffectTextures();
        List<Runnable> icons = new ArrayList<>(groups.size());
        for (DoseGroup group : groups) {
            MobEffectInstance shown = group.shown();
            if (!group.showIcon() || !rendering.visibleInGui(shown)) continue;
            int x = screenWidth;
            int y = mc.isDemo() ? 16 : 1;
            if (shown.getEffect().isBeneficial()) {
                x -= 25 * ++beneficial;
            } else {
                x -= 25 * ++harmful;
                y += 26;
            }
            float alpha = 1.0F;
            if (group.ambient()) {
                g.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 165, 166, 24, 24);
            } else {
                g.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 141, 166, 24, 24);
                if (shown.endsWithin(200)) {
                    int left = shown.getDuration();
                    int fade = 10 - left / 20;
                    alpha = Mth.clamp(left / 10.0F / 5.0F * 0.5F, 0.0F, 0.5F)
                        + Mth.cos(left * (float) Math.PI / 5.0F) * Mth.clamp(fade / 10.0F * 0.25F, 0.0F, 0.25F);
                }
            }
            TextureAtlasSprite sprite = textures.get(shown.getEffect());
            int ix = x;
            int iy = y;
            float a = alpha;
            icons.add(() -> {
                if (!rendering.renderGuiIcon(shown, gui, g, ix, iy, a)) {
                    g.setColor(1.0F, 1.0F, 1.0F, a);
                    g.blit(ix + 3, iy + 3, 0, 18, 18, sprite);
                    g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                }
                if (group.count() > 1) count(g, mc.font, group.count(), ix + 24, iy + 24);
            });
        }
        icons.forEach(Runnable::run);
    }

    public static void renderInventory(EffectRenderingInventoryScreen<?> screen, GuiGraphics g, int mouseX, int mouseY,
                                       int leftPos, int imageWidth, int topPos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int x = leftPos + imageWidth + 2;
        int space = screen.width - x;
        EffectRendering rendering = EffectRendering.Holder.current;
        List<DoseGroup> groups = new ArrayList<>();
        for (DoseGroup group : DoseGroup.of(mc.player.getActiveEffects())) {
            if (rendering.visibleInInventory(group.shown())) groups.add(group);
        }
        if (groups.isEmpty() || space < 32) return;
        groups.sort(ORDER);
        boolean wide = space >= 120;
        int step = groups.size() > 5 ? 132 / (groups.size() - 1) : 33;
        Font font = mc.font;
        MobEffectTextureManager textures = mc.getMobEffectTextures();

        int y = topPos;
        for (DoseGroup ignored : groups) {
            if (wide) g.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 0, 166, 120, 32);
            else g.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 0, 198, 32, 32);
            y += step;
        }
        y = topPos;
        for (DoseGroup group : groups) {
            MobEffectInstance shown = group.shown();
            int ix = x + (wide ? 6 : 7);
            if (!rendering.renderInventoryIcon(shown, screen, g, x, y)) {
                g.blit(ix, y + 7, 0, 18, 18, textures.get(shown.getEffect()));
            }
            if (!wide && group.count() > 1) count(g, font, group.count(), ix + 18, y + 7 + 18);
            y += step;
        }
        if (wide) {
            y = topPos;
            for (DoseGroup group : groups) {
                if (!rendering.renderInventoryText(group.shown(), screen, g, x, y)) {
                    g.drawString(font, name(group), x + 28, y + 6, 0xFFFFFF);
                    g.drawString(font, duration(group.shown()), x + 28, y + 16, 0x7F7F7F);
                }
                y += step;
            }
        } else if (mouseX >= x && mouseX <= x + 33) {
            DoseGroup hovered = null;
            y = topPos;
            for (DoseGroup group : groups) {
                if (mouseY >= y && mouseY <= y + step) hovered = group;
                y += step;
            }
            if (hovered != null) {
                g.renderTooltip(font, java.util.Arrays.asList(name(hovered), duration(hovered.shown())),
                    Optional.empty(), mouseX, mouseY);
            }
        }
    }

    static Component name(DoseGroup group) {
        MobEffectInstance shown = group.shown();
        MutableComponent name = shown.getEffect().getDisplayName().copy();
        if (shown.getAmplifier() >= 1 && shown.getAmplifier() <= 9) {
            name.append(CommonComponents.SPACE).append(Component.translatable("enchantment.level." + (shown.getAmplifier() + 1)));
        }
        if (group.count() > 1) name.append(CommonComponents.SPACE).append(Component.translatable("effect_overload.doses", group.count()));
        return name;
    }

    private static Component duration(MobEffectInstance instance) {
        //? if >=1.20.3 {
        /*Minecraft mc = Minecraft.getInstance();
        return MobEffectUtil.formatDuration(instance, 1.0F, mc.level == null ? 20.0F : mc.level.tickRateManager().tickrate());
        *///?} else {
        return MobEffectUtil.formatDuration(instance, 1.0F);
        //?}
    }

    /** "x3" in the bottom right corner ending at (right, bottom). */
    private static void count(GuiGraphics g, Font font, int count, int right, int bottom) {
        String label = "x" + count;
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        g.drawString(font, label, right - font.width(label), bottom - font.lineHeight + 1, 0xFFFFFF, true);
        g.pose().popPose();
    }
}
