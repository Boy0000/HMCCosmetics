package com.hibiscusmc.hmccosmetics.cosmetic.types;

import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.user.manager.UserDisplayBackpackManager;
import com.hibiscusmc.hmccosmetics.user.manager.UserEntity;
import com.hibiscusmc.hmccosmetics.util.packets.HMCCPacketManager;
import me.lojosho.hibiscuscommons.packets.data.DisplayMetadata;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Sibling of {@link CosmeticBackpackType} that renders the cosmetic as a
 * Minecraft {@code ItemDisplay} mounted on the player. Selected per-cosmetic
 * via the YAML {@code renderer: DISPLAY} field; the legacy ArmorStand renderer
 * remains the default for back-compat.
 *
 * <p>Supports an opt-in owner-only first-person display under
 * {@code firstPerson.enabled: true}. The first-person display is a second
 * {@code ItemDisplay} entity that is not mounted on the player (mounted
 * passengers are culled in F1 mode), and is teleported each tick to track
 * the player's eye location. Pack authors can reuse the same item with
 * {@code minecraft:display_context} model selectors, or supply a dedicated
 * {@code firstPerson.item}.
 */
public class CosmeticDisplayBackpackType extends CosmeticBackpackType {

    public enum FirstPersonMode { NONE, ITEM_MODEL_CONTEXT }

    private static final long FORCE_RIDING_RESEND_MS = 5_000L;

    private final WeakHashMap<UUID, Long> lastForceRidingSendMs = new WeakHashMap<>();

    private final FirstPersonMode firstPersonMode;
    private final @Nullable DisplayMetadata firstPersonMetadata;
    private final @Nullable ItemStack firstPersonItemOverride;

    public CosmeticDisplayBackpackType(String id, ConfigurationNode config) {
        super(id, config);

        ConfigurationNode firstPerson = config.node("firstPerson");
        if (!firstPerson.virtual() && firstPerson.node("enabled").getBoolean(false)) {
            String modeName = firstPerson.node("mode").getString("ITEM_MODEL_CONTEXT").toUpperCase(Locale.ROOT);
            this.firstPersonMode = switch (modeName) {
                case "ITEM_MODEL_CONTEXT" -> FirstPersonMode.ITEM_MODEL_CONTEXT;
                default -> FirstPersonMode.NONE;
            };
            this.firstPersonMetadata = this.firstPersonMode == FirstPersonMode.NONE
                    ? null
                    : parseFirstPersonMetadata(firstPerson);
            this.firstPersonItemOverride = firstPerson.node("item").virtual()
                    ? null
                    : generateItemStack(firstPerson.node("item"));
        } else {
            this.firstPersonMode = FirstPersonMode.NONE;
            this.firstPersonMetadata = null;
            this.firstPersonItemOverride = null;
        }
    }

    public boolean isFirstPersonEnabled() {
        return firstPersonMode == FirstPersonMode.ITEM_MODEL_CONTEXT;
    }

    public @Nullable DisplayMetadata getFirstPersonMetadata() {
        return firstPersonMetadata;
    }

    public @Nullable ItemStack getFirstPersonItemOverride() {
        return firstPersonItemOverride;
    }

    private DisplayMetadata parseFirstPersonMetadata(@NotNull ConfigurationNode firstPerson) {
        DisplayMetadata metadata = new DisplayMetadata();

        Vector3f translation = readVector3f(firstPerson.node("translation"));
        if (translation != null) metadata.translation(translation);

        Vector3f scale = readVector3f(firstPerson.node("scale"));
        if (scale != null) metadata.scale(scale);

        Quaternionf left = readQuaternion(firstPerson.node("leftRotation"));
        if (left != null) metadata.leftRotation(left);

        Quaternionf right = readQuaternion(firstPerson.node("rightRotation"));
        if (right != null) metadata.rightRotation(right);

        String billboardName = firstPerson.node("billboard").getString();
        if (billboardName != null) {
            try {
                metadata.billboard(DisplayMetadata.Billboard.valueOf(billboardName.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
            }
        }

        if (!firstPerson.node("viewRange").virtual()) {
            metadata.viewRange((float) firstPerson.node("viewRange").getDouble(1.0));
        }

        ConfigurationNode brightness = firstPerson.node("brightness");
        if (!brightness.virtual()) {
            int blockLight = brightness.node("block").getInt(-1);
            int skyLight = brightness.node("sky").getInt(-1);
            if (blockLight >= 0 && skyLight >= 0) {
                metadata.brightnessOverride(DisplayMetadata.packBrightness(blockLight, skyLight));
            }
        }

        int defaultInterp = Settings.getBackpackDisplayInterpolationDefault();
        ConfigurationNode interpolation = firstPerson.node("interpolation");
        metadata.teleportDuration(interpolation.node("posRotDuration").getInt(defaultInterp));
        metadata.interpolationDuration(interpolation.node("transformDuration").getInt(defaultInterp));

        return metadata;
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

        if (isFirstPersonEnabled() && user.getPlayer() != null && !user.isHidden()) {
            manager.ensureFirstPersonSpawned(this);
            manager.updateFirstPersonLocation(this);
            manager.updateFirstPersonPose();
        }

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

        if (isFirstPersonEnabled() && user.getPlayer() != null && !user.isHidden()) {
            manager.ensureFirstPersonSpawned(this);
            manager.updateFirstPersonLocation(this);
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
