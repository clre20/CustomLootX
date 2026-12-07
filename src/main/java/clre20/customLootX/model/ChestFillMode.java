package clre20.customLootX.model;

import clre20.customLootX.config.Lang;

/** 戰利品擺放方式 */
public enum ChestFillMode {
    /** 依機率抽 N～M 件，放在隨機格子 (獎池機率總和 100%) */
    RANDOM,
    /** 照設定的格子擺放，每一格各自有出現機率 */
    FIXED;

    public String getDisplay() {
        return Lang.t("chest.enum.fill." + name().toLowerCase());
    }

    public static ChestFillMode fromString(String s) {
        if (s == null) return RANDOM;
        try {
            return valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return RANDOM;
        }
    }
}
