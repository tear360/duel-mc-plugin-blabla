package fr.duelplugin.commands;

import fr.duelplugin.DuelPlugin;
import fr.duelplugin.managers.DuelManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LeaveCommand implements CommandExecutor {

    private final DuelPlugin plugin;

    public LeaveCommand(DuelPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getLanguageManager().msgRaw(null, "command_only_players"));
            return true;
        }

        DuelManager.ActiveDuel duel = plugin.getDuelManager().getDuel(player.getUniqueId());
        if (duel == null) {
            player.sendMessage(plugin.getLanguageManager().msg(player, "leave_not_in_duel"));
            return true;
        }

        Player opponentPlayer = Bukkit.getPlayer(duel.getOpponent(player.getUniqueId()));

        plugin.getDuelManager().forfeit(player.getUniqueId());

        player.sendMessage(plugin.getLanguageManager().msg(player, "duel_leave_success"));
        if (opponentPlayer != null) {
            opponentPlayer.sendMessage(plugin.getLanguageManager().msg(opponentPlayer, "duel_leave_opponent_won", "%player%", player.getName()));
        }

        return true;
    }
}
