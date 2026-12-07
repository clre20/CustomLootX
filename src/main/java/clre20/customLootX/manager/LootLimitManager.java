package clre20.customLootX.manager;

import clre20.customLootX.config.Lang;

import clre20.customLootX.CustomLootX;
import clre20.customLootX.model.LootItem;
import clre20.customLootX.util.AsyncIO;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 出貨上限防火牆管理器 (Loot Limit Manager)
 * 負責追蹤與管理 3 種自訂獎品（可疑方塊、試煉寶庫、試煉生怪磚）的：
 * 1. 全服每日出貨上限
 * 2. 全服每月出貨上限
 * 3. 個人每日出貨上限 (每人每天)
 */
public class LootLimitManager {

    private final CustomLootX plugin;

    // date -> (fullKey -> serverCount)
    private final Map<String, Map<String, Integer>> dailyServerCounts = new ConcurrentHashMap<>();
    // yearMonth -> (fullKey -> serverCount)
    private final Map<String, Map<String, Integer>> monthlyServerCounts = new ConcurrentHashMap<>();
    // date -> (fullKey -> (playerUuid -> count))
    private final Map<String, Map<String, Map<UUID, Integer>>> dailyPlayerCounts = new ConcurrentHashMap<>();

    private volatile boolean dirty = false;

    public LootLimitManager(CustomLootX plugin) {
        this.plugin = plugin;
        load();
        startAutoSaveTask();
    }

    private volatile String cachedTodayKey = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
    private volatile String cachedMonthKey = YearMonth.now().toString();
    private volatile long lastDateRefreshMillis = System.currentTimeMillis();

    private void updateDateCacheIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastDateRefreshMillis > 60000L) {
            String newToday = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
            boolean dayChanged = !newToday.equals(cachedTodayKey);
            cachedTodayKey = newToday;
            cachedMonthKey = YearMonth.now().toString();
            lastDateRefreshMillis = now;
            if (dayChanged) {
                // 跨日時順便清理過期紀錄，長時間不重啟的伺服器記憶體與檔案也不會無限增長
                pruneOldRecords();
                dirty = true;
            }
        }
    }

    private String playerName(UUID uuid) {
        return plugin.getPlayerDataManager() != null ? plugin.getPlayerDataManager().getPlayerName(uuid) : String.valueOf(uuid);
    }

    private boolean verbose() {
        return plugin.getConfigManager() != null && plugin.getConfigManager().isVerboseLimitLogs();
    }

    private String getTodayKey() {
        updateDateCacheIfNeeded();
        return cachedTodayKey;
    }

    private String getCurrentMonthKey() {
        updateDateCacheIfNeeded();
        return cachedMonthKey;
    }

    /**
     * 產生物品在特定模板中的唯一識別 Key
     */
    public String getItemKey(LootItem loot) {
        if (loot == null || loot.isAir() || loot.peekItem() == null) {
            return "AIR";
        }
        String cached = loot.getCachedLimitKey();
        if (cached != null) {
            return cached;
        }
        String key = computeItemKey(loot);
        loot.setCachedLimitKey(key);
        return key;
    }

    private String computeItemKey(LootItem loot) {
        org.bukkit.inventory.ItemStack item = loot.peekItem();
        String typeName = item.getType().name();
        String name = TextUtil.getItemName(item);
        if (!name.equals(typeName) && !name.isEmpty() && !name.equals("[落空]")) {
            return typeName + ":" + name;
        }
        return typeName;
    }

    /**
     * 產生完整識別 Key: templateType:templateName:itemKey
     */
    public String getFullKey(String templateType, String templateName, LootItem loot) {
        String tType = (templateType != null) ? templateType.toLowerCase() : "unknown";
        String tName = (templateName != null) ? templateName : "unknown";
        return tType + ":" + tName + ":" + getItemKey(loot);
    }

    /**
     * 檢查指定獎勵是否已達到出貨上限
     * 若達到上限，返回 true（表示應被防火牆攔截轉為落空）
     */
    public boolean isLimitReached(String templateType, String templateName, LootItem loot, UUID playerUuid) {
        if (loot == null || !loot.hasAnyLimit() || loot.isAir()) {
            return false;
        }

        String fullKey = getFullKey(templateType, templateName, loot);
        String today = getTodayKey();
        String currentMonth = getCurrentMonthKey();

        // 1. 全服每日上限檢查
        if (loot.getLimitServerDaily() > 0) {
            int currentServerDaily = getServerDailyCount(today, fullKey);
            if (currentServerDaily >= loot.getLimitServerDaily()) {
                if (verbose()) {
                String itemName = (loot.getItem() != null) ? TextUtil.getItemName(loot.getItem()) : getItemKey(loot);
                plugin.logConsole(Lang.t("text.loot-limit-manager.is-limit-reached.m1", "item-name", itemName, "current-server-daily", currentServerDaily, "limit-server-daily", loot.getLimitServerDaily()));
                }
                return true;
            }
        }

        // 2. 全服每月上限檢查
        if (loot.getLimitServerMonthly() > 0) {
            int currentServerMonthly = getServerMonthlyCount(currentMonth, fullKey);
            if (currentServerMonthly >= loot.getLimitServerMonthly()) {
                if (verbose()) {
                String itemName = (loot.getItem() != null) ? TextUtil.getItemName(loot.getItem()) : getItemKey(loot);
                plugin.logConsole(Lang.t("text.loot-limit-manager.is-limit-reached.m2", "item-name", itemName, "current-server-monthly", currentServerMonthly, "limit-server-monthly", loot.getLimitServerMonthly()));
                }
                return true;
            }
        }

        // 3. 個人每日上限檢查 (每人每天)
        if (playerUuid != null && loot.getLimitPlayerDaily() > 0) {
            int currentPlayerDaily = getPlayerDailyCount(today, fullKey, playerUuid);
            if (currentPlayerDaily >= loot.getLimitPlayerDaily()) {
                if (verbose()) {
                String pName = playerName(playerUuid);
                String itemName = (loot.getItem() != null) ? TextUtil.getItemName(loot.getItem()) : getItemKey(loot);
                plugin.logConsole(Lang.t("text.loot-limit-manager.is-limit-reached.m3", "p-name", pName, "template-type", templateType, "template-name", templateName, "item-name", itemName, "current-player-daily", currentPlayerDaily, "limit-player-daily", loot.getLimitPlayerDaily()));
                }
                return true;
            }
        }

        // 4. 個人上限檢查 (每人總量上限，存於 playerdata/[uuid].yml)
        if (playerUuid != null && loot.getLimitPlayerTotal() > 0) {
            int currentPlayerTotal = plugin.getPlayerDataManager().getPlayerData(playerUuid).getLootTotalCount(fullKey);
            if (currentPlayerTotal >= loot.getLimitPlayerTotal()) {
                if (verbose()) {
                String pName = playerName(playerUuid);
                String itemName = (loot.getItem() != null) ? TextUtil.getItemName(loot.getItem()) : getItemKey(loot);
                plugin.logConsole(Lang.t("text.loot-limit-manager.is-limit-reached.m4", "p-name", pName, "template-type", templateType, "template-name", templateName, "item-name", itemName, "current-player-total", currentPlayerTotal, "limit-player-total", loot.getLimitPlayerTotal()));
                }
                return true;
            }
        }

        return false;
    }

    /**
     * 記錄一次成功出貨
     */
    public void recordDrop(String templateType, String templateName, LootItem loot, UUID playerUuid) {
        if (loot == null || !loot.hasAnyLimit() || loot.isAir()) {
            return;
        }

        String fullKey = getFullKey(templateType, templateName, loot);
        String today = getTodayKey();
        String currentMonth = getCurrentMonthKey();

        // 累計全服日出貨量
        if (loot.getLimitServerDaily() > 0) {
            dailyServerCounts.computeIfAbsent(today, k -> new ConcurrentHashMap<>())
                    .merge(fullKey, 1, Integer::sum);
        }

        // 累計全服月出貨量
        if (loot.getLimitServerMonthly() > 0) {
            monthlyServerCounts.computeIfAbsent(currentMonth, k -> new ConcurrentHashMap<>())
                    .merge(fullKey, 1, Integer::sum);
        }

        // 累計個人日出貨量
        if (playerUuid != null && loot.getLimitPlayerDaily() > 0) {
            int newCount = dailyPlayerCounts.computeIfAbsent(today, k -> new ConcurrentHashMap<>())
                    .computeIfAbsent(fullKey, k -> new ConcurrentHashMap<>())
                    .merge(playerUuid, 1, Integer::sum);
            if (verbose()) {
            String pName = playerName(playerUuid);
            String itemName = (loot.getItem() != null) ? TextUtil.getItemName(loot.getItem()) : getItemKey(loot);
            plugin.logConsole(Lang.t("text.loot-limit-manager.record-drop.m1", "p-name", pName, "template-type", templateType, "template-name", templateName, "item-name", itemName, "new-count", newCount, "limit-player-daily", loot.getLimitPlayerDaily()));
            }
        }

        // 累計個人總上限紀錄 (存於 playerdata/[uuid].yml)
        if (playerUuid != null && (loot.getLimitPlayerTotal() > 0 || loot.getLimitPlayerDaily() > 0)) {
            clre20.customLootX.model.PlayerData pData = plugin.getPlayerDataManager().getPlayerData(playerUuid);
            if (pData != null) {
                if (loot.getLimitPlayerTotal() > 0) {
                    int newTotal = pData.incrementLootTotalCount(fullKey);
                    if (verbose()) {
                    String pName = playerName(playerUuid);
                    String itemName = (loot.getItem() != null) ? TextUtil.getItemName(loot.getItem()) : getItemKey(loot);
                    plugin.logConsole(Lang.t("text.loot-limit-manager.record-drop.m2", "p-name", pName, "template-type", templateType, "template-name", templateName, "item-name", itemName, "new-total", newTotal, "limit-player-total", loot.getLimitPlayerTotal()));
                    }
                }
                if (loot.getLimitPlayerDaily() > 0) {
                    pData.incrementLootDailyCount(today, fullKey);
                }
                plugin.getPlayerDataManager().markDirty(playerUuid);
            }
        }

        this.dirty = true;
    }

    /**
     * 輸出出貨上限攔截日誌
     */
    public void logBlocked(UUID playerUuid, String templateType, String templateName, LootItem loot) {
        if (loot == null || loot.getItem() == null) return;
        String playerName = Lang.t("text.loot-limit-manager.log-blocked.m1");
        if (playerUuid != null) {
            playerName = playerName(playerUuid);
        }
        String itemName = TextUtil.getItemName(loot.getItem());
        plugin.getConfigManager().log("limit-blocked",
                "%player%", playerName,
                "%name%", templateName != null ? templateName : Lang.t("text.loot-limit-manager.log-blocked.m2"),
                "%item%", itemName,
                "%type%", templateType != null ? templateType : Lang.t("text.loot-limit-manager.log-blocked.m3")
        );
    }

    public void logBlocked(String playerName, String templateType, String templateName, LootItem loot) {
        if (loot == null || loot.getItem() == null) return;
        String itemName = TextUtil.getItemName(loot.getItem());
        plugin.getConfigManager().log("limit-blocked",
                "%player%", (playerName != null ? playerName : Lang.t("text.loot-limit-manager.log-blocked.m4")),
                "%name%", templateName != null ? templateName : Lang.t("text.loot-limit-manager.log-blocked.m5"),
                "%item%", itemName,
                "%type%", templateType != null ? templateType : Lang.t("text.loot-limit-manager.log-blocked.m6")
        );
    }

    public int getServerDailyCount(String today, String fullKey) {
        Map<String, Integer> dayMap = dailyServerCounts.get(today);
        return (dayMap != null) ? dayMap.getOrDefault(fullKey, 0) : 0;
    }

    public int getServerMonthlyCount(String currentMonth, String fullKey) {
        Map<String, Integer> monthMap = monthlyServerCounts.get(currentMonth);
        return (monthMap != null) ? monthMap.getOrDefault(fullKey, 0) : 0;
    }

    public int getPlayerDailyCount(String today, String fullKey, UUID playerUuid) {
        Map<String, Map<UUID, Integer>> dayMap = dailyPlayerCounts.get(today);
        if (dayMap == null) return 0;
        Map<UUID, Integer> pMap = dayMap.get(fullKey);
        return (pMap != null) ? pMap.getOrDefault(playerUuid, 0) : 0;
    }

    /**
     * 從磁碟讀取上限紀錄
     */
    public synchronized void load() {
        if (!clre20.customLootX.storage.Storage.store().exists(clre20.customLootX.storage.StorageIds.LOOT_LIMITS)) {
            return;
        }

        YamlConfiguration yaml = clre20.customLootX.storage.Storage.store().load(clre20.customLootX.storage.StorageIds.LOOT_LIMITS);

        // 讀取日紀錄
        ConfigurationSection datesSec = yaml.getConfigurationSection("dates");
        if (datesSec != null) {
            for (String dateKey : datesSec.getKeys(false)) {
                ConfigurationSection daySec = datesSec.getConfigurationSection(dateKey);
                if (daySec == null) continue;

                Map<String, Integer> serverMap = new ConcurrentHashMap<>();
                Map<String, Map<UUID, Integer>> playerMap = new ConcurrentHashMap<>();

                // 優先讀取清單格式 (防 YAML dot 切割)
                if (daySec.isList("server-list")) {
                    List<Map<?, ?>> sList = daySec.getMapList("server-list");
                    for (Map<?, ?> entry : sList) {
                        String k = String.valueOf(entry.get("key"));
                        int c = (entry.get("count") instanceof Number n) ? n.intValue() : 0;
                        if (!k.isEmpty() && c > 0) {
                            serverMap.put(k, c);
                        }
                    }
                } else {
                    ConfigurationSection sSec = daySec.getConfigurationSection("server");
                    if (sSec != null) {
                        for (String key : sSec.getKeys(false)) {
                            serverMap.put(key, sSec.getInt(key, 0));
                        }
                    }
                }

                if (daySec.isList("players-list")) {
                    List<Map<?, ?>> pList = daySec.getMapList("players-list");
                    for (Map<?, ?> entry : pList) {
                        String itemKey = String.valueOf(entry.get("key"));
                        String uStr = String.valueOf(entry.get("player"));
                        int c = (entry.get("count") instanceof Number n) ? n.intValue() : 0;
                        if (!itemKey.isEmpty() && !uStr.isEmpty() && c > 0) {
                            try {
                                UUID uuid = UUID.fromString(uStr);
                                playerMap.computeIfAbsent(itemKey, k -> new ConcurrentHashMap<>()).put(uuid, c);
                            } catch (IllegalArgumentException ignored) {
                            }
                        }
                    }
                } else {
                    ConfigurationSection pSec = daySec.getConfigurationSection("players");
                    if (pSec != null) {
                        for (String key : pSec.getKeys(false)) {
                            ConfigurationSection itemSec = pSec.getConfigurationSection(key);
                            if (itemSec != null) {
                                Map<UUID, Integer> uMap = new ConcurrentHashMap<>();
                                for (String uStr : itemSec.getKeys(false)) {
                                    try {
                                        UUID uuid = UUID.fromString(uStr);
                                        uMap.put(uuid, itemSec.getInt(uStr, 0));
                                    } catch (IllegalArgumentException ignored) {
                                    }
                                }
                                playerMap.put(key, uMap);
                            }
                        }
                    }
                }

                dailyServerCounts.put(dateKey, serverMap);
                dailyPlayerCounts.put(dateKey, playerMap);
            }
        }

        // 讀取月紀錄
        ConfigurationSection monthsSec = yaml.getConfigurationSection("months");
        if (monthsSec != null) {
            for (String monthKey : monthsSec.getKeys(false)) {
                ConfigurationSection mSec = monthsSec.getConfigurationSection(monthKey);
                if (mSec == null) continue;
                Map<String, Integer> map = new ConcurrentHashMap<>();

                if (mSec.isList("server-list")) {
                    List<Map<?, ?>> sList = mSec.getMapList("server-list");
                    for (Map<?, ?> entry : sList) {
                        String k = String.valueOf(entry.get("key"));
                        int c = (entry.get("count") instanceof Number n) ? n.intValue() : 0;
                        if (!k.isEmpty() && c > 0) {
                            map.put(k, c);
                        }
                    }
                } else {
                    for (String key : mSec.getKeys(false)) {
                        map.put(key, mSec.getInt(key, 0));
                    }
                }
                monthlyServerCounts.put(monthKey, map);
            }
        }

        pruneOldRecords();
    }

    /**
     * 重設所有出貨上限紀錄 (預設全部日/月/終生)
     */
    public synchronized void resetAllLimits() {
        resetAllLimits("all", null);
    }

    /**
     * 重設所有出貨上限紀錄 (支援指定模式與關鍵字過濾)
     */
    public synchronized void resetAllLimits(String mode, String itemKeyword) {
        boolean resetDaily = "all".equalsIgnoreCase(mode) || "daily".equalsIgnoreCase(mode);
        boolean hasKeyword = (itemKeyword != null && !itemKeyword.trim().isEmpty());
        String lowerKeyword = hasKeyword ? itemKeyword.trim().toLowerCase() : null;

        if (resetDaily) {
            if (!hasKeyword) {
                dailyServerCounts.clear();
                monthlyServerCounts.clear();
                dailyPlayerCounts.clear();
            } else {
                dailyServerCounts.values().forEach(m -> m.keySet().removeIf(k -> k.toLowerCase().contains(lowerKeyword)));
                monthlyServerCounts.values().forEach(m -> m.keySet().removeIf(k -> k.toLowerCase().contains(lowerKeyword)));
                dailyPlayerCounts.values().forEach(m -> m.keySet().removeIf(k -> k.toLowerCase().contains(lowerKeyword)));
            }
        }

        if (plugin.getPlayerDataManager() != null) {
            plugin.getPlayerDataManager().resetAllPlayersLimits(mode, itemKeyword);
        }

        this.dirty = true;
        save(false);
        plugin.logConsole(Lang.t("text.loot-limit-manager.reset-all-limits.m1", "mode", mode, "item-keyword", (hasKeyword ? Lang.t("text.loot-limit-manager.extra.reset-all-limits.m1", "item-keyword", itemKeyword) : "")));
    }

    /**
     * 重設指定玩家的出貨紀錄 (預設全部)
     */
    public synchronized void resetPlayerLimits(UUID uuid) {
        resetPlayerLimits(uuid, "all", null);
    }

    /**
     * 重設指定玩家的出貨紀錄 (支援指定模式與關鍵字過濾)
     */
    public synchronized void resetPlayerLimits(UUID uuid, String mode, String itemKeyword) {
        if (uuid == null) return;
        boolean resetDaily = "all".equalsIgnoreCase(mode) || "daily".equalsIgnoreCase(mode);
        boolean hasKeyword = (itemKeyword != null && !itemKeyword.trim().isEmpty());
        String lowerKeyword = hasKeyword ? itemKeyword.trim().toLowerCase() : null;

        if (resetDaily) {
            String today = getTodayKey();
            Map<String, Map<UUID, Integer>> dayMap = dailyPlayerCounts.get(today);
            if (dayMap != null) {
                if (!hasKeyword) {
                    for (Map<UUID, Integer> pMap : dayMap.values()) {
                        pMap.remove(uuid);
                    }
                } else {
                    for (Map.Entry<String, Map<UUID, Integer>> entry : dayMap.entrySet()) {
                        if (entry.getKey().toLowerCase().contains(lowerKeyword)) {
                            entry.getValue().remove(uuid);
                        }
                    }
                }
            }
        }

        if (plugin.getPlayerDataManager() != null) {
            plugin.getPlayerDataManager().resetPlayerLimits(uuid, mode, itemKeyword);
        }

        this.dirty = true;
        save(false);
    }

    /**
     * 取得已記錄的物品 Key 清單 (用於指令補全)
     */
    public Set<String> getKnownItemKeys(UUID uuid) {
        Set<String> keys = new java.util.LinkedHashSet<>();
        String today = getTodayKey();
        Map<String, Map<UUID, Integer>> dayMap = dailyPlayerCounts.get(today);
        if (dayMap != null) {
            for (Map.Entry<String, Map<UUID, Integer>> entry : dayMap.entrySet()) {
                if (uuid == null || entry.getValue().containsKey(uuid)) {
                    keys.add(entry.getKey());
                }
            }
        }
        if (plugin.getPlayerDataManager() != null) {
            if (uuid != null) {
                clre20.customLootX.model.PlayerData pd = plugin.getPlayerDataManager().getPlayerData(uuid);
                if (pd != null) {
                    keys.addAll(pd.getLootTotalCounts().keySet());
                }
            } else {
                for (clre20.customLootX.model.PlayerData pd : plugin.getPlayerDataManager().getDataCache().values()) {
                    keys.addAll(pd.getLootTotalCounts().keySet());
                }
            }
        }
        return keys;
    }

    public Map<String, Integer> getPlayerTodayCounts(UUID playerUuid) {
        Map<String, Integer> result = new java.util.LinkedHashMap<>();
        if (playerUuid == null) return result;
        String today = getTodayKey();
        Map<String, Map<UUID, Integer>> dayMap = dailyPlayerCounts.get(today);
        if (dayMap == null) return result;
        for (Map.Entry<String, Map<UUID, Integer>> entry : dayMap.entrySet()) {
            Integer count = entry.getValue().get(playerUuid);
            if (count != null && count > 0) {
                result.put(entry.getKey(), count);
            }
        }
        return result;
    }

    /**
     * 取得全伺服器今日所有玩家的出貨統計 (UUID -> (ItemKey -> Count))
     */
    public Map<UUID, Map<String, Integer>> getAllPlayersTodayCounts() {
        Map<UUID, Map<String, Integer>> result = new java.util.LinkedHashMap<>();
        String today = getTodayKey();
        Map<String, Map<UUID, Integer>> dayMap = dailyPlayerCounts.get(today);
        if (dayMap == null) return result;

        for (Map.Entry<String, Map<UUID, Integer>> itemEntry : dayMap.entrySet()) {
            String itemKey = itemEntry.getKey();
            for (Map.Entry<UUID, Integer> pEntry : itemEntry.getValue().entrySet()) {
                UUID u = pEntry.getKey();
                int count = pEntry.getValue();
                if (count > 0) {
                    result.computeIfAbsent(u, k -> new java.util.LinkedHashMap<>()).put(itemKey, count);
                }
            }
        }
        return result;
    }

    /**
     * 清理過期歷史紀錄以保證檔案精簡：
     * 全服每日紀錄保留 35 天、每月紀錄保留 3 個月；
     * 個人每日紀錄只有「今天」會被讀取，依 performance.player-daily-retention-days 保留 (預設 7 天)。
     */
    private void pruneOldRecords() {
        LocalDate today = LocalDate.now();
        String serverCutoff = today.minusDays(35).format(DateTimeFormatter.ISO_LOCAL_DATE);
        int playerDays = plugin.getConfigManager() != null ? plugin.getConfigManager().getPlayerDailyRetentionDays() : 7;
        String playerCutoff = today.minusDays(playerDays).format(DateTimeFormatter.ISO_LOCAL_DATE);

        // ISO yyyy-MM-dd 可直接以字串比較日期先後，無需逐一解析 LocalDate
        dailyServerCounts.keySet().removeIf(dateStr -> isIsoDate(dateStr) && dateStr.compareTo(serverCutoff) < 0);
        dailyPlayerCounts.keySet().removeIf(dateStr -> isIsoDate(dateStr) && dateStr.compareTo(playerCutoff) < 0);

        YearMonth cutoffMonth = YearMonth.now().minusMonths(3);
        monthlyServerCounts.keySet().removeIf(mStr -> {
            try {
                YearMonth m = YearMonth.parse(mStr);
                return m.isBefore(cutoffMonth);
            } catch (Exception e) {
                return false;
            }
        });
    }

    private static boolean isIsoDate(String s) {
        return s != null && s.length() == 10 && s.charAt(4) == '-' && s.charAt(7) == '-';
    }

    /**
     * 儲存上限紀錄至磁碟 (同步，供舊呼叫端相容)
     */
    public void save() {
        save(true);
    }

    /**
     * 儲存上限紀錄：序列化與寫檔都在背景 I/O 佇列執行。
     * 計數器皆為 ConcurrentHashMap，可安全地在背景執行緒走訪；先清除 dirty 旗標再序列化，期間的新變動會留待下一輪存檔，不會遺失。
     */
    public void save(boolean sync) {
        if (!dirty) {
            return;
        }
        dirty = false;
        AsyncIO.run(this::writeToDisk, sync || !plugin.isEnabled());
    }

    private void writeToDisk() {
        YamlConfiguration yaml = new YamlConfiguration();

        // 寫入日紀錄 (清單化儲存防 YAML dot 切割)
        for (Map.Entry<String, Map<String, Integer>> dEntry : dailyServerCounts.entrySet()) {
            String date = dEntry.getKey();
            List<Map<String, Object>> serverList = new ArrayList<>();
            for (Map.Entry<String, Integer> sEntry : dEntry.getValue().entrySet()) {
                if (sEntry.getValue() > 0) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("key", sEntry.getKey());
                    m.put("count", sEntry.getValue());
                    serverList.add(m);
                }
            }
            if (!serverList.isEmpty()) {
                yaml.set("dates." + date + ".server-list", serverList);
            }
        }

        for (Map.Entry<String, Map<String, Map<UUID, Integer>>> dEntry : dailyPlayerCounts.entrySet()) {
            String date = dEntry.getKey();
            List<Map<String, Object>> playerList = new ArrayList<>();
            for (Map.Entry<String, Map<UUID, Integer>> itemEntry : dEntry.getValue().entrySet()) {
                String itemKey = itemEntry.getKey();
                for (Map.Entry<UUID, Integer> pEntry : itemEntry.getValue().entrySet()) {
                    if (pEntry.getValue() > 0) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("key", itemKey);
                        m.put("player", pEntry.getKey().toString());
                        m.put("count", pEntry.getValue());
                        playerList.add(m);
                    }
                }
            }
            if (!playerList.isEmpty()) {
                yaml.set("dates." + date + ".players-list", playerList);
            }
        }

        // 寫入月紀錄
        for (Map.Entry<String, Map<String, Integer>> mEntry : monthlyServerCounts.entrySet()) {
            String month = mEntry.getKey();
            List<Map<String, Object>> serverList = new ArrayList<>();
            for (Map.Entry<String, Integer> sEntry : mEntry.getValue().entrySet()) {
                if (sEntry.getValue() > 0) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("key", sEntry.getKey());
                    m.put("count", sEntry.getValue());
                    serverList.add(m);
                }
            }
            if (!serverList.isEmpty()) {
                yaml.set("months." + month + ".server-list", serverList);
            }
        }

        try {
            clre20.customLootX.storage.Storage.store().save(clre20.customLootX.storage.StorageIds.LOOT_LIMITS, yaml);
        } catch (IOException e) {
            dirty = true; // 下一輪重試
            plugin.logError(Lang.t("text.loot-limit-manager.write-to-disk.m1", "message", e.getMessage()));
        }
    }

    private void startAutoSaveTask() {
        // 每 30 秒檢查一次：僅在有變動時才排入背景 I/O 佇列寫檔
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            updateDateCacheIfNeeded();
            if (dirty) {
                save(false);
            }
        }, 20L * 30L, 20L * 30L);
    }
}
