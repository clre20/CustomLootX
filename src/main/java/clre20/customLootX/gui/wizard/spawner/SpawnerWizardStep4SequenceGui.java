package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.model.SpawnerMobEntry;
import clre20.customLootX.model.SpawnerTemplate;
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
 * 試煉生怪磚 [步驟 4/6] 怪物生成順序編排介面 (橫向 2D 波次滾動看板，支援各輪自訂數量)
 */
public class SpawnerWizardStep4SequenceGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;
    private int scrollRow = 0; // 縱向輪數滾動偏移 (0 = 第 1 輪)
    private int scrollCol = 0; // 橫向隻數滾動偏移 (0 = 第 1 隻)
    private boolean deleteMode = false; // 快速刪除模式 (全流程純左鍵操作)

    private static final int VISIBLE_ROWS = 4; // 上方展示 4 輪
    private static final int VISIBLE_COLS = 7; // 每輪橫向展示 7 隻 (Col 1 ~ 7)

    public SpawnerWizardStep4SequenceGui(SpawnerWizardContext context) {
        this(context, 0, 0, false);
    }

    public SpawnerWizardStep4SequenceGui(SpawnerWizardContext context, int scrollRow, int scrollCol) {
        this(context, scrollRow, scrollCol, false);
    }

    public SpawnerWizardStep4SequenceGui(SpawnerWizardContext context, int scrollRow, int scrollCol, boolean deleteMode) {
        this.context = context;
        this.scrollRow = Math.max(0, scrollRow);
        this.scrollCol = Math.max(0, scrollCol);
        this.deleteMode = deleteMode;
        this.inventory = Bukkit.createInventory(
                this,
                54,
                context.getPlugin().getConfigManager().getComponent(
                        "gui.spawner.step4.sequence-title", null)
        );
        render();
    }

    public void open() {
        context.getPlayer().openInventory(this.inventory);
    }

    private void render() {
        inventory.clear();
        SpawnerTemplate template = context.getTemplate();
        List<List<String>> waves = template.getWaves();
        int totalWaves = waves.size();
        int totalMobs = template.getTotalMobs();

        int maxWaveLength = 0;
        for (List<String> w : waves) {
            if (w != null && w.size() > maxWaveLength) {
                maxWaveLength = w.size();
            }
        }

        // 確保滾動偏移在有效範圍內 (+1 預留加號欄位)
        int maxScrollRow = Math.max(0, (totalWaves + 1) - VISIBLE_ROWS);
        int maxScrollCol = Math.max(0, (maxWaveLength + 1) - VISIBLE_COLS);
        if (scrollRow > maxScrollRow) scrollRow = maxScrollRow;
        if (scrollCol > maxScrollCol) scrollCol = maxScrollCol;

        // 1. 渲染前 4 行 (Row 0 ~ 3)：波次矩陣
        for (int r = 0; r < VISIBLE_ROWS; r++) {
            int waveIndex = scrollRow + r; // 當前輪次 (0-indexed)

            // Col 0: 該輪標籤 或 新增該輪按鈕
            int labelSlot = r * 9;
            if (waveIndex < totalWaves) {
                List<String> wave = waves.get(waveIndex);
                int countInWave = (wave != null) ? wave.size() : 0;
                List<String> labelLore = new ArrayList<>();
                labelLore.add(Lang.t("text.spawner-wizard-step4-sequence-gui.render.m1", "count-in-wave", countInWave));
                labelLore.add(Lang.t("text.spawner-wizard-step4-sequence-gui.render.m2"));
                labelLore.add(Lang.t("text.spawner-wizard-step4-sequence-gui.render.m3"));
                if (deleteMode) {
                    labelLore.add(Lang.t("text.spawner-wizard-step4-sequence-gui.render.m4"));
                    labelLore.add(Lang.t("text.spawner-wizard-step4-sequence-gui.render.m5"));
                } else {
                    labelLore.add(Lang.t("text.spawner-wizard-step4-sequence-gui.render.m6"));
                    if (totalWaves > 1) {
                        labelLore.add(Lang.t("text.spawner-wizard-step4-sequence-gui.render.m7"));
                    }
                }

                ItemStack labelItem = createButton(
                        Material.COMPASS,
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m8", "wave-index", (waveIndex + 1)),
                        labelLore
                );
                inventory.setItem(labelSlot, labelItem);
            } else if (waveIndex == totalWaves) {
                // 接在最後一輪下方的【➕ 新增下一輪】按鈕
                inventory.setItem(labelSlot, createButton(
                        Material.LIME_STAINED_GLASS_PANE,
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m9", "wave-index", (waveIndex + 1)),
                        List.of(
                                Lang.t("text.spawner-wizard-step4-sequence-gui.render.m10"),
                                Lang.t("text.spawner-wizard-step4-sequence-gui.render.m11")
                        )
                ));
            } else {
                inventory.setItem(labelSlot, createButton(Material.GRAY_STAINED_GLASS_PANE, " ", null));
            }

            // Col 1 ~ 7: 該輪的各個怪物格子 或 末尾 ➕ 增加格子按鈕
            for (int c = 1; c <= VISIBLE_COLS; c++) {
                int mobPosInWave = scrollCol + (c - 1); // 該輪第幾隻 (0-indexed)
                int cellSlot = r * 9 + c;

                if (waveIndex < totalWaves) {
                    List<String> wave = waves.get(waveIndex);
                    int waveSize = (wave != null) ? wave.size() : 0;

                    if (mobPosInWave < waveSize) {
                        // 有效怪物格子
                        String mobKey = wave.get(mobPosInWave);
                        ItemStack cellItem = createMobCellItem(template, mobKey, waveIndex, mobPosInWave);
                        inventory.setItem(cellSlot, cellItem);
                    } else if (mobPosInWave == waveSize) {
                        // 末尾 ➕ 增加格子按鈕
                        ItemStack addCellBtn = createButton(
                                Material.LIME_STAINED_GLASS_PANE,
                                Lang.t("text.spawner-wizard-step4-sequence-gui.render.m12", "wave-index", (waveIndex + 1)),
                                List.of(
                                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m13", "wave-index", (waveIndex + 1)),
                                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m14", "wave-size", waveSize),
                                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m15"),
                                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m16")
                                )
                        );
                        inventory.setItem(cellSlot, addCellBtn);
                    } else {
                        // 空白填充
                        inventory.setItem(cellSlot, createButton(Material.GRAY_STAINED_GLASS_PANE, " ", null));
                    }
                } else {
                    inventory.setItem(cellSlot, createButton(Material.GRAY_STAINED_GLASS_PANE, " ", null));
                }
            }

            // Col 8: 最右直行 (Row 0: ⬆ 向上平移, Row 3: ⬇ 向下平移)
            int col8Slot = r * 9 + 8;
            if (r == 0) {
                if (scrollRow > 0) {
                    inventory.setItem(col8Slot, createButton(
                            Material.ARROW,
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m17"),
                            List.of(
                                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m18"),
                                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m19", "scroll-row", (scrollRow + 1)),
                                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m20")
                            )
                    ));
                } else {
                    inventory.setItem(col8Slot, createButton(Material.GRAY_STAINED_GLASS_PANE, Lang.t("text.spawner-wizard-step4-sequence-gui.render.m21"), null));
                }
            } else if (r == 3) {
                if (scrollRow < maxScrollRow) {
                    inventory.setItem(col8Slot, createButton(
                            Material.ARROW,
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m22"),
                            List.of(
                                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m23"),
                                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m24", "v-i-s-i-b-l-e_-r-o-w-s", (scrollRow + VISIBLE_ROWS), "total-waves", totalWaves),
                                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m25")
                            )
                    ));
                } else {
                    inventory.setItem(col8Slot, createButton(Material.GRAY_STAINED_GLASS_PANE, Lang.t("text.spawner-wizard-step4-sequence-gui.render.m26"), null));
                }
            } else {
                inventory.setItem(col8Slot, createButton(Material.GRAY_STAINED_GLASS_PANE, " ", null));
            }
        }

        // 2. 渲染 Row 4 (Slot 36 ~ 44)：橫向平移控制排
        for (int i = 36; i < 45; i++) {
            inventory.setItem(i, createButton(Material.GRAY_STAINED_GLASS_PANE, " ", null));
        }

        // Slot 37: ◀ 向左平移 1 隻
        if (scrollCol > 0) {
            inventory.setItem(37, createButton(
                    Material.ARROW,
                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m27"),
                    List.of(
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m28"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m29", "scroll-col", (scrollCol + 1)),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m30")
                    )
            ));
        } else {
            inventory.setItem(37, createButton(Material.GRAY_STAINED_GLASS_PANE, Lang.t("text.spawner-wizard-step4-sequence-gui.render.m31"), null));
        }

        // Slot 40: 視野狀態
        int startWaveDisplay = Math.min(totalWaves, scrollRow + 1);
        int endWaveDisplay = Math.min(totalWaves, scrollRow + VISIBLE_ROWS);
        int startColDisplay = scrollCol + 1;
        int endColDisplay = scrollCol + VISIBLE_COLS;
        inventory.setItem(40, createButton(
                Material.MAP,
                Lang.t("text.spawner-wizard-step4-sequence-gui.render.m32"),
                List.of(
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m33", "start-wave-display", startWaveDisplay, "end-wave-display", endWaveDisplay, "total-waves", totalWaves),
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m34", "start-col-display", startColDisplay, "end-col-display", endColDisplay),
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m35", "total-mobs", totalMobs)
                )
        ));

        // Slot 43: ▶ 向右平移 1 隻
        if (scrollCol < maxScrollCol) {
            inventory.setItem(43, createButton(
                    Material.ARROW,
                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m36"),
                    List.of(
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m37"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m38", "end-col-display", endColDisplay),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m39")
                    )
            ));
        } else {
            inventory.setItem(43, createButton(Material.GRAY_STAINED_GLASS_PANE, Lang.t("text.spawner-wizard-step4-sequence-gui.render.m40"), null));
        }

        // 3. 渲染 Row 5 (Slot 45 ~ 53)：工具列
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, createButton(Material.GRAY_STAINED_GLASS_PANE, " ", null));
        }

        // Slot 45: ⬅ 上一步 (返回步驟三：怪物名單挑選)
        inventory.setItem(45, createButton(
                Material.ARROW,
                Lang.t("text.spawner-wizard-step4-sequence-gui.render.m41"),
                List.of(Lang.t("text.spawner-wizard-step4-sequence-gui.render.m42"))
        ));

        // Slot 47: ➕ 新增下一輪波次
        inventory.setItem(47, createButton(
                Material.EMERALD,
                Lang.t("text.spawner-wizard-step4-sequence-gui.render.m43"),
                List.of(
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m44", "total-waves", (totalWaves + 1)),
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m45"),
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m46")
                )
        ));

        // Slot 49: 🎲 一鍵全部隨機
        inventory.setItem(49, createButton(
                Material.FIREWORK_STAR,
                Lang.t("text.spawner-wizard-step4-sequence-gui.render.m47"),
                List.of(
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m48"),
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m49"),
                        Lang.t("text.spawner-wizard-step4-sequence-gui.render.m50")
                )
        ));

        // Slot 51: 快速刪除模式按鈕 (點擊切換，全流程支援純左鍵操作)
        if (!deleteMode) {
            inventory.setItem(51, createButton(
                    Material.HOPPER,
                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m51"),
                    List.of(
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m52"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m53"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m54"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m55"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m56"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m57"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m58")
                    )
            ));
        } else {
            inventory.setItem(51, createButton(
                    Material.REDSTONE_BLOCK,
                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m59"),
                    List.of(
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m60"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m61"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m62"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m63"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m64"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m65")
                    )
            ));
        }

        // Slot 53: ✔ 完成編排 (下一步，若有未指定的紅色格子則鎖定)
        if (template.hasUnsetInWaves()) {
            inventory.setItem(53, createButton(
                    Material.RED_CONCRETE,
                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m66"),
                    List.of(
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m67"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m68"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m69"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m70"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m71"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m72")
                    )
            ));
        } else {
            inventory.setItem(53, createButton(
                    Material.LIME_CONCRETE,
                    Lang.t("text.spawner-wizard-step4-sequence-gui.render.m73"),
                    List.of(
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m74"),
                            Lang.t("text.spawner-wizard-step4-sequence-gui.render.m75")
                    )
            ));
        }
    }

    private ItemStack createMobCellItem(SpawnerTemplate template, String mobKey, int waveIndex, int mobPosInWave) {
        int waveNum = waveIndex + 1;
        int posNum = mobPosInWave + 1;

        // 若尚未設定或為空，使用紅色玻璃片佔位
        if (mobKey == null || mobKey.trim().isEmpty() || "UNSET".equalsIgnoreCase(mobKey.trim())) {
            ItemStack redGlass = new ItemStack(Material.RED_STAINED_GLASS_PANE);
            ItemMeta meta = redGlass.getItemMeta();
            if (meta != null) {
                String title = Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m1", "wave-num", waveNum, "pos-num", posNum);
                if (deleteMode) {
                    title = Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m2", "title", title);
                }
                meta.displayName(TextUtil.parse(title));
                List<Component> lore = new ArrayList<>();
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m3")));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m4")));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m5")));
                if (deleteMode) {
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m6")));
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m7")));
                } else {
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m8")));
                }
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m9")));
                meta.lore(lore);
                redGlass.setItemMeta(meta);
            }
            return redGlass;
        }

        // 若為隨機
        if ("RANDOM".equalsIgnoreCase(mobKey.trim())) {
            ItemStack star = new ItemStack(Material.FIREWORK_STAR);
            ItemMeta meta = star.getItemMeta();
            if (meta != null) {
                String title = Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m10", "wave-num", waveNum, "pos-num", posNum);
                if (deleteMode) {
                    title = Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m11", "title", title);
                }
                meta.displayName(TextUtil.parse(title));
                List<Component> lore = new ArrayList<>();
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m12")));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m13")));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m14")));
                if (deleteMode) {
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m15")));
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m16")));
                } else {
                    lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m17")));
                }
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m18")));
                meta.lore(lore);
                star.setItemMeta(meta);
            }
            return star;
        }

        // 若為指定怪物
        SpawnerMobEntry matched = null;
        for (SpawnerMobEntry e : template.getMobPool()) {
            if (e.getMobId().equalsIgnoreCase(mobKey) || ("mm:" + e.getMobId()).equalsIgnoreCase(mobKey)) {
                matched = e;
                break;
            }
        }

        Material icon = (matched != null) ? matched.getIconMaterial() : Material.ZOMBIE_SPAWN_EGG;
        String displayName = (matched != null) ? matched.getDisplayName() : mobKey;
        boolean isMythic = (matched != null) ? matched.isMythic() : mobKey.toLowerCase().startsWith("mm:");

        ItemStack item = new ItemStack(icon != null ? icon : Material.SPAWNER);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            String prefix = isMythic ? Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m19") : Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m20");
            String title = Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m21", "wave-num", waveNum, "pos-num", posNum, "prefix", prefix, "display-name", displayName);
            if (deleteMode) {
                title = Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m22", "title", title);
            }
            meta.displayName(TextUtil.parse(title));
            List<Component> lore = new ArrayList<>();
            lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m23")));
            lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m24", "mob-key", mobKey)));
            lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m25", "mythic", (isMythic ? Lang.t("text.spawner-wizard-step4-sequence-gui.extra.create-mob-cell-item.m1") : Lang.t("text.spawner-wizard-step4-sequence-gui.extra.create-mob-cell-item.m2")))));
            lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m26")));
            if (deleteMode) {
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m27")));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m28")));
            } else {
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m29")));
            }
            lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-sequence-gui.create-mob-cell-item.m30")));
            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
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
        SpawnerTemplate template = context.getTemplate();
        List<List<String>> waves = template.getWaves();
        int totalWaves = waves.size();

        int maxWaveLength = 0;
        for (List<String> w : waves) {
            if (w != null && w.size() > maxWaveLength) {
                maxWaveLength = w.size();
            }
        }
        int maxScrollRow = Math.max(0, (totalWaves + 1) - VISIBLE_ROWS);
        int maxScrollCol = Math.max(0, (maxWaveLength + 1) - VISIBLE_COLS);

        int row = slot / 9;
        int col = slot % 9;

        // 1. 點擊前 4 行波次矩陣 (Row 0 ~ 3)
        if (row < VISIBLE_ROWS) {
            int waveIndex = scrollRow + row;

            // Col 0: 輪次標籤 或 新增輪次
            if (col == 0) {
                if (waveIndex == totalWaves) {
                    // 點擊新增第 X 輪
                    List<String> newWave = new ArrayList<>();
                    newWave.add("RANDOM");
                    waves.add(newWave);
                    context.getPlugin().getConfigManager().playSound(player, "click");
                    player.sendMessage(TextUtil.parse(Lang.t(Lang.t("text.spawner-wizard-step4-sequence-gui.extra.misc1.m1"), "waves", waves.size())));
                    render();
                    return;
                } else if (waveIndex < totalWaves) {
                    if (deleteMode || (event.isRightClick() && totalWaves > 1)) {
                        if (totalWaves > 1) {
                            waves.remove(waveIndex);
                            context.getPlugin().getConfigManager().playSound(player, "click");
                            player.sendMessage(TextUtil.parse(Lang.t(Lang.t("text.spawner-wizard-step4-sequence-gui.extra.misc1.m2"), "wave-index", (waveIndex + 1))));
                            render();
                        } else {
                            player.sendMessage(TextUtil.parse(Lang.t(Lang.t("text.spawner-wizard-step4-sequence-gui.extra.misc1.m3"))));
                            context.getPlugin().getConfigManager().playSound(player, "error");
                        }
                        return;
                    }
                }
                return;
            }

            // Col 1 ~ 7: 怪物格子 或 ➕ 增加格子按鈕
            if (col >= 1 && col <= VISIBLE_COLS) {
                int mobPosInWave = scrollCol + (col - 1);

                if (waveIndex < totalWaves) {
                    List<String> wave = waves.get(waveIndex);
                    int waveSize = (wave != null) ? wave.size() : 0;

                    if (mobPosInWave < waveSize) {
                        if (deleteMode) {
                            // 快速刪除模式：左鍵點擊直接刪除此格
                            wave.remove(mobPosInWave);
                            if (wave.isEmpty()) {
                                if (waves.size() > 1) {
                                    waves.remove(waveIndex);
                                    player.sendMessage(TextUtil.parse(Lang.t(Lang.t("text.spawner-wizard-step4-sequence-gui.extra.misc1.m4"), "wave-index", (waveIndex + 1))));
                                } else {
                                    wave.add("RANDOM");
                                    player.sendMessage(TextUtil.parse(Lang.t(Lang.t("text.spawner-wizard-step4-sequence-gui.extra.misc1.m5"))));
                                }
                            } else {
                                player.sendMessage(TextUtil.parse(Lang.t(Lang.t("text.spawner-wizard-step4-sequence-gui.extra.misc1.m6"), "wave-index", (waveIndex + 1), "mob-pos-in-wave", (mobPosInWave + 1))));
                            }
                            context.getPlugin().getConfigManager().playSound(player, "click");
                            render();
                            return;
                        }

                        // 正常模式：開啟挑選彈窗
                        context.getPlugin().getConfigManager().playSound(player, "click");
                        context.setTransitioning(true);
                        new SpawnerSequenceSelectMobGui(context, waveIndex, mobPosInWave, scrollRow, scrollCol).open();
                        context.setTransitioning(false);
                        return;
                    } else if (mobPosInWave == waveSize) {
                        // 點擊 ➕ 增加格子
                        if (wave != null) {
                            wave.add("RANDOM");
                            context.getPlugin().getConfigManager().playSound(player, "click");
                            render();
                        }
                        return;
                    }
                }
                return;
            }

            // Col 8: 最右直行平移按鈕
            if (col == 8) {
                if (row == 0 && scrollRow > 0) {
                    scrollRow--;
                    context.getPlugin().getConfigManager().playSound(player, "click");
                    render();
                } else if (row == 3 && scrollRow < maxScrollRow) {
                    scrollRow++;
                    context.getPlugin().getConfigManager().playSound(player, "click");
                    render();
                }
                return;
            }
            return;
        }

        // 2. 點擊 Row 4 橫向平移控制按鈕
        if (slot == 37 && scrollCol > 0) {
            scrollCol--;
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
            return;
        } else if (slot == 43 && scrollCol < maxScrollCol) {
            scrollCol++;
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
            return;
        }

        // 3. 點擊 Row 5 工具列
        if (slot == 45) {
            // 上一步 (返回步驟三：怪物名單挑選)
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep3MobGui(context, 1).open();
            context.setTransitioning(false);
        } else if (slot == 47) {
            // ➕ 新增下一輪波次
            List<String> newWave = new ArrayList<>();
            newWave.add("RANDOM");
            waves.add(newWave);
            scrollRow = Math.max(0, waves.size() + 1 - VISIBLE_ROWS);
            context.getPlugin().getConfigManager().playSound(player, "click");
            player.sendMessage(TextUtil.parse(Lang.t(Lang.t("text.spawner-wizard-step4-sequence-gui.extra.misc1.m7"), "waves", waves.size())));
            render();
        } else if (slot == 49) {
            // 一鍵全部設為隨機
            for (List<String> wave : waves) {
                if (wave != null) {
                    for (int i = 0; i < wave.size(); i++) {
                        wave.set(i, "RANDOM");
                    }
                }
            }
            context.getPlugin().getConfigManager().playSound(player, "save");
            player.sendMessage(TextUtil.parse(Lang.t(Lang.t("text.spawner-wizard-step4-sequence-gui.extra.misc1.m8"))));
            render();
        } else if (slot == 51) {
            // 快速刪除模式按鈕
            deleteMode = !deleteMode;
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
            return;
        } else if (slot == 53) {
            // 完成下一步 (若有未指定格子則阻止)
            if (template.hasUnsetInWaves()) {
                context.getPlugin().getConfigManager().playSound(player, "error");
                player.sendMessage(TextUtil.parse(Lang.t(Lang.t("text.spawner-wizard-step4-sequence-gui.extra.misc1.m9"))));
                return;
            }

            boolean hasRandom = template.hasRandomInSequence();
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);

            if (hasRandom) {
                if (!template.isTotalMobChanceValid()) {
                    List<SpawnerMobEntry> pool = template.getMobPool();
                    if (!pool.isEmpty()) {
                        double each = TextUtil.roundChance(100.0 / pool.size());
                        double sum = 0.0;
                        for (int i = 0; i < pool.size(); i++) {
                            if (i == pool.size() - 1) {
                                pool.get(i).setChance(TextUtil.roundChance(100.0 - sum));
                            } else {
                                pool.get(i).setChance(each);
                                sum += each;
                            }
                        }
                    }
                }
                new SpawnerWizardStep4RandomChanceGui(context).open();
            } else {
                new SpawnerWizardStep4CooldownGui(context).open();
            }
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
