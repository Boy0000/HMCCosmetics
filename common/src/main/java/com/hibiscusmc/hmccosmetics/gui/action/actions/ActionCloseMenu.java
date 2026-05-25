package com.hibiscusmc.hmccosmetics.gui.action.actions;

import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.action.Action;
import org.bukkit.entity.Player;

public class ActionCloseMenu extends Action {

    public ActionCloseMenu() {
        super("close");
    }

    @Override
    public void run(Player viewer, CosmeticHolder cosmeticHolder, String raw) {
        viewer.closeInventory();
    }
}
