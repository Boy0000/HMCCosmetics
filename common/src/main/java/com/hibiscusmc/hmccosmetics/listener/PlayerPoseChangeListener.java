package com.hibiscusmc.hmccosmetics.listener;

import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import com.hibiscusmc.hmccosmetics.user.CosmeticUsers;
import com.hibiscusmc.hmccosmetics.user.manager.UserDisplayBackpackManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPoseChangeEvent;

/**
 * Drives {@code leftRotation} updates on display-backed backpacks the moment a
 * player's pose changes, instead of waiting for the periodic dispatch tick.
 * Non-player entities and players without a display-backed backpack are ignored.
 */
public class PlayerPoseChangeListener implements Listener {

    @EventHandler
    public void onPoseChange(EntityPoseChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        CosmeticUser user = CosmeticUsers.getUser(player);
        if (user == null) return;

        UserDisplayBackpackManager manager = user.getUserDisplayBackpackManager();
        if (manager == null) return;

        manager.updatePoseRotation(event.getPose());
    }
}
