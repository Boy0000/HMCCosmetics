package com.hibiscusmc.hmccosmetics.util.scheduler;

import com.hibiscusmc.hmccosmetics.HMCCosmeticsPlugin;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.lojosho.hibiscuscommons.HibiscusCommonsPlugin;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.TimeUnit;

public final class HMCCScheduler {

    private HMCCScheduler() {
    }

    private static Plugin plugin() {
        return HMCCosmeticsPlugin.getInstance();
    }

    /* --------------- Global / sync --------------- */

    public static @NotNull Cancellable run(@NotNull Runnable task) {
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = Bukkit.getGlobalRegionScheduler().run(plugin(), s -> task.run());
            return t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTask(plugin(), task);
        return t::cancel;
    }

    public static @NotNull Cancellable runLater(@NotNull Runnable task, long delayTicks) {
        long delay = Math.max(1L, delayTicks);
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = Bukkit.getGlobalRegionScheduler().runDelayed(plugin(), s -> task.run(), delay);
            return t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTaskLater(plugin(), task, delay);
        return t::cancel;
    }

    public static @NotNull Cancellable runTimer(@NotNull Runnable task, long delayTicks, long periodTicks) {
        long delay = Math.max(1L, delayTicks);
        long period = Math.max(1L, periodTicks);
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin(), s -> task.run(), delay, period);
            return t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTaskTimer(plugin(), task, delay, period);
        return t::cancel;
    }

    /* --------------- Entity --------------- */

    public static @NotNull Cancellable runEntity(@Nullable Entity entity, @NotNull Runnable task) {
        if (entity == null) return run(task);
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = entity.getScheduler().run(plugin(), s -> task.run(), null);
            return t == null ? () -> {} : t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTask(plugin(), task);
        return t::cancel;
    }

    public static @NotNull Cancellable runEntityLater(@Nullable Entity entity, @NotNull Runnable task, long delayTicks) {
        if (entity == null) return runLater(task, delayTicks);
        long delay = Math.max(1L, delayTicks);
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = entity.getScheduler().runDelayed(plugin(), s -> task.run(), null, delay);
            return t == null ? () -> {} : t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTaskLater(plugin(), task, delay);
        return t::cancel;
    }

    public static @NotNull Cancellable runEntityTimer(@Nullable Entity entity, @NotNull Runnable task, long delayTicks, long periodTicks) {
        if (entity == null) return runTimer(task, delayTicks, periodTicks);
        long delay = Math.max(1L, delayTicks);
        long period = Math.max(1L, periodTicks);
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = entity.getScheduler().runAtFixedRate(plugin(), s -> task.run(), null, delay, period);
            return t == null ? () -> {} : t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTaskTimer(plugin(), task, delay, period);
        return t::cancel;
    }

    /* --------------- Region (location) --------------- */

    public static @NotNull Cancellable runRegion(@NotNull Location location, @NotNull Runnable task) {
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = Bukkit.getRegionScheduler().run(plugin(), location, s -> task.run());
            return t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTask(plugin(), task);
        return t::cancel;
    }

    public static @NotNull Cancellable runRegionLater(@NotNull Location location, @NotNull Runnable task, long delayTicks) {
        long delay = Math.max(1L, delayTicks);
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = Bukkit.getRegionScheduler().runDelayed(plugin(), location, s -> task.run(), delay);
            return t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTaskLater(plugin(), task, delay);
        return t::cancel;
    }

    /* --------------- Async --------------- */

    public static @NotNull Cancellable runAsync(@NotNull Runnable task) {
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = Bukkit.getAsyncScheduler().runNow(plugin(), s -> task.run());
            return t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTaskAsynchronously(plugin(), task);
        return t::cancel;
    }

    public static @NotNull Cancellable runAsyncLater(@NotNull Runnable task, long delayTicks) {
        long delay = Math.max(1L, delayTicks);
        if (HibiscusCommonsPlugin.isOnFolia()) {
            ScheduledTask t = Bukkit.getAsyncScheduler().runDelayed(plugin(), s -> task.run(), delay * 50L, TimeUnit.MILLISECONDS);
            return t::cancel;
        }
        BukkitTask t = Bukkit.getScheduler().runTaskLaterAsynchronously(plugin(), task, delay);
        return t::cancel;
    }
}
