package clre20.customLootX.storage;

import clre20.customLootX.CustomLootX;
import clre20.customLootX.config.Lang;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 運行資料儲存入口：依 config.yml 的 storage.type 建立 YAML / SQLite / MySQL 儲存，
 * 第一次改用資料庫時把舊的 YAML 運行資料匯入，原檔搬到 data/legacy-backup/ 保留。
 * storage 設定只在伺服器啟動時套用 (/clx reload 不會切換儲存方式)。
 */
public final class Storage {

    private static final Pattern SERVER_ID = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");
    private static final Pattern TABLE_PREFIX = Pattern.compile("^[A-Za-z0-9_]{0,32}$");

    private static volatile DocumentStore store;

    private Storage() {
    }

    public static DocumentStore store() {
        return store;
    }

    public static void init(CustomLootX plugin) {
        FileConfiguration cfg = plugin.getConfig();
        String type = cfg.getString("storage.type", "sqlite").trim().toLowerCase();
        String serverId = cfg.getString("storage.server-id", "default").trim();
        if (!SERVER_ID.matcher(serverId).matches()) {
            plugin.logWarn(Lang.t("storage.invalid-server-id", "value", serverId));
            serverId = "default";
        }
        String prefix = cfg.getString("storage.table-prefix", "clx_").trim();
        if (!TABLE_PREFIX.matcher(prefix).matches()) {
            plugin.logWarn(Lang.t("storage.invalid-table-prefix", "value", prefix));
            prefix = "clx_";
        }

        DocumentStore created = null;
        try {
            switch (type) {
                case "yaml" -> created = new YamlDocumentStore(plugin.getDataFolder());
                case "mysql" -> created = SqlDocumentStore.mysql(
                        cfg.getString("storage.mysql.host", "localhost"),
                        cfg.getInt("storage.mysql.port", 3306),
                        cfg.getString("storage.mysql.database", "minecraft"),
                        cfg.getString("storage.mysql.username", "root"),
                        cfg.getString("storage.mysql.password", ""),
                        cfg.getString("storage.mysql.properties", "useSSL=false&characterEncoding=utf8"),
                        prefix, serverId, plugin::logWarn);
                default -> {
                    if (!"sqlite".equals(type)) {
                        plugin.logWarn(Lang.t("storage.unknown-type", "value", type));
                    }
                    File db = sqliteFile(plugin, cfg.getString("storage.sqlite-file", "data/storage.db"));
                    created = SqlDocumentStore.sqlite(db, prefix, serverId, plugin::logWarn);
                }
            }
        } catch (Exception e) {
            plugin.logError(Lang.t("storage.connect-failed", "type", type, "error", e.getMessage()));
            created = null;
        }
        if (created == null) {
            created = new YamlDocumentStore(plugin.getDataFolder());
            plugin.logWarn(Lang.t("storage.fallback-yaml"));
        }
        store = created;
        plugin.logConsole(Lang.t("storage.using", "type", created.type()));

        if (!(created instanceof YamlDocumentStore)) {
            importLegacyYaml(plugin, created);
        }
    }

    /** SQLite 檔案只能放在插件資料夾內 */
    private static File sqliteFile(CustomLootX plugin, String raw) throws IOException {
        File base = plugin.getDataFolder().getCanonicalFile();
        String name = (raw == null || raw.isBlank()) ? "data/storage.db" : raw.trim();
        File f = new File(base, name).getCanonicalFile();
        if (!f.toPath().startsWith(base.toPath())) {
            plugin.logWarn(Lang.t("storage.invalid-sqlite-file", "value", name));
            f = new File(base, "data/storage.db");
        }
        return f;
    }

    private static void importLegacyYaml(CustomLootX plugin, DocumentStore target) {
        YamlDocumentStore legacy = new YamlDocumentStore(plugin.getDataFolder());
        List<String> ids = new ArrayList<>(legacy.list(StorageIds.RUNTIME_PREFIX));
        ids.addAll(legacy.list(StorageIds.PLAYER_PREFIX));
        if (ids.isEmpty()) return;

        Path base = plugin.getDataFolder().toPath();
        Path backup = base.resolve("data").resolve("legacy-backup")
                .resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")));
        int ok = 0;
        int failed = 0;
        for (String id : ids) {
            File file = legacy.fileOf(id);
            if (file == null) continue;
            try {
                target.save(id, legacy.load(id));
                Path rel = base.relativize(file.toPath());
                Path dest = backup.resolve(rel);
                Files.createDirectories(dest.getParent());
                Files.move(file.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
                ok++;
            } catch (Exception e) {
                failed++;
                plugin.logWarn(Lang.t("storage.import-failed", "id", id, "error", e.getMessage()));
            }
        }
        plugin.logConsole(Lang.t("storage.imported", "count", ok, "failed", failed, "type", target.type(),
                "folder", base.relativize(backup).toString().replace('\\', '/')));
    }

    public static void shutdown() {
        DocumentStore s = store;
        if (s != null) {
            s.close();
        }
    }
}
