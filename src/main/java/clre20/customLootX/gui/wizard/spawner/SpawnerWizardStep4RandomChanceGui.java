package clre20.customLootX.gui.wizard.spawner;

import clre20.customLootX.config.Lang;

import clre20.customLootX.gui.CustomGuiHolder;
import clre20.customLootX.model.SpawnerMobEntry;
import clre20.customLootX.model.SpawnerTemplate;
import clre20.customLootX.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * 試煉生怪磚 [步驟 4-1-2/6] 隨機池機率設定介面 (當順序中包含隨機格時觸發)
 */
public class SpawnerWizardStep4RandomChanceGui extends CustomGuiHolder {

    private final SpawnerWizardContext context;
    private int page = 0;
    private static final int ITEMS_PER_PAGE = 45;

    public SpawnerWizardStep4RandomChanceGui(SpawnerWizardContext context) {
        this(context, 0);
    }

    public SpawnerWizardStep4RandomChanceGui(SpawnerWizardContext context, int pageNumber) {
        this.context = context;
        this.page = Math.max(0, pageNumber);
        this.inventory = Bukkit.createInventory(
                this,
                54,
                context.getPlugin().getConfigManager().getComponent(
                        "gui.spawner.step4.chance-title", null)
        );
        render();
    }

    public void open() {
        context.getPlayer().openInventory(this.inventory);
    }

    private void render() {
        inventory.clear();
        SpawnerTemplate template = context.getTemplate();
        List<SpawnerMobEntry> mobs = template.getMobPool();
        int startIndex = page * ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + ITEMS_PER_PAGE, mobs.size());

        for (int i = startIndex; i < endIndex; i++) {
            SpawnerMobEntry mob = mobs.get(i);
            int slot = i - startIndex;

            ItemStack displayItem = new ItemStack(mob.getIconMaterial());
            ItemMeta meta = displayItem.getItemMeta();
            if (meta != null) {
                String title = (mob.isMythic() ? Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m1") : Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m2")) + mob.getDisplayName();
                meta.displayName(TextUtil.parse(title));

                List<Component> lore = new ArrayList<>();
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m3")));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m4", "mob-id", mob.getMobId())));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m5", "mythic", (mob.isMythic() ? Lang.t("text.spawner-wizard-step4-random-chance-gui.extra.render.m1") : Lang.t("text.spawner-wizard-step4-random-chance-gui.extra.render.m2")))));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m6", "chance", TextUtil.formatPercent(mob.getChance()))));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m7")));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m8")));
                lore.add(TextUtil.parse(Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m9")));
                meta.lore(lore);
                displayItem.setItemMeta(meta);
            }
            inventory.setItem(slot, displayItem);
        }

        // 工具列 (45 ~ 53)
        String fillerName = context.getPlugin().getConfigManager().getText("gui.common.filler-name", null);
        ItemStack filler = createButton(Material.GRAY_STAINED_GLASS_PANE, fillerName, null);
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, filler);
        }

        // Slot 45: ⬅ 上一步 (返回順序編排)
        inventory.setItem(45, createButton(
                Material.ARROW,
                Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m10"),
                List.of(Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m11"))
        ));

        // Slot 48: ⚖ 自動均分機率
        inventory.setItem(48, createButton(
                Material.HOPPER,
                Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m12"),
                List.of(
                        Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m13"),
                        Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m14"),
                        Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m15")
                )
        ));

        // Slot 49: 總機率狀態
        double totalChance = template.getTotalMobChance();
        boolean isValid = Math.abs(totalChance - 100.0) < 0.0001;
        String totalTitle = isValid
                ? Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m16")
                : Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m17", "total-chance", String.format("%.2f%%", totalChance));
        List<String> totalLore;
        if (isValid) {
            totalLore = List.of(
                    Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m18"),
                    Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m19")
            );
        } else {
            double diff = 100.0 - totalChance;
            String diffStr = (diff > 0 ? (Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m20", "diff", TextUtil.formatPercent(diff))) : (Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m21", "diff", TextUtil.formatPercent(Math.abs(diff)))));
            totalLore = List.of(
                    Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m22"),
                    Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m23"),
                    Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m24", "total-chance", TextUtil.formatPercent(totalChance)),
                    diffStr,
                    Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m25")
            );
        }
        inventory.setItem(49, createButton(isValid ? Material.EMERALD : Material.REDSTONE, totalTitle, totalLore));

        // Slot 53: 下一步 (前往冷卻與出貨數量)
        if (isValid) {
            inventory.setItem(53, createButton(
                    Material.LIME_CONCRETE,
                    Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m26"),
                    List.of(
                            Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m27"),
                            Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m28")
                    )
            ));
        } else {
            inventory.setItem(53, createButton(
                    Material.RED_CONCRETE,
                    Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m29"),
                    List.of(
                            Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m30"),
                            Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m31", "total-chance", TextUtil.formatPercent(totalChance)),
                            Lang.t("text.spawner-wizard-step4-random-chance-gui.render.m32")
                    )
            ));
        }
    }

    private ItemStack createButton(Material mat, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(mat != null ? mat : Material.STONE);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(TextUtil.parse(name));
            if (loreLines != null) {
                List<Component> lore = new ArrayList<>();
                for (String line : loreLines) {
                    lore.add(TextUtil.parse(line));
                }
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    @Override
    public void handleClick(InventoryClickEvent event) {
        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        int slot = event.getRawSlot();

        // 點擊上方怪物展示區 (0 ~ 44)
        if (slot >= 0 && slot < ITEMS_PER_PAGE) {
            int index = page * ITEMS_PER_PAGE + slot;
            List<SpawnerMobEntry> mobs = context.getTemplate().getMobPool();
            if (index < mobs.size()) {
                SpawnerMobEntry target = mobs.get(index);
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerMobChanceGui(context, target).open();
                context.setTransitioning(false);
            }
            return;
        }

        // 底部工具列
        switch (slot) {
            case 45 -> {
                // 返回順序看板
                context.getPlugin().getConfigManager().playSound(player, "click");
                context.setTransitioning(true);
                new SpawnerWizardStep4SequenceGui(context).open();
                context.setTransitioning(false);
            }
            case 48 -> {
                // 自動均分機率
                List<SpawnerMobEntry> mobs = context.getTemplate().getMobPool();
                if (!mobs.isEmpty()) {
                    double each = TextUtil.roundChance(100.0 / mobs.size());
                    double sum = 0.0;
                    for (int i = 0; i < mobs.size(); i++) {
                        if (i == mobs.size() - 1) {
                            mobs.get(i).setChance(TextUtil.roundChance(100.0 - sum));
                        } else {
                            mobs.get(i).setChance(each);
                            sum += each;
                        }
                    }
                    context.getPlugin().getConfigManager().playSound(player, "success");
                    render();
                }
            }
            case 53 -> {
                // 下一步 (前往冷卻與出貨數量)
                double totalChance = context.getTemplate().getTotalMobChance();
                if (Math.abs(totalChance - 100.0) < 0.00001) {
                    context.getPlugin().getConfigManager().playSound(player, "click");
                    context.setTransitioning(true);
                    new SpawnerWizardStep4CooldownGui(context).open();
                    context.setTransitioning(false);
                } else {
                    context.getPlugin().getConfigManager().playSound(player, "error");
                }
            }
        }
    }

    @Override
    public void handleClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        if (!context.isTransitioning() && !context.isSavedSuccessfully() && !context.isDraftAbandoned()) {
            context.saveAsDraft();
        }
    }
}
