package com.hibiscusmc.hmccosmetics.gui.action.actions;

import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.action.Action;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import org.bukkit.entity.Player;

public class ActionCosmeticHide extends Action {

    public ActionCosmeticHide() {
        super("hide");
    }

    @Override
    public void run(Player viewer, CosmeticHolder cosmeticHolder, String raw) {
        if (!(cosmeticHolder instanceof CosmeticUser user)) return;
        if (user.isHidden()) return;
        user.hideCosmetics(CosmeticUser.HiddenReason.ACTION);
    }
}
