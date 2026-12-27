package com.example.autoclicker;

import com.example.autoclicker.mixin.MinecraftClientAccessor;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public class AutoClicker {
    public volatile boolean enabled = false;
    public volatile boolean attackPassive = true;
    public volatile boolean attackAllies = false;
    public volatile boolean attackHostile = true;
    public volatile boolean onlyFullCooldown = false;
    public volatile double minCps = 7.0;
    public volatile double maxCps = 12.0;

    private static final ThreadLocal<Boolean> INTERNAL_CALL =
        ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static final Path CONFIG_PATH =
        FabricLoader.getInstance().getConfigDir().resolve("autoclicker.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final ScheduledExecutorService scheduler =
        Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "autoclicker-loop");
            t.setDaemon(true);
            return t;
        });

    private volatile boolean running = false;

    public void toggle() {
        enabled = !enabled;
        if (enabled && !running) { running = true; loop(); }
    }

    private void loop() {
        if (!running || !enabled) { running = false; return; }
        if (!shouldFire()) {
            scheduler.schedule(this::loop, 50, TimeUnit.MILLISECONDS);
            return;
        }
        long delayNanos = randomIntervalNanos();
        scheduler.schedule(() -> {
            MinecraftClient c = MinecraftClient.getInstance();
            if (c != null) {
                c.execute(() -> { if (shouldFire()) fireInternal(c); });
            }
            loop();
        }, delayNanos, TimeUnit.NANOSECONDS);
    }

    private boolean shouldFire() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || client.world == null) return false;
        if (client.currentScreen != null) return false;
        if (!client.options.attackKey.isPressed()) return false;
        return true;
    }

    private static void fireInternal(MinecraftClient client) {
        INTERNAL_CALL.set(Boolean.TRUE);
        try {
            ((MinecraftClientAccessor) client).autoclicker$invokeDoAttack();
        } finally {
            INTERNAL_CALL.set(Boolean.FALSE);
        }
    }

    public static boolean isInternalCall() { return INTERNAL_CALL.get(); }

    public boolean canAttack(MinecraftClient client) {
        if (client == null || client.player == null) return false;
        if (onlyFullCooldown) {
            float progress = client.player.getAttackCooldownProgress(0.0f);
            if (progress < 0.95f) return false;
        }
        Entity target = client.targetedEntity;
        if (target == null) return true;
        if (target instanceof PlayerEntity) return attackAllies;
        if (target instanceof HostileEntity) return attackHostile;
        if (target instanceof MobEntity) return attackPassive;
        return true;
    }

    private long randomIntervalNanos() {
        double cps = minCps + (maxCps - minCps) * ThreadLocalRandom.current().nextDouble();
        if (ThreadLocalRandom.current().nextDouble() < 0.02) cps *= 0.7;
        double intervalMs = 1000.0 / cps;
        double jitter = (ThreadLocalRandom.current().nextDouble() - 0.5) * 6.0;
        return (long) ((intervalMs + jitter) * 1_000_000L);
    }

    public void tick(MinecraftClient client) {}

    public void saveConfig() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            ConfigData data = new ConfigData();
            data.attackPassive = attackPassive;
            data.attackAllies = attackAllies;
            data.attackHostile = attackHostile;
            data.onlyFullCooldown = onlyFullCooldown;
            data.minCps = minCps;
            data.maxCps = maxCps;
            Files.writeString(CONFIG_PATH, GSON.toJson(data));
        } catch (Exception ignored) {}
    }

    public void loadConfig() {
        if (!Files.exists(CONFIG_PATH)) return;
        try {
            ConfigData data = GSON.fromJson(Files.readString(CONFIG_PATH), ConfigData.class);
            if (data == null) return;
            attackPassive = data.attackPassive;
            attackAllies = data.attackAllies;
            attackHostile = data.attackHostile;
            onlyFullCooldown = data.onlyFullCooldown;
            if (data.minCps > 0) minCps = data.minCps;
            if (data.maxCps >= minCps) maxCps = data.maxCps;
        } catch (Exception ignored) {}
    }

    static class ConfigData {
        boolean attackPassive = true;
        boolean attackAllies = false;
        boolean attackHostile = true;
        boolean onlyFullCooldown = false;
        double minCps = 7.0;
        double maxCps = 12.0;
    }
}
