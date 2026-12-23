package net.mysterria.titles.domain.storage.listener;

import lombok.RequiredArgsConstructor;
import net.mysterria.titles.MysterriaTitles;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

@RequiredArgsConstructor
public class PlayerLifecycleListener implements Listener {

    private static final long ABANDONED_LOGIN_TICKS = 1200;

    private final MysterriaTitles plugin;

    // read on the login thread, so nothing on the main thread has to wait for the file right after the join
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        UUID uuid = event.getUniqueId();
        plugin.getPlayerDataManager().load(uuid).join();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (Bukkit.getPlayer(uuid) == null) plugin.getPlayerDataManager().unload(uuid, true);
        }, ABANDONED_LOGIN_TICKS);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        plugin.getPlayerDataManager().load(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        boolean flushOnQuit = plugin.getConfigManager().getSettings().isFlushOnQuit();
        plugin.getPlayerDataManager().unload(event.getPlayer().getUniqueId(), flushOnQuit);
        plugin.getTitleTestModeService().disable(event.getPlayer().getUniqueId());
    }
}
