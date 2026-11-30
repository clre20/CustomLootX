package clre20.customLootX.model;

import clre20.customLootX.config.Lang;

public enum DraftType {
    SUSPICIOUS("suspicious", Lang.t("text.draft-type.misc.m1")),
    VAULT("vault", Lang.t("text.draft-type.misc.m2")),
    SPAWNER("spawner", Lang.t("text.draft-type.misc.m3"));

    private final String folderName;
    private final String displayName;

    DraftType(String folderName, String displayName) {
        this.folderName = folderName;
        this.displayName = displayName;
    }

    public String getFolderName() {
        return folderName;
    }

    public String getDisplayName() {
        return displayName;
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
