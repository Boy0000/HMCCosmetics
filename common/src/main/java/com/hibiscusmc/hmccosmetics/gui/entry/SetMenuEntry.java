package com.hibiscusmc.hmccosmetics.gui.entry;

import com.hibiscusmc.hmccosmetics.cosmetic.set.CosmeticSet;
import com.hibiscusmc.hmccosmetics.gui.MenuEntry;
import com.hibiscusmc.hmccosmetics.gui.MenuEntryContext;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.ShadeProfile;
import com.hibiscusmc.hmccosmetics.gui.type.Type;
import com.hibiscusmc.hmccosmetics.gui.type.Types;
import me.lojosho.shaded.configurate.ConfigurationNode;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A generated entry representing a {@link CosmeticSet}, used by auto-populating pane
 * sources. Equip/unequip behavior is delegated to the registered cosmetic-set type
 * through a synthetic configuration node, so generated entries behave exactly like
 * config-declared {@code type: cosmetic-set} items.
 */
public class SetMenuEntry implements MenuEntry {

    private final CosmeticSet set;
    private final ConfigurationNode config;
    private final ItemStack displayItem;

    public SetMenuEntry(@NotNull CosmeticSet set, @NotNull ConfigurationNode config, @Nullable ItemStack displayItem) {
        this.set = set;
        this.config = config;
        this.displayItem = displayItem;
    }

    @Override
    @Nullable
    public ItemStack render(@NotNull MenuView view, int slot) {
        ItemStack itemStack = displayItem != null ? displayItem.clone() : set.getDisplayItem();
        if (itemStack == null) return null;
        Type type = Types.getType("cosmetic-set");
        if (type == null || !itemStack.hasItemMeta()) return itemStack;
        return type.setItem(new MenuEntryContext(view, config, null, slot), itemStack);
    }

    @Override
    public void click(@NotNull MenuView view, int slot, ClickType clickType) {
        Type type = Types.getType("cosmetic-set");
        if (type != null) type.run(new MenuEntryContext(view, config, null, slot), clickType);
    }

    @Override
    @Nullable
    public ShadeProfile shadeProfile(@NotNull MenuView view) {
        Type type = Types.getType("cosmetic-set");
        if (type == null) return null;
        return type.shadeProfile(new MenuEntryContext(view, config, null, -1));
    }

    @NotNull
    public CosmeticSet getSet() {
        return set;
    }
}
