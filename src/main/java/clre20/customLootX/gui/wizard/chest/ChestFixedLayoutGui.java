package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.model.ChestTemplate;
import clre20.customLootX.model.LootItem;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

/**
 * 箱子精靈 [3/4] 固定擺放：上方格子就是箱子的格子，拿著物品左鍵放入，空手左鍵設定該格機率。
 * 大箱子 (54 格) 分兩頁顯示。
 */
public class ChestFixedLayoutGui extends ChestGuiBase {

    private static final int PER_PAGE = 45;
    private int page;

    public ChestFixedLayoutGui(ChestWizardContext ctx, int page) {
        super(ctx, 54, "chest.gui.fixed.title");
        this.page = Math.max(0, page);
    }

    private int pages() {
        return ctx.getTemplate().getSize() > PER_PAGE ? 2 : 1;
    }

    @Override
    protected void render() {
        inventory.clear();
        ChestTemplate t = ctx.getTemplate();
        page = Math.min(page, pages() - 1);
        int start = page * PER_PAGE;
        ItemStack blocked = button(Material.BLACK_STAINED_GLASS_PANE, "chest.gui.fixed.outside");
        for (int i = 0; i < PER_PAGE; i++) {
            int chestSlot = start + i;
            if (chestSlot >= t.getSize()) {
                inventory.setItem(i, blocked);
                continue;
            }
            LootItem li = t.getSlots().get(chestSlot);
            if (li != null) inventory.setItem(i, display(li, "chest.gui.fixed.item-lore"));
        }
        ItemStack filler = button(Material.GRAY_STAINED_GLASS_PANE, "chest.gui.common.filler");
        for (int i = 45; i < 54; i++) inventory.setItem(i, filler);
        inventory.setItem(45, button(Material.ARROW, "chest.gui.common.back"));
        if (page > 0) inventory.setItem(48, button(Material.FEATHER, "chest.gui.common.prev", "page", page));
        inventory.setItem(49, button(Material.BOOK, "chest.gui.fixed.info", "count", t.getSlots().size(), "size", t.getSize()));
        if (page + 1 < pages()) inventory.setItem(50, button(Material.FEATHER, "chest.gui.common.next-page", "page", page + 2));
        inventory.setItem(53, button(t.isLootValid() ? Material.LIME_CONCRETE : Material.RED_CONCRETE,
                t.isLootValid() ? "chest.gui.common.next" : "chest.gui.fixed.next-locked"));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        int raw = event.getRawSlot();
        if (raw >= 54) return;
        event.setCancelled(true);
        ChestTemplate t = ctx.getTemplate();
        if (raw < PER_PAGE) {
            int chestSlot = page * PER_PAGE + raw;
            if (chestSlot >= t.getSize()) return;
            ItemStack cursor = event.getCursor();
            LootItem existing = t.getSlots().get(chestSlot);
            if (cursor != null && !cursor.getType().isAir()) {
                LootItem n = existing == null
                        ? new LootItem(cursor.clone(), 100.0)
                        : new LootItem(cursor.clone(), existing.getChance(), existing.isBroadcast(), existing.getBroadcastMessage(),
                        existing.getLimitServerDaily(), existing.getLimitServerMonthly(), existing.getLimitPlayerDaily(), existing.getLimitPlayerTotal());
                t.setSlot(chestSlot, n);
                click();
                render();
            } else if (existing != null) {
                go(new ChestItemChanceGui(ctx, existing, chestSlot, page));
            }
            return;
        }
        switch (raw) {
            case 45 -> go(new ChestWizardStep2Gui(ctx));
            case 48 -> {
                if (page > 0) {
                    page--;
                    click();
                    render();
                }
            }
            case 50 -> {
                if (page + 1 < pages()) {
                    page++;
                    click();
                    render();
                }
            }
            case 53 -> {
                if (!t.isLootValid()) {
                    msg("chest.gui.fixed.empty");
                    error();
                    return;
                }
                go(new ChestConfirmGui(ctx));
            }
            default -> {
            }
        }
    }

    @Override
    public void handleDrag(InventoryDragEvent event) {
        for (int raw : event.getRawSlots()) {
            if (raw < 54) {
                event.setCancelled(true);
                return;
            }
        }
    }
}
