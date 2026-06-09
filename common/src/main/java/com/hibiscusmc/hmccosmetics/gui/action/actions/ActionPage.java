package com.hibiscusmc.hmccosmetics.gui.action.actions;

import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.action.Action;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * Pages a scrollable pane of the viewer's open menu.
 * Usage: {@code [PAGE] <pane> next|previous|first|last}
 */
public class ActionPage extends Action {

    public ActionPage() {
        super("page");
    }

    @Override
    public void run(Player viewer, CosmeticHolder cosmeticHolder, String raw) {
        MenuView view = MenuView.getOpenView(viewer.getUniqueId());
        if (view == null) return;

        String[] args = raw.trim().split(" ");
        if (args.length < 2) {
            MessagesUtil.sendDebugMessages("Invalid [PAGE] action, expected '<pane> next|previous|first|last': " + raw);
            return;
        }

        String pane = args[0];
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "next" -> view.step(pane, 1);
            case "previous", "prev" -> view.step(pane, -1);
            case "first" -> view.setOffset(pane, 0);
            case "last" -> view.setOffset(pane, Integer.MAX_VALUE);
            default -> MessagesUtil.sendDebugMessages("Invalid [PAGE] direction: " + args[1]);
        }
    }
}
