package clre20.customLootX.gui;

import clre20.customLootX.CustomLootX;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;

public class GuiManager implements Listener {

    private final CustomLootX plugin;

    public GuiManager(CustomLootX plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder(false);
        if (holder instanceof CustomGuiHolder gui) {
            // 介面只接受左鍵：介面格子的其他點法一律取消；
            // 玩家自己的背包維持一般操作，但 Shift 與雙擊會把物品送進介面或從介面收走，也取消
            org.bukkit.event.inventory.ClickType click = event.getClick();
            int raw = event.getRawSlot();
            boolean inTop = raw >= 0 && raw < event.getView().getTopInventory().getSize();
            if ((inTop && click != org.bukkit.event.inventory.ClickType.LEFT) || click.isShiftClick()
                    || click == org.bukkit.event.inventory.ClickType.DOUBLE_CLICK) {
                event.setCancelled(true);
                return;
            }
            gui.handleClick(event);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder(false);
        if (holder instanceof CustomGuiHolder gui) {
            gui.handleDrag(event);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getInventory().getHolder(false);
        if (holder instanceof CustomGuiHolder gui) {
            gui.handleClose(event);
        }
    }
}
