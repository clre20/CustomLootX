package clre20.customLootX.storage;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/** 運行資料文件 id。 */
public final class StorageIds {

    public static final String RUNTIME_PREFIX = "runtime/";
    public static final String PLAYER_PREFIX = "player/";

    public static final String VAULT = RUNTIME_PREFIX + "vault";
    public static final String SPAWNER = RUNTIME_PREFIX + "spawner";
    public static final String ARCHAEOLOGY = RUNTIME_PREFIX + "archaeology";
    public static final String LOOT_LIMITS = RUNTIME_PREFIX + "loot_limits";
    public static final String CHEST = RUNTIME_PREFIX + "chest";
    public static final String RENAMES = RUNTIME_PREFIX + "renames";

    /** 所有伺服器自己的運行文件 (不含 runtime/ 前綴) */
    public static final List<String> RUNTIME_DOCS = List.of("vault", "spawner", "archaeology", "loot_limits", "chest", "renames");

    private static final Pattern RUNTIME = Pattern.compile("^runtime/[a-z_]{1,32}$");
    private static final Pattern PLAYER = Pattern.compile("^player/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");

    private StorageIds() {
    }

    public static String player(UUID uuid) {
        return PLAYER_PREFIX + uuid.toString();
    }

    public static boolean isValid(String id) {
        return id != null && (RUNTIME.matcher(id).matches() || PLAYER.matcher(id).matches());
    }

    /** 玩家資料可跨伺服器共用；其餘運行資料屬於單一伺服器 (依 server-id 區分)。 */
    public static boolean isShared(String id) {
        return id != null && id.startsWith(PLAYER_PREFIX);
    }
}
