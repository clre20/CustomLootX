package clre20.customLootX.storage;

import clre20.customLootX.util.AsyncIO;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * YAML 檔案儲存：沿用 3.9 以前的檔案位置與格式 (以資料夾分類)。
 * <ul>
 *     <li>{@code runtime/xxx} -> {@code data/xxx_runtime.yml} (出貨上限為 {@code data/loot_limits.yml})</li>
 *     <li>{@code player/<uuid>} -> {@code playerdata/<uuid>.yml}</li>
 * </ul>
 */
public final class YamlDocumentStore implements DocumentStore {

    private final File dataFolder;
    private final File playerFolder;

    public YamlDocumentStore(File pluginFolder) {
        this.dataFolder = new File(pluginFolder, "data");
        this.playerFolder = new File(pluginFolder, "playerdata");
    }

    /** 文件 id 對應的檔案；id 不合法時回傳 null (不會組出資料夾外的路徑)。 */
    File fileOf(String id) {
        if (!StorageIds.isValid(id)) return null;
        if (id.startsWith(StorageIds.PLAYER_PREFIX)) {
            return new File(playerFolder, id.substring(StorageIds.PLAYER_PREFIX.length()) + ".yml");
        }
        String name = id.substring(StorageIds.RUNTIME_PREFIX.length());
        String file = LEGACY_NAMES.getOrDefault(name, name + "_runtime");
        return new File(dataFolder, file + ".yml");
    }

    private static final Map<String, String> LEGACY_NAMES = Map.of("loot_limits", "loot_limits");

    @Override
    public String type() {
        return "yaml";
    }

    @Override
    public YamlConfiguration load(String id) {
        File f = fileOf(id);
        if (f == null || !f.isFile()) return new YamlConfiguration();
        return YamlConfiguration.loadConfiguration(f);
    }

    @Override
    public boolean exists(String id) {
        File f = fileOf(id);
        return f != null && f.isFile();
    }

    @Override
    public void save(String id, YamlConfiguration yaml) throws IOException {
        File f = fileOf(id);
        if (f == null) throw new IOException("invalid document id: " + id);
        AsyncIO.writeYamlAtomic(yaml, f);
    }

    @Override
    public void delete(String id) {
        File f = fileOf(id);
        if (f != null && f.isFile()) {
            f.delete();
        }
    }

    @Override
    public List<String> list(String prefix) {
        List<String> out = new ArrayList<>();
        if (StorageIds.PLAYER_PREFIX.equals(prefix)) {
            File[] files = playerFolder.listFiles((d, n) -> n.endsWith(".yml"));
            if (files == null) return out;
            for (File f : files) {
                String base = f.getName().substring(0, f.getName().length() - 4);
                try {
                    UUID.fromString(base);
                    out.add(StorageIds.PLAYER_PREFIX + base);
                } catch (IllegalArgumentException ignored) {
                }
            }
        } else if (StorageIds.RUNTIME_PREFIX.equals(prefix)) {
            for (String name : StorageIds.RUNTIME_DOCS) {
                String id = StorageIds.RUNTIME_PREFIX + name;
                if (exists(id)) out.add(id);
            }
        }
        return out;
    }

    @Override
    public void close() {
    }
}
