package com.hibiscusmc.hmccosmetics.gui.action.actions;

import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.action.Action;
import com.hibiscusmc.hmccosmetics.gui.search.MenuSearch;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import org.bukkit.entity.Player;

/**
 * Opens the search dialog for the viewer's open menu (Minecraft 1.21.6+). On older
 * servers the {@code searchUnavailable} message is sent instead.
 * Usage: {@code [SEARCH]}
 */
public class ActionSearch extends Action {

    public ActionSearch() {
        super("search");
    }

    @Override
    public void run(Player viewer, CosmeticHolder cosmeticHolder, String raw) {
        MenuView view = MenuView.getOpenView(viewer.getUniqueId());
        if (view == null) return;

        if (!MenuSearch.open(view)) {
            MessagesUtil.sendMessage(viewer, "searchUnavailable");
        }
    }
}
