package dev.utherhel.effectoverload.client;

import dev.utherhel.effectoverload.Compat;
import dev.utherhel.effectoverload.stack.StackView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
 * tooltip. The positions follow vanilla's layout. {@code g} is what vanilla draws with: GuiGraphics from 1.20, the PoseStack
 * from 1.16, nothing before.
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
        EffectRendering rendering = EffectRendering.Holder.current;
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
     * After vanilla drew the inventory's effect list: counts on compact icons (the wide rows name them). Up to 1.17 the
     * list is always wide, on the left, and names have no hook: the counts go on the icons.
     */
    public static void endInventory(Object g, AbstractContainerScreen<?> screen, int leftPos, int imageWidth, int topPos) {
        List<MobEffectInstance> shown = StackView.end();
        if (shown == null) return;
        //? if >=1.18 {
        int x = leftPos + imageWidth + 2;
        int space = screen.width - x;
        if (space < 32 || space >= 120) return;
        int icon = 7;
        //?} else {
        /*int x = leftPos - 124;
        int icon = 6;
        *///?}
        EffectRendering rendering = EffectRendering.Holder.current;
        List<MobEffectInstance> visible = new ArrayList<>();
        for (MobEffectInstance i : shown) {
            if (rendering.visibleInInventory(i)) visible.add(i);
        }
        if (visible.isEmpty()) return;
        visible.sort(Comparator.naturalOrder());
        int step = visible.size() > 5 ? 132 / (visible.size() - 1) : 33;
        Font font = Minecraft.getInstance().font;
        int y = topPos;
        for (MobEffectInstance i : visible) {
            int n = StackView.count(i);
            if (n > 1) label(g, font, "x" + n, x + icon + 18, y + 7 + 18);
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

    /** {@code text} right-aligned, its bottom at {@code bottom}, above the icons. */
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
