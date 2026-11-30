package clre20.customLootX.util;

import clre20.customLootX.config.Lang;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;

public final class TextUtil {

    private static final LegacyComponentSerializer AMPERSAND_SERIALIZER = 
            LegacyComponentSerializer.builder().character('&').hexColors().useUnusualXRepeatedCharacterHexFormat().build();
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer PLAIN_SERIALIZER = 
            net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText();

    private TextUtil() {}

    public static String toPlainText(Component component) {
        if (component == null) return "";
        return PLAIN_SERIALIZER.serialize(component);
    }

    /**
     * Convert an Adventure Component back to legacy & color code format (e.g. &4紅色)
     */
    public static String toLegacyText(Component component) {
        if (component == null) return "";
        return AMPERSAND_SERIALIZER.serialize(component);
    }

    /**
     * Check if a string starts with a color or formatting code (&, §, or MiniMessage tag)
     */
    public static boolean hasColorPrefix(String text) {
        if (text == null || text.isEmpty()) return false;
        String trimmed = text.trim();
        if (trimmed.startsWith("&") || trimmed.startsWith("§")) {
            return trimmed.length() >= 2;
        }
        if (trimmed.startsWith("<") && trimmed.contains(">")) {
            return true;
        }
        return false;
    }

    /**
     * Ensure text has a color prefix, defaulting to white (&f) if none is provided
     */
    public static String ensureDefaultWhite(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "";
        }
        String trimmed = text.trim();
        if (!hasColorPrefix(trimmed)) {
            return Lang.t("text.text-util.white.m1", "trimmed", trimmed);
        }
        return trimmed;
    }

    /**
     * Parse lore line with default white color (&f) and no italic style
     */
    public static Component parseLore(String line) {
        if (line == null || line.isEmpty()) {
            return Component.empty();
        }
        String formatted = ensureDefaultWhite(line);
        return parse(formatted).decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
    }

    /**
     * Convert legacy & codes or MiniMessage tags to Adventure Component
     */
    public static Component parse(String message) {
        if (message == null || message.isEmpty()) {
            return Component.empty();
        }
        if (message.contains("&")) {
            return AMPERSAND_SERIALIZER.deserialize(message);
        }
        if (message.contains("<") && message.contains(">")) {
            try {
                return MINI_MESSAGE.deserialize(message);
            } catch (Exception ignored) {
            }
        }
        return Component.text(message);
    }

    /**
     * Colorize legacy string using & codes
     */
    public static String color(String text) {
        if (text == null) return "";
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    /**
     * Format double percentage to exactly five decimal places (e.g. 45.72305%)
     */
    public static String formatPercent(double percent) {
        return String.format(java.util.Locale.US, "%.5f%%", percent);
    }

    /**
     * Format double chance to exactly five decimal places without percent sign (e.g. 45.72305)
     */
    public static String formatChance(double chance) {
        return String.format(java.util.Locale.US, "%.5f", chance);
    }

    /**
     * Round double to 5 decimal places to prevent floating point precision issues
     */
    public static double roundChance(double val) {
        return Math.round(val * 100000.0) / 100000.0;
    }

    /**
     * 隨機抽取 0.00001 ~ maxWeight (對齊 1.00000 ~ 100.00000 的 5 位小數精度)，
     * 取的數值精確至小數點後 5 位，例如: 45.72305
     */
    public static double rollRandomChance(double maxWeight) {
        if (maxWeight <= 0.0) return 0.0;
        long maxUnits = Math.round(maxWeight * 100000.0);
        if (maxUnits <= 1L) return Math.round(maxWeight * 100000.0) / 100000.0;
        long rolledUnits = java.util.concurrent.ThreadLocalRandom.current().nextLong(1L, maxUnits + 1);
        return rolledUnits / 100000.0;
    }

    /**
     * Get human-readable item name (custom display name or material name)
     */
    public static String getItemName(org.bukkit.inventory.ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return Lang.t("text.text-util.name.m1");
        }
        if (item.hasItemMeta()) {
            org.bukkit.inventory.meta.ItemMeta meta = item.getItemMeta();
            if (meta != null && meta.hasDisplayName()) {
                try {
                    Component comp = meta.displayName();
                    if (comp != null) {
                        String plain = toPlainText(comp).trim();
                        if (!plain.isEmpty()) {
                            return plain;
                        }
                    }
                } catch (Throwable ignored) {
                }
                try {
                    String legacy = meta.getDisplayName();
                    if (legacy != null && !legacy.trim().isEmpty()) {
                        String stripped = ChatColor.stripColor(legacy).trim();
                        if (!stripped.isEmpty()) {
                            return stripped;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            if (meta != null && meta.hasItemName()) {
                try {
                    Component comp = meta.itemName();
                    if (comp != null) {
                        String plain = toPlainText(comp).trim();
                        if (!plain.isEmpty()) {
                            return plain;
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }

        String zhName = getMaterialFriendlyName(item.getType());
        if (zhName != null && !zhName.isEmpty()) {
            return zhName;
        }

        try {
            String i18n = item.getI18NDisplayName();
            if (i18n != null && !i18n.trim().isEmpty()) {
                return i18n.trim();
            }
        } catch (Throwable ignored) {
        }

        String raw = item.getType().name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        for (String word : raw.split(" ")) {
            if (!word.isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return sb.toString();
    }

    /**
     * Format an ItemStack into a clear human-readable string for console logs
     */
    public static String getItemDescription(org.bukkit.inventory.ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return Lang.t("text.text-util.get-item-description.m1");
        }
        String name = getItemName(item);
        if (item.getAmount() > 1) {
            return name + " x" + item.getAmount();
        }
        return name;
    }

    /**
     * Format a list of ItemStacks into JSON array format: ["草地", "葉子", "葉子", "草地", "石頭", "石頭"]
     */
    public static String formatItemNamesJson(java.util.List<org.bukkit.inventory.ItemStack> items) {
        if (items == null || items.isEmpty()) {
            return Lang.t("text.text-util.format-item-names-json.m1");
        }
        java.util.List<String> list = new java.util.ArrayList<>();
        for (org.bukkit.inventory.ItemStack it : items) {
            if (it == null || it.getType().isAir()) continue;
            String name = getItemName(it);
            if (it.getAmount() > 1) {
                list.add("\"" + name + " x" + it.getAmount() + "\"");
            } else {
                list.add("\"" + name + "\"");
            }
        }
        if (list.isEmpty()) {
            return Lang.t("text.text-util.format-item-names-json.m2");
        }
        return "[" + String.join(", ", list) + "]";
    }

    /**
     * Format a list of ItemStacks into JSON array format (alias)
     */
    public static String formatItemList(java.util.List<org.bukkit.inventory.ItemStack> items) {
        return formatItemNamesJson(items);
    }

    /**
     * Format a list of ItemStacks into pure names in JSON array format (alias)
     */
    public static String formatItemNames(java.util.List<org.bukkit.inventory.ItemStack> items) {
        return formatItemNamesJson(items);
    }

    /**
     * 取得原版材質的中文繁體友善顯示名稱
     */
    public static String getMaterialFriendlyName(org.bukkit.Material mat) {
        if (mat == null) return clre20.customLootX.config.Lang.t("names.unknown-material");
        String n = clre20.customLootX.config.Lang.name("material", mat.name());
        if (n != null) return n;
        // 沒有個別名稱時依字尾分類（例如 OAK_LEAVES → 葉子）；順序有意義：PICKAXE 要在 AXE 前面
        String name = mat.name();
        for (String suffix : MATERIAL_SUFFIXES) {
            if (name.endsWith("_" + suffix)) {
                return clre20.customLootX.config.Lang.name("suffix", suffix);
            }
        }
        return null;
    }

    private static final String[] MATERIAL_SUFFIXES = {"LEAVES", "SWORD", "PICKAXE", "AXE", "SHOVEL", "HOE",
            "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "SHULKER_BOX", "ORE"};

    /**
     * 取得常見怪物的中文友善顯示名稱
     */
    public static String getMobDisplayName(org.bukkit.entity.EntityType type) {
        if (type == null) return clre20.customLootX.config.Lang.t("names.unknown-mob");
        String n = clre20.customLootX.config.Lang.name("mob", type.name());
        return n != null ? n : type.name();
    }

    /**
     * 將秒數格式化為 "x分x秒 (x秒)"
     * 例如:
     * 180 -> "3分0秒 (180秒)"
     * 90  -> "1分30秒 (90秒)"
     * 45  -> "0分45秒 (45秒)"
     */
    public static String formatTimeSeconds(long totalSeconds) {
        if (totalSeconds < 0) totalSeconds = 0;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return Lang.t("text.text-util.format-time-seconds.m1", "minutes", minutes, "seconds", seconds, "total-seconds", totalSeconds);
    }
}
