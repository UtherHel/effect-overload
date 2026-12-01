package dev.utherhel.effectoverload.client;

import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.stack.StackView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?} else if >=1.16 {
/*import com.mojang.blaze3d.vertex.PoseStack;
*///?}
//? if >=1.18 <1.21.2 {
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
//?}

/**
 * The stack counts in vanilla's effect lists. Vanilla (with the loader's patches, so effects that draw themselves or hide
 * still do) draws the HUD icons and the inventory list, one entry per stack group ({@link StackView}); this adds the
 * {@code xN} on top of a HUD icon or a compact inventory icon, and to the effect's name in the inventory and its
 * tooltip. The inventory counts use the position, spacing and list vanilla's icon pass was given (after Forge's /
 * NeoForge's {@code RenderInventoryMobEffects} event, which JEI and others move, shrink or cancel the list with); the HUD
 * positions follow vanilla's layout. {@code g} is what vanilla draws with: GuiGraphics from 1.20, the PoseStack from 1.16,
 * nothing before.
 */
public final class StackHud {
    private StackHud() {
    }

    /** Vanilla is about to draw an effect list. */
    public static void begin() {
        StackView.begin();
    }

    /** After vanilla drew the HUD icons. */
    public static void endHud(Object g) {
        List<MobEffectInstance> shown = StackView.end();
        Minecraft mc = Minecraft.getInstance();
        if (shown == null || shown.isEmpty() || inventoryShowsEffects(mc)) return;
        List<MobEffectInstance> sorted = new ArrayList<>(shown);
        sorted.sort(Comparator.reverseOrder());
        EffectRendering rendering = EffectRendering.Holder.current();
        //? if >=1.15 {
        int width = mc.getWindow().getGuiScaledWidth();
        //?} else {
        /*int width = mc.window.getGuiScaledWidth();
        *///?}
        int beneficial = 0;
        int harmful = 0;
        for (MobEffectInstance i : sorted) {
            if (!i.showIcon() || !rendering.visibleInGui(i)) continue;
            int x = width;
            int y = mc.isDemo() ? 16 : 1;
            if (Compat.effect(i).isBeneficial()) {
                x -= 25 * ++beneficial;
            } else {
                x -= 25 * ++harmful;
                y += 26;
            }
            int n = StackView.count(i);
            if (n > 1) label(g, mc.font, "x" + n, x + 24, y + 24);
        }
    }

    /**
     * The counts on the inventory's effect icons, for a list vanilla drew without names (compact icons; up to 1.17 every
     * list, whose names have no hook): {@code drawn} in the order vanilla drew it, the first icon's left edge at
     * {@code iconX}, its row at {@code top}, one row every {@code step} pixels, the 18 px icon 7 px into its row.
     */
    public static void inventoryIcons(Object g, Iterable<MobEffectInstance> drawn, int iconX, int top, int step) {
        Font font = Minecraft.getInstance().font;
        int y = top;
        for (MobEffectInstance i : drawn) {
            int n = StackView.count(i);
            if (n > 1) label(g, font, "x" + n, iconX + 18, y + 7 + 18);
            y += step;
        }
    }

    /** The effect's name in the inventory and its tooltip, with the stack count. */
    public static Component withCount(MobEffectInstance instance, Component name) {
        int n = StackView.count(instance);
        if (n <= 1) return name;
        return name.copy().append(" ").append(Compat.text("effect_overload.stacks", n));
    }

    private static boolean inventoryShowsEffects(Minecraft mc) {
        //? if <1.18 {
        /*return false; // the HUD keeps its icons under the inventory
        *///?} else {
        //? if >=26.2 {
        /*Screen screen = mc.gui.screen();
        *///?} else {
        Screen screen = mc.screen;
        //?}
        //? if >=1.21.2 {
        /*return screen != null && screen.showsActiveEffects();
        *///?} else {
        return screen instanceof EffectRenderingInventoryScreen && ((EffectRenderingInventoryScreen<?>) screen).canSeeEffects();
        //?}
        //?}
    }

    /**
     * {@code text} right-aligned, its bottom at {@code bottom}, above the icons. Up to 1.21.5 it is lifted to z 200, over
     * the icons and a mod's own icon rendering; the carried item (z 232+ from 1.20, 200 + the item's own offset before)
     * and the tooltips (z 400) still draw over it. From 1.21.6 the GUI is deferred: later draws are on top.
     */
    private static void label(Object graphics, Font font, String text, int right, int bottom) {
        int x = right - font.width(text);
        int y = bottom - font.lineHeight + 1;
        //? if >=26.1 {
        /*((GuiGraphics) graphics).text(font, text, x, y, 0xFFFFFFFF, true);
        *///?} else if >=1.21.6 {
        /*((GuiGraphics) graphics).drawString(font, text, x, y, 0xFFFFFFFF, true);
        *///?} else if >=1.20 {
        GuiGraphics g = (GuiGraphics) graphics;
        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        g.drawString(font, text, x, y, 0xFFFFFFFF, true);
        g.pose().popPose();
        //?} else if >=1.16 {
        /*PoseStack pose = (PoseStack) graphics;
        pose.pushPose();
        pose.translate(0.0D, 0.0D, 200.0D);
        font.drawShadow(pose, text, x, y, 0xFFFFFF);
        pose.popPose();
        *///?} else {
        /*font.drawShadow(text, x, y, 0xFFFFFF);
        *///?}
    }
}
