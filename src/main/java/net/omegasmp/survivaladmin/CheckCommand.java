package net.omegasmp.survivaladmin;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class CheckCommand implements CommandExecutor, TabCompleter {

    private final AdminMC plugin;

    public CheckCommand(AdminMC plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean isConsole = !(sender instanceof Player);
        if (!isConsole) {
            Player p = (Player) sender;
            if (!plugin.getRoleManager().hasPermission(p, "survivaladmin.check")) {
                p.sendMessage(plugin.getConfigManager().msg("no-permission"));
                return true;
            }
        }
        if (args.length < 1) {
            sender.sendMessage(plugin.getConfigManager().msg("usage-check"));
            return true;
        }
        Player target = plugin.resolvePlayer(args[0]);
        if (target == null) {
            sender.sendMessage(plugin.getConfigManager().msg("player-not-found").replace("{player}", args[0]));
            return true;
        }
        if (!isConsole && target.equals(sender)) {
            ((Player) sender).sendMessage(plugin.getConfigManager().msg("cannot-self"));
            return true;
        }
        Player checker = isConsole ? null : (Player) sender;
        plugin.getAntiCheatManager().startCheck(target, checker);
        if (isConsole) {
            sender.sendMessage("[AdminMC] Check started for " + target.getName());
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(prefix)) out.add(p.getName());
            }
        }
        return out;
    }
}