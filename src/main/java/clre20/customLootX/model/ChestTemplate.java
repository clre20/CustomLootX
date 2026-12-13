package clre20.customLootX.model;

import clre20.customLootX.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 自訂箱子配置模型
 */
public class ChestTemplate {

    /** 精靈裡可選的容器 (依顯示順序) */
    public static final List<Material> CONTAINERS = List.of(
            Material.CHEST, Material.TRAPPED_CHEST, Material.BARREL, Material.CHEST_MINECART,
            Material.COPPER_CHEST, Material.EXPOSED_COPPER_CHEST, Material.WEATHERED_COPPER_CHEST, Material.OXIDIZED_COPPER_CHEST,
            Material.WAXED_COPPER_CHEST, Material.WAXED_EXPOSED_COPPER_CHEST, Material.WAXED_WEATHERED_COPPER_CHEST, Material.WAXED_OXIDIZED_COPPER_CHEST,
            Material.SHULKER_BOX, Material.WHITE_SHULKER_BOX, Material.ORANGE_SHULKER_BOX, Material.MAGENTA_SHULKER_BOX,
            Material.LIGHT_BLUE_SHULKER_BOX, Material.YELLOW_SHULKER_BOX, Material.LIME_SHULKER_BOX, Material.PINK_SHULKER_BOX,
            Material.GRAY_SHULKER_BOX, Material.LIGHT_GRAY_SHULKER_BOX, Material.CYAN_SHULKER_BOX, Material.PURPLE_SHULKER_BOX,
            Material.BLUE_SHULKER_BOX, Material.BROWN_SHULKER_BOX, Material.GREEN_SHULKER_BOX, Material.RED_SHULKER_BOX,
            Material.BLACK_SHULKER_BOX
    );

    private static final Set<Material> CONTAINER_SET = EnumSet.copyOf(CONTAINERS);

    private static final Set<Material> LARGE_CAPABLE = EnumSet.of(
            Material.CHEST, Material.TRAPPED_CHEST,
            Material.COPPER_CHEST, Material.EXPOSED_COPPER_CHEST, Material.WEATHERED_COPPER_CHEST, Material.OXIDIZED_COPPER_CHEST,
            Material.WAXED_COPPER_CHEST, Material.WAXED_EXPOSED_COPPER_CHEST, Material.WAXED_WEATHERED_COPPER_CHEST, Material.WAXED_OXIDIZED_COPPER_CHEST
    );

    public static boolean isContainer(Material m) {
        return m != null && CONTAINER_SET.contains(m);
    }

    public static boolean supportsLarge(Material m) {
        return m != null && LARGE_CAPABLE.contains(m);
    }

    public static final int MAX_ROLLS = 54;

    private String name;
    private String folder = "";
    private String displayName;
    private Material material = Material.CHEST;
    private boolean large = false;
    private ChestDistribution distribution = ChestDistribution.PER_PLAYER;
    private ChestFillMode fillMode = ChestFillMode.RANDOM;
    private int rollMin = 3;
    private int rollMax = 6;
    private List<LootItem> items = new ArrayList<>();
    private final TreeMap<Integer, LootItem> slots = new TreeMap<>();
    private ChestRefillMode refillMode = ChestRefillMode.PLAYER_COOLDOWN;
    private int refillSeconds = 3600;
    private boolean preventBreak = true;
    private boolean preventAutomation = true;
    private boolean requireKey = false;
    private ItemStack keyItem = null;
    private boolean clearOnClose = false;
    private boolean allowDeposit = false;
    private String broadcastMessage;

    public ChestTemplate(String name) {
        this.name = name;
        this.displayName = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFolder() {
        return folder;
    }

    public void setFolder(String folder) {
        this.folder = folder == null ? "" : folder;
    }

    public String getDisplayName() {
        return (displayName == null || displayName.isEmpty()) ? name : displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Material getMaterial() {
        return material;
    }

    public void setMaterial(Material material) {
        this.material = isContainer(material) ? material : Material.CHEST;
        if (!supportsLarge(this.material)) {
            setLarge(false);
        }
    }

    public boolean isLarge() {
        return large && supportsLarge(material);
    }

    public void setLarge(boolean large) {
        this.large = large && supportsLarge(material);
        // 縮小時移除超出範圍的固定格子
        int size = getSize();
        slots.keySet().removeIf(s -> s >= size);
    }

    /** 容量：大箱子 54 格，其餘 27 格 */
    public int getSize() {
        return isLarge() ? 54 : 27;
    }

    public ChestDistribution getDistribution() {
        return distribution;
    }

    public void setDistribution(ChestDistribution distribution) {
        this.distribution = distribution == null ? ChestDistribution.PER_PLAYER : distribution;
        if (!refillMode.supports(this.distribution)) {
            refillMode = ChestRefillMode.defaultFor(this.distribution);
        }
    }

    public ChestFillMode getFillMode() {
        return fillMode;
    }

    public void setFillMode(ChestFillMode fillMode) {
        this.fillMode = fillMode == null ? ChestFillMode.RANDOM : fillMode;
    }

    public int getRollMin() {
        return Math.max(1, Math.min(rollMin, getRollMax()));
    }

    public int getRollMax() {
        return Math.max(1, Math.min(MAX_ROLLS, rollMax));
    }

    public void setRollRange(int min, int max) {
        int a = Math.max(1, Math.min(MAX_ROLLS, min));
        int b = Math.max(1, Math.min(MAX_ROLLS, max));
        this.rollMin = Math.min(a, b);
        this.rollMax = Math.max(a, b);
    }

    public List<LootItem> getItems() {
        return items;
    }

    public void setItems(List<LootItem> items) {
        this.items = items == null ? new ArrayList<>() : new ArrayList<>(items);
    }

    /** 固定擺放：格子 -> 物品 (LootItem 的 chance 代表該格出現機率) */
    public Map<Integer, LootItem> getSlots() {
        return slots;
    }

    public void setSlot(int slot, LootItem item) {
        if (slot < 0 || slot >= getSize()) return;
        if (item == null || item.isAir()) {
            slots.remove(slot);
        } else {
            slots.put(slot, item);
        }
    }

    public ChestRefillMode getRefillMode() {
        return refillMode.supports(distribution) ? refillMode : ChestRefillMode.defaultFor(distribution);
    }

    public void setRefillMode(ChestRefillMode refillMode) {
        this.refillMode = refillMode == null ? ChestRefillMode.defaultFor(distribution) : refillMode;
    }

    public int getRefillSeconds() {
        return Math.max(1, refillSeconds);
    }

    public void setRefillSeconds(int refillSeconds) {
        this.refillSeconds = Math.max(1, Math.min(31_536_000, refillSeconds));
    }

    public boolean isPreventBreak() {
        return preventBreak;
    }

    public void setPreventBreak(boolean preventBreak) {
        this.preventBreak = preventBreak;
    }

    public boolean isPreventAutomation() {
        return preventAutomation;
    }

    public void setPreventAutomation(boolean preventAutomation) {
        this.preventAutomation = preventAutomation;
    }

    public boolean isRequireKey() {
        return requireKey;
    }

    public void setRequireKey(boolean requireKey) {
        this.requireKey = requireKey;
    }

    public ItemStack getKeyItem() {
        return keyItem == null ? new ItemStack(Material.TRIAL_KEY) : keyItem.clone();
    }

    public boolean hasCustomKey() {
        return keyItem != null;
    }

    public void setKeyItem(ItemStack keyItem) {
        if (keyItem == null || keyItem.getType().isAir()) {
            this.keyItem = null;
        } else {
            this.keyItem = keyItem.clone();
            this.keyItem.setAmount(1);
        }
    }

    public boolean isClearOnClose() {
        return clearOnClose;
    }

    public void setClearOnClose(boolean clearOnClose) {
        this.clearOnClose = clearOnClose;
    }

    public boolean isAllowDeposit() {
        return allowDeposit;
    }

    public void setAllowDeposit(boolean allowDeposit) {
        this.allowDeposit = allowDeposit;
    }

    public String getBroadcastMessage() {
        return broadcastMessage;
    }

    public void setBroadcastMessage(String broadcastMessage) {
        this.broadcastMessage = broadcastMessage;
    }

    public double getTotalChance() {
        double total = 0.0;
        for (LootItem item : items) {
            total += item.getChance();
        }
        return TextUtil.roundChance(total);
    }

    public boolean isTotalChanceValid() {
        return Math.abs(getTotalChance() - 100.0) < 0.00001;
    }

    /** 戰利品設定是否完整 (隨機：總和 100% 且至少一件；固定：至少一格) */
    public boolean isLootValid() {
        if (fillMode == ChestFillMode.FIXED) {
            return !slots.isEmpty();
        }
        return !items.isEmpty() && isTotalChanceValid();
    }

    /** 這個配置會出現的所有物品 (用於說明文字、出貨紀錄關鍵字) */
    public List<LootItem> getAllLoot() {
        if (fillMode == ChestFillMode.FIXED) {
            return Collections.unmodifiableList(new ArrayList<>(slots.values()));
        }
        return Collections.unmodifiableList(items);
    }

    public ChestTemplate cloneTemplate() {
        ChestTemplate c = new ChestTemplate(name);
        c.folder = folder;
        c.displayName = displayName;
        c.material = material;
        c.large = large;
        c.distribution = distribution;
        c.fillMode = fillMode;
        c.rollMin = rollMin;
        c.rollMax = rollMax;
        for (LootItem li : items) c.items.add(li.cloneItem());
        for (Map.Entry<Integer, LootItem> e : slots.entrySet()) c.slots.put(e.getKey(), e.getValue().cloneItem());
        c.refillMode = refillMode;
        c.refillSeconds = refillSeconds;
        c.preventBreak = preventBreak;
        c.preventAutomation = preventAutomation;
        c.requireKey = requireKey;
        c.keyItem = keyItem == null ? null : keyItem.clone();
        c.clearOnClose = clearOnClose;
        c.allowDeposit = allowDeposit;
        c.broadcastMessage = broadcastMessage;
        return c;
    }
}
