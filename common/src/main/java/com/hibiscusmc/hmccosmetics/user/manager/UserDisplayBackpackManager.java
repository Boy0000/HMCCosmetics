package com.hibiscusmc.hmccosmetics.user.manager;

import com.hibiscusmc.hmccosmetics.cosmetic.types.CosmeticDisplayBackpackType;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.util.BackpackPoseMath;
import com.hibiscusmc.hmccosmetics.util.packets.HMCCPacketManager;
import me.lojosho.hibiscuscommons.nms.NMSHandlers;
import me.lojosho.hibiscuscommons.nms.NMSPacketBuilder;
import me.lojosho.hibiscuscommons.packets.data.DisplayMetadata;
import me.lojosho.hibiscuscommons.packets.wrapper.PacketWrapper;
import me.lojosho.hibiscuscommons.util.ServerUtils;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Parallel to {@link UserBackpackManager} but renders the backpack as a single
 * {@code ItemDisplay} mounted on the player. The display rides the player, so
 * position tracking is implicit; this manager only emits packets for
 * spawn/despawn, item swaps, pose-driven rotation updates, and scale refreshes.
 */
public class UserDisplayBackpackManager {

    private final CosmeticUser user;
    private final int displayEntityId;
    private final UUID displayEntityUuid = UUID.randomUUID();
    private final UserEntity entityManager;

    private boolean backpackHidden;
    private @Nullable Pose lastSentPose;
    private double lastSentScale = Double.NaN;

    private int firstPersonDisplayEntityId = -1;
    private @Nullable UUID firstPersonDisplayUuid;
    private boolean firstPersonSpawned;
    private @Nullable Pose lastSentFirstPersonPose;

    public UserDisplayBackpackManager(@NotNull CosmeticUser user) {
        this.user = user;
        this.displayEntityId = ServerUtils.getNextEntityId();
        this.entityManager = new UserEntity(user.getUniqueId());
        Entity entity = user.getEntity();
        if (entity != null) this.entityManager.refreshViewers(entity.getLocation());
    }

    public int getDisplayEntityId() {
        return displayEntityId;
    }

    public UserEntity getEntityManager() {
        return entityManager;
    }

    public CosmeticUser getUser() {
        return user;
    }

    public boolean isBackpackHidden() {
        return backpackHidden;
    }

    public void spawnBackpack(@NotNull CosmeticDisplayBackpackType cosmeticType) {
        Entity playerEntity = user.getEntity();
        if (playerEntity == null) return;
        entityManager.setIds(List.of(displayEntityId));
        entityManager.teleport(playerEntity.getLocation());
        sendSpawnBundleTo(cosmeticType, entityManager.getViewers());
    }

    /**
     * Builds and sends the spawn + metadata + mount bundle to the given viewers.
     * Used both for initial spawn and for newly-tracked viewers that came into range.
     */
    public void sendSpawnBundleTo(@NotNull CosmeticDisplayBackpackType cosmeticType, @NotNull List<Player> viewers) {
        if (viewers.isEmpty()) return;
        Entity playerEntity = user.getEntity();
        if (playerEntity == null) return;
        Location location = playerEntity.getLocation();

        NMSPacketBuilder packetBuilder = NMSHandlers.getHandler().getPacketBuilder();
        DisplayMetadata metadata = buildCurrentMetadata(cosmeticType);

        ArrayList<PacketWrapper> bundle = new ArrayList<>(3);
        bundle.add(packetBuilder.buildEntitySpawnPacket(displayEntityId, displayEntityUuid, EntityType.ITEM_DISPLAY, location));
        bundle.add(packetBuilder.buildDisplayMetadataPacket(displayEntityId, metadata));
        bundle.add(packetBuilder.buildEntityMountPacket(playerEntity.getEntityId(), new int[]{displayEntityId}));

        NMSHandlers.getHandler().getPacketSender().sendBundle(bundle, viewers);
    }

    private DisplayMetadata buildCurrentMetadata(@NotNull CosmeticDisplayBackpackType cosmeticType) {
        DisplayMetadata base = cosmeticType.getBaseMetadata();
        Quaternionf rotation = currentRotation();
        return new DisplayMetadata()
                .item(user.getUserCosmeticItem(cosmeticType))
                .translation(base.translation())
                .scale(combinedScale(base.scale()))
                .leftRotation(rotation)
                .rightRotation(base.rightRotation())
                .billboard(base.billboard())
                .brightnessOverride(base.brightnessOverride())
                .viewRange(base.viewRange())
                .width(base.width())
                .height(base.height())
                .shadowRadius(base.shadowRadius())
                .shadowStrength(base.shadowStrength())
                .interpolationDuration(base.interpolationDuration())
                .teleportDuration(base.teleportDuration());
    }

    private Vector3f combinedScale(@Nullable Vector3f configuredScale) {
        Vector3f scale = configuredScale != null ? new Vector3f(configuredScale) : new Vector3f(1f, 1f, 1f);
        Player player = user.getPlayer();
        if (player != null) {
            AttributeInstance attr = player.getAttribute(Attribute.SCALE);
            if (attr != null) {
                float playerScale = (float) attr.getValue();
                scale.mul(playerScale);
                lastSentScale = attr.getValue();
            }
        }
        return scale;
    }

    private Quaternionf currentRotation() {
        Player player = user.getPlayer();
        if (player == null) return new Quaternionf();
        Pose pose = player.getPose();
        lastSentPose = pose;
        return BackpackPoseMath.rotationFor(pose);
    }

    /**
     * Emits a metadata-only diff that updates the display's left rotation to match the new pose.
     * Returns {@code true} if a packet was sent. The method is a no-op if the pose has not changed.
     */
    public boolean updatePoseRotation(@NotNull Pose pose) {
        if (pose == lastSentPose) return false;
        Quaternionf rotation = BackpackPoseMath.rotationFor(pose);
        sendMetadataDiff(new DisplayMetadata().leftRotation(rotation));
        lastSentPose = pose;
        return true;
    }

    public boolean updatePoseRotation() {
        Player player = user.getPlayer();
        if (player == null) return false;
        return updatePoseRotation(player.getPose());
    }

    public void setItem(@Nullable ItemStack item) {
        sendMetadataDiff(new DisplayMetadata().item(item != null ? item : new ItemStack(Material.AIR)));
    }

    public void clearItems() {
        setItem(new ItemStack(Material.AIR));
    }

    /**
     * Re-emits the display's {@code scale} field when the owning player's {@code generic.scale} attribute
     * has drifted from the last value we sent. No-op when the value is unchanged.
     */
    public void refreshScale(@NotNull CosmeticDisplayBackpackType cosmeticType) {
        Player player = user.getPlayer();
        if (player == null) return;
        AttributeInstance attr = player.getAttribute(Attribute.SCALE);
        double value = attr != null ? attr.getValue() : 1.0;
        if (!Double.isNaN(lastSentScale) && Math.abs(value - lastSentScale) < 1e-6) return;
        Vector3f base = cosmeticType.getBaseMetadata().scale();
        Vector3f scale = base != null ? new Vector3f(base) : new Vector3f(1f, 1f, 1f);
        scale.mul((float) value);
        sendMetadataDiff(new DisplayMetadata().scale(scale));
        lastSentScale = value;
    }

    private void sendMetadataDiff(@NotNull DisplayMetadata diff) {
        List<Player> viewers = entityManager.getViewers();
        if (viewers.isEmpty()) return;
        PacketWrapper packet = NMSHandlers.getHandler().getPacketBuilder()
                .buildDisplayMetadataPacket(displayEntityId, diff);
        packet.sendPacket(viewers);
    }

    public void despawnBackpack() {
        List<Player> viewers = entityManager.getViewers();
        if (!viewers.isEmpty()) {
            HMCCPacketManager.sendEntityDestroyPacket(displayEntityId, viewers);

            Entity entity = user.getEntity();
            if (entity != null) {
                int[] remainingPassengers = entity.getPassengers().stream()
                        .mapToInt(Entity::getEntityId)
                        .filter(id -> id != displayEntityId)
                        .toArray();
                HMCCPacketManager.sendRidingPacket(entity.getEntityId(), remainingPassengers, viewers);
            }
        }
        despawnFirstPerson();
    }

    public void hideBackpack() {
        if (user.isHidden()) return;
        backpackHidden = true;
        List<Player> viewers = entityManager.getViewers();
        if (!viewers.isEmpty()) HMCCPacketManager.sendEntityDestroyPacket(displayEntityId, viewers);
        despawnFirstPerson();
    }

    public void showBackpack(@NotNull CosmeticDisplayBackpackType cosmeticType) {
        if (!backpackHidden) return;
        backpackHidden = false;
        sendSpawnBundleTo(cosmeticType, entityManager.getViewers());
    }

    public void setVisibility(boolean hidden) {
        backpackHidden = hidden;
    }

    /**
     * Lazily allocates and spawns the owner-only first-person {@code ItemDisplay}.
     * The entity is NOT mounted on the player — passengers of the local player are
     * culled in F1 mode, so we keep it free-floating and teleport it each tick
     * to track the player's eye location.
     */
    public void ensureFirstPersonSpawned(@NotNull CosmeticDisplayBackpackType cosmeticType) {
        if (firstPersonSpawned) return;
        Player player = user.getPlayer();
        if (player == null) return;

        if (firstPersonDisplayEntityId == -1) {
            firstPersonDisplayEntityId = ServerUtils.getNextEntityId();
            firstPersonDisplayUuid = UUID.randomUUID();
        }

        NMSPacketBuilder packetBuilder = NMSHandlers.getHandler().getPacketBuilder();
        DisplayMetadata metadata = buildFirstPersonMetadata(cosmeticType);
        Location location = player.getEyeLocation();

        ArrayList<PacketWrapper> bundle = new ArrayList<>(2);
        bundle.add(packetBuilder.buildEntitySpawnPacket(firstPersonDisplayEntityId, firstPersonDisplayUuid, EntityType.ITEM_DISPLAY, location));
        bundle.add(packetBuilder.buildDisplayMetadataPacket(firstPersonDisplayEntityId, metadata));

        NMSHandlers.getHandler().getPacketSender().sendBundle(bundle, List.of(player));
        firstPersonSpawned = true;
        lastSentFirstPersonPose = player.getPose();
    }

    /**
     * Teleports the first-person display to the player's eye location with matching
     * yaw/pitch, so the configured translation is applied in the camera's local frame.
     */
    public void updateFirstPersonLocation(@NotNull CosmeticDisplayBackpackType cosmeticType) {
        if (!firstPersonSpawned) return;
        Player player = user.getPlayer();
        if (player == null) return;
        HMCCPacketManager.sendTeleportPacket(firstPersonDisplayEntityId, player.getEyeLocation(), false, List.of(player));
    }

    /**
     * Sends a leftRotation metadata diff to the first-person display when the player's
     * pose changes, mirroring the third-person {@link #updatePoseRotation(Pose)}.
     */
    public boolean updateFirstPersonPose() {
        if (!firstPersonSpawned) return false;
        Player player = user.getPlayer();
        if (player == null) return false;
        Pose pose = player.getPose();
        if (pose == lastSentFirstPersonPose) return false;
        Quaternionf rotation = BackpackPoseMath.rotationFor(pose);
        PacketWrapper packet = NMSHandlers.getHandler().getPacketBuilder()
                .buildDisplayMetadataPacket(firstPersonDisplayEntityId, new DisplayMetadata().leftRotation(rotation));
        packet.sendPacket(List.of(player));
        lastSentFirstPersonPose = pose;
        return true;
    }

    public void despawnFirstPerson() {
        if (!firstPersonSpawned) return;
        Player player = user.getPlayer();
        if (player != null && player.isOnline()) {
            HMCCPacketManager.sendEntityDestroyPacket(firstPersonDisplayEntityId, List.of(player));
        }
        firstPersonSpawned = false;
        lastSentFirstPersonPose = null;
    }

    private DisplayMetadata buildFirstPersonMetadata(@NotNull CosmeticDisplayBackpackType cosmeticType) {
        DisplayMetadata base = cosmeticType.getFirstPersonMetadata();
        if (base == null) base = new DisplayMetadata();
        ItemStack item = cosmeticType.getFirstPersonItemOverride();
        if (item == null) item = user.getUserCosmeticItem(cosmeticType);
        Quaternionf rotation = currentRotation();
        return new DisplayMetadata()
                .item(item)
                .translation(base.translation())
                .scale(base.scale())
                .leftRotation(rotation)
                .rightRotation(base.rightRotation())
                .billboard(base.billboard())
                .brightnessOverride(base.brightnessOverride())
                .viewRange(base.viewRange())
                .width(base.width())
                .height(base.height())
                .shadowRadius(base.shadowRadius())
                .shadowStrength(base.shadowStrength())
                .interpolationDuration(base.interpolationDuration())
                .teleportDuration(base.teleportDuration());
    }
}
