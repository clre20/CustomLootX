package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.hook.MythicMobHook;
import clre20.customLootX.model.SpawnerMobEntry;
import clre20.customLootX.model.SpawnerTemplate;
import clre20.customLootX.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 試煉生怪磚 [步驟 3/6] 怪物名單挑選介面 (純挑選生物，完全無機率邏輯)
 */
public class SpawnerWizardStep3MobGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;
    private int page = 0;
    private static final int ITEMS_PER_PAGE = 45;
    private boolean deleteMode = false;

    public SpawnerWizardStep3MobGui(SpawnerWizardContext context, int pageNumber) {
        this.context = context;
        this.page = Math.max(0, pageNumber - 1);
        this.deleteMode = false;
        this.inventory = Bukkit.createInventory(
                this,
                54,
                context.getPlugin().getConfigManager().getComponent("gui.spawner.step3.mob-title", null)
        );
        render();
    }

    public void open() {
        context.getPlayer().openInventory(this.inventory);
    }

    private void render() {
        inventory.clear();

        SpawnerTemplate template = context.getTemplate();
        List<SpawnerMobEntry> mobs = template.getMobPool();
        int startIndex = page * ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + ITEMS_PER_PAGE, mobs.size());

        // 擺放當前頁面的怪物項目 (純展示與移除，不含機率)
        for (int i = startIndex; i < endIndex; i++) {
            SpawnerMobEntry mob = mobs.get(i);
            int slot = i - startIndex;

            ItemStack displayItem = new ItemStack(mob.getIconMaterial());
            ItemMeta meta = displayItem.getItemMeta();
            if (meta != null) {
                String title = (mob.isMythic() ? Lang.t("text.spawner-wizard-step3-mob-gui.render.m1") : Lang.t("text.spawner-wizard-step3-mob-gui.render.m2")) + mob.getDisplayName();
                if (deleteMode) {
                    title = Lang.t("text.spawner-wizard-step3-mob-gui.render.m3", "title", title);
                }
                meta.displayName(TextUtil.parse(title));

                List<Component> lore = new ArrayList<>();
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m4")));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m5", "mob-id", mob.getMobId())));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m6", "mythic", (mob.isMythic() ? Lang.t("text.spawner-wizard-step3-mob-gui.extra.render.m1") : Lang.t("text.spawner-wizard-step3-mob-gui.extra.render.m2")))));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m7")));
                if (deleteMode) {
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m8")));
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m9")));
                } else {
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m10")));
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m11")));
                }
                if (mobs.size() == 1) {
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m12")));
                }
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.render.m13")));
                meta.lore(lore);
                displayItem.setItemMeta(meta);
            }
            inventory.setItem(slot, displayItem);
        }

        // 底部工具列背景 (45 ~ 53)
        String fillerName = context.getPlugin().getConfigManager().getText("gui.common.filler-name", null);
        ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, fillerName, null);
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, filler);
        }

        // Slot 45: 返回步驟二 (波次與數量設定)
        inventory.setItem(45, createButton(
                Material.ARROW,
                Lang.t("text.spawner-wizard-step3-mob-gui.render.m14"),
                List.of(Lang.t("text.spawner-wizard-step3-mob-gui.render.m15"))
        ));

        // Slot 46: 新增原版生物
        inventory.setItem(46, createButton(
                Material.ZOMBIE_SPAWN_EGG,
                Lang.t("text.spawner-wizard-step3-mob-gui.render.m16"),
                List.of(
                        Lang.t("text.spawner-wizard-step3-mob-gui.render.m17"),
                        Lang.t("text.spawner-wizard-step3-mob-gui.render.m18"),
                        Lang.t("text.spawner-wizard-step3-mob-gui.render.m19")
                )
        ));

        // Slot 47: 新增 MythicMob 自訂怪物
        boolean mmEnabled = MythicMobHook.isEnabled();
        if (mmEnabled) {
            inventory.setItem(47, createButton(
                    Material.NETHER_STAR,
                    Lang.t("text.spawner-wizard-step3-mob-gui.render.m20"),
                    List.of(
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m21"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m22"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m23")
                    )
            ));
        } else {
            inventory.setItem(47, createButton(
                    Material.BARRIER,
                    Lang.t("text.spawner-wizard-step3-mob-gui.render.m24"),
                    List.of(
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m25"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m26")
                    )
            ));
        }

        // Slot 48: 刪除模式按鈕 (點擊切換，全流程支援純左鍵操作)
        if (!deleteMode) {
            inventory.setItem(48, createButton(
                    Material.HOPPER,
                    Lang.t("text.spawner-wizard-step3-mob-gui.render.m27"),
                    List.of(
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m28"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m29"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m30"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m31"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m32"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m33")
                    )
            ));
        } else {
            inventory.setItem(48, createButton(
                    Material.REDSTONE_BLOCK,
                    Lang.t("text.spawner-wizard-step3-mob-gui.render.m34"),
                    List.of(
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m35"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m36"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m37"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m38"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m39")
                    )
            ));
        }

        // Slot 50: 籠內 3D 模型旋轉預覽
        ItemStack previewButton;
        List<SpawnerMobEntry> mobList = template.getMobPool();
        if (template.isDisplayCycle()) {
            previewButton = createButton(
                    Material.CLOCK,
                    Lang.t("text.spawner-wizard-step3-mob-gui.render.m40"),
                    List.of(
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m41"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m42"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m43"),
                            Lang.t("text.spawner-wizard-step3-mob-gui.render.m44")
                    )
            );
        } else {
            SpawnerMobEntry currentEntry = null;
            if (template.getDisplayMobId() != null) {
                for (SpawnerMobEntry e : mobList) {
                    if (e.getMobId().equalsIgnoreCase(template.getDisplayMobId())) {
                        currentEntry = e;
                        break;
                    }
                }
            }
            if (currentEntry == null && !mobList.isEmpty()) {
                currentEntry = mobList.get(0);
            }

            if (currentEntry != null) {
                EntityType baseType = currentEntry.getPreviewEntityType();
                String mobName = currentEntry.getDisplayName();
                Material icon = currentEntry.getIconMaterial();

                List<String> lore = new ArrayList<>();
                lore.add(Lang.t("text.spawner-wizard-step3-mob-gui.render.m45"));
                if (currentEntry.isMythic()) {
                    lore.add(Lang.t("text.spawner-wizard-step3-mob-gui.render.m46", "mob-id", currentEntry.getMobId()));
                    lore.add(Lang.t("text.spawner-wizard-step3-mob-gui.render.m47", "base-type", TextUtil.getMobDisplayName(baseType)));
                } else {
                    lore.add(Lang.t("text.spawner-wizard-step3-mob-gui.render.m48", "name", baseType.name()));
                }
                lore.add(Lang.t("text.spawner-wizard-step3-mob-gui.render.m49"));
                lore.add(Lang.t("text.spawner-wizard-step3-mob-gui.render.m50"));
                lore.add(Lang.t("text.spawner-wizard-step3-mob-gui.render.m51"));

                String title = Lang.t("text.spawner-wizard-step3-mob-gui.render.m52", "mob-name", mobName);
                previewButton = createButton(icon != null ? icon : Material.SPAWNER, title, lore);
            } else {
                previewButton = createButton(Material.SPAWNER, Lang.t("text.spawner-wizard-step3-mob-gui.render.m53", "spawned-type", TextUtil.getMobDisplayName(template.getSpawnedType())), List.of(Lang.t("text.spawner-wizard-step3-mob-gui.render.m54")));
            }
        }
        inventory.setItem(50, previewButton);

        // Slot 53: 下一步 (前往步驟四：怪物生成順序編排)
        inventory.setItem(53, createButton(
                Material.LIME_CONCRETE,
                Lang.t("text.spawner-wizard-step3-mob-gui.render.m55"),
                List.of(
                        Lang.t("text.spawner-wizard-step3-mob-gui.render.m56"),
                        Lang.t("text.spawner-wizard-step3-mob-gui.render.m57")
                )
        ));
    }

    private ItemStack createButton(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat != null ? mat : Material.STONE);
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

        // 點擊上方怪物展示區 (0 ~ 44)
        if (slot >= 0 && slot < ITEMS_PER_PAGE) {
            int index = page * ITEMS_PER_PAGE + slot;
            List<SpawnerMobEntry> mobs = context.getTemplate().getMobPool();
            if (index < mobs.size()) {
                if (deleteMode) {
                    // 刪除模式下：左鍵 (或任意點擊) 直接移除！
                    if (mobs.size() > 1) {
                        SpawnerMobEntry removed = mobs.remove(index);
                        player.sendMessage(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.handle-click.m1", "display-name", removed.getDisplayName())));
                        context.getPlugin().getConfigManager().playSound(player, "click");

                        // 若當前顯示模型是被刪除的生物，自動更新
                        SpawnerTemplate template = context.getTemplate();
                        if (!template.isDisplayCycle() && removed.getMobId().equalsIgnoreCase(template.getDisplayMobId())) {
                            template.setDisplayMobId(mobs.get(0).getMobId());
                            template.setSpawnedType(mobs.get(0).getPreviewEntityType());
                        }

                        // 若生成順序中有該怪物，將其改為 RANDOM
                        for (List<String> wave : template.getWaves()) {
                            if (wave != null) {
                                for (int s = 0; s < wave.size(); s++) {
                                    if (wave.get(s).equalsIgnoreCase(removed.getMobId()) || wave.get(s).equalsIgnoreCase("mm:" + removed.getMobId())) {
                                        wave.set(s, "RANDOM");
                                    }
                                }
                            }
                        }

                        render();
                    } else {
                        player.sendMessage(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.handle-click.m2")));
                        context.getPlugin().getConfigManager().playSound(player, "error");
                    }
                } else {
                    // 非刪除模式：右鍵仍支援移除 (快捷鍵)
                    if (event.isRightClick()) {
                        if (mobs.size() > 1) {
                            SpawnerMobEntry removed = mobs.remove(index);
                            player.sendMessage(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.handle-click.m3", "display-name", removed.getDisplayName())));
                            context.getPlugin().getConfigManager().playSound(player, "click");

                            SpawnerTemplate template = context.getTemplate();
                            if (!template.isDisplayCycle() && removed.getMobId().equalsIgnoreCase(template.getDisplayMobId())) {
                                template.setDisplayMobId(mobs.get(0).getMobId());
                                template.setSpawnedType(mobs.get(0).getPreviewEntityType());
                            }

                            for (List<String> wave : template.getWaves()) {
                                if (wave != null) {
                                    for (int s = 0; s < wave.size(); s++) {
                                        if (wave.get(s).equalsIgnoreCase(removed.getMobId()) || wave.get(s).equalsIgnoreCase("mm:" + removed.getMobId())) {
                                            wave.set(s, "RANDOM");
                                        }
                                    }
                                }
                            }

                            render();
                        } else {
                            player.sendMessage(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.handle-click.m4")));
                            context.getPlugin().getConfigManager().playSound(player, "error");
                        }
                    } else {
                        context.getPlugin().getConfigManager().playSound(player, "click");
                        player.sendMessage(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.handle-click.m5")));
                    }
                }
            }
            return;
        }

        // 底部工具列 (45 ~ 53)
        switch (slot) {
            case 45 -> {
                // 返回步驟二 (波次與數量設定)
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerWizardStep2WavesGui(context).open();
                context.setTransitioning(false);
            }
            case 46 -> {
                // 新增原版怪物
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerVanillaMobSelectGui(context, 1).open();
                context.setTransitioning(false);
            }
            case 47 -> {
                // 新增 MythicMob
                if (MythicMobHook.isEnabled()) {
                    context.getPlugin().getConfigManager().playSound(player, "click");
                    context.setTransitioning(true);
                    new SpawnerMythicMobSelectGui(context, 1).open();
                    context.setTransitioning(false);
                } else {
                    player.sendMessage(TextUtil.parse(Lang.t("text.spawner-wizard-step3-mob-gui.handle-click.m6")));
                    context.getPlugin().getConfigManager().playSound(player, "error");
                }
            }
            case 48 -> {
                // 切換刪除模式
                deleteMode = !deleteMode;
                context.getPlugin().getConfigManager().playSound(player, "click");
                render();
            }
            case 50 -> {
                // 切換籠內 3D 預覽模型
                List<SpawnerMobEntry> mobs = context.getTemplate().getMobPool();
                if (!mobs.isEmpty()) {
                    int currentIndex = -1;
                    if (context.getTemplate().isDisplayCycle()) {
                        currentIndex = mobs.size();
                    } else {
                        String currentId = context.getTemplate().getDisplayMobId();
                        if (currentId != null) {
                            for (int i = 0; i < mobs.size(); i++) {
                                if (mobs.get(i).getMobId().equalsIgnoreCase(currentId)) {
                                    currentIndex = i;
                                    break;
                                }
                            }
                        }
                        if (currentIndex == -1) {
                            for (int i = 0; i < mobs.size(); i++) {
                                if (mobs.get(i).getPreviewEntityType() == context.getTemplate().getSpawnedType()) {
                                    currentIndex = i;
                                    break;
                                }
                            }
                        }
                        if (currentIndex == -1) {
                            currentIndex = 0;
                        }
                    }

                    int totalOptions = mobs.size() + 1;
                    int nextIndex = (currentIndex + 1) % totalOptions;

                    if (nextIndex < mobs.size()) {
                        SpawnerMobEntry nextEntry = mobs.get(nextIndex);
                        context.getTemplate().setDisplayCycle(false);
                        context.getTemplate().setDisplayMobId(nextEntry.getMobId());
                        context.getTemplate().setSpawnedType(nextEntry.getPreviewEntityType());
                    } else {
                        context.getTemplate().setDisplayCycle(true);
                        context.getTemplate().setDisplayMobId("CYCLE");
                        context.getTemplate().setSpawnedType(mobs.get(0).getPreviewEntityType());
                    }

                    context.getPlugin().getConfigManager().playSound(player, "click");
                    render();
                }
            }
            case 53 -> {
                // 前往步驟四 (怪物生成順序編排)
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerWizardStep4SequenceGui(context).open();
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
}
