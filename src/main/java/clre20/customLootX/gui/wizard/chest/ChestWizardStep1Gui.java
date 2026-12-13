package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.config.Lang;
import clre20.customLootX.gui.wizard.NameInputHelper;
import clre20.customLootX.model.ChestDistribution;
import clre20.customLootX.model.ChestTemplate;
import clre20.customLootX.util.TemplateFolders;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;

/**
 * 箱子精靈 [1/4]：名稱、容器、大小、分配方式
 */
public class ChestWizardStep1Gui extends ChestGuiBase {

    public ChestWizardStep1Gui(ChestWizardContext ctx) {
        super(ctx, 27, "chest.gui.step1.title");
    }

    @Override
    protected void render() {
        fill();
        ChestTemplate t = ctx.getTemplate();
        String nameText = ctx.hasName()
                ? NameInputHelper.displayPath(t.getFolder(), t.getName())
                : Lang.t("chest.gui.common.not-set");
        inventory.setItem(10, button(Material.NAME_TAG, "chest.gui.step1.name", "name", nameText));
        inventory.setItem(12, button(t.getMaterial(), "chest.gui.step1.container",
                "container", TextUtil.getItemName(new org.bukkit.inventory.ItemStack(t.getMaterial()))));
        if (ChestTemplate.supportsLarge(t.getMaterial())) {
            org.bukkit.inventory.ItemStack size = button(t.getMaterial(), "chest.gui.step1.size",
                    "size", Lang.t(t.isLarge() ? "chest.gui.step1.size-large" : "chest.gui.step1.size-small"));
            size.setAmount(t.isLarge() ? 2 : 1);
            inventory.setItem(14, size);
        } else {
            inventory.setItem(14, button(Material.GRAY_DYE, "chest.gui.step1.size-locked-v2"));
        }
        inventory.setItem(16, button(t.getDistribution() == ChestDistribution.SHARED ? Material.ENDER_CHEST : Material.PLAYER_HEAD,
                "chest.gui.step1.distribution", "mode", t.getDistribution().getDisplay()));
        inventory.setItem(18, button(Material.BARRIER, "chest.gui.common.close"));
        inventory.setItem(26, button(ctx.hasName() ? Material.LIME_CONCRETE : Material.RED_CONCRETE,
                ctx.hasName() ? "chest.gui.common.next" : "chest.gui.step1.next-locked"));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        ChestTemplate t = ctx.getTemplate();
        switch (event.getRawSlot()) {
            case 10 -> {
                NameInputHelper.sendFolderHint(ctx.getPlugin(), player(), t.getFolder());
                String orig = ctx.getOriginalName();
                ask("chest.gui.step1.name-prompt", input -> {
                    TemplateFolders.NameInput in = NameInputHelper.validate(ctx.getPlugin(), player(), input, NameInputHelper.NAME_BASIC,
                            n -> ctx.getPlugin().getChestTemplateManager().getIndex().contains(n)
                                    && (orig == null || !orig.equalsIgnoreCase(n)));
                    if (in != null) {
                        t.setName(in.name());
                        t.setDisplayName(in.name());
                        if (in.folderSpecified()) t.setFolder(in.folder());
                        ctx.getPlugin().getConfigManager().playSound(player(), "success");
                    }
                });
            }
            case 12 -> go(new ChestContainerSelectGui(ctx));
            case 14 -> {
                if (!ChestTemplate.supportsLarge(t.getMaterial())) {
                    error();
                    return;
                }
                t.setLarge(!t.isLarge());
                click();
                render();
            }
            case 16 -> {
                t.setDistribution(t.getDistribution() == ChestDistribution.SHARED ? ChestDistribution.PER_PLAYER : ChestDistribution.SHARED);
                click();
                render();
            }
            case 18 -> {
                click();
                player().closeInventory();
            }
            case 26 -> {
                if (!ctx.hasName()) {
                    ctx.getPlugin().getConfigManager().send(player(), "name-not-set");
                    error();
                    return;
                }
                go(new ChestWizardStep2Gui(ctx));
            }
            default -> {
            }
        }
    }
}
