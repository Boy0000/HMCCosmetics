package com.hibiscusmc.hmccosmetics.cosmetic.set;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticSlot;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetics;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import me.lojosho.hibiscuscommons.config.serializer.ItemSerializer;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;

/**
 * A bundle of cosmetics equipped and unequipped together. Sets are an additive
 * layer over the regular one-cosmetic-per-slot model: equipping a set simply equips
 * every member into its own slot, and each member can still be managed individually
 * afterwards.
 */
public class CosmeticSet {

    /** How permission to use the set is decided. */
    public enum PermissionMode {
        /** The set carries its own permission node. */
        SET,
        /** The holder must be able to equip every member. */
        MEMBERS
    }

    /** When the set counts as equipped (for shading and toggle behavior). */
    public enum EquippedWhen {
        ALL,
        ANY
    }

    /** How occupied slots are treated when equipping. */
    public enum EquipMode {
        /** Members replace whatever occupies their slot. */
        OVERWRITE,
        /** Members whose slot is occupied are skipped. */
        KEEP_EXISTING
    }

    private final String id;
    private final List<Cosmetic> members;
    private final String permission;
    private final PermissionMode permissionMode;
    private final EquippedWhen equippedWhen;
    private final EquipMode equipMode;
    private final ItemStack displayItem;
    private final String category;
    private final ConfigurationNode config;

    public CosmeticSet(@NotNull String id, @NotNull ConfigurationNode config) {
        this.id = id;
        this.config = config;

        permission = config.node("permission").getString();
        permissionMode = parseEnum(PermissionMode.class, config.node("permission-mode").getString(""),
                permission != null ? PermissionMode.SET : PermissionMode.MEMBERS);
        equippedWhen = parseEnum(EquippedWhen.class, config.node("equipped-when").getString(""), EquippedWhen.ALL);
        equipMode = parseEnum(EquipMode.class, config.node("equip-mode").getString(""), EquipMode.OVERWRITE);
        category = config.node("category").getString();

        members = new ArrayList<>();
        try {
            List<String> memberIds = config.node("cosmetics").getList(String.class);
            if (memberIds != null) {
                for (String memberId : memberIds) {
                    Cosmetic cosmetic = Cosmetics.getCosmetic(memberId);
                    if (cosmetic == null) {
                        MessagesUtil.sendDebugMessages("Unknown cosmetic '" + memberId + "' in set " + id, Level.WARNING);
                        continue;
                    }
                    members.add(cosmetic);
                }
            }
        } catch (SerializationException e) {
            MessagesUtil.sendDebugMessages("Invalid cosmetics list for set " + id + ": " + e.getMessage(), Level.WARNING);
        }

        ItemStack item = null;
        if (!config.node("item").virtual()) {
            try {
                item = ItemSerializer.INSTANCE.deserialize(ItemStack.class, config.node("item"));
            } catch (SerializationException e) {
                MessagesUtil.sendDebugMessages("Invalid display item for set " + id + ": " + e.getMessage(), Level.WARNING);
            }
        }
        displayItem = item;
    }

    @NotNull
    public String getId() {
        return id;
    }

    @NotNull
    public List<Cosmetic> getMembers() {
        return List.copyOf(members);
    }

    @Nullable
    public String getPermission() {
        return permission;
    }

    @NotNull
    public PermissionMode getPermissionMode() {
        return permissionMode;
    }

    @NotNull
    public EquippedWhen getEquippedWhen() {
        return equippedWhen;
    }

    @NotNull
    public EquipMode getEquipMode() {
        return equipMode;
    }

    @Nullable
    public ItemStack getDisplayItem() {
        return displayItem == null ? null : displayItem.clone();
    }

    /** Category path used for menu grouping; null means sets are not auto-listed in directories. */
    @Nullable
    public String getCategory() {
        return category;
    }

    @NotNull
    public ConfigurationNode getConfig() {
        return config;
    }

    /**
     * Whether the set counts as equipped for the holder, per {@code equipped-when}.
     */
    public boolean isEquipped(@NotNull CosmeticHolder holder) {
        if (members.isEmpty()) return false;
        if (equippedWhen == EquippedWhen.ANY) {
            return members.stream().anyMatch(holder::hasCosmeticInSlot);
        }
        return members.stream().allMatch(holder::hasCosmeticInSlot);
    }

    /**
     * Whether the viewer/holder may equip this set, per {@code permission-mode}.
     */
    public boolean canEquip(@NotNull Player viewer, @NotNull CosmeticHolder holder, boolean ignoreWardrobe) {
        if (permissionMode == PermissionMode.SET) {
            return permission == null || permission.isEmpty() || viewer.isOp() || viewer.hasPermission(permission);
        }
        return members.stream().allMatch(member -> holder.canEquipCosmetic(member, ignoreWardrobe));
    }

    /**
     * Equips every member into its slot, per {@code equip-mode}.
     */
    public void equip(@NotNull CosmeticHolder holder) {
        for (Cosmetic member : members) {
            if (equipMode == EquipMode.KEEP_EXISTING && holder.getCosmetic(member.getSlot()) != null) continue;
            holder.addCosmetic(member);
        }
    }

    /**
     * Removes every member that is currently equipped.
     */
    public void unequip(@NotNull CosmeticHolder holder) {
        for (Cosmetic member : members) {
            if (holder.hasCosmeticInSlot(member)) holder.removeCosmeticSlot(member.getSlot());
        }
    }

    /** The distinct slots occupied by this set's members. */
    @NotNull
    public Set<CosmeticSlot> getSlots() {
        Set<CosmeticSlot> slots = new LinkedHashSet<>();
        for (Cosmetic member : members) slots.add(member.getSlot());
        return slots;
    }

    private static <T extends Enum<T>> T parseEnum(Class<T> type, String value, T fallback) {
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
