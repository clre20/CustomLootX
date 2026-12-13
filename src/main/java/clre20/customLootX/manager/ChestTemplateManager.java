package clre20.customLootX.manager;

import clre20.customLootX.CustomLootX;
import clre20.customLootX.config.Lang;
import clre20.customLootX.gui.chest.ChestLootHolder;
import clre20.customLootX.model.ChestDistribution;
import clre20.customLootX.model.ChestFillMode;
import clre20.customLootX.model.ChestInstance;
import clre20.customLootX.model.ChestRefillMode;
import clre20.customLootX.model.ChestTemplate;
import clre20.customLootX.model.LootItem;
import clre20.customLootX.model.PlayerData;
import clre20.customLootX.storage.Storage;
import clre20.customLootX.storage.StorageIds;
import clre20.customLootX.util.AsyncIO;
import clre20.customLootX.util.ParallelYamlLoader;
import clre20.customLootX.util.TemplateFolders;
import clre20.customLootX.util.TemplateIndex;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.Lidded;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 自訂箱子：配置讀寫、已放置箱子登記、補貨判斷與戰利品產生。
 * <p>
 * 效能：已放置箱子以「世界名稱 -> 方塊座標長整數」建索引，互動 / 漏斗事件只做一次雜湊查詢；
 * 運行資料只在變動時標記，由每秒的心跳依 performance.runtime-save-interval-seconds 批次排入背景寫入。
 */
public class ChestTemplateManager {

    /** 已放置的箱子方塊 (大箱子兩格各一筆，primary 指向主方塊) */
    public record Placed(String template, String primary, String partner) {
        public boolean isPrimary(String key) {
            return primary.equals(key);
        }
    }

    private final CustomLootX plugin;
    private final File chestDir;
    private final TemplateIndex index = new TemplateIndex();
    private final Map<String, ChestTemplate> templates = new ConcurrentHashMap<>();
    private volatile int modCount = 0;

    // locKey -> Placed
    private final Map<String, Placed> placed = new ConcurrentHashMap<>();
    // worldName -> blockKey 集合 (快速判斷某方塊是否為自訂箱子)
    private final Map<String, Set<Long>> fastIndex = new ConcurrentHashMap<>();
    // 主方塊 -> 指令重置次數
    private final Map<String, Integer> resetTokens = new ConcurrentHashMap<>();
    // 主方塊 -> 全服共用模式的補貨狀態
    private final Map<String, ChestInstance> sharedStates = new ConcurrentHashMap<>();
    // 主方塊 -> 正在看「每人一份」介面的人數 (控制箱蓋動畫)
    private final Map<String, Integer> viewers = new ConcurrentHashMap<>();

    private volatile boolean dirty = false;
    private int saveCounter = 0;
    private BukkitTask ticker;

    public ChestTemplateManager(CustomLootX plugin) {
        this.plugin = plugin;
        this.chestDir = new File(plugin.getDataFolder(), "data/chest");
        if (!chestDir.exists()) {
            chestDir.mkdirs();
        }
        loadAll();
        loadRuntimeData();
    }

    // ==========================================
    // 配置讀寫
    // ==========================================

    public void loadAll() {
        applyLoaded(readAll());
    }

    public List<ParallelYamlLoader.Loaded> readAll() {
        if (!chestDir.exists()) chestDir.mkdirs();
        List<TemplateFolders.Scanned> files = TemplateFolders.scan(chestDir,
                msg -> plugin.logWarn(Lang.t("chest.log.folder-warning", "msg", msg)));
        return ParallelYamlLoader.load(files, plugin.getConfigManager().getTemplateLoadThreads());
    }

    public void applyLoaded(List<ParallelYamlLoader.Loaded> loaded) {
        Map<String, ChestTemplate> next = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        Map<String, String> folders = new HashMap<>();
        Map<String, File> files = new HashMap<>();
        String baseAbs = chestDir.getAbsolutePath();
        for (ParallelYamlLoader.Loaded l : loaded) {
            File file = l.source().file();
            String rel = file.getAbsolutePath().startsWith(baseAbs) ? file.getAbsolutePath().substring(baseAbs.length() + 1) : file.getName();
            if (l.yaml() == null) {
                plugin.logWarn(Lang.t("chest.log.load-failed", "file", rel, "error", l.error()));
                continue;
            }
            try {
                String fallback = file.getName().substring(0, file.getName().lastIndexOf('.'));
                ChestTemplate t = read(l.yaml(), fallback);
                if (t == null || t.getName() == null || t.getName().isBlank()) continue;
                String key = t.getName().toLowerCase();
                if (files.containsKey(key)) {
                    plugin.logWarn(Lang.t("chest.log.duplicate", "name", t.getName(), "file", rel));
                    continue;
                }
                t.setFolder(l.source().folder());
                next.put(key, t);
                names.put(key, t.getName());
                folders.put(key, l.source().folder());
                files.put(key, file);
            } catch (Exception e) {
                plugin.logWarn(Lang.t("chest.log.load-failed", "file", rel, "error", e.getMessage()));
            }
        }
        templates.clear();
        templates.putAll(next);
        index.replaceAll(names, folders, files);
        plugin.logConsole(Lang.t("chest.log.loaded", "templates", templates.size(), "folders", index.folders().size()));
    }

    public int getModCount() {
        return modCount;
    }

    public TemplateIndex getIndex() {
        return index;
    }

    public ChestTemplate getTemplate(String name) {
        if (name == null) return null;
        ChestTemplate t = templates.get(name.toLowerCase());
        if (t != null) return t;
        String alias = clre20.customLootX.util.RenameAliases.resolve("chest", name);
        return alias == null ? null : templates.get(alias);
    }

    public Collection<ChestTemplate> getAllTemplates() {
        return Collections.unmodifiableCollection(templates.values());
    }

    public boolean saveTemplate(ChestTemplate template) {
        if (template == null || template.getName() == null || template.getName().isBlank()) return false;
        String safeName = template.getName().trim();
        String folder = TemplateFolders.normalize(template.getFolder());
        if (folder == null) folder = "";
        File file;
        try {
            file = TemplateFolders.fileFor(chestDir, folder, safeName);
        } catch (IOException e) {
            plugin.logError(Lang.t("chest.log.save-failed", "name", safeName, "error", e.getMessage()));
            return false;
        }
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        YamlConfiguration yaml = new YamlConfiguration();
        write(yaml, template);
        yaml.set("name", safeName);
        try {
            yaml.save(file);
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
            plugin.logError(Lang.t("chest.log.save-failed", "name", safeName, "error", e.getMessage()));
            return false;
        }
    }

    public boolean deleteTemplate(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase();
        ChestTemplate removed = templates.remove(lower);
        File file = index.fileOf(lower);
        index.remove(lower);
        modCount++;
        if (file != null && file.exists()) {
            return file.delete();
        }
        return removed != null;
    }

    /** 改名：已放置的箱子改指向新名稱 (配置檔由精靈另外處理) */
    public void renamePlaced(String oldName, String newName) {
        if (oldName == null || newName == null || oldName.equalsIgnoreCase(newName)) return;
        for (Map.Entry<String, Placed> e : placed.entrySet()) {
            Placed p = e.getValue();
            if (p.template().equalsIgnoreCase(oldName)) {
                e.setValue(new Placed(newName.toLowerCase(), p.primary(), p.partner()));
                dirty = true;
            }
        }
    }

    // ---------- 序列化 (配置檔與草稿共用) ----------

    public static void write(ConfigurationSection y, ChestTemplate t) {
        y.set("name", t.getName());
        y.set("display-name", t.getDisplayName());
        y.set("container", t.getMaterial().name());
        y.set("large", t.isLarge());
        y.set("distribution", t.getDistribution().name());
        y.set("fill-mode", t.getFillMode().name());
        y.set("rolls.min", t.getRollMin());
        y.set("rolls.max", t.getRollMax());
        y.set("refill.mode", t.getRefillMode().name());
        y.set("refill.seconds", t.getRefillSeconds());
        y.set("options.prevent-break", t.isPreventBreak());
        y.set("options.prevent-automation", t.isPreventAutomation());
        y.set("options.clear-on-close", t.isClearOnClose());
        y.set("options.allow-deposit", t.isAllowDeposit());
        y.set("options.require-key", t.isRequireKey());
        if (t.hasCustomKey()) {
            y.set("key-item", t.getKeyItem());
        }
        if (t.getBroadcastMessage() != null && !t.getBroadcastMessage().isBlank()) {
            y.set("broadcast-message", t.getBroadcastMessage());
        }
        List<Map<String, Object>> pool = new ArrayList<>();
        for (LootItem li : t.getItems()) {
            pool.add(writeLoot(li, -1));
        }
        y.set("items", pool);
        List<Map<String, Object>> fixed = new ArrayList<>();
        for (Map.Entry<Integer, LootItem> e : t.getSlots().entrySet()) {
            fixed.add(writeLoot(e.getValue(), e.getKey()));
        }
        y.set("slots", fixed);
    }

    public static ChestTemplate read(ConfigurationSection y, String fallbackName) {
        String name = y.getString("name", fallbackName);
        if (name == null) return null;
        ChestTemplate t = new ChestTemplate(name);
        t.setDisplayName(y.getString("display-name", name));
        Material mat = Material.matchMaterial(y.getString("container", "CHEST"));
        t.setMaterial(mat == null ? Material.CHEST : mat);
        t.setDistribution(ChestDistribution.fromString(y.getString("distribution")));
        t.setLarge(y.getBoolean("large", false));
        t.setFillMode(ChestFillMode.fromString(y.getString("fill-mode")));
        t.setRollRange(y.getInt("rolls.min", 3), y.getInt("rolls.max", 6));
        t.setRefillMode(ChestRefillMode.fromString(y.getString("refill.mode", ChestRefillMode.defaultFor(t.getDistribution()).name())));
        t.setRefillSeconds(y.getInt("refill.seconds", 3600));
        t.setPreventBreak(y.getBoolean("options.prevent-break", true));
        t.setPreventAutomation(y.getBoolean("options.prevent-automation", true));
        t.setClearOnClose(y.getBoolean("options.clear-on-close", false));
        t.setAllowDeposit(y.getBoolean("options.allow-deposit", false));
        t.setRequireKey(y.getBoolean("options.require-key", false));
        t.setKeyItem(y.getItemStack("key-item"));
        t.setBroadcastMessage(y.getString("broadcast-message", null));
        List<LootItem> pool = new ArrayList<>();
        for (Map<?, ?> m : y.getMapList("items")) {
            LootItem li = readLoot(m);
            if (li != null) pool.add(li);
        }
        t.setItems(pool);
        int size = t.getSize();
        for (Map<?, ?> m : y.getMapList("slots")) {
            int slot = (m.get("slot") instanceof Number n) ? n.intValue() : -1;
            LootItem li = readLoot(m);
            if (li != null && !li.isAir() && slot >= 0 && slot < size) {
                t.setSlot(slot, li);
            }
        }
        return t;
    }

    private static Map<String, Object> writeLoot(LootItem loot, int slot) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (slot >= 0) map.put("slot", slot);
        map.put("chance", TextUtil.roundChance(loot.getChance()));
        map.put("broadcast", loot.isBroadcast());
        if (loot.getBroadcastMessage() != null && !loot.getBroadcastMessage().isBlank()) {
            map.put("broadcast-message", loot.getBroadcastMessage());
        }
        if (loot.getLimitServerDaily() > 0) map.put("limit-server-daily", loot.getLimitServerDaily());
        if (loot.getLimitServerMonthly() > 0) map.put("limit-server-monthly", loot.getLimitServerMonthly());
        if (loot.getLimitPlayerDaily() > 0) map.put("limit-player-daily", loot.getLimitPlayerDaily());
        if (loot.getLimitPlayerTotal() > 0) map.put("limit-player-total", loot.getLimitPlayerTotal());
        if (loot.isAir() || loot.peekItem() == null) {
            map.put("is-air", true);
        } else {
            map.put("item", loot.getItem());
        }
        return map;
    }

    private static LootItem readLoot(Map<?, ?> map) {
        double chance = TextUtil.roundChance(map.get("chance") instanceof Number n ? n.doubleValue() : 0.0);
        boolean isAir = Boolean.parseBoolean(String.valueOf(map.get("is-air")));
        boolean broadcast = Boolean.parseBoolean(String.valueOf(map.get("broadcast")));
        String msg = map.containsKey("broadcast-message") ? String.valueOf(map.get("broadcast-message")) : null;
        ItemStack item = (!isAir && map.get("item") instanceof ItemStack is) ? is : null;
        LootItem li = (isAir || item == null) ? new LootItem(chance, true, broadcast, msg) : new LootItem(item, chance, broadcast, msg);
        li.setLimitServerDaily(map.get("limit-server-daily") instanceof Number n ? n.intValue() : 0);
        li.setLimitServerMonthly(map.get("limit-server-monthly") instanceof Number n ? n.intValue() : 0);
        li.setLimitPlayerDaily(map.get("limit-player-daily") instanceof Number n ? n.intValue() : 0);
        li.setLimitPlayerTotal(map.get("limit-player-total") instanceof Number n ? n.intValue() : 0);
        return li;
    }

    // ==========================================
    // 已放置箱子登記
    // ==========================================

    public static String keyOf(Block b) {
        return b.getWorld().getName() + ":" + b.getX() + ":" + b.getY() + ":" + b.getZ();
    }

    /** 快速判斷 (不建立字串)：供高頻事件最外層過濾 */
    public boolean isCustomChest(Block b) {
        if (b == null || fastIndex.isEmpty()) return false;
        Set<Long> set = fastIndex.get(b.getWorld().getName());
        return set != null && set.contains(Block.getBlockKey(b.getX(), b.getY(), b.getZ()));
    }

    public boolean hasAny() {
        return !placed.isEmpty();
    }

    public Placed getPlaced(Block b) {
        if (!isCustomChest(b)) return null;
        return placed.get(keyOf(b));
    }

    public boolean isPrimaryPlaced(String locKey) {
        Placed p = placed.get(locKey);
        return p != null && p.isPrimary(locKey);
    }

    public void register(Block primary, Block partner, String templateName) {
        String pk = keyOf(primary);
        String sk = partner == null ? null : keyOf(partner);
        String t = templateName.toLowerCase();
        placed.put(pk, new Placed(t, pk, sk));
        addFast(primary);
        if (partner != null) {
            placed.put(sk, new Placed(t, pk, pk));
            addFast(partner);
        }
        dirty = true;
    }

    private void addFast(Block b) {
        fastIndex.computeIfAbsent(b.getWorld().getName(), k -> ConcurrentHashMap.newKeySet())
                .add(Block.getBlockKey(b.getX(), b.getY(), b.getZ()));
    }

    private void removeFast(String locKey) {
        int[] xyz = new int[3];
        String world = parseKey(locKey, xyz);
        if (world == null) return;
        Set<Long> set = fastIndex.get(world);
        if (set != null) {
            set.remove(Block.getBlockKey(xyz[0], xyz[1], xyz[2]));
            if (set.isEmpty()) fastIndex.remove(world);
        }
    }

    /**
     * 移除整個箱子 (兩格一起)，關閉正在看的介面並清掉線上玩家的那份內容。回傳另一格的座標 key (若有)。
     */
    public String unregister(String anyKey) {
        Placed p = placed.get(anyKey);
        if (p == null) return null;
        String primary = p.primary();
        Placed main = placed.remove(primary);
        removeFast(primary);
        String other = null;
        if (main != null && main.partner() != null) {
            placed.remove(main.partner());
            removeFast(main.partner());
            other = main.partner().equals(anyKey) ? primary : main.partner();
        } else if (!primary.equals(anyKey)) {
            other = primary;
        }
        resetTokens.remove(primary);
        sharedStates.remove(primary);
        closeViewers(primary);
        viewers.remove(primary);
        if (plugin.getPlayerDataManager() != null) {
            for (PlayerData pd : plugin.getPlayerDataManager().getDataCache().values()) {
                pd.removeChestInstance(primary);
            }
        }
        dirty = true;
        return other;
    }

    // ---------- 儲物礦車 ----------

    private static final String CART_PREFIX = "cart:";

    /** 儲物礦車的登記 key (用實體 UUID，礦車固定不動所以不會變) */
    public static String keyOf(org.bukkit.entity.Entity e) {
        return CART_PREFIX + e.getUniqueId();
    }

    public static boolean isCartKey(String key) {
        return key != null && key.startsWith(CART_PREFIX);
    }

    /** 礦車上記錄的箱子配置名稱 (不是自訂箱子礦車回傳 null) */
    public String cartTemplateName(org.bukkit.entity.Entity e) {
        if (!(e instanceof org.bukkit.entity.minecart.StorageMinecart)) return null;
        return e.getPersistentDataContainer().get(plugin.getItemManager().KEY_CHEST_TEMPLATE_NAME,
                org.bukkit.persistence.PersistentDataType.STRING);
    }

    /** 自訂箱子礦車的登記；運行資料遺失時依礦車上的標籤自動補登記 */
    public Placed getPlaced(org.bukkit.entity.Entity e) {
        String name = cartTemplateName(e);
        if (name == null) return null;
        String key = keyOf(e);
        Placed p = placed.get(key);
        if (p == null) {
            p = new Placed(name.toLowerCase(), key, null);
            placed.put(key, p);
            dirty = true;
        }
        return p;
    }

    /** 把剛放下的儲物礦車變成自訂箱子：寫入標籤、固定不動、登記 */
    public void setupCart(org.bukkit.entity.minecart.StorageMinecart cart, ChestTemplate t) {
        var pdc = cart.getPersistentDataContainer();
        pdc.set(plugin.getItemManager().KEY_CUSTOM_CHEST, org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
        pdc.set(plugin.getItemManager().KEY_CHEST_TEMPLATE_NAME, org.bukkit.persistence.PersistentDataType.STRING, t.getName().toLowerCase());
        cart.setMaxSpeed(0.0);
        cart.setVelocity(new org.bukkit.util.Vector());
        cart.setPersistent(true);
        cart.getInventory().clear();
        cart.customName(t.getDistribution() == ChestDistribution.SHARED
                ? TextUtil.parse(Lang.t("chest.inventory-title", "name", t.getDisplayName()))
                : null);
        String key = keyOf(cart);
        placed.put(key, new Placed(t.getName().toLowerCase(), key, null));
        dirty = true;
    }

    /** 拿掉礦車的自訂箱子標籤與登記 (礦車本身不動) */
    public void releaseCart(org.bukkit.entity.Entity cart) {
        var pdc = cart.getPersistentDataContainer();
        pdc.remove(plugin.getItemManager().KEY_CUSTOM_CHEST);
        pdc.remove(plugin.getItemManager().KEY_CHEST_TEMPLATE_NAME);
        cart.customName(null);
        unregister(keyOf(cart));
    }

    public List<String> getPrimariesOf(String templateName) {
        List<String> out = new ArrayList<>();
        if (templateName == null) return out;
        for (Map.Entry<String, Placed> e : placed.entrySet()) {
            Placed p = e.getValue();
            if (p.isPrimary(e.getKey()) && p.template().equalsIgnoreCase(templateName)) out.add(e.getKey());
        }
        return out;
    }

    /** 解析 world:x:y:z (世界名稱本身可含冒號)，xyz 寫入陣列，回傳世界名稱；格式錯誤回傳 null */
    public static String parseKey(String key, int[] xyz) {
        if (key == null) return null;
        int c3 = key.lastIndexOf(':');
        int c2 = c3 > 0 ? key.lastIndexOf(':', c3 - 1) : -1;
        int c1 = c2 > 0 ? key.lastIndexOf(':', c2 - 1) : -1;
        if (c1 <= 0) return null;
        try {
            xyz[0] = Integer.parseInt(key.substring(c1 + 1, c2));
            xyz[1] = Integer.parseInt(key.substring(c2 + 1, c3));
            xyz[2] = Integer.parseInt(key.substring(c3 + 1));
        } catch (NumberFormatException e) {
            return null;
        }
        return key.substring(0, c1);
    }

    public static Block blockOf(String key) {
        int[] xyz = new int[3];
        String w = parseKey(key, xyz);
        if (w == null) return null;
        World world = Bukkit.getWorld(w);
        if (world == null || !world.isChunkLoaded(xyz[0] >> 4, xyz[2] >> 4)) return null;
        return world.getBlockAt(xyz[0], xyz[1], xyz[2]);
    }

    // ==========================================
    // 大箱子形狀維護
    // ==========================================

    /** 依登記資料把兩格設成正確的左右半邊，並斷開被原版自動連上的鄰居箱子 */
    public void fixShape(String anyKey) {
        Placed p = placed.get(anyKey);
        if (p == null) return;
        Block primary = blockOf(p.primary());
        if (primary == null) return;
        Placed main = placed.get(p.primary());
        Block partner = (main != null && main.partner() != null) ? blockOf(main.partner()) : null;
        if (!(primary.getBlockData() instanceof org.bukkit.block.data.type.Chest pd)) return;
        BlockFace facing = pd.getFacing();
        if (partner != null && partner.getBlockData() instanceof org.bukkit.block.data.type.Chest sd) {
            boolean partnerClockwise = partner.equals(primary.getRelative(clockwise(facing)));
            setChestType(primary, pd, facing, partnerClockwise ? org.bukkit.block.data.type.Chest.Type.LEFT : org.bukkit.block.data.type.Chest.Type.RIGHT);
            setChestType(partner, sd, facing, partnerClockwise ? org.bukkit.block.data.type.Chest.Type.RIGHT : org.bukkit.block.data.type.Chest.Type.LEFT);
        } else {
            setChestType(primary, pd, facing, org.bukkit.block.data.type.Chest.Type.SINGLE);
        }
        detachNeighbors(primary, partner);
        if (partner != null) detachNeighbors(partner, primary);
    }

    private static void setChestType(Block b, org.bukkit.block.data.type.Chest data, BlockFace facing, org.bukkit.block.data.type.Chest.Type type) {
        if (data.getType() == type && data.getFacing() == facing) return;
        data.setFacing(facing);
        data.setType(type);
        b.setBlockData(data, false);
    }

    /** 斷開連到 self 的其他箱子 (partner 除外) */
    public static void detachNeighbors(Block self, Block partner) {
        for (BlockFace f : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
            Block n = self.getRelative(f);
            if (n.equals(partner)) continue;
            if (n.getBlockData() instanceof org.bukkit.block.data.type.Chest nd
                    && nd.getType() != org.bukkit.block.data.type.Chest.Type.SINGLE) {
                BlockFace toward = nd.getType() == org.bukkit.block.data.type.Chest.Type.LEFT ? clockwise(nd.getFacing()) : counterClockwise(nd.getFacing());
                if (n.getRelative(toward).equals(self)) {
                    nd.setType(org.bukkit.block.data.type.Chest.Type.SINGLE);
                    n.setBlockData(nd, false);
                }
            }
        }
    }

    public static BlockFace clockwise(BlockFace f) {
        return switch (f) {
            case NORTH -> BlockFace.EAST;
            case EAST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.WEST;
            case WEST -> BlockFace.NORTH;
            default -> f;
        };
    }

    public static BlockFace counterClockwise(BlockFace f) {
        return switch (f) {
            case NORTH -> BlockFace.WEST;
            case WEST -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.EAST;
            case EAST -> BlockFace.NORTH;
            default -> f;
        };
    }

    // ==========================================
    // 補貨判斷與戰利品產生
    // ==========================================

    public int getResetToken(String primary) {
        return resetTokens.getOrDefault(primary, 0);
    }

    private static long currentCycle(ChestTemplate t) {
        return System.currentTimeMillis() / (t.getRefillSeconds() * 1000L);
    }

    /** 這一份內容是否該重新產生 */
    public boolean needsRefill(ChestTemplate t, String primary, ChestInstance inst) {
        if (inst == null || inst.getGeneratedAt() <= 0) return true;
        if (inst.getToken() != getResetToken(primary)) return true;
        long now = System.currentTimeMillis();
        return switch (t.getRefillMode()) {
            case PLAYER_COOLDOWN -> now >= inst.getGeneratedAt() + t.getRefillSeconds() * 1000L;
            case GLOBAL_COOLDOWN -> inst.getOpenedAt() > 0 && now >= inst.getOpenedAt() + t.getRefillSeconds() * 1000L;
            case TIMED -> inst.getCycle() != currentCycle(t);
            case MANUAL -> false;
        };
    }

    /** 距離下次補貨的秒數；不會自動補貨時回傳 -1 */
    public long secondsUntilRefill(ChestTemplate t, ChestInstance inst) {
        if (inst == null) return 0;
        long now = System.currentTimeMillis();
        long at = switch (t.getRefillMode()) {
            case PLAYER_COOLDOWN -> inst.getGeneratedAt() + t.getRefillSeconds() * 1000L;
            case GLOBAL_COOLDOWN -> inst.getOpenedAt() > 0 ? inst.getOpenedAt() + t.getRefillSeconds() * 1000L : -1;
            case TIMED -> (currentCycle(t) + 1) * t.getRefillSeconds() * 1000L;
            case MANUAL -> -1;
        };
        if (at < 0) return -1;
        return Math.max(1, (at - now + 999) / 1000);
    }

    /** 產生一份新內容，同時記錄出貨上限、全服通告與日誌 */
    public ItemStack[] generate(ChestTemplate t, Player player, String primary, int size) {
        ItemStack[] out = new ItemStack[size];
        UUID uuid = player == null ? null : player.getUniqueId();
        List<ItemStack> rolled = new ArrayList<>();
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        if (t.getFillMode() == ChestFillMode.FIXED) {
            for (Map.Entry<Integer, LootItem> e : t.getSlots().entrySet()) {
                int slot = e.getKey();
                LootItem li = e.getValue();
                if (slot >= size || li.isAir() || li.peekItem() == null) continue;
                if (plugin.getLootLimitManager().isLimitReached("chest", t.getName(), li, uuid)) continue;
                if (li.getChance() < 100.0 && TextUtil.rollRandomChance(100.0) > li.getChance()) continue;
                ItemStack it = li.getItem();
                out[slot] = it;
                rolled.add(it);
                plugin.getLootLimitManager().recordDrop("chest", t.getName(), li, uuid);
                if (li.isBroadcast()) {
                    plugin.getConfigManager().broadcastReward(player, "chest", t.getDisplayName(), li, t.getBroadcastMessage());
                }
            }
        } else {
            int count = t.getRollMin() + rnd.nextInt(t.getRollMax() - t.getRollMin() + 1);
            List<Integer> free = new ArrayList<>(size);
            for (int i = 0; i < size; i++) free.add(i);
            for (int i = 0; i < count && !free.isEmpty(); i++) {
                LootItem li = rollWeighted(t, uuid);
                if (li == null || li.isAir() || li.peekItem() == null) continue;
                int slot = free.remove(rnd.nextInt(free.size()));
                ItemStack it = li.getItem();
                out[slot] = it;
                rolled.add(it);
                plugin.getLootLimitManager().recordDrop("chest", t.getName(), li, uuid);
                if (li.isBroadcast()) {
                    plugin.getConfigManager().broadcastReward(player, "chest", t.getDisplayName(), li, t.getBroadcastMessage());
                }
            }
        }
        if (plugin.getConfigManager().isLogEnabled("chest-loot")) {
            int[] xyz = new int[3];
            String world = parseKey(primary, xyz);
            if (world == null) world = primary;
            plugin.getConfigManager().log("chest-loot",
                    "%player%", player == null ? "-" : player.getName(),
                    "%name%", t.getName(),
                    "%count%", String.valueOf(rolled.size()),
                    "%items%", TextUtil.formatItemList(rolled),
                    "%world%", String.valueOf(world),
                    "%x%", String.valueOf(xyz[0]), "%y%", String.valueOf(xyz[1]), "%z%", String.valueOf(xyz[2]));
        }
        return out;
    }

    /** 從獎池依權重抽一項 (已達出貨上限的項目排除後照常抽) */
    private LootItem rollWeighted(ChestTemplate t, UUID uuid) {
        List<LootItem> items = t.getItems();
        if (items.isEmpty()) return null;
        double total = 0.0;
        List<LootItem> available = new ArrayList<>(items.size());
        for (LootItem li : items) {
            if (!li.isAir() && li.peekItem() != null && plugin.getLootLimitManager().isLimitReached("chest", t.getName(), li, uuid)) {
                continue;
            }
            available.add(li);
            total += li.getChance();
        }
        if (available.isEmpty() || total <= 0.0) return null;
        double r = TextUtil.rollRandomChance(total);
        double c = 0.0;
        for (LootItem li : available) {
            c += li.getChance();
            if (r <= c) return li;
        }
        return available.get(available.size() - 1);
    }

    // ==========================================
    // 開箱
    // ==========================================

    /** 結果：玩家是否該繼續由原版打開方塊 */
    public enum OpenResult { HANDLED, VANILLA, DENIED }

    /**
     * 玩家右鍵自訂箱子。每人一份：開啟專屬介面；全服共用：必要時先補貨，再交給原版打開。
     */
    public OpenResult open(Player player, Block block, Placed placedInfo) {
        ChestTemplate t = getTemplate(placedInfo.template());
        if (t == null) {
            plugin.getConfigManager().send(player, "template-not-found", "%name%", placedInfo.template());
            return OpenResult.DENIED;
        }
        String primary = placedInfo.primary();
        if (t.getDistribution() == ChestDistribution.PER_PLAYER) {
            openPerPlayer(player, t, primary);
            return OpenResult.HANDLED;
        }
        return openShared(player, t, primary, containerInventory(block)) ? OpenResult.VANILLA : OpenResult.DENIED;
    }

    /** 玩家右鍵自訂箱子礦車，規則和方塊相同 */
    public OpenResult open(Player player, org.bukkit.entity.minecart.StorageMinecart cart, Placed placedInfo) {
        ChestTemplate t = getTemplate(placedInfo.template());
        if (t == null) {
            plugin.getConfigManager().send(player, "template-not-found", "%name%", placedInfo.template());
            return OpenResult.DENIED;
        }
        String primary = placedInfo.primary();
        if (t.getDistribution() == ChestDistribution.PER_PLAYER) {
            openPerPlayer(player, t, primary);
            return OpenResult.HANDLED;
        }
        return openShared(player, t, primary, cart.getInventory()) ? OpenResult.VANILLA : OpenResult.DENIED;
    }

    private boolean consumeKey(Player player, ChestTemplate t) {
        if (!t.isRequireKey()) return true;
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!plugin.getItemManager().matchesKey(hand, t.getKeyItem())) {
            plugin.getConfigManager().sendRaw(player, Lang.t("chest.msg.key-required", "key", TextUtil.getItemName(t.getKeyItem())));
            plugin.getConfigManager().playSound(player, "error");
            return false;
        }
        if (hand.getAmount() > 1) {
            hand.setAmount(hand.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }
        return true;
    }

    private void openPerPlayer(Player player, ChestTemplate t, String primary) {
        PlayerData pd = plugin.getPlayerDataManager().getPlayerData(player.getUniqueId());
        ChestInstance inst = pd.getChestInstance(primary);
        int size = t.getSize();
        boolean refilled = false;
        if (needsRefill(t, primary, inst)) {
            if (!consumeKey(player, t)) return;
            ChestInstance fresh = new ChestInstance();
            fresh.setContents(generate(t, player, primary, size));
            fresh.setGeneratedAt(System.currentTimeMillis());
            fresh.setCycle(t.getRefillMode() == ChestRefillMode.TIMED ? currentCycle(t) : 0L);
            fresh.setToken(getResetToken(primary));
            pd.putChestInstance(primary, fresh);
            inst = fresh;
            refilled = true;
        }
        ChestLootHolder holder = new ChestLootHolder(primary, player.getUniqueId(), t.getName(), t.isAllowDeposit());
        Inventory inv = Bukkit.createInventory(holder, size, TextUtil.parse(Lang.t("chest.inventory-title", "name", t.getDisplayName())));
        holder.setInventory(inv);
        inv.setContents(inst.getContents(size));
        player.openInventory(inv);
        if (player.getOpenInventory().getTopInventory().getHolder(false) == holder) {
            addViewer(primary);
        }
        if (!refilled && inst.isEmpty()) {
            long sec = secondsUntilRefill(t, inst);
            player.sendActionBar(TextUtil.parse(sec > 0
                    ? Lang.t("chest.msg.empty-refill-in", "time", TextUtil.formatTimeSeconds(sec))
                    : Lang.t("chest.msg.empty-no-refill")));
        }
    }

    private boolean openShared(Player player, ChestTemplate t, String primary, Inventory inv) {
        ChestInstance state = sharedStates.get(primary);
        if (needsRefill(t, primary, state)) {
            if (inv == null) return false;
            if (!consumeKey(player, t)) return false;
            ItemStack[] contents = generate(t, player, primary, Math.min(inv.getSize(), t.getSize()));
            inv.clear();
            for (int i = 0; i < contents.length; i++) {
                if (contents[i] != null) inv.setItem(i, contents[i]);
            }
            ChestInstance fresh = new ChestInstance();
            fresh.setGeneratedAt(System.currentTimeMillis());
            fresh.setCycle(t.getRefillMode() == ChestRefillMode.TIMED ? currentCycle(t) : 0L);
            fresh.setToken(getResetToken(primary));
            sharedStates.put(primary, fresh);
            state = fresh;
            dirty = true;
        }
        if (t.getRefillMode() == ChestRefillMode.GLOBAL_COOLDOWN && state.getOpenedAt() <= 0) {
            state.setOpenedAt(System.currentTimeMillis());
            dirty = true;
        }
        return true;
    }

    /** 方塊本身的容器內容 (大箱子會是整個雙箱) */
    public static Inventory containerInventory(Block block) {
        BlockState st = block.getState(false);
        if (st instanceof Container c) {
            return c.getInventory();
        }
        return null;
    }

    /** 每人一份介面關閉：把剩下的內容存回 (或依設定清空) */
    public void onPerPlayerClose(ChestLootHolder holder, Inventory inv) {
        removeViewer(holder.getPrimary());
        PlayerData pd = plugin.getPlayerDataManager().getPlayerData(holder.getOwner());
        if (pd == null) return;
        ChestInstance inst = pd.getChestInstance(holder.getPrimary());
        if (inst == null || !isPrimaryPlaced(holder.getPrimary())) return;
        ChestTemplate t = getTemplate(holder.getTemplate());
        String before = inst.getData();
        if (t != null && t.isClearOnClose()) {
            inst.setContents(null);
        } else {
            inst.setContents(inv.getContents());
        }
        if (!java.util.Objects.equals(before, inst.getData())) {
            // 內容有變 (玩家拿走或放入) 就立即排入背景存檔，不等 30 秒定時存檔，
            // 避免伺服器在這段期間當機時，玩家背包已存檔但箱子內容還是舊的 (造成複製)
            plugin.getPlayerDataManager().savePlayerData(pd, false);
        } else {
            pd.setDirty(true);
        }
    }

    // ---------- 箱蓋動畫 ----------

    private void addViewer(String primary) {
        int n = viewers.merge(primary, 1, Integer::sum);
        if (n == 1) setLid(primary, true);
    }

    private void removeViewer(String primary) {
        Integer n = viewers.computeIfPresent(primary, (k, v) -> v <= 1 ? null : v - 1);
        if (n == null) setLid(primary, false);
    }

    private void setLid(String primary, boolean open) {
        Placed p = placed.get(primary);
        if (p == null) return;
        lid(blockOf(primary), open);
        if (p.partner() != null) lid(blockOf(p.partner()), open);
    }

    private static void lid(Block b, boolean open) {
        if (b == null) return;
        if (b.getState(false) instanceof Lidded l) {
            if (open) l.open();
            else l.close();
        }
    }

    /** 關閉所有正在看此箱子「每人一份」介面的玩家 (會觸發存檔) */
    public void closeViewers(String primary) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof ChestLootHolder h && h.getPrimary().equals(primary)) {
                p.closeInventory();
            }
        }
    }

    public void closeAllViewers() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof ChestLootHolder) {
                p.closeInventory();
            }
        }
    }

    // ==========================================
    // 指令重置
    // ==========================================

    /**
     * 強制補貨。target 為 null：此配置所有箱子下次打開時重新產生；
     * 指定玩家：只清掉該玩家在這些箱子的那一份 (每人一份模式)。
     * @return 影響的箱子數
     */
    public int reset(String templateName, UUID target) {
        List<String> primaries = getPrimariesOf(templateName);
        if (primaries.isEmpty()) return 0;
        if (target == null) {
            for (String pk : primaries) {
                resetTokens.merge(pk, 1, Integer::sum);
                closeViewers(pk);
            }
        } else {
            PlayerData pd = plugin.getPlayerDataManager().getPlayerData(target);
            Player online = Bukkit.getPlayer(target);
            if (online != null && online.getOpenInventory().getTopInventory().getHolder(false) instanceof ChestLootHolder h
                    && primaries.contains(h.getPrimary())) {
                online.closeInventory();
            }
            for (String pk : primaries) {
                pd.removeChestInstance(pk);
            }
        }
        dirty = true;
        return primaries.size();
    }

    // ==========================================
    // 心跳與運行資料
    // ==========================================

    public void startTicker() {
        if (ticker != null) ticker.cancel();
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            saveCounter++;
            if (dirty && saveCounter >= plugin.getConfigManager().getRuntimeSaveIntervalSeconds()) {
                saveCounter = 0;
                saveRuntimeData(false);
            }
        }, 20L, 20L);
    }

    public void stopTicker() {
        if (ticker != null) {
            ticker.cancel();
            ticker = null;
        }
    }

    public void saveRuntimeData(boolean sync) {
        dirty = false;
        Map<String, Placed> placedSnap = new HashMap<>(placed);
        Map<String, Integer> tokenSnap = new HashMap<>(resetTokens);
        Map<String, ChestInstance> stateSnap = new HashMap<>();
        for (Map.Entry<String, ChestInstance> e : sharedStates.entrySet()) {
            stateSnap.put(e.getKey(), e.getValue().copy());
        }
        Runnable task = () -> {
            YamlConfiguration yaml = new YamlConfiguration();
            List<Map<String, Object>> pl = new ArrayList<>();
            for (Map.Entry<String, Placed> e : placedSnap.entrySet()) {
                Placed p = e.getValue();
                if (!p.isPrimary(e.getKey())) continue;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("loc", e.getKey());
                m.put("template", p.template());
                if (p.partner() != null) m.put("partner", p.partner());
                Integer tok = tokenSnap.get(e.getKey());
                if (tok != null && tok != 0) m.put("token", tok);
                ChestInstance st = stateSnap.get(e.getKey());
                if (st != null) {
                    m.put("generated", st.getGeneratedAt());
                    if (st.getOpenedAt() > 0) m.put("opened", st.getOpenedAt());
                    if (st.getCycle() != 0) m.put("cycle", st.getCycle());
                    if (st.getToken() != 0) m.put("generated-token", st.getToken());
                }
                pl.add(m);
            }
            yaml.set("chests", pl);
            try {
                Storage.store().save(StorageIds.CHEST, yaml);
            } catch (IOException ex) {
                dirty = true;
                plugin.logWarn(Lang.t("chest.log.runtime-save-failed", "error", ex.getMessage()));
            }
        };
        AsyncIO.run(task, sync || !plugin.isEnabled());
    }

    private void loadRuntimeData() {
        placed.clear();
        fastIndex.clear();
        resetTokens.clear();
        sharedStates.clear();
        YamlConfiguration yaml = Storage.store().load(StorageIds.CHEST);
        int[] xyz = new int[3];
        for (Map<?, ?> m : yaml.getMapList("chests")) {
            String loc = m.get("loc") == null ? null : String.valueOf(m.get("loc"));
            String tpl = m.get("template") == null ? null : String.valueOf(m.get("template"));
            if (loc == null || tpl == null) continue;
            String partner = null;
            if (isCartKey(loc)) {
                placed.put(loc, new Placed(tpl.toLowerCase(), loc, null));
            } else {
                String world = parseKey(loc, xyz);
                if (world == null) continue;
                partner = m.get("partner") == null ? null : String.valueOf(m.get("partner"));
                placed.put(loc, new Placed(tpl.toLowerCase(), loc, partner));
                fastIndex.computeIfAbsent(world, k -> ConcurrentHashMap.newKeySet()).add(Block.getBlockKey(xyz[0], xyz[1], xyz[2]));
            }
            if (partner != null) {
                String pw = parseKey(partner, xyz);
                if (pw != null) {
                    placed.put(partner, new Placed(tpl.toLowerCase(), loc, loc));
                    fastIndex.computeIfAbsent(pw, k -> ConcurrentHashMap.newKeySet()).add(Block.getBlockKey(xyz[0], xyz[1], xyz[2]));
                }
            }
            if (m.get("token") instanceof Number n && n.intValue() != 0) resetTokens.put(loc, n.intValue());
            if (m.get("generated") instanceof Number g) {
                long opened = m.get("opened") instanceof Number o ? o.longValue() : 0L;
                long cycle = m.get("cycle") instanceof Number c ? c.longValue() : 0L;
                int gt = m.get("generated-token") instanceof Number gtn ? gtn.intValue() : 0;
                sharedStates.put(loc, new ChestInstance(null, g.longValue(), opened, cycle, gt));
            }
        }
    }

    /** 方塊已經不是容器 (例如被其他插件改掉) 時清除登記 */
    public boolean validate(Block b) {
        if (ChestTemplate.isContainer(b.getType())) return true;
        unregister(keyOf(b));
        return false;
    }

    public Location locationOf(String key) {
        Block b = blockOf(key);
        return b == null ? null : b.getLocation();
    }
}
