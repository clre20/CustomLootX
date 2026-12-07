package clre20.customLootX.model;

import org.bukkit.inventory.ItemStack;

import java.util.Base64;

/**
 * 一份自訂箱子內容 (每人一份模式下每位玩家一份；全服共用模式只記錄補貨狀態，物品放在方塊本身)。
 * 內容以 Paper 的 ItemStack 位元組格式 + Base64 保存，體積小且不受 YAML 節點限制。
 */
public class ChestInstance {

    /** 內容 (Base64)；null 代表空箱 */
    private volatile String data;
    /** 上次產生內容的時間 */
    private volatile long generatedAt;
    /** 全服冷卻：產生後第一次被打開的時間 (0 = 尚未打開) */
    private volatile long openedAt;
    /** 定時重置：產生內容時所在的週期 */
    private volatile long cycle;
    /** 指令重置：產生內容時的重置次數 */
    private volatile int token;

    public ChestInstance() {
    }

    public ChestInstance(String data, long generatedAt, long openedAt, long cycle, int token) {
        this.data = data;
        this.generatedAt = generatedAt;
        this.openedAt = openedAt;
        this.cycle = cycle;
        this.token = token;
    }

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = (data == null || data.isEmpty()) ? null : data;
    }

    public ItemStack[] getContents(int size) {
        ItemStack[] out = new ItemStack[size];
        String d = data;
        if (d == null) return out;
        try {
            ItemStack[] stored = ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(d));
            System.arraycopy(stored, 0, out, 0, Math.min(size, stored.length));
        } catch (Throwable ignored) {
            // 損壞的資料視為空箱
        }
        for (int i = 0; i < out.length; i++) {
            if (out[i] != null && out[i].getType().isAir()) out[i] = null;
        }
        return out;
    }

    public void setContents(ItemStack[] contents) {
        boolean empty = true;
        if (contents != null) {
            for (ItemStack it : contents) {
                if (it != null && !it.getType().isAir()) {
                    empty = false;
                    break;
                }
            }
        }
        if (empty) {
            this.data = null;
            return;
        }
        ItemStack[] copy = new ItemStack[contents.length];
        for (int i = 0; i < contents.length; i++) {
            ItemStack it = contents[i];
            copy[i] = (it == null || it.getType().isAir()) ? ItemStack.empty() : it;
        }
        this.data = Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(copy));
    }

    public boolean isEmpty() {
        return data == null;
    }

    public long getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(long generatedAt) {
        this.generatedAt = generatedAt;
    }

    public long getOpenedAt() {
        return openedAt;
    }

    public void setOpenedAt(long openedAt) {
        this.openedAt = openedAt;
    }

    public long getCycle() {
        return cycle;
    }

    public void setCycle(long cycle) {
        this.cycle = cycle;
    }

    public int getToken() {
        return token;
    }

    public void setToken(int token) {
        this.token = token;
    }

    public ChestInstance copy() {
        return new ChestInstance(data, generatedAt, openedAt, cycle, token);
    }
}
