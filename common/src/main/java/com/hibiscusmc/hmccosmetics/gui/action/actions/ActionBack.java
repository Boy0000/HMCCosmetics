package com.hibiscusmc.hmccosmetics.gui.action.actions;

import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.action.Action;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import org.bukkit.entity.Player;

/**
 * Navigates a directory pane of the viewer's open menu one category level up.
 * Usage: {@code [BACK] <pane>}. No-op when the pane is already at its root.
 */
public class ActionBack extends Action {

    public ActionBack() {
        super("back");
    }

    @Override
    public void run(Player viewer, CosmeticHolder cosmeticHolder, String raw) {
        MenuView view = MenuView.getOpenView(viewer.getUniqueId());
        if (view == null) return;

        String pane = raw == null ? "" : raw.trim();
        if (pane.isEmpty()) {
            MessagesUtil.sendDebugMessages("Invalid [BACK] action, expected '<pane>'");
            return;
        }

        view.navigateBack(pane);
    }
}
