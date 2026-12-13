package clre20.customLootX.gui.wizard.chest;

import clre20.customLootX.CustomLootX;
import clre20.customLootX.model.ChestTemplate;
import clre20.customLootX.model.DraftSession;
import clre20.customLootX.model.DraftType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * 自訂箱子設定精靈的上下文 (支援草稿自動暫存)
 */
public class ChestWizardContext implements clre20.customLootX.gui.wizard.KeyWizardContext {

    private final CustomLootX plugin;
    private final Player player;
    private final ChestTemplate template;
    private final ItemStack itemInHand;
    private final boolean editingExisting;
    private final String originalName;
    private String draftId;
    private boolean transitioning = false;
    private boolean savedSuccessfully = false;
    private boolean draftAbandoned = false;

    public ChestWizardContext(CustomLootX plugin, Player player, ChestTemplate template, ItemStack itemInHand,
                              boolean editingExisting, String originalName, String draftId, boolean isDraft) {
        this.plugin = plugin;
        this.player = player;
        this.template = template;
        this.itemInHand = itemInHand;
        this.editingExisting = editingExisting;
        this.originalName = (originalName != null && !originalName.isBlank()) ? originalName
                : (editingExisting ? template.getName() : null);
        this.draftId = draftId;
    }

    public CustomLootX getPlugin() {
        return plugin;
    }

    public Player getPlayer() {
        return player;
    }

    public ChestTemplate getTemplate() {
        return template;
    }

    public ItemStack getItemInHand() {
        return itemInHand;
    }

    public boolean isEditingExisting() {
        return editingExisting;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getDraftId() {
        return draftId;
    }

    public boolean isTransitioning() {
        return transitioning;
    }

    public void setTransitioning(boolean transitioning) {
        this.transitioning = transitioning;
    }

    public boolean isSavedSuccessfully() {
        return savedSuccessfully;
    }

    public void setSavedSuccessfully(boolean savedSuccessfully) {
        this.savedSuccessfully = savedSuccessfully;
    }

    public boolean isDraftAbandoned() {
        return draftAbandoned;
    }

    public void setDraftAbandoned(boolean draftAbandoned) {
        this.draftAbandoned = draftAbandoned;
    }

    /** 名稱是否已設定 */
    public boolean hasName() {
        String n = template.getName();
        return n != null && n.matches("^[a-zA-Z0-9_]{1,64}$");
    }

    /** ESC / 關閉介面時暫存草稿 */
    public void saveAsDraft() {
        if (savedSuccessfully || draftAbandoned) return;
        if (draftId == null || draftId.isBlank()) {
            draftId = plugin.getDraftManager().generateDraftId();
        }
        DraftSession session = plugin.getDraftManager().saveDraft(DraftType.CHEST, draftId, originalName, template);
        if (session == null) return;
        draftId = session.getDraftId();
        ItemStack main = player.getInventory().getItemInMainHand();
        if (plugin.getItemManager().isCustomChestItem(main)) {
            plugin.getItemManager().applyDraft(main, DraftType.CHEST, draftId, originalName, session.getExpireTime(),
                    hasName() ? template.getName() : null);
            player.getInventory().setItemInMainHand(main);
            player.updateInventory();
            plugin.getConfigManager().send(player, "draft-saved", "%days%", String.valueOf(plugin.getDraftManager().getExpireDays()));
        } else {
            plugin.getConfigManager().send(player, "draft-saved-cmd", "%days%", String.valueOf(plugin.getDraftManager().getExpireDays()),
                    "%name%", template.getName());
        }
        plugin.getConfigManager().playSound(player, "click");
    }
}
