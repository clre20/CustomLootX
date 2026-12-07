package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.model.ChestTemplate;
import clre20.customLootX.model.LootItem;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * 箱子精靈 [3/4] 隨機抽獎：獎池 (機率總和需 100%) 與抽出件數範圍
 */
public class ChestLootPoolGui extends ChestGuiBase {

    private static final int PER_PAGE = 45;
    private int page;

    public ChestLootPoolGui(ChestWizardContext ctx, int page) {
        super(ctx, 54, "chest.gui.pool.title");
        this.page = Math.max(0, page);
    }

    @Override
    protected void render() {
        inventory.clear();
        ChestTemplate t = ctx.getTemplate();
        List<LootItem> items = t.getItems();
        int pages = Math.max(1, (items.size() + PER_PAGE) / PER_PAGE);
        page = Math.min(page, pages - 1);
        int start = page * PER_PAGE;
        for (int i = start; i < Math.min(items.size(), start + PER_PAGE); i++) {
            inventory.setItem(i - start, display(items.get(i), "chest.gui.pool.item-lore"));
        }
        ItemStack filler = button(Material.GRAY_STAINED_GLASS_PANE, "chest.gui.common.filler");
        for (int i = 45; i < 54; i++) inventory.setItem(i, filler);
        inventory.setItem(45, button(Material.ARROW, "chest.gui.common.back"));
        inventory.setItem(46, button(Material.STRUCTURE_VOID, "chest.gui.pool.add-air"));
        inventory.setItem(47, button(Material.HOPPER, "chest.gui.pool.distribute"));
        if (page > 0) inventory.setItem(48, button(Material.FEATHER, "chest.gui.common.prev", "page", page));
        boolean valid = t.isTotalChanceValid();
        inventory.setItem(49, button(valid ? Material.EMERALD : Material.REDSTONE, valid ? "chest.gui.pool.total-ok" : "chest.gui.pool.total-bad",
                "total", TextUtil.formatPercent(t.getTotalChance())));
        if (page + 1 < pages) inventory.setItem(50, button(Material.FEATHER, "chest.gui.common.next-page", "page", page + 2));
        inventory.setItem(51, button(Material.GOLD_INGOT, "chest.gui.pool.rolls", "min", t.getRollMin(), "max", t.getRollMax()));
        inventory.setItem(53, button(t.isLootValid() ? Material.LIME_CONCRETE : Material.RED_CONCRETE,
                t.isLootValid() ? "chest.gui.common.next" : "chest.gui.pool.next-locked"));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        int raw = event.getRawSlot();
        if (raw >= 54) return;
        event.setCancelled(true);
        ChestTemplate t = ctx.getTemplate();
        List<LootItem> items = t.getItems();
        if (raw < PER_PAGE) {
            int idx = page * PER_PAGE + raw;
            ItemStack cursor = event.getCursor();
            if (cursor != null && !cursor.getType().isAir()) {
                if (idx < items.size()) {
                    LootItem old = items.get(idx);
                    LootItem n = new LootItem(cursor.clone(), old.getChance(), old.isBroadcast(), old.getBroadcastMessage(),
                            old.getLimitServerDaily(), old.getLimitServerMonthly(), old.getLimitPlayerDaily(), old.getLimitPlayerTotal());
                    items.set(idx, n);
                } else if (items.size() < 270) {
                    double remain = TextUtil.roundChance(100.0 - t.getTotalChance());
                    items.add(new LootItem(cursor.clone(), remain > 0 ? Math.min(remain, 10.0) : 0.0));
                }
                click();
                render();
                return;
            }
            if (idx < items.size()) {
                go(new ChestItemChanceGui(ctx, items.get(idx), -1, page));
            }
            return;
        }
        switch (raw) {
            case 45 -> go(new ChestWizardStep2Gui(ctx));
            case 46 -> {
                if (items.size() >= 270) {
                    error();
                    return;
                }
                double remain = TextUtil.roundChance(100.0 - t.getTotalChance());
                items.add(new LootItem(Math.max(0.0, remain), true));
                click();
                render();
            }
            case 47 -> {
                if (items.isEmpty()) {
                    error();
                    return;
                }
                int n = items.size();
                double base = Math.floor((100.0 / n) * 100000.0) / 100000.0;
                for (int i = 0; i < n; i++) {
                    items.get(i).setChance(i == n - 1 ? TextUtil.roundChance(100.0 - base * (n - 1)) : base);
                }
                ctx.getPlugin().getConfigManager().playSound(player(), "success");
                render();
            }
            case 48 -> {
                if (page > 0) {
                    page--;
                    click();
                    render();
                }
            }
            case 50 -> {
                page++;
                click();
                render();
            }
            case 51 -> go(new ChestRollAdjustGui(ctx));
            case 53 -> {
                if (!t.isLootValid()) {
                    ctx.getPlugin().getConfigManager().send(player(), "sum-not-100",
                            "%total%", TextUtil.formatPercent(t.getTotalChance()),
                            "%diff%", TextUtil.formatPercent(Math.abs(100.0 - t.getTotalChance())));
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
