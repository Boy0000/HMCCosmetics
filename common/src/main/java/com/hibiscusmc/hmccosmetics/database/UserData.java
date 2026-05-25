package com.hibiscusmc.hmccosmetics.database;

import com.hibiscusmc.hmccosmetics.cosmetic.Cosmetic;
import com.hibiscusmc.hmccosmetics.cosmetic.CosmeticSlot;
import com.hibiscusmc.hmccosmetics.user.CosmeticUser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class UserData {

    private UUID owner;
    private HashMap<CosmeticSlot, Map.Entry<Cosmetic, Integer>> cosmetics;
    private ArrayList<CosmeticUser.HiddenReason> hiddenReasons;

    public UserData(UUID owner) {
        this.owner = owner;
        this.cosmetics = new HashMap<>();
        this.hiddenReasons = new ArrayList<>();
    }

    public void addCosmetic(CosmeticSlot slot, Cosmetic cosmetic, Integer color) {
        cosmetics.put(slot, Map.entry(cosmetic, color));
    }

    public void addHiddenReason(CosmeticUser.HiddenReason reason) {
        hiddenReasons.add(reason);
    }

    public UUID getOwner() {
        return owner;
    }

    public HashMap<CosmeticSlot, Map.Entry<Cosmetic, Integer>> getCosmetics() {
        return cosmetics;
    }

    public void setCosmetics(HashMap<CosmeticSlot, Map.Entry<Cosmetic, Integer>> cosmetics) {
        this.cosmetics = cosmetics;
    }

    public ArrayList<CosmeticUser.HiddenReason> getHiddenReasons() {
        return hiddenReasons;
    }
}
