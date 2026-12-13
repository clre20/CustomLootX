package clre20.customLootX.gui.wizard;

import java.util.List;

/**
 * 鑰匙設定介面 (寶庫、箱子)：提供可編輯的說明行，並能從說明編輯介面回到自己
 */
public interface KeyLoreHost {

    KeyWizardContext getContext();

    List<String> getCustomKeyLore();

    void open();
}
