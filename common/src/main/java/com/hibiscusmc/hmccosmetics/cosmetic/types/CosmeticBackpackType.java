package com.hibiscusmc.hmccosmetics.cosmetic.types;

import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.behavior.CosmeticMovementBehavior;
import com.hibiscusmc.hmccosmetics.cosmetic.behavior.CosmeticUpdateBehavior;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.user.manager.UserBackpackManager;
import com.hibiscusmc.hmccosmetics.user.manager.UserEntity;
import com.hibiscusmc.hmccosmetics.util.packets.HMCCPacketManager;
import me.lojosho.hibiscuscommons.nms.NMSHandlers;
import me.lojosho.hibiscuscommons.nms.NMSPacketBuilder;
import me.lojosho.hibiscuscommons.packets.data.DisplayMetadata;
import me.lojosho.hibiscuscommons.packets.wrapper.PacketWrapper;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

public class CosmeticBackpackType extends Cosmetic implements CosmeticUpdateBehavior, CosmeticMovementBehavior {
    private static final long FORCE_RIDING_RESEND_MS = 5_000L;

    private int height = -1;
    private ItemStack firstPersonBackpack;
    private final WeakHashMap<UUID, Long> lastForceRidingSendMs = new WeakHashMap<>();
    private final DisplayMetadata baseMetadata;

    public CosmeticBackpackType(String id, ConfigurationNode config) {
        super(id, config);

        if (!config.node("firstPersonItem").virtual()) {
            this.firstPersonBackpack = generateItemStack(config.node("firstPersonItem"));
            this.height = config.node("height").getInt(5);
        }

        this.baseMetadata = parseDisplay(config.node("display"));
    }

    public int getHeight() {
        return height;
    }

    public ItemStack getFirstPersonBackpack() {
        return firstPersonBackpack;
    }

    public DisplayMetadata getBaseMetadata() {
        return baseMetadata;
    }

    private DisplayMetadata parseDisplay(ConfigurationNode node) {
        DisplayMetadata metadata = new DisplayMetadata();

        Vector3f translation = readVector3f(node.node("translation"));
        if (translation != null) {
            metadata.translation(translation);
        } else if (height > 0) {
            // Compat: translate legacy `height` into a sensible translation.y so old configs render roughly the same.
            metadata.translation(new Vector3f(0f, height / 10f, 0f));
        }

        Vector3f scale = readVector3f(node.node("scale"));
        if (scale != null) metadata.scale(scale);

        Quaternionf left = readQuaternion(node.node("leftRotation"));
        if (left != null) metadata.leftRotation(left);

        Quaternionf right = readQuaternion(node.node("rightRotation"));
        if (right != null) metadata.rightRotation(right);

        String configuredBillboard = node.node("billboard").getString();
        String billboardName = configuredBillboard != null ? configuredBillboard : Settings.getBackpackDisplayBillboardDefault();
        if (billboardName != null) {
            try {
                metadata.billboard(DisplayMetadata.Billboard.valueOf(billboardName.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                // Unknown billboard mode — let the client default apply.
            }
        }

        if (!node.node("viewRange").virtual()) {
            metadata.viewRange((float) node.node("viewRange").getDouble(1.0));
        }

        ConfigurationNode brightness = node.node("brightness");
        if (!brightness.virtual()) {
            int blockLight = brightness.node("block").getInt(-1);
            int skyLight = brightness.node("sky").getInt(-1);
            if (blockLight >= 0 && skyLight >= 0) {
                metadata.brightnessOverride(DisplayMetadata.packBrightness(blockLight, skyLight));
            }
        } else if (Settings.isBackpackPreventDarkness()) {
            metadata.brightnessOverride(DisplayMetadata.packBrightness(15, 15));
        }

        ConfigurationNode shadow = node.node("shadow");
        if (!shadow.node("radius").virtual()) metadata.shadowRadius((float) shadow.node("radius").getDouble());
        if (!shadow.node("strength").virtual()) metadata.shadowStrength((float) shadow.node("strength").getDouble());

        ConfigurationNode interpolation = node.node("interpolation");
        int defaultInterp = Settings.getBackpackDisplayInterpolationDefault();
        metadata.teleportDuration(interpolation.node("posRotDuration").getInt(defaultInterp));
        metadata.interpolationDuration(interpolation.node("transformDuration").getInt(defaultInterp));

        return metadata;
    }

    protected static @Nullable Vector3f readVector3f(ConfigurationNode node) {
        if (node.virtual()) return null;
        float[] parts = parseScalar(node, 3);
        if (parts != null) return new Vector3f(parts[0], parts[1], parts[2]);
        return new Vector3f(
                (float) node.node("x").getDouble(),
                (float) node.node("y").getDouble(),
                (float) node.node("z").getDouble()
        );
    }

    protected static @Nullable Quaternionf readQuaternion(ConfigurationNode node) {
        if (node.virtual()) return null;
        float[] parts = parseScalar(node, 3);
        if (parts != null) {
            float w = parts.length >= 4 ? parts[3] : 1.0f;
            return new Quaternionf(parts[0], parts[1], parts[2], w);
        }
        return new Quaternionf(
                (float) node.node("x").getDouble(),
                (float) node.node("y").getDouble(),
                (float) node.node("z").getDouble(),
                (float) node.node("w").getDouble(1.0)
        );
    }

    private static float @Nullable [] parseScalar(ConfigurationNode node, int minParts) {
        String raw = node.getString();
        if (raw == null || raw.isBlank()) return null;
        String[] split = raw.split(",");
        if (split.length < minParts) return null;
        try {
            float[] result = new float[split.length];
            for (int i = 0; i < split.length; i++) {
                result[i] = Float.parseFloat(split[i].trim());
            }
            return result;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public void dispatchUpdate(@NotNull CosmeticUser user) {
        if (user.isInWardrobe()) return;

        Entity entity = user.getEntity();
        if (entity == null) return;

        Location entityLocation = entity.getLocation();
        Location loc = entityLocation.clone().add(0, 2, 0);

        UserBackpackManager backpackManager = user.getUserBackpackManager();
        if(backpackManager == null) return;

        UserEntity entityManager = backpackManager.getEntityManager();
        if(entityManager == null) return;

        entityManager.teleport(loc);
        entityManager.setRotation((int) loc.getYaw(), isFirstPersonCompatible());

        int firstArmorStandId = backpackManager.getFirstArmorStandId();

        List<Player> newViewers = entityManager.refreshViewers(loc);
        NMSPacketBuilder packetBuilder = NMSHandlers.getHandler().getPacketBuilder();

        final ArrayList<PacketWrapper> newViewerBundle = new ArrayList<>();

        if(!newViewers.isEmpty()) {
            newViewerBundle.addAll(HMCCPacketManager.getInvisibleArmorStand(firstArmorStandId, entityLocation, UUID.randomUUID()));
            newViewerBundle.add(packetBuilder.buildEntityEquipmentSlotUpdatePacket(firstArmorStandId, Map.of(EquipmentSlot.HEAD, user.getUserCosmeticItem(this, getItem()))));

            if (user.getPlayer() != null) {
                AttributeInstance scaleAttribute = user.getPlayer().getAttribute(Attribute.SCALE);
                if (scaleAttribute != null) {
                    newViewerBundle.add(packetBuilder.buildEntityAttributePacket(user.getUserBackpackManager().getFirstArmorStandId(), Attribute.SCALE, scaleAttribute.getValue()));
                    /*
                    ArrayList<Integer> particleCloud = backpackManager.getAreaEffectEntityId();
                    for (int i : particleCloud) {
                        wrapper.add(packetBuilder.buildEntityAttributePacket(i, Attribute.SCALE, scaleAttribute.getValue()));
                    }
                     */
                }
            }
        }

        // If true, it will send the riding packet to all players. If false, it will send the riding packet only to new players
        int[] existingPassengers = entity.getPassengers().stream()
                .mapToInt(Entity::getEntityId)
                .toArray();
        boolean hasExistingPassengers = existingPassengers.length > 0;

        if (Settings.isBackpackForceRidingEnabled()) {
            long now = System.currentTimeMillis();
            Long last = lastForceRidingSendMs.get(user.getUniqueId());
            if (last == null || now - last >= FORCE_RIDING_RESEND_MS) {
                List<Player> currentViewers = entityManager.getViewers();
                HMCCPacketManager.sendRidingPacket(entity.getEntityId(), firstArmorStandId, currentViewers);
                if (hasExistingPassengers) HMCCPacketManager.sendRidingPacket(firstArmorStandId, existingPassengers, currentViewers);
                lastForceRidingSendMs.put(user.getUniqueId(), now);
            } else if (!newViewers.isEmpty()) {
                // Still ensure brand-new viewers receive riding state immediately.
                HMCCPacketManager.sendRidingPacket(entity.getEntityId(), firstArmorStandId, newViewers);
                if (hasExistingPassengers) HMCCPacketManager.sendRidingPacket(firstArmorStandId, existingPassengers, newViewers);
            }
        } else {
            newViewerBundle.add(packetBuilder.buildEntityMountPacket(entity.getEntityId(), new int[]{firstArmorStandId}));
            if (hasExistingPassengers) newViewerBundle.add(packetBuilder.buildEntityMountPacket(firstArmorStandId, existingPassengers));
        }

        if (isFirstPersonCompatible() && !user.isInWardrobe() && user.getPlayer() != null) {
            final ArrayList<PacketWrapper> ownerBundle = new ArrayList<>();

            ArrayList<Integer> particleCloud = backpackManager.getAreaEffectEntityId();
            for (int i = 0; i < particleCloud.size(); i++) {
                ownerBundle.add(packetBuilder.buildEntityMountPacket(i == 0 ? entity.getEntityId() : particleCloud.get(i - 1), new int[]{particleCloud.get(i)}));
            }
            ownerBundle.add(packetBuilder.buildEntityMountPacket(particleCloud.getLast(), new int[]{firstArmorStandId}));
            if (hasExistingPassengers) ownerBundle.add(packetBuilder.buildEntityMountPacket(firstArmorStandId, existingPassengers));
            if (!user.isHidden()) {
                ownerBundle.add(packetBuilder.buildEntityEquipmentSlotUpdatePacket(firstArmorStandId, Map.of(EquipmentSlot.HEAD, user.getUserCosmeticItem(this, firstPersonBackpack))));
            }

            NMSHandlers.getHandler().getPacketSender().sendBundle(ownerBundle, user.getPlayer());
        }

        NMSHandlers.getHandler().getPacketSender().sendBundle(newViewerBundle, newViewers);
        backpackManager.showBackpack();
    }

    @Override @SuppressWarnings("DuplicatedCode")
    public void dispatchMove(@NotNull CosmeticUser user, @NotNull Location from, @NotNull Location to) {
        Entity entity = user.getEntity();
        if (entity == null) return;

        Location entityLocation = entity.getLocation();
        Location loc = entityLocation.clone().add(0, 2, 0);

        UserBackpackManager backpackManager = user.getUserBackpackManager();
        if(backpackManager == null) return;

        UserEntity entityManager = backpackManager.getEntityManager();
        if(entityManager == null) return;

        entityManager.teleport(loc);
        entityManager.setRotation((int) loc.getYaw(), isFirstPersonCompatible());
    }

    public boolean isFirstPersonCompatible() {
        return firstPersonBackpack != null;
    }

}
