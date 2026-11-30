package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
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
 * 試煉生怪磚 [步驟 2/6] 波次規模與基礎戰鬥設定介面
 */
public class SpawnerWizardStep2WavesGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;

    public SpawnerWizardStep2WavesGui(SpawnerWizardContext context) {
        this.context = context;
        this.inventory = Bukkit.createInventory(
                this,
                27,
                context.getPlugin().getConfigManager().getComponent("gui.spawner.step2.waves-title", null)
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

        SpawnerTemplate template = context.getTemplate();

        // Slot 10: 生成間隔
        int delay = template.getSpawnDelaySeconds();
        String delayName = Lang.t("text.spawner-wizard-step2-waves-gui.render.m1", "delay", delay);
        List<String> delayLore = List.of(
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m2"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m3", "delay", delay),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m4"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m5"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m6")
        );
        inventory.setItem(10, createButton(Material.CLOCK, delayName, delayLore));

        // Slot 12: 等待波次肅清 (不同輪是否等所有怪物死亡後才下一輪)
        boolean waitCleared = template.isWaitWaveCleared();
        String waitTitle = waitCleared ? Lang.t("text.spawner-wizard-step2-waves-gui.render.m7") : Lang.t("text.spawner-wizard-step2-waves-gui.render.m8");
        List<String> waitLore = List.of(
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m9"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m10", "wait-cleared", (waitCleared ? Lang.t("text.spawner-wizard-step2-waves-gui.extra.render.m1") : Lang.t("text.spawner-wizard-step2-waves-gui.extra.render.m2"))),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m11"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m12"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m13"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m14"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m15"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m16"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m17")
        );
        inventory.setItem(12, createButton(waitCleared ? Material.SHIELD : Material.IRON_SWORD, waitTitle, waitLore));

        // Slot 14: 感應範圍
        int range = template.getPlayerRange();
        String rangeName = Lang.t("text.spawner-wizard-step2-waves-gui.render.m18", "range", range);
        List<String> rangeLore = List.of(
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m19"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m20", "range", range),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m21"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m22"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m23")
        );
        inventory.setItem(14, createButton(Material.COMPASS, rangeName, rangeLore));

        // Slot 16: 試煉完成提示音效設定 (獨立配置介面)
        boolean soundOn = template.isVictorySoundEnabled();
        String soundTitle = soundOn ? Lang.t("text.spawner-wizard-step2-waves-gui.render.m24") : Lang.t("text.spawner-wizard-step2-waves-gui.render.m25");
        List<String> soundLore = List.of(
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m26"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m27", "sound-on", (soundOn ? Lang.t("text.spawner-wizard-step2-waves-gui.extra.render.m3") : Lang.t("text.spawner-wizard-step2-waves-gui.extra.render.m4"))),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m28", "victory-sound", template.getVictorySound()),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m29", "victory-sound-volume", String.format("%.1f", template.getVictorySoundVolume()), "victory-sound-pitch", String.format("%.1f", template.getVictorySoundPitch())),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m30"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m31")
        );
        inventory.setItem(16, createButton(soundOn ? Material.JUKEBOX : Material.NOTE_BLOCK, soundTitle, soundLore));

        // Slot 18: 上一步 (步驟一：種類與名稱)
        inventory.setItem(18, createButton(
                Material.ARROW,
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m32"),
                List.of(Lang.t("text.spawner-wizard-step2-waves-gui.render.m33"))
        ));

        // Slot 22: 對戰中進度提示 (Action Bar) 開關
        boolean abOn = template.isShowActionBar();
        String abTitle = abOn ? Lang.t("text.spawner-wizard-step2-waves-gui.render.m34") : Lang.t("text.spawner-wizard-step2-waves-gui.render.m35");
        List<String> abLore = List.of(
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m36"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m37"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m38"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m39", "ab-on", (abOn ? Lang.t("text.spawner-wizard-step2-waves-gui.extra.render.m5") : Lang.t("text.spawner-wizard-step2-waves-gui.extra.render.m6"))),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m40"),
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m41")
        );
        inventory.setItem(22, createButton(abOn ? Material.LIME_DYE : Material.RED_DYE, abTitle, abLore));

        // Slot 26: 下一步 (前往步驟三：怪物名單挑選)
        inventory.setItem(26, createButton(
                Material.LIME_CONCRETE,
                Lang.t("text.spawner-wizard-step2-waves-gui.render.m42"),
                List.of(
                        Lang.t("text.spawner-wizard-step2-waves-gui.render.m43"),
                        Lang.t("text.spawner-wizard-step2-waves-gui.render.m44")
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

        if (slot == 10) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerCountAdjustGui(context, SpawnerCountAdjustGui.TargetSetting.SPAWN_DELAY).open();
            context.setTransitioning(false);
        } else if (slot == 12) {
            // 切換 等待波次全滅
            context.getTemplate().setWaitWaveCleared(!context.getTemplate().isWaitWaveCleared());
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else if (slot == 14) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerCountAdjustGui(context, SpawnerCountAdjustGui.TargetSetting.PLAYER_RANGE).open();
            context.setTransitioning(false);
        } else if (slot == 16) {
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerVictorySoundGui(context).open();
            context.setTransitioning(false);
        } else if (slot == 18) {
            // 上一步 (步驟一：種類與名稱)
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep1Gui(context).open();
            context.setTransitioning(false);
        } else if (slot == 22) {
            context.getTemplate().setShowActionBar(!context.getTemplate().isShowActionBar());
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else if (slot == 26) {
            // 下一步 (步驟三：怪物名單挑選)
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep3MobGui(context, 1).open();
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
