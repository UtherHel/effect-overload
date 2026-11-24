package dev.utherhel.effectsoverhaul.client;

import com.google.common.collect.Lists;
import dev.utherhel.effectsoverhaul.effect.ParallelEffectInstance;
import dev.utherhel.effectsoverhaul.effect.ParallelEffectsAccess;
import dev.utherhel.effectsoverhaul.effect.ParallelEffectsHolder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.MobEffectTextureManager;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Replacement renderer that draws {@link ParallelEffectGroup}s. Identical instances
 * (same effect, same amplifier) share an icon with an {@code xN} multiplier; different
 * amplifiers stay split. The displayed duration is the longest member's duration.
 */
@Environment(EnvType.CLIENT)
public final class ParallelEffectRenderer {

    /** Sort order matches vanilla: ambient last, infinite last, then by remaining duration. */
    private static final Comparator<ParallelEffectGroup> GROUP_ORDER = (a, b) -> {
        int cmp = Boolean.compare(a.isAmbient(), b.isAmbient());
        if (cmp != 0) return cmp;
        cmp = Boolean.compare(a.representative().isInfiniteDuration(), b.representative().isInfiniteDuration());
        if (cmp != 0) return cmp;
        cmp = Integer.compare(a.maxDuration(), b.maxDuration());
        if (cmp != 0) return cmp;
        cmp = Integer.compare(a.effect().getColor(), b.effect().getColor());
        if (cmp != 0) return cmp;
        return Integer.compare(a.amplifier(), b.amplifier());
    };

    private ParallelEffectRenderer() {}

    /* --------------------------------------------------------------------- */
    /*  HUD                                                                  */
    /* --------------------------------------------------------------------- */

    public static void renderHud(GuiGraphics graphics, int screenWidth, boolean isDemo) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        ParallelEffectsHolder holder = ParallelEffectsAccess.of(player).effectsoverhaul$getHolder();
        if (holder.isEmpty()) return;

        Screen screen = minecraft.screen;
        if (screen instanceof EffectRenderingInventoryScreen<?> ers && !ers.canSeeEffects()) {
            return;
        }

        List<ParallelEffectGroup> groups = ParallelEffectGroup.from(holder.getInstances());
        // HUD wants strongest first, so iterate in reverse natural order.
        groups.sort(GROUP_ORDER.reversed());

        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        int beneficial = 0;
        int negative = 0;
        MobEffectTextureManager textures = minecraft.getMobEffectTextures();
        List<Runnable> deferred = Lists.newArrayListWithExpectedSize(groups.size());
        Font font = minecraft.font;

        for (ParallelEffectGroup group : groups) {
            if (!group.showsIcon()) continue;
            MobEffect effect = group.effect();

            int x = screenWidth;
            int y = 1;
            if (isDemo) y += 15;

            if (effect.isBeneficial()) {
                beneficial++;
                x -= 25 * beneficial;
            } else {
                negative++;
                x -= 25 * negative;
                y += 26;
            }

            float alpha = 1.0F;
            if (group.isAmbient()) {
                graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 165, 166, 24, 24);
            } else {
                graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 141, 166, 24, 24);
                if (group.endsWithin(200)) {
                    int remaining = group.maxDuration();
                    int blink = 10 - remaining / 20;
                    alpha = Mth.clamp((float) remaining / 10.0F / 5.0F * 0.5F, 0.0F, 0.5F)
                          + Mth.cos((float) remaining * 3.1415927F / 5.0F)
                          * Mth.clamp((float) blink / 10.0F * 0.25F, 0.0F, 0.25F);
                }
            }

            TextureAtlasSprite sprite = textures.get(effect);
            int finalX = x;
            int finalY = y;
            float finalAlpha = alpha;
            int multiplier = group.count();
            deferred.add(() -> {
                graphics.setColor(1.0F, 1.0F, 1.0F, finalAlpha);
                graphics.blit(finalX + 3, finalY + 3, 0, 18, 18, sprite);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                if (multiplier > 1) {
                    drawMultiplier(graphics, font, finalX, finalY, multiplier);
                }
            });
        }
        deferred.forEach(Runnable::run);
    }

    private static void drawMultiplier(GuiGraphics graphics, Font font, int cellX, int cellY, int count) {
        String label = "x" + count;
        int labelWidth = font.width(label);
        int labelX = cellX + 24 - labelWidth - 1;
        int labelY = cellY + 24 - font.lineHeight;
        graphics.drawString(font, label, labelX, labelY, 0xFFFFFF, true);
    }

    /* --------------------------------------------------------------------- */
    /*  Inventory side panel                                                 */
    /* --------------------------------------------------------------------- */

    public static void renderInventorySidebar(EffectRenderingInventoryScreen<?> screen, GuiGraphics graphics,
                                              int mouseX, int mouseY,
                                              int leftPos, int imageWidth, int topPos, int width,
                                              Font font) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        ParallelEffectsHolder holder = ParallelEffectsAccess.of(player).effectsoverhaul$getHolder();
        if (holder.isEmpty()) return;

        int x = leftPos + imageWidth + 2;
        int spaceRight = width - x;
        if (spaceRight < 32) return;
        boolean wide = spaceRight >= 120;

        List<ParallelEffectGroup> groups = ParallelEffectGroup.from(holder.getInstances());
        groups.sort(GROUP_ORDER);

        int rowHeight = 33;
        int count = groups.size();
        if (count > 5) {
            rowHeight = 132 / (count - 1);
        }

        renderBackgrounds(graphics, x, topPos, rowHeight, groups, wide);
        renderIcons(graphics, x, topPos, rowHeight, groups, wide, minecraft.getMobEffectTextures(), font);
        if (wide) {
            renderLabels(graphics, x, topPos, rowHeight, groups, font);
        } else if (mouseX >= x && mouseX <= x + 33) {
            int rowY = topPos;
            ParallelEffectGroup hovered = null;
            for (ParallelEffectGroup group : groups) {
                if (mouseY >= rowY && mouseY <= rowY + rowHeight) {
                    hovered = group;
                }
                rowY += rowHeight;
            }
            if (hovered != null) {
                MobEffectInstance vanillaView = hovered.representative().toVanillaView();
                List<Component> tooltip = List.of(
                        getEffectName(hovered),
                        MobEffectUtil.formatDuration(vanillaView, 1.0F));
                graphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
            }
        }
    }

    private static void renderBackgrounds(GuiGraphics graphics, int x, int top, int rowHeight,
                                          List<ParallelEffectGroup> groups, boolean wide) {
        int y = top;
        for (int i = 0; i < groups.size(); i++) {
            if (wide) {
                graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 0, 166, 120, 32);
            } else {
                graphics.blit(AbstractContainerScreen.INVENTORY_LOCATION, x, y, 0, 198, 32, 32);
            }
            y += rowHeight;
        }
    }

    private static void renderIcons(GuiGraphics graphics, int x, int top, int rowHeight,
                                    List<ParallelEffectGroup> groups, boolean wide,
                                    MobEffectTextureManager textures, Font font) {
        int y = top;
        for (ParallelEffectGroup group : groups) {
            TextureAtlasSprite sprite = textures.get(group.effect());
            int iconX = x + (wide ? 6 : 7);
            int iconY = y + 7;
            graphics.blit(iconX, iconY, 0, 18, 18, sprite);
            if (!wide && group.count() > 1) {
                String label = "x" + group.count();
                int labelWidth = font.width(label);
                graphics.drawString(font, label,
                        iconX + 18 - labelWidth, iconY + 18 - font.lineHeight,
                        0xFFFFFF, true);
            }
            y += rowHeight;
        }
    }

    private static void renderLabels(GuiGraphics graphics, int x, int top, int rowHeight,
                                     List<ParallelEffectGroup> groups, Font font) {
        int y = top;
        for (ParallelEffectGroup group : groups) {
            graphics.drawString(font, getEffectName(group), x + 10 + 18, y + 6, 0xFFFFFF);
            ParallelEffectInstance representative = group.representative();
            graphics.drawString(font, MobEffectUtil.formatDuration(representative.toVanillaView(), 1.0F),
                    x + 10 + 18, y + 6 + 10, 0x7F7F7F);
            y += rowHeight;
        }
    }

    private static Component getEffectName(ParallelEffectGroup group) {
        MutableComponent name = group.effect().getDisplayName().copy();
        if (group.amplifier() >= 1 && group.amplifier() <= 9) {
            name.append(CommonComponents.SPACE)
                    .append(Component.translatable("enchantment.level." + (group.amplifier() + 1)));
        }
        if (group.count() > 1) {
            name.append(CommonComponents.SPACE)
                    .append(Component.literal("x" + group.count()));
        }
        return name;
    }
}
