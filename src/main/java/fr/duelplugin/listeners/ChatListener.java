package fr.duelplugin.listeners;

import fr.duelplugin.DuelPlugin;
import fr.duelplugin.models.Rank;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Chat handling for Paper's modern chat pipeline.
 *
 * <p>The legacy {@code AsyncPlayerChatEvent} is only bridged for compatibility on
 * modern Paper: cancelling it works, but changing its message/format is ignored.
 * Using {@link AsyncChatEvent} makes the mute check, the chat filter and the
 * rank/VIP formatting actually apply.</p>
 */
public class ChatListener implements Listener {

    private final DuelPlugin plugin;

    public ChatListener(DuelPlugin plugin) {
        this.plugin = plugin;
    }

    private Component legacy(String raw) {
        return LegacyComponentSerializer.legacySection().deserialize(raw);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = false)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();

        if (plugin.getBanManager().isMuted(player.getUniqueId())) {
            event.setCancelled(true);
            long remaining = plugin.getBanManager().getMuteRemaining(player.getUniqueId());
            String remainingStr = remaining == -1 ? "Permanent" : fr.duelplugin.managers.BanManager.formatDuration(remaining);
            player.sendMessage("§cYou are muted! Remaining time: §4" + remainingStr);
            return;
        }

        String rawMessage = LegacyComponentSerializer.legacySection().serialize(event.message());
        String filtered = plugin.getChatFilterManager().censor(rawMessage);
        Component filteredMessage = Component.text(filtered);
        event.message(filteredMessage);

        Rank rank = plugin.getRankManager().getRank(player.getUniqueId());
        if (rank == null) {
            event.renderer((source, sourceDisplayName, message, viewer) ->
                    Component.text("<").append(sourceDisplayName).append(Component.text("> ")).append(filteredMessage));
            return;
        }

        final Component prefix;
        if (rank == Rank.VIP) {
            String color = plugin.getVipManager().getNameColor(player.getUniqueId());
            if (color == null) color = "§d";
            String badge = plugin.getVipManager().getBadge(player.getUniqueId());
            String coloredName = plugin.colorize(color + player.getName());
            prefix = legacy(plugin.colorize(color + badge + " ") + coloredName + plugin.colorize("&7: "));
        } else {
            String coloredName = "§f" + player.getName();
            prefix = legacy(plugin.colorize(rank.getTag() + " " + coloredName + plugin.colorize("&7: ")));
        }

        event.renderer((source, sourceDisplayName, message, viewer) -> prefix.append(filteredMessage));
    }
}
