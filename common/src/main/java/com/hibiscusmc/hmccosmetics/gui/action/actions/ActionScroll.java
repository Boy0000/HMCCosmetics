package com.hibiscusmc.hmccosmetics.gui.action.actions;

import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.MenuView;
import com.hibiscusmc.hmccosmetics.gui.action.Action;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * Scrolls a pane of the viewer's open menu by lines.
 * Usage: {@code [SCROLL] <pane> up|down|left|right [lines]}
 */
public class ActionScroll extends Action {

    public ActionScroll() {
        super("scroll");
    }

    @Override
    public void run(Player viewer, CosmeticHolder cosmeticHolder, String raw) {
        MenuView view = MenuView.getOpenView(viewer.getUniqueId());
        if (view == null) return;

        String[] args = raw.trim().split(" ");
        if (args.length < 2) {
            MessagesUtil.sendDebugMessages("Invalid [SCROLL] action, expected '<pane> up|down|left|right [lines]': " + raw);
            return;
        }

        int lines = 1;
        if (args.length >= 3) {
            try {
                lines = Math.max(1, Integer.parseInt(args[2]));
            } catch (NumberFormatException e) {
                MessagesUtil.sendDebugMessages("Invalid [SCROLL] line count: " + args[2]);
            }
        }

        String pane = args[0];
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "down", "right" -> view.step(pane, lines);
            case "up", "left" -> view.step(pane, -lines);
            default -> MessagesUtil.sendDebugMessages("Invalid [SCROLL] direction: " + args[1]);
        }
    }
}
