package clre20.customLootX.model;

import clre20.customLootX.config.Lang;

/**
 * 試煉寶庫冷卻與重置模式
 */
public enum VaultCooldownMode {

    /**
     * 個人獨立冷卻：每位玩家各自計算時間，倒數結束後該玩家可再次開鎖。
     */
    PLAYER_COOLDOWN("text.vault-cooldown-mode.misc.m1"),

    /**
     * 全域冷卻：一旦有人開啟，整個寶庫進入關閉冷卻狀態，倒數結束後全體重置。
     */
    GLOBAL_COOLDOWN("text.vault-cooldown-mode.misc.m2"),

    /**
     * 終生一次：每位玩家僅能開啟一次（原版寶庫特性）。
     */
    ONCE_PER_PLAYER("text.vault-cooldown-mode.misc.m3");

    private final String displayKey;

    VaultCooldownMode(String displayKey) {
        this.displayKey = displayKey;
    }

    /** 每次讀取 messages.yml，/clx reload 後立即生效 (原本在類別載入時就固定下來) */
    public String getDisplay() {
        return Lang.t(displayKey);
    }

    public VaultCooldownMode next() {
        VaultCooldownMode[] values = values();
        return values[(this.ordinal() + 1) % values.length];
    }

    public static VaultCooldownMode fromString(String str) {
        if (str == null) return PLAYER_COOLDOWN;
        try {
            return VaultCooldownMode.valueOf(str.toUpperCase());
        } catch (IllegalArgumentException e) {
            return PLAYER_COOLDOWN;
        }
    }
}
