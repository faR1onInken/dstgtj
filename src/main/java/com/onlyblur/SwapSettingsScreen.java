package com.onlyblur;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class SwapSettingsScreen extends Screen {

    private static class IntSlider extends SliderWidget {
        private final String label;
        private final String suffix;
        private final int min;
        private final int max;
        private final IntConsumer setter;

        IntSlider(int x, int y, int w, int h, String label, String suffix, int min, int max, int current, IntConsumer setter) {
            super(x, y, w, h, Text.empty(), (current - min) / (double) (max - min));
            this.label = label;
            this.suffix = suffix;
            this.min = min;
            this.max = max;
            this.setter = setter;
            updateMessage();
        }

        private int val() {
            return min + (int) Math.round(this.value * (max - min));
        }

        @Override
        protected void updateMessage() {
            if (label == null) return;
            setMessage(Text.literal(label + ": " + val() + suffix));
        }

        @Override
        protected void applyValue() {
            setter.accept(val());
        }
    }

    private boolean dragging = false;
    private double grabX, grabY;
    private int colW = 150;
    private int top;

    public SwapSettingsScreen() {
        super(Text.literal("OnlyBlur"));
    }

    private ButtonWidget toggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
        return ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(label(name, get.getAsBoolean()));
        }).dimensions(x, y, colW, 20).build();
    }

    private static Text label(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "ВКЛ" : "ВЫКЛ"));
    }

    @Override
    protected void init() {
        colW = Math.max(100, Math.min(150, (this.width - 30) / 3));
        int c1 = this.width / 2 - colW * 3 / 2 - 5;
        int c2 = this.width / 2 - colW / 2;
        int c3 = this.width / 2 + colW / 2 + 5;
        top = Math.max(50, this.height / 2 - 80);
        int step = 24;

        // --- свап ---
        int y = top;
        addDrawableChild(new IntSlider(c1, y, colW, 20, "Задержка", " мс", SwapConfig.MIN_MS, SwapConfig.MAX_MS,
                SwapConfig.delayMs, v -> SwapConfig.delayMs = v));
        y += step;
        addDrawableChild(new IntSlider(c1, y, colW, 20, "Пауза между", " мс", 0, 1000,
                SwapConfig.retriggerPauseMs, v -> SwapConfig.retriggerPauseMs = v));
        y += step;
        addDrawableChild(new IntSlider(c1, y, colW, 20, "Слот свапа", "", 5, 44,
                SwapConfig.swapSlot, v -> SwapConfig.swapSlot = v));
        y += step;
        addDrawableChild(toggle(c1, y, "Держать бег", () -> SwapConfig.keepSprint, v -> SwapConfig.keepSprint = v));
        y += step;
        addDrawableChild(toggle(c1, y, "Отпускать кнопку", () -> SwapConfig.requireRelease, v -> SwapConfig.requireRelease = v));

        // --- панель: основное ---
        y = top;
        addDrawableChild(toggle(c2, y, "Панель", () -> SwapConfig.hudEnabled, v -> SwapConfig.hudEnabled = v));
        y += step;
        addDrawableChild(toggle(c2, y, "FPS", () -> SwapConfig.showFps, v -> SwapConfig.showFps = v));
        y += step;
        addDrawableChild(toggle(c2, y, "Мигание", () -> SwapConfig.flashEnabled, v -> SwapConfig.flashEnabled = v));
        y += step;
        addDrawableChild(new IntSlider(c2, y, colW, 20, "Показать при", "%", 0, 100,
                SwapConfig.flashThreshold, v -> SwapConfig.flashThreshold = v));
        y += step;
        addDrawableChild(new IntSlider(c2, y, colW, 20, "Яркость света", "%", 0, 100,
                SwapConfig.glowStrength, v -> SwapConfig.glowStrength = v));
        y += step;
        addDrawableChild(new IntSlider(c2, y, colW, 20, "Фон", "%", 0, 100,
                SwapConfig.hudOpacity, v -> SwapConfig.hudOpacity = v));
        int bottom = y + step;

        // --- панель: размер и место ---
        y = top;
        addDrawableChild(new IntSlider(c3, y, colW, 20, "Сверху", " px", 0, 120,
                SwapConfig.hudTop, v -> SwapConfig.hudTop = v));
        y += step;
        addDrawableChild(new IntSlider(c3, y, colW, 20, "Сдвиг по X", " px", -600, 600,
                SwapConfig.hudX, v -> SwapConfig.hudX = v));
        y += step;
        addDrawableChild(new IntSlider(c3, y, colW, 20, "Ширина", " px", 60, 400,
                SwapConfig.hudWidth, v -> SwapConfig.hudWidth = v));
        y += step;
        addDrawableChild(new IntSlider(c3, y, colW, 20, "Высота", " px", 16, 80,
                SwapConfig.hudHeight, v -> SwapConfig.hudHeight = v));
        y += step;
        addDrawableChild(new IntSlider(c3, y, colW, 20, "Размах света", " px", 0, 100,
                SwapConfig.glowSize, v -> SwapConfig.glowSize = v));

        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(this.width / 2 - 100, bottom + 6, 200, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // без размытия и затемнения, чтобы панель было видно при настройке
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, top - 38, 0xFFFFFFFF);
        int c1 = this.width / 2 - colW * 3 / 2 - 5;
        int c2 = this.width / 2 - colW / 2;
        int c3 = this.width / 2 + colW / 2 + 5;
        context.drawTextWithShadow(this.textRenderer, Text.literal("Свап"), c1, top - 13, 0xFFAAAAAA);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Панель (тяни мышкой)"), c2, top - 13, 0xFFAAAAAA);
        context.drawTextWithShadow(this.textRenderer, Text.literal("Размер и место"), c3, top - 13, 0xFFAAAAAA);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button == 0 && ArmorHud.contains(mouseX, mouseY)) {
            dragging = true;
            grabX = mouseX - ArmorHud.lastX();
            grabY = mouseY - ArmorHud.lastY();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dragging) {
            int left = (int) Math.round(mouseX - grabX);
            int topY = (int) Math.round(mouseY - grabY);
            SwapConfig.hudX = Math.max(-600, Math.min(600, left - this.width / 2));
            SwapConfig.hudTop = Math.max(0, Math.min(120, topY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            clearAndInit();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        SwapConfig.save();
    }
}
