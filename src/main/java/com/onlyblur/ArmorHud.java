package com.onlyblur;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

public final class ArmorHud {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private record Entry(ItemStack stack, String text, boolean low) { }

    private static int lx, ly, lw, lh;
    private static boolean drawn = false;

    private ArmorHud() { }

    public static boolean contains(double mx, double my) {
        return drawn && mx >= lx && mx <= lx + lw && my >= ly && my <= ly + lh;
    }

    public static int lastX() { return lx; }
    public static int lastY() { return ly; }
    public static int lastW() { return lw; }

    public static void render(DrawContext g, RenderTickCounter tickCounter) {
        MinecraftClient c = MinecraftClient.getInstance();
        drawn = false;
        if (!SwapConfig.hudEnabled || c.player == null || c.options.hudHidden) return;

        List<Entry> entries = new ArrayList<>();
        if (SwapConfig.showFps) {
            entries.add(new Entry(ItemStack.EMPTY, "FPS " + c.getCurrentFps(), false));
        }
        int lowCount = 0;
        // показываем только те части брони, прочность которых <= порога
        for (EquipmentSlot slot : SLOTS) {
            ItemStack st = c.player.getEquippedStack(slot);
            if (st.isEmpty() || !st.isDamageable()) continue;
            int max = st.getMaxDamage();
            if (max <= 0) continue;
            int pct = Math.round(100f * (max - st.getDamage()) / max);
            if (pct > SwapConfig.flashThreshold) continue;
            entries.add(new Entry(st, pct + "%", true));
            lowCount++;
        }
        // в меню настроек показываем заглушку, чтобы панель можно было двигать и настраивать
        if (lowCount == 0 && c.currentScreen instanceof SwapSettingsScreen) {
            String t = SwapConfig.flashThreshold + "%";
            entries.add(new Entry(new ItemStack(Items.NETHERITE_HELMET), t, true));
            entries.add(new Entry(new ItemStack(Items.NETHERITE_CHESTPLATE), t, true));
            entries.add(new Entry(new ItemStack(Items.NETHERITE_LEGGINGS), t, true));
            entries.add(new Entry(new ItemStack(Items.NETHERITE_BOOTS), t, true));
            lowCount = 4;
        }
        if (entries.isEmpty()) return;

        TextRenderer tr = c.textRenderer;
        int sw = g.getScaledWindowWidth();
        int w = SwapConfig.hudWidth;
        int h = SwapConfig.hudHeight;
        int x = sw / 2 + SwapConfig.hudX;
        int y = SwapConfig.hudTop;
        lx = x; ly = y; lw = w; lh = h; drawn = true;

        float pulse = (float) ((Math.sin(System.currentTimeMillis() / 400.0) + 1.0) / 2.0);

        // свет «фонаря» рассеивается вокруг панели
        if (lowCount > 0 && SwapConfig.glowStrength > 0) {
            float k = SwapConfig.glowStrength / 100f;
            float strength = k * (SwapConfig.flashEnabled ? 0.65f + 0.35f * pulse : 0.9f);
            int pad = SwapConfig.glowSize;
            glow(g, x + w / 2f, y + h / 2f, w / 2f + pad, h / 2f + pad, strength);
        }

        int bgAlpha = Math.round(SwapConfig.hudOpacity * 2.55f);
        if (bgAlpha > 0) pill(g, x, y, w, h, (bgAlpha << 24));

        int n = entries.size();
        float slotW = w / (float) n;
        for (int i = 0; i < n; i++) {
            Entry e = entries.get(i);
            boolean hasIcon = !e.stack().isEmpty();
            int textW = tr.getWidth(e.text());
            int contentW = hasIcon ? 16 + 3 + textW : textW;
            int cx = x + Math.round(slotW * i + slotW / 2f);
            int start = cx - contentW / 2;

            int color = 0xFFFFFFFF;
            if (e.low()) color = blend(0xFFFFFF, 0xFF6B6B, SwapConfig.flashEnabled ? pulse : 0.5f);

            if (hasIcon) {
                g.drawItem(e.stack(), start, y + (h - 16) / 2);
                start += 19;
            }
            g.drawText(tr, e.text(), start, y + (h - 8) / 2, color, true);
        }
    }

    // мягкое красное свечение: набор вложенных эллипсов с малой прозрачностью, к центру плотнее
    private static void glow(DrawContext g, float cx, float cy, float a, float b, float strength) {
        final int rings = 18;
        float target = Math.min(0.9f, 0.9f * strength);
        if (target <= 0.01f || a < 2 || b < 2) return;
        float per = 1f - (float) Math.pow(1f - target, 1.0 / rings);
        int alpha = Math.round(per * 255f);
        if (alpha < 1) return;
        int argb = (alpha << 24) | 0xFF1414;
        for (int k = 0; k < rings; k++) {
            float s = 1f - k / (float) rings;
            float ra = a * s, rb = b * s;
            if (rb < 1f) break;
            int rows = (int) Math.ceil(rb);
            for (int dy = -rows; dy < rows; dy++) {
                float yy = dy + 0.5f;
                float f = 1f - (yy * yy) / (rb * rb);
                if (f <= 0f) continue;
                float hw = ra * (float) Math.sqrt(f);
                int x1 = Math.round(cx - hw), x2 = Math.round(cx + hw);
                if (x2 <= x1) continue;
                int yPix = Math.round(cy) + dy;
                g.fill(x1, yPix, x2, yPix + 1, argb);
            }
        }
    }

    private static int blend(int from, int to, float t) {
        int r = (int) (((from >> 16) & 0xFF) * (1 - t) + ((to >> 16) & 0xFF) * t);
        int gr = (int) (((from >> 8) & 0xFF) * (1 - t) + ((to >> 8) & 0xFF) * t);
        int b = (int) ((from & 0xFF) * (1 - t) + (to & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    // скруглённая плашка без перекрытия заливок (чтобы прозрачность была ровной)
    private static void pill(DrawContext g, int x, int y, int w, int h, int argb) {
        g.fill(x + 2, y, x + w - 2, y + 1, argb);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, argb);
        g.fill(x, y + 2, x + w, y + h - 2, argb);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, argb);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, argb);
    }
}
