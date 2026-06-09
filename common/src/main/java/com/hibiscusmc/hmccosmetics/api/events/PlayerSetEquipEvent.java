package com.hibiscusmc.hmccosmetics.api.events;

import com.hibiscusmc.hmccosmetics.cosmetic.set.CosmeticSet;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/**
 * Called when a player equips a {@link CosmeticSet}. Cancelling aborts the whole set;
 * the per-member {@link PlayerCosmeticEquipEvent}s still fire for each member afterwards.
 */
public class PlayerSetEquipEvent extends PlayerCosmeticEvent implements Cancellable {
    private static final HandlerList HANDLER_LIST = new HandlerList();

    private final CosmeticSet set;

    private boolean cancel = false;

    public PlayerSetEquipEvent(@NotNull CosmeticUser who, @NotNull CosmeticSet set) {
        super(who);
        this.set = set;
    }

    /**
     * Gets the {@link CosmeticSet} being equipped in this event.
     *
     * @return the set which is being equipped in this event
     */
    @NotNull
    public CosmeticSet getSet() {
        return set;
    }

    @Override
    public boolean isCancelled() {
        return cancel;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancel = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLER_LIST;
    }

    public static @NotNull HandlerList getHandlerList() {
        return HANDLER_LIST;
    }
}
