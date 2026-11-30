package clre20.customLootX.gui.wizard.vault;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.model.LootItem;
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

/**
 * 試煉寶庫單個物品機率設定介面
 * 採用 27 格 3 排標準版型：
 * 第二排：中間為物品，左右分別為染料、玻璃片、混泥土 (左紅 右綠，且綠色統一採用 LIME 亮綠)
 * 第三排：返回、聊天室輸入、自動補足、刪除
 */
public class VaultItemChanceGui extends CustomGuiHolder {

    private final VaultWizardContext context;
    private final LootItem targetItem;

    public VaultItemChanceGui(VaultWizardContext context, LootItem targetItem) {
        this.context = context;
        this.targetItem = targetItem;
        String itemName = targetItem.isAir() ? Lang.t("text.vault-item-chance-gui.vault-item-chance-gui.m1") : TextUtil.getItemName(targetItem.getItem());
        this.inventory = Bukkit.createInventory(this, 27, context.getPlugin().getConfigManager().getComponent("gui.chance.title", null, "%item%", itemName));
        render();
    }

    public void open() {
        context.getPlayer().openInventory(this.inventory);
    }

    private void render() {
        String fillerName = context.getPlugin().getConfigManager().getText("gui.common.filler-name", null);
        ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, fillerName, null);
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, filler);
        }

        // Slot 13: 物品展示與目前機率 (中樣放物品)
        ItemStack displayItem;
        if (targetItem.isAir() || targetItem.getItem() == null) {
            displayItem = new ItemStack(Material.STRUCTURE_VOID);
            ItemMeta meta = displayItem.getItemMeta();
            if (meta != null) {
                meta.displayName(TextUtil.parse(context.getPlugin().getConfigManager().getText("gui.step3.air-item-name", null)));
                displayItem.setItemMeta(meta);
            }
        } else {
            displayItem = targetItem.getItem().clone();
        }

        ItemMeta meta = displayItem.getItemMeta();
        if (meta != null) {
            List<Component> currentLore = meta.lore();
            if (currentLore == null) currentLore = new ArrayList<>();
            List<String> chanceLore = context.getPlugin().getConfigManager().getStringList(
                    "gui.chance.target-lore", null,
                    "%chance%", TextUtil.formatPercent(targetItem.getChance()),
                    "%total%", TextUtil.formatPercent(context.getTemplate().getTotalChance())
            );
            for (String line : chanceLore) {
                currentLore.add(TextUtil.parse(line));
            }
            meta.lore(currentLore);
            displayItem.setItemMeta(meta);
        }
        inventory.setItem(13, displayItem);

        // 減少機率按鈕 (左側紅色：混泥土、混泥土、玻璃片、染料)
        inventory.setItem(9, createButton(Material.RED_CONCRETE, context.getPlugin().getConfigManager().getText("gui.chance.btn-minus-10-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-minus-10-lore", null)));
        inventory.setItem(10, createButton(Material.RED_CONCRETE, context.getPlugin().getConfigManager().getText("gui.chance.btn-minus-1-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-minus-1-lore", null)));
        inventory.setItem(11, createButton(Material.RED_STAINED_GLASS_PANE, context.getPlugin().getConfigManager().getText("gui.chance.btn-minus-010-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-minus-010-lore", null)));
        inventory.setItem(12, createButton(Material.RED_DYE, context.getPlugin().getConfigManager().getText("gui.chance.btn-minus-001-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-minus-001-lore", null)));

        // 增加機率按鈕 (右側綠色：染料、玻璃片、混泥土、混泥土，綠色統一採用與 +10% 相同的 LIME 亮綠)
        inventory.setItem(14, createButton(Material.LIME_DYE, context.getPlugin().getConfigManager().getText("gui.chance.btn-plus-001-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-plus-001-lore", null)));
        inventory.setItem(15, createButton(Material.LIME_STAINED_GLASS_PANE, context.getPlugin().getConfigManager().getText("gui.chance.btn-plus-010-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-plus-010-lore", null)));
        inventory.setItem(16, createButton(Material.LIME_CONCRETE, context.getPlugin().getConfigManager().getText("gui.chance.btn-plus-1-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-plus-1-lore", null)));
        inventory.setItem(17, createButton(Material.LIME_CONCRETE, context.getPlugin().getConfigManager().getText("gui.chance.btn-plus-10-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-plus-10-lore", null)));

        // Slot 18: 返回掉落池
        inventory.setItem(18, createButton(Material.ARROW, context.getPlugin().getConfigManager().getText("gui.common.return-to-pool-name", null), context.getPlugin().getConfigManager().getStringList("gui.common.return-to-pool-lore", null)));

        // Slot 21: 聊天室手動輸入
        inventory.setItem(21, createButton(Material.PAPER, context.getPlugin().getConfigManager().getText("gui.chance.chat-input-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.chat-input-lore", null)));

        // Slot 22: 自動補足至 100%
        double currentTotal = context.getTemplate().getTotalChance();
        double currentItemChance = targetItem.getChance();
        double otherChances = currentTotal - currentItemChance;
        double needed = 100.0 - otherChances;
        if (needed > 0.00001 && needed <= 100.0) {
            inventory.setItem(22, createButton(Material.GOLD_BLOCK, context.getPlugin().getConfigManager().getText("gui.chance.btn-fill-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-fill-lore", null, "%need%", TextUtil.formatPercent(needed))));
        } else {
            inventory.setItem(22, createButton(Material.GRAY_DYE, context.getPlugin().getConfigManager().getText("gui.chance.btn-fill-disabled-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-fill-disabled-lore", null)));
        }

        // Slot 26: 移除此物品
        inventory.setItem(26, createButton(Material.LAVA_BUCKET, context.getPlugin().getConfigManager().getText("gui.chance.btn-delete-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-delete-lore", null)));

        // Slot 3: 全服每日上限
        int sDaily = targetItem.getLimitServerDaily();
        String sDailyName = Lang.t("text.vault-item-chance-gui.render.m1", "s-daily", (sDaily > 0 ? Lang.t("text.vault-item-chance-gui.extra.render.m1", "s-daily", sDaily) : Lang.t("text.vault-item-chance-gui.extra.render.m2")));
        List<String> sDailyLore = List.of(
                Lang.t("text.vault-item-chance-gui.render.m2"),
                Lang.t("text.vault-item-chance-gui.render.m3"),
                Lang.t("text.vault-item-chance-gui.render.m4"),
                Lang.t("text.vault-item-chance-gui.render.m5", "s-daily", (sDaily > 0 ? Lang.t("text.vault-item-chance-gui.extra.render.m3", "s-daily", sDaily) : Lang.t("text.vault-item-chance-gui.extra.render.m4"))),
                Lang.t("text.vault-item-chance-gui.render.m6"),
                Lang.t("text.vault-item-chance-gui.render.m7"),
                Lang.t("text.vault-item-chance-gui.render.m8")
        );
        inventory.setItem(3, createButton(Material.CLOCK, sDailyName, sDailyLore));

        // Slot 4: 全服每月上限
        int sMonthly = targetItem.getLimitServerMonthly();
        String sMonthlyName = Lang.t("text.vault-item-chance-gui.render.m9", "s-monthly", (sMonthly > 0 ? Lang.t("text.vault-item-chance-gui.extra.render.m5", "s-monthly", sMonthly) : Lang.t("text.vault-item-chance-gui.extra.render.m6")));
        List<String> sMonthlyLore = List.of(
                Lang.t("text.vault-item-chance-gui.render.m10"),
                Lang.t("text.vault-item-chance-gui.render.m11"),
                Lang.t("text.vault-item-chance-gui.render.m12"),
                Lang.t("text.vault-item-chance-gui.render.m13", "s-monthly", (sMonthly > 0 ? Lang.t("text.vault-item-chance-gui.extra.render.m7", "s-monthly", sMonthly) : Lang.t("text.vault-item-chance-gui.extra.render.m8"))),
                Lang.t("text.vault-item-chance-gui.render.m14"),
                Lang.t("text.vault-item-chance-gui.render.m15"),
                Lang.t("text.vault-item-chance-gui.render.m16")
        );
        inventory.setItem(4, createButton(Material.COMPASS, sMonthlyName, sMonthlyLore));

        // Slot 5: 個人每日上限 (每人每天)
        int pDaily = targetItem.getLimitPlayerDaily();
        String pDailyName = Lang.t("text.vault-item-chance-gui.render.m17", "p-daily", (pDaily > 0 ? Lang.t("text.vault-item-chance-gui.extra.render.m9", "p-daily", pDaily) : Lang.t("text.vault-item-chance-gui.extra.render.m10")));
        List<String> pDailyLore = List.of(
                Lang.t("text.vault-item-chance-gui.render.m18"),
                Lang.t("text.vault-item-chance-gui.render.m19"),
                Lang.t("text.vault-item-chance-gui.render.m20"),
                Lang.t("text.vault-item-chance-gui.render.m21", "p-daily", (pDaily > 0 ? Lang.t("text.vault-item-chance-gui.extra.render.m11", "p-daily", pDaily) : Lang.t("text.vault-item-chance-gui.extra.render.m12"))),
                Lang.t("text.vault-item-chance-gui.render.m22"),
                Lang.t("text.vault-item-chance-gui.render.m23"),
                Lang.t("text.vault-item-chance-gui.render.m24")
        );
        inventory.setItem(5, createButton(Material.PLAYER_HEAD, pDailyName, pDailyLore));

        // Slot 6: 個人上限 (玩家終身/累積總上限，存於 playerdata/[uuid].yml)
        int pTotal = targetItem.getLimitPlayerTotal();
        String pTotalName = Lang.t("text.vault-item-chance-gui.render.m25", "p-total", (pTotal > 0 ? Lang.t("text.vault-item-chance-gui.extra.render.m13", "p-total", pTotal) : Lang.t("text.vault-item-chance-gui.extra.render.m14")));
        List<String> pTotalLore = List.of(
                Lang.t("text.vault-item-chance-gui.render.m26"),
                Lang.t("text.vault-item-chance-gui.render.m27"),
                Lang.t("text.vault-item-chance-gui.render.m28"),
                Lang.t("text.vault-item-chance-gui.render.m29"),
                Lang.t("text.vault-item-chance-gui.render.m30", "p-total", (pTotal > 0 ? Lang.t("text.vault-item-chance-gui.extra.render.m15", "p-total", pTotal) : Lang.t("text.vault-item-chance-gui.extra.render.m16"))),
                Lang.t("text.vault-item-chance-gui.render.m31"),
                Lang.t("text.vault-item-chance-gui.render.m32"),
                Lang.t("text.vault-item-chance-gui.render.m33")
        );
        inventory.setItem(6, createButton(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, pTotalName, pTotalLore));

        // Slot 24: 全服獲獎通告開關
        boolean bc = targetItem.isBroadcast();
        String bcName = bc ? Lang.t("text.vault-item-chance-gui.render.m34") : Lang.t("text.vault-item-chance-gui.render.m35");
        List<String> bcLore = List.of(
                Lang.t("text.vault-item-chance-gui.render.m36"),
                Lang.t("text.vault-item-chance-gui.render.m37"),
                Lang.t("text.vault-item-chance-gui.render.m38"),
                bc ? Lang.t("text.vault-item-chance-gui.render.m39") : Lang.t("text.vault-item-chance-gui.render.m40"),
                Lang.t("text.vault-item-chance-gui.render.m41"),
                Lang.t("text.vault-item-chance-gui.render.m42")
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
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();

        switch (slot) {
            case 3 -> handleLimitClick(event, targetItem.getLimitServerDaily(), targetItem::setLimitServerDaily, Lang.t("text.vault-item-chance-gui.handle-click.m1"), player);
            case 4 -> handleLimitClick(event, targetItem.getLimitServerMonthly(), targetItem::setLimitServerMonthly, Lang.t("text.vault-item-chance-gui.handle-click.m2"), player);
            case 5 -> handleLimitClick(event, targetItem.getLimitPlayerDaily(), targetItem::setLimitPlayerDaily, Lang.t("text.vault-item-chance-gui.handle-click.m3"), player);
            case 6 -> handleLimitClick(event, targetItem.getLimitPlayerTotal(), targetItem::setLimitPlayerTotal, Lang.t("text.vault-item-chance-gui.handle-click.m4"), player);

            case 9 -> adjustChance(-10.0, player);
            case 10 -> adjustChance(-1.0, player);
            case 11 -> adjustChance(-0.10, player);
            case 12 -> adjustChance(-0.01, player);
            case 14 -> adjustChance(0.01, player);
            case 15 -> adjustChance(0.10, player);
            case 16 -> adjustChance(1.0, player);
            case 17 -> adjustChance(10.0, player);
            case 18 -> {
                // 返回掉落池
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new VaultWizardStep4LootGui(context, 1).open();
                context.setTransitioning(false);
            }
            case 21 -> {
                // 聊天室輸入
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                context.getPlugin().getChatInputManager().requestInput(
                        player,
                        context.getPlugin().getConfigManager().getRawMessage("input-prompt"),
                        input -> {
                            try {
                                double val = Double.parseDouble(input.trim().replace("%", ""));
                                if (val < 0.00001 || val > 100.0) {
                                    context.getPlugin().getConfigManager().send(player, "input-invalid");
                                    context.getPlugin().getConfigManager().playSound(player, "error");
                                } else {
                                    targetItem.setChance(TextUtil.roundChance(val));
                                    context.getPlugin().getConfigManager().send(player, "input-success", "%chance%", TextUtil.formatPercent(targetItem.getChance()));
                                    context.getPlugin().getConfigManager().playSound(player, "success");
                                }
                            } catch (NumberFormatException e) {
                                context.getPlugin().getConfigManager().send(player, "input-invalid");
                                context.getPlugin().getConfigManager().playSound(player, "error");
                            }
                            render();
                            open();
                            context.setTransitioning(false);
                        },
                        () -> {
                            render();
                            open();
                            context.setTransitioning(false);
                        }
                );
            }
            case 22 -> {
                // 自動補足至 100%
                double currentTotal = context.getTemplate().getTotalChance();
                double currentItemChance = targetItem.getChance();
                double otherChances = currentTotal - currentItemChance;
                double needed = 100.0 - otherChances;
                if (needed > 0.00001 && needed <= 100.0) {
                    targetItem.setChance(TextUtil.roundChance(needed));
                    context.getPlugin().getConfigManager().playSound(player, "success");
                    render();
                } else {
                    context.getPlugin().getConfigManager().playSound(player, "error");
                }
            }
            case 24 -> {
                targetItem.setBroadcast(!targetItem.isBroadcast());
                context.getPlugin().getConfigManager().playSound(player, "click");
                render();
            }
            case 26 -> {
                // 移除此掉落物
                context.getTemplate().getItems().remove(targetItem);
                context.getPlugin().getConfigManager().playSound(player, "save");
                context.setTransitioning(true);
                new VaultWizardStep4LootGui(context, 1).open();
                context.setTransitioning(false);
            }
        }
    }

    @Override
    public void handleClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (!context.isTransitioning() && !context.isSavedSuccessfully() && !context.isDraftAbandoned()) {
            context.saveAsDraft();
        }
    }

    private void adjustChance(double delta, Player player) {
        double current = targetItem.getChance();
        double newVal = TextUtil.roundChance(current + delta);
        if (newVal < 0.00001) {
            newVal = 0.00001;
        }
        if (newVal > 100.0) {
            newVal = 100.0;
        }
        if (Math.abs(newVal - current) > 0.000001) {
            targetItem.setChance(newVal);
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else {
            context.getPlugin().getConfigManager().playSound(player, "error");
        }
    }

    private void handleLimitClick(InventoryClickEvent event, int currentVal, java.util.function.Consumer<Integer> setter, String label, Player player) {
        if (event.isRightClick() || event.getClick() == org.bukkit.event.inventory.ClickType.SWAP_OFFHAND) {
            setter.accept(0);
            context.getPlugin().getConfigManager().playSound(player, "click");
            player.sendMessage(TextUtil.parse(Lang.t("text.vault-item-chance-gui.handle-limit-click.m1", "prefix", context.getPlugin().getConfigManager().getPrefix(), "label", label)));
            render();
            return;
        }

        context.getPlugin().getConfigManager().playSound(player, "click");
        context.setTransitioning(true);
        context.getPlugin().getChatInputManager().requestInput(
                player,
                Lang.t("text.vault-item-chance-gui.handle-limit-click.m2", "label", label),
                input -> {
                    try {
                        int parsed = Integer.parseInt(input.trim());
                        if (parsed < 0) {
                            context.getPlugin().getConfigManager().playSound(player, "error");
                            player.sendMessage(TextUtil.parse(Lang.t("text.vault-item-chance-gui.handle-limit-click.m3", "prefix", context.getPlugin().getConfigManager().getPrefix())));
                        } else {
                            setter.accept(parsed);
                            context.getPlugin().getConfigManager().playSound(player, "success");
                            player.sendMessage(TextUtil.parse(Lang.t("text.vault-item-chance-gui.handle-limit-click.m4", "prefix", context.getPlugin().getConfigManager().getPrefix(), "label", label, "parsed", (parsed > 0 ? parsed : Lang.t("text.vault-item-chance-gui.extra.handle-limit-click.m1")))));
                        }
                    } catch (NumberFormatException e) {
                        context.getPlugin().getConfigManager().playSound(player, "error");
                        player.sendMessage(TextUtil.parse(Lang.t("text.vault-item-chance-gui.handle-limit-click.m5", "prefix", context.getPlugin().getConfigManager().getPrefix())));
                    }
                    render();
                    open();
                    context.setTransitioning(false);
                },
                () -> {
                    render();
                    open();
                    context.setTransitioning(false);
                }
        );
    }
}
