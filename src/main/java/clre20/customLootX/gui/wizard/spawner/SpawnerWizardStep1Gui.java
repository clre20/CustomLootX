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
 * 試煉生怪磚 [步驟 1/6] 生怪磚種類與識別名稱
 */
public class SpawnerWizardStep1Gui extends CustomGuiHolder {

    private final SpawnerWizardContext context;

    public SpawnerWizardStep1Gui(SpawnerWizardContext context) {
        this.context = context;
        this.inventory = Bukkit.createInventory(this, 27, context.getPlugin().getConfigManager().getComponent("gui.spawner.step1.title", null));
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
        boolean ominous = template.isOminous();

        // Slot 12: 生怪磚種類切換按鈕
        String typeName = context.getPlugin().getConfigManager().getText("gui.spawner.step1.type-button-name", null);
        String currentDesc = ominous
                ? context.getPlugin().getConfigManager().getText("gui.spawner.step1.type-ominous-desc", null)
                : context.getPlugin().getConfigManager().getText("gui.spawner.step1.type-normal-desc", null);
        String otherDesc = ominous
                ? context.getPlugin().getConfigManager().getText("gui.spawner.step1.type-normal-desc", null)
                : context.getPlugin().getConfigManager().getText("gui.spawner.step1.type-ominous-desc", null);

        List<String> typeLore = context.getPlugin().getConfigManager().getStringList(
                "gui.spawner.step1.type-button-lore", null,
                "%type%", currentDesc,
                "%other_type%", otherDesc
        );
        inventory.setItem(12, createButton(Material.TRIAL_SPAWNER, typeName, typeLore));

        // Slot 14: 名稱設定按鈕
        String nameBtnName = context.getPlugin().getConfigManager().getText("gui.spawner.step1.name-button-name", null);
        String name = template.getName();
        boolean hasName = name != null && !name.trim().isEmpty() && !name.equalsIgnoreCase("<未設定>");

        String nameDisplay = hasName ? (Lang.t("text.spawner-wizard-step1-gui.render.m1", "name", clre20.customLootX.gui.wizard.NameInputHelper.displayPath(template.getFolder(), name))) : context.getPlugin().getConfigManager().getText("gui.step1.name-click-to-set", null);
        List<String> nameLore = context.getPlugin().getConfigManager().getStringList(
                "gui.spawner.step1.name-button-lore", null,
                "%current_name%", nameDisplay
        );
        inventory.setItem(14, createButton(Material.NAME_TAG, nameBtnName, nameLore));

        // Slot 18: 取消按鈕
        String cancelName = context.getPlugin().getConfigManager().getText("gui.common.cancel-name", null);
        List<String> cancelLore = context.getPlugin().getConfigManager().getStringList(
                "gui.common.cancel-lore", null);
        inventory.setItem(18, createButton(Material.BARRIER, cancelName, cancelLore));

        // Slot 26: 下一步按鈕
        if (hasName) {
            String nextName = context.getPlugin().getConfigManager().getText("gui.spawner.step1.next-ready-name", null);
            List<String> nextLore = context.getPlugin().getConfigManager().getStringList(
                    "gui.spawner.step1.next-ready-lore", null);
            inventory.setItem(26, createButton(Material.LIME_CONCRETE, nextName, nextLore));
        } else {
            String nextNotReadyName = context.getPlugin().getConfigManager().getText("gui.step1.next-not-ready-name", null);
            List<String> nextNotReadyLore = context.getPlugin().getConfigManager().getStringList(
                    "gui.step1.next-not-ready-lore", null);
            inventory.setItem(26, createButton(Material.RED_CONCRETE, nextNotReadyName, nextNotReadyLore));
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

        if (slot == 12) {
            // 切換普通/不祥生怪磚
            boolean current = context.getTemplate().isOminous();
            context.getTemplate().setOminous(!current);
            context.getPlugin().getConfigManager().playSound(player, "click");
            render();
        } else if (slot == 14) {
            // 點擊設定名稱
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            clre20.customLootX.gui.wizard.NameInputHelper.sendFolderHint(context.getPlugin(), player, context.getTemplate().getFolder());
            context.getPlugin().getChatInputManager().requestInput(
                    player,
                    context.getPlugin().getConfigManager().getRawMessage("name-prompt"),
                    input -> {
                        String origName = context.getOriginalName();
                        clre20.customLootX.util.TemplateFolders.NameInput in = clre20.customLootX.gui.wizard.NameInputHelper.validate(
                                context.getPlugin(), player, input, clre20.customLootX.gui.wizard.NameInputHelper.NAME_BASIC,
                                n -> context.getPlugin().getSpawnerTemplateManager().getTemplate(n) != null
                                        && (!context.isEditingExisting() || (origName != null && !origName.equalsIgnoreCase(n))));
                        if (in != null) {
                            context.getTemplate().setName(in.name());
                            context.getTemplate().setDisplayName(in.name());
                            if (in.folderSpecified()) {
                                context.getTemplate().setFolder(in.folder());
                            }
                            context.getPlugin().getConfigManager().playSound(player, "success");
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
        } else if (slot == 18) {
            // 取消
            context.getPlugin().getConfigManager().playSound(player, "click");
            player.closeInventory();
        } else if (slot == 26) {
            // 下一步 (前往步驟二：波次與數量設定)
            String name = context.getTemplate().getName();
            if (name == null || name.trim().isEmpty() || name.equalsIgnoreCase("<未設定>")) {
                context.getPlugin().getConfigManager().send(player, "name-not-set");
                context.getPlugin().getConfigManager().playSound(player, "error");
                return;
            }
            context.getPlugin().getConfigManager().playSound(player, "click");
            context.setTransitioning(true);
            new SpawnerWizardStep2WavesGui(context).open();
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
