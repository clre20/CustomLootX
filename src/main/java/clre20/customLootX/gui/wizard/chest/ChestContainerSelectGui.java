package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.model.ChestTemplate;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * 選擇容器 (箱子、陷阱箱、木桶、儲物礦車、銅箱、界伏盒)
 */
public class ChestContainerSelectGui extends ChestGuiBase {

    public ChestContainerSelectGui(ChestWizardContext ctx) {
        super(ctx, 54, "chest.gui.container.title");
    }

    @Override
    protected void render() {
        fill();
        List<Material> list = ChestTemplate.CONTAINERS;
        Material current = ctx.getTemplate().getMaterial();
        for (int i = 0; i < list.size() && i < 45; i++) {
            Material m = list.get(i);
            String name = TextUtil.getItemName(new ItemStack(m));
            inventory.setItem(i, button(m, m == current ? "chest.gui.container.selected" : "chest.gui.container.option",
                    "container", name,
                    "large", onOff(ChestTemplate.supportsLarge(m))));
        }
        inventory.setItem(49, button(org.bukkit.Material.ARROW, "chest.gui.common.back"));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        List<Material> list = ChestTemplate.CONTAINERS;
        if (slot >= 0 && slot < list.size()) {
            ctx.getTemplate().setMaterial(list.get(slot));
            go(new ChestWizardStep1Gui(ctx));
        } else if (slot == 49) {
            go(new ChestWizardStep1Gui(ctx));
        }
    }
}
