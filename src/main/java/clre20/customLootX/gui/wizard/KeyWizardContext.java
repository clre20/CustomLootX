package clre20.customLootX.gui.wizard;

import clre20.customLootX.CustomLootX;
import org.bukkit.entity.Player;

/**
 * 有鑰匙設定的精靈 (寶庫、箱子) 共用的上下文：鑰匙說明編輯介面靠這些方法切換頁面與暫存草稿
 */
public interface KeyWizardContext {

    CustomLootX getPlugin();

    Player getPlayer();

    boolean isTransitioning();

    void setTransitioning(boolean transitioning);

    boolean isSavedSuccessfully();

    boolean isDraftAbandoned();

    void saveAsDraft();
}
