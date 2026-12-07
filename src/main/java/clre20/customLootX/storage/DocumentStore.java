package clre20.customLootX.storage;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.util.List;

/**
 * 運行資料儲存 (冷卻、出貨紀錄、玩家資料、箱子內容)。
 * <p>
 * 每份資料是一個「文件」，以 id 區分，例如 {@code runtime/vault}、{@code player/<uuid>}。
 * 讀寫一律由 {@link clre20.customLootX.util.AsyncIO} 的單一背景執行緒或啟動/關服流程呼叫，
 * 實作仍以 synchronized 保護，避免例外情況下的並行存取。
 */
public interface DocumentStore {

    /** yaml / sqlite / mysql */
    String type();

    /** 讀取文件；不存在時回傳空的 YamlConfiguration (不會回傳 null)。 */
    YamlConfiguration load(String id);

    boolean exists(String id);

    void save(String id, YamlConfiguration yaml) throws IOException;

    void delete(String id);

    /** 列出指定前綴 (例如 {@code player/}) 底下的所有文件 id。 */
    List<String> list(String prefix);

    void close();
}
