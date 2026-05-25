package com.hibiscusmc.hmccosmetics.gui.action;

import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public abstract class Action {

    private final String id;

    public Action(@NotNull String id) {
        this.id = id.toUpperCase();
        Actions.addAction(this);
    }

    public String getId() {
        return this.id;
    }

    public abstract void run(Player viewer, CosmeticHolder cosmeticHolder, String raw);
}
