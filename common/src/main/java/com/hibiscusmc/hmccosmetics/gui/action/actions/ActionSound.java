package com.hibiscusmc.hmccosmetics.gui.action.actions;

import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticHolder;
import com.hibiscusmc.hmccosmetics.gui.action.Action;
import com.hibiscusmc.hmccosmetics.util.MessagesUtil;
import org.bukkit.entity.Player;

import java.util.logging.Level;

public class ActionSound extends Action {
    // [SOUND] minecraft:test 1 1

    public ActionSound() {
        super("sound");
    }

    @Override
    public void run(Player viewer, CosmeticHolder cosmeticHolder, String raw) {
        String[] processedString = raw.split(" ");

        String soundName = processedString[0];
        float volume = processedString.length > 2 ? Float.parseFloat(processedString[1]) : 1;
        float pitch = processedString.length > 2 ? Float.parseFloat(processedString[2]) : 1;

        MessagesUtil.sendDebugMessages("Attempting to play " + soundName, Level.INFO);

        viewer.playSound(viewer.getLocation(), soundName, volume, pitch);
    }
}
