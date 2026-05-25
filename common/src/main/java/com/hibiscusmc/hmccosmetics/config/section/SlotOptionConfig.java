package com.hibiscusmc.hmccosmetics.config.section;

import org.bukkit.inventory.EquipmentSlot;

public class SlotOptionConfig {

    private final EquipmentSlot slot;
    private final boolean addEnchantments;
    private final boolean requireEmpty;
    private final boolean addElytraComponent;
    private final boolean itemDamagePassThrough;

    public SlotOptionConfig(EquipmentSlot slot, boolean addEnchantments, boolean requireEmpty, boolean addElytraComponent, boolean itemDamagePassThrough) {
        this.slot = slot;
        this.addEnchantments = addEnchantments;
        this.requireEmpty = requireEmpty;
        this.addElytraComponent = addElytraComponent;
        this.itemDamagePassThrough = itemDamagePassThrough;
    }

    public EquipmentSlot getSlot() {
        return slot;
    }

    public boolean isAddEnchantments() {
        return addEnchantments;
    }

    public boolean isRequireEmpty() {
        return requireEmpty;
    }

    public boolean isAddElytraComponent() {
        return addElytraComponent;
    }

    public boolean isItemDamagePassThrough() {
        return itemDamagePassThrough;
    }
}
