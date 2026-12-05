package com.abilitysmp.start;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

public final class AbilitySMPStart extends JavaPlugin implements Listener {
    private Location lobby;
    private Location center;
    private boolean running = false;
    private boolean launched = false;
    private final Set<UUID> frozen = new HashSet<>();
    private BukkitTask countdownTask;
    private final Random random = new Random();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadLocations();
        launched = getConfig().getBoolean("launch-only-once", true)
                && getConfig().getBoolean("has-launched", false);
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("Ability SMP Start enabled.");
    }

    @Override
    public void onDisable() {
        if (countdownTask != null) countdownTask.cancel();
        frozen.clear();
    }

    private void loadLocations() {
        if (getConfig().isConfigurationSection("lobby")) {
            lobby = readLocation("lobby");
        }
        if (getConfig().isConfigurationSection("center")) {
            center = readLocation("center");
        }
    }

    private Location readLocation(String path) {
        World world = Bukkit.getWorld(getConfig().getString(path + ".world", ""));
        if (world == null) return null;
        return new Location(world,
                getConfig().getDouble(path + ".x"),
                getConfig().getDouble(path + ".y"),
                getConfig().getDouble(path + ".z"),
                (float) getConfig().getDouble(path + ".yaw"),
                (float) getConfig().getDouble(path + ".pitch"));
    }

    private void saveLocation(String path, Location loc) {
        getConfig().set(path + ".world", loc.getWorld().getName());
        getConfig().set(path + ".x", loc.getX());
        getConfig().set(path + ".y", loc.getY());
        getConfig().set(path + ".z", loc.getZ());
        getConfig().set(path + ".yaw", loc.getYaw());
        getConfig().set(path + ".pitch", loc.getPitch());
        saveConfig();
    }

    private String color(String input) {
        return ChatColor.translateAlternateColorCodes('&', input == null ? "" : input);
    }

    private void message(CommandSender sender, String key) {
        sender.sendMessage(color(getConfig().getString("messages.prefix", "") +
                getConfig().getString("messages." + key, "")));
    }

    private void broadcast(String key) {
        Bukkit.broadcastMessage(color(getConfig().getString("messages.prefix", "") +
                getConfig().getString("messages." + key, "")));
    }

    private void title(Player player, String title, String subtitle) {
        player.sendTitle(color(title), color(subtitle), 0, 25, 5);
    }

    private void playSound(Player player, String configKey, String fallback) {
        String soundName = getConfig().getString("sounds." + configKey, fallback);
        try {
            player.playSound(player.getLocation(),
                    org.bukkit.Sound.valueOf(soundName), 1.0f, 1.0f);
        } catch (IllegalArgumentException ignored) {
            getLogger().warning("Unknown sound in config: " + soundName);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("ability.admin")) {
            sender.sendMessage(color("&cYou don't have permission."));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(color("&bAbility SMP commands:"));
            sender.sendMessage(color("&f/ability setlobby &7- Set the gathering area"));
            sender.sendMessage(color("&f/ability setcenter &7- Set the center of randomized spawns"));
            sender.sendMessage(color("&f/ability setworld <world> &7- Choose the survival world"));
            sender.sendMessage(color("&f/ability start [seconds] &7- Begin the launch"));
            sender.sendMessage(color("&f/ability cancel &7- Cancel the countdown"));
            sender.sendMessage(color("&f/ability reset &7- Allow the launch to run again"));
            sender.sendMessage(color("&f/ability status &7- Show launch setup"));
            return true;
        }

        String sub = args[0].toLowerCase();
        if (sub.equals("setlobby")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("This command must be run by a player.");
                return true;
            }
            lobby = player.getLocation().clone();
            saveLocation("lobby", lobby);
            sender.sendMessage(color("&aLaunch gathering area saved."));
        } else if (sub.equals("setcenter")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("This command must be run by a player.");
                return true;
            }
            center = player.getLocation().clone();
            saveLocation("center", center);
            sender.sendMessage(color("&aRandom spawn center saved."));
        } else if (sub.equals("setworld")) {
            if (args.length < 2 || Bukkit.getWorld(args[1]) == null) {
                sender.sendMessage(color("&cUsage: /ability setworld <loaded-world-name>"));
                return true;
            }
            getConfig().set("launch-world", args[1]);
            saveConfig();
            sender.sendMessage(color("&aLaunch world set to &f" + args[1]));
        } else if (sub.equals("start")) {
            if (running) {
                sender.sendMessage(color("&cA launch sequence is already running."));
                return true;
            }
            if (launched && getConfig().getBoolean("launch-only-once", true)) {
                message(sender, "already-launched");
                return true;
            }
            World target = Bukkit.getWorld(getConfig().getString("launch-world", "world"));
            if (target == null) {
                message(sender, "no-world");
                return true;
            }
            if (center == null || center.getWorld() == null) {
                message(sender, "no-center");
                return true;
            }
            int seconds = getConfig().getInt("countdown-seconds", 10);
            if (args.length >= 2) {
                try { seconds = Math.max(1, Integer.parseInt(args[1])); }
                catch (NumberFormatException ignored) {
                    sender.sendMessage(color("&cUse a number for the countdown."));
                    return true;
                }
            }
            begin(seconds);
        } else if (sub.equals("cancel")) {
            if (!running) {
                sender.sendMessage(color("&cNo launch is running."));
                return true;
            }
            cancelLaunch();
            broadcast("cancelled");
        } else if (sub.equals("reset")) {
            if (running) cancelLaunch();
            launched = false;
            getConfig().set("has-launched", false);
            saveConfig();
            sender.sendMessage(color("&aLaunch status reset. You can start it again."));
        } else if (sub.equals("status")) {
            sender.sendMessage(color("&bLaunch running: &f" + running));
            sender.sendMessage(color("&bAlready launched: &f" + launched));
            sender.sendMessage(color("&bLobby set: &f" + (lobby != null)));
            sender.sendMessage(color("&bSpawn center set: &f" + (center != null)));
            sender.sendMessage(color("&bLaunch world: &f" + getConfig().getString("launch-world")));
        } else {
            sender.sendMessage(color("&cUnknown subcommand. Use /ability."));
        }
        return true;
    }

    private void begin(int seconds) {
        running = true;
        frozen.clear();
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        for (Player player : players) {
            frozen.add(player.getUniqueId());
            if (getConfig().getBoolean("teleport-players-to-lobby-on-start", true) && lobby != null) {
                player.teleport(lobby);
            }
        }
        broadcast("starting");
        final int[] remaining = {seconds};
        countdownTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (remaining[0] <= 0) {
                countdownTask.cancel();
                launchPlayers(players);
                return;
            }
            String t = getConfig().getString("titles.countdown-title", "&bABILITY SMP");
            String s = getConfig().getString("titles.countdown-subtitle", "&fLaunching in &e%seconds%&f...")
                    .replace("%seconds%", String.valueOf(remaining[0]));
            for (Player player : Bukkit.getOnlinePlayers()) {
                title(player, t, s);
                playSound(player, remaining[0] <= 3 ? "final-countdown" : "countdown",
                        remaining[0] <= 3 ? "BLOCK_NOTE_BLOCK_PLING" : "BLOCK_NOTE_BLOCK_HAT");
            }
            remaining[0]--;
        }, 0L, 20L);
    }

    private void launchPlayers(List<Player> originalPlayers) {
        World target = Bukkit.getWorld(getConfig().getString("launch-world", "world"));
        if (target == null) {
            cancelLaunch();
            broadcast("no-world");
            return;
        }

        List<Player> participants = new ArrayList<>();
        for (Player player : originalPlayers) {
            if (player.isOnline()) participants.add(player);
        }
        Collections.shuffle(participants);

        List<Location> assigned = new ArrayList<>();
        double minDistance = getConfig().getDouble("minimum-player-distance", 100);
        for (Player player : participants) {
            Location spawn = findRandomSafeLocation(target, assigned, minDistance);
            if (spawn == null) {
                // Fallback to a safe location near the configured center if the radius is crowded.
                spawn = target.getSpawnLocation().clone().add(0.5, 0, 0.5);
            }
            assigned.add(spawn);
            player.teleport(spawn);
            player.setFallDistance(0);
            title(player,
                    getConfig().getString("titles.launch-title", "&b&lABILITY SMP"),
                    getConfig().getString("titles.launch-subtitle", "&fYour journey begins now."));
            playSound(player, "launch", "UI_TOAST_CHALLENGE_COMPLETE");
        }

        frozen.clear();
        running = false;
        launched = true;
        getConfig().set("has-launched", true);
        saveConfig();
        broadcast("launched");
    }

    private Location findRandomSafeLocation(World world, List<Location> used, double minDistance) {
        int radius = Math.max(1, getConfig().getInt("random-radius", 2500));
        int attempts = Math.max(1, getConfig().getInt("random-attempts-per-player", 100));
        int baseX = center.getBlockX();
        int baseZ = center.getBlockZ();

        for (int i = 0; i < attempts; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = Math.sqrt(random.nextDouble()) * radius;
            int x = baseX + (int) Math.round(Math.cos(angle) * distance);
            int z = baseZ + (int) Math.round(Math.sin(angle) * distance);

            Block ground = world.getHighestBlockAt(x, z);
            int y = ground.getY();
            if (y <= world.getMinHeight() || y + 2 >= world.getMaxHeight()) continue;
            Block feet = world.getBlockAt(x, y + 1, z);
            Block head = world.getBlockAt(x, y + 2, z);
            if (!ground.getType().isSolid() || !feet.isPassable() || !head.isPassable()) continue;
            if (isHazard(ground.getType()) || isHazard(feet.getType()) || isHazard(head.getType())) continue;

            Location candidate = new Location(world, x + 0.5, y + 1.0, z + 0.5);
            boolean tooClose = false;
            for (Location prior : used) {
                if (prior.getWorld().equals(world) && prior.distanceSquared(candidate) < minDistance * minDistance) {
                    tooClose = true;
                    break;
                }
            }
            if (!tooClose) return candidate;
        }
        return null;
    }

    private boolean isHazard(Material material) {
        return material == Material.LAVA || material == Material.FIRE
                || material == Material.SOUL_FIRE || material == Material.CAMPFIRE
                || material == Material.SOUL_CAMPFIRE || material == Material.MAGMA_BLOCK
                || material == Material.CACTUS || material == Material.POWDER_SNOW;
    }

    private void cancelLaunch() {
        if (countdownTask != null) countdownTask.cancel();
        countdownTask = null;
        running = false;
        frozen.clear();
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!running || !frozen.contains(event.getPlayer().getUniqueId())) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to != null && (from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ())) {
            event.setTo(from);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (getConfig().getBoolean("prevent-damage-during-countdown", true)
                && running && event.getEntity() instanceof Player player
                && frozen.contains(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        frozen.remove(event.getPlayer().getUniqueId());
    }
}
