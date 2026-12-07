package clre20.customLootX.model;

import clre20.customLootX.config.Lang;

/**
 * 補貨方式。任何模式都可以用 /clx chestreset 強制補貨。
 */
public enum ChestRefillMode {
    /** 個人冷卻 (每人一份)：自己那份產生後經過設定時間，下次打開重新產生 */
    PLAYER_COOLDOWN(true, false, true),
    /** 全服冷卻 (全服共用)：補貨後第一次被打開開始計時，時間到下次打開重新產生 */
    GLOBAL_COOLDOWN(false, true, true),
    /** 定時重置：每隔固定時間 (對齊整點週期) 所有內容失效，下次打開重新產生 */
    TIMED(true, true, true),
    /** 不自動重置：每人一份＝每人只領一次；全服共用＝只產生一次。只能用指令重置 */
    MANUAL(true, true, false);

    private final boolean perPlayer;
    private final boolean shared;
    private final boolean usesTime;

    ChestRefillMode(boolean perPlayer, boolean shared, boolean usesTime) {
        this.perPlayer = perPlayer;
        this.shared = shared;
        this.usesTime = usesTime;
    }

    public boolean supports(ChestDistribution d) {
        return d == ChestDistribution.SHARED ? shared : perPlayer;
    }

    public boolean usesTime() {
        return usesTime;
    }

    public String getDisplay(ChestDistribution d) {
        if (this == MANUAL) {
            return Lang.t("chest.enum.refill.manual-" + (d == ChestDistribution.SHARED ? "shared" : "player"));
        }
        return Lang.t("chest.enum.refill." + name().toLowerCase().replace('_', '-'));
    }

    /** 依分配方式找下一個可用模式 */
    public ChestRefillMode next(ChestDistribution d) {
        ChestRefillMode[] v = values();
        for (int i = 1; i <= v.length; i++) {
            ChestRefillMode m = v[(ordinal() + i) % v.length];
            if (m.supports(d)) return m;
        }
        return this;
    }

    public static ChestRefillMode defaultFor(ChestDistribution d) {
        return d == ChestDistribution.SHARED ? GLOBAL_COOLDOWN : PLAYER_COOLDOWN;
    }

    public static ChestRefillMode fromString(String s) {
        if (s == null) return PLAYER_COOLDOWN;
        try {
            return valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return PLAYER_COOLDOWN;
        }
    }
}
