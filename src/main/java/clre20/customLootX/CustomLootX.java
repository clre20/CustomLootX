package clre20.customLootX;

import clre20.customLootX.config.Lang;

import clre20.customLootX.command.ClxCommand;
import clre20.customLootX.config.ConfigManager;
import clre20.customLootX.gui.GuiManager;
import clre20.customLootX.listener.BlockEventListener;
import clre20.customLootX.listener.ChatListener;
import clre20.customLootX.listener.PlayerInteractListener;
import clre20.customLootX.manager.ChatInputManager;
import clre20.customLootX.manager.ItemManager;
import clre20.customLootX.manager.ResetManager;
import clre20.customLootX.manager.TemplateManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class CustomLootX extends JavaPlugin {

    private static CustomLootX instance;

    private ConfigManager configManager;
    private TemplateManager templateManager;
    private clre20.customLootX.manager.VaultTemplateManager vaultTemplateManager;
    private clre20.customLootX.manager.SpawnerTemplateManager spawnerTemplateManager;
    private clre20.customLootX.manager.ChestTemplateManager chestTemplateManager;
    private clre20.customLootX.manager.DraftManager draftManager;
    private clre20.customLootX.manager.LootLimitManager lootLimitManager;
    private clre20.customLootX.manager.PlayerDataManager playerDataManager;
    private ItemManager itemManager;
    private ResetManager resetManager;
    private ChatInputManager chatInputManager;
    private GuiManager guiManager;
    private clre20.customLootX.update.UpdateChecker updateChecker;
    private PlayerInteractListener playerInteractListener;

    public static CustomLootX getInstance() {
        return instance;
    }

    // 主控台日誌專用背景執行緒：Component 解析與輸出不占用主執行緒
    private volatile java.util.concurrent.ExecutorService logExecutor;

    @Override
    public void onEnable() {
        instance = this;

        // 啟動集中式背景 I/O 佇列 (所有資料檔寫入皆依序在此執行)
        clre20.customLootX.util.AsyncIO.start(msg -> getLogger().warning(msg));
        this.logExecutor = java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "CustomLootX-Log");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });

        // Initialize managers
        this.configManager = new ConfigManager(this);
        // 運行資料儲存 (YAML / SQLite / MySQL)：必須在所有會讀取運行資料的管理器之前建立
        clre20.customLootX.storage.Storage.init(this);
        clre20.customLootX.util.RenameAliases.load(this::logWarn);
        this.playerDataManager = new clre20.customLootX.manager.PlayerDataManager(this);
        this.lootLimitManager = new clre20.customLootX.manager.LootLimitManager(this);
        this.itemManager = new ItemManager(this);
        this.draftManager = new clre20.customLootX.manager.DraftManager(this);
        this.templateManager = new TemplateManager(this);
        this.vaultTemplateManager = new clre20.customLootX.manager.VaultTemplateManager(this);
        this.spawnerTemplateManager = new clre20.customLootX.manager.SpawnerTemplateManager(this);
        this.chestTemplateManager = new clre20.customLootX.manager.ChestTemplateManager(this);
        this.resetManager = new ResetManager(this);
        this.chatInputManager = new ChatInputManager(this);
        this.guiManager = new GuiManager(this);
        this.playerInteractListener = new PlayerInteractListener(this);

        // 非同步啟動巡檢清理逾期草稿，避免開服主執行緒檔案 I/O 卡頓
        clre20.customLootX.util.AsyncIO.submit(() -> {
            int cleaned = this.draftManager.cleanExpiredDrafts();
            if (cleaned > 0) {
                logConsole(Lang.t("text.custom-loot-x.on-enable.m1", "cleaned", cleaned));
            }
        });

        // Register event listeners
        getServer().getPluginManager().registerEvents(guiManager, this);
        getServer().getPluginManager().registerEvents(playerInteractListener, this);
        getServer().getPluginManager().registerEvents(new BlockEventListener(this), this);
        getServer().getPluginManager().registerEvents(new clre20.customLootX.listener.VaultBlockListener(this), this);
        getServer().getPluginManager().registerEvents(new clre20.customLootX.listener.SpawnerBlockListener(this), this);
        getServer().getPluginManager().registerEvents(new clre20.customLootX.listener.ChestBlockListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(new clre20.customLootX.listener.DraftItemListener(this), this);

        try {
            Class.forName("io.papermc.paper.event.block.VaultChangeStateEvent");
            getServer().getPluginManager().registerEvents(new clre20.customLootX.listener.VaultStateChangeListener(this), this);
        } catch (Throwable ignored) {
        }

        // Register commands
        ClxCommand clxCmd = new ClxCommand(this);
        if (getCommand("clx") != null) {
            getCommand("clx").setExecutor(clxCmd);
            getCommand("clx").setTabCompleter(clxCmd);
        }

        // Start Vault, Spawner & Archaeology Reset tickers
        if (resetManager != null) {
            resetManager.startTicker();
        }
        if (vaultTemplateManager != null) {
            vaultTemplateManager.startTicker();
        }
        if (spawnerTemplateManager != null) {
            spawnerTemplateManager.startTicker();
        }
        if (chestTemplateManager != null) {
            chestTemplateManager.startTicker();
        }

        // 檢查更新：有 HttpHub 時由它統一檢查與提醒，否則自己在背景查一次
        updateChecker = new clre20.customLootX.update.UpdateChecker(this);
        getServer().getPluginManager().registerEvents(new clre20.customLootX.listener.UpdateJoinListener(this), this);
        if (httpHubEnabled()) {
            if (getConfig().getBoolean("update-checker.check-on-startup", true)) {
                clre20.httpHub.api.HttpHubAPI.registerUpdateCheck(this, clre20.customLootX.update.UpdateChecker.REPO,
                        getPluginMeta().getVersion(), "customlootx.version", null);
            }
        } else if (getConfig().getBoolean("update-checker.check-on-startup", true)) {
            updateChecker.check(r -> {
                if (!r.success() || r.newer()) updateChecker.report(getServer().getConsoleSender(), r);
            });
        }

        logConsole(Lang.t("text.custom-loot-x.on-enable.m2"));
    }

    @Override
    public void onDisable() {
        // 先關閉所有「每人一份」箱子介面，讓剩下的內容寫回玩家資料再存檔
        if (chestTemplateManager != null) {
            chestTemplateManager.closeAllViewers();
            chestTemplateManager.stopTicker();
            chestTemplateManager.saveRuntimeData(true);
        }
        if (chatInputManager != null) {
            for (org.bukkit.entity.Player p : getServer().getOnlinePlayers()) {
                chatInputManager.cancelInput(p);
            }
        }
        if (resetManager != null) {
            resetManager.stopTicker();
        }
        if (vaultTemplateManager != null) {
            vaultTemplateManager.stopTicker();
            vaultTemplateManager.saveRuntimeData(true);
        }
        if (spawnerTemplateManager != null) {
            spawnerTemplateManager.stopTicker();
            spawnerTemplateManager.saveRuntimeData(true);
        }
        if (playerDataManager != null) {
            playerDataManager.saveAll(true);
        }
        if (lootLimitManager != null) {
            lootLimitManager.save(true);
        }
        // 等候背景佇列中所有存檔寫入完成
        clre20.customLootX.util.AsyncIO.shutdown(15000L);
        clre20.customLootX.storage.Storage.shutdown();
        logConsole(Lang.t("text.custom-loot-x.on-disable.m1"));
        java.util.concurrent.ExecutorService ex = this.logExecutor;
        this.logExecutor = null;
        if (ex != null) {
            ex.shutdown();
            try {
                ex.awaitTermination(3, java.util.concurrent.TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * 輸出帶色彩與統一前綴的控制台訊息 (支援 MiniMessage 與 Legacy & 彩色碼)
     */
    public void logConsole(String message) {
        emitConsole(Lang.t("text.custom-loot-x.log-console.m1", "message", message));
    }

    public void logWarn(String message) {
        emitConsole(Lang.t("text.custom-loot-x.log-warn.m1", "message", message));
    }

    public void logError(String message) {
        emitConsole(Lang.t("text.custom-loot-x.log-error.m1", "message", message));
    }

    /**
     * 輸出主控台訊息：預設交由背景執行緒解析彩色碼並輸出 (主控台寫入為執行緒安全)，
     * 大量開獎/重置日誌不再占用主執行緒 tick 時間；可於 config.yml performance.async-console-log 關閉。
     */
    private void emitConsole(String raw) {
        java.util.concurrent.ExecutorService ex = this.logExecutor;
        boolean async = ex != null && !ex.isShutdown()
                && (configManager == null || configManager.isAsyncConsoleLog());
        if (async) {
            try {
                ex.execute(() -> sendToConsole(raw));
                return;
            } catch (java.util.concurrent.RejectedExecutionException ignored) {
            }
        }
        sendToConsole(raw);
    }

    private static void sendToConsole(String raw) {
        try {
            org.bukkit.Bukkit.getConsoleSender().sendMessage(clre20.customLootX.util.TextUtil.parse(raw));
        } catch (Throwable ignored) {
        }
    }

    public clre20.customLootX.update.UpdateChecker getUpdateChecker() {
        return updateChecker;
    }

    /** HttpHub 是否已啟用（先確認插件存在，沒裝時不會載入它的類別）。 */
    public boolean httpHubEnabled() {
        return getServer().getPluginManager().isPluginEnabled("HttpHub") && clre20.httpHub.api.HttpHubAPI.isAvailable();
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public clre20.customLootX.manager.ChestTemplateManager getChestTemplateManager() {
        return chestTemplateManager;
    }

    public TemplateManager getTemplateManager() {
        return templateManager;
    }

    public clre20.customLootX.manager.VaultTemplateManager getVaultTemplateManager() {
        return vaultTemplateManager;
    }

    public clre20.customLootX.manager.SpawnerTemplateManager getSpawnerTemplateManager() {
        return spawnerTemplateManager;
    }

    public clre20.customLootX.manager.DraftManager getDraftManager() {
        return draftManager;
    }

    public ItemManager getItemManager() {
        return itemManager;
    }

    public ResetManager getResetManager() {
        return resetManager;
    }

    public ChatInputManager getChatInputManager() {
        return chatInputManager;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    public PlayerInteractListener getPlayerInteractListener() {
        return playerInteractListener;
    }

    public clre20.customLootX.manager.LootLimitManager getLootLimitManager() {
        return lootLimitManager;
    }

    public clre20.customLootX.manager.PlayerDataManager getPlayerDataManager() {
        return playerDataManager;
    }
}
