package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.config.Lang;
import clre20.customLootX.manager.ChestTemplateManager;
import clre20.customLootX.model.ChestTemplate;
import clre20.customLootX.model.DraftType;
import clre20.customLootX.model.LootItem;
import clre20.customLootX.util.TemplateFolders;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * 箱子精靈 [4/4]：確認與儲存
 */
public class ChestConfirmGui extends ChestGuiBase {

    public ChestConfirmGui(ChestWizardContext ctx) {
        super(ctx, 36, "chest.gui.confirm.title");
    }

    @Override
    protected void render() {
        fill();
        ChestTemplate t = ctx.getTemplate();
        String refill = t.getRefillMode().getDisplay(t.getDistribution())
                + (t.getRefillMode().usesTime() ? Lang.t("chest.item.refill-time", "time", TextUtil.formatTimeSeconds(t.getRefillSeconds())) : "");
        inventory.setItem(10, button(t.getMaterial(), "chest.gui.confirm.basic",
                "name", TemplateFolders.join(t.getFolder(), t.getName()),
                "container", TextUtil.getItemName(new ItemStack(t.getMaterial())),
                "size", t.getSize(),
                "distribution", t.getDistribution().getDisplay()));
        inventory.setItem(12, button(Material.COMPASS, "chest.gui.confirm.refill", "refill", refill));
        String loot = t.getFillMode() == clre20.customLootX.model.ChestFillMode.FIXED
                ? Lang.t("chest.item.loot-fixed", "count", t.getSlots().size())
                : Lang.t("chest.item.loot-random", "min", t.getRollMin(), "max", t.getRollMax(), "count", t.getItems().size());
        inventory.setItem(14, button(Material.GOLD_INGOT, "chest.gui.confirm.loot", "loot", loot));
        inventory.setItem(16, button(Material.SHIELD, "chest.gui.confirm.options",
                "deposit", onOff(t.isAllowDeposit()),
                "clear", onOff(t.isClearOnClose()),
                "break", onOff(t.isPreventBreak()),
                "automation", onOff(t.isPreventAutomation() || t.getDistribution() == clre20.customLootX.model.ChestDistribution.PER_PLAYER),
                "key", t.isRequireKey() ? TextUtil.getItemName(t.getKeyItem()) : Lang.t("chest.item.no-key")));
        List<LootItem> all = t.getAllLoot();
        String loreKey = t.getFillMode() == clre20.customLootX.model.ChestFillMode.FIXED ? "chest.gui.fixed.item-lore" : "chest.gui.pool.item-lore";
        for (int i = 0; i < Math.min(9, all.size()); i++) {
            inventory.setItem(18 + i, display(all.get(i), loreKey));
        }
        inventory.setItem(27, button(Material.ARROW, "chest.gui.common.back"));
        inventory.setItem(31, button(Material.BARRIER, "chest.gui.confirm.abandon"));
        inventory.setItem(35, button(Material.EMERALD_BLOCK, "chest.gui.confirm.save", "name", TemplateFolders.join(t.getFolder(), t.getName())));
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot == 10) go(new ChestWizardStep1Gui(ctx));
        else if (slot == 12 || slot == 16) go(new ChestWizardStep2Gui(ctx));
        else if (slot == 14 || (slot >= 18 && slot <= 27)) go(ChestWizardStep2Gui.lootGui(ctx));
        else if (slot == 31) abandon();
        else if (slot == 35) save();
    }

    private void abandon() {
        Player player = player();
        var plugin = ctx.getPlugin();
        ctx.setDraftAbandoned(true);
        if (ctx.getDraftId() != null) plugin.getDraftManager().deleteDraft(DraftType.CHEST, ctx.getDraftId());
        if (ctx.getOriginalName() != null) plugin.getDraftManager().deleteDraftByOriginalName(DraftType.CHEST, ctx.getOriginalName());
        ItemStack held = player.getInventory().getItemInMainHand();
        if (plugin.getItemManager().isCustomChestItem(held) && plugin.getItemManager().isDraftItem(held)) {
            plugin.getItemManager().removeDraft(held);
            ChestTemplate orig = ctx.getOriginalName() == null ? null : plugin.getChestTemplateManager().getTemplate(ctx.getOriginalName());
            player.getInventory().setItemInMainHand(orig != null
                    ? plugin.getItemManager().createTemplateChestItem(orig, held.getAmount())
                    : plugin.getItemManager().createBlankChestItem());
        }
        plugin.getConfigManager().send(player, "save-cancelled");
        click();
        player.closeInventory();
    }

    private void save() {
        Player player = player();
        var plugin = ctx.getPlugin();
        ChestTemplate t = ctx.getTemplate();
        if (!ctx.hasName()) {
            plugin.getConfigManager().send(player, "name-not-set");
            error();
            return;
        }
        if (!t.isLootValid()) {
            msg(t.getFillMode() == clre20.customLootX.model.ChestFillMode.FIXED ? "chest.gui.fixed.empty" : "chest.gui.pool.invalid");
            error();
            return;
        }
        ChestTemplateManager mgr = plugin.getChestTemplateManager();
        String orig = ctx.getOriginalName();
        boolean taken = mgr.getIndex().contains(t.getName());
        if (taken && (orig == null || !orig.equalsIgnoreCase(t.getName()))) {
            plugin.getConfigManager().send(player, "name-already-used");
            error();
            return;
        }
        boolean renamed = orig != null && !orig.equalsIgnoreCase(t.getName()) && mgr.getIndex().contains(orig);
        // 鑰匙做好後才改名：防偽戳印跟著換成新名稱
        if (t.hasCustomKey()) {
            ItemStack key = t.getKeyItem();
            org.bukkit.inventory.meta.ItemMeta km = key.getItemMeta();
            org.bukkit.NamespacedKey tag = plugin.getItemManager().KEY_CHEST_KEY_TEMPLATE_NAME;
            if (km != null && km.getPersistentDataContainer().has(tag)) {
                km.getPersistentDataContainer().set(tag, org.bukkit.persistence.PersistentDataType.STRING, t.getName().toLowerCase());
                key.setItemMeta(km);
                t.setKeyItem(key);
            }
        }
        if (!mgr.saveTemplate(t)) {
            plugin.getConfigManager().send(player, "save-failed");
            error();
            return;
        }
        if (renamed) {
            mgr.deleteTemplate(orig);
            mgr.renamePlaced(orig, t.getName());
            clre20.customLootX.util.RenameAliases.record("chest", orig, t.getName());
        }
        ctx.setSavedSuccessfully(true);
        if (ctx.getDraftId() != null) plugin.getDraftManager().deleteDraft(DraftType.CHEST, ctx.getDraftId());
        plugin.getDraftManager().deleteDraftByOriginalName(DraftType.CHEST, t.getName());
        if (orig != null) plugin.getDraftManager().deleteDraftByOriginalName(DraftType.CHEST, orig);

        ItemStack held = player.getInventory().getItemInMainHand();
        if (plugin.getItemManager().isCustomChestItem(held)) {
            plugin.getItemManager().removeDraft(held);
            player.getInventory().setItemInMainHand(plugin.getItemManager().createTemplateChestItem(t, held.getAmount()));
        }
        plugin.getItemManager().updateAllOnlinePlayersChestItems(t);
        plugin.getConfigManager().sendRaw(player, Lang.t("chest.msg.saved", "name", TemplateFolders.join(t.getFolder(), t.getName())));
        plugin.getConfigManager().playSound(player, "save");
        player.closeInventory();
        plugin.getConfigManager().log("chest-save", "%player%", player.getName(), "%name%", t.getName(),
                "%mode%", t.getDistribution().name() + "/" + t.getRefillMode().name());
    }
}
