package net.omegasmp.survivaladmin;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public class RoleCommand implements CommandExecutor, TabCompleter {

    private final AdminMC plugin;
    private final String action;

    public RoleCommand(AdminMC plugin, String action) {
        this.plugin = plugin;
        this.action = action;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.getConfigManager().msg("only-players"));
            return true;
        }

        if (!plugin.getRoleManager().isOwner(player)) {
            player.sendMessage(plugin.getConfigManager().msg("no-permission"));
            return true;
        }

        if (args.length < 1) {
            player.sendMessage(plugin.getConfigManager().msg("usage-role").replace("{action}", action));
            return true;
        }

        Player target = plugin.resolvePlayer(args[0]);
        if (target == null) {
            player.sendMessage(plugin.getConfigManager().msg("player-not-found").replace("{player}", args[0]));
            return true;
        }

        switch (action) {
            case "staff" -> {
                plugin.getRoleManager().setRole(target, "staff");
                player.sendMessage(plugin.getConfigManager().msg("role-given")
                        .replace("{player}", target.getName()).replace("{role}", "staff"));
                target.sendMessage(plugin.getConfigManager().msg("role-staff-given"));
            }
            case "unstaff" -> {
                plugin.getRoleManager().setRole(target, "user");
                player.sendMessage(plugin.getConfigManager().msg("role-removed")
                        .replace("{player}", target.getName()).replace("{role}", "staff"));
                target.sendMessage(plugin.getConfigManager().msg("role-staff-removed"));
            }
            case "owner" -> {
                plugin.getRoleManager().setRole(target, "owner");
                player.sendMessage(plugin.getConfigManager().msg("role-given")
                        .replace("{player}", target.getName()).replace("{role}", "owner"));
                target.sendMessage(plugin.getConfigManager().msg("role-owner-given"));
            }
            case "unowner" -> {
                plugin.getRoleManager().setRole(target, "user");
                player.sendMessage(plugin.getConfigManager().msg("role-removed")
                        .replace("{player}", target.getName()).replace("{role}", "owner"));
                target.sendMessage(plugin.getConfigManager().msg("role-owner-removed"));
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length != 1) return out;
        String prefix = args[0].toLowerCase();
        for (Player p : Bukkit.getOnlinePlayers()) {
            String role = plugin.getRoleManager().getRole(p);
            boolean match = switch (action) {
                case "staff", "owner" -> !"owner".equals(role) && !"staff".equals(role) == ("staff".equals(action) ? false : true);
                // staff: show non-staff; owner: show non-owners
                case "unstaff" -> "staff".equals(role);
                case "unowner" -> "owner".equals(role);
                default -> true;
            };
            // simplify: for grant commands show players who don't already have that role
            if (action.equals("staff") && "staff".equals(role)) match = false;
            if (action.equals("staff") && "owner".equals(role)) match = false;
            if (action.equals("owner") && "owner".equals(role)) match = false;
            if (action.equals("unstaff") && !"staff".equals(role)) match = false;
            if (action.equals("unowner") && !"owner".equals(role)) match = false;
            if (!match) continue;
            if (p.getName().toLowerCase().startsWith(prefix)) out.add(p.getName());
        }
        return out;
    }
}