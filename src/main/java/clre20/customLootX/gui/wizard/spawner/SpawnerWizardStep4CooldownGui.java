package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.model.SpawnerTemplate;
import clre20.customLootX.model.VaultCooldownMode;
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
 * 試煉生怪磚 [步驟 4/6] 冷卻模式與出貨數量設定介面
 */
public class SpawnerWizardStep4CooldownGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;

    public SpawnerWizardStep4CooldownGui(SpawnerWizardContext context) {
        this.context = context;
        this.inventory = Bukkit.createInventory(this, 27, context.getPlugin().getConfigManager().getComponent(
                "gui.spawner.step4.cooldown-title", null));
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

        SpawnerTemplate template = context.getTemplate();

        // Slot 11: 冷卻模式切換
        VaultCooldownMode mode = template.getCooldownMode();
        String modeBtnTitle = context.getPlugin().getConfigManager().getText("gui.vault.step2.mode-button-name", null);
        String modeDesc;
        if (mode == VaultCooldownMode.PLAYER_COOLDOWN) {
            modeDesc = Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m1");
        } else if (mode == VaultCooldownMode.GLOBAL_COOLDOWN) {
            modeDesc = Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m2");
        } else {
            modeDesc = Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m3");
        }

        List<String> modeLore = context.getPlugin().getConfigManager().getStringList(
                "gui.vault.step2.mode-button-lore", null,
                "%mode%", modeDesc
        );
        inventory.setItem(11, createButton(Material.COMPASS, modeBtnTitle, modeLore));

        // Slot 13: 冷卻時間調整 (終生一次時反灰)
        boolean hasCooldownTime = (mode != VaultCooldownMode.ONCE_PER_PLAYER);
        String timeBtnTitle = context.getPlugin().getConfigManager().getText("gui.vault.step2.time-button-name", null);
        List<String> timeLore;
        if (hasCooldownTime) {
            String formattedTime = TextUtil.formatTimeSeconds(template.getCooldownSeconds());
            timeLore = List.of(
                    Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m4", "formatted-time", formattedTime),
                    Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m5"),
                    Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m6")
            );
            inventory.setItem(13, createButton(Material.CLOCK, timeBtnTitle, timeLore));
        } else {
            timeLore = context.getPlugin().getConfigManager().getStringList(
                    "gui.vault.step2.time-disabled-lore", null);
            inventory.setItem(13, createButton(Material.GRAY_DYE, Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m7"), timeLore));
        }

        // Slot 15: 每次獲勝彈出物品數量
        int rollCount = template.getRollCount();
        String rollBtnTitle = context.getPlugin().getConfigManager().getText("gui.vault.step2.rolls-button-name", null, "%rolls%", String.valueOf(rollCount));
        List<String> rollLore = context.getPlugin().getConfigManager().getStringList(
                "gui.vault.step2.rolls-button-lore", null,
                "%rolls%", String.valueOf(rollCount)
        );
        inventory.setItem(15, createButton(Material.GOLD_INGOT, rollBtnTitle, rollLore));

        // Slot 21: 撤銷規則切換 (直接進冷卻 / 擊殺 N 隻以內可撤銷)
        int grace = template.getAbandonGraceKills();
        String ruleDesc = grace < 0
                ? Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m13")
                : Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m14", "count", grace);
        List<String> ruleLore = List.of(
                ruleDesc,
                Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m5"),
                Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m15"),
                Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m16"),
                Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m17"),
                Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m5"),
                Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m18")
        );
        inventory.setItem(21, createButton(grace < 0 ? Material.IRON_DOOR : Material.OAK_DOOR,
                Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m12"), ruleLore));

        // Slot 23: 免冷卻擊殺上限 (直接進冷卻時反灰)
        if (grace >= 0) {
            inventory.setItem(23, createButton(Material.SHIELD,
                    Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m19", "count", grace),
                    List.of(
                            Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m20"),
                            Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m5"),
                            Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m21")
                    )));
        } else {
            inventory.setItem(23, createButton(Material.GRAY_DYE,
                    Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m22"),
                    List.of(Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m23"))));
        }

        // Slot 18: 上一步
        boolean hasRandom = template.hasRandomInSequence();
        String backName = hasRandom ? Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m8") : Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m9");
        List<String> backLore = List.of(hasRandom ? Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m10") : Lang.t("text.spawner-wizard-step4-cooldown-gui.render.m11"));
        inventory.setItem(18, createButton(Material.ARROW, backName, backLore));

        // Slot 26: 下一步 (前往步驟五：獲勝獎勵掉落池)
        String nextName = context.getPlugin().getConfigManager().getText("gui.spawner.step4.next-name", null);
        List<String> nextLore = context.getPlugin().getConfigManager().getStringList(
                "gui.spawner.step4.next-lore", null);
        inventory.setItem(26, createButton(Material.LIME_CONCRETE, nextName, nextLore));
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

        if (slot == 11) {
            // 循環切換冷卻模式
            VaultCooldownMode next = context.getTemplate().getCooldownMode().next();
            context.getTemplate().setCooldownMode(next);
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else if (slot == 13) {
            // 點擊調整冷卻時間
            if (context.getTemplate().getCooldownMode() != VaultCooldownMode.ONCE_PER_PLAYER) {
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerTimeAdjustGui(context).open();
                context.setTransitioning(false);
            } else {
                context.getPlugin().getConfigManager().playSound(player, "error");
            }
        } else if (slot == 15) {
            // 點擊調整每次出貨數量
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerCountAdjustGui(context, SpawnerCountAdjustGui.TargetSetting.ROLL_COUNT).open();
            context.setTransitioning(false);
        } else if (slot == 21) {
            // 切換撤銷規則：直接進冷卻 <-> 擊殺 N 隻以內可撤銷 (預設 N = 0)
            SpawnerTemplate template = context.getTemplate();
            template.setAbandonGraceKills(template.getAbandonGraceKills() < 0 ? 0 : -1);
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else if (slot == 23) {
            // 調整免冷卻擊殺上限 (僅在可撤銷規則下)
            if (context.getTemplate().getAbandonGraceKills() >= 0) {
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerCountAdjustGui(context, SpawnerCountAdjustGui.TargetSetting.ABANDON_GRACE_KILLS).open();
                context.setTransitioning(false);
            } else {
                context.getPlugin().getConfigManager().playSound(player, "error");
            }
        } else if (slot == 18) {
            // 上一步 (智慧返回：若有隨機格返回隨機池機率，否則返回順序看板)
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            if (context.getTemplate().hasRandomInSequence()) {
                new SpawnerWizardStep4RandomChanceGui(context).open();
            } else {
                new SpawnerWizardStep4SequenceGui(context).open();
            }
            context.setTransitioning(false);
        } else if (slot == 26) {
            // 下一步 (步驟五：獲勝獎勵掉落池)
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep5LootGui(context, 1).open();
            context.setTransitioning(false);
        }
    }

    @Override
    public void handleClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (!context.isTransitioning() && !context.isSavedSuccessfully() && !context.isDraftAbandoned()) {
            context.saveAsDraft();
        }
    }
}
