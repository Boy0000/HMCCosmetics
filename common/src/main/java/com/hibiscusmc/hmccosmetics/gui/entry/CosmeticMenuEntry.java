package com.hibiscusmc.hmccosmetics.gui.entry;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuEntryContext;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.ShadeProfile;
import com.hibiscusmc.hmccosmetics.gui.ShadeState;
import com.hibiscusmc.hmccosmetics.gui.type.Type;
import com.hibiscusmc.hmccosmetics.gui.type.Types;
import me.lojosho.shaded.configurate.ConfigurationNode;
import net.kyori.adventure.key.Key;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A generated entry representing a single cosmetic, used by auto-populating pane
 * sources. Equip/unequip behavior is delegated to the registered cosmetic type
 * through a synthetic configuration node carrying the cosmetic id (plus any
 * pane-level templates), so generated entries behave exactly like config-declared
 * {@code type: cosmetic} items.
 */
public class CosmeticMenuEntry implements MenuEntry {

    private final Cosmetic cosmetic;
    private final ConfigurationNode config;
    private final ItemStack displayItem;

    public CosmeticMenuEntry(@NotNull Cosmetic cosmetic, @NotNull ConfigurationNode config, @Nullable ItemStack displayItem) {
        this.cosmetic = cosmetic;
        this.config = config;
        this.displayItem = displayItem;
    }

    @Override
    @Nullable
    public ItemStack render(@NotNull MenuView view, int slot) {
        ItemStack itemStack = displayItem != null ? displayItem.clone() : cosmetic.getItem();
        if (itemStack == null) return null;
        Type type = Types.getType("cosmetic");
        if (type == null || !itemStack.hasItemMeta()) return itemStack;
        return type.setItem(new MenuEntryContext(view, config, cosmetic, slot), itemStack);
    }

    @Override
    public void click(@NotNull MenuView view, int slot, ClickType clickType) {
        Type type = Types.getType("cosmetic");
        if (type != null) type.run(new MenuEntryContext(view, config, cosmetic, slot), clickType);
    }

    @Override
    @NotNull
    public ShadeProfile shadeProfile(@NotNull MenuView view) {
        CosmeticHolder holder = view.getHolder();
        ShadeState state;
        if (holder.hasCosmeticInSlot(cosmetic)) state = ShadeState.EQUIPPED;
        else if (holder.canEquipCosmetic(cosmetic, true)) state = ShadeState.EQUIPPABLE;
        else state = ShadeState.LOCKED;

        return new ShadeProfile(state, Key.key("hmccosmetics", cosmetic.getId() + "_shading"));
    }

    @NotNull
    public Cosmetic getCosmetic() {
        return cosmetic;
    }

    @NotNull
    public ConfigurationNode getConfig() {
        return config;
    }
}
