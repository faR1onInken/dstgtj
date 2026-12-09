package com.onlyblur;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class OnlyBlurClient implements ClientModInitializer {
    private static KeyBinding trigger;
    private static KeyBinding menuKey;
    private static boolean openSettingsPending = false;

    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "onlyblur-timer");
        t.setDaemon(true);
        return t;
    });

    private static volatile boolean active = false;
    private static boolean waitRelease = false;
    private static long blockUntil = 0;
    private static KeyBinding[] keys;
    private static boolean[] saved;

    @Override
    @SuppressWarnings("deprecation")
    public void onInitializeClient() {
        SwapConfig.load();
        trigger = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.onlyblur.trigger", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.onlyblur"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.onlyblur.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "category.onlyblur"));

        // .onlyblur — меню настроек, .onlyblur 80 — сразу поставить задержку свапа
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String m = message.trim();
            if (m.equalsIgnoreCase(".onlyblur")) {
                openSettingsPending = true;
                return false;
            }
            if (m.toLowerCase().startsWith(".onlyblur ")) {
                try {
                    SwapConfig.delayMs = SwapConfig.clamp(Integer.parseInt(m.substring(10).trim()));
                    SwapConfig.save();
                    MinecraftClient c = MinecraftClient.getInstance();
                    if (c.player != null)
                        c.player.sendMessage(Text.literal("[OnlyBlur] Задержка: " + SwapConfig.delayMs + " мс"), false);
                } catch (NumberFormatException e) {
                    openSettingsPending = true;
                }
                return false;
            }
            return true;
        });

        HudRenderCallback.EVENT.register(ArmorHud::render);

        // возвращаем зажатые клавиши в начале тика, чтобы бег не сбрасывался
        ClientTickEvents.START_CLIENT_TICK.register(c -> {
            if (active && keys != null) applySaved();
        });

        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            while (menuKey.wasPressed()) openSettingsPending = true;
            if (openSettingsPending && c.currentScreen == null) {
                openSettingsPending = false;
                c.setScreen(new SwapSettingsScreen());
                return;
            }
            if (active && (c.player == null || !(c.currentScreen instanceof InventoryScreen))) {
                abort(c);
            }
            boolean fired = false;
            while (trigger.wasPressed()) fired = true;
            if (active) return;
            if (waitRelease) {
                if (!isTriggerHeld(c) && System.currentTimeMillis() >= blockUntil) waitRelease = false;
                return;
            }
            if (fired && System.currentTimeMillis() >= blockUntil) start(c);
        });
    }

    private static void start(MinecraftClient c) {
        if (c.player == null || c.currentScreen != null) return;
        keys = c.options.allKeys;
        saved = new boolean[keys.length];
        for (int i = 0; i < keys.length; i++) saved[i] = keys[i].isPressed();

        active = true;
        c.setScreen(new InventoryScreen(c.player)); // E
        applySaved();
        long d = SwapConfig.delayMs;
        TIMER.schedule(() -> c.execute(() -> swap(c)), d, TimeUnit.MILLISECONDS);
    }

    private static void swap(MinecraftClient c) {
        if (!active) return;
        if (c.player == null || !(c.currentScreen instanceof HandledScreen<?> hs)) { abort(c); return; }
        if (c.interactionManager != null) {
            // F: обмен фиксированного слота с левой рукой, курсор не важен
            c.interactionManager.clickSlot(hs.getScreenHandler().syncId, SwapConfig.swapSlot, 40, SlotActionType.SWAP, c.player);
        }
        applySaved();
        long d = SwapConfig.delayMs;
        TIMER.schedule(() -> c.execute(() -> close(c)), d, TimeUnit.MILLISECONDS);
    }

    private static void close(MinecraftClient c) {
        if (!active) return;
        if (c.player != null && c.currentScreen instanceof InventoryScreen) {
            c.player.closeHandledScreen(); // E
        }
        applySaved();
        finish();
    }

    private static void abort(MinecraftClient c) {
        if (c.player != null && c.currentScreen instanceof InventoryScreen) c.player.closeHandledScreen();
        applySaved();
        finish();
    }

    private static void finish() {
        active = false;
        keys = null;
        waitRelease = SwapConfig.requireRelease;
        blockUntil = System.currentTimeMillis() + SwapConfig.retriggerPauseMs;
    }

    private static boolean isTriggerHeld(MinecraftClient c) {
        InputUtil.Key k = KeyBindingHelper.getBoundKeyOf(trigger);
        if (k.getCategory() != InputUtil.Type.KEYSYM || k.getCode() == GLFW.GLFW_KEY_UNKNOWN) return false;
        return InputUtil.isKeyPressed(c.getWindow().getHandle(), k.getCode());
    }

    private static void applySaved() {
        if (!SwapConfig.keepSprint || keys == null || saved == null) return;
        for (int i = 0; i < keys.length; i++) keys[i].setPressed(saved[i]);
    }
}
