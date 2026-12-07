package clre20.customLootX.model;

import clre20.customLootX.config.Lang;

/** 自訂箱子的戰利品分配方式 */
public enum ChestDistribution {
    /** 每位玩家看到自己的一份 (虛擬介面，方塊本身不放物品) */
    PER_PLAYER,
    /** 全服共用一份 (物品放在方塊本身，先拿先得) */
    SHARED;

    public String getDisplay() {
        return Lang.t("chest.enum.distribution." + name().toLowerCase());
    }

    public static ChestDistribution fromString(String s) {
        if (s == null) return PER_PLAYER;
        try {
            return valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return PER_PLAYER;
        }
    }
}
