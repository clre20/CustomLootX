package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;

/**
 * 補貨時間調整
 */
public class ChestTimeAdjustGui extends ChestGuiBase {

    private static final int[] SLOTS = {9, 10, 11, 12, 14, 15, 16, 17};
    private static final int[] DELTAS = {-86400, -3600, -600, -60, 60, 600, 3600, 86400};
    private static final String[] KEYS = {"m1d", "m1h", "m10m", "m1m", "p1m", "p10m", "p1h", "p1d"};

    public ChestTimeAdjustGui(ChestWizardContext ctx) {
        super(ctx, 27, "chest.gui.time.title");
    }

    @Override
    protected void render() {
        fill();
        inventory.setItem(13, button(Material.CLOCK, "chest.gui.time.current", "time", TextUtil.formatTimeSeconds(ctx.getTemplate().getRefillSeconds())));
        for (int i = 0; i < SLOTS.length; i++) {
            inventory.setItem(SLOTS[i], button(DELTAS[i] < 0 ? Material.RED_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE, "chest.gui.time." + KEYS[i]));
        }
        inventory.setItem(22, button(Material.OAK_SIGN, "chest.gui.time.input"));
        inventory.setItem(18, button(Material.ARROW, "chest.gui.common.back"));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] == slot) {
                ctx.getTemplate().setRefillSeconds(ctx.getTemplate().getRefillSeconds() + DELTAS[i]);
                click();
                render();
                return;
            }
        }
        if (slot == 22) {
            ask("chest.gui.time.prompt", input -> {
                try {
                    long v = Long.parseLong(input.trim());
                    if (v < 1 || v > 31_536_000L) throw new NumberFormatException();
                    ctx.getTemplate().setRefillSeconds((int) v);
                    ctx.getPlugin().getConfigManager().playSound(player(), "success");
                } catch (NumberFormatException e) {
                    msg("chest.gui.time.invalid");
                    error();
                }
            });
        } else if (slot == 18) {
            go(new ChestWizardStep2Gui(ctx));
        }
    }
}
