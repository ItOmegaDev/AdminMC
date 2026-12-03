package net.omegasmp.survivaladmin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class HelpCommand implements CommandExecutor, org.bukkit.command.TabCompleter {

    private final AdminMC plugin;

    public HelpCommand(AdminMC plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(plugin.getConfigManager().msg("only-players"));
            return true;
        }
        Player player = (Player) sender;
        if (!plugin.getRoleManager().isStaff(player)) {
            player.sendMessage(plugin.getConfigManager().msg("no-permission"));
            return true;
        }

        player.sendMessage(plugin.getConfigManager().msg("help-header"));
        player.sendMessage("§7/staff <player> §f- grant Staff role");
        player.sendMessage("§7/unstaff <player> §f- remove Staff role");
        player.sendMessage("§7/owner <player> §f- grant Owner role");
        player.sendMessage("§7/unowner <player> §f- remove Owner role");
        player.sendMessage("§7/gm <0-3> [player] §f- change gamemode");
        player.sendMessage("§7/time <day|night|number> §f- change time");
        player.sendMessage("§7/weather <clear|rain|thunder> §f- change weather");
        player.sendMessage("§7/inv <player> §f- view inventory");
        player.sendMessage("§7/getoff <player> <time> [reason] §f- ban player");
        player.sendMessage("§7/kick <player> [reason] §f- kick player");
        player.sendMessage("§7/mute <player> [time] [reason] §f- mute player");
        player.sendMessage("§7/unmute <player> §f- unmute player");
        player.sendMessage("§7/freeze <player> §f- freeze player");
        player.sendMessage("§7/unfreeze <player> §f- unfreeze player");
        player.sendMessage("§7/clearchat §f- clear chat");
        player.sendMessage("§7/warn <player> <reason> §f- warn player");
        player.sendMessage("§7/invis §f- toggle invisibility");
        player.sendMessage("§7/check <player> §f- anti-cheat check");
        player.sendMessage("§7/sudo <player> <command> §f- execute as player");
        player.sendMessage("§7/list §f- show online players");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return Collections.emptyList();
    }
}