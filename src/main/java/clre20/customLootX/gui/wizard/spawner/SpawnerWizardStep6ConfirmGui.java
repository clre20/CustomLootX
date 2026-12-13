package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.model.LootItem;
import clre20.customLootX.model.SpawnerTemplate;
import clre20.customLootX.model.VaultCooldownMode;
import clre20.customLootX.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 試煉生怪磚 [步驟 6/6] 設定確認與儲存介面
 */
public class SpawnerWizardStep6ConfirmGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;

    public SpawnerWizardStep6ConfirmGui(SpawnerWizardContext context) {
        this.context = context;
        this.inventory = Bukkit.createInventory(this, 36, context.getPlugin().getConfigManager().getComponent("gui.spawner.step6.title", null));
        render();
    }

    public void open() {
        context.getPlayer().openInventory(this.inventory);
    }

    private void render() {
        String fillerName = context.getPlugin().getConfigManager().getText("gui.common.filler-name", null);
        ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, fillerName, null);
        for (int i = 0; i < 36; i++) {
            inventory.setItem(i, filler);
        }

        SpawnerTemplate template = context.getTemplate();

        // 第一排 (步驟一): 種類與名稱
        String typeDesc = template.isOminous() ? Lang.t("text.spawner-wizard-step6-confirm-gui.render.m1") : Lang.t("text.spawner-wizard-step6-confirm-gui.render.m2");
        String step1TypeName = Lang.t("text.spawner-wizard-step6-confirm-gui.render.m3", "type-desc", typeDesc);
        List<String> step1TypeLore = List.of(
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m4", "type-desc", typeDesc),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m5"),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m6")
        );
        inventory.setItem(3, createButton(Material.TRIAL_SPAWNER, step1TypeName, step1TypeLore));

        String step1NameName = Lang.t("text.spawner-wizard-step6-confirm-gui.render.m7", "template", template.getName());
        List<String> step1NameLore = List.of(
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m8", "template", clre20.customLootX.util.TemplateFolders.join(template.getFolder(), template.getName())),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m9", "display-name", template.getDisplayName()),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m10"),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m11")
        );
        inventory.setItem(5, createButton(Material.NAME_TAG, step1NameName, step1NameLore));

        // 第二排: 順序、波次、冷卻
        List<clre20.customLootX.model.SpawnerMobEntry> mobs = template.getMobPool();
        int total = template.getTotalMobs();
        List<List<String>> waves = template.getWaves();
        boolean hasRandom = template.hasRandomInSequence();
        String step4MobName = Lang.t("text.spawner-wizard-step6-confirm-gui.render.m12", "waves", waves.size(), "total", total);
        List<String> step4MobLore = new ArrayList<>();

        step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m13"));
        int previewWaves = Math.min(waves.size(), 3);
        for (int w = 0; w < previewWaves; w++) {
            List<String> wave = waves.get(w);
            int waveSize = (wave != null) ? wave.size() : 0;
            step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m14", "w", (w + 1), "wave-size", waveSize));
            int mobPreview = Math.min(waveSize, 3);
            for (int m = 0; m < mobPreview; m++) {
                String k = wave.get(m);
                if (k == null || "RANDOM".equalsIgnoreCase(k.trim())) {
                    step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m15", "m", (m + 1)));
                } else {
                    String dName = k;
                    for (clre20.customLootX.model.SpawnerMobEntry e : mobs) {
                        if (e.getMobId().equalsIgnoreCase(k) || ("mm:" + e.getMobId()).equalsIgnoreCase(k)) {
                            dName = e.getDisplayName();
                            break;
                        }
                    }
                    step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m16", "m", (m + 1), "d-name", dName));
                }
            }
            if (waveSize > 3) {
                step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m17", "wave-size", (waveSize - 3)));
            }
        }
        if (waves.size() > 3) {
            step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m18", "waves", (waves.size() - 3)));
        }
        if (!hasRandom) {
            step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m19"));
        } else {
            step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m20"));
        }
        step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m21"));
        step4MobLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m22"));
        inventory.setItem(11, createButton(Material.SPAWNER, step4MobName, step4MobLore));

        String step2WaveName = Lang.t("text.spawner-wizard-step6-confirm-gui.render.m23");
        List<String> step2WaveLore = List.of(
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m24", "spawn-delay-seconds", template.getSpawnDelaySeconds()),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m25", "wait-wave-cleared", (template.isWaitWaveCleared() ? Lang.t("text.spawner-wizard-step6-confirm-gui.extra.render.m1") : Lang.t("text.spawner-wizard-step6-confirm-gui.extra.render.m2"))),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m26", "player-range", template.getPlayerRange()),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m27", "show-action-bar", (template.isShowActionBar() ? Lang.t("text.spawner-wizard-step6-confirm-gui.extra.render.m3") : Lang.t("text.spawner-wizard-step6-confirm-gui.extra.render.m4"))),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m28", "victory-sound", (template.isVictorySoundEnabled() ? (Lang.t("text.spawner-wizard-step6-confirm-gui.extra.render.m5", "victory-sound", template.getVictorySound())) : Lang.t("text.spawner-wizard-step6-confirm-gui.extra.render.m6"))),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m29"),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m30")
        );
        inventory.setItem(13, createButton(Material.CLOCK, step2WaveName, step2WaveLore));

        String modeDesc = template.getCooldownMode().getDisplay();
        String timeDesc = (template.getCooldownMode() == VaultCooldownMode.ONCE_PER_PLAYER)
                ? Lang.t("text.spawner-wizard-step6-confirm-gui.render.m31")
                : (Lang.t("text.spawner-wizard-step6-confirm-gui.render.m32", "cooldown-seconds", TextUtil.formatTimeSeconds(template.getCooldownSeconds())));
        String step4CooldownName = Lang.t("text.spawner-wizard-step6-confirm-gui.render.m33");
        List<String> step4CooldownLore = List.of(
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m34", "mode-desc", modeDesc),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m35", "time-desc", timeDesc),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m36", "roll-count", template.getRollCount()),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m59", "abandon-rule", template.getAbandonGraceKills() < 0
                        ? Lang.t("text.spawner-wizard-step6-confirm-gui.extra.render.m7")
                        : Lang.t("text.spawner-wizard-step6-confirm-gui.extra.render.m8", "count", template.getAbandonGraceKills())),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m37"),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m38")
        );
        inventory.setItem(15, createButton(Material.GOLD_INGOT, step4CooldownName, step4CooldownLore));

        // 第三排 (步驟五): 掉落物展示 (Slot 19 ~ 25)
        List<LootItem> items = template.getRewards();
        if (items.isEmpty()) {
            inventory.setItem(22, createButton(Material.BARRIER, Lang.t("text.spawner-wizard-step6-confirm-gui.render.m39"), List.of(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m40"))));
        } else {
            int displayCount = Math.min(items.size(), 7);
            boolean hasMore = items.size() > 7;
            int limit = hasMore ? 6 : displayCount;

            String airName = context.getPlugin().getConfigManager().getText("gui.step4.step3-air-name", null);

            for (int i = 0; i < limit; i++) {
                LootItem li = items.get(i);
                ItemStack it;
                String chanceStr = TextUtil.formatPercent(li.getChance());

                if (li.isAir() || li.getItem() == null) {
                    List<String> airLore = List.of(
                            Lang.t("text.spawner-wizard-step6-confirm-gui.render.m41"),
                            Lang.t("text.spawner-wizard-step6-confirm-gui.render.m42", "chance-str", chanceStr),
                            Lang.t("text.spawner-wizard-step6-confirm-gui.render.m43")
                    );
                    it = createButton(Material.BARRIER, airName, airLore);
                } else {
                    it = li.getItem().clone();
                    ItemMeta meta = it.getItemMeta();
                    if (meta != null) {
                        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
                        lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m44")));
                        lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m45", "chance-str", chanceStr)));
                        lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m46")));
                        meta.lore(lore);
                        it.setItemMeta(meta);
                    }
                }
                inventory.setItem(19 + i, it);
            }

            if (hasMore) {
                int moreCount = items.size() - 6;
                List<String> moreLore = List.of(
                        Lang.t("text.spawner-wizard-step6-confirm-gui.render.m47", "items", items.size()),
                        Lang.t("text.spawner-wizard-step6-confirm-gui.render.m48"),
                        Lang.t("text.spawner-wizard-step6-confirm-gui.render.m49")
                );
                inventory.setItem(25, createButton(Material.CHEST, Lang.t("text.spawner-wizard-step6-confirm-gui.render.m50", "more-count", moreCount), moreLore));
            }
        }

        // 第四排: 返回 (Slot 27)、放棄草稿 (Slot 31) 與 確認送出 (Slot 35)
        String backName = context.getPlugin().getConfigManager().getText("gui.common.back-to-step-name", null);
        List<String> backLore = context.getPlugin().getConfigManager().getStringList("gui.common.back-to-step-lore", null);
        inventory.setItem(27, createButton(Material.ARROW, backName, backLore));

        // Slot 31 (中間底部): 放棄變更/清除草稿
        String abandonName = Lang.t("text.spawner-wizard-step6-confirm-gui.render.m51");
        List<String> abandonLore = List.of(
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m52"),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m53"),
                Lang.t("text.spawner-wizard-step6-confirm-gui.render.m54")
        );
        inventory.setItem(31, createButton(Material.BARRIER, abandonName, abandonLore));

        boolean isRewardsValid = template.isTotalChanceValid();
        boolean isMobsValid = template.isTotalMobChanceValid();
        boolean isValid = isRewardsValid && isMobsValid;

        if (isValid) {
            String confirmName = context.getPlugin().getConfigManager().getText("gui.spawner.step6.confirm-name", null);
            List<String> confirmLore = context.getPlugin().getConfigManager().getStringList(
                    "gui.spawner.step6.confirm-lore", null);
            inventory.setItem(35, createButton(Material.EMERALD_BLOCK, confirmName, confirmLore));
        } else {
            String notReadyName = Lang.t("text.spawner-wizard-step6-confirm-gui.render.m55");
            List<String> notReadyLore = new ArrayList<>();
            if (!isMobsValid) {
                notReadyLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m56", "total-mob-chance", String.format("%.2f%%", template.getTotalMobChance())));
            }
            if (!isRewardsValid) {
                notReadyLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m57", "total-chance", String.format("%.2f%%", template.getTotalChance())));
            }
            notReadyLore.add(Lang.t("text.spawner-wizard-step6-confirm-gui.render.m58"));
            inventory.setItem(35, createButton(Material.REDSTONE_BLOCK, notReadyName, notReadyLore));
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

        if (slot == 3 || slot == 5) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep1Gui(context).open();
            context.setTransitioning(false);
        } else if (slot == 11) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep4SequenceGui(context).open();
            context.setTransitioning(false);
        } else if (slot == 13) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep2WavesGui(context).open();
            context.setTransitioning(false);
        } else if (slot == 15) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep4CooldownGui(context).open();
            context.setTransitioning(false);
        } else if ((slot >= 19 && slot <= 25) || slot == 27) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep5LootGui(context, 1).open();
            context.setTransitioning(false);
        } else if (slot == 31) {
            // 放棄變更
            context.setDraftAbandoned(true);
            if (context.isEditingExisting()) {
                context.getPlugin().getConfigManager().send(player, "save-cancelled");
                context.getPlugin().getConfigManager().playSound(player, "click");
                player.closeInventory();
                return;
            }
            if (context.getDraftId() != null) {
                context.getPlugin().getDraftManager().deleteDraft(clre20.customLootX.model.DraftType.SPAWNER, context.getDraftId());
            }
            if (context.getOriginalName() != null) {
                context.getPlugin().getDraftManager().deleteDraftByOriginalName(clre20.customLootX.model.DraftType.SPAWNER, context.getOriginalName());
            }
            ItemStack held = context.getItemInHand();
            if (held == null || held.getType().isAir()) {
                held = player.getInventory().getItemInMainHand();
            }
            if (context.getPlugin().getItemManager().isCustomSpawnerItem(held)) {
                context.getPlugin().getItemManager().removeDraft(held);
                String origName = context.getOriginalName();
                if (origName != null && context.getPlugin().getSpawnerTemplateManager().getTemplate(origName) != null) {
                    SpawnerTemplate origT = context.getPlugin().getSpawnerTemplateManager().getTemplate(origName);
                    ItemStack configured = context.getPlugin().getItemManager().createTemplateSpawnerItem(origT, held.getAmount());
                    player.getInventory().setItemInMainHand(configured);
                } else {
                    ItemStack blank = context.getPlugin().getItemManager().createBlankSpawnerItem(context.getTemplate().isOminous());
                    player.getInventory().setItemInMainHand(blank);
                }
            }
            context.getPlugin().getConfigManager().send(player, "save-cancelled");
            context.getPlugin().getConfigManager().playSound(player, "click");
            player.closeInventory();
        } else if (slot == 35) {
            // 確認送出與儲存
            SpawnerTemplate template = context.getTemplate();
            if (!template.isTotalMobChanceValid()) {
                double total = template.getTotalMobChance();
                context.getPlugin().getConfigManager().send(player, "chance-not-100",
                        "%total%", String.format("%.2f%%", total),
                        "%diff%", String.format("%.2f%%", Math.abs(100.0 - total)));
                context.getPlugin().getConfigManager().playSound(player, "error");
                return;
            }
            if (!template.isTotalChanceValid()) {
                double total = template.getTotalChance();
                context.getPlugin().getConfigManager().send(player, "sum-not-100",
                        "%total%", String.format("%.2f%%", total),
                        "%diff%", String.format("%.2f%%", Math.abs(100.0 - total)));
                context.getPlugin().getConfigManager().playSound(player, "error");
                return;
            }

            boolean saved = context.getPlugin().getSpawnerTemplateManager().saveTemplate(template);
            // 改名時刪除舊配置 (3.9.1 以前改名後舊檔會留著，變成兩份配置) 並記錄舊名對照
            String renamedFrom = context.getOriginalName();
            if (saved && renamedFrom != null && !renamedFrom.equalsIgnoreCase(template.getName())) {
                context.getPlugin().getSpawnerTemplateManager().deleteTemplate(renamedFrom);
                clre20.customLootX.util.RenameAliases.record("spawner", renamedFrom, template.getName());
            }
            if (saved) {
                context.setSavedSuccessfully(true);
                // 刪除草稿檔案
                if (context.getDraftId() != null) {
                    context.getPlugin().getDraftManager().deleteDraft(clre20.customLootX.model.DraftType.SPAWNER, context.getDraftId());
                }
                context.getPlugin().getDraftManager().deleteDraftByOriginalName(clre20.customLootX.model.DraftType.SPAWNER, template.getName());
                if (context.getOriginalName() != null) {
                    context.getPlugin().getDraftManager().deleteDraftByOriginalName(clre20.customLootX.model.DraftType.SPAWNER, context.getOriginalName());
                }
                // 更新玩家手持物品並移除草稿標籤
                ItemStack held = player.getInventory().getItemInMainHand();
                context.getPlugin().getItemManager().removeDraft(held);
                if (context.getPlugin().getItemManager().isCustomSpawnerItem(held)) {
                    int amount = held.getAmount();
                    ItemStack configured = context.getPlugin().getItemManager().createTemplateSpawnerItem(template, amount);
                    player.getInventory().setItemInMainHand(configured);
                } else {
                    ItemStack configured = context.getPlugin().getItemManager().createTemplateSpawnerItem(template, 1);
                    player.getInventory().addItem(configured);
                }

                // 同步線上玩家與世界上已放置的同名方塊
                context.getPlugin().getItemManager().updateAllOnlinePlayersSpawnerItems(template);
                context.getPlugin().getSpawnerTemplateManager().updatePlacedSpawnerBlocks(template);

                context.getPlugin().getConfigManager().send(player, "spawner-save-success", "%name%", template.getName());
                context.getPlugin().getConfigManager().playSound(player, "save");

                player.spawnParticle(Particle.FIREWORK, player.getLocation().add(0, 1.5, 0), 30, 0.5, 0.5, 0.5, 0.1);

                player.closeInventory();
            } else {
                context.getPlugin().getConfigManager().send(player, "template-save-failed");
                context.getPlugin().getConfigManager().playSound(player, "error");
            }
        }
    }

    @Override
    public void handleClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (!context.isTransitioning() && !context.isSavedSuccessfully() && !context.isDraftAbandoned()) {
            context.saveAsDraft();
        }
    }
}
