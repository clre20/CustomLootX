package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.model.ChestTemplate;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;

/**
 * 隨機抽獎：每次補貨抽出的件數範圍 (最少～最多)
 */
public class ChestRollAdjustGui extends ChestGuiBase {

    public ChestRollAdjustGui(ChestWizardContext ctx) {
        super(ctx, 27, "chest.gui.rolls.title");
    }

    @Override
    protected void render() {
        fill();
        ChestTemplate t = ctx.getTemplate();
        inventory.setItem(10, button(Material.RED_STAINED_GLASS_PANE, "chest.gui.rolls.min-minus"));
        inventory.setItem(11, button(Material.IRON_INGOT, "chest.gui.rolls.min", "value", t.getRollMin()));
        inventory.setItem(12, button(Material.LIME_STAINED_GLASS_PANE, "chest.gui.rolls.min-plus"));
        inventory.setItem(14, button(Material.RED_STAINED_GLASS_PANE, "chest.gui.rolls.max-minus"));
        inventory.setItem(15, button(Material.GOLD_INGOT, "chest.gui.rolls.max", "value", t.getRollMax()));
        inventory.setItem(16, button(Material.LIME_STAINED_GLASS_PANE, "chest.gui.rolls.max-plus"));
        inventory.setItem(18, button(Material.ARROW, "chest.gui.common.back"));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        ChestTemplate t = ctx.getTemplate();
        int min = t.getRollMin();
        int max = t.getRollMax();
        switch (event.getRawSlot()) {
            case 10 -> min--;
            case 12 -> min++;
            case 14 -> max--;
            case 16 -> max++;
            case 18 -> {
                go(new ChestLootPoolGui(ctx, 0));
                return;
            }
            default -> {
                return;
            }
        }
        if (min < 1 || max > ChestTemplate.MAX_ROLLS || max < 1) {
            error();
            return;
        }
        if (min > max) {
            if (event.getRawSlot() == 12) max = min;
            else min = max;
        }
        t.setRollRange(min, max);
        click();
        render();
    }
}
