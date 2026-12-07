package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.config.Lang;
import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.model.LootItem;
import clre20.customLootX.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 箱子精靈介面共用：按鈕建立、切換頁面、聊天輸入與關閉時暫存草稿。
 * 繼承 CustomGuiHolder 作為插件簽署，GuiManager 只放行左鍵。
 */
public abstract class ChestGuiBase extends CustomGuiHolder {

    protected final ChestWizardContext ctx;

    protected ChestGuiBase(ChestWizardContext ctx, int size, String titleKey, Object... pairs) {
        this.ctx = ctx;
        this.inventory = Bukkit.createInventory(this, size, TextUtil.parse(Lang.t(titleKey, pairs)));
    }

    protected abstract void render();

    public void open() {
        render();
        ctx.getPlayer().openInventory(inventory);
    }

    protected Player player() {
        return ctx.getPlayer();
    }

    protected void fill() {
        ItemStack filler = button(Material.GRAY_STAINED_GLASS_PANE, "chest.gui.common.filler");
        for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, filler);
    }

    /** 名稱：key.name；說明：key.lore (清單) */
    protected ItemStack button(Material mat, String key, Object... pairs) {
        return item(mat, Lang.t(key + ".name", pairs), Lang.lines(key + ".lore", pairs));
    }

    protected static ItemStack item(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.parse(name));
            if (lore != null && !lore.isEmpty()) {
                List<Component> l = new ArrayList<>(lore.size());
                for (String s : lore) l.add(TextUtil.parse(s));
                meta.lore(l);
            }
            meta.addItemFlags(ItemFlag.values());
            item.setItemMeta(meta);
        }
        return item;
    }

    protected static String onOff(boolean v) {
        return Lang.t(v ? "chest.gui.common.enabled" : "chest.gui.common.disabled");
    }

    /** 物品展示 (附上機率、上限、通告等說明) */
    protected ItemStack display(LootItem loot, String chanceKey) {
        ItemStack it;
        if (loot.isAir() || loot.peekItem() == null) {
            it = item(Material.STRUCTURE_VOID, Lang.t("chest.gui.common.air"), null);
        } else {
            it = loot.getItem();
        }
        ItemMeta meta = it.getItemMeta();
        if (meta != null) {
            List<Component> lore = meta.hasLore() && meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            for (String s : Lang.lines(chanceKey, "chance", TextUtil.formatPercent(loot.getChance()))) lore.add(TextUtil.parse(s));
            if (loot.isBroadcast()) lore.add(TextUtil.parse(Lang.t("chest.gui.common.broadcast-tag")));
            if (loot.hasAnyLimit()) lore.add(TextUtil.parse(Lang.t("chest.gui.common.limit-tag")));
            meta.lore(lore);
            it.setItemMeta(meta);
        }
        return it;
    }

    protected void go(ChestGuiBase next) {
        ctx.getPlugin().getConfigManager().playSound(player(), "click");
        ctx.setTransitioning(true);
        next.open();
        ctx.setTransitioning(false);
    }

    protected void click() {
        ctx.getPlugin().getConfigManager().playSound(player(), "click");
    }

    protected void error() {
        ctx.getPlugin().getConfigManager().playSound(player(), "error");
    }

    protected void msg(String key, Object... pairs) {
        ctx.getPlugin().getConfigManager().sendRaw(player(), Lang.t(key, pairs));
    }

    /** 聊天輸入；完成或取消後回到本介面 */
    protected void ask(String promptKey, Consumer<String> onInput, Object... pairs) {
        click();
        ctx.setTransitioning(true);
        ctx.getPlugin().getChatInputManager().requestInput(player(), Lang.t(promptKey, pairs),
                input -> {
                    ctx.setTransitioning(false);
                    onInput.accept(input);
                    open();
                },
                () -> {
                    ctx.setTransitioning(false);
                    open();
                });
    }

    @Override
    public void handleClose(InventoryCloseEvent event) {
        if (!ctx.isTransitioning() && !ctx.isSavedSuccessfully() && !ctx.isDraftAbandoned()) {
            ctx.saveAsDraft();
        }
    }
}
