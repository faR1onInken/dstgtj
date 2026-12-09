package com.onlyblur;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class SwapConfig {
    public static final int MIN_MS = 20;
    public static final int MAX_MS = 200;

    // свап
    public static int delayMs = 50;
    public static int retriggerPauseMs = 0;
    public static int swapSlot = 13;         // id слота в инвентаре игрока (9-35 основной, 36-44 хотбар)
    public static boolean keepSprint = true;
    public static boolean requireRelease = true;

    // панель
    public static boolean hudEnabled = true;
    public static boolean showFps = false;
    public static boolean flashEnabled = true;
    public static int flashThreshold = 15;   // % — показывать деталь, когда прочность <= этого значения
    public static int hudTop = 19;           // px (~5 мм)
    public static int hudWidth = 170;        // px
    public static int hudX = 75;             // px, сдвиг левого края от центра экрана
    public static int hudOpacity = 40;       // %
    public static int hudHeight = 26;        // px
    public static int glowSize = 26;         // px, насколько свечение выходит за панель
    public static int glowStrength = 70;     // %

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("onlyblur.properties");
    }

    public static int clamp(int v) {
        return Math.max(MIN_MS, Math.min(MAX_MS, v));
    }

    private static int i(Properties p, String k, int def, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(p.getProperty(k, String.valueOf(def)).trim())));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static boolean b(Properties p, String k, boolean def) {
        return Boolean.parseBoolean(p.getProperty(k, String.valueOf(def)).trim());
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) { save(); return; }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        delayMs = i(p, "delay_ms", 50, MIN_MS, MAX_MS);
        retriggerPauseMs = i(p, "retrigger_pause_ms", 0, 0, 1000);
        swapSlot = i(p, "swap_slot", 13, 5, 44);
        keepSprint = b(p, "keep_sprint", true);
        requireRelease = b(p, "require_release", true);
        hudEnabled = b(p, "hud_enabled", true);
        showFps = b(p, "show_fps", false);
        flashEnabled = b(p, "flash_enabled", true);
        flashThreshold = i(p, "flash_threshold", 15, 0, 100);
        hudTop = i(p, "hud_top", 19, 0, 120);
        hudWidth = i(p, "hud_width", 170, 60, 400);
        hudX = i(p, "hud_x", 75, -600, 600);
        hudOpacity = i(p, "hud_opacity", 40, 0, 100);
        hudHeight = i(p, "hud_height", 26, 16, 80);
        glowSize = i(p, "glow_size", 26, 0, 100);
        glowStrength = i(p, "glow_strength", 70, 0, 100);
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("delay_ms", String.valueOf(delayMs));
        p.setProperty("retrigger_pause_ms", String.valueOf(retriggerPauseMs));
        p.setProperty("swap_slot", String.valueOf(swapSlot));
        p.setProperty("keep_sprint", String.valueOf(keepSprint));
        p.setProperty("require_release", String.valueOf(requireRelease));
        p.setProperty("hud_enabled", String.valueOf(hudEnabled));
        p.setProperty("show_fps", String.valueOf(showFps));
        p.setProperty("flash_enabled", String.valueOf(flashEnabled));
        p.setProperty("flash_threshold", String.valueOf(flashThreshold));
        p.setProperty("hud_top", String.valueOf(hudTop));
        p.setProperty("hud_width", String.valueOf(hudWidth));
        p.setProperty("hud_x", String.valueOf(hudX));
        p.setProperty("hud_opacity", String.valueOf(hudOpacity));
        p.setProperty("hud_height", String.valueOf(hudHeight));
        p.setProperty("glow_size", String.valueOf(glowSize));
        p.setProperty("glow_strength", String.valueOf(glowStrength));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "OnlyBlur settings");
        } catch (IOException ignored) { }
    }
}
