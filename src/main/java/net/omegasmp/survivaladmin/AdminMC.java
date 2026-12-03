package net.omegasmp.survivaladmin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * AdminMC - Professional administration plugin for Minecraft Survival servers.
 *
 * Features:
 * - Role-based access control (user, staff, owner) with permission inheritance
 * - UUID-based role storage (immune to name changes)
 * - Atomic file writes (crash-safe)
 * - Granular permissions (survivaladmin.kick, survivaladmin.ban, etc.)
 * - Namespace/alias bypass prevention
 * - Command blocking for regular users
 * - Custom messages (join, quit, death, kill)
 * - Admin commands: gamemode, time, weather, invsee, getoff, vanish
 * - Moderation: kick, mute, freeze, clearchat, warn
 * - Mute + warn persistence (mutes.json, warns.json)
 * - YAML config
 *
 * Made by Omega (@ItOmega)
 * Version: 3.0.0
 */
public final class AdminMC extends JavaPlugin {

    private static AdminMC instance;
    private RoleManager roleManager;
    private CommandBlocker commandBlocker;
    private Config config;
    private MuteManager muteManager;
    private WarnManager warnManager;
    private AntiCheatManager antiCheatManager;
    private AltDetectionManager altDetectionManager;
    private ChatManager chatManager;
    private VanishManager vanishManager;

    // Frozen players (in-memory, cleared on restart)
    private final Set<java.util.UUID> frozen = new java.util.HashSet<>();

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        this.config = new Config(this);
        this.roleManager = new RoleManager(this);
        this.commandBlocker = new CommandBlocker(this);
        this.muteManager = new MuteManager(this);
        this.warnManager = new WarnManager(this);
        this.antiCheatManager = new AntiCheatManager(this);
        this.altDetectionManager = new AltDetectionManager(this);
        this.chatManager = new ChatManager(this);
        this.vanishManager = new VanishManager(this);

        Bukkit.getPluginManager().registerEvents(new EventListener(this), this);
        Bukkit.getPluginManager().registerEvents(this.commandBlocker, this);
        Bukkit.getPluginManager().registerEvents(new TabCompleteBlocker(this), this);
        Bukkit.getPluginManager().registerEvents(new org.bukkit.event.Listener() {
            @org.bukkit.event.EventHandler
            public void onSignChange(org.bukkit.event.block.SignChangeEvent e) {
                if (antiCheatManager != null) antiCheatManager.handleSignChange(e);
            }
        }, this);

        new CommandRegistrar(this).registerAll();

        // Keep vanished players out of tab lists even if TAB or another plugin re-adds them.
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (vanishManager != null) vanishManager.tick();
        }, 40L, 40L);

        getLogger().info("AdminMC v3.1.3 enabled - Made by Omega (@ItOmega)");
    }

    @Override
    public void onDisable() {
        if (this.roleManager != null) this.roleManager.save();
        if (this.muteManager != null) this.muteManager.save();
        if (this.warnManager != null) this.warnManager.save();
        try {
            this.config.broadcastStaff("stop");
        } catch (Exception ignored) { }
        getLogger().info("AdminMC disabled.");
    }

    public static AdminMC getInstance() { return instance; }
    public RoleManager getRoleManager() { return roleManager; }
    public CommandBlocker getCommandBlocker() { return commandBlocker; }
    public Config getConfigManager() { return config; }
    public MuteManager getMuteManager() { return muteManager; }
    public WarnManager getWarnManager() { return warnManager; }
    public AntiCheatManager getAntiCheatManager() { return antiCheatManager; }
    public AltDetectionManager getAltDetectionManager() { return altDetectionManager; }
    public ChatManager getChatManager() { return chatManager; }
    public VanishManager getVanishManager() { return vanishManager; }

    /**
     * Resolve an online player by name, including Floodgate/Bedrock names
     * (which are stored with a leading dot, e.g. ".Steve").
     */
    public Player resolvePlayer(String name) {
        if (name == null || name.isBlank()) return null;
        Player p = Bukkit.getPlayerExact(name);
        if (p != null) return p;
        // try bedrock dot-prefix
        if (!name.startsWith(".")) {
            p = Bukkit.getPlayerExact("." + name);
            if (p != null) return p;
        } else {
            p = Bukkit.getPlayerExact(name.substring(1));
            if (p != null) return p;
        }
        // case-insensitive fallback
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getName().equalsIgnoreCase(name)) return online;
            if (online.getName().equalsIgnoreCase("." + name)) return online;
            if (name.startsWith(".") && online.getName().equalsIgnoreCase(name.substring(1))) return online;
        }
        return null;
    }

    public boolean isFrozen(java.util.UUID uuid) { return frozen.contains(uuid); }
    public void setFrozen(java.util.UUID uuid, boolean state) {
        if (state) frozen.add(uuid); else frozen.remove(uuid);
    }
}