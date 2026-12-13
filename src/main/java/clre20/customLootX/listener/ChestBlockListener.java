package clre20.customLootX.listener;

import clre20.customLootX.CustomLootX;
import clre20.customLootX.config.Lang;
import clre20.customLootX.gui.chest.ChestLootHolder;
import clre20.customLootX.gui.wizard.chest.ChestWizardContext;
import clre20.customLootX.gui.wizard.chest.ChestWizardStep1Gui;
import clre20.customLootX.manager.ChestTemplateManager;
import clre20.customLootX.manager.ChestTemplateManager.Placed;
import clre20.customLootX.model.ChestDistribution;
import clre20.customLootX.model.ChestTemplate;
import clre20.customLootX.model.DraftSession;
import clre20.customLootX.model.DraftType;
import clre20.customLootX.util.PermissionUtil;
import clre20.customLootX.util.TextUtil;
import io.papermc.paper.event.entity.ItemTransportingEntityValidateTargetEvent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Nameable;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.minecart.StorageMinecart;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.vehicle.VehicleEntityCollisionEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Iterator;
import java.util.List;

/**
 * 自訂箱子：放置、破壞、開箱、拿取限制與自動搬運保護。
 * 高頻事件 (點擊、漏斗) 最外層先以 hasAny() / 方塊索引過濾，沒有自訂箱子時幾乎零成本。
 */
public class ChestBlockListener implements Listener {

    private final CustomLootX plugin;

    public ChestBlockListener(CustomLootX plugin) {
        this.plugin = plugin;
    }

    private ChestTemplateManager mgr() {
        return plugin.getChestTemplateManager();
    }

    // ==========================================
    // 放置
    // ==========================================

    /** 正在替大箱子另一半詢問保護插件時，不要重複處理自己送出的事件 */
    private boolean checkingPartner = false;

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (checkingPartner) return;
        ItemStack item = event.getItemInHand();
        Block placedBlock = event.getBlockPlaced();
        if (!plugin.getItemManager().isCustomChestItem(item)) {
            // 一般箱子放在自訂箱子旁邊：下一 tick 斷開原版自動連接
            if (mgr().hasAny() && placedBlock.getBlockData() instanceof org.bukkit.block.data.type.Chest) {
                for (BlockFace f : new BlockFace[]{BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST}) {
                    Block n = placedBlock.getRelative(f);
                    if (mgr().isCustomChest(n)) {
                        String key = ChestTemplateManager.keyOf(n);
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (placedBlock.getBlockData() instanceof org.bukkit.block.data.type.Chest pd
                                    && pd.getType() != org.bukkit.block.data.type.Chest.Type.SINGLE) {
                                pd.setType(org.bukkit.block.data.type.Chest.Type.SINGLE);
                                placedBlock.setBlockData(pd, false);
                            }
                            mgr().fixShape(key);
                        });
                        break;
                    }
                }
            }
            return;
        }
        Player player = event.getPlayer();
        if (plugin.getItemManager().isDraftItem(item)) {
            event.setCancelled(true);
            plugin.getConfigManager().send(player, "cannot-place-draft");
            plugin.getConfigManager().playSound(player, "error");
            return;
        }
        String name = plugin.getItemManager().getChestTemplateName(item);
        if (plugin.getItemManager().isBlankChestItem(item) || name == null || name.isEmpty()) {
            event.setCancelled(true);
            plugin.getConfigManager().send(player, "empty-block-warning");
            plugin.getConfigManager().playSound(player, "error");
            return;
        }
        ChestTemplate t = mgr().getTemplate(name);
        if (t == null) {
            event.setCancelled(true);
            plugin.getConfigManager().send(player, "template-not-found", "%name%", name);
            return;
        }

        Block partner = null;
        if (t.isLarge()) {
            if (!(placedBlock.getBlockData() instanceof org.bukkit.block.data.type.Chest data)) {
                event.setCancelled(true);
                return;
            }
            BlockFace facing = data.getFacing();
            Block cw = placedBlock.getRelative(ChestTemplateManager.clockwise(facing));
            Block ccw = placedBlock.getRelative(ChestTemplateManager.counterClockwise(facing));
            if (canUse(cw)) partner = cw;
            else if (canUse(ccw)) partner = ccw;
            if (partner != null && !mayBuild(partner, placedBlock, item, player, event.getHand())) {
                partner = null;
            }
            if (partner == null) {
                event.setCancelled(true);
                plugin.getConfigManager().sendRaw(player, Lang.t("chest.msg.no-room"));
                plugin.getConfigManager().playSound(player, "error");
                return;
            }
        }
        final Block partnerBlock = partner;
        final String templateName = t.getName();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (placedBlock.getType() != t.getMaterial()) return;
            if (partnerBlock != null) {
                if (!canUse(partnerBlock)) return;
                org.bukkit.block.data.type.Chest pd = (org.bukkit.block.data.type.Chest) placedBlock.getBlockData();
                org.bukkit.block.data.type.Chest sd = (org.bukkit.block.data.type.Chest) t.getMaterial().createBlockData();
                sd.setFacing(pd.getFacing());
                partnerBlock.setBlockData(sd, false);
            }
            mgr().register(placedBlock, partnerBlock, templateName);
            mgr().fixShape(ChestTemplateManager.keyOf(placedBlock));
            applyName(placedBlock, t);
            if (partnerBlock != null) applyName(partnerBlock, t);
            plugin.getConfigManager().log("chest-placed",
                    "%player%", player.getName(), "%name%", templateName,
                    "%world%", placedBlock.getWorld().getName(),
                    "%x%", String.valueOf(placedBlock.getX()), "%y%", String.valueOf(placedBlock.getY()), "%z%", String.valueOf(placedBlock.getZ()));
        });
    }

    /** 讓領地 / 保護插件判斷玩家能不能在另一半的位置放方塊 (送出一個放置事件但不真的放) */
    private boolean mayBuild(Block partner, Block against, ItemStack item, Player player, EquipmentSlot hand) {
        BlockPlaceEvent probe = new BlockPlaceEvent(partner, partner.getState(), against, item, player, true, hand);
        checkingPartner = true;
        try {
            Bukkit.getPluginManager().callEvent(probe);
        } finally {
            checkingPartner = false;
        }
        return !probe.isCancelled() && probe.canBuild();
    }

    private boolean canUse(Block b) {
        return b.getType().isAir() || (b.isReplaceable() && !b.isLiquid());
    }

    /** 全服共用：容器標題顯示配置名稱；每人一份：清掉放置時帶入的物品名稱 */
    private void applyName(Block b, ChestTemplate t) {
        BlockState st = b.getState();
        if (st instanceof Nameable n) {
            n.customName(t.getDistribution() == ChestDistribution.SHARED
                    ? TextUtil.parse(Lang.t("chest.inventory-title", "name", t.getDisplayName()))
                    : null);
            st.update(true, false);
        }
    }

    // ==========================================
    // 破壞與爆炸
    // ==========================================

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block b = event.getBlock();
        Placed p = mgr().getPlaced(b);
        if (p == null) return;
        ChestTemplate t = mgr().getTemplate(p.template());
        Player player = event.getPlayer();
        boolean admin = PermissionUtil.hasAdminPermission(player);
        if (t != null && t.isPreventBreak() && !admin) {
            event.setCancelled(true);
            plugin.getConfigManager().sendRaw(player, Lang.t("chest.msg.protected"));
            plugin.getConfigManager().playSound(player, "error");
            return;
        }
        if (admin && t != null) {
            breakByAdmin(event, b, t);
        } else {
            breakNormally(b);
        }
        plugin.getConfigManager().log("chest-broken",
                "%player%", player.getName(), "%name%", p.template(),
                "%world%", b.getWorld().getName(),
                "%x%", String.valueOf(b.getX()), "%y%", String.valueOf(b.getY()), "%z%", String.valueOf(b.getZ()));
    }

    /**
     * 管理員拆除：不管開過沒，裡面的戰利品都不噴出來，大箱子兩格一起拆，
     * 掉回一個原配置的自訂箱子物品 (可以直接拿去放)
     */
    private void breakByAdmin(BlockBreakEvent event, Block b, ChestTemplate t) {
        event.setDropItems(false);
        Inventory inv = ChestTemplateManager.containerInventory(b);
        if (inv != null) inv.clear();
        clearName(b);
        String other = mgr().unregister(ChestTemplateManager.keyOf(b));
        if (other != null) {
            Block ob = ChestTemplateManager.blockOf(other);
            if (ob != null && ChestTemplate.isContainer(ob.getType())) {
                Inventory oi = ChestTemplateManager.containerInventory(ob);
                if (oi != null) oi.clear();
                clearName(ob);
                ob.setType(Material.AIR);
            }
        }
        b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), plugin.getItemManager().createTemplateChestItem(t, 1));
    }

    /** 一般玩家拆除 (允許破壞時)：掉落普通方塊 */
    private void breakNormally(Block b) {
        clearName(b);
        String other = mgr().unregister(ChestTemplateManager.keyOf(b));
        if (other != null) {
            Block ob = ChestTemplateManager.blockOf(other);
            if (ob != null && ChestTemplate.isContainer(ob.getType())) {
                clearName(ob);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (ChestTemplate.isContainer(ob.getType())) ob.breakNaturally();
                });
            }
        }
    }

    private static void clearName(Block b) {
        BlockState st = b.getState();
        if (st instanceof Nameable n && n.customName() != null) {
            n.customName(null);
            st.update(true, false);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        handleExplosion(event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        handleExplosion(event.blockList());
    }

    /** 凋零身體、終界龍等直接改掉方塊 */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityChangeBlock(org.bukkit.event.entity.EntityChangeBlockEvent event) {
        if (!mgr().hasAny()) return;
        Block b = event.getBlock();
        Placed p = mgr().getPlaced(b);
        if (p == null || event.getTo() == b.getType()) return;
        ChestTemplate t = mgr().getTemplate(p.template());
        if (t == null || t.isPreventBreak()) {
            event.setCancelled(true);
        } else {
            clearName(b);
            mgr().unregister(ChestTemplateManager.keyOf(b));
        }
    }

    private void handleExplosion(List<Block> blocks) {
        if (!mgr().hasAny()) return;
        Iterator<Block> it = blocks.iterator();
        while (it.hasNext()) {
            Block b = it.next();
            Placed p = mgr().getPlaced(b);
            if (p == null) continue;
            ChestTemplate t = mgr().getTemplate(p.template());
            if (t == null || t.isPreventBreak()) {
                it.remove();
            } else {
                clearName(b);
                mgr().unregister(ChestTemplateManager.keyOf(b));
            }
        }
    }

    // ==========================================
    // 開箱 / 精靈
    // ==========================================

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        ItemStack held = event.getItem();
        Action action = event.getAction();

        // 手持自訂箱子物品：右鍵空氣 (或蹲下右鍵方塊) 開啟設定精靈
        if (held != null && plugin.getItemManager().isCustomChestItem(held)
                && (action == Action.RIGHT_CLICK_AIR || (action == Action.RIGHT_CLICK_BLOCK && player.isSneaking()))) {
            event.setCancelled(true);
            if (!PermissionUtil.hasAdminPermission(player)) {
                plugin.getConfigManager().send(player, "no-permission");
                plugin.getConfigManager().playSound(player, "error");
                return;
            }
            openWizard(player, held);
            return;
        }

        if (action != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null || !mgr().hasAny() || !ChestTemplate.isContainer(block.getType())) return;
        Placed p = mgr().getPlaced(block);
        if (p == null) return;
        if (event.useInteractedBlock() == Event.Result.DENY) return;
        // 蹲下手持物品：交給原版放置方塊，不開箱
        if (player.isSneaking() && held != null && !held.getType().isAir()) return;
        if (player.getGameMode() == GameMode.SPECTATOR) {
            event.setUseInteractedBlock(Event.Result.DENY);
            return;
        }
        ChestTemplateManager.OpenResult r = mgr().open(player, block, p);
        if (r != ChestTemplateManager.OpenResult.VANILLA) {
            event.setUseInteractedBlock(Event.Result.DENY);
            event.setUseItemInHand(Event.Result.DENY);
        }
    }

    private void openWizard(Player player, ItemStack held) {
        if (plugin.getItemManager().isDraftItem(held)) {
            String draftId = plugin.getItemManager().getDraftId(held);
            DraftSession session = plugin.getItemManager().isDraftExpired(held) ? null
                    : plugin.getDraftManager().loadDraft(DraftType.CHEST, draftId);
            if (session != null && session.getTemplateData() instanceof ChestTemplate ct) {
                boolean existing = session.getOriginalName() != null;
                ChestWizardContext ctx = new ChestWizardContext(plugin, player, ct, held, existing, session.getOriginalName(), draftId, true);
                plugin.getConfigManager().send(player, "draft-loaded");
                plugin.getConfigManager().playSound(player, "click");
                new ChestWizardStep1Gui(ctx).open();
                return;
            }
            // 草稿過期或遺失：還原為正式版本或空白箱子
            plugin.getConfigManager().send(player, "draft-expired-reverted");
            plugin.getConfigManager().playSound(player, "error");
            String orig = plugin.getItemManager().getDraftOriginalName(held);
            plugin.getItemManager().removeDraft(held);
            ChestTemplate o = orig == null ? null : mgr().getTemplate(orig);
            if (o != null) {
                plugin.getItemManager().updatePlayerHeldChestItem(player, o);
                new ChestWizardStep1Gui(new ChestWizardContext(plugin, player, o.cloneTemplate(), player.getInventory().getItemInMainHand(), true, o.getName(), null, false)).open();
            } else {
                ItemStack blank = plugin.getItemManager().createBlankChestItem();
                player.getInventory().setItemInMainHand(blank);
                new ChestWizardStep1Gui(new ChestWizardContext(plugin, player, newTemplate(), blank, false, null, null, false)).open();
            }
            return;
        }
        String name = plugin.getItemManager().getChestTemplateName(held);
        ChestTemplate loaded = name == null ? null : mgr().getTemplate(name);
        if (loaded != null) {
            new ChestWizardStep1Gui(new ChestWizardContext(plugin, player, loaded.cloneTemplate(), held, true, loaded.getName(), null, false)).open();
        } else {
            new ChestWizardStep1Gui(new ChestWizardContext(plugin, player, newTemplate(), held, false, null, null, false)).open();
        }
    }

    public static ChestTemplate newTemplate() {
        ChestTemplate t = new ChestTemplate(Lang.t("chest.wizard.unset-name"));
        t.setMaterial(Material.CHEST);
        return t;
    }

    // ==========================================
    // 介面關閉 / 拿取限制
    // ==========================================

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getInventory().getHolder(false);
        if (holder instanceof ChestLootHolder h) {
            mgr().onPerPlayerClose(h, event.getInventory());
            return;
        }
        if (!mgr().hasAny()) return;
        Placed p = placedOf(holder);
        if (p == null) return;
        ChestTemplate t = mgr().getTemplate(p.template());
        // 全服共用 + 關閉時清空：最後一個人關閉時清掉剩下的物品
        if (t != null && t.isClearOnClose() && t.getDistribution() == ChestDistribution.SHARED
                && event.getInventory().getViewers().size() <= 1) {
            event.getInventory().clear();
        }
    }

    /** 可能是自訂箱子的容器：方塊容器、大箱子、儲物礦車 */
    private static boolean isCandidate(InventoryHolder holder) {
        return holder instanceof Container || holder instanceof DoubleChest || holder instanceof StorageMinecart;
    }

    /** 方塊容器 (含大箱子) 或儲物礦車對應的自訂箱子登記；不是自訂箱子回傳 null */
    private Placed placedOf(InventoryHolder holder) {
        if (holder instanceof StorageMinecart cart) return mgr().getPlaced(cart);
        Block b = null;
        if (holder instanceof Container c) {
            b = c.getBlock();
        } else if (holder instanceof DoubleChest dc && dc.getLeftSide(false) instanceof Container c) {
            b = c.getBlock();
        }
        return b == null ? null : mgr().getPlaced(b);
    }

    private boolean depositBlocked(Inventory top) {
        InventoryHolder holder = top.getHolder(false);
        if (holder instanceof ChestLootHolder h) return !h.isAllowDeposit();
        if (!mgr().hasAny() || !isCandidate(holder)) return false;
        Placed p = placedOf(holder);
        if (p == null) return false;
        ChestTemplate t = mgr().getTemplate(p.template());
        return t != null && !t.isAllowDeposit();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        InventoryHolder holder = top.getHolder(false);
        if (!(holder instanceof ChestLootHolder) && (!mgr().hasAny() || !isCandidate(holder))) return;
        if (!depositBlocked(top)) return;
        int raw = event.getRawSlot();
        boolean inTop = raw >= 0 && raw < top.getSize();
        InventoryAction a = event.getAction();
        boolean deny;
        if (inTop) {
            deny = switch (a) {
                case PICKUP_ALL, PICKUP_HALF, PICKUP_SOME, PICKUP_ONE, DROP_ALL_SLOT, DROP_ONE_SLOT,
                     MOVE_TO_OTHER_INVENTORY, COLLECT_TO_CURSOR, NOTHING, CLONE_STACK -> false;
                case HOTBAR_SWAP -> {
                    ItemStack hot = event.getHotbarButton() >= 0
                            ? event.getWhoClicked().getInventory().getItem(event.getHotbarButton())
                            : event.getWhoClicked().getInventory().getItemInOffHand();
                    yield hot != null && !hot.getType().isAir();
                }
                default -> true;
            };
        } else {
            deny = a == InventoryAction.MOVE_TO_OTHER_INVENTORY;
        }
        if (deny) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        InventoryHolder holder = top.getHolder(false);
        if (!(holder instanceof ChestLootHolder) && (!mgr().hasAny() || !isCandidate(holder))) return;
        if (!depositBlocked(top)) return;
        int size = top.getSize();
        for (int raw : event.getRawSlots()) {
            if (raw < size) {
                event.setCancelled(true);
                return;
            }
        }
    }

    // ==========================================
    // 漏斗 / 礦車 / 投擲器 / 銅傀儡
    // ==========================================

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(InventoryMoveItemEvent event) {
        if (!mgr().hasAny()) return;
        if (blocksAutomation(event.getSource(), false) || blocksAutomation(event.getDestination(), true)) {
            event.setCancelled(true);
        }
    }

    private boolean blocksAutomation(Inventory inv, boolean inserting) {
        InventoryHolder holder = inv.getHolder(false);
        if (!isCandidate(holder)) return false;
        Placed p = placedOf(holder);
        if (p == null) return false;
        ChestTemplate t = mgr().getTemplate(p.template());
        if (t == null) return true;
        // 每人一份的方塊本身不放物品：任何搬運都擋掉，避免物品被藏進看不到的地方
        if (t.getDistribution() == ChestDistribution.PER_PLAYER) return true;
        if (t.isPreventAutomation()) return true;
        return inserting && !t.isAllowDeposit();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onGolemTarget(ItemTransportingEntityValidateTargetEvent event) {
        if (!mgr().hasAny()) return;
        Placed p = mgr().getPlaced(event.getBlock());
        if (p == null) return;
        ChestTemplate t = mgr().getTemplate(p.template());
        if (t == null || t.getDistribution() == ChestDistribution.PER_PLAYER || t.isPreventAutomation() || !t.isAllowDeposit()) {
            event.setAllowed(false);
        }
    }

    // ==========================================
    // 儲物礦車
    // ==========================================

    /** 手持自訂箱子 (儲物礦車) 對鐵軌右鍵放下：寫入標籤並固定不動 */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCartPlace(EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof StorageMinecart cart)) return;
        Player player = event.getPlayer();
        if (player == null) return;
        ItemStack item = event.getHand() == null ? player.getInventory().getItemInMainHand() : player.getInventory().getItem(event.getHand());
        if (!plugin.getItemManager().isCustomChestItem(item)) return;
        if (plugin.getItemManager().isDraftItem(item)) {
            event.setCancelled(true);
            plugin.getConfigManager().send(player, "cannot-place-draft");
            plugin.getConfigManager().playSound(player, "error");
            return;
        }
        String name = plugin.getItemManager().getChestTemplateName(item);
        if (plugin.getItemManager().isBlankChestItem(item) || name == null || name.isEmpty()) {
            event.setCancelled(true);
            plugin.getConfigManager().send(player, "empty-block-warning");
            plugin.getConfigManager().playSound(player, "error");
            return;
        }
        ChestTemplate t = mgr().getTemplate(name);
        if (t == null) {
            event.setCancelled(true);
            plugin.getConfigManager().send(player, "template-not-found", "%name%", name);
            return;
        }
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!cart.isValid()) return;
            mgr().setupCart(cart, t);
            Block b = cart.getLocation().getBlock();
            plugin.getConfigManager().log("chest-placed",
                    "%player%", player.getName(), "%name%", t.getName(),
                    "%world%", b.getWorld().getName(),
                    "%x%", String.valueOf(b.getX()), "%y%", String.valueOf(b.getY()), "%z%", String.valueOf(b.getZ()));
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCartInteract(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof StorageMinecart cart)) return;
        Placed p = mgr().getPlaced(cart);
        if (p == null) return;
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || player.getGameMode() == GameMode.SPECTATOR) {
            event.setCancelled(true);
            return;
        }
        ChestTemplateManager.OpenResult r = mgr().open(player, cart, p);
        if (r != ChestTemplateManager.OpenResult.VANILLA) {
            event.setCancelled(true);
        }
    }

    /** 固定不動：不被玩家或生物推走 */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCartCollide(VehicleEntityCollisionEvent event) {
        if (event.getVehicle() instanceof StorageMinecart cart && mgr().cartTemplateName(cart) != null) {
            event.setCancelled(true);
        }
    }

    /** 拆除者：直接攻擊的玩家，或射出投射物的玩家 */
    private static Player breaker(Entity attacker) {
        if (attacker instanceof Player p) return p;
        if (attacker instanceof Projectile pr && pr.getShooter() instanceof Player p) return p;
        return null;
    }

    private boolean cartProtected(ChestTemplate t, Player breaker) {
        return (t == null || t.isPreventBreak()) && (breaker == null || !PermissionUtil.hasAdminPermission(breaker));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCartDamage(VehicleDamageEvent event) {
        if (!(event.getVehicle() instanceof StorageMinecart cart)) return;
        Placed p = mgr().getPlaced(cart);
        if (p == null) return;
        Player player = breaker(event.getAttacker());
        if (cartProtected(mgr().getTemplate(p.template()), player)) {
            event.setCancelled(true);
            if (event.getAttacker() instanceof Player direct) {
                plugin.getConfigManager().sendRaw(direct, Lang.t("chest.msg.protected"));
                plugin.getConfigManager().playSound(direct, "error");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCartDestroy(VehicleDestroyEvent event) {
        if (!(event.getVehicle() instanceof StorageMinecart cart)) return;
        Placed p = mgr().getPlaced(cart);
        if (p == null) return;
        ChestTemplate t = mgr().getTemplate(p.template());
        Player player = breaker(event.getAttacker());
        if (cartProtected(t, player)) {
            event.setCancelled(true);
            return;
        }
        Location loc = cart.getLocation();
        if (player != null && t != null && PermissionUtil.hasAdminPermission(player)) {
            // 管理員拆除：戰利品不噴出來，掉回原配置的自訂箱子礦車
            event.setCancelled(true);
            cart.getInventory().clear();
            mgr().releaseCart(cart);
            cart.remove();
            loc.getWorld().dropItemNaturally(loc, plugin.getItemManager().createTemplateChestItem(t, 1));
        } else {
            // 允許破壞：和方塊一樣掉落普通礦車
            mgr().releaseCart(cart);
        }
        plugin.getConfigManager().log("chest-broken",
                "%player%", player == null ? "-" : player.getName(), "%name%", p.template(),
                "%world%", loc.getWorld().getName(),
                "%x%", String.valueOf(loc.getBlockX()), "%y%", String.valueOf(loc.getBlockY()), "%z%", String.valueOf(loc.getBlockZ()));
    }

    /** 最高速度不會存進存檔：區塊載入時重新把自訂箱子礦車固定住 */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) {
            if (e instanceof StorageMinecart cart && mgr().cartTemplateName(cart) != null) {
                cart.setMaxSpeed(0.0);
                cart.setVelocity(new org.bukkit.util.Vector());
            }
        }
    }

    /** 被指令清除、掉出世界等其他方式消失時清除登記 (區塊卸載不算) */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onCartRemoved(EntityRemoveEvent event) {
        if (!(event.getEntity() instanceof StorageMinecart cart)) return;
        EntityRemoveEvent.Cause c = event.getCause();
        if (c == EntityRemoveEvent.Cause.UNLOAD || c == EntityRemoveEvent.Cause.PLAYER_QUIT) return;
        if (mgr().cartTemplateName(cart) == null) return;
        mgr().unregister(ChestTemplateManager.keyOf(cart));
    }
}
