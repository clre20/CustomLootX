package clre20.customLootX.gui.chest;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * 自訂箱子「每人一份」的專屬介面。
 * <p>
 * 這不是設定用的按鈕介面 (不繼承 CustomGuiHolder)，玩家可以正常拿取物品；
 * 以 CustomLootX 專屬的 InventoryHolder 類別作為插件簽署，其他插件可用
 * {@code holder instanceof ChestLootHolder} 或 {@link #PLUGIN} 判斷來源。
 */
public final class ChestLootHolder implements InventoryHolder {

    public static final String PLUGIN = "CustomLootX";

    private final String primary;
    private final UUID owner;
    private final String template;
    private final boolean allowDeposit;
    private Inventory inventory;

    public ChestLootHolder(String primary, UUID owner, String template, boolean allowDeposit) {
        this.primary = primary;
        this.owner = owner;
        this.template = template;
        this.allowDeposit = allowDeposit;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public String getPrimary() {
        return primary;
    }

    public UUID getOwner() {
        return owner;
    }

    public String getTemplate() {
        return template;
    }

    public boolean isAllowDeposit() {
        return allowDeposit;
    }
}
