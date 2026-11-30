package clre20.customLootX.gui;

import clre20.customLootX.config.Lang;

import clre20.customLootX.CustomLootX;
import clre20.customLootX.model.LootItem;
import clre20.customLootX.model.LootTemplate;
import clre20.customLootX.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class ItemChanceGui extends CustomGuiHolder {

    private final CustomLootX plugin;
    private final Player player;
    private final LootTemplate template;
    private final int itemIndex;
    private final Runnable onReturn;

    public ItemChanceGui(CustomLootX plugin, Player player, LootTemplate template, int itemIndex, Runnable onReturn) {
        this.plugin = plugin;
        this.player = player;
        this.template = template;
        this.itemIndex = itemIndex;
        this.onReturn = onReturn;

        String defaultItemName = plugin.getConfigManager().getText("gui.chance.default-item-name", null);
        String airItemName = plugin.getConfigManager().getText("gui.chance.air-item-name", null);

        String itemName = defaultItemName;
        if (itemIndex >= 0 && itemIndex < template.getItems().size()) {
            LootItem lootItem = template.getItems().get(itemIndex);
            if (lootItem.isAir()) {
                itemName = airItemName;
            } else if (lootItem.getItem() != null) {
                ItemStack is = lootItem.getItem();
                if (is.hasItemMeta() && is.getItemMeta().hasDisplayName()) {
                    itemName = TextUtil.toPlainText(is.getItemMeta().displayName());
                } else {
                    itemName = is.getType().name();
                }
            }
        }

        this.inventory = Bukkit.createInventory(this, 27, plugin.getConfigManager().getComponent("gui.chance.title-format", null, "%item%", itemName));
        render();
    }

    public void open() {
        player.openInventory(this.inventory);
    }

    private void render() {
        String fillerName = plugin.getConfigManager().getText("gui.common.filler-name", null);
        ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, fillerName, null);
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, filler);
        }

        if (itemIndex < 0 || itemIndex >= template.getItems().size()) {
            if (onReturn != null) onReturn.run();
            return;
        }

        LootItem lootItem = template.getItems().get(itemIndex);
        double currentChance = lootItem.getChance();
        double totalChance = template.getTotalChance();
        double diff = 100.00 - totalChance;

        // Slot 13: Target item preview
        String airDisplayName = plugin.getConfigManager().getText("gui.chance.air-display-name", null);
        ItemStack displayItem;
        if (lootItem.isAir()) {
            displayItem = new ItemStack(Material.BARRIER);
            ItemMeta meta = displayItem.getItemMeta();
            if (meta != null) {
                meta.displayName(TextUtil.parse(airDisplayName));
                displayItem.setItemMeta(meta);
            }
        } else {
            displayItem = lootItem.getItem();
        }

        ItemMeta meta = displayItem.getItemMeta();
        if (meta != null) {
            List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            String totalStr = (template.isValidTotal() ? Lang.t("text.item-chance-gui.render.m1") : Lang.t("text.item-chance-gui.render.m2")) + TextUtil.formatPercent(totalChance);
            String diffStr = Math.abs(diff) < 0.001 ? Lang.t("text.item-chance-gui.render.m3") : (diff > 0 ? Lang.t("text.item-chance-gui.render.m4") : Lang.t("text.item-chance-gui.render.m5")) + TextUtil.formatPercent(diff);

            List<Component> extra = plugin.getConfigManager().getComponentList(
                    "gui.chance.preview-lore", null,
                    "%chance%", TextUtil.formatPercent(currentChance),
                    "%total%", totalStr,
                    "%diff%", diffStr
            );
            lore.addAll(extra);
            meta.lore(lore);
            displayItem.setItemMeta(meta);
        }
        inventory.setItem(13, displayItem);

        // Decrease buttons (Left side)
        String m10Name = plugin.getConfigManager().getText("gui.chance.btn-minus-10-name", null);
        List<String> m10Lore = plugin.getConfigManager().getStringList("gui.chance.btn-minus-10-lore", null);
        inventory.setItem(9, createButton(Material.RED_CONCRETE, m10Name, m10Lore));

        String m1Name = plugin.getConfigManager().getText("gui.chance.btn-minus-1-name", null);
        List<String> m1Lore = plugin.getConfigManager().getStringList("gui.chance.btn-minus-1-lore", null);
        inventory.setItem(10, createButton(Material.RED_CONCRETE, m1Name, m1Lore));

        String m01Name = plugin.getConfigManager().getText("gui.chance.btn-minus-01-name", null);
        List<String> m01Lore = plugin.getConfigManager().getStringList("gui.chance.btn-minus-01-lore", null);
        inventory.setItem(11, createButton(Material.RED_STAINED_GLASS_PANE, m01Name, m01Lore));

        String m001Name = plugin.getConfigManager().getText("gui.chance.btn-minus-001-name", null);
        List<String> m001Lore = plugin.getConfigManager().getStringList("gui.chance.btn-minus-001-lore", null);
        inventory.setItem(12, createButton(Material.RED_DYE, m001Name, m001Lore));

        // Increase buttons (Right side)
        String p001Name = plugin.getConfigManager().getText("gui.chance.btn-plus-001-name", null);
        List<String> p001Lore = plugin.getConfigManager().getStringList("gui.chance.btn-plus-001-lore", null);
        inventory.setItem(14, createButton(Material.LIME_DYE, p001Name, p001Lore));

        String p01Name = plugin.getConfigManager().getText("gui.chance.btn-plus-01-name", null);
        List<String> p01Lore = plugin.getConfigManager().getStringList("gui.chance.btn-plus-01-lore", null);
        inventory.setItem(15, createButton(Material.LIME_STAINED_GLASS_PANE, p01Name, p01Lore));

        String p1Name = plugin.getConfigManager().getText("gui.chance.btn-plus-1-name", null);
        List<String> p1Lore = plugin.getConfigManager().getStringList("gui.chance.btn-plus-1-lore", null);
        inventory.setItem(16, createButton(Material.LIME_CONCRETE, p1Name, p1Lore));

        String p10Name = plugin.getConfigManager().getText("gui.chance.btn-plus-10-name", null);
        List<String> p10Lore = plugin.getConfigManager().getStringList("gui.chance.btn-plus-10-lore", null);
        inventory.setItem(17, createButton(Material.LIME_CONCRETE, p10Name, p10Lore));

        // Functional buttons
        String returnName = plugin.getConfigManager().getText("gui.common.return-to-pool-name", null);
        List<String> returnLore = plugin.getConfigManager().getStringList("gui.common.return-to-pool-lore", null);
        inventory.setItem(18, createButton(Material.ARROW, returnName, returnLore));

        String chatName = plugin.getConfigManager().getText("gui.chance.chat-input-name", null);
        List<String> chatLore = plugin.getConfigManager().getStringList(
                "gui.chance.chat-input-lore", null);
        inventory.setItem(21, createButton(Material.PAPER, chatName, chatLore));

        String fillName = plugin.getConfigManager().getText("gui.chance.fill-100-name", null);
        String diffPrefixStr = (diff > 0 ? "+" : "") + TextUtil.formatPercent(diff);
        List<String> fillLore = plugin.getConfigManager().getStringList(
                "gui.chance.fill-100-lore", null,
                "%diff%", diffPrefixStr
        );
        inventory.setItem(22, createButton(Material.GOLD_INGOT, fillName, fillLore));

        String removeName = plugin.getConfigManager().getText("gui.chance.remove-name", null);
        List<String> removeLore = plugin.getConfigManager().getStringList("gui.chance.remove-lore", null);
        inventory.setItem(26, createButton(Material.LAVA_BUCKET, removeName, removeLore));

        // Slot 3: 全服每日上限
        int sDaily = lootItem.getLimitServerDaily();
        String sDailyName = Lang.t("text.item-chance-gui.render.m6", "s-daily", (sDaily > 0 ? Lang.t("text.item-chance-gui.extra.render.m1", "s-daily", sDaily) : Lang.t("text.item-chance-gui.extra.render.m2")));
        List<String> sDailyLore = List.of(
                Lang.t("text.item-chance-gui.render.m7"),
                Lang.t("text.item-chance-gui.render.m8"),
                Lang.t("text.item-chance-gui.render.m9"),
                Lang.t("text.item-chance-gui.render.m10", "s-daily", (sDaily > 0 ? Lang.t("text.item-chance-gui.extra.render.m3", "s-daily", sDaily) : Lang.t("text.item-chance-gui.extra.render.m4"))),
                Lang.t("text.item-chance-gui.render.m11"),
                Lang.t("text.item-chance-gui.render.m12"),
                Lang.t("text.item-chance-gui.render.m13")
        );
        inventory.setItem(3, createButton(Material.CLOCK, sDailyName, sDailyLore));

        // Slot 4: 全服每月上限
        int sMonthly = lootItem.getLimitServerMonthly();
        String sMonthlyName = Lang.t("text.item-chance-gui.render.m14", "s-monthly", (sMonthly > 0 ? Lang.t("text.item-chance-gui.extra.render.m5", "s-monthly", sMonthly) : Lang.t("text.item-chance-gui.extra.render.m6")));
        List<String> sMonthlyLore = List.of(
                Lang.t("text.item-chance-gui.render.m15"),
                Lang.t("text.item-chance-gui.render.m16"),
                Lang.t("text.item-chance-gui.render.m17"),
                Lang.t("text.item-chance-gui.render.m18", "s-monthly", (sMonthly > 0 ? Lang.t("text.item-chance-gui.extra.render.m7", "s-monthly", sMonthly) : Lang.t("text.item-chance-gui.extra.render.m8"))),
                Lang.t("text.item-chance-gui.render.m19"),
                Lang.t("text.item-chance-gui.render.m20"),
                Lang.t("text.item-chance-gui.render.m21")
        );
        inventory.setItem(4, createButton(Material.COMPASS, sMonthlyName, sMonthlyLore));

        // Slot 5: 個人每日上限 (每人每天)
        int pDaily = lootItem.getLimitPlayerDaily();
        String pDailyName = Lang.t("text.item-chance-gui.render.m22", "p-daily", (pDaily > 0 ? Lang.t("text.item-chance-gui.extra.render.m9", "p-daily", pDaily) : Lang.t("text.item-chance-gui.extra.render.m10")));
        List<String> pDailyLore = List.of(
                Lang.t("text.item-chance-gui.render.m23"),
                Lang.t("text.item-chance-gui.render.m24"),
                Lang.t("text.item-chance-gui.render.m25"),
                Lang.t("text.item-chance-gui.render.m26", "p-daily", (pDaily > 0 ? Lang.t("text.item-chance-gui.extra.render.m11", "p-daily", pDaily) : Lang.t("text.item-chance-gui.extra.render.m12"))),
                Lang.t("text.item-chance-gui.render.m27"),
                Lang.t("text.item-chance-gui.render.m28"),
                Lang.t("text.item-chance-gui.render.m29")
        );
        inventory.setItem(5, createButton(Material.PLAYER_HEAD, pDailyName, pDailyLore));

        // Slot 6: 個人上限 (終生/每人總量上限)
        int pTotal = lootItem.getLimitPlayerTotal();
        String pTotalName = Lang.t("text.item-chance-gui.render.m30", "p-total", (pTotal > 0 ? Lang.t("text.item-chance-gui.extra.render.m13", "p-total", pTotal) : Lang.t("text.item-chance-gui.extra.render.m14")));
        List<String> pTotalLore = List.of(
                Lang.t("text.item-chance-gui.render.m31"),
                Lang.t("text.item-chance-gui.render.m32"),
                Lang.t("text.item-chance-gui.render.m33"),
                Lang.t("text.item-chance-gui.render.m34"),
                Lang.t("text.item-chance-gui.render.m35", "p-total", (pTotal > 0 ? Lang.t("text.item-chance-gui.extra.render.m15", "p-total", pTotal) : Lang.t("text.item-chance-gui.extra.render.m16"))),
                Lang.t("text.item-chance-gui.render.m36"),
                Lang.t("text.item-chance-gui.render.m37"),
                Lang.t("text.item-chance-gui.render.m38")
        );
        inventory.setItem(6, createButton(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, pTotalName, pTotalLore));

        // Slot 24: 全服獲獎通告開關
        boolean bc = lootItem.isBroadcast();
        String bcName = bc ? Lang.t("text.item-chance-gui.render.m39") : Lang.t("text.item-chance-gui.render.m40");
        List<String> bcLore = List.of(
                Lang.t("text.item-chance-gui.render.m41"),
                Lang.t("text.item-chance-gui.render.m42"),
                Lang.t("text.item-chance-gui.render.m43"),
                bc ? Lang.t("text.item-chance-gui.render.m44") : Lang.t("text.item-chance-gui.render.m45"),
                Lang.t("text.item-chance-gui.render.m46"),
                Lang.t("text.item-chance-gui.render.m47")
        );
        inventory.setItem(24, createButton(Material.BELL, bcName, bcLore));
    }

    private ItemStack createButton(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.parse(name));
            if (loreLines != null) {
                List<Component> lore = new ArrayList<>();
                for (String line : loreLines) {
                    lore.add(TextUtil.parse(line));
                }
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot < 0 || slot >= 27) {
            return;
        }

        if (itemIndex < 0 || itemIndex >= template.getItems().size()) {
            if (onReturn != null) onReturn.run();
            return;
        }

        LootItem item = template.getItems().get(itemIndex);

        switch (slot) {
            case 3 -> handleLimitClick(event, item.getLimitServerDaily(), item::setLimitServerDaily, Lang.t("text.item-chance-gui.handle-click.m1"));
            case 4 -> handleLimitClick(event, item.getLimitServerMonthly(), item::setLimitServerMonthly, Lang.t("text.item-chance-gui.handle-click.m2"));
            case 5 -> handleLimitClick(event, item.getLimitPlayerDaily(), item::setLimitPlayerDaily, Lang.t("text.item-chance-gui.handle-click.m3"));
            case 6 -> handleLimitClick(event, item.getLimitPlayerTotal(), item::setLimitPlayerTotal, Lang.t("text.item-chance-gui.handle-click.m4"));

            case 9 -> adjustChance(item, -10.00);
            case 10 -> adjustChance(item, -1.00);
            case 11 -> adjustChance(item, -0.10);
            case 12 -> adjustChance(item, -0.01);

            case 14 -> adjustChance(item, 0.01);
            case 15 -> adjustChance(item, 0.10);
            case 16 -> adjustChance(item, 1.00);
            case 17 -> adjustChance(item, 10.00);

            case 18 -> {
                // Return to parent
                plugin.getConfigManager().playSound(player, "click");
                if (onReturn != null) onReturn.run();
            }

            case 21 -> {
                // Exact chat input
                plugin.getConfigManager().playSound(player, "click");
                plugin.getChatInputManager().requestInput(
                        player,
                        plugin.getConfigManager().getRawMessage("input-prompt"),
                        input -> {
                            try {
                                double parsed = Double.parseDouble(input.trim().replace("%", ""));
                                if (parsed < 0.00001 || parsed > 100.00000) {
                                    plugin.getConfigManager().send(player, "input-invalid");
                                } else {
                                    item.setChance(TextUtil.roundChance(parsed));
                                    plugin.getConfigManager().send(player, "input-success", "%chance%", TextUtil.formatPercent(TextUtil.roundChance(parsed)));
                                    plugin.getConfigManager().playSound(player, "success");
                                }
                            } catch (NumberFormatException e) {
                                plugin.getConfigManager().send(player, "input-invalid");
                                plugin.getConfigManager().playSound(player, "error");
                            }
                            this.render();
                            this.open();
                        },
                        () -> {
                            this.render();
                            this.open();
                        }
                );
            }

            case 22 -> {
                // Fill remainder to 100%
                double otherSum = 0.0;
                for (int i = 0; i < template.getItems().size(); i++) {
                    if (i != itemIndex) {
                        otherSum += template.getItems().get(i).getChance();
                    }
                }
                double needed = TextUtil.roundChance(100.00 - otherSum);
                if (needed >= 0.01 && needed <= 100.00) {
                    item.setChance(needed);
                    plugin.getConfigManager().playSound(player, "success");
                } else if (needed < 0.01) {
                    item.setChance(0.01);
                    plugin.getConfigManager().playSound(player, "error");
                }
                render();
            }

            case 24 -> {
                // Toggle broadcast
                item.setBroadcast(!item.isBroadcast());
                plugin.getConfigManager().playSound(player, "click");
                render();
            }

            case 26 -> {
                // Delete item
                template.removeItem(itemIndex);
                plugin.getConfigManager().playSound(player, "click");
                if (onReturn != null) onReturn.run();
            }
        }
    }

    private void adjustChance(LootItem item, double delta) {
        double newChance = TextUtil.roundChance(item.getChance() + delta);
        if (newChance < 0.0) newChance = 0.0;
        if (newChance > 100.0) newChance = 100.0;
        item.setChance(newChance);
        plugin.getConfigManager().playSound(player, "click");
        render();
    }

    private void handleLimitClick(InventoryClickEvent event, int currentVal, java.util.function.Consumer<Integer> setter, String label) {
        if (event.isRightClick() || event.getClick() == org.bukkit.event.inventory.ClickType.SWAP_OFFHAND) {
            setter.accept(0);
            plugin.getConfigManager().playSound(player, "click");
            player.sendMessage(TextUtil.parse(Lang.t("text.item-chance-gui.handle-limit-click.m1", "prefix", plugin.getConfigManager().getPrefix(), "label", label)));
            render();
            return;
        }

        plugin.getConfigManager().playSound(player, "click");
        plugin.getChatInputManager().requestInput(
                player,
                Lang.t("text.item-chance-gui.handle-limit-click.m2", "label", label),
                input -> {
                    try {
                        int parsed = Integer.parseInt(input.trim());
                        if (parsed < 0) {
                            plugin.getConfigManager().playSound(player, "error");
                            player.sendMessage(TextUtil.parse(Lang.t("text.item-chance-gui.handle-limit-click.m3", "prefix", plugin.getConfigManager().getPrefix())));
                        } else {
                            setter.accept(parsed);
                            plugin.getConfigManager().playSound(player, "success");
                            player.sendMessage(TextUtil.parse(Lang.t("text.item-chance-gui.handle-limit-click.m4", "prefix", plugin.getConfigManager().getPrefix(), "label", label, "parsed", (parsed > 0 ? parsed : Lang.t("text.item-chance-gui.extra.handle-limit-click.m1")))));
                        }
                    } catch (NumberFormatException e) {
                        plugin.getConfigManager().playSound(player, "error");
                        player.sendMessage(TextUtil.parse(Lang.t("text.item-chance-gui.handle-limit-click.m5", "prefix", plugin.getConfigManager().getPrefix())));
                    }
                    render();
                    open();
                },
                () -> {
                    render();
                    open();
                }
        );
    }
}
