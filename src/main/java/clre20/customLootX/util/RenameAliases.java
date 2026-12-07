package clre20.customLootX.util;

import clre20.customLootX.storage.Storage;
import clre20.customLootX.storage.StorageIds;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 配置改名後的舊名稱對照 (舊名 -> 新名)。
 * 已放置的寶庫 / 生怪磚 / 可疑方塊與玩家手上的物品記錄的是舊名稱，
 * 改名後透過這份對照仍能找到新配置，不會變成「找不到配置」。
 */
public final class RenameAliases {

    private static final Map<String, Map<String, String>> ALIASES = new ConcurrentHashMap<>();
    private static volatile Consumer<String> warn = s -> {
    };

    private RenameAliases() {
    }

    public static void load(Consumer<String> warner) {
        warn = warner;
        ALIASES.clear();
        YamlConfiguration y = Storage.store().load(StorageIds.RENAMES);
        for (String type : y.getKeys(false)) {
            var sec = y.getConfigurationSection(type);
            if (sec == null) continue;
            Map<String, String> m = new ConcurrentHashMap<>();
            for (String k : sec.getKeys(false)) {
                String v = sec.getString(k);
                if (v != null) m.put(k.toLowerCase(Locale.ROOT), v.toLowerCase(Locale.ROOT));
            }
            ALIASES.put(type, m);
        }
    }

    /** 記錄改名；若舊名本來就有人指向，也一併改指新名 */
    public static void record(String type, String oldName, String newName) {
        if (oldName == null || newName == null) return;
        String o = oldName.toLowerCase(Locale.ROOT);
        String n = newName.toLowerCase(Locale.ROOT);
        if (o.equals(n)) return;
        Map<String, String> m = ALIASES.computeIfAbsent(type, k -> new ConcurrentHashMap<>());
        m.replaceAll((k, v) -> v.equals(o) ? n : v);
        m.put(o, n);
        m.remove(n);
        save();
    }

    /** 找不到配置時，依改名紀錄取得目前名稱 (最多追 8 層)；沒有紀錄回傳 null */
    public static String resolve(String type, String name) {
        if (name == null) return null;
        Map<String, String> m = ALIASES.get(type);
        if (m == null || m.isEmpty()) return null;
        String cur = name.toLowerCase(Locale.ROOT);
        String found = null;
        for (int i = 0; i < 8; i++) {
            String next = m.get(cur);
            if (next == null) break;
            found = next;
            cur = next;
        }
        return found;
    }

    private static void save() {
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<String, Map<String, String>> e : ALIASES.entrySet()) {
            for (Map.Entry<String, String> a : e.getValue().entrySet()) {
                y.set(e.getKey() + "." + a.getKey(), a.getValue());
            }
        }
        AsyncIO.submit(() -> {
            try {
                Storage.store().save(StorageIds.RENAMES, y);
            } catch (Exception ex) {
                warn.accept(clre20.customLootX.config.Lang.t("storage.sql-error", "action", "save", "id", StorageIds.RENAMES, "error", ex.getMessage()));
            }
        });
    }
}
