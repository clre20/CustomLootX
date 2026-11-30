package clre20.customLootX.listener;

import clre20.customLootX.CustomLootX;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

/** 有新版本時，具備 customlootx.version 權限的玩家登入 3 秒後收到提醒（有 HttpHub 時由它提醒）。 */
public final class UpdateJoinListener implements Listener {

    private final CustomLootX plugin;

    public UpdateJoinListener(CustomLootX plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("customlootx.version") || plugin.httpHubEnabled()
                || !plugin.getConfig().getBoolean("update-checker.check-on-startup", true)
                || !plugin.getConfig().getBoolean("update-checker.notify-on-join", true)) {
            return;
        }
        UUID id = player.getUniqueId();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (Bukkit.getPlayer(id) == null) return;
            plugin.getUpdateChecker().check(r -> {
                Player p = Bukkit.getPlayer(id);
                if (p != null && r.success() && r.newer()) plugin.getUpdateChecker().report(p, r);
            });
        }, 60L);
    }
}
