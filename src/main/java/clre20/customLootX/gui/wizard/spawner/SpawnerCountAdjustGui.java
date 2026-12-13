package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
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
 * 試煉生怪磚波次數值按鈕式調整介面
 */
public class SpawnerCountAdjustGui extends CustomGuiHolder {

    public enum TargetSetting {
        TOTAL_MOBS(Lang.t("text.spawner-count-adjust-gui.misc.m1"), 1, 64, Lang.t("text.spawner-count-adjust-gui.misc.m2"), Material.IRON_SWORD),
        SIMULTANEOUS_MOBS(Lang.t("text.spawner-count-adjust-gui.misc.m3"), 1, 16, Lang.t("text.spawner-count-adjust-gui.misc.m4"), Material.ARMOR_STAND),
        SPAWN_DELAY(Lang.t("text.spawner-count-adjust-gui.misc.m5"), 1, 60, Lang.t("text.spawner-count-adjust-gui.misc.m6"), Material.CLOCK),
        PLAYER_RANGE(Lang.t("text.spawner-count-adjust-gui.misc.m7"), 4, 48, Lang.t("text.spawner-count-adjust-gui.misc.m8"), Material.COMPASS),
        ROLL_COUNT(Lang.t("text.spawner-count-adjust-gui.misc.m9"), 1, 16, Lang.t("text.spawner-count-adjust-gui.misc.m10"), Material.GOLD_INGOT),
        ABANDON_GRACE_KILLS(Lang.t("text.spawner-count-adjust-gui.misc.m11"), 0, clre20.customLootX.model.SpawnerTemplate.ABANDON_GRACE_MAX, Lang.t("text.spawner-count-adjust-gui.misc.m12"), Material.SHIELD);

        private final String title;
        private final int min;
        private final int max;
        private final String unit;
        private final Material icon;

        TargetSetting(String title, int min, int max, String unit, Material icon) {
            this.title = title;
            this.min = min;
            this.max = max;
            this.unit = unit;
            this.icon = icon;
        }

        public String getTitle() {
            return title;
        }

        public int getMin() {
            return min;
        }

        public int getMax() {
            return max;
        }

        public String getUnit() {
            return unit;
        }

        public Material getIcon() {
            return icon;
        }
    }

    private final SpawnerWizardContext context;
    private final TargetSetting setting;

    public SpawnerCountAdjustGui(SpawnerWizardContext context, TargetSetting setting) {
        this.context = context;
        this.setting = setting;
        this.inventory = Bukkit.createInventory(this, 27, TextUtil.parse(Lang.t("text.spawner-count-adjust-gui.spawner-count-adjust-gui.m1", "title", setting.getTitle())));
        render();
    }

    public void open() {
        context.getPlayer().openInventory(this.inventory);
    }

    private int getCurrentValue() {
        return switch (setting) {
            case TOTAL_MOBS -> context.getTemplate().getTotalMobs();
            case SIMULTANEOUS_MOBS -> context.getTemplate().getSimultaneousMobs();
            case SPAWN_DELAY -> context.getTemplate().getSpawnDelaySeconds();
            case PLAYER_RANGE -> context.getTemplate().getPlayerRange();
            case ROLL_COUNT -> context.getTemplate().getRollCount();
            case ABANDON_GRACE_KILLS -> Math.max(0, context.getTemplate().getAbandonGraceKills());
        };
    }

    private void setCurrentValue(int val) {
        int clamped = Math.max(setting.getMin(), Math.min(setting.getMax(), val));
        switch (setting) {
            case TOTAL_MOBS -> context.getTemplate().setTotalMobs(clamped);
            case SIMULTANEOUS_MOBS -> context.getTemplate().setSimultaneousMobs(clamped);
            case SPAWN_DELAY -> context.getTemplate().setSpawnDelaySeconds(clamped);
            case PLAYER_RANGE -> context.getTemplate().setPlayerRange(clamped);
            case ROLL_COUNT -> context.getTemplate().setRollCount(clamped);
            case ABANDON_GRACE_KILLS -> context.getTemplate().setAbandonGraceKills(clamped);
        }
    }

    private void render() {
        String fillerName = context.getPlugin().getConfigManager().getText("gui.common.filler-name", null);
        ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, fillerName, null);
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, filler);
        }

        int current = getCurrentValue();

        // Slot 13: 目前數值圖示
        String title = Lang.t("text.spawner-count-adjust-gui.render.m1", "title", setting.getTitle(), "current", current, "unit", setting.getUnit());
        List<String> lore = List.of(
                Lang.t("text.spawner-count-adjust-gui.render.m2", "current", current, "unit", setting.getUnit()),
                Lang.t("text.spawner-count-adjust-gui.render.m3", "min", setting.getMin(), "max", setting.getMax(), "unit", setting.getUnit()),
                Lang.t("text.spawner-count-adjust-gui.render.m4"),
                Lang.t("text.spawner-count-adjust-gui.render.m5"),
                Lang.t("text.spawner-count-adjust-gui.render.m6")
        );
        inventory.setItem(13, createButton(setting.getIcon(), title, lore));

        // 減少按鈕
        inventory.setItem(10, createButton(Material.RED_CONCRETE, Lang.t("text.spawner-count-adjust-gui.render.m7", "unit", setting.getUnit()), List.of(Lang.t("text.spawner-count-adjust-gui.render.m8"))));
        inventory.setItem(11, createButton(Material.RED_TERRACOTTA, Lang.t("text.spawner-count-adjust-gui.render.m9", "unit", setting.getUnit()), List.of(Lang.t("text.spawner-count-adjust-gui.render.m10"))));
        inventory.setItem(12, createButton(Material.RED_STAINED_GLASS_PANE, Lang.t("text.spawner-count-adjust-gui.render.m11", "unit", setting.getUnit()), List.of(Lang.t("text.spawner-count-adjust-gui.render.m12"))));

        // 增加按鈕
        inventory.setItem(14, createButton(Material.LIME_STAINED_GLASS_PANE, Lang.t("text.spawner-count-adjust-gui.render.m13", "unit", setting.getUnit()), List.of(Lang.t("text.spawner-count-adjust-gui.render.m14"))));
        inventory.setItem(15, createButton(Material.LIME_TERRACOTTA, Lang.t("text.spawner-count-adjust-gui.render.m15", "unit", setting.getUnit()), List.of(Lang.t("text.spawner-count-adjust-gui.render.m16"))));
        inventory.setItem(16, createButton(Material.LIME_CONCRETE, Lang.t("text.spawner-count-adjust-gui.render.m17", "unit", setting.getUnit()), List.of(Lang.t("text.spawner-count-adjust-gui.render.m18"))));

        // Slot 22: 聊天室輸入
        inventory.setItem(22, createButton(Material.OAK_SIGN, Lang.t("text.spawner-count-adjust-gui.render.m19"), List.of(Lang.t("text.spawner-count-adjust-gui.render.m20", "min", setting.getMin(), "max", setting.getMax()))));

        // Slot 18 & 26: 完成並返回
        inventory.setItem(18, createButton(Material.ARROW, Lang.t("text.spawner-count-adjust-gui.render.m21"), List.of(Lang.t("text.spawner-count-adjust-gui.render.m22"))));
        inventory.setItem(26, createButton(Material.EMERALD, Lang.t("text.spawner-count-adjust-gui.render.m23"), List.of(Lang.t("text.spawner-count-adjust-gui.render.m24"))));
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
            case 10 -> adjustDelta(-10, player);
            case 11 -> adjustDelta(-5, player);
            case 12 -> adjustDelta(-1, player);
            case 14 -> adjustDelta(1, player);
            case 15 -> adjustDelta(5, player);
            case 16 -> adjustDelta(10, player);
            case 22 -> {
                // 聊天室輸入
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                context.getPlugin().getChatInputManager().requestInput(
                        player,
                        Lang.t("text.spawner-count-adjust-gui.handle-click.m1", "min", setting.getMin(), "max", setting.getMax()),
                        input -> {
                            try {
                                int val = Integer.parseInt(input.trim());
                                if (val < setting.getMin() || val > setting.getMax()) {
                                    context.getPlugin().getConfigManager().send(player, "roll-invalid");
                                    context.getPlugin().getConfigManager().playSound(player, "error");
                                } else {
                                    setCurrentValue(val);
                                    context.getPlugin().getConfigManager().playSound(player, "success");
                                }
                            } catch (NumberFormatException e) {
                                context.getPlugin().getConfigManager().send(player, "roll-invalid");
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
            case 18, 26 -> {
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                if (setting == TargetSetting.ROLL_COUNT || setting == TargetSetting.ABANDON_GRACE_KILLS) {
                    new SpawnerWizardStep4CooldownGui(context).open();
                } else {
                    new SpawnerWizardStep2WavesGui(context).open();
                }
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

    private void adjustDelta(int delta, Player player) {
        int current = getCurrentValue();
        int newVal = Math.min(setting.getMax(), Math.max(setting.getMin(), current + delta));
        if (newVal != current) {
            setCurrentValue(newVal);
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else {
            context.getPlugin().getConfigManager().playSound(player, "error");
        }
    }
}
