package com.hibiscusmc.hmccosmetics.cosmetic.types;

import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.user.manager.UserDisplayBackpackManager;
import com.hibiscusmc.hmccosmetics.user.manager.UserEntity;
import com.hibiscusmc.hmccosmetics.util.packets.HMCCPacketManager;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Sibling of {@link CosmeticBackpackType} that renders the cosmetic as a
 * Minecraft {@code ItemDisplay} mounted on the player. Selected per-cosmetic
 * via the YAML {@code renderer: DISPLAY} field; the legacy ArmorStand renderer
 * remains the default for back-compat.
 */
public class CosmeticDisplayBackpackType extends CosmeticBackpackType {

    private static final long FORCE_RIDING_RESEND_MS = 5_000L;

    private final WeakHashMap<UUID, Long> lastForceRidingSendMs = new WeakHashMap<>();

    public CosmeticDisplayBackpackType(String id, ConfigurationNode config) {
        super(id, config);
    }

    @Override
    public void dispatchUpdate(@NotNull CosmeticUser user) {
        if (user.isInWardrobe()) return;

        Entity entity = user.getEntity();
        if (entity == null) return;

        UserDisplayBackpackManager manager = user.getUserDisplayBackpackManager();
        if (manager == null) return;

        UserEntity entityManager = manager.getEntityManager();
        Location location = entity.getLocation();
        entityManager.teleport(location);

        List<Player> newViewers = entityManager.refreshViewers(location);
        if (!newViewers.isEmpty()) {
            manager.sendSpawnBundleTo(this, newViewers);
        }

        manager.updatePoseRotation();
        manager.refreshScale(this);

        if (Settings.isBackpackForceRidingEnabled()) {
            long now = System.currentTimeMillis();
            Long last = lastForceRidingSendMs.get(user.getUniqueId());
            if (last == null || now - last >= FORCE_RIDING_RESEND_MS) {
                int[] passengerIds = collectPassengerIds(entity, manager.getDisplayEntityId());
                HMCCPacketManager.sendRidingPacket(entity.getEntityId(), passengerIds, entityManager.getViewers());
                lastForceRidingSendMs.put(user.getUniqueId(), now);
            } else if (!newViewers.isEmpty()) {
                int[] passengerIds = collectPassengerIds(entity, manager.getDisplayEntityId());
                HMCCPacketManager.sendRidingPacket(entity.getEntityId(), passengerIds, newViewers);
            }
        }
    }

    @Override
    public void dispatchMove(@NotNull CosmeticUser user, @NotNull Location from, @NotNull Location to) {
        Entity entity = user.getEntity();
        if (entity == null) return;
        UserDisplayBackpackManager manager = user.getUserDisplayBackpackManager();
        if (manager == null) return;

        // Display rides the player, so position is implicit. Refresh viewer set so newly-tracked players get the spawn bundle.
        UserEntity entityManager = manager.getEntityManager();
        entityManager.teleport(to);
        List<Player> newViewers = entityManager.refreshViewers(to);
        if (!newViewers.isEmpty()) {
            manager.sendSpawnBundleTo(this, newViewers);
        }
    }

    private static int[] collectPassengerIds(@NotNull Entity entity, int displayEntityId) {
        List<Entity> passengers = entity.getPassengers();
        int[] ids = new int[passengers.size() + 1];
        for (int i = 0; i < passengers.size(); i++) {
            ids[i] = passengers.get(i).getEntityId();
        }
        ids[passengers.size()] = displayEntityId;
        return ids;
    }
}
