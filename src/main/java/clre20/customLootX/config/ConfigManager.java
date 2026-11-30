package clre20.customLootX.config;

import clre20.customLootX.CustomLootX;
import clre20.customLootX.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.*;

public class ConfigManager {

    private final CustomLootX plugin;
    private FileConfiguration config;
    private org.bukkit.configuration.file.YamlConfiguration defaultConfig;
    private String prefix;
    private final Map<String, Sound> sounds = new HashMap<>();
    /** messages.yml（所有顯示文字），預設值為插件內建的 messages.yml。 */
    private volatile org.bukkit.configuration.file.YamlConfiguration messages = new org.bukkit.configuration.file.YamlConfiguration();
    // 日誌格式快取 (logKey -> pattern；空字串代表已停用)，避免每次寫日誌都查詢 YAML 節點樹
    private final Map<String, String> logCache = new java.util.concurrent.ConcurrentHashMap<>();

    private volatile boolean asyncConsoleLog = true;
    private volatile boolean verboseLimitLogs = false;
    private volatile int playerDailyRetentionDays = 7;
    private volatile int runtimeSaveIntervalSeconds = 30;
    private volatile int templateLoadThreads = 4;
    private volatile int chunkSyncPerTick = 16;

    public ConfigManager(CustomLootX plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        this.config = plugin.getConfig();

        try (java.io.InputStream defStream = plugin.getResource("config.yml")) {
            if (defStream != null) {
                try (java.io.Reader reader = new java.io.InputStreamReader(defStream, java.nio.charset.StandardCharsets.UTF_8)) {
                    this.defaultConfig = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(reader);
                    this.config.setDefaults(this.defaultConfig);
                }
            }
        } catch (Exception ignored) {
        }
        loadMessages();
        fillMissingKeys();

        this.prefix = messages.getString("prefix", "");

        // 效能設定 (快取為欄位，供熱路徑與背景執行緒無鎖讀取)
        this.asyncConsoleLog = config.getBoolean("performance.async-console-log", true);
        this.verboseLimitLogs = config.getBoolean("performance.verbose-limit-logs", false);
        this.playerDailyRetentionDays = Math.max(1, config.getInt("performance.player-daily-retention-days", 7));
        this.runtimeSaveIntervalSeconds = Math.max(5, config.getInt("performance.runtime-save-interval-seconds", 30));
        this.templateLoadThreads = Math.max(1, Math.min(16, config.getInt("performance.template-load-threads", 4)));
        this.chunkSyncPerTick = Math.max(1, Math.min(512, config.getInt("performance.chunk-sync-per-tick", 16)));
        this.logCache.clear();

        sounds.clear();
        if (config.isConfigurationSection("sound")) {
            for (String key : config.getConfigurationSection("sound").getKeys(false)) {
                String soundName = config.getString("sound." + key, "");
                if (soundName.isEmpty()) continue;
                try {
                    Sound sound = null;
                    try {
                        sound = Sound.valueOf(soundName.toUpperCase());
                    } catch (IllegalArgumentException e) {
                        String formatted = soundName.toLowerCase().replace('_', '.');
                        sound = Registry.SOUNDS.get(NamespacedKey.minecraft(formatted));
                        if (sound == null) {
                            sound = Registry.SOUNDS.get(NamespacedKey.minecraft(soundName.toLowerCase()));
                        }
                    }
                    if (sound != null) {
                        sounds.put(key, sound);
                    }
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 比對預設設定檔，把使用者 config.yml 缺少的項目補上並寫回 (保留使用者原有設定值)
     */
    /**
     * 3.8.0 更新了說明文字的預設值 (加入資料夾欄位)：使用者沒改過的舊預設文字自動換成新版，改過的保持原樣
     */
    private static final Map<String, String> UPGRADED_DEFAULTS = new LinkedHashMap<>();

    static {
        UPGRADED_DEFAULTS.put("messages.give-usage", Lang.t("text.config-manager.load.m1"));
        UPGRADED_DEFAULTS.put("messages.give-console-target-required", Lang.t("text.config-manager.load.m2"));
        UPGRADED_DEFAULTS.put("messages.edit-usage", Lang.t("text.config-manager.load.m3"));
        UPGRADED_DEFAULTS.put("messages.delete-usage", Lang.t("text.config-manager.load.m4"));
        UPGRADED_DEFAULTS.put("messages.reload-success", Lang.t("text.config-manager.load.m5"));
        UPGRADED_DEFAULTS.put("messages.cmd-key-usage", Lang.t("text.config-manager.load.m6"));
        UPGRADED_DEFAULTS.put("messages.name-prompt", Lang.t("text.config-manager.load.m7"));
        UPGRADED_DEFAULTS.put("commands.help.create", Lang.t("text.config-manager.load.m8"));
        UPGRADED_DEFAULTS.put("commands.help.give", Lang.t("text.config-manager.load.m9"));
        UPGRADED_DEFAULTS.put("commands.help.key", Lang.t("text.config-manager.load.m10"));
        UPGRADED_DEFAULTS.put("commands.help.edit", Lang.t("text.config-manager.load.m11"));
        UPGRADED_DEFAULTS.put("commands.help.list", Lang.t("text.config-manager.load.m12"));
        UPGRADED_DEFAULTS.put("commands.help.delete", Lang.t("text.config-manager.load.m13"));
    }

    /** 舊版放在 config.yml 的文字（3.9.0 起搬到 messages.yml）。 */
    private static final String[] MOVED = {"prefix", "messages", "commands", "items", "gui", "logs",
            "broadcast.suspicious", "broadcast.vault", "broadcast.spawner", "settings.spawner.actionbar-format"};

    /**
     * 讀取 messages.yml：第一次啟動新版時把 config.yml 裡的文字搬過來；缺少的項目自動補上並寫回。
     */
    private void loadMessages() {
        java.io.File file = new java.io.File(plugin.getDataFolder(), "messages.yml");
        boolean migrate = !file.exists();
        if (migrate) {
            plugin.saveResource("messages.yml", false);
        }
        org.bukkit.configuration.file.YamlConfiguration defaults = new org.bukkit.configuration.file.YamlConfiguration();
        try (java.io.InputStream in = plugin.getResource("messages.yml")) {
            if (in != null) {
                defaults.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            plugin.getLogger().warning("messages.yml: " + e.getMessage());
        }
        org.bukkit.configuration.file.YamlConfiguration user = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);

        int changed = 0;
        boolean configChanged = false;
        if (migrate) {
            org.bukkit.configuration.file.FileConfiguration raw = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(
                    new java.io.File(plugin.getDataFolder(), "config.yml"));
            for (String root : MOVED) {
                if (!raw.contains(root, true)) continue;
                if (raw.isConfigurationSection(root)) {
                    for (String key : raw.getConfigurationSection(root).getKeys(true)) {
                        String full = root + "." + key;
                        if (!raw.isConfigurationSection(full)) {
                            user.set(full, raw.get(full));
                            changed++;
                        }
                    }
                } else {
                    user.set(root, raw.get(root));
                    changed++;
                }
                config.set(root, null);
                configChanged = true;
            }
        }
        // 使用者沒改過的舊預設文字換成新版
        for (Map.Entry<String, String> e : UPGRADED_DEFAULTS.entrySet()) {
            String current = user.getString(e.getKey(), null);
            if (current != null && current.equals(e.getValue()) && defaults.isString(e.getKey())) {
                user.set(e.getKey(), defaults.getString(e.getKey()));
                changed++;
            }
        }
        for (String key : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(key) || user.contains(key, true)) continue;
            user.set(key, defaults.get(key));
            try {
                user.setComments(key, defaults.getComments(key));
            } catch (Throwable ignored) {
            }
            changed++;
        }
        if (changed > 0) {
            try {
                user.save(file);
            } catch (java.io.IOException e) {
                plugin.getLogger().warning("messages.yml: " + e.getMessage());
            }
        }
        if (configChanged) {
            try {
                config.save(new java.io.File(plugin.getDataFolder(), "config.yml"));
            } catch (java.io.IOException e) {
                plugin.getLogger().warning("config.yml: " + e.getMessage());
            }
        }
        user.setDefaults(defaults);
        this.messages = user;
        Lang.bind(user);
        if (migrate && configChanged) {
            plugin.getLogger().info(Lang.t("text.console.messages-migrated"));
        }
    }

    private void fillMissingKeys() {
        if (defaultConfig == null) return;
        int added = 0;
        for (String key : defaultConfig.getKeys(true)) {
            if (defaultConfig.isConfigurationSection(key)) continue;
            if (!config.contains(key, true)) {
                config.set(key, defaultConfig.get(key));
                try {
                    config.setComments(key, defaultConfig.getComments(key));
                    config.setInlineComments(key, defaultConfig.getInlineComments(key));
                } catch (Throwable ignored) {
                }
                added++;
            }
        }
        if (added > 0) {
            try {
                config.save(new java.io.File(plugin.getDataFolder(), "config.yml"));
                plugin.getLogger().info(Lang.t("text.console.config-filled", "count", added));
            } catch (java.io.IOException e) {
                plugin.getLogger().warning(Lang.t("text.console.config-save-failed", "error", e.getMessage()));
            }
        }
    }

    public String getPrefix() {
        return prefix;
    }

    public static String replace(String template, Object... placeholders) {
        if (template == null) return "";
        String result = template;
        for (int i = 0; i < placeholders.length - 1; i += 2) {
            String k = String.valueOf(placeholders[i]);
            String v = String.valueOf(placeholders[i + 1]);
            result = result.replace(k, v);
        }
        return result;
    }

    public String getRawMessage(String key) {
        String msg = messages.getString("messages." + key);
        return (msg != null) ? msg : key;
    }

    public void send(CommandSender sender, String key, Object... placeholders) {
        String msg = getRawMessage(key);
        if (msg == null || msg.trim().isEmpty()) return;
        msg = replace(msg, placeholders);
        if (msg.trim().isEmpty()) return;
        sender.sendMessage(TextUtil.parse(prefix + msg));
    }

    public void sendRaw(CommandSender sender, String rawMessage) {
        if (rawMessage == null || rawMessage.trim().isEmpty()) return;
        sender.sendMessage(TextUtil.parse(prefix + rawMessage));
    }

    public String getText(String path, String def, Object... placeholders) {
        String raw = messages.getString(path);
        if (raw == null) raw = (def != null ? def : "");
        return replace(raw, placeholders);
    }

    public Component getComponent(String path, String def, Object... placeholders) {
        return TextUtil.parse(getText(path, def, placeholders));
    }

    public List<String> getStringList(String path, List<String> def, Object... placeholders) {
        List<String> rawList = null;
        if (messages.isList(path)) {
            rawList = messages.getStringList(path);
        }
        if (rawList == null) {
            rawList = def;
        }
        if (rawList == null) return Collections.emptyList();
        List<String> list = new ArrayList<>(rawList.size());
        for (String s : rawList) {
            list.add(replace(s, placeholders));
        }
        return list;
    }

    public List<Component> getComponentList(String path, List<String> def, Object... placeholders) {
        List<String> strings = getStringList(path, def, placeholders);
        List<Component> result = new ArrayList<>(strings.size());
        for (String s : strings) {
            result.add(TextUtil.parse(s));
        }
        return result;
    }

    public boolean isAsyncConsoleLog() {
        return asyncConsoleLog;
    }

    public boolean isVerboseLimitLogs() {
        return verboseLimitLogs;
    }

    public int getPlayerDailyRetentionDays() {
        return playerDailyRetentionDays;
    }

    public int getRuntimeSaveIntervalSeconds() {
        return runtimeSaveIntervalSeconds;
    }

    public int getTemplateLoadThreads() {
        return templateLoadThreads;
    }

    public int getChunkSyncPerTick() {
        return chunkSyncPerTick;
    }

    /**
     * 指定日誌是否啟用 (未設定或空字串即視為停用)。呼叫端可先檢查，避免為停用的日誌組裝昂貴的參數
     */
    public boolean isLogEnabled(String logKey) {
        return !resolveLogPattern(logKey).isEmpty();
    }

    private String resolveLogPattern(String logKey) {
        String cached = logCache.get(logKey);
        if (cached != null) return cached;

        String pattern = messages.getString("logs." + logKey);
        if (pattern == null || pattern.trim().isEmpty()) {
            pattern = "";
        } else if ("vault-unlock".equals(logKey) || "spawner-loot".equals(logKey)) {
            // 自動向後相容：若現存 config.yml 的開獎日誌未包含戰利品佔位符，自動附加開出物品清單
            if (!pattern.contains("%items%") && !pattern.contains("%item_names%") && !pattern.contains("%item%")) {
                pattern = Lang.t("text.config-manager.resolve-log-pattern.m1", "pattern", pattern);
            }
        }
        logCache.put(logKey, pattern);
        return pattern;
    }

    public void log(String logKey, Object... placeholders) {
        String pattern = resolveLogPattern(logKey);
        if (pattern.isEmpty()) {
            return;
        }
        String msg = replace(pattern, placeholders);
        plugin.logConsole(msg);
    }

    public void playSound(Player player, String soundKey) {
        if (player == null) return;
        Sound sound = sounds.get(soundKey);
        if (sound == null) {
            // Reliable fallback
            sound = switch (soundKey) {
                case "save", "success" -> Sound.ENTITY_PLAYER_LEVELUP;
                case "error" -> Sound.ENTITY_VILLAGER_NO;
                case "click" -> Sound.UI_BUTTON_CLICK;
                case "reset" -> Sound.BLOCK_SAND_PLACE;
                default -> null;
            };
        }
        if (sound != null) {
            float pitch = soundKey.equals("save") ? 1.2f : 1.0f;
            player.playSound(player.getLocation(), sound, 1.0f, pitch);
        }
    }

    public FileConfiguration getConfig() {
        return config;
    }

    /**
     * 向全服廣播稀有獎勵抽中通告
     */
    public void broadcastReward(Player player, String templateType, String templateName, clre20.customLootX.model.LootItem loot, String templateBroadcastMessage) {
        if (loot == null || !loot.isBroadcast() || loot.isAir() || loot.getItem() == null) {
            return;
        }

        if (!config.getBoolean("broadcast.enabled", true)) {
            return;
        }

        // 優先級 1: 物品在 yml 中獨立設定的通告文字 (可選)
        String pattern = loot.getBroadcastMessage();
        // 優先級 2: 該 template yml 頂層設定的通告文字 (可選)
        if (pattern == null || pattern.trim().isEmpty()) {
            pattern = templateBroadcastMessage;
        }
        // 優先級 3: messages.yml 中各類型預設通告文字，沒有的類型用通用文字
        if (pattern == null || pattern.trim().isEmpty()) {
            pattern = messages.getString("broadcast." + templateType);
        }
        if (pattern == null || pattern.trim().isEmpty()) {
            pattern = messages.getString("broadcast.default", "");
        }

        org.bukkit.inventory.ItemStack item = loot.getItem();
        String itemName = "";
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            try {
                if (item.getItemMeta().displayName() != null) {
                    itemName = TextUtil.toLegacyText(item.getItemMeta().displayName());
                }
            } catch (Throwable ignored) {
            }
            if (itemName == null || itemName.trim().isEmpty()) {
                itemName = item.getItemMeta().getDisplayName();
            }
        }
        if (itemName == null || itemName.trim().isEmpty()) {
            itemName = TextUtil.getItemName(item);
        }
        if (item.getAmount() > 1) {
            itemName = Lang.t(Lang.t("text.config-manager.extra.misc1.m1"), "item-name", itemName, "amount", item.getAmount());
        }

        String playerName = player != null ? player.getName() : Lang.t("text.console.unknown-player");
        String tName = templateName != null ? templateName : "";
        String chanceStr = TextUtil.formatPercent(loot.getChance());

        String formatted = replace(pattern,
                "%player%", playerName,
                "%name%", tName,
                "%item%", itemName,
                "%amount%", String.valueOf(item.getAmount()),
                "%chance%", chanceStr
        );

        Component comp = TextUtil.parse(formatted);
        for (Player online : org.bukkit.Bukkit.getOnlinePlayers()) {
            online.sendMessage(comp);
        }
        plugin.logConsole(Lang.t("text.console.broadcast-log", "message", formatted));
    }
}
