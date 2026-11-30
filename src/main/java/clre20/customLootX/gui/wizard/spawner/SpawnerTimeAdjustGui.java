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
 * 試煉生怪磚冷卻時間調整介面 (秒)
 */
public class SpawnerTimeAdjustGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;

    public SpawnerTimeAdjustGui(SpawnerWizardContext context) {
        this.context = context;
        this.inventory = Bukkit.createInventory(this, 27, context.getPlugin().getConfigManager().getComponent("gui.spawner.time-adjust.title", null));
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

        int seconds = context.getTemplate().getCooldownSeconds();

        // Slot 13: 目前時間時鐘
        String clockName = Lang.t("text.spawner-time-adjust-gui.render.m1", "seconds", TextUtil.formatTimeSeconds(seconds));
        List<String> clockLore = List.of(
                Lang.t("text.spawner-time-adjust-gui.render.m2"),
                Lang.t("text.spawner-time-adjust-gui.render.m3"),
                Lang.t("text.spawner-time-adjust-gui.render.m4"),
                Lang.t("text.spawner-time-adjust-gui.render.m5", "seconds", TextUtil.formatTimeSeconds(seconds)),
                Lang.t("text.spawner-time-adjust-gui.render.m6"),
                Lang.t("text.spawner-time-adjust-gui.render.m7"),
                Lang.t("text.spawner-time-adjust-gui.render.m8")
        );
        inventory.setItem(13, createButton(Material.CLOCK, clockName, clockLore));

        // 減少時間按鈕
        inventory.setItem(10, createButton(Material.RED_CONCRETE, Lang.t("text.spawner-time-adjust-gui.render.m9"), List.of(Lang.t("text.spawner-time-adjust-gui.render.m10"))));
        inventory.setItem(11, createButton(Material.RED_TERRACOTTA, Lang.t("text.spawner-time-adjust-gui.render.m11"), List.of(Lang.t("text.spawner-time-adjust-gui.render.m12"))));
        inventory.setItem(12, createButton(Material.RED_STAINED_GLASS_PANE, Lang.t("text.spawner-time-adjust-gui.render.m13"), List.of(Lang.t("text.spawner-time-adjust-gui.render.m14"))));

        // 增加時間按鈕
        inventory.setItem(14, createButton(Material.LIME_STAINED_GLASS_PANE, Lang.t("text.spawner-time-adjust-gui.render.m15"), List.of(Lang.t("text.spawner-time-adjust-gui.render.m16"))));
        inventory.setItem(15, createButton(Material.LIME_TERRACOTTA, Lang.t("text.spawner-time-adjust-gui.render.m17"), List.of(Lang.t("text.spawner-time-adjust-gui.render.m18"))));
        inventory.setItem(16, createButton(Material.LIME_CONCRETE, Lang.t("text.spawner-time-adjust-gui.render.m19"), List.of(Lang.t("text.spawner-time-adjust-gui.render.m20"))));

        // Slot 22: 聊天室手動輸入
        inventory.setItem(22, createButton(Material.OAK_SIGN, Lang.t("text.spawner-time-adjust-gui.render.m21"),
                List.of(Lang.t("text.spawner-time-adjust-gui.render.m22"), Lang.t("text.spawner-time-adjust-gui.render.m23"))));

        // Slot 18 & 26: 完成並返回
        inventory.setItem(18, createButton(Material.ARROW, Lang.t("text.spawner-time-adjust-gui.render.m24"), List.of(Lang.t("text.spawner-time-adjust-gui.render.m25"))));
        inventory.setItem(26, createButton(Material.EMERALD, Lang.t("text.spawner-time-adjust-gui.render.m26"), List.of(Lang.t("text.spawner-time-adjust-gui.render.m27"))));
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
            case 10 -> adjustTime(-60, player);
            case 11 -> adjustTime(-10, player);
            case 12 -> adjustTime(-1, player);
            case 14 -> adjustTime(1, player);
            case 15 -> adjustTime(10, player);
            case 16 -> adjustTime(60, player);
            case 22 -> {
                // 聊天室輸入
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                context.getPlugin().getChatInputManager().requestInput(
                        player,
                        Lang.t("text.spawner-time-adjust-gui.handle-click.m1"),
                        input -> {
                            try {
                                int val = Integer.parseInt(input.trim());
                                if (val < 1) {
                                    context.getPlugin().getConfigManager().playSound(player, "error");
                                    player.sendMessage(TextUtil.parse(Lang.t("text.spawner-time-adjust-gui.handle-click.m2", "prefix", context.getPlugin().getConfigManager().getPrefix())));
                                } else {
                                    context.getTemplate().setCooldownSeconds(val);
                                    context.getPlugin().getConfigManager().playSound(player, "success");
                                    player.sendMessage(TextUtil.parse(Lang.t("text.spawner-time-adjust-gui.handle-click.m3", "prefix", context.getPlugin().getConfigManager().getPrefix(), "val", TextUtil.formatTimeSeconds(val))));
                                }
                            } catch (NumberFormatException e) {
                                context.getPlugin().getConfigManager().playSound(player, "error");
                                player.sendMessage(TextUtil.parse(Lang.t("text.spawner-time-adjust-gui.handle-click.m4", "prefix", context.getPlugin().getConfigManager().getPrefix())));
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
                new SpawnerWizardStep4CooldownGui(context).open();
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

    private void adjustTime(int delta, Player player) {
        int current = context.getTemplate().getCooldownSeconds();
        int newVal = Math.max(1, current + delta);
        if (newVal != current) {
            context.getTemplate().setCooldownSeconds(newVal);
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else {
            context.getPlugin().getConfigManager().playSound(player, "error");
        }
    }
}
