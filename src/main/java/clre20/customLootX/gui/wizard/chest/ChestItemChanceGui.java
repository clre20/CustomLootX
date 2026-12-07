package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.config.Lang;
import clre20.customLootX.model.LootItem;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.function.IntConsumer;

/**
 * 單一物品設定：機率、出貨上限、全服通告、移除。
 * 隨機抽獎時機率是獎池權重 (總和 100%)；固定擺放時是這一格出現的機率。
 */
public class ChestItemChanceGui extends ChestGuiBase {

    private static final int[] SLOTS = {9, 10, 11, 12, 14, 15, 16, 17};
    private static final double[] DELTAS = {-10, -1, -0.1, -0.01, 0.01, 0.1, 1, 10};
    private static final String[] KEYS = {"m10", "m1", "m01", "m001", "p001", "p01", "p1", "p10"};

    private final LootItem target;
    private final int fixedSlot;
    private final int returnPage;

    public ChestItemChanceGui(ChestWizardContext ctx, LootItem target, int fixedSlot, int returnPage) {
        super(ctx, 27, "chest.gui.chance.title");
        this.target = target;
        this.fixedSlot = fixedSlot;
        this.returnPage = returnPage;
    }

    private boolean fixed() {
        return fixedSlot >= 0;
    }

    @Override
    protected void render() {
        fill();
        inventory.setItem(13, display(target, fixed() ? "chest.gui.fixed.item-lore" : "chest.gui.pool.item-lore"));
        for (int i = 0; i < SLOTS.length; i++) {
            inventory.setItem(SLOTS[i], button(DELTAS[i] < 0 ? Material.RED_STAINED_GLASS_PANE : Material.LIME_STAINED_GLASS_PANE,
                    "chest.gui.chance." + KEYS[i]));
        }
        if (!target.isAir()) {
            inventory.setItem(3, button(Material.CLOCK, "chest.gui.chance.limit-server-daily", "value", limitText(target.getLimitServerDaily())));
            inventory.setItem(4, button(Material.COMPASS, "chest.gui.chance.limit-server-monthly", "value", limitText(target.getLimitServerMonthly())));
            inventory.setItem(5, button(Material.PLAYER_HEAD, "chest.gui.chance.limit-player-daily", "value", limitText(target.getLimitPlayerDaily())));
            inventory.setItem(6, button(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE, "chest.gui.chance.limit-player-total", "value", limitText(target.getLimitPlayerTotal())));
            inventory.setItem(24, button(Material.BELL, "chest.gui.chance.broadcast", "state", onOff(target.isBroadcast())));
        }
        inventory.setItem(18, button(Material.ARROW, "chest.gui.common.back"));
        inventory.setItem(21, button(Material.PAPER, "chest.gui.chance.input"));
        if (!fixed()) {
            double need = TextUtil.roundChance(100.0 - (ctx.getTemplate().getTotalChance() - target.getChance()));
            if (need > 0.00001 && need <= 100.0) {
                inventory.setItem(22, button(Material.GOLD_BLOCK, "chest.gui.chance.fill", "need", TextUtil.formatPercent(need)));
            }
        }
        inventory.setItem(26, button(Material.LAVA_BUCKET, "chest.gui.chance.remove"));
    }

    private static String limitText(int v) {
        return v > 0 ? String.valueOf(v) : Lang.t("chest.gui.chance.unlimited");
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] == slot) {
                double v = TextUtil.roundChance(Math.max(0.00001, Math.min(100.0, target.getChance() + DELTAS[i])));
                if (Math.abs(v - target.getChance()) < 0.000001) {
                    error();
                } else {
                    target.setChance(v);
                    click();
                    render();
                }
                return;
            }
        }
        switch (slot) {
            case 3 -> limit("chest.gui.chance.limit-server-daily.name", target::setLimitServerDaily);
            case 4 -> limit("chest.gui.chance.limit-server-monthly.name", target::setLimitServerMonthly);
            case 5 -> limit("chest.gui.chance.limit-player-daily.name", target::setLimitPlayerDaily);
            case 6 -> limit("chest.gui.chance.limit-player-total.name", target::setLimitPlayerTotal);
            case 24 -> {
                if (target.isAir()) return;
                target.setBroadcast(!target.isBroadcast());
                click();
                render();
            }
            case 21 -> ask("chest.gui.chance.prompt", input -> {
                try {
                    double v = Double.parseDouble(input.trim().replace("%", ""));
                    if (!(v >= 0.00001 && v <= 100.0)) throw new NumberFormatException();
                    target.setChance(TextUtil.roundChance(v));
                    ctx.getPlugin().getConfigManager().playSound(player(), "success");
                } catch (NumberFormatException e) {
                    ctx.getPlugin().getConfigManager().send(player(), "input-invalid");
                    error();
                }
            });
            case 22 -> {
                if (fixed()) return;
                double need = TextUtil.roundChance(100.0 - (ctx.getTemplate().getTotalChance() - target.getChance()));
                if (need > 0.00001 && need <= 100.0) {
                    target.setChance(need);
                    ctx.getPlugin().getConfigManager().playSound(player(), "success");
                    render();
                } else {
                    error();
                }
            }
            case 26 -> {
                if (fixed()) ctx.getTemplate().setSlot(fixedSlot, null);
                else ctx.getTemplate().getItems().remove(target);
                ctx.getPlugin().getConfigManager().playSound(player(), "save");
                back();
            }
            case 18 -> back();
            default -> {
            }
        }
    }

    private void back() {
        go(fixed() ? new ChestFixedLayoutGui(ctx, returnPage) : new ChestLootPoolGui(ctx, returnPage));
    }

    private void limit(String labelKey, IntConsumer setter) {
        if (target.isAir()) return;
        String label = TextUtil.toPlainText(TextUtil.parse(Lang.t(labelKey, "value", "")));
        ask("chest.gui.chance.limit-prompt", input -> {
            try {
                int v = Integer.parseInt(input.trim());
                if (v < 0 || v > 1_000_000) throw new NumberFormatException();
                setter.accept(v);
                ctx.getPlugin().getConfigManager().playSound(player(), "success");
            } catch (NumberFormatException e) {
                msg("chest.gui.chance.limit-invalid");
                error();
            }
        }, "label", label);
    }
}
