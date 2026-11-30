package clre20.customLootX.config;

import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * messages.yml 的靜態讀取入口（給不方便拿到 ConfigManager 的地方用）。
 * {名稱} 會換成對應的值；% 開頭的變數由呼叫端自行替換。
 */
public final class Lang {

    private static volatile YamlConfiguration messages = new YamlConfiguration();

    private Lang() {
    }

    static void bind(YamlConfiguration loaded) {
        messages = loaded;
    }

    public static String t(String path, Object... pairs) {
        String s = messages.getString(path);
        if (s == null) s = path;
        return apply(s, pairs);
    }

    public static List<String> lines(String path, Object... pairs) {
        List<String> raw = messages.getStringList(path);
        List<String> out = new ArrayList<>(raw.size());
        for (String s : raw) out.add(apply(s, pairs));
        return out;
    }

    /** 物品或生物的顯示名稱（names.material.stone 這類），沒有設定時回傳 null。 */
    public static String name(String kind, String id) {
        return messages.getString("names." + kind + "." + id.toLowerCase(java.util.Locale.ROOT));
    }

    private static String apply(String s, Object... pairs) {
        if (s.contains("%prefix%")) s = s.replace("%prefix%", messages.getString("prefix", ""));
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            s = s.replace("{" + pairs[i] + "}", String.valueOf(pairs[i + 1]));
        }
        return s;
    }
}
