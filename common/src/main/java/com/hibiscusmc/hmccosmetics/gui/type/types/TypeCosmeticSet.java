package com.hibiscusmc.hmccosmetics.gui.type.types;

import com.hibiscusmc.hmccosmetics.api.events.PlayerSetEquipEvent;
import com.hibiscusmc.hmccosmetics.api.events.PlayerSetUnequipEvent;
import com.hibiscusmc.hmccosmetics.config.Settings;
import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticSlot;
import com.hibiscusmc.hmccosmetics.cosmetic.set.CosmeticSet;
import com.hibiscusmc.hmccosmetics.cosmetic.set.CosmeticSets;
import com.hibiscusmc.hmccosmetics.cosmetic.types.CosmeticArmorType;
import com.hibiscusmc.hmccosmetics.gui.MenuEntryContext;
import com.hibiscusmc.hmccosmetics.gui.ShadeProfile;
import com.hibiscusmc.hmccosmetics.gui.ShadeState;
import com.hibiscusmc.hmccosmetics.gui.action.Actions;
import com.hibiscusmc.hmccosmetics.gui.type.Type;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import com.hibiscusmc.hmccosmetics.util.scheduler.HMCCScheduler;
import me.lojosho.hibiscuscommons.config.serializer.ItemSerializer;
import me.lojosho.shaded.configurate.ConfigurationNode;
import me.lojosho.shaded.configurate.serialize.SerializationException;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A menu entry representing a {@link CosmeticSet}: clicking equips or unequips every
 * member of the set together. Config key: {@code set: <id>}.
 */
public class TypeCosmeticSet extends Type {

    public TypeCosmeticSet() {
        super("cosmetic-set");
    }

    @Override
    public void run(Player viewer, CosmeticHolder cosmeticHolder, ConfigurationNode config, ClickType clickType) {
        MessagesUtil.sendDebugMessages("Running Cosmetic Set Click Type");
        CosmeticSet set = resolveSet(config);
        if (set == null) {
            MessagesUtil.sendDebugMessages("No Cosmetic Set Found");
            MessagesUtil.sendMessage(viewer, "invalidCosmetic");
            return;
        }

        final List<String> actionStrings = new ArrayList<>();
        final ConfigurationNode actionConfig = config.node("actions");

        if (!set.canEquip(viewer, cosmeticHolder, false)) {
            MessagesUtil.sendDebugMessages("No Cosmetic Set Permission");
            MessagesUtil.sendMessage(viewer, "noCosmeticPermission");
            try {
                if (!actionConfig.node("noPermission").virtual()) actionStrings.addAll(actionConfig.node("noPermission").getList(String.class));
                Actions.runActions(viewer, cosmeticHolder, actionStrings);
            } catch (SerializationException e) {
                e.printStackTrace();
            }
            return;
        }

        boolean isUnEquippingSet = set.isEquipped(cosmeticHolder);

        String requiredClick;
        if (isUnEquippingSet) requiredClick = Settings.getCosmeticUnEquipClickType();
        else requiredClick = Settings.getCosmeticEquipClickType();

        final boolean isRequiredClick = requiredClick.equalsIgnoreCase("ANY") || (clickType != null && requiredClick.equalsIgnoreCase(clickType.name()));
        if (!isRequiredClick) isUnEquippingSet = false;

        try {
            if (!actionConfig.node("any").virtual()) actionStrings.addAll(actionConfig.node("any").getList(String.class));

            if (clickType != null) {
                if (clickType.isLeftClick()) {
                    if (!actionConfig.node("leftClick").virtual()) actionStrings.addAll(actionConfig.node("leftClick").getList(String.class));
                }
                if (clickType.isRightClick()) {
                    if (!actionConfig.node("rightClick").virtual()) actionStrings.addAll(actionConfig.node("rightClick").getList(String.class));
                }
                if (clickType.equals(ClickType.SHIFT_LEFT)) {
                    if (!actionConfig.node("shiftLeftClick").virtual()) actionStrings.addAll(actionConfig.node("shiftLeftClick").getList(String.class));
                }
                if (clickType.equals(ClickType.SHIFT_RIGHT)) {
                    if (!actionConfig.node("shiftRightClick").virtual()) actionStrings.addAll(actionConfig.node("shiftRightClick").getList(String.class));
                }
            }

            if (isUnEquippingSet) {
                if (cosmeticHolder instanceof CosmeticUser user) {
                    PlayerSetUnequipEvent event = new PlayerSetUnequipEvent(user, set);
                    Bukkit.getPluginManager().callEvent(event);
                    if (event.isCancelled()) return;
                }
                if (!actionConfig.node("onUnequip").virtual()) actionStrings.addAll(actionConfig.node("onUnequip").getList(String.class));
                MessagesUtil.sendDebugMessages("onUnequip set " + set.getId());
                set.unequip(cosmeticHolder);
            } else if (isRequiredClick) {
                if (cosmeticHolder instanceof CosmeticUser user) {
                    PlayerSetEquipEvent event = new PlayerSetEquipEvent(user, set);
                    Bukkit.getPluginManager().callEvent(event);
                    if (event.isCancelled()) return;
                }
                if (!actionConfig.node("onEquip").virtual()) actionStrings.addAll(actionConfig.node("onEquip").getList(String.class));
                MessagesUtil.sendDebugMessages("onEquip set " + set.getId());
                set.equip(cosmeticHolder);
            }

            Actions.runActions(viewer, cosmeticHolder, actionStrings);
        } catch (SerializationException e) {
            e.printStackTrace();
        }

        for (CosmeticSlot slot : set.getSlots()) {
            cosmeticHolder.updateCosmetic(slot);
        }
        // Fixes issue with offhand cosmetics not appearing, mirroring TypeCosmetic
        for (Cosmetic member : set.getMembers()) {
            if (member instanceof CosmeticArmorType armor && armor.getEquipSlot().equals(EquipmentSlot.OFF_HAND)) {
                HMCCScheduler.runEntityLater(viewer, () -> cosmeticHolder.updateCosmetic(member.getSlot()), 1);
            }
        }
        MessagesUtil.sendDebugMessages("Finished Set Type Click Run");
    }

    @Override
    public ItemStack setItem(@NotNull Player viewer, @NotNull CosmeticHolder cosmeticHolder, @NotNull ConfigurationNode config, @NotNull ItemStack itemStack, int slot) {
        if (itemStack.hasItemMeta()) itemStack.setItemMeta(processItemMeta(viewer, itemStack.getItemMeta()));

        CosmeticSet set = resolveSet(config);
        if (set == null) return itemStack;

        if (set.isEquipped(cosmeticHolder) && !config.node("equippedItem").virtual()) {
            return overrideItem(viewer, config, config.node("equippedItem"), itemStack);
        }

        if (!set.canEquip(viewer, cosmeticHolder, true) && !config.node("lockedItem").virtual()) {
            return overrideItem(viewer, config, config.node("lockedItem"), itemStack);
        }
        return itemStack;
    }

    @Override
    @Nullable
    public ShadeProfile shadeProfile(@NotNull MenuEntryContext context) {
        CosmeticSet set = resolveSet(context.configOrEmpty());
        if (set == null) return null;

        ShadeState state;
        if (set.isEquipped(context.holder())) state = ShadeState.EQUIPPED;
        else if (set.canEquip(context.viewer(), context.holder(), true)) state = ShadeState.EQUIPPABLE;
        else state = ShadeState.LOCKED;

        // Sets have no single shading item model; MODERN shading only applies the dye color.
        return new ShadeProfile(state, null);
    }

    @Nullable
    private static CosmeticSet resolveSet(@NotNull ConfigurationNode config) {
        String setId = config.node("set").getString();
        if (setId == null) return null;
        return CosmeticSets.getSet(setId);
    }

    @NotNull
    private ItemStack overrideItem(@NotNull Player viewer, @NotNull ConfigurationNode config, @NotNull ConfigurationNode overrideNode, @NotNull ItemStack fallback) {
        // If not defined, use the material defined in the regular item
        try {
            if (overrideNode.node("material").virtual()) overrideNode.node("material").set(config.node("item", "material").getString());
        } catch (SerializationException e) {
            e.printStackTrace();
        }

        ItemStack itemStack;
        try {
            itemStack = ItemSerializer.INSTANCE.deserialize(ItemStack.class, overrideNode);
        } catch (SerializationException e) {
            return fallback;
        }
        if (itemStack == null) return fallback;
        if (itemStack.hasItemMeta()) itemStack.setItemMeta(processItemMeta(viewer, itemStack.getItemMeta()));
        return itemStack;
    }
}
