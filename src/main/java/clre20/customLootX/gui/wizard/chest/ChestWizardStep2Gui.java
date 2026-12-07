package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.model.ChestDistribution;
import clre20.customLootX.model.ChestFillMode;
import clre20.customLootX.model.ChestTemplate;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;

/**
 * 箱子精靈 [2/4]：補貨方式、擺放方式與可選保護
 */
public class ChestWizardStep2Gui extends ChestGuiBase {

    public ChestWizardStep2Gui(ChestWizardContext ctx) {
        super(ctx, 36, "chest.gui.step2.title");
    }

    @Override
    protected void render() {
        fill();
        ChestTemplate t = ctx.getTemplate();
        boolean shared = t.getDistribution() == ChestDistribution.SHARED;
        inventory.setItem(10, button(Material.COMPASS, "chest.gui.step2.refill", "mode", t.getRefillMode().getDisplay(t.getDistribution())));
        if (t.getRefillMode().usesTime()) {
            inventory.setItem(11, button(Material.CLOCK, "chest.gui.step2.time", "time", TextUtil.formatTimeSeconds(t.getRefillSeconds())));
        } else {
            inventory.setItem(11, button(Material.GRAY_DYE, "chest.gui.step2.time-unused"));
        }
        inventory.setItem(13, button(t.getFillMode() == ChestFillMode.FIXED ? Material.ITEM_FRAME : Material.DROPPER,
                "chest.gui.step2.fill", "mode", t.getFillMode().getDisplay()));
        inventory.setItem(14, button(t.isAllowDeposit() ? Material.HOPPER : Material.IRON_BARS, "chest.gui.step2.deposit", "state", onOff(t.isAllowDeposit())));
        inventory.setItem(15, button(t.isClearOnClose() ? Material.LAVA_BUCKET : Material.BUCKET, "chest.gui.step2.clear", "state", onOff(t.isClearOnClose())));
        inventory.setItem(16, button(t.isPreventBreak() ? Material.OBSIDIAN : Material.DIRT, "chest.gui.step2.break", "state", onOff(t.isPreventBreak())));
        if (shared) {
            inventory.setItem(21, button(t.isPreventAutomation() ? Material.REDSTONE_BLOCK : Material.HOPPER_MINECART,
                    "chest.gui.step2.automation", "state", onOff(t.isPreventAutomation())));
        } else {
            inventory.setItem(21, button(Material.REDSTONE_BLOCK, "chest.gui.step2.automation-locked"));
        }
        inventory.setItem(22, button(t.isRequireKey() ? Material.TRIPWIRE_HOOK : Material.STRING, "chest.gui.step2.key", "state", onOff(t.isRequireKey()),
                "key", TextUtil.getItemName(t.getKeyItem())));
        if (t.isRequireKey()) {
            inventory.setItem(23, button(Material.ANVIL, "chest.gui.step2.key-setup"));
        }
        inventory.setItem(27, button(Material.ARROW, "chest.gui.common.back"));
        inventory.setItem(35, button(Material.LIME_CONCRETE, "chest.gui.common.next"));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        ChestTemplate t = ctx.getTemplate();
        switch (event.getRawSlot()) {
            case 10 -> {
                t.setRefillMode(t.getRefillMode().next(t.getDistribution()));
                click();
                render();
            }
            case 11 -> {
                if (t.getRefillMode().usesTime()) go(new ChestTimeAdjustGui(ctx));
                else error();
            }
            case 13 -> {
                t.setFillMode(t.getFillMode() == ChestFillMode.FIXED ? ChestFillMode.RANDOM : ChestFillMode.FIXED);
                click();
                render();
            }
            case 14 -> toggle(() -> t.setAllowDeposit(!t.isAllowDeposit()));
            case 15 -> toggle(() -> t.setClearOnClose(!t.isClearOnClose()));
            case 16 -> toggle(() -> t.setPreventBreak(!t.isPreventBreak()));
            case 21 -> {
                if (t.getDistribution() == ChestDistribution.SHARED) toggle(() -> t.setPreventAutomation(!t.isPreventAutomation()));
                else error();
            }
            case 22 -> toggle(() -> t.setRequireKey(!t.isRequireKey()));
            case 23 -> {
                if (t.isRequireKey()) go(new ChestKeySetupGui(ctx));
            }
            case 27 -> go(new ChestWizardStep1Gui(ctx));
            case 35 -> go(lootGui(ctx));
            default -> {
            }
        }
    }

    private void toggle(Runnable r) {
        r.run();
        click();
        render();
    }

    static ChestGuiBase lootGui(ChestWizardContext ctx) {
        return ctx.getTemplate().getFillMode() == ChestFillMode.FIXED ? new ChestFixedLayoutGui(ctx, 0) : new ChestLootPoolGui(ctx, 0);
    }
}
