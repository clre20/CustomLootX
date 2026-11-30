package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.model.SpawnerMobEntry;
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
 * 試煉生怪磚生成怪物單個項目機率設定介面
 */
public class SpawnerMobChanceGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;
    private final SpawnerMobEntry targetMob;

    public SpawnerMobChanceGui(SpawnerWizardContext context, SpawnerMobEntry targetMob) {
        this.context = context;
        this.targetMob = targetMob;
        String mobName = targetMob.getDisplayName();
        this.inventory = Bukkit.createInventory(
                this,
                27,
                context.getPlugin().getConfigManager().getComponent("gui.spawner.mob-chance.title", null, "%mob%", mobName)
        );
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

        // Slot 13: 怪物展示與目前機率
        ItemStack displayItem = new ItemStack(targetMob.getIconMaterial());
        ItemMeta meta = displayItem.getItemMeta();
        if (meta != null) {
            String title = (targetMob.isMythic() ? Lang.t("text.spawner-mob-chance-gui.render.m1") : Lang.t("text.spawner-mob-chance-gui.render.m2")) + targetMob.getDisplayName();
            meta.displayName(TextUtil.parse(title));
            List<Component> currentLore = new ArrayList<>();
            List<String> chanceLore = List.of(
                    Lang.t("text.spawner-mob-chance-gui.render.m3"),
                    Lang.t("text.spawner-mob-chance-gui.render.m4", "mob-id", targetMob.getMobId()),
                    Lang.t("text.spawner-mob-chance-gui.render.m5", "mythic", (targetMob.isMythic() ? Lang.t("text.spawner-mob-chance-gui.extra.render.m1") : Lang.t("text.spawner-mob-chance-gui.extra.render.m2"))),
                    Lang.t("text.spawner-mob-chance-gui.render.m6", "chance", TextUtil.formatPercent(targetMob.getChance())),
                    Lang.t("text.spawner-mob-chance-gui.render.m7", "total-mob-chance", TextUtil.formatPercent(context.getTemplate().getTotalMobChance())),
                    Lang.t("text.spawner-mob-chance-gui.render.m8")
            );
            for (String line : chanceLore) {
                currentLore.add(TextUtil.parse(line));
            }
            meta.lore(currentLore);
            displayItem.setItemMeta(meta);
        }
        inventory.setItem(13, displayItem);

        // 減少機率按鈕 (左側紅色)
        inventory.setItem(9, createButton(Material.RED_CONCRETE, context.getPlugin().getConfigManager().getText("gui.chance.btn-minus-10-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-minus-10-lore", null)));
        inventory.setItem(10, createButton(Material.RED_CONCRETE, context.getPlugin().getConfigManager().getText("gui.chance.btn-minus-1-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-minus-1-lore", null)));
        inventory.setItem(11, createButton(Material.RED_STAINED_GLASS_PANE, context.getPlugin().getConfigManager().getText("gui.chance.btn-minus-010-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-minus-010-lore", null)));
        inventory.setItem(12, createButton(Material.RED_DYE, context.getPlugin().getConfigManager().getText("gui.chance.btn-minus-001-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-minus-001-lore", null)));

        // 增加機率按鈕 (右側綠色)
        inventory.setItem(14, createButton(Material.LIME_DYE, context.getPlugin().getConfigManager().getText("gui.chance.btn-plus-001-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-plus-001-lore", null)));
        inventory.setItem(15, createButton(Material.LIME_STAINED_GLASS_PANE, context.getPlugin().getConfigManager().getText("gui.chance.btn-plus-010-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-plus-010-lore", null)));
        inventory.setItem(16, createButton(Material.LIME_CONCRETE, context.getPlugin().getConfigManager().getText("gui.chance.btn-plus-1-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-plus-1-lore", null)));
        inventory.setItem(17, createButton(Material.LIME_CONCRETE, context.getPlugin().getConfigManager().getText("gui.chance.btn-plus-10-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.btn-plus-10-lore", null)));

        // Slot 18: 返回怪物池
        inventory.setItem(18, createButton(Material.ARROW, Lang.t("text.spawner-mob-chance-gui.render.m9"), List.of(Lang.t("text.spawner-mob-chance-gui.render.m10"))));

        // Slot 21: 聊天室輸入
        inventory.setItem(21, createButton(Material.PAPER, context.getPlugin().getConfigManager().getText("gui.chance.chat-input-name", null), context.getPlugin().getConfigManager().getStringList("gui.chance.chat-input-lore", null)));

        // Slot 22: 自動補足至 100%
        double currentTotal = context.getTemplate().getTotalMobChance();
        double currentMobChance = targetMob.getChance();
        double otherChances = currentTotal - currentMobChance;
        double needed = 100.0 - otherChances;
        if (needed > 0.00001 && needed <= 100.0) {
            inventory.setItem(22, createButton(Material.GOLD_BLOCK, Lang.t("text.spawner-mob-chance-gui.render.m11"), List.of(Lang.t("text.spawner-mob-chance-gui.render.m12", "needed", TextUtil.formatPercent(needed)), Lang.t("text.spawner-mob-chance-gui.render.m13"))));
        } else {
            inventory.setItem(22, createButton(Material.GRAY_DYE, Lang.t("text.spawner-mob-chance-gui.render.m14"), List.of(Lang.t("text.spawner-mob-chance-gui.render.m15"))));
        }

        // Slot 26: 移除此怪物
        if (context.getTemplate().getMobPool().size() > 1) {
            inventory.setItem(26, createButton(Material.LAVA_BUCKET, Lang.t("text.spawner-mob-chance-gui.render.m16"), List.of(Lang.t("text.spawner-mob-chance-gui.render.m17"))));
        } else {
            inventory.setItem(26, createButton(Material.BARRIER, Lang.t("text.spawner-mob-chance-gui.render.m18"), List.of(Lang.t("text.spawner-mob-chance-gui.render.m19"))));
        }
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
            case 9 -> adjustChance(-10.0, player);
            case 10 -> adjustChance(-1.0, player);
            case 11 -> adjustChance(-0.10, player);
            case 12 -> adjustChance(-0.01, player);
            case 14 -> adjustChance(0.01, player);
            case 15 -> adjustChance(0.10, player);
            case 16 -> adjustChance(1.0, player);
            case 17 -> adjustChance(10.0, player);
            case 18 -> {
                // 返回隨機池機率
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerWizardStep4RandomChanceGui(context).open();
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
                                    targetMob.setChance(TextUtil.roundChance(val));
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
                // 自動補足
                double currentTotal = context.getTemplate().getTotalMobChance();
                double currentMobChance = targetMob.getChance();
                double otherChances = currentTotal - currentMobChance;
                double needed = 100.0 - otherChances;
                if (needed > 0.00001 && needed <= 100.0) {
                    targetMob.setChance(TextUtil.roundChance(needed));
                    context.getPlugin().getConfigManager().playSound(player, "success");
                    render();
                } else {
                    context.getPlugin().getConfigManager().playSound(player, "error");
                }
            }
            case 26 -> {
                // 刪除此怪物
                if (context.getTemplate().getMobPool().size() > 1) {
                    context.getTemplate().getMobPool().remove(targetMob);
                    context.getPlugin().getConfigManager().playSound(player, "success");
                    context.setTransitioning(true);
                    new SpawnerWizardStep4RandomChanceGui(context).open();
                    context.setTransitioning(false);
                } else {
                    context.getPlugin().getConfigManager().playSound(player, "error");
                }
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
        double current = targetMob.getChance();
        double newVal = TextUtil.roundChance(current + delta);
        if (newVal < 0.00001) {
            newVal = 0.00001;
        }
        if (newVal > 100.0) {
            newVal = 100.0;
        }

        if (Math.abs(newVal - current) > 0.000001) {
            targetMob.setChance(newVal);
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else {
            context.getPlugin().getConfigManager().playSound(player, "error");
        }
    }
}
