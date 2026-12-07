package clre20.customLootX.model;

import clre20.customLootX.config.Lang;

public enum DraftType {
    SUSPICIOUS("suspicious", "text.draft-type.misc.m1"),
    VAULT("vault", "text.draft-type.misc.m2"),
    SPAWNER("spawner", "text.draft-type.misc.m3"),
    CHEST("chest", "chest.draft-type");

    private final String folderName;
    private final String displayKey;

    DraftType(String folderName, String displayKey) {
        this.folderName = folderName;
        this.displayKey = displayKey;
    }

    public String getFolderName() {
        return folderName;
    }

    public String getDisplayName() {
        // 每次讀取 messages.yml，/clx reload 後立即生效
        return Lang.t(displayKey);
    }

    public static DraftType fromString(String name) {
        if (name == null) return null;
        for (DraftType t : values()) {
            if (t.name().equalsIgnoreCase(name) || t.folderName.equalsIgnoreCase(name)) {
                return t;
            }
        }
        return null;
    }
}
