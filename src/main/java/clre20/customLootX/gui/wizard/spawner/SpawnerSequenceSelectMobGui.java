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
 * 試煉生怪磚順序編排 - 單格怪物快速挑選彈窗 (支援波次與刪除該格)
 */
public class SpawnerSequenceSelectMobGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;
    private final int waveIndex;
    private final int mobIndexInWave;
    private final int scrollRow;
    private final int scrollCol;

    public SpawnerSequenceSelectMobGui(SpawnerWizardContext context, int waveIndex, int mobIndexInWave, int scrollRow, int scrollCol) {
        this.context = context;
        this.waveIndex = waveIndex;
        this.mobIndexInWave = mobIndexInWave;
        this.scrollRow = scrollRow;
        this.scrollCol = scrollCol;
        this.inventory = Bukkit.createInventory(
                this,
                54,
                context.getPlugin().getConfigManager().getComponent(
                        "gui.spawner.sequence.select-title",
                        Lang.t("text.spawner-sequence-select-mob-gui.spawner-sequence-select-mob-gui.m1", "wave-index", (waveIndex + 1), "mob-index-in-wave", (mobIndexInWave + 1))
                )
        );
        render();
    }

    public void open() {
        context.getPlayer().openInventory(this.inventory);
    }

    private void render() {
        inventory.clear();
        SpawnerTemplate template = context.getTemplate();
        List<SpawnerMobEntry> mobPool = template.getMobPool();

        // Slot 0: 【🎲 隨機抽取 (從怪物池依機率生成)】
        List<String> randomLore = List.of(
                Lang.t("text.spawner-sequence-select-mob-gui.render.m1"),
                Lang.t("text.spawner-sequence-select-mob-gui.render.m2"),
                Lang.t("text.spawner-sequence-select-mob-gui.render.m3"),
                Lang.t("text.spawner-sequence-select-mob-gui.render.m4")
        );
        inventory.setItem(0, createButton(Material.FIREWORK_STAR, Lang.t("text.spawner-sequence-select-mob-gui.render.m5"), randomLore));

        // Slot 1 ~: 怪物名單中的所有生物
        int slot = 1;
        for (SpawnerMobEntry entry : mobPool) {
            if (slot >= 45) break;

            Material icon = entry.getIconMaterial();
            String title = (entry.isMythic() ? Lang.t("text.spawner-sequence-select-mob-gui.render.m6") : Lang.t("text.spawner-sequence-select-mob-gui.render.m7")) + entry.getDisplayName();
            List<String> lore = List.of(
                    Lang.t("text.spawner-sequence-select-mob-gui.render.m8", "mob-id", entry.getMobId()),
                    Lang.t("text.spawner-sequence-select-mob-gui.render.m9", "mythic", (entry.isMythic() ? Lang.t("text.spawner-sequence-select-mob-gui.extra.render.m1") : Lang.t("text.spawner-sequence-select-mob-gui.extra.render.m2"))),
                    Lang.t("text.spawner-sequence-select-mob-gui.render.m10"),
                    Lang.t("text.spawner-sequence-select-mob-gui.render.m11")
            );
            inventory.setItem(slot, createButton(icon != null ? icon : Material.SPAWNER, title, lore));
            slot++;
        }

        // 底部工具列背景 (45 ~ 53)
        String fillerName = context.getPlugin().getConfigManager().getText("gui.common.filler-name", null);
        ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, fillerName, null);
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, filler);
        }

        // Slot 45: 返回順序介面
        inventory.setItem(45, createButton(Material.ARROW, Lang.t("text.spawner-sequence-select-mob-gui.render.m12"), List.of(Lang.t("text.spawner-sequence-select-mob-gui.render.m13"))));

        // Slot 49: 說明
        inventory.setItem(49, createButton(Material.BOOK, Lang.t("text.spawner-sequence-select-mob-gui.render.m14"), List.of(
                Lang.t("text.spawner-sequence-select-mob-gui.render.m15", "wave-index", (waveIndex + 1), "mob-index-in-wave", (mobIndexInWave + 1)),
                Lang.t("text.spawner-sequence-select-mob-gui.render.m16")
        )));

        // Slot 51: 🗑 刪除此怪物格子 (純左鍵操作)
        List<List<String>> waves = template.getWaves();
        int waveCount = (waveIndex >= 0 && waveIndex < waves.size()) ? waves.get(waveIndex).size() : 0;
        List<String> deleteLore = List.of(
                Lang.t("text.spawner-sequence-select-mob-gui.render.m17", "wave-index", (waveIndex + 1)),
                Lang.t("text.spawner-sequence-select-mob-gui.render.m18", "wave-count", waveCount),
                Lang.t("text.spawner-sequence-select-mob-gui.render.m19"),
                Lang.t("text.spawner-sequence-select-mob-gui.render.m20"),
                Lang.t("text.spawner-sequence-select-mob-gui.render.m21")
        );
        inventory.setItem(51, createButton(Material.BARRIER, Lang.t("text.spawner-sequence-select-mob-gui.render.m22"), deleteLore));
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

        if (slot == 45) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep4SequenceGui(context, scrollRow, scrollCol).open();
            context.setTransitioning(false);
            return;
        }

        SpawnerTemplate template = context.getTemplate();
        List<List<String>> waves = template.getWaves();
        if (waveIndex < 0 || waveIndex >= waves.size()) {
            return;
        }
        List<String> wave = waves.get(waveIndex);
        if (mobIndexInWave < 0 || mobIndexInWave >= wave.size()) {
            return;
        }

        // Slot 51: 刪除此怪物格子
        if (slot == 51) {
            wave.remove(mobIndexInWave);
            if (wave.isEmpty()) {
                if (waves.size() > 1) {
                    waves.remove(waveIndex);
                    player.sendMessage(TextUtil.parse(Lang.t("text.spawner-sequence-select-mob-gui.handle-click.m1", "wave-index", (waveIndex + 1))));
                } else {
                    wave.add("RANDOM");
                    player.sendMessage(TextUtil.parse(Lang.t("text.spawner-sequence-select-mob-gui.handle-click.m2")));
                }
            } else {
                player.sendMessage(TextUtil.parse(Lang.t("text.spawner-sequence-select-mob-gui.handle-click.m3")));
            }
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep4SequenceGui(context, scrollRow, scrollCol).open();
            context.setTransitioning(false);
            return;
        }

        if (slot == 0) {
            // 選中隨機
            wave.set(mobIndexInWave, "RANDOM");
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep4SequenceGui(context, scrollRow, scrollCol).open();
            context.setTransitioning(false);
            return;
        }

        List<SpawnerMobEntry> mobPool = template.getMobPool();
        int mobIndex = slot - 1;
        if (mobIndex >= 0 && mobIndex < mobPool.size()) {
            SpawnerMobEntry entry = mobPool.get(mobIndex);
            String seqKey = entry.isMythic() ? ("mm:" + entry.getMobId()) : entry.getMobId();
            wave.set(mobIndexInWave, seqKey);

            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep4SequenceGui(context, scrollRow, scrollCol).open();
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
