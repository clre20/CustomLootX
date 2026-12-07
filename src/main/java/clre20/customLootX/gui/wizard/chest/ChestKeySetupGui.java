package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

/**
 * 鑰匙設定：拿著任何物品左鍵中間格即設為鑰匙 (複製一份，不會拿走你的物品)。
 * 比對方式與寶庫相同：材質、名稱、說明、CustomModelData、附魔與本插件標籤。
 */
public class ChestKeySetupGui extends ChestGuiBase {

    public ChestKeySetupGui(ChestWizardContext ctx) {
        super(ctx, 27, "chest.gui.key.title");
    }

    @Override
    protected void render() {
        fill();
        inventory.setItem(4, button(org.bukkit.Material.BOOK, "chest.gui.key.help"));
        ItemStack key = ctx.getTemplate().getKeyItem();
        ItemStack shown = key.clone();
        var meta = shown.getItemMeta();
        if (meta != null) {
            java.util.List<net.kyori.adventure.text.Component> lore = meta.hasLore() && meta.lore() != null ? new java.util.ArrayList<>(meta.lore()) : new java.util.ArrayList<>();
            for (String s : clre20.customLootX.config.Lang.lines("chest.gui.key.slot-lore")) lore.add(TextUtil.parse(s));
            meta.lore(lore);
            shown.setItemMeta(meta);
        }
        inventory.setItem(13, shown);
        inventory.setItem(11, button(Material.TRIAL_KEY, "chest.gui.key.reset"));
        inventory.setItem(15, button(Material.CHEST, "chest.gui.key.give"));
        inventory.setItem(18, button(Material.ARROW, "chest.gui.common.back"));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        int raw = event.getRawSlot();
        if (raw >= inventory.getSize()) return; // 自己的背包：一般操作
        event.setCancelled(true);
        switch (raw) {
            case 13 -> {
                ItemStack cursor = event.getCursor();
                if (cursor == null || cursor.getType().isAir()) {
                    error();
                    return;
                }
                ctx.getTemplate().setKeyItem(cursor);
                ctx.getPlugin().getConfigManager().playSound(player(), "success");
                render();
            }
            case 11 -> {
                ctx.getTemplate().setKeyItem(null);
                click();
                render();
            }
            case 15 -> {
                ItemStack k = ctx.getTemplate().getKeyItem();
                player().getInventory().addItem(k).values()
                        .forEach(d -> player().getWorld().dropItemNaturally(player().getLocation(), d));
                msg("chest.gui.key.given");
                click();
            }
            case 18 -> go(new ChestWizardStep2Gui(ctx));
            default -> {
            }
        }
    }
}
