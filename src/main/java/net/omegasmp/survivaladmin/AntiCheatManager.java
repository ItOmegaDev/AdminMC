package net.omegasmp.survivaladmin;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.entity.Player;
import org.bukkit.event.block.SignChangeEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Anti-cheat helper for AdminMC.
 *
 * Two detection layers:
 *  1. Fast layer - plugin channel registration (Fabric/Forge/mod channels) and client brand.
 *     Runs on join and on /check, no player interaction needed.
 *  2. Deep layer - sign translation keys (CheckHacks-style). Opens a sign editor and
 *     compares submitted lines to keys sent. Slower but catches client-only mods.
 *
 * Everything here is observational: findings are logged and broadcast to staff.
 * No auto-bans, to avoid false positives.
 */
public class AntiCheatManager {

    private final AdminMC plugin;

    private final Map<UUID, CheckSession> sessions = new ConcurrentHashMap<>();
    // UUID -> channels registered by that player's client
    private final Map<UUID, Set<String>> channels = new ConcurrentHashMap<>();

    // Detection keys: "Display Name:key"
    private static final List<String[]> DEFAULT_MOD_KEYS = Arrays.asList(
            new String[]{"Meteor Client", "key.meteor-client.open-gui"},
            new String[]{"LiquidBounce", "liquidbounce.module.killaura.name"},
            new String[]{"Wurst Client", "key.wurst.zoom"},
            new String[]{"Impact Client", "impact.module.killaura.name"},
            new String[]{"KamiBlue", "kami.module.killaura"},
            new String[]{"Phobos", "phobos.module.killaura"},
            new String[]{"Future", "future.module.killaura"},
            new String[]{"Pyro", "pyro.module.killaura"},
            new String[]{"Konas", "konas.module.killaura"},
            new String[]{"RushHack", "rushhack.module.killaura"},
            new String[]{"Spider", "spider.module.killaura"},
            new String[]{"Seppuku", "seppuku.module.killaura"},
            new String[]{"ThunderHack", "thunderhack.module.killaura"},
            new String[]{"Expensive", "expensive.module.killaura"},
            new String[]{"Vape", "vape.module.killaura"},
            new String[]{"Aristois", "emc.module.killaura.name"},
            new String[]{"BleachHack", "bleachhack.module.killaura"},
            new String[]{"Coffee Client", "coffee.module.killaura.name"},
            new String[]{"Lumina", "key.lumina.open_click_gui"},
            new String[]{"Glazed", "addon.glazed.name"},
            new String[]{"Trouser Streak", "addon.trouser-streak.name"},
            new String[]{"Freecam", "key.freecam.toggle"},
            new String[]{"World Downloader", "key.wdl.startStop"},
            new String[]{"Simple World Downloader", "swd.screen.config.title"},
            new String[]{"XRay (Fabric)", "xray.config.toggle"},
            new String[]{"XRay Ultimate", "xrayultimate.key.toggle"},
            new String[]{"CaveFinder", "cavefinder.key.toggle"},
            new String[]{"ChestESP", "key.chestesp.toggle"},
            new String[]{"Fullbright", "fullbright.key.toggle"},
            new String[]{"Nametag", "nametag.key.toggle"},
            new String[]{"Tracers", "tracers.key.toggle"},
            new String[]{"Radar", "radar.key.toggle"},
            new String[]{"PlayerESP", "playeresp.key.toggle"},
            new String[]{"KillAura (Fabric)", "key.killaura"},
            new String[]{"CrystalAura", "crystalaura.key.toggle"},
            new String[]{"Surround", "surround.key.toggle"},
            new String[]{"SelfTrap", "selftrap.key.toggle"},
            new String[]{"AutoTrap", "autotrap.key.toggle"},
            new String[]{"Burrow", "burrow.key.toggle"},
            new String[]{"HoleFill", "holefill.key.toggle"},
            new String[]{"Reach", "reach.key.toggle"},
            new String[]{"Velocity", "velocity.key.toggle"},
            new String[]{"AntiKnockback", "antiknockback.key.toggle"},
            new String[]{"NoFall", "nofall.key.toggle"},
            new String[]{"Jesus (WaterWalk)", "jesus.key.toggle"},
            new String[]{"Fly", "fly.key.toggle"},
            new String[]{"Speed", "speed.key.toggle"},
            new String[]{"Scaffold", "scaffold.key.toggle"},
            new String[]{"Tower", "tower.key.toggle"},
            new String[]{"FastPlace", "fastplace.key.toggle"},
            new String[]{"FastBreak", "fastbreak.key.toggle"},
            new String[]{"Nuker", "nuker.key.toggle"},
            new String[]{"AutoFish", "key.autofish.open_gui"},
            new String[]{"AutoClicker (Fabric)", "autoclicker-fabric.hud.holding"},
            new String[]{"Auto Clicker", "key.auto-clicker_.toggle"},
            new String[]{"AutoSwitch", "key.autoswitch.toggle"},
            new String[]{"AutoTool", "autotool.key.toggle"},
            new String[]{"AutoWeapon", "autoweapon.key.toggle"},
            new String[]{"AntiAFK", "key.antiafk.toggle"},
            new String[]{"AutoTotem", "autototem.key.toggle"},
            new String[]{"Ui Utils", "key.ui-utils.restore_screen"},
            new String[]{"SeedCrackerX", "cracker.already"},
            new String[]{"Litematica", "litematica.hotkey.name.openmainmenuscreen"},
            new String[]{"Item Scroller", "itemscroller.hotkey.name.openconfigscreen"},
            new String[]{"Xaero's Minimap", "gui.xaero_minimap"},
            new String[]{"JourneyMap", "journeymap.key.toggle"},
            new String[]{"Baritone", "baritone.setting.allowBreak"},
            new String[]{"AutoWalk", "autowalk.key.toggle"},
            new String[]{"CheatUtils", "cheatutils.key.toggle"},
            new String[]{"Inertia", "inertia.key.toggle"},
            new String[]{"Ares", "ares.key.toggle"},
            new String[]{"Sigma", "sigma.key.toggle"},
            new String[]{"Novoline", "novoline.key.toggle"},
            new String[]{"Wolfram", "wolfram.key.toggle"},
            new String[]{"Jigsaw", "jigsaw.key.toggle"},
            new String[]{"Rise", "rise.key.toggle"},
            new String[]{"Zephyr", "zephyr.key.toggle"},
            new String[]{"Tenacity", "tenacity.key.toggle"},
            new String[]{"Exhibition", "exhibition.key.toggle"},
            new String[]{"LiquidBounce (alt)", "liquidbounce.key.toggle"},
            new String[]{"FDPClient", "fdpclient.key.toggle"},
            new String[]{"CrossSine", "crosssine.key.toggle"},
            new String[]{"Meteor (alt)", "meteor.toggle"}
    );
    private static final List<String[]> DEFAULT_MODS = new ArrayList<>(DEFAULT_MOD_KEYS);

    public AntiCheatManager(AdminMC plugin) {
        this.plugin = plugin;
    }

    public boolean isChecking(UUID uuid) {
        return sessions.containsKey(uuid);
    }

    // ---- channel tracking (fast layer) ----

    public void onChannelRegister(Player player, String... registered) {
        if (player == null || registered == null) return;
        Set<String> set = channels.computeIfAbsent(player.getUniqueId(), k -> ConcurrentHashMap.newKeySet());
        for (String c : registered) {
            if (c != null && !c.isBlank()) set.add(c.toLowerCase(Locale.ROOT));
        }
    }

    public Set<String> getChannels(UUID uuid) {
        Set<String> s = channels.get(uuid);
        return s == null ? Set.of() : new HashSet<>(s);
    }

    public void forget(UUID uuid) {
        channels.remove(uuid);
    }

    /**
     * Fast mod detection from registered plugin channels.
     * Returns display names of matched mods (empty list = clean).
     */
    public List<String> channelFindings(Player target) {
        List<String> out = new ArrayList<>();
        if (!plugin.getConfigManager().getBool("anticheat.channel-check.enabled", true)) return out;
        Set<String> registered = getChannels(target.getUniqueId());
        if (registered.isEmpty()) return out;

        List<String> forbidden = plugin.getConfigManager().getList("anticheat.forbidden-channels");
        if (forbidden == null || forbidden.isEmpty()) {
            forbidden = defaultForbiddenChannels();
        }
        for (String ch : registered) {
            for (String kw : forbidden) {
                if (kw == null || kw.isBlank()) continue;
                String k = kw.trim().toLowerCase(Locale.ROOT);
                if (k.contains(":")) {
                    if (ch.equals(k)) out.add(kw.trim());
                } else {
                    if (ch.equals(k) || ch.startsWith(k + ":")) out.add(kw.trim());
                }
            }
        }
        // de-dupe
        return new ArrayList<>(new LinkedHashSet<>(out));
    }

    private List<String> defaultForbiddenChannels() {
        return Arrays.asList(
                "fabric", "forge", "xaeroworldmap", "xaerominimap", "worldinfo",
                "tweakeroo", "creativecore", "minimapsync", "servux:tweaks",
                "servux:structures", "axiom", "freecam", "flashback", "voxelmap", "replay"
        );
    }

    /** Bedrock players (Floodgate) usually have a leading dot and a geyser/floodgate brand. */
    public boolean isBedrock(Player p) {
        if (p == null) return false;
        String name = p.getName();
        if (name != null && name.startsWith(".")) return true;
        String brand = p.getClientBrandName();
        if (brand != null) {
            String b = brand.toLowerCase(Locale.ROOT);
            if (b.contains("geyser") || b.contains("floodgate") || b.contains("bedrock")) return true;
        }
        return false;
    }

    // ---- checks ----

    public void startCheck(Player target, Player checker) {
        if (target == null || !target.isOnline()) return;
        if (sessions.containsKey(target.getUniqueId())) {
            if (checker != null) checker.sendMessage(plugin.getConfigManager().msg("check-already-running")
                    .replace("{player}", target.getName()));
            return;
        }

        List<String[]> mods = loadMods();
        CheckSession session = new CheckSession(target, checker, mods);
        sessions.put(target.getUniqueId(), session);

        if (checker != null) {
            checker.sendMessage(plugin.getConfigManager().msg("check-started").replace("{player}", target.getName()));
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            session.behaviorFindings.addAll(runBehaviorChecks(target));
            session.behaviorFindings.addAll(channelFindings(target));

            boolean fastMode = plugin.getConfigManager().getBool("anticheat.sign-check.fast-mode", true);
            boolean channelsFlagged = !channelFindings(target).isEmpty();
            boolean bedrock = isBedrock(target);
            if (bedrock) {
                session.behaviorFindings.add("Bedrock player (sign check skipped)");
            }
            if (fastMode || bedrock
                    || (channelsFlagged && plugin.getConfigManager().getBool("anticheat.sign-check.skip-if-flagged", true))) {
                finish(session);
                return;
            }
            if (plugin.getConfigManager().getBool("anticheat.sign-check.enabled", true)) {
                runSignBatches(session);
            } else {
                finish(session);
            }
        });
    }

    public void autoCheck(Player target) {
        if (target == null || !target.isOnline()) return;
        if (!plugin.getConfigManager().getBool("anticheat.auto-check-on-join.enabled", false)) return;
        if (plugin.getRoleManager().isStaff(target)) return;

        List<String> findings = runBehaviorChecks(target);
        findings.addAll(channelFindings(target));
        if (!findings.isEmpty()) {
            String msg = "Auto-check [" + target.getName() + "]: " + String.join("; ", findings);
            plugin.getLogger().warning(msg);
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (plugin.getRoleManager().isStaff(p)) {
                    p.sendMessage(plugin.getConfigManager().msgRaw("check-auto-alert")
                            .replace("{player}", target.getName())
                            .replace("{findings}", String.join(", ", findings)));
                }
            }
        }

        // delayed channel re-scan (clients register channels slightly after join)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!target.isOnline()) return;
            List<String> extra = channelFindings(target);
            if (extra.isEmpty()) return;
            // only alert if new
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (plugin.getRoleManager().isStaff(p)) {
                    p.sendMessage(plugin.getConfigManager().msgRaw("check-auto-alert")
                            .replace("{player}", target.getName())
                            .replace("{findings}", String.join(", ", extra)));
                }
            }
            plugin.getLogger().warning("Auto-check (channels) [" + target.getName() + "]: " + String.join("; ", extra));
        }, plugin.getConfigManager().getInt("anticheat.channel-check.delay-ticks", 60));
    }

    private List<String[]> loadMods() {
        List<String> raw = plugin.getConfigManager().getList("anticheat.mods");
        List<String[]> mods = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            mods.addAll(DEFAULT_MODS);
            return mods;
        }
        for (String entry : raw) {
            int idx = entry.indexOf(':');
            if (idx > 0 && idx < entry.length() - 1) {
                mods.add(new String[]{entry.substring(0, idx).trim(), entry.substring(idx + 1).trim()});
            }
        }
        if (mods.isEmpty()) mods.addAll(DEFAULT_MODS);
        return mods;
    }

    private List<String> runBehaviorChecks(Player target) {
        List<String> findings = new ArrayList<>();
        // gamemode
        switch (target.getGameMode()) {
            case CREATIVE -> findings.add("Creative mode");
            case SPECTATOR -> findings.add("Spectator mode");
            default -> { }
        }
        if (target.isOp()) findings.add("OP status");
        try {
            if (target.hasPermission("bukkit.command.op") || target.hasPermission("*")
                    || target.hasPermission("minecraft.command.op")) {
                findings.add("Dangerous permission (op/*)");
            }
        } catch (Exception ignored) { }
        if (target.hasMetadata("survivaladmin_vanished")) findings.add("Vanished");
        if (target.getAllowFlight() && target.getGameMode() == org.bukkit.GameMode.SURVIVAL) {
            findings.add("Flight enabled in survival");
        }
        if (target.getWalkSpeed() > 0.4f) findings.add("High walk speed (" + target.getWalkSpeed() + ")");
        int ping = target.getPing();
        if (ping > 500) findings.add("High ping (" + ping + "ms)");
        String brand = target.getClientBrandName();
        if (brand != null) {
            String lb = brand.toLowerCase(Locale.ROOT);
            if (lb.contains("fabric") || lb.contains("forge") || lb.contains("quilt")) {
                findings.add("Modded client brand: " + brand);
            }
        }
        if (target.getGameMode() == org.bukkit.GameMode.SURVIVAL) {
            for (org.bukkit.inventory.ItemStack it : target.getInventory().getContents()) {
                if (it == null) continue;
                Material m = it.getType();
                if (m == Material.COMMAND_BLOCK || m == Material.CHAIN_COMMAND_BLOCK
                        || m == Material.REPEATING_COMMAND_BLOCK || m == Material.BARRIER
                        || m == Material.STRUCTURE_BLOCK || m == Material.JIGSAW
                        || m == Material.DEBUG_STICK) {
                    findings.add("Suspicious item: " + m.name());
                }
            }
        }
        return findings;
    }

    // ---- sign-based deep check (unchanged logic, tightened timings) ----

    private void runSignBatches(CheckSession session) {
        List<List<String[]>> batches = new ArrayList<>();
        List<String[]> cur = new ArrayList<>();
        for (String[] m : session.mods) {
            cur.add(m);
            if (cur.size() >= 4) {
                batches.add(new ArrayList<>(cur));
                cur.clear();
            }
        }
        if (!cur.isEmpty()) batches.add(new ArrayList<>(cur));

        session.batches = batches;
        session.batchIndex = 0;
        openNextBatch(session);
    }

    private void openNextBatch(CheckSession session) {
        if (session.batchIndex >= session.batches.size()) {
            finish(session);
            return;
        }
        List<String[]> batch = session.batches.get(session.batchIndex);
        Player target = session.target;
        if (target == null || !target.isOnline()) {
            finish(session);
            return;
        }

        Location spot = findSignSpot(target);
        if (spot == null) {
            session.batchIndex = session.batches.size();
            finish(session);
            return;
        }

        Block block = spot.getBlock();
        Material original = block.getType();
        org.bukkit.block.data.BlockData originalData = block.getBlockData().clone();

        block.setType(Material.OAK_SIGN);
        if (!(block.getState() instanceof Sign sign)) {
            block.setType(original);
            block.setBlockData(originalData);
            session.batchIndex++;
            openNextBatch(session);
            return;
        }

        String[] keys = new String[4];
        Arrays.fill(keys, "");
        for (int i = 0; i < batch.size(); i++) keys[i] = batch.get(i)[1];
        sign.setLine(0, keys[0]);
        sign.setLine(1, keys[1]);
        sign.setLine(2, keys[2]);
        sign.setLine(3, keys[3]);
        sign.update();

        session.sentKeys = keys;
        session.currentBatchMods = batch;
        session.spot = spot;
        session.originalMaterial = original;
        session.originalData = originalData;
        session.waiting = true;

        try {
            target.openSign(sign);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not open sign for " + target.getName() + ": " + e.getMessage());
            restoreBlock(session);
            session.waiting = false;
            session.batchIndex++;
            openNextBatch(session);
            return;
        }

        int timeoutTicks = plugin.getConfigManager().getInt("anticheat.sign-check.timeout-ticks", 100);
        session.timeoutTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (session.waiting) {
                session.waiting = false;
                restoreBlock(session);
                session.batchIndex++;
                openNextBatch(session);
            }
        }, timeoutTicks);
    }

    public boolean handleSignChange(SignChangeEvent event) {
        Player player = event.getPlayer();
        CheckSession session = sessions.get(player.getUniqueId());
        if (session == null || !session.waiting) return false;
        if (session.spot == null || !event.getBlock().getLocation().equals(session.spot)) return false;

        session.waiting = false;
        if (session.timeoutTask != null) {
            session.timeoutTask.cancel();
            session.timeoutTask = null;
        }

        String[] submitted = event.getLines();
        event.setCancelled(true);

        String[] sent = session.sentKeys;
        List<String[]> batch = session.currentBatchMods;
        for (int i = 0; i < batch.size(); i++) {
            String sentKey = (sent[i] == null) ? "" : sent[i].trim();
            String got = (submitted != null && i < submitted.length && submitted[i] != null) ? submitted[i].trim() : "";
            if (!got.isEmpty() && !got.equalsIgnoreCase(sentKey)) {
                session.modFindings.add(batch.get(i)[0] + " -> " + got);
            }
        }

        restoreBlock(session);
        session.batchIndex++;
        int delay = plugin.getConfigManager().getInt("anticheat.sign-check.between-batches-ticks", 10);
        Bukkit.getScheduler().runTaskLater(plugin, () -> openNextBatch(session), delay);
        return true;
    }

    private void restoreBlock(CheckSession session) {
        if (session.spot == null) return;
        try {
            Block b = session.spot.getBlock();
            if (session.originalData != null) {
                b.setBlockData(session.originalData, false);
            } else if (session.originalMaterial != null) {
                b.setType(session.originalMaterial, false);
            }
        } catch (Exception ignored) { }
        session.spot = null;
    }

    private Location findSignSpot(Player target) {
        Location base = target.getLocation().clone();
        org.bukkit.World w = base.getWorld();
        if (w == null) return null;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    Location l = base.clone().add(dx, dy, dz);
                    Block b = l.getBlock();
                    Block below = l.clone().subtract(0, 1, 0).getBlock();
                    if (b.getType() == Material.AIR && below.getType().isSolid()) {
                        return l;
                    }
                }
            }
        }
        return null;
    }

    private void finish(CheckSession session) {
        sessions.remove(session.target.getUniqueId());
        restoreBlock(session);
        if (session.timeoutTask != null) {
            session.timeoutTask.cancel();
            session.timeoutTask = null;
        }

        Player target = session.target;
        Player checker = session.checker;

        List<String> all = new ArrayList<>();
        all.addAll(session.behaviorFindings);
        all.addAll(session.modFindings);

        String msg = plugin.getConfigManager().msgRaw("check-result")
                .replace("{player}", target.getName())
                .replace("{result}", all.isEmpty() ? "CLEAN" : "FLAGGED")
                .replace("{count}", String.valueOf(all.size()))
                .replace("{findings}", all.isEmpty() ? "none" : String.join(", ", all));

        if (checker != null && checker.isOnline()) {
            checker.sendMessage(plugin.getConfigManager().prefix() + " " + msg);
        } else {
            plugin.getLogger().info(msg);
        }

        if (!all.isEmpty()) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.equals(checker)) continue;
                if (plugin.getRoleManager().isStaff(p)) {
                    p.sendMessage(plugin.getConfigManager().msgRaw("check-alert")
                            .replace("{player}", target.getName())
                            .replace("{findings}", String.join(", ", all)));
                }
            }
            plugin.getLogger().warning("Check flagged " + target.getName() + ": " + String.join("; ", all));
        }
    }

    // ---- inner session ----

    private static class CheckSession {
        final Player target;
        final Player checker;
        final List<String[]> mods;
        final List<String> behaviorFindings = new ArrayList<>();
        final List<String> modFindings = new ArrayList<>();
        List<List<String[]>> batches = new ArrayList<>();
        int batchIndex = 0;
        String[] sentKeys;
        List<String[]> currentBatchMods;
        Location spot;
        Material originalMaterial;
        org.bukkit.block.data.BlockData originalData;
        boolean waiting = false;
        org.bukkit.scheduler.BukkitTask timeoutTask;

        CheckSession(Player target, Player checker, List<String[]> mods) {
            this.target = target;
            this.checker = checker;
            this.mods = mods;
        }
    }
}