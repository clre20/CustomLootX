package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.gui.wizard.KeyLoreHost;
import clre20.customLootX.gui.wizard.vault.VaultKeyLoreGui;
import clre20.customLootX.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 箱子鑰匙製作：和寶庫鑰匙相同的流程。
 * 拿著任意物品點第 13 格當基底 (複製一份，不會拿走你的物品)，可自訂名稱、多行說明，
 * 製作出的鑰匙帶有此箱子配置的防偽戳印。
 */
public class ChestKeySetupGui extends ChestGuiBase implements KeyLoreHost {

    private String customKeyName = null;
    private final List<String> customKeyLore = new ArrayList<>();
    private ItemStack currentKeyItem;

    public ChestKeySetupGui(ChestWizardContext ctx) {
        super(ctx, 27, "chest.gui.key-setup.title");
        ItemStack existing = ctx.getTemplate().getKeyItem();
        this.currentKeyItem = existing.clone();
        ItemMeta meta = existing.getItemMeta();
        if (meta != null) {
            if (meta.hasDisplayName()) {
                this.customKeyName = TextUtil.toLegacyText(meta.displayName());
            }
            if (meta.hasLore() && meta.lore() != null) {
                for (Component c : meta.lore()) {
                    this.customKeyLore.add(TextUtil.toLegacyText(c));
                }
            }
        }
    }

    @Override
    public ChestWizardContext getContext() {
        return ctx;
    }

    @Override
    public List<String> getCustomKeyLore() {
        return customKeyLore;
    }

    @Override
    protected void render() {
        fill();
        inventory.setItem(4, button(Material.BOOK, "chest.gui.key-setup.help"));
        String nameText = (customKeyName != null && !customKeyName.trim().isEmpty())
                ? customKeyName : clre20.customLootX.config.Lang.t("chest.gui.key-setup.name-default");
        inventory.setItem(11, button(Material.NAME_TAG, "chest.gui.key-setup.name", "name", nameText));
        inventory.setItem(12, button(Material.WRITABLE_BOOK, "chest.gui.key-setup.lore", "lines", customKeyLore.size()));

        ItemStack shown = buildFinalCraftedKey();
        ItemMeta sm = shown.getItemMeta();
        if (sm != null) {
            List<Component> lore = sm.hasLore() && sm.lore() != null ? new ArrayList<>(sm.lore()) : new ArrayList<>();
            for (String s : clre20.customLootX.config.Lang.lines("chest.gui.key-setup.slot-lore")) lore.add(TextUtil.parse(s));
            sm.lore(lore);
            shown.setItemMeta(sm);
        }
        inventory.setItem(13, shown);

        inventory.setItem(14, button(Material.TRIAL_KEY, "chest.gui.key-setup.reset"));
        inventory.setItem(15, button(Material.ANVIL, "chest.gui.key-setup.craft"));
        inventory.setItem(18, button(Material.ARROW, "chest.gui.key-setup.back"));
    }

    private void adoptItemAsKey(ItemStack item) {
        if (item == null || item.getType().isAir()) return;
        this.currentKeyItem = item.clone();
        this.currentKeyItem.setAmount(1);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;
        if (meta.hasDisplayName()) {
            this.customKeyName = TextUtil.toLegacyText(meta.displayName());
        }
        if (meta.hasLore() && meta.lore() != null) {
            this.customKeyLore.clear();
            for (Component c : meta.lore()) {
                this.customKeyLore.add(TextUtil.toLegacyText(c));
            }
        }
    }

    public ItemStack buildFinalCraftedKey() {
        return ctx.getPlugin().getItemManager().craftChestKey(ctx.getTemplate(), currentKeyItem, customKeyName, customKeyLore);
    }

    /** 把目前的鑰匙寫回配置 (每次修改都寫，關閉介面或切頁時不會遺失) */
    private void commitKey() {
        ctx.getTemplate().setKeyItem(buildFinalCraftedKey());
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        int raw = event.getRawSlot();
        if (raw >= inventory.getSize()) return; // 自己的背包：一般操作
        event.setCancelled(true);
        Player player = player();

        switch (raw) {
            case 13 -> {
                ItemStack cursor = event.getCursor();
                if (cursor == null || cursor.getType().isAir()) {
                    error();
                    return;
                }
                adoptItemAsKey(cursor);
                commitKey();
                ctx.getPlugin().getConfigManager().playSound(player, "success");
                render();
            }
            case 11 -> ask("chest.gui.key-setup.name-prompt", input -> {
                this.customKeyName = input.trim();
                commitKey();
                ctx.getPlugin().getConfigManager().playSound(player, "success");
            });
            case 12 -> {
                click();
                ctx.setTransitioning(true);
                new VaultKeyLoreGui(this).open();
                ctx.setTransitioning(false);
            }
            case 14 -> {
                this.currentKeyItem = new ItemStack(Material.TRIAL_KEY);
                this.customKeyName = null;
                this.customKeyLore.clear();
                commitKey();
                click();
                render();
            }
            case 15 -> {
                player.getInventory().addItem(buildFinalCraftedKey()).values()
                        .forEach(d -> player.getWorld().dropItemNaturally(player.getLocation(), d));
                player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1.0f, 1.0f);
                ctx.getPlugin().getConfigManager().send(player, "key-craft-success");
            }
            case 18 -> {
                commitKey();
                go(new ChestWizardStep2Gui(ctx));
            }
            default -> {
            }
        }
    }

    @Override
    public void open() {
        // 從說明編輯頁回來時，把改過的說明寫回配置
        commitKey();
        super.open();
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        if (!ctx.isTransitioning()) commitKey();
        super.handleClose(event);
    }
}
