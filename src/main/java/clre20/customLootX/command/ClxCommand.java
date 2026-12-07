package clre20.customLootX.command;

import clre20.customLootX.config.Lang;

import clre20.customLootX.CustomLootX;
import clre20.customLootX.gui.wizard.WizardContext;
import clre20.customLootX.gui.wizard.vault.VaultWizardContext;
import clre20.customLootX.gui.wizard.vault.VaultWizardStep1Gui;
import clre20.customLootX.gui.wizard.spawner.SpawnerWizardContext;
import clre20.customLootX.gui.wizard.spawner.SpawnerWizardStep1Gui;
import clre20.customLootX.model.LootTemplate;
import clre20.customLootX.model.VaultTemplate;
import clre20.customLootX.model.SpawnerTemplate;
import clre20.customLootX.util.PermissionUtil;
import clre20.customLootX.util.TemplateFolders;
import clre20.customLootX.util.TemplateIndex;
import clre20.customLootX.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class ClxCommand implements CommandExecutor, TabCompleter {

    private final CustomLootX plugin;

    public ClxCommand(CustomLootX plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        // 版本與檢查更新：獨立的權限節點
        if (args.length > 0 && args[0].equalsIgnoreCase("version")) {
            handleVersion(sender);
            return true;
        }

        // 其餘指令只能由 OP 等級 2 以上（含）或具備 customlootx.admin 權限的管理者執行
        if (!PermissionUtil.hasAdminPermission(sender)) {
            plugin.getConfigManager().send(sender, "no-permission");
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendHelp(sender, label);
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "create" -> handleCreate(sender, label, args);
            case "give" -> handleGive(sender, label, args);
            case "key" -> handleKey(sender, label, args);
            case "edit" -> handleEdit(sender, label, args);
            case "list" -> handleList(sender, label, args);
            case "delete" -> handleDelete(sender, label, args);
            case "reload" -> handleReload(sender, label);
            case "checklimit" -> handleCheckLimit(sender, label, args);
            case "resetlimit" -> handleResetLimit(sender, label, args);
            case "chestreset" -> handleChestReset(sender, label, args);
            default -> sendHelp(sender, label);
        }

        return true;
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.header", null));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.create", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.give", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.key", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.edit", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.list", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.delete", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.reload", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.checklimit", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.resetlimit", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.chestreset", null, "%label%", label));
        sender.sendMessage(plugin.getConfigManager().getComponent("commands.help.footer", null));
    }

    /**
     * /clx create <suspicious|vault|spawner> [ominous|normal]
     */
    private void handleCreate(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.getConfigManager().send(sender, "only-player");
            return;
        }

        if (args.length < 2) {
            plugin.getConfigManager().send(player, "create-usage", "%label%", label);
            return;
        }

        String category = args[1].toLowerCase();
        if (category.equals("chest")) {
            giveOrDrop(player, plugin.getItemManager().createBlankChestItem());
            plugin.getConfigManager().sendRaw(player, Lang.t("chest.msg.created"));
            plugin.getConfigManager().playSound(player, "success");
            plugin.getConfigManager().log("cmd-create-chest", "%player%", player.getName(), "%label%", label);
        } else if (category.equals("spawner")) {
            boolean ominous = (args.length >= 3 && args[2].equalsIgnoreCase("ominous"));
            ItemStack item = plugin.getItemManager().createBlankSpawnerItem(ominous);
            player.getInventory().addItem(item);
            String typeName = Lang.t("text.clx-command.handle-create.m1");
            plugin.getConfigManager().send(player, "spawner-template-created",
                    "%type%", typeName,
                    "%類型%", typeName,
                    "%類型(中文)%", typeName);
            plugin.getConfigManager().playSound(player, "success");
            plugin.getConfigManager().log("cmd-create-spawner", "%player%", player.getName(), "%label%", label);
        } else if (category.equals("vault")) {
            boolean ominous = (args.length >= 3 && args[2].equalsIgnoreCase("ominous"));
            ItemStack item = plugin.getItemManager().createBlankVaultItem(ominous);
            player.getInventory().addItem(item);
            String typeName = Lang.t("text.clx-command.handle-create.m2");
            plugin.getConfigManager().send(player, "vault-template-created",
                    "%type%", typeName,
                    "%類型%", typeName,
                    "%類型(中文)%", typeName);
            plugin.getConfigManager().playSound(player, "success");
            plugin.getConfigManager().log("cmd-create-vault", "%player%", player.getName(), "%label%", label);
        } else if (category.equals("suspicious") || category.equals("sand") || category.equals("gravel")) {
            Material mat = category.equals("gravel") ? Material.SUSPICIOUS_GRAVEL : Material.SUSPICIOUS_SAND;
            ItemStack item = plugin.getItemManager().createBlankItem(mat);
            player.getInventory().addItem(item);
            String typeName = category.equals("gravel") ? Lang.t("text.clx-command.handle-create.m3") : (category.equals("sand") ? Lang.t("text.clx-command.handle-create.m4") : Lang.t("text.clx-command.handle-create.m5"));
            plugin.getConfigManager().send(player, "template-created",
                    "%type%", typeName,
                    "%類型%", typeName,
                    "%類型(中文)%", typeName);
            plugin.getConfigManager().playSound(player, "success");
            plugin.getConfigManager().log("cmd-create", "%player%", player.getName(), "%label%", label);
        } else {
            plugin.getConfigManager().send(player, "create-usage", "%label%", label);
        }
    }

    // ==========================================
    // 資料夾分類：配置名稱解析
    // ==========================================

    /** 單次給予數量上限 (36 格 x 64)，避免誤填超大數量造成卡頓 */
    private static final int MAX_GIVE_AMOUNT = 2304;

    private record Resolved(String name, int consumed) {
    }

    private TemplateIndex indexFor(String category) {
        return switch (category == null ? "" : category.toLowerCase()) {
            case "suspicious" -> plugin.getTemplateManager().getIndex();
            case "vault" -> plugin.getVaultTemplateManager().getIndex();
            case "spawner" -> plugin.getSpawnerTemplateManager().getIndex();
            case "chest" -> plugin.getChestTemplateManager().getIndex();
            default -> null;
        };
    }

    private static final String[] CATEGORIES = {"suspicious", "vault", "spawner", "chest"};

    /** 放進背包，滿了掉在腳邊 (原本放不下的部分會直接消失) */
    private static void giveOrDrop(Player target, ItemStack item) {
        target.getInventory().addItem(item).values()
                .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
    }

    /**
     * 從 args[i] 開始解析配置名稱：
     * 1. args[i] 是資料夾且 args[i+1] 是該資料夾內的配置 -> 使用兩個參數 (資料夾 名稱)
     * 2. args[i] 是配置名稱 -> 使用一個參數 (配置名稱全域唯一，在資料夾內的配置也能只打名稱)
     * 3. args[i] 寫成「資料夾/名稱」-> 使用一個參數
     */
    private Resolved resolve(TemplateIndex idx, String[] args, int i) {
        if (idx == null || i >= args.length) return null;
        String a = args[i];
        if (a.length() > 200) return null;
        if (i + 1 < args.length && idx.isFolder(a)) {
            String folder = idx.canonicalFolder(a);
            String n = args[i + 1].toLowerCase();
            String actual = idx.folderOf(n);
            if (folder != null && actual != null && actual.equalsIgnoreCase(folder)) {
                return new Resolved(n, 2);
            }
        }
        String n = a.toLowerCase();
        if (idx.contains(n)) {
            return new Resolved(n, 1);
        }
        int slash = a.lastIndexOf('/');
        if (slash > 0 && slash < a.length() - 1) {
            String folder = TemplateFolders.normalize(a.substring(0, slash));
            String name = a.substring(slash + 1).toLowerCase();
            String actual = idx.folderOf(name);
            if (folder != null && actual != null && actual.equalsIgnoreCase(folder)) {
                return new Resolved(name, 1);
            }
        }
        return null;
    }

    /** 找不到配置時顯示使用者輸入的內容 (資料夾 名稱 -> 資料夾/名稱) */
    private String describeInput(TemplateIndex idx, String[] args, int i) {
        if (i >= args.length) return "";
        if (idx != null && i + 1 < args.length && idx.isFolder(args[i])) {
            return TemplateFolders.join(idx.canonicalFolder(args[i]), args[i + 1]);
        }
        return args[i];
    }

    private static int parseAmount(String s) {
        int v = Integer.parseInt(s);
        return Math.max(1, Math.min(MAX_GIVE_AMOUNT, v));
    }

    /**
     * 不連線 Mojang 的離線玩家查詢：線上玩家 -> 伺服器快取；都沒有則回傳 null
     */
    private org.bukkit.OfflinePlayer findPlayerNoLookup(String name) {
        if (name == null || name.isEmpty() || name.length() > 16) return null;
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        return Bukkit.getOfflinePlayerIfCached(name);
    }

    /**
     * 解析 [給誰] [數量]：回傳 null 代表已送出錯誤訊息
     */
    private Object[] parseTargetAndAmount(CommandSender sender, String label, String[] args, int i, String consoleUsageKey) {
        Player target;
        int amount = 1;
        if (i >= args.length) {
            if (sender instanceof Player p) {
                target = p;
            } else {
                plugin.getConfigManager().send(sender, consoleUsageKey, "%label%", label);
                return null;
            }
        } else {
            Player maybePlayer = Bukkit.getPlayerExact(args[i]);
            if (maybePlayer != null) {
                target = maybePlayer;
                if (i + 1 < args.length) {
                    try {
                        amount = parseAmount(args[i + 1]);
                    } catch (NumberFormatException ignored) {
                    }
                }
            } else if (sender instanceof Player p) {
                target = p;
                try {
                    amount = parseAmount(args[i]);
                } catch (NumberFormatException e) {
                    plugin.getConfigManager().send(sender, "player-not-found", "%player%", args[i]);
                    return null;
                }
            } else {
                plugin.getConfigManager().send(sender, "player-not-found", "%player%", args[i]);
                return null;
            }
        }
        return new Object[]{target, amount};
    }

    /**
     * /clx give <suspicious|vault|spawner> [資料夾] <名稱> [給誰] [數量]
     */
    private void handleGive(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            plugin.getConfigManager().send(sender, "give-usage", "%label%", label);
            return;
        }

        String category = args[1].toLowerCase();
        TemplateIndex idx = indexFor(category);
        int nameIndex = 2;
        if (idx == null) {
            // 容錯機制：未輸入分類時，依序嘗試比對各類型的配置名稱
            for (String c : CATEGORIES) {
                if (resolve(indexFor(c), args, 1) != null) {
                    category = c;
                    idx = indexFor(c);
                    nameIndex = 1;
                    break;
                }
            }
            if (idx == null) {
                plugin.getConfigManager().send(sender, "give-usage", "%label%", label);
                return;
            }
        }

        Resolved r = resolve(idx, args, nameIndex);
        if (r == null) {
            plugin.getConfigManager().send(sender, "template-not-found", "%name%", describeInput(idx, args, nameIndex));
            return;
        }
        String name = r.name();
        Object[] ta = parseTargetAndAmount(sender, label, args, nameIndex + r.consumed(), "give-console-target-required");
        if (ta == null) return;
        Player target = (Player) ta[0];
        int amount = (Integer) ta[1];

        ItemStack item;
        switch (category) {
            case "chest" -> {
                clre20.customLootX.model.ChestTemplate template = plugin.getChestTemplateManager().getTemplate(name);
                if (template == null) {
                    plugin.getConfigManager().send(sender, "template-not-found", "%name%", name);
                    return;
                }
                item = plugin.getItemManager().createTemplateChestItem(template, amount);
            }
            case "spawner" -> {
                SpawnerTemplate template = plugin.getSpawnerTemplateManager().getTemplate(name);
                if (template == null) {
                    plugin.getConfigManager().send(sender, "template-not-found", "%name%", name);
                    return;
                }
                item = plugin.getItemManager().createTemplateSpawnerItem(template, amount);
            }
            case "vault" -> {
                VaultTemplate template = plugin.getVaultTemplateManager().getTemplate(name);
                if (template == null) {
                    plugin.getConfigManager().send(sender, "template-not-found", "%name%", name);
                    return;
                }
                item = plugin.getItemManager().createTemplateVaultItem(template, amount);
            }
            default -> {
                LootTemplate template = plugin.getTemplateManager().getTemplate(name);
                if (template == null) {
                    plugin.getConfigManager().send(sender, "template-not-found", "%name%", name);
                    return;
                }
                item = plugin.getItemManager().createTemplateItem(template, amount);
            }
        }

        giveOrDrop(target, item);
        String path = idx.pathOf(name);

        plugin.getConfigManager().send(sender, "give-success", "%player%", target.getName(), "%amount%", amount, "%name%", path);
        if (!sender.equals(target)) {
            plugin.getConfigManager().send(target, "receive-success", "%amount%", amount, "%name%", path);
        }
        if (sender.equals(target)) {
            plugin.getConfigManager().send(sender, "give-self-tip");
        }

        plugin.getConfigManager().log("cmd-give", "%sender%", sender.getName(), "%label%", label, "%target%", target.getName(), "%name%", path, "%amount%", amount);
    }

    /**
     * /clx key [資料夾] <寶庫名稱> [給誰] [數量]
     */
    private void handleKey(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            plugin.getConfigManager().send(sender, "cmd-key-usage", "%label%", label);
            return;
        }

        // /clx key chest [資料夾] <箱子名稱> [給誰] [數量]
        if (args[1].equalsIgnoreCase("chest") && args.length >= 3) {
            TemplateIndex cIdx = plugin.getChestTemplateManager().getIndex();
            Resolved cr = resolve(cIdx, args, 2);
            clre20.customLootX.model.ChestTemplate ct = cr == null ? null : plugin.getChestTemplateManager().getTemplate(cr.name());
            if (ct == null) {
                plugin.getConfigManager().send(sender, "template-not-found", "%name%", describeInput(cIdx, args, 2));
                return;
            }
            Object[] cta = parseTargetAndAmount(sender, label, args, 2 + cr.consumed(), "give-console-target-required");
            if (cta == null) return;
            Player ctarget = (Player) cta[0];
            int camount = (Integer) cta[1];
            ItemStack ckey = ct.getKeyItem();
            ckey.setAmount(1);
            camount = Math.min(camount, Math.max(1, ckey.getMaxStackSize()) * 36);
            for (int left = camount; left > 0; ) {
                ItemStack part = ckey.clone();
                int n = Math.min(left, Math.max(1, part.getMaxStackSize()));
                part.setAmount(n);
                giveOrDrop(ctarget, part);
                left -= n;
            }
            String cname = cIdx.pathOf(cr.name());
            plugin.getConfigManager().send(sender, "cmd-key-give", "%player%", ctarget.getName(), "%amount%", camount, "%name%", cname);
            if (!sender.equals(ctarget)) {
                plugin.getConfigManager().send(ctarget, "cmd-key-receive", "%amount%", camount, "%name%", cname);
            }
            plugin.getConfigManager().playSound(ctarget, "success");
            plugin.getConfigManager().log("cmd-key", "%sender%", sender.getName(), "%label%", label, "%target%", ctarget.getName(), "%name%", cname, "%amount%", camount);
            return;
        }

        TemplateIndex idx = plugin.getVaultTemplateManager().getIndex();
        Resolved r = resolve(idx, args, 1);
        clre20.customLootX.model.VaultTemplate template = r == null ? null : plugin.getVaultTemplateManager().getTemplate(r.name());
        if (template == null) {
            plugin.getConfigManager().send(sender, "template-not-found", "%name%", describeInput(idx, args, 1));
            if (sender instanceof Player p) {
                plugin.getConfigManager().playSound(p, "error");
            }
            return;
        }
        String name = idx.pathOf(r.name());

        Object[] ta = parseTargetAndAmount(sender, label, args, 1 + r.consumed(), "give-console-target-required");
        if (ta == null) return;
        Player target = (Player) ta[0];
        int amount = (Integer) ta[1];

        ItemStack key = template.getKeyItem();
        if (key == null) {
            key = new ItemStack(template.isOminous() ? Material.OMINOUS_TRIAL_KEY : Material.TRIAL_KEY);
        }
        // 依最大堆疊分批給予，放不下的掉在腳邊 (最多一整個背包，避免不可堆疊的鑰匙掉出上千個實體)
        amount = Math.min(amount, Math.max(1, key.getMaxStackSize()) * 36);
        for (int left = amount; left > 0; ) {
            ItemStack part = key.clone();
            int n = Math.min(left, Math.max(1, part.getMaxStackSize()));
            part.setAmount(n);
            giveOrDrop(target, part);
            left -= n;
        }

        plugin.getConfigManager().send(sender, "cmd-key-give", "%player%", target.getName(), "%amount%", amount, "%name%", name);
        if (!sender.equals(target)) {
            plugin.getConfigManager().send(target, "cmd-key-receive", "%amount%", amount, "%name%", name);
        }
        plugin.getConfigManager().playSound(target, "success");
        plugin.getConfigManager().log("cmd-key", "%sender%", sender.getName(), "%label%", label, "%target%", target.getName(), "%name%", name, "%amount%", amount);
    }

    /**
     * /clx edit <suspicious|vault> <名稱>
     */
    private void handleEdit(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.getConfigManager().send(sender, "only-player");
            return;
        }

        if (args.length < 3) {
            plugin.getConfigManager().send(player, "edit-usage", "%label%", label);
            return;
        }

        String category = args[1].toLowerCase();
        TemplateIndex editIdx = indexFor(category);
        Resolved editResolved = resolve(editIdx, args, 2);
        // 找不到時保留原輸入，交由下方各類型分支顯示「找不到配置」
        String name = editResolved != null ? editResolved.name() : describeInput(editIdx, args, 2).toLowerCase();

        if (category.equals("chest")) {
            clre20.customLootX.model.ChestTemplate template = plugin.getChestTemplateManager().getTemplate(name);
            if (template == null) {
                plugin.getConfigManager().send(player, "template-not-found", "%name%", name);
                plugin.getConfigManager().playSound(player, "error");
                return;
            }
            clre20.customLootX.model.DraftSession draft = plugin.getDraftManager().findDraftByOriginalName(clre20.customLootX.model.DraftType.CHEST, template.getName());
            clre20.customLootX.gui.wizard.chest.ChestWizardContext ctx;
            if (draft != null && draft.getTemplateData() instanceof clre20.customLootX.model.ChestTemplate dt) {
                ctx = new clre20.customLootX.gui.wizard.chest.ChestWizardContext(plugin, player, dt, null, true, template.getName(), draft.getDraftId(), true);
                plugin.getConfigManager().send(player, "draft-loaded");
            } else {
                ctx = new clre20.customLootX.gui.wizard.chest.ChestWizardContext(plugin, player, template.cloneTemplate(), null, true, template.getName(), null, false);
            }
            new clre20.customLootX.gui.wizard.chest.ChestWizardStep1Gui(ctx).open();
            plugin.getConfigManager().playSound(player, "click");
            plugin.getConfigManager().log("cmd-edit-chest", "%player%", player.getName(), "%label%", label, "%name%", template.getName());
        } else if (category.equals("spawner")) {
            SpawnerTemplate template = plugin.getSpawnerTemplateManager().getTemplate(name);
            if (template == null) {
                plugin.getConfigManager().send(player, "template-not-found", "%name%", name);
                plugin.getConfigManager().playSound(player, "error");
                return;
            }

            clre20.customLootX.model.DraftSession draft = plugin.getDraftManager().findDraftByOriginalName(clre20.customLootX.model.DraftType.SPAWNER, name);
            SpawnerWizardContext context;
            if (draft != null && draft.getTemplateData() instanceof SpawnerTemplate dt) {
                context = new SpawnerWizardContext(plugin, player, dt, null, true, name, draft.getDraftId(), true);
                plugin.getConfigManager().send(player, "draft-loaded");
            } else {
                context = new SpawnerWizardContext(plugin, player, template.cloneTemplate(), null, true, name, null, false);
            }
            new SpawnerWizardStep1Gui(context).open();
            plugin.getConfigManager().playSound(player, "click");
            plugin.getConfigManager().log("cmd-edit-spawner", "%player%", player.getName(), "%label%", label, "%name%", name);
        } else if (category.equals("vault")) {
            VaultTemplate template = plugin.getVaultTemplateManager().getTemplate(name);
            if (template == null) {
                plugin.getConfigManager().send(player, "template-not-found", "%name%", name);
                plugin.getConfigManager().playSound(player, "error");
                return;
            }

            clre20.customLootX.model.DraftSession draft = plugin.getDraftManager().findDraftByOriginalName(clre20.customLootX.model.DraftType.VAULT, name);
            VaultWizardContext context;
            if (draft != null && draft.getTemplateData() instanceof VaultTemplate vt) {
                context = new VaultWizardContext(plugin, player, vt, null, true, name, draft.getDraftId(), true);
                plugin.getConfigManager().send(player, "draft-loaded");
            } else {
                context = new VaultWizardContext(plugin, player, template.cloneTemplate(), null, true, name, null, false);
            }
            new VaultWizardStep1Gui(context).open();
            plugin.getConfigManager().playSound(player, "click");
            plugin.getConfigManager().log("cmd-edit-vault", "%player%", player.getName(), "%label%", label, "%name%", name);
        } else if (category.equals("suspicious")) {
            LootTemplate template = plugin.getTemplateManager().getTemplate(name);
            if (template == null) {
                plugin.getConfigManager().send(player, "template-not-found", "%name%", name);
                plugin.getConfigManager().playSound(player, "error");
                return;
            }

            clre20.customLootX.model.DraftSession draft = plugin.getDraftManager().findDraftByOriginalName(clre20.customLootX.model.DraftType.SUSPICIOUS, name);
            WizardContext context;
            if (draft != null && draft.getTemplateData() instanceof LootTemplate lt) {
                context = new WizardContext(plugin, player, lt, false, null, draft.getDraftId(), true);
                plugin.getConfigManager().send(player, "draft-loaded");
            } else {
                context = new WizardContext(plugin, player, template.cloneTemplate(), false, null, null, false);
            }
            context.openStep1();
            plugin.getConfigManager().playSound(player, "click");
            plugin.getConfigManager().log("cmd-edit", "%player%", player.getName(), "%label%", label, "%name%", name);
        } else {
            plugin.getConfigManager().send(player, "edit-usage", "%label%", label);
        }
    }

    /**
     * /clx list [suspicious|vault|spawner] [資料夾]
     * <p>
     * 不指定類型：顯示各類型的數量與第一層資料夾 (配置數量多時不洗版)
     * 指定類型：顯示該層的子資料夾 (含數量) 與直接放在該層的配置
     */
    private void handleList(CommandSender sender, String label, String[] args) {
        String filter = (args.length >= 2) ? args[1].toLowerCase() : "all";
        TemplateIndex idx = indexFor(filter);
        if (idx == null && !filter.equals("all")) {
            sender.sendMessage(TextUtil.parse(plugin.getConfigManager().getPrefix()
                    + plugin.getConfigManager().getText("commands.list.usage", null, "%label%", label)));
            return;
        }

        sender.sendMessage(plugin.getConfigManager().getComponent("commands.list.header", null));

        if (idx == null) {
            for (String c : CATEGORIES) {
                TemplateIndex ti = indexFor(c);
                sender.sendMessage(TextUtil.parse(plugin.getConfigManager().getText("commands.list.type-summary", null,
                        "%type%", typeTitle(c), "%count%", ti.size(), "%folders%", ti.folders().size(), "%label%", label, "%key%", c)));
                for (String f : ti.childFolders("")) {
                    sender.sendMessage(TextUtil.parse(plugin.getConfigManager().getText("commands.list.folder-line", null, "%folder%", f, "%count%", ti.countUnder(f))));
                }
            }
            sender.sendMessage(plugin.getConfigManager().getComponent("commands.list.footer", null));
            return;
        }

        String folder = "";
        if (args.length >= 3) {
            folder = idx.canonicalFolder(args[2]);
            if (folder == null || (!folder.isEmpty() && !idx.isFolder(folder))) {
                sender.sendMessage(TextUtil.parse(plugin.getConfigManager().getPrefix()
                        + plugin.getConfigManager().getText("commands.list.folder-not-found", null, "%folder%", args[2])));
                return;
            }
        }

        String location = folder.isEmpty()
                ? plugin.getConfigManager().getText("commands.list.root", null)
                : folder + "/";
        sender.sendMessage(TextUtil.parse(plugin.getConfigManager().getText("commands.list.type-header", null, "%type%", typeTitle(filter), "%location%", location)));

        List<String> subFolders = idx.childFolders(folder);
        List<String> names = idx.namesIn(folder);
        if (subFolders.isEmpty() && names.isEmpty()) {
            sender.sendMessage(TextUtil.parse(plugin.getConfigManager().getText("commands.list.empty-folder", null)));
        }
        for (String f : subFolders) {
            sender.sendMessage(TextUtil.parse(plugin.getConfigManager().getText("commands.list.folder-line", null, "%folder%", f, "%count%", idx.countUnder(f))));
        }
        for (String n : names) {
            String line = describeTemplate(filter, n);
            if (line != null) sender.sendMessage(TextUtil.parse(line));
        }

        sender.sendMessage(plugin.getConfigManager().getComponent("commands.list.footer", null));
    }

    private String typeTitle(String category) {
        return switch (category) {
            case "suspicious" -> plugin.getConfigManager().getText("commands.list.title-suspicious", null);
            case "vault" -> plugin.getConfigManager().getText("commands.list.title-vault", null);
            case "chest" -> plugin.getConfigManager().getText("commands.list.title-chest", null);
            default -> plugin.getConfigManager().getText("commands.list.title-spawner", null);
        };
    }

    private String describeTemplate(String category, String name) {
        try {
            return describeTemplateUnsafe(category, name);
        } catch (java.util.IllegalFormatException e) {
            // messages.yml 被改成不合法的格式字串時不讓指令整個失敗
            return name;
        }
    }

    private String describeTemplateUnsafe(String category, String name) {
        switch (category) {
            case "chest" -> {
                clre20.customLootX.model.ChestTemplate ct = plugin.getChestTemplateManager().getTemplate(name);
                if (ct == null) return null;
                return Lang.t("chest.list-line", "name", ct.getName(),
                        "container", TextUtil.getItemName(new ItemStack(ct.getMaterial())),
                        "size", ct.getSize(),
                        "distribution", ct.getDistribution().getDisplay(),
                        "refill", ct.getRefillMode().getDisplay(ct.getDistribution()),
                        "count", ct.getAllLoot().size());
            }
            case "suspicious" -> {
                LootTemplate t = plugin.getTemplateManager().getTemplate(name);
                if (t == null) return null;
                String typeStr = (t.getType() == Material.SUSPICIOUS_SAND) ? Lang.t("text.clx-command.describe-template.m1") : Lang.t("text.clx-command.describe-template.m2");
                String resetStr = t.isResetEnabled() ? (Lang.t("text.clx-command.describe-template.m3", "reset-seconds", TextUtil.formatTimeSeconds(t.getResetSeconds()))) : Lang.t("text.clx-command.describe-template.m4");
                return String.format(Lang.t("text.clx-command.describe-template.m5"),
                        t.getName(), typeStr, resetStr, t.getItems().size());
            }
            case "vault" -> {
                VaultTemplate vt = plugin.getVaultTemplateManager().getTemplate(name);
                if (vt == null) return null;
                String typeStr = vt.isOminous() ? Lang.t("text.clx-command.describe-template.m6") : Lang.t("text.clx-command.describe-template.m7");
                String timeStr = (vt.getCooldownMode() == clre20.customLootX.model.VaultCooldownMode.ONCE_PER_PLAYER)
                        ? ""
                        : (": " + TextUtil.formatTimeSeconds(vt.getCooldownSeconds()));
                String modeStr = Lang.t("text.clx-command.describe-template.m8", "display", vt.getCooldownMode().getDisplay(), "time-str", timeStr);
                return String.format(Lang.t("text.clx-command.describe-template.m9"),
                        vt.getName(), typeStr, modeStr, vt.getRollCount(), vt.getItems().size());
            }
            default -> {
                SpawnerTemplate st = plugin.getSpawnerTemplateManager().getTemplate(name);
                if (st == null) return null;
                String typeStr = st.isOminous() ? Lang.t("text.clx-command.describe-template.m10") : Lang.t("text.clx-command.describe-template.m11");
                String mobStr = (st.getMobPool().size() > 1)
                        ? (Lang.t("text.clx-command.describe-template.m12", "mob-pool", st.getMobPool().size()))
                        : (Lang.t("text.clx-command.describe-template.m13", "display-name", (st.getMobPool().isEmpty() ? TextUtil.getMobDisplayName(st.getSpawnedType()) : st.getMobPool().get(0).getDisplayName())));
                String timeStr = (st.getCooldownMode() == clre20.customLootX.model.VaultCooldownMode.ONCE_PER_PLAYER)
                        ? ""
                        : (": " + TextUtil.formatTimeSeconds(st.getCooldownSeconds()));
                String modeStr = Lang.t("text.clx-command.describe-template.m14", "display", st.getCooldownMode().getDisplay(), "time-str", timeStr);
                return String.format(Lang.t("text.clx-command.describe-template.m15"),
                        st.getName(), typeStr, mobStr, modeStr, st.getTotalMobs(), st.getRollCount(), st.getRewards().size());
            }
        }
    }

    /**
     * /clx delete <suspicious|vault|spawner> <名稱>
     */
    private void handleDelete(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            plugin.getConfigManager().send(sender, "delete-usage", "%label%", label);
            return;
        }

        String category = args[1].toLowerCase();
        TemplateIndex delIdx = indexFor(category);
        if (delIdx == null) {
            plugin.getConfigManager().send(sender, "delete-usage", "%label%", label);
            return;
        }
        Resolved delResolved = resolve(delIdx, args, 2);
        if (delResolved == null) {
            plugin.getConfigManager().send(sender, "template-not-found", "%name%", describeInput(delIdx, args, 2));
            return;
        }
        // 訊息顯示「資料夾/名稱」；實際刪除仍用名稱
        sendDelete(sender, label, category, delResolved.name(), delIdx.pathOf(delResolved.name()));
    }

    private void sendDelete(CommandSender sender, String label, String category, String name, String path) {
        boolean ok = switch (category) {
            case "spawner" -> plugin.getSpawnerTemplateManager().deleteTemplate(name);
            case "vault" -> plugin.getVaultTemplateManager().deleteTemplate(name);
            case "chest" -> plugin.getChestTemplateManager().deleteTemplate(name);
            default -> plugin.getTemplateManager().deleteTemplate(name);
        };
        if (ok) {
            plugin.getConfigManager().send(sender, "template-deleted", "%name%", path);
            String logKey = switch (category) {
                case "spawner" -> "cmd-delete-spawner";
                case "vault" -> "cmd-delete-vault";
                case "chest" -> "cmd-delete-chest";
                default -> "cmd-delete";
            };
            plugin.getConfigManager().log(logKey, "%sender%", sender.getName(), "%label%", label, "%name%", path);
        } else {
            plugin.getConfigManager().send(sender, "template-not-found", "%name%", path);
        }
    }

    private final java.util.concurrent.atomic.AtomicBoolean reloading = new java.util.concurrent.atomic.AtomicBoolean(false);

    /**
     * 重載：設定檔在主執行緒讀取；數百個配置檔改在背景平行讀取，讀完再回主執行緒一次替換，不會造成 TPS 尖峰
     */
    private void handleReload(CommandSender sender, String label) {
        if (!reloading.compareAndSet(false, true)) {
            plugin.getConfigManager().send(sender, "reload-in-progress");
            return;
        }
        plugin.getConfigManager().load();
        // 先把記憶體中尚未落盤的計數寫入 (背景存檔有最多 30 秒延遲)，再重新讀取，避免重載時遺失最新出貨紀錄
        plugin.getLootLimitManager().save(true);
        plugin.getLootLimitManager().load();
        plugin.getConfigManager().send(sender, "reload-started");
        long start = System.currentTimeMillis();
        final int modSus = plugin.getTemplateManager().getModCount();
        final int modVault = plugin.getVaultTemplateManager().getModCount();
        final int modSpawner = plugin.getSpawnerTemplateManager().getModCount();
        final int modChest = plugin.getChestTemplateManager().getModCount();
        try {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                java.util.List<clre20.customLootX.util.ParallelYamlLoader.Loaded> suspicious = null;
                java.util.List<clre20.customLootX.util.ParallelYamlLoader.Loaded> vault = null;
                java.util.List<clre20.customLootX.util.ParallelYamlLoader.Loaded> spawner = null;
                java.util.List<clre20.customLootX.util.ParallelYamlLoader.Loaded> chest = null;
                Throwable error = null;
                long readStart = System.nanoTime();
                try {
                    suspicious = plugin.getTemplateManager().readAll();
                    vault = plugin.getVaultTemplateManager().readAll();
                    spawner = plugin.getSpawnerTemplateManager().readAll();
                    chest = plugin.getChestTemplateManager().readAll();
                } catch (Throwable t) {
                    error = t;
                }
                final var fSus = suspicious;
                final var fVault = vault;
                final var fSpawner = spawner;
                final var fChest = chest;
                final Throwable fError = error;
                final long readMs = (System.nanoTime() - readStart) / 1_000_000L;
                if (!plugin.isEnabled()) {
                    reloading.set(false);
                    return;
                }
                Bukkit.getScheduler().runTask(plugin, () -> {
                    try {
                        if (fError != null) {
                            plugin.logError(Lang.t("text.clx-command.handle-reload.m1", "f-error", fError));
                            plugin.getConfigManager().send(sender, "save-failed");
                            return;
                        }
                        long applyStart = System.nanoTime();
                        // 背景讀取期間若有人透過精靈儲存或刪除配置，該類型改為同步重讀，確保不遺失剛存的內容
                        if (plugin.getTemplateManager().getModCount() == modSus) plugin.getTemplateManager().applyLoaded(fSus);
                        else plugin.getTemplateManager().loadAll();
                        if (plugin.getVaultTemplateManager().getModCount() == modVault) plugin.getVaultTemplateManager().applyLoaded(fVault);
                        else plugin.getVaultTemplateManager().loadAll();
                        if (plugin.getSpawnerTemplateManager().getModCount() == modSpawner) plugin.getSpawnerTemplateManager().applyLoaded(fSpawner);
                        else plugin.getSpawnerTemplateManager().loadAll();
                        if (plugin.getChestTemplateManager().getModCount() == modChest) plugin.getChestTemplateManager().applyLoaded(fChest);
                        else plugin.getChestTemplateManager().loadAll();
                        long applyMs = (System.nanoTime() - applyStart) / 1_000_000L;
                        plugin.getConfigManager().send(sender, "reload-success",
                                "%ms%", System.currentTimeMillis() - start,
                                "%read_ms%", readMs,
                                "%apply_ms%", applyMs);
                        plugin.getConfigManager().log("cmd-reload", "%sender%", sender.getName(), "%label%", label);
                    } finally {
                        reloading.set(false);
                    }
                });
            });
        } catch (Throwable t) {
            reloading.set(false);
            throw t;
        }
    }

    private void handleResetLimit(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.handle-reset-limit.m1", "prefix", plugin.getConfigManager().getPrefix(), "label", label)));
            sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.handle-reset-limit.m2")));
            sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.handle-reset-limit.m3")));
            sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.handle-reset-limit.m4")));
            return;
        }

        String targetArg = args[1];
        String mode = "all";
        String itemKeyword = null;

        if (args.length >= 3) {
            String m = args[2].toLowerCase();
            if (m.equals("total") || m.equals("lifetime") || m.equals("終生") || m.equals("個人")) {
                mode = "total";
                if (args.length >= 4) itemKeyword = args[3];
            } else if (m.equals("daily") || m.equals("day") || m.equals("每日") || m.equals("日")) {
                mode = "daily";
                if (args.length >= 4) itemKeyword = args[3];
            } else if (m.equals("all") || m.equals("全部")) {
                mode = "all";
                if (args.length >= 4) itemKeyword = args[3];
            } else {
                // 如果 args[2] 不是模式名稱，視為物品關鍵字，模式為預設 all
                itemKeyword = args[2];
            }
        }

        String modeDisplay = switch (mode) {
            case "total" -> Lang.t("text.clx-command.limit-mode.total");
            case "daily" -> Lang.t("text.clx-command.limit-mode.daily");
            default -> Lang.t("text.clx-command.limit-mode.all");
        };

        String itemDisplay = (itemKeyword != null) ? (Lang.t("text.clx-command.handle-reset-limit.m5", "item-keyword", itemKeyword)) : "";

        if (targetArg.equalsIgnoreCase("all")) {
            plugin.getLootLimitManager().resetAllLimits(mode, itemKeyword);
            sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.handle-reset-limit.m6", "prefix", plugin.getConfigManager().getPrefix(), "item-display", itemDisplay, "mode-display", modeDisplay)));
            plugin.getConfigManager().log("cmd-resetlimit-all", "%sender%", sender.getName(), "%mode%", mode, "%item%", (itemKeyword != null ? itemKeyword : "ALL"));
        } else {
            org.bukkit.OfflinePlayer target = findPlayerNoLookup(targetArg);
            if (target == null) {
                plugin.getConfigManager().send(sender, "player-not-found", "%player%", targetArg);
                return;
            }
            String targetName = target.getName() != null ? target.getName() : targetArg;
            plugin.getLootLimitManager().resetPlayerLimits(target.getUniqueId(), mode, itemKeyword);
            sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.handle-reset-limit.m7", "prefix", plugin.getConfigManager().getPrefix(), "target-name", targetName, "item-display", itemDisplay, "mode-display", modeDisplay)));
            plugin.getConfigManager().log("cmd-resetlimit-player", "%sender%", sender.getName(), "%target%", targetName, "%mode%", mode, "%item%", (itemKeyword != null ? itemKeyword : "ALL"));
        }
    }

    private void handleCheckLimit(CommandSender sender, String label, String[] args) {
        if (!PermissionUtil.hasAdminPermission(sender)) {
            plugin.getConfigManager().send(sender, "no-permission");
            return;
        }

        // 管理員查詢 (可查自己、指定玩家或 all 全服所有人)
        if (args.length >= 2) {
            String targetArg = args[1];
            if (targetArg.equalsIgnoreCase("all")) {
                // 管理員查全服所有人
                showAllPlayersLimits(sender);
                return;
            }
            // 管理員查指定玩家
            org.bukkit.OfflinePlayer target = findPlayerNoLookup(targetArg);
            if (target == null) {
                plugin.getConfigManager().send(sender, "player-not-found", "%player%", targetArg);
                return;
            }
            String targetName = target.getName() != null ? target.getName() : targetArg;
            showPlayerLimit(sender, targetName, target.getUniqueId(), true);
        } else {
            // 管理員未輸入參數：若為玩家顯示自己並提示管理員進階指令，若為控制台則提示用法
            if (sender instanceof Player player) {
                showPlayerLimit(sender, player.getName(), player.getUniqueId(), false);
                sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.handle-check-limit.m1", "label", label)));
            } else {
                sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.handle-check-limit.m2", "label", label)));
            }
        }
    }

    private void showPlayerLimit(CommandSender sender, String targetName, UUID targetUuid, boolean showAdminPrefix) {
        Map<String, Integer> counts = plugin.getLootLimitManager().getPlayerTodayCounts(targetUuid);
        Map<String, Integer> totalCounts = (plugin.getPlayerDataManager() != null)
                ? plugin.getPlayerDataManager().getPlayerData(targetUuid).getLootTotalCounts()
                : Collections.emptyMap();

        String headerTitle = showAdminPrefix ? (Lang.t("text.clx-command.show-player-limit.m1", "target-name", targetName)) : Lang.t("text.clx-command.show-player-limit.m2");
        sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-player-limit.m3", "header-title", headerTitle)));
        sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-player-limit.m4")));
        if (counts.isEmpty()) {
            sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-player-limit.m5")));
        } else {
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-player-limit.m6", "key", entry.getKey(), "value", entry.getValue())));
            }
        }
        if (!totalCounts.isEmpty()) {
            sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-player-limit.m7")));
            for (Map.Entry<String, Integer> entry : totalCounts.entrySet()) {
                sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-player-limit.m8", "key", entry.getKey(), "value", entry.getValue())));
            }
        }
        sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-player-limit.m9")));
    }

    private void showAllPlayersLimits(CommandSender sender) {
        Map<UUID, Map<String, Integer>> allData = plugin.getLootLimitManager().getAllPlayersTodayCounts();
        sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-all-players-limits.m1")));
        if (allData.isEmpty()) {
            sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-all-players-limits.m2")));
        } else {
            for (Map.Entry<UUID, Map<String, Integer>> entry : allData.entrySet()) {
                UUID u = entry.getKey();
                // 只查線上玩家與記憶體快取，不讀玩家檔、不連線
                String pName = plugin.getPlayerDataManager() != null
                        ? plugin.getPlayerDataManager().getPlayerName(u)
                        : u.toString();
                sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-all-players-limits.m3", "p-name", pName)));
                for (Map.Entry<String, Integer> itemEntry : entry.getValue().entrySet()) {
                    sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-all-players-limits.m4", "key", itemEntry.getKey(), "value", itemEntry.getValue())));
                }
            }
        }
        sender.sendMessage(TextUtil.parse(Lang.t("text.clx-command.show-all-players-limits.m5")));
    }

    /**
     * /clx chestreset [資料夾] <箱子名稱> [玩家]
     */
    private void handleChestReset(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            plugin.getConfigManager().sendRaw(sender, Lang.t("chest.msg.reset-usage", "label", label));
            return;
        }
        TemplateIndex idx = plugin.getChestTemplateManager().getIndex();
        Resolved r = resolve(idx, args, 1);
        clre20.customLootX.model.ChestTemplate t = r == null ? null : plugin.getChestTemplateManager().getTemplate(r.name());
        if (t == null) {
            plugin.getConfigManager().send(sender, "template-not-found", "%name%", describeInput(idx, args, 1));
            return;
        }
        int pi = 1 + r.consumed();
        UUID target = null;
        String targetName = null;
        if (pi < args.length) {
            org.bukkit.OfflinePlayer op = findPlayerNoLookup(args[pi]);
            if (op == null) {
                plugin.getConfigManager().send(sender, "player-not-found", "%player%", args[pi]);
                return;
            }
            if (t.getDistribution() != clre20.customLootX.model.ChestDistribution.PER_PLAYER) {
                plugin.getConfigManager().sendRaw(sender, Lang.t("chest.msg.reset-player-shared"));
                return;
            }
            target = op.getUniqueId();
            targetName = op.getName() != null ? op.getName() : args[pi];
        }
        int count = plugin.getChestTemplateManager().reset(t.getName(), target);
        if (target == null) {
            plugin.getConfigManager().sendRaw(sender, Lang.t("chest.msg.reset-all", "name", t.getName(), "count", count));
        } else {
            plugin.getConfigManager().sendRaw(sender, Lang.t("chest.msg.reset-player", "name", t.getName(), "count", count, "player", targetName));
        }
        plugin.getConfigManager().log("cmd-chestreset", "%sender%", sender.getName(), "%name%", t.getName(),
                "%target%", targetName == null ? "ALL" : targetName, "%count%", count);
    }

    private void handleVersion(CommandSender sender) {
        if (!sender.hasPermission("customlootx.version")) {
            plugin.getConfigManager().send(sender, "no-permission");
            return;
        }
        var checker = plugin.getUpdateChecker();
        sender.sendMessage(TextUtil.parse(Lang.t("text.version.current", "version", checker.currentVersion())));
        if (!plugin.getConfig().getBoolean("update-checker.check-on-startup", true)) {
            sender.sendMessage(TextUtil.parse(Lang.t("text.version.disabled")));
            return;
        }
        sender.sendMessage(TextUtil.parse(Lang.t("text.version.checking")));
        checker.check(r -> checker.report(sender, r));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!PermissionUtil.hasAdminPermission(sender)) {
            if (args.length == 1 && sender.hasPermission("customlootx.version")) {
                return filter(List.of("version"), args[0]);
            }
            return Collections.emptyList();
        }
        String last = args.length == 0 ? "" : args[args.length - 1];
        if (last.length() > 64) return Collections.emptyList();

        if (args.length == 1) {
            List<String> subs = new ArrayList<>(Arrays.asList("help", "create", "give", "key", "edit", "list", "delete", "reload", "checklimit", "resetlimit", "chestreset"));
            if (sender.hasPermission("customlootx.version")) subs.add("version");
            return filter(subs, args[0]);
        }

        String sub = args[0].toLowerCase();

        if (args.length == 2) {
            if (sub.equals("checklimit") || sub.equals("resetlimit")) {
                List<String> suggestions = new ArrayList<>();
                suggestions.add("all");
                suggestions.addAll(onlineNames());
                return filter(suggestions, args[1]);
            }
            if (sub.equals("key")) {
                List<String> s = new ArrayList<>(folderAndRootNames(plugin.getVaultTemplateManager().getIndex()));
                s.add("chest");
                return filter(s, args[1]);
            }
            if (sub.equals("chestreset")) {
                return filter(folderAndRootNames(plugin.getChestTemplateManager().getIndex()), args[1]);
            }
            if (sub.equals("create") || sub.equals("give") || sub.equals("edit") || sub.equals("delete") || sub.equals("list")) {
                return filter(Arrays.asList(CATEGORIES), args[1]);
            }
            return Collections.emptyList();
        }

        if (sub.equals("resetlimit")) {
            if (args.length == 3) {
                return filter(Arrays.asList("all", "total", "daily"), args[2]);
            }
            if (args.length == 4) {
                UUID targetUuid = null;
                if (!args[1].equalsIgnoreCase("all")) {
                    org.bukkit.OfflinePlayer op = findPlayerNoLookup(args[1]);
                    if (op == null) return Collections.emptyList();
                    targetUuid = op.getUniqueId();
                }
                return filter(new ArrayList<>(plugin.getLootLimitManager().getKnownItemKeys(targetUuid)), args[3]);
            }
            return Collections.emptyList();
        }

        if (sub.equals("create")) {
            String category = args[1].toLowerCase();
            if (args.length == 3 && (category.equals("spawner") || category.equals("vault"))) {
                return filter(Arrays.asList("normal", "ominous"), args[2]);
            }
            return Collections.emptyList();
        }

        if (sub.equals("list")) {
            TemplateIndex idx = indexFor(args[1]);
            if (args.length == 3 && idx != null) {
                return filter(idx.folders(), args[2]);
            }
            return Collections.emptyList();
        }

        if (sub.equals("key")) {
            // /clx key chest [資料夾] <名稱> [給誰] [數量]
            if (args[1].equalsIgnoreCase("chest")) {
                return completeNameThenTarget(plugin.getChestTemplateManager().getIndex(), args, 2, true);
            }
            // /clx key [資料夾] <名稱> [給誰] [數量]
            return completeNameThenTarget(plugin.getVaultTemplateManager().getIndex(), args, 1, true);
        }

        if (sub.equals("chestreset")) {
            // /clx chestreset [資料夾] <名稱> [玩家]
            TemplateIndex cIdx = plugin.getChestTemplateManager().getIndex();
            int pos = args.length - 1;
            if (pos == 2 && cIdx.isFolder(args[1])) {
                List<String> s = new ArrayList<>(cIdx.namesIn(cIdx.canonicalFolder(args[1])));
                if (cIdx.contains(args[1])) s.addAll(onlineNames());
                return filter(s, args[2]);
            }
            Resolved cr = resolve(cIdx, args, 1);
            if (cr != null && pos == 1 + cr.consumed()) {
                return filter(onlineNames(), args[pos]);
            }
            return Collections.emptyList();
        }

        if (sub.equals("give") || sub.equals("edit") || sub.equals("delete")) {
            TemplateIndex idx = indexFor(args[1]);
            if (idx == null) return Collections.emptyList();
            return completeNameThenTarget(idx, args, 2, sub.equals("give"));
        }

        return Collections.emptyList();
    }

    /**
     * 補全 [資料夾] <名稱> 之後接 [給誰] [數量]
     *
     * @param nameIndex 名稱 (或資料夾) 參數的位置
     */
    private List<String> completeNameThenTarget(TemplateIndex idx, String[] args, int nameIndex, boolean withTarget) {
        int pos = args.length - 1;
        String current = args[pos];
        if (pos == nameIndex) {
            return filter(folderAndRootNames(idx), current);
        }
        String first = args[nameIndex];
        boolean firstIsFolder = idx.isFolder(first);
        if (pos == nameIndex + 1) {
            List<String> suggestions = new ArrayList<>();
            if (firstIsFolder) {
                suggestions.addAll(idx.namesIn(idx.canonicalFolder(first)));
            }
            if (withTarget && (!firstIsFolder || idx.contains(first))) {
                suggestions.addAll(onlineNames());
                suggestions.addAll(Arrays.asList("1", "16", "64"));
            }
            return filter(suggestions, current);
        }
        if (!withTarget) return Collections.emptyList();
        Resolved r = resolve(idx, args, nameIndex);
        int targetIndex = nameIndex + (r != null ? r.consumed() : 1);
        if (pos == targetIndex) {
            List<String> suggestions = new ArrayList<>(onlineNames());
            suggestions.addAll(Arrays.asList("1", "16", "64"));
            return filter(suggestions, current);
        }
        if (pos == targetIndex + 1) {
            return filter(Arrays.asList("1", "16", "64"), current);
        }
        return Collections.emptyList();
    }

    private List<String> folderAndRootNames(TemplateIndex idx) {
        List<String> list = new ArrayList<>(idx.folders().size() + idx.namesIn("").size());
        list.addAll(idx.folders());
        list.addAll(idx.namesIn(""));
        return list;
    }

    private List<String> onlineNames() {
        List<String> names = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            names.add(p.getName());
        }
        return names;
    }

    private List<String> filter(List<String> list, String prefix) {
        String lower = prefix.toLowerCase();
        List<String> result = new ArrayList<>();
        for (String s : list) {
            if (s.toLowerCase().startsWith(lower)) {
                result.add(s);
                if (result.size() >= 200) break;
            }
        }
        return result;
    }
}
