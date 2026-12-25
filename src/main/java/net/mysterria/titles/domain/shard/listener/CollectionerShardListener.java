package net.mysterria.titles.domain.shard.listener;

import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.mysterria.titles.MysterriaTitles;
import net.mysterria.titles.api.event.TitleGrantedEvent;
import net.mysterria.titles.domain.shard.service.CollectionerShardService;
import net.mysterria.titles.domain.title.model.PlayerTitleData;
import net.mysterria.titles.integration.UnlimitedNameTagsHook;
import net.mysterria.titles.util.ChatLine;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

@RequiredArgsConstructor
public class CollectionerShardListener implements Listener {

    private final MysterriaTitles plugin;
    private final CollectionerShardService shardService;

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        if (!shardService.isShard(item)) return;

        event.setCancelled(true);
        Player player = event.getPlayer();

        PlayerTitleData data = plugin.getPlayerDataManager().getCached(player.getUniqueId());
        if (data == null) return;

        String titleId = shardService.titleId();
        if (data.hasUnlocked(titleId)) {
            ChatLine.INFO.send(player, Component.text("You already hold the Collectioner title. Put it on in ")
                    .append(ChatLine.command("/titles"), Component.text(".")));
            return;
        }

        int required = shardService.requiredCount();
        int have = shardService.count(player);

        if (have < required) {
            ChatLine.INFO.send(player, Component.text("You carry ")
                    .append(Component.text(have + " of " + required, ChatLine.VALUE),
                            Component.text(" Collectioner Shards. Collect them all to unlock the Collectioner title.")));
            return;
        }

        shardService.consume(player, required);
        data.unlock(titleId);
        UnlimitedNameTagsHook.refresh(player.getUniqueId());
        TitleGrantedEvent.fire(player.getUniqueId(), titleId, "shard");

        ChatLine.REWARD.send(player, Component.text("You assembled the full set and unlocked the Collectioner title! Put it on in ", ChatLine.SUCCESS)
                .append(ChatLine.command("/titles"), Component.text(".")));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
    }
}
