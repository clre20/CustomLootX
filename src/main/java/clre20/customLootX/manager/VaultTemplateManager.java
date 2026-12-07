package clre20.customLootX.manager;

import clre20.customLootX.config.Lang;

import clre20.customLootX.CustomLootX;
import clre20.customLootX.model.LootItem;
import clre20.customLootX.model.VaultCooldownMode;
import clre20.customLootX.model.VaultTemplate;
import clre20.customLootX.util.AsyncIO;
import clre20.customLootX.util.ChunkIndex;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Vault;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class VaultTemplateManager {

    private final CustomLootX plugin;
    private final File vaultDir;
    // 資料夾索引：名稱 -> 子資料夾 / 檔案 (支援 /data 內以資料夾分類)
    private final clre20.customLootX.util.TemplateIndex index = new clre20.customLootX.util.TemplateIndex();
    private final Map<String, VaultTemplate> templates = new ConcurrentHashMap<>();

    // 運行期冷卻與紀錄：locationKey = "world:x:y:z"
    // 1. 個人冷卻：locationKey -> (UUID -> 到期時間戳 ms)
    private final Map<String, Map<UUID, Long>> playerCooldowns = new ConcurrentHashMap<>();
    // 2. 全域冷卻：locationKey -> 到期時間戳 ms
    private final Map<String, Long> globalCooldowns = new ConcurrentHashMap<>();
    // 3. 終生一次：locationKey -> Set<UUID>
    private final Map<String, Set<UUID>> rewardedPlayers = new ConcurrentHashMap<>();
    // 4. 已放置寶庫追蹤：locationKey -> templateName
    private final Map<String, String> placedVaults = new ConcurrentHashMap<>();
    // 快取解析後的 Location，避免每秒心跳重複分割字串與配置 Location 物件
    private final Map<String, Location> locationCache = new ConcurrentHashMap<>();
    // 5. 正在開獎噴發戰利品中的寶庫：locationKey
    private final Set<String> ejectingVaults = ConcurrentHashMap.newKeySet();
    // 區塊空間索引：區塊載入時 O(1) 找出該區塊內的自訂寶庫，取代逐一掃描所有已放置寶庫
    private final ChunkIndex chunkIndex = new ChunkIndex();
    private BukkitTask tickerTask;
    private volatile boolean dirty = false;
    private int autoSaveCounter = 0;
    // 最早一筆冷卻到期時間：尚未到期前心跳直接略過走訪
    private volatile long nextExpiryMillis = 0L;

    public VaultTemplateManager(CustomLootX plugin) {
        this.plugin = plugin;
        this.vaultDir = new File(plugin.getDataFolder(), "data/vault");
        if (!vaultDir.exists()) {
            vaultDir.mkdirs();
        }
        loadAll();
        loadRuntimeData();
    }

    /**
     * 同步載入全部配置 (啟動時使用；讀檔與解析會平行處理)
     */
    public void loadAll() {
        applyLoaded(readAll());
    }

    /**
     * 讀取並解析所有配置檔 (含子資料夾)。不修改任何共享狀態，可在背景執行緒呼叫
     */
    public java.util.List<clre20.customLootX.util.ParallelYamlLoader.Loaded> readAll() {
        if (!vaultDir.exists()) {
            vaultDir.mkdirs();
        }
        java.util.List<clre20.customLootX.util.TemplateFolders.Scanned> files = clre20.customLootX.util.TemplateFolders.scan(vaultDir,
                msg -> plugin.logWarn(Lang.t("text.vault-template-manager.load-all.m1", "msg", msg)));
        return clre20.customLootX.util.ParallelYamlLoader.load(files, plugin.getConfigManager().getTemplateLoadThreads());
    }

    /**
     * 套用解析結果 (主執行緒)：轉換為模板並一次替換，重名時保留路徑排序較前者並警告
     */
    public void applyLoaded(java.util.List<clre20.customLootX.util.ParallelYamlLoader.Loaded> loaded) {
        Map<String, VaultTemplate> next = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        Map<String, String> folders = new HashMap<>();
        Map<String, File> files = new HashMap<>();
        String baseAbs = vaultDir.getAbsolutePath();
        for (clre20.customLootX.util.ParallelYamlLoader.Loaded l : loaded) {
            File file = l.source().file();
            String rel = file.getAbsolutePath().startsWith(baseAbs) ? file.getAbsolutePath().substring(baseAbs.length() + 1) : file.getName();
            if (l.yaml() == null) {
                plugin.logWarn(Lang.t("text.vault-template-manager.apply-loaded.m1", "rel", rel, "error", l.error()));
                continue;
            }
            try {
                VaultTemplate template = loadFromYaml(l.yaml(), file);
                if (template == null || template.getName() == null || template.getName().trim().isEmpty()) continue;
                String key = template.getName().toLowerCase();
                File existing = files.get(key);
                if (existing != null) {
                    String existRel = existing.getAbsolutePath().substring(Math.min(existing.getAbsolutePath().length(), baseAbs.length() + 1));
                    plugin.logWarn(Lang.t("text.vault-template-manager.apply-loaded.m2", "template", template.getName(), "rel", rel, "exist-rel", existRel));
                    continue;
                }
                template.setFolder(l.source().folder());
                next.put(key, template);
                names.put(key, template.getName());
                folders.put(key, l.source().folder());
                files.put(key, file);
            } catch (Exception e) {
                plugin.logWarn(Lang.t("text.vault-template-manager.apply-loaded.m3", "rel", rel, "message", e.getMessage()));
            }
        }
        templates.clear();
        templates.putAll(next);
        index.replaceAll(names, folders, files);
        plugin.logConsole(Lang.t("text.vault-template-manager.apply-loaded.m4", "templates", templates.size(), "folders", index.folders().size()));
    }

    // 儲存 / 刪除次數：背景重載期間若有變動，套用時改為重新同步讀取，避免蓋掉剛存的配置
    private volatile int modCount = 0;

    public int getModCount() {
        return modCount;
    }

    public clre20.customLootX.util.TemplateIndex getIndex() {
        return index;
    }

    private VaultTemplate loadFromYaml(YamlConfiguration yaml, File file) {
        String fileNameNoExt = file.getName().substring(0, file.getName().lastIndexOf('.'));
        String name = yaml.getString("name", fileNameNoExt);
        boolean ominous = yaml.getBoolean("ominous", false);
        String displayName = yaml.getString("display-name", name);

        ItemStack keyItem = yaml.getItemStack("key-item");
        if (keyItem == null) {
            keyItem = new ItemStack(ominous ? Material.OMINOUS_TRIAL_KEY : Material.TRIAL_KEY);
        }

        int rollCount = Math.max(1, yaml.getInt("roll-count", 3));
        String modeStr = yaml.getString("cooldown.mode", "PLAYER_COOLDOWN");
        VaultCooldownMode mode;
        try {
            mode = VaultCooldownMode.valueOf(modeStr.toUpperCase());
        } catch (Exception e) {
            mode = VaultCooldownMode.PLAYER_COOLDOWN;
        }
        int cooldownSeconds;
        if (yaml.contains("cooldown.seconds")) {
            cooldownSeconds = Math.max(1, yaml.getInt("cooldown.seconds", 600));
        } else {
            cooldownSeconds = Math.max(1, yaml.getInt("cooldown.minutes", 10)) * 60;
        }
        String broadcastMessage = yaml.getString("broadcast-message", null);

        List<LootItem> items = new ArrayList<>();
        if (yaml.isList("items")) {
            List<Map<?, ?>> list = yaml.getMapList("items");
            for (Map<?, ?> map : list) {
                double chance = TextUtil.roundChance(map.containsKey("chance") ? ((Number) map.get("chance")).doubleValue() : 0.0);
                boolean isAir = map.containsKey("is-air") && Boolean.parseBoolean(String.valueOf(map.get("is-air")));
                boolean broadcast = map.containsKey("broadcast") && Boolean.parseBoolean(String.valueOf(map.get("broadcast")));
                String itemBroadcastMsg = map.containsKey("broadcast-message") ? String.valueOf(map.get("broadcast-message")) : null;

                ItemStack item = null;
                if (!isAir && map.containsKey("item")) {
                    Object itemObj = map.get("item");
                    if (itemObj instanceof ItemStack is) {
                        item = is;
                    }
                }
                int limitServerDaily = (map.get("limit-server-daily") instanceof Number n) ? n.intValue() : 0;
                int limitServerMonthly = (map.get("limit-server-monthly") instanceof Number n) ? n.intValue() : 0;
                int limitPlayerDaily = (map.get("limit-player-daily") instanceof Number n) ? n.intValue() : 0;
                int limitPlayerTotal = (map.get("limit-player-total") instanceof Number n) ? n.intValue() : 0;

                LootItem lootItem;
                if (isAir || item == null) {
                    lootItem = new LootItem(chance, true, broadcast, itemBroadcastMsg);
                } else {
                    lootItem = new LootItem(item, chance, broadcast, itemBroadcastMsg);
                }
                lootItem.setLimitServerDaily(limitServerDaily);
                lootItem.setLimitServerMonthly(limitServerMonthly);
                lootItem.setLimitPlayerDaily(limitPlayerDaily);
                lootItem.setLimitPlayerTotal(limitPlayerTotal);
                items.add(lootItem);
            }
        }

        return new VaultTemplate(name, ominous, displayName, keyItem, rollCount, mode, cooldownSeconds, items, broadcastMessage);
    }

    public boolean saveTemplate(VaultTemplate template) {
        if (template == null || template.getName() == null || template.getName().trim().isEmpty()) {
            return false;
        }
        String safeName = template.getName().trim();
        File file;
        String folder = clre20.customLootX.util.TemplateFolders.normalize(template.getFolder());
        if (folder == null) folder = "";
        try {
            file = clre20.customLootX.util.TemplateFolders.fileFor(vaultDir, folder, safeName);
        } catch (IOException e) {
            plugin.logError(Lang.t("text.vault-template-manager.save-template.m1", "safe-name", safeName, "message", e.getMessage()));
            return false;
        }
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        YamlConfiguration yaml = new YamlConfiguration();

        yaml.set("name", safeName);
        yaml.set("ominous", template.isOminous());
        yaml.set("display-name", template.getDisplayName());
        yaml.set("key-item", template.getKeyItem());
        yaml.set("roll-count", template.getRollCount());
        yaml.set("cooldown.mode", template.getCooldownMode().name());
        yaml.set("cooldown.seconds", template.getCooldownSeconds());
        yaml.set("cooldown.minutes", Math.max(1, template.getCooldownSeconds() / 60));
        if (template.getBroadcastMessage() != null && !template.getBroadcastMessage().trim().isEmpty()) {
            yaml.set("broadcast-message", template.getBroadcastMessage());
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (LootItem loot : template.getItems()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("chance", TextUtil.roundChance(loot.getChance()));
            map.put("broadcast", loot.isBroadcast());
            if (loot.getBroadcastMessage() != null && !loot.getBroadcastMessage().trim().isEmpty()) {
                map.put("broadcast-message", loot.getBroadcastMessage());
            }
            if (loot.getLimitServerDaily() > 0) {
                map.put("limit-server-daily", loot.getLimitServerDaily());
            }
            if (loot.getLimitServerMonthly() > 0) {
                map.put("limit-server-monthly", loot.getLimitServerMonthly());
            }
            if (loot.getLimitPlayerDaily() > 0) {
                map.put("limit-player-daily", loot.getLimitPlayerDaily());
            }
            if (loot.getLimitPlayerTotal() > 0) {
                map.put("limit-player-total", loot.getLimitPlayerTotal());
            }
            if (loot.isAir() || loot.getItem() == null) {
                map.put("is-air", true);
            } else {
                map.put("item", loot.getItem());
            }
            list.add(map);
        }
        yaml.set("items", list);

        try {
            yaml.save(file);
            // 搬移資料夾或改變大小寫時，移除舊位置的檔案
            File old = index.fileOf(safeName);
            if (old != null && !old.getAbsoluteFile().equals(file.getAbsoluteFile()) && old.exists()) {
                old.delete();
            }
            template.setFolder(folder);
            templates.put(safeName.toLowerCase(), template);
            index.put(safeName, folder, file);
            modCount++;
            return true;
        } catch (IOException e) {
            plugin.logError(Lang.t("text.vault-template-manager.save-template.m2", "safe-name", safeName, "message", e.getMessage()));
            return false;
        }
    }

    public boolean deleteTemplate(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase();
        VaultTemplate removed = templates.remove(lower);
        File file = index.fileOf(lower);
        index.remove(lower);
        modCount++;
        if (file != null && file.exists()) {
            return file.delete();
        }
        return removed != null;
    }

    public VaultTemplate getTemplate(String name) {
        if (name == null) return null;
        VaultTemplate t = templates.get(name.toLowerCase());
        if (t != null) return t;
        String alias = clre20.customLootX.util.RenameAliases.resolve("vault", name);
        return alias == null ? null : templates.get(alias);
    }

    public Collection<VaultTemplate> getAllTemplates() {
        return Collections.unmodifiableCollection(templates.values());
    }

    public Set<String> getTemplateNames() {
        return Collections.unmodifiableSet(templates.keySet());
    }

    // ==========================================
    // 冷卻與領取檢查邏輯
    // ==========================================

    private String toLocationKey(Location loc) {
        if (loc == null) return "";
        return (loc.getWorld() != null ? loc.getWorld().getName() : "world") + ":" + loc.getBlockX() + ":" + loc.getBlockY() + ":" + loc.getBlockZ();
    }

    /**
     * 檢查玩家是否可以開啟該寶庫
     * @return 0 代表可以開啟；大於 0 代表仍在冷卻中（剩餘秒數）；-1 代表終生一次已領取過
     */
    public long checkCooldownStatus(Location loc, UUID playerUuid, VaultTemplate template) {
        if (loc == null || playerUuid == null || template == null) return 0;
        String key = toLocationKey(loc);
        long now = System.currentTimeMillis();

        VaultCooldownMode mode = template.getCooldownMode();
        switch (mode) {
            case ONCE_PER_PLAYER -> {
                if (playerUuid != null && plugin.getPlayerDataManager() != null) {
                    if (plugin.getPlayerDataManager().getPlayerData(playerUuid).hasOpenedVault(key)) {
                        return -1; // 終生已領過 (來自 playerdata/[uuid].yml)
                    }
                }
                Set<UUID> set = rewardedPlayers.get(key);
                if (set != null && set.contains(playerUuid)) {
                    return -1; // 終生已領過
                }
                return 0;
            }
            case GLOBAL_COOLDOWN -> {
                Long expire = globalCooldowns.get(key);
                if (expire != null && expire > now) {
                    return Math.max(1, (expire - now) / 1000);
                }
                return 0;
            }
            case PLAYER_COOLDOWN -> {
                if (playerUuid != null && plugin.getPlayerDataManager() != null) {
                    long pExpire = plugin.getPlayerDataManager().getPlayerData(playerUuid).getVaultCooldown(key);
                    if (pExpire > now) {
                        return Math.max(1, (pExpire - now) / 1000);
                    }
                }
                Map<UUID, Long> map = playerCooldowns.get(key);
                if (map != null) {
                    Long expire = map.get(playerUuid);
                    if (expire != null && expire > now) {
                        return Math.max(1, (expire - now) / 1000);
                    }
                }
                return 0;
            }
        }
        return 0;
    }

    public boolean isGlobalCooldownActive(Location loc, VaultTemplate template) {
        if (loc == null || template == null) return false;
        if (template.getCooldownMode() != VaultCooldownMode.GLOBAL_COOLDOWN) return false;
        String key = toLocationKey(loc);
        Long expire = globalCooldowns.get(key);
        return expire != null && expire > System.currentTimeMillis();
    }

    /**
     * 記錄玩家開鎖成功，寫入冷卻或領取紀錄
     */
    public void recordUnlock(Location loc, UUID playerUuid, VaultTemplate template) {
        if (loc == null || playerUuid == null || template == null) return;
        String key = toLocationKey(loc);
        long now = System.currentTimeMillis();
        long expireTime = now + (long) template.getCooldownSeconds() * 1000L;

        switch (template.getCooldownMode()) {
            case ONCE_PER_PLAYER -> {
                rewardedPlayers.computeIfAbsent(key, k -> ConcurrentHashMap.newKeySet()).add(playerUuid);
                if (plugin.getPlayerDataManager() != null) {
                    plugin.getPlayerDataManager().getPlayerData(playerUuid).addOpenedVault(key);
                    plugin.getPlayerDataManager().markDirty(playerUuid);
                }
            }
            case GLOBAL_COOLDOWN -> {
                globalCooldowns.put(key, expireTime);
                trackExpiry(expireTime);
            }
            case PLAYER_COOLDOWN -> {
                playerCooldowns.computeIfAbsent(key, k -> new ConcurrentHashMap<>()).put(playerUuid, expireTime);
                trackExpiry(expireTime);
                if (plugin.getPlayerDataManager() != null) {
                    plugin.getPlayerDataManager().getPlayerData(playerUuid).setVaultCooldown(key, expireTime);
                    plugin.getPlayerDataManager().markDirty(playerUuid);
                }
            }
        }
        // 僅標記髒資料，由心跳計時器定期批次寫檔 (不再每次開鎖都複製全部資料並重寫整個檔案)
        dirty = true;

        // 立即同步至世界上原版 Vault TileState，避免冷卻中玩家靠近時觸發原版開啟樣式與音效
        Block block = loc.getBlock();
        if (block.getType() == Material.VAULT && block.getState() instanceof Vault vaultState) {
            vaultState.addRewardedPlayer(playerUuid);
            if (template.getCooldownMode() == VaultCooldownMode.GLOBAL_COOLDOWN) {
                vaultState.setActivationRange(0.0);
            }
            vaultState.update(true, false);
        }
    }

    public void clearCooldown(Location loc) {
        if (loc == null) return;
        String key = toLocationKey(loc);
        playerCooldowns.remove(key);
        globalCooldowns.remove(key);
        rewardedPlayers.remove(key);
        dirty = true;

        Block block = loc.getBlock();
        if (block.getType() == Material.VAULT && block.getState() instanceof Vault vaultState) {
            for (UUID u : new ArrayList<>(vaultState.getRewardedPlayers())) {
                vaultState.removeRewardedPlayer(u);
            }
            vaultState.setActivationRange(4.5);
            vaultState.update(true, false);
        }
        ejectingVaults.remove(key);
    }

    public boolean isEjecting(Location loc) {
        if (loc == null) return false;
        return ejectingVaults.contains(toLocationKey(loc));
    }

    public void setEjecting(Location loc, boolean ejecting) {
        if (loc == null) return;
        String key = toLocationKey(loc);
        if (ejecting) {
            ejectingVaults.add(key);
        } else {
            ejectingVaults.remove(key);
        }
    }

    // ==========================================
    // 已放置寶庫方塊追蹤與同步
    // ==========================================

    public void registerVault(Location loc, String templateName) {
        if (loc == null || templateName == null) return;
        String key = toLocationKey(loc);
        locationCache.put(key, loc.clone());
        putPlaced(key, templateName);
    }

    public void unregisterVault(Location loc) {
        if (loc == null) return;
        String key = toLocationKey(loc);
        locationCache.remove(key);
        pendingChunkSync.remove(key);
        if (placedVaults.remove(key) != null) {
            dirty = true;
        }
        chunkIndex.remove(key);
    }

    /**
     * 登記已放置寶庫並同步區塊索引；內容未變更時不標記髒資料
     */
    private void putPlaced(String key, String templateName) {
        String prev = placedVaults.put(key, templateName);
        if (prev == null) {
            chunkIndex.add(key);
        }
        if (!templateName.equals(prev)) {
            dirty = true;
        }
    }

    private void trackExpiry(long expireTime) {
        if (expireTime < nextExpiryMillis) {
            nextExpiryMillis = expireTime;
        }
    }

    public Location parseLocation(String locKey) {
        if (locKey == null || locKey.isEmpty()) return null;
        Location cached = locationCache.get(locKey);
        if (cached != null) return cached;

        String[] parts = locKey.split(":");
        if (parts.length != 4) return null;
        World world = Bukkit.getWorld(parts[0]);
        if (world == null) return null;
        try {
            int x = Integer.parseInt(parts[1]);
            int y = Integer.parseInt(parts[2]);
            int z = Integer.parseInt(parts[3]);
            Location loc = new Location(world, x, y, z);
            locationCache.put(locKey, loc);
            return loc;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 當配置儲存（例如切換為不祥模式）時，立即同步世界上所有已載入的同名寶庫方塊
     */
    public void updatePlacedVaultBlocks(VaultTemplate template) {
        if (template == null) return;
        for (Map.Entry<String, String> entry : placedVaults.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(template.getName())) {
                Location loc = parseLocation(entry.getKey());
                if (loc != null && loc.getWorld() != null && loc.getWorld().isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
                    Block block = loc.getBlock();
                    if (block.getType() == Material.VAULT) {
                        syncVaultBlock(block, template.getName());
                    }
                }
            }
        }
    }

    /**
     * 同步單一方塊的不祥狀態、外觀與 TileState
     */
    public void syncVaultBlock(Block block, String templateName) {
        if (block == null || block.getType() != Material.VAULT) return;
        VaultTemplate template = getTemplate(templateName);
        if (template == null) return;

        Location loc = block.getLocation();
        String locKey = toLocationKey(loc);
        putPlaced(locKey, template.getName());
        long now = System.currentTimeMillis();

        boolean globalInCd = false;
        if (template.getCooldownMode() == VaultCooldownMode.GLOBAL_COOLDOWN) {
            Long expire = globalCooldowns.get(locKey);
            if (expire != null && expire > now) {
                globalInCd = true;
            }
        }

        // 1. 同步 BlockData (不祥屬性與冷卻外觀)
        if (block.getBlockData() instanceof org.bukkit.block.data.type.Vault vaultData) {
            boolean changed = false;
            if (vaultData.isOminous() != template.isOminous()) {
                vaultData.setOminous(template.isOminous());
                changed = true;
            }
            // 若在全域冷卻中，外觀強制維持關閉 (INACTIVE)；若在吐物品中維持 EJECTING
            if (globalInCd && vaultData.getVaultState() != org.bukkit.block.data.type.Vault.State.EJECTING
                    && vaultData.getVaultState() != org.bukkit.block.data.type.Vault.State.INACTIVE) {
                vaultData.setVaultState(org.bukkit.block.data.type.Vault.State.INACTIVE);
                changed = true;
            }
            // 僅在實際變更時寫入方塊，且不觸發相鄰物理更新
            if (changed) {
                block.setBlockData(vaultData, false);
            }
        }

        // 2. 同步 TileState (原版鑰匙、感應半徑、冷卻名單)
        if (block.getState() instanceof Vault vaultState) {
            vaultState.setKeyItem(template.getKeyItem());

            // 全域冷卻時將感應半徑設為 0.0，使任何玩家靠近都無法觸發原版開啟樣式與音效
            if (globalInCd) {
                vaultState.setActivationRange(0.0);
            } else {
                vaultState.setActivationRange(4.5);
            }

            // 同步終生一次已領取名單
            Set<UUID> onceSet = rewardedPlayers.get(locKey);
            if (onceSet != null) {
                for (UUID u : onceSet) {
                    if (!vaultState.hasRewardedPlayer(u)) {
                        vaultState.addRewardedPlayer(u);
                    }
                }
            }

            // 同步個人冷卻名單：未過期者加入已領取（靠近不啟動），已過期者移除（靠近可啟動）
            Map<UUID, Long> pMap = playerCooldowns.get(locKey);
            if (pMap != null) {
                for (Map.Entry<UUID, Long> e : pMap.entrySet()) {
                    if (e.getValue() > now) {
                        if (!vaultState.hasRewardedPlayer(e.getKey())) {
                            vaultState.addRewardedPlayer(e.getKey());
                        }
                    } else {
                        vaultState.removeRewardedPlayer(e.getKey());
                    }
                }
            }

            vaultState.update(true, false);
        }
    }

    // 區塊載入後待同步的寶庫，使用線程安全的 Set 防止並發區塊載入時觸發 ConcurrentModificationException
    private final java.util.Set<String> pendingChunkSync = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private BukkitTask chunkSyncTask;

    /**
     * 當區塊載入時，把區塊內已放置的自訂寶庫排入同步佇列 (每 tick 最多處理 performance.chunk-sync-per-tick 個)
     */
    public void onChunkLoad(Chunk chunk) {
        if (chunk == null || chunkIndex.isEmpty()) return;
        java.util.Set<String> keys = chunkIndex.get(chunk.getWorld().getName(), chunk.getX(), chunk.getZ());
        if (keys.isEmpty()) return;
        pendingChunkSync.addAll(keys);
        ensureChunkSyncTask();
    }

    private synchronized void ensureChunkSyncTask() {
        if (chunkSyncTask == null && plugin.isEnabled()) {
            chunkSyncTask = Bukkit.getScheduler().runTaskTimer(plugin, this::drainChunkSync, 1L, 1L);
        }
    }

    private void drainChunkSync() {
        int budget = plugin.getConfigManager().getChunkSyncPerTick();
        Iterator<String> it = pendingChunkSync.iterator();
        while (budget > 0 && it.hasNext()) {
            String locKey = it.next();
            it.remove();
            String templateName = placedVaults.get(locKey);
            if (templateName == null || templateName.isEmpty()) continue;
            ChunkIndex.ParsedKey p = ChunkIndex.parse(locKey);
            if (p == null) continue;
            World world = Bukkit.getWorld(p.world());
            if (world == null || !world.isChunkLoaded(p.x() >> 4, p.z() >> 4)) continue;
            syncVaultBlock(world.getBlockAt(p.x(), p.y(), p.z()), templateName);
            budget--;
        }
        if (pendingChunkSync.isEmpty()) {
            synchronized (this) {
                if (pendingChunkSync.isEmpty() && chunkSyncTask != null) {
                    chunkSyncTask.cancel();
                    chunkSyncTask = null;
                }
            }
        }
    }

    // ==========================================
    // 冷卻結束心跳檢測計時器
    // ==========================================

    public void startTicker() {
        if (tickerTask != null) {
            tickerTask.cancel();
        }
        tickerTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickCooldowns, 20L, 20L);
    }

    public void stopTicker() {
        if (tickerTask != null) {
            tickerTask.cancel();
            tickerTask = null;
        }
        if (chunkSyncTask != null) {
            chunkSyncTask.cancel();
            chunkSyncTask = null;
        }
        pendingChunkSync.clear();
    }

    public void tickCooldowns() {
        long now = System.currentTimeMillis();
        boolean changed = false;

        if (now < nextExpiryMillis) {
            // 尚無任何冷卻到期：零走訪，只做定期存檔檢查
            autoSave();
            return;
        }
        long nextExpiry = Long.MAX_VALUE;

        // 1. 全域冷卻檢查
        Iterator<Map.Entry<String, Long>> gIt = globalCooldowns.entrySet().iterator();
        while (gIt.hasNext()) {
            Map.Entry<String, Long> entry = gIt.next();
            if (entry.getValue() <= now) {
                String locKey = entry.getKey();
                gIt.remove();
                changed = true;
                handleGlobalCooldownExpired(locKey);
            } else if (entry.getValue() < nextExpiry) {
                nextExpiry = entry.getValue();
            }
        }

        // 2. 個人冷卻檢查
        Iterator<Map.Entry<String, Map<UUID, Long>>> pIt = playerCooldowns.entrySet().iterator();
        while (pIt.hasNext()) {
            Map.Entry<String, Map<UUID, Long>> entry = pIt.next();
            String locKey = entry.getKey();
            Map<UUID, Long> map = entry.getValue();
            List<UUID> expiredUuids = new ArrayList<>();
            Iterator<Map.Entry<UUID, Long>> subIt = map.entrySet().iterator();
            while (subIt.hasNext()) {
                Map.Entry<UUID, Long> sub = subIt.next();
                if (sub.getValue() <= now) {
                    expiredUuids.add(sub.getKey());
                    subIt.remove();
                    changed = true;
                } else if (sub.getValue() < nextExpiry) {
                    nextExpiry = sub.getValue();
                }
            }
            if (!expiredUuids.isEmpty()) {
                handlePlayerCooldownExpired(locKey, expiredUuids);
            }
            if (map.isEmpty()) {
                pIt.remove();
            }
        }

        // 所有變動皆在主執行緒，走訪結果即為最新的最早到期時間
        nextExpiryMillis = nextExpiry;

        if (changed) {
            dirty = true;
        }
        autoSave();
    }

    private void autoSave() {
        // 定期存檔檢查 (預設每 30 秒且資料異動時才排入背景 I/O 佇列)
        autoSaveCounter++;
        if (autoSaveCounter >= plugin.getConfigManager().getRuntimeSaveIntervalSeconds() && dirty) {
            autoSaveCounter = 0;
            saveRuntimeData();
        }
    }

    private void handleGlobalCooldownExpired(String locKey) {
        Location loc = parseLocation(locKey);
        if (loc == null || loc.getWorld() == null || !loc.getWorld().isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) return;
        Block block = loc.getBlock();
        if (block.getType() != Material.VAULT) return;

        String templateName = placedVaults.get(locKey);
        if (templateName == null) return;
        VaultTemplate template = getTemplate(templateName);
        if (template == null) return;

        if (block.getBlockData() instanceof org.bukkit.block.data.type.Vault vaultData
                && vaultData.isOminous() != template.isOminous()) {
            vaultData.setOminous(template.isOminous());
            block.setBlockData(vaultData, false);
        }

        if (block.getState() instanceof Vault vaultState) {
            vaultState.setActivationRange(4.5);
            vaultState.update(true, false);
        }
    }

    private void handlePlayerCooldownExpired(String locKey, List<UUID> expiredUuids) {
        Location loc = parseLocation(locKey);
        if (loc == null || loc.getWorld() == null || !loc.getWorld().isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) return;
        Block block = loc.getBlock();
        if (block.getType() != Material.VAULT) return;

        if (block.getState() instanceof Vault vaultState) {
            for (UUID u : expiredUuids) {
                vaultState.removeRewardedPlayer(u);
            }
            vaultState.update(true, false);
        }
    }

    // ==========================================
    // 運行期冷卻與位置資料持久化 (vault_runtime.yml)
    // ==========================================

    public void saveRuntimeData() {
        saveRuntimeData(false);
    }

    public void saveRuntimeData(boolean sync) {
        dirty = false;
        // 主執行緒僅採集記憶體快照，耗時 < 0.1ms，徹底消除 YamlConfiguration 節點樹建構之 CPU 與 GC 尖峰
        Map<String, Long> globalSnapshot = new HashMap<>(globalCooldowns);
        Map<String, Map<UUID, Long>> playerSnapshot = new HashMap<>();
        for (Map.Entry<String, Map<UUID, Long>> entry : playerCooldowns.entrySet()) {
            playerSnapshot.put(entry.getKey(), new HashMap<>(entry.getValue()));
        }
        Map<String, List<String>> rewardedSnapshot = new HashMap<>();
        for (Map.Entry<String, Set<UUID>> entry : rewardedPlayers.entrySet()) {
            List<String> uuids = entry.getValue().stream().map(UUID::toString).toList();
            rewardedSnapshot.put(entry.getKey(), uuids);
        }
        Map<String, String> placedSnapshot = new HashMap<>(placedVaults);

        Runnable saveTask = () -> {
            YamlConfiguration yaml = new YamlConfiguration();
            long now = System.currentTimeMillis();

            // 1. 全域冷卻
            for (Map.Entry<String, Long> entry : globalSnapshot.entrySet()) {
                if (entry.getValue() > now) {
                    yaml.set("global." + entry.getKey(), entry.getValue());
                }
            }

            // 2. 個人冷卻
            for (Map.Entry<String, Map<UUID, Long>> entry : playerSnapshot.entrySet()) {
                String locKey = entry.getKey();
                for (Map.Entry<UUID, Long> pEntry : entry.getValue().entrySet()) {
                    if (pEntry.getValue() > now) {
                        yaml.set("player." + locKey + "." + pEntry.getKey().toString(), pEntry.getValue());
                    }
                }
            }

            // 3. 終生一次
            for (Map.Entry<String, List<String>> entry : rewardedSnapshot.entrySet()) {
                yaml.set("once." + entry.getKey(), entry.getValue());
            }

            // 4. 已放置寶庫方塊位置
            for (Map.Entry<String, String> entry : placedSnapshot.entrySet()) {
                yaml.set("placed." + entry.getKey(), entry.getValue());
            }

            try {
                clre20.customLootX.storage.Storage.store().save(clre20.customLootX.storage.StorageIds.VAULT, yaml);
            } catch (IOException e) {
                dirty = true;
                plugin.logWarn(Lang.t("text.vault-template-manager.save-runtime-data.m1", "message", e.getMessage()));
            }
        };

        AsyncIO.run(saveTask, sync || !plugin.isEnabled());
    }

    public void loadRuntimeData() {
        if (!clre20.customLootX.storage.Storage.store().exists(clre20.customLootX.storage.StorageIds.VAULT)) return;
        YamlConfiguration yaml = clre20.customLootX.storage.Storage.store().load(clre20.customLootX.storage.StorageIds.VAULT);
        long now = System.currentTimeMillis();

        globalCooldowns.clear();
        if (yaml.isConfigurationSection("global")) {
            for (String key : yaml.getConfigurationSection("global").getKeys(false)) {
                long expire = yaml.getLong("global." + key, 0);
                if (expire > now) {
                    globalCooldowns.put(key, expire);
                }
            }
        }

        playerCooldowns.clear();
        if (yaml.isConfigurationSection("player")) {
            for (String locKey : yaml.getConfigurationSection("player").getKeys(false)) {
                if (yaml.isConfigurationSection("player." + locKey)) {
                    Map<UUID, Long> map = new ConcurrentHashMap<>();
                    for (String uuidStr : yaml.getConfigurationSection("player." + locKey).getKeys(false)) {
                        long expire = yaml.getLong("player." + locKey + "." + uuidStr, 0);
                        if (expire > now) {
                            try {
                                map.put(UUID.fromString(uuidStr), expire);
                            } catch (Exception ignored) {}
                        }
                    }
                    if (!map.isEmpty()) {
                        playerCooldowns.put(locKey, map);
                    }
                }
            }
        }

        rewardedPlayers.clear();
        if (yaml.isConfigurationSection("once")) {
            for (String locKey : yaml.getConfigurationSection("once").getKeys(false)) {
                List<String> list = yaml.getStringList("once." + locKey);
                Set<UUID> set = ConcurrentHashMap.newKeySet();
                for (String uStr : list) {
                    try {
                        set.add(UUID.fromString(uStr));
                    } catch (Exception ignored) {}
                }
                if (!set.isEmpty()) {
                    rewardedPlayers.put(locKey, set);
                }
            }
        }

        placedVaults.clear();
        if (yaml.isConfigurationSection("placed")) {
            for (String locKey : yaml.getConfigurationSection("placed").getKeys(false)) {
                String tName = yaml.getString("placed." + locKey);
                if (tName != null) {
                    placedVaults.put(locKey, tName);
                }
            }
        }
        for (String locKey : globalCooldowns.keySet()) {
            placedVaults.putIfAbsent(locKey, "");
        }
        for (String locKey : playerCooldowns.keySet()) {
            placedVaults.putIfAbsent(locKey, "");
        }
        for (String locKey : rewardedPlayers.keySet()) {
            placedVaults.putIfAbsent(locKey, "");
        }

        chunkIndex.clear();
        for (String locKey : placedVaults.keySet()) {
            chunkIndex.add(locKey);
        }
        nextExpiryMillis = 0L; // 下一次心跳重新計算
    }
}
