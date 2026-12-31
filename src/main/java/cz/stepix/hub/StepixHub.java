package cz.stepix.hub;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.world.PortalCreateEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public class StepixHub
extends JavaPlugin
implements Listener {
    static final String HUB = "stepix_hub";
    static final String ONE = "stepix_oneblock";
    static final String SKY = "stepix_skyblock";
    static final String SURV = "stepix_survival";
    static final String SUMO = "stepix_sumo";
    static final String PARKOUR = "stepix_parkour";
    static final String TNTRUN = "stepix_tntrun";
    static final String LAVA = "stepix_floorislava";
    static final String KBFFA = "stepix_kbffa";
    static final String BEDWARS = "stepix_bedwars";
    static final String MONEYCIV = "stepix_moneyciv";

    static final String[] WORLDS = {
        HUB, ONE, SKY, SUMO, PARKOUR, TNTRUN, LAVA, KBFFA, BEDWARS, MONEYCIV
    };
    static final Set<String> ALLOWED = Set.of(
        "spawn", "hub", "login", "l", "register", "reg",
        "msg", "tell", "w", "r", "reply", "voicechat", "money", "upgrade"
    );

    static final int GAP = 500;
    static final int RADIUS = 100;
    static final int Y = 64;

    private static final Material[] OB_P1 = {
        Material.GRASS_BLOCK, Material.DIRT, Material.COARSE_DIRT, Material.OAK_LOG,
        Material.BIRCH_LOG, Material.COBBLESTONE, Material.SAND, Material.GRAVEL,
        Material.CLAY, Material.OAK_LEAVES, Material.PUMPKIN, Material.MELON
    };
    private static final Material[] OB_P2 = {
        Material.STONE, Material.COBBLESTONE, Material.ANDESITE, Material.DIORITE,
        Material.GRANITE, Material.COAL_ORE, Material.IRON_ORE, Material.COPPER_ORE,
        Material.SPRUCE_LOG, Material.OAK_LOG, Material.SANDSTONE, Material.MOSS_BLOCK
    };
    private static final Material[] OB_P3 = {
        Material.DEEPSLATE, Material.TUFF, Material.CALCITE, Material.AMETHYST_BLOCK,
        Material.SNOW_BLOCK, Material.ICE, Material.PACKED_ICE, Material.IRON_ORE,
        Material.GOLD_ORE, Material.REDSTONE_ORE, Material.LAPIS_ORE, Material.DARK_OAK_LOG,
        Material.ACACIA_LOG, Material.HAY_BLOCK, Material.SLIME_BLOCK
    };
    private static final Material[] OB_P4 = {
        Material.NETHERRACK, Material.SOUL_SAND, Material.SOUL_SOIL, Material.BASALT,
        Material.BLACKSTONE, Material.MAGMA_BLOCK, Material.NETHER_QUARTZ_ORE,
        Material.NETHER_GOLD_ORE, Material.GLOWSTONE, Material.CRIMSON_STEM,
        Material.WARPED_STEM, Material.OBSIDIAN, Material.CRYING_OBSIDIAN
    };
    private static final Material[] OB_P5 = {
        Material.END_STONE, Material.PURPUR_BLOCK, Material.DIAMOND_ORE,
        Material.DEEPSLATE_DIAMOND_ORE, Material.EMERALD_ORE, Material.ANCIENT_DEBRIS,
        Material.GOLD_BLOCK, Material.IRON_BLOCK, Material.DIAMOND_BLOCK,
        Material.EMERALD_BLOCK, Material.NETHERITE_BLOCK, Material.SPONGE
    };

    private static final EntityType[] MOB_EARLY = {
        EntityType.COW, EntityType.PIG, EntityType.SHEEP, EntityType.CHICKEN, EntityType.RABBIT
    };
    private static final EntityType[] MOB_MID = {
        EntityType.WOLF, EntityType.FOX, EntityType.HORSE, EntityType.LLAMA,
        EntityType.PANDA, EntityType.GOAT, EntityType.TURTLE, EntityType.BEE
    };
    private static final EntityType[] MOB_LATE = {
        EntityType.MOOSHROOM, EntityType.SNIFFER, EntityType.AXOLOTL,
        EntityType.STRIDER, EntityType.VILLAGER, EntityType.IRON_GOLEM
    };

    private final Random random = new Random();
    private final Set<UUID> waiting = new HashSet<>();
    private final Map<UUID, Location> checkpoints = new HashMap<>();
    private boolean spawningNpc;
    private int lavaY = 58;
    private YamlConfiguration islands;

    @Override
    public void onEnable() {
        new File(this.getDataFolder(), "players").mkdirs();
        this.islands = this.load(new File(this.getDataFolder(), "islands.yml"));
        if (this.islands == null) {
            throw new IllegalStateException("Poskozeny islands.yml");
        }
        for (String name : WORLDS) {
            World w = Bukkit.getWorld(name);
            if (w == null) {
                w = new WorldCreator(name).generator(new StepixHub$Empty()).createWorld();
            }
            if (w != null) {
                this.buildArena(w, name);
            }
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        this.buildHub();

        World hub = Bukkit.getWorld(HUB);
        if (hub != null) {
            for (int x = -2; x <= 1; x++) {
                for (int z = -2; z <= 1; z++) {
                    hub.addPluginChunkTicket(x, z, this);
                }
            }
        }

        this.spawnNpc(-15, SURV, "\u00a7a\u00a7lSURVIVAL");
        this.spawnNpc(-12, ONE, "\u00a7b\u00a7lONEBLOCK");
        this.spawnNpc(-9, SKY, "\u00a7e\u00a7lSKYBLOCK");
        this.spawnNpc(-6, SUMO, "\u00a7c\u00a7lSUMO");
        this.spawnNpc(-3, PARKOUR, "\u00a7a\u00a7lPARKOUR");
        this.spawnNpc(0, TNTRUN, "\u00a76\u00a7lTNT RUN");
        this.spawnNpc(3, LAVA, "\u00a74\u00a7lFLOOR IS LAVA");
        this.spawnNpc(6, KBFFA, "\u00a7d\u00a7lKB FFA");
        this.spawnNpc(9, BEDWARS, "\u00a7f\u00a7lBEDWARS");
        this.spawnNpc(12, MONEYCIV, "\u00a76\u00a7lMONEY CIV");

        Bukkit.getScheduler().runTaskTimer(this, this::tickLava, 100L, 100L);
    }

    private void tickLava() {
        World w = Bukkit.getWorld(LAVA);
        if (w == null || w.getPlayers().isEmpty()) {
            return;
        }
        if (lavaY > 95) {
            lavaY = 58;
        }
        for (int x = -12; x <= 12; x++) {
            for (int z = -12; z <= 12; z++) {
                Block b = w.getBlockAt(x, lavaY, z);
                if (b.getType() == Material.AIR) {
                    b.setType(Material.LAVA, false);
                }
            }
        }
        lavaY++;
    }

    private void buildArena(World w, String name) {
        if (name.equals(HUB) || name.equals(ONE) || name.equals(SKY)) {
            return;
        }
        if (w.getBlockAt(0, Y, 0).getType() != Material.AIR) {
            return;
        }
        if (name.equals(MONEYCIV)) {
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    w.getBlockAt(x, Y, z).setType(Material.SMOOTH_STONE, false);
                    for (int y = Y - 6; y < Y; y++) {
                        Material ore = switch (this.random.nextInt(12)) {
                            case 0, 1 -> Material.COAL_ORE;
                            case 2, 3 -> Material.IRON_ORE;
                            case 4 -> Material.GOLD_ORE;
                            case 5 -> Material.DIAMOND_ORE;
                            case 6 -> Material.EMERALD_ORE;
                            default -> Material.STONE;
                        };
                        w.getBlockAt(x, y, z).setType(ore, false);
                    }
                }
            }
            w.setSpawnLocation(0, Y + 1, 0);
            return;
        }
        Material floor = switch (name) {
            case SUMO -> Material.WHITE_CONCRETE;
            case PARKOUR -> Material.LIME_CONCRETE;
            case TNTRUN -> Material.TNT;
            case LAVA -> Material.STONE_BRICKS;
            case KBFFA -> Material.SANDSTONE;
            case BEDWARS -> Material.RED_WOOL;
            default -> Material.QUARTZ_BLOCK;
        };
        int r = name.equals(SUMO) ? 6 : 12;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                w.getBlockAt(x, Y, z).setType(floor, false);
            }
        }
        if (name.equals(PARKOUR)) {
            for (int i = 1; i <= 5; i++) {
                w.getBlockAt(0, Y + i, i * 4).setType(Material.LIGHT_WEIGHTED_PRESSURE_PLATE, false);
            }
        }
        w.setSpawnLocation(0, Y + 1, 0);
    }

    private Location hubSpawn() {
        return new Location(Bukkit.getWorld(HUB), 0.5, 65.0, 8.5, 180f, 0f);
    }

    private void buildHub() {
        World w = Bukkit.getWorld(HUB);
        if (w == null || w.getBlockAt(0, Y, 0).getType() != Material.AIR) {
            return;
        }
        for (int x = -22; x <= 22; x++) {
            for (int z = -22; z <= 22; z++) {
                double dist = Math.sqrt(x * x + z * z);
                if (dist > 22.0) {
                    continue;
                }
                Material mat = dist > 20.5 ? Material.STONE_BRICKS
                    : (dist > 14.0 && dist < 15.3) ? Material.SEA_LANTERN
                    : ((x + z) & 1) == 0 ? Material.SMOOTH_QUARTZ : Material.POLISHED_ANDESITE;
                w.getBlockAt(x, Y, z).setType(mat, false);
                w.getBlockAt(x, Y - 1, z).setType(Material.STONE_BRICKS, false);
                if (dist > 21.0) {
                    w.getBlockAt(x, Y + 1, z).setType(Material.STONE_BRICKS, false);
                }
            }
        }
        int[][] pillars = { {-14, -14}, {14, -14}, {-14, 14}, {14, 14} };
        for (int[] p : pillars) {
            for (int h = 1; h <= 5; h++) {
                w.getBlockAt(p[0], Y + h, p[1]).setType(Material.QUARTZ_PILLAR, false);
            }
            w.getBlockAt(p[0], Y + 6, p[1]).setType(Material.SEA_LANTERN, false);
        }
    }

    private void spawnNpc(int x, String tag, String name) {
        World hub = Bukkit.getWorld(HUB);
        if (hub == null) {
            return;
        }
        this.spawningNpc = true;
        LivingEntity npc = (LivingEntity) hub.spawnEntity(
            new Location(hub, x + 0.5, 65.0, -4.5, 0f, 0f), EntityType.VILLAGER
        );
        this.spawningNpc = false;
        npc.addScoreboardTag(tag);
        npc.setCustomName(name);
        npc.setCustomNameVisible(true);
        npc.setAI(false);
        npc.setGravity(false);
        npc.setSilent(true);
        npc.setInvulnerable(true);
        npc.setPersistent(false);
        npc.setRemoveWhenFarAway(false);
    }

    private int islandIndex(Player p, String worldName) {
        return this.islands.getInt(worldName + "." + p.getUniqueId(), -1);
    }

    private void goIsland(Player p, String worldName) {
        int idx = this.islandIndex(p, worldName);
        boolean created = idx < 0;
        World w = Bukkit.getWorld(worldName);
        if (w == null) {
            return;
        }
        if (created) {
            idx = this.islands.getInt(worldName + "-next", 0);
            this.islands.set(worldName + "-next", idx + 1);
            this.islands.set(worldName + "." + p.getUniqueId(), idx);
            if (!this.save(this.islands, new File(this.getDataFolder(), "islands.yml"))) {
                return;
            }
            if (worldName.equals(ONE)) {
                w.getBlockAt(idx * GAP, Y, 0).setType(Material.GRASS_BLOCK);
            } else {
                this.buildSkyIsland(w, idx * GAP);
            }
        }
        if (worldName.equals(ONE) && w.getBlockAt(idx * GAP, Y, 0).getType() == Material.AIR) {
            w.getBlockAt(idx * GAP, Y, 0).setType(Material.GRASS_BLOCK);
        }
        if (!p.teleport(this.islandSpawn(worldName, idx))) {
            return;
        }
        this.sync(p);
        if (created && worldName.equals(SKY)) {
            p.getInventory().addItem(
                new ItemStack(Material.LAVA_BUCKET, 1),
                new ItemStack(Material.ICE, 2),
                new ItemStack(Material.OAK_SAPLING, 2),
                new ItemStack(Material.BONE_MEAL, 8),
                new ItemStack(Material.WHEAT_SEEDS, 4),
                new ItemStack(Material.BREAD, 8)
            );
        }
    }

    private Location islandSpawn(String worldName, int idx) {
        return new Location(Bukkit.getWorld(worldName), idx * GAP + 0.5, 65.0, 0.5);
    }

    private void buildSkyIsland(World w, int ox) {
        for (int dx = -2; dx <= 3; dx++) {
            for (int dz = -2; dz <= 3; dz++) {
                if (!(dx > 0 && dz > 0)) {
                    w.getBlockAt(ox + dx, Y, dz).setType(Material.GRASS_BLOCK);
                    w.getBlockAt(ox + dx, Y - 1, dz).setType(Material.DIRT);
                    w.getBlockAt(ox + dx, Y - 2, dz).setType(Material.DIRT);
                }
            }
        }
        for (int h = 1; h <= 4; h++) {
            w.getBlockAt(ox - 2, Y + h, -2).setType(Material.OAK_LOG);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 4; dy <= 5; dy++) {
                    if ((dx != 0 || dz != 0 || dy == 5) && Math.abs(dx) + Math.abs(dz) < 4) {
                        w.getBlockAt(ox - 2 + dx, Y + dy, -2 + dz).setType(Material.OAK_LEAVES);
                    }
                }
            }
        }
    }

    private void oneBlockNext(Player p, int idx) {
        UUID id = p.getUniqueId();
        int broken = this.islands.getInt("broken." + id, 0) + 1;
        this.islands.set("broken." + id, broken);
        if (broken % 20 == 0) {
            this.save(this.islands, new File(this.getDataFolder(), "islands.yml"));
        }

        Material[] pool;
        EntityType[] mobs;
        if (broken < 100) {
            pool = OB_P1;
            mobs = MOB_EARLY;
        } else if (broken < 250) {
            pool = OB_P2;
            mobs = MOB_EARLY;
        } else if (broken < 500) {
            pool = OB_P3;
            mobs = MOB_MID;
        } else if (broken < 800) {
            pool = OB_P4;
            mobs = MOB_LATE;
        } else {
            pool = OB_P5;
            mobs = MOB_LATE;
        }

        Material next = pool[this.random.nextInt(pool.length)];
        World w = Bukkit.getWorld(ONE);
        if (w == null) {
            return;
        }
        Location blockLoc = new Location(w, idx * GAP, Y, 0);
        Location mobLoc = new Location(w, idx * GAP + 0.5, Y + 1.2, 0.5);

        Bukkit.getScheduler().runTaskLater(this, () -> {
            blockLoc.getBlock().setType(next, false);
            if (this.random.nextInt(100) < 10) {
                this.spawningNpc = true;
                Entity mob = w.spawnEntity(mobLoc, mobs[this.random.nextInt(mobs.length)]);
                this.spawningNpc = false;
                p.sendMessage("\u00a7aOneBlock \u00a77| Objevilo se \u00a7e" + mob.getType().name());
            }
        }, 1L);
    }

    private static String group(World w) {
        if (w == null) {
            return "hub";
        }
        return switch (w.getName()) {
            case HUB -> "hub";
            case ONE -> "oneblock";
            case SKY -> "skyblock";
            case SUMO -> "sumo";
            case PARKOUR -> "parkour";
            case TNTRUN -> "tntrun";
            case LAVA -> "floorislava";
            case KBFFA -> "kbffa";
            case BEDWARS -> "bedwars";
            case MONEYCIV -> "moneyciv";
            default -> "survival";
        };
    }

    private YamlConfiguration load(File file) {
        YamlConfiguration cfg = new YamlConfiguration();
        if (!file.exists()) {
            return cfg;
        }
        try {
            cfg.load(file);
            return cfg;
        } catch (Exception e) {
            this.getLogger().severe("Nelze nacist " + file + ": " + e);
            return null;
        }
    }

    private boolean save(YamlConfiguration cfg, File file) {
        try {
            File tmp = new File(file.getPath() + ".tmp");
            cfg.save(tmp);
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            this.getLogger().severe("Nelze ulozit " + file + ": " + e);
            return false;
        }
    }

    private File playerFile(Player p) {
        return new File(this.getDataFolder(), "players/" + p.getUniqueId() + ".yml");
    }

    private void store(Player p, YamlConfiguration cfg, String grp) {
        cfg.set(grp + ".inv", Arrays.asList(p.getInventory().getContents()));
        cfg.set(grp + ".ender", Arrays.asList(p.getEnderChest().getContents()));
        cfg.set(grp + ".level", p.getLevel());
        cfg.set(grp + ".exp", (double) p.getExp());
        cfg.set(grp + ".food", p.getFoodLevel());
    }

    private void restore(Inventory inv, List<?> items) {
        inv.clear();
        if (items != null) {
            inv.setContents(items.toArray(new ItemStack[0]));
        }
    }

    private void sync(Player p) {
        YamlConfiguration cfg = this.load(this.playerFile(p));
        if (cfg == null) {
            return;
        }
        String prev = cfg.getString("holding", "survival");
        String curr = group(p.getWorld());
        if (!prev.equals(curr)) {
            p.closeInventory();
            this.store(p, cfg, prev);
            cfg.set("holding", curr);
            if (!this.save(cfg, this.playerFile(p))) {
                return;
            }
            this.restore(p.getInventory(), cfg.getList(curr + ".inv"));
            this.restore(p.getEnderChest(), cfg.getList(curr + ".ender"));
            p.setLevel(cfg.getInt(curr + ".level", 0));
            p.setExp((float) cfg.getDouble(curr + ".exp", 0.0));
            p.setFoodLevel(cfg.getInt(curr + ".food", 20));
            p.saveData();
        }
        if (p.getGameMode() != GameMode.CREATIVE && p.getGameMode() != GameMode.SPECTATOR) {
            p.setGameMode(curr.equals("hub") ? GameMode.ADVENTURE : GameMode.SURVIVAL);
        }
        if (curr.equals("moneyciv")) {
            this.givePickaxe(p, this.pickLevel(p));
        }
    }

    private int pickLevel(Player p) {
        YamlConfiguration cfg = this.load(this.playerFile(p));
        return cfg == null ? 1 : Math.max(1, cfg.getInt("moneyciv.pick_level", 1));
    }

    private double balance(Player p) {
        YamlConfiguration cfg = this.load(this.playerFile(p));
        return cfg == null ? 0.0 : cfg.getDouble("moneyciv.balance", 0.0);
    }

    private void givePickaxe(Player p, int lvl) {
        Material mat = lvl >= 5 ? Material.NETHERITE_PICKAXE
            : lvl >= 4 ? Material.DIAMOND_PICKAXE
            : lvl >= 3 ? Material.IRON_PICKAXE
            : lvl >= 2 ? Material.STONE_PICKAXE
            : Material.WOODEN_PICKAXE;
        ItemStack pick = new ItemStack(mat);
        ItemMeta meta = pick.getItemMeta();
        if (meta != null) {
            meta.setDisplayName("\u00a76Money Krumpac Lv." + lvl);
            meta.addEnchant(Enchantment.EFFICIENCY, Math.min(lvl, 10), true);
            pick.setItemMeta(meta);
        }
        p.getInventory().setItem(0, pick);
    }

    private void rememberSurvival(Player p, Location loc) {
        YamlConfiguration cfg = this.load(this.playerFile(p));
        if (cfg == null) {
            return;
        }
        cfg.set("pos.world", loc.getWorld().getName());
        cfg.set("pos.x", loc.getX());
        cfg.set("pos.y", loc.getY());
        cfg.set("pos.z", loc.getZ());
        cfg.set("pos.yaw", (double) loc.getYaw());
        cfg.set("pos.pitch", (double) loc.getPitch());
        this.save(cfg, this.playerFile(p));
    }

    private void goSurvival(Player p) {
        YamlConfiguration cfg = this.load(this.playerFile(p));
        if (cfg == null) {
            return;
        }
        World w = Bukkit.getWorld(cfg.getString("pos.world", "-"));
        Location loc = w == null
            ? Bukkit.getWorlds().get(0).getSpawnLocation()
            : new Location(w, cfg.getDouble("pos.x", 0.0), cfg.getDouble("pos.y", 100.0),
                cfg.getDouble("pos.z", 0.0), (float) cfg.getDouble("pos.yaw", 0.0),
                (float) cfg.getDouble("pos.pitch", 0.0));
        p.teleport(loc);
        this.sync(p);
    }

    private void goHub(Player p) {
        if (p.teleport(this.hubSpawn())) {
            this.sync(p);
        }
    }

    private void goArena(Player p, String worldName) {
        World w = Bukkit.getWorld(worldName);
        if (w == null) {
            return;
        }
        if (p.teleport(w.getSpawnLocation())) {
            this.sync(p);
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            return true;
        }
        String name = cmd.getName().toLowerCase(Locale.ROOT);
        YamlConfiguration cfg = this.load(this.playerFile(p));
        if (cfg == null) {
            return true;
        }
        if (name.equals("money")) {
            p.sendMessage("\u00a76Money Civ \u00a77| Zustatek: \u00a7a$" + (int) this.balance(p));
            return true;
        }
        if (name.equals("upgrade")) {
            int lvl = this.pickLevel(p);
            double cost = lvl * 100.0;
            double bal = this.balance(p);
            if (bal < cost) {
                p.sendMessage("\u00a7cPotrebujes $" + (int) cost + " na level " + (lvl + 1) + ".");
                return true;
            }
            cfg.set("moneyciv.balance", bal - cost);
            cfg.set("moneyciv.pick_level", lvl + 1);
            this.save(cfg, this.playerFile(p));
            this.givePickaxe(p, lvl + 1);
            p.sendMessage("\u00a7aKrumpac vylepsen na level " + (lvl + 1) + "!");
            return true;
        }
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        this.sync(p);
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline() && p.getWorld().getName().equals(HUB)) {
                this.goHub(p);
            }
        }, 40L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void teleport(PlayerTeleportEvent e) {
        if (e.getTo() != null && group(e.getFrom().getWorld()).equals("survival")
                && !group(e.getTo().getWorld()).equals("survival")) {
            this.rememberSurvival(e.getPlayer(), e.getFrom());
        }
    }

    @EventHandler
    public void changed(PlayerChangedWorldEvent e) {
        this.sync(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void respawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        String g = group(p.getWorld());
        if (g.equals("survival")) {
            return;
        }
        String wn = p.getWorld().getName();
        int idx = (g.equals("oneblock") || g.equals("skyblock")) ? this.islandIndex(p, wn) : -1;
        e.setRespawnLocation(idx < 0 ? p.getWorld().getSpawnLocation() : this.islandSpawn(wn, idx));
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline()) {
                this.sync(p);
            }
        }, 1L);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void command(PlayerCommandPreprocessEvent e) {
        String raw = e.getMessage().substring(1).split(" ")[0].toLowerCase(Locale.ROOT);
        String cmd = raw.substring(raw.indexOf(':') + 1);
        Player p = e.getPlayer();
        String g = group(p.getWorld());
        if (cmd.equals("spawn") || cmd.equals("hub")) {
            e.setCancelled(true);
            if (!g.equals("survival")) {
                this.goHub(p);
                return;
            }
            if (!this.waiting.add(p.getUniqueId())) {
                return;
            }
            p.sendMessage("\u00a7eTeleport na spawn za 3 sekundy, pri zraneni se zrusi.");
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (this.waiting.remove(p.getUniqueId()) && p.isOnline()) {
                    this.goHub(p);
                }
            }, 60L);
        } else if (!g.equals("survival") && !ALLOWED.contains(cmd)) {
            e.setCancelled(true);
            p.sendMessage("\u00a7cTenhle prikaz funguje jen v survivalu.");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void click(PlayerInteractEntityEvent e) {
        if (!e.getRightClicked().getWorld().getName().equals(HUB)) {
            return;
        }
        Set<String> tags = e.getRightClicked().getScoreboardTags();
        Player p = e.getPlayer();
        e.setCancelled(true);
        if (tags.contains(SURV)) {
            this.goSurvival(p);
        } else if (tags.contains(ONE) || tags.contains(SKY)) {
            this.goIsland(p, tags.contains(ONE) ? ONE : SKY);
        } else {
            for (String w : WORLDS) {
                if (!w.equals(HUB) && tags.contains(w)) {
                    this.goArena(p, w);
                    return;
                }
            }
        }
    }

    private boolean mayBuild(Player p, Block b) {
        String g = group(b.getWorld());
        return switch (g) {
            case "survival", "bedwars" -> true;
            case "hub", "sumo", "parkour", "tntrun", "floorislava", "kbffa" -> p.getGameMode() == GameMode.CREATIVE;
            case "moneyciv" -> b.getY() < Y && b.getY() >= Y - 6 && Math.abs(b.getX()) <= 6 && Math.abs(b.getZ()) <= 6;
            default -> {
                int idx = this.islandIndex(p, b.getWorld().getName());
                yield idx >= 0 && Math.abs(b.getX() - idx * GAP) < RADIUS && Math.abs(b.getZ()) < RADIUS;
            }
        };
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void broke(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Block b = e.getBlock();
        if (!this.mayBuild(p, b)) {
            e.setCancelled(true);
            return;
        }
        String wn = b.getWorld().getName();
        if (wn.equals(ONE)) {
            int idx = this.islandIndex(p, ONE);
            if (b.getX() == idx * GAP && b.getY() == Y && b.getZ() == 0) {
                this.oneBlockNext(p, idx);
            }
        } else if (wn.equals(MONEYCIV)) {
            double reward = switch (b.getType()) {
                case COAL_ORE -> 12;
                case IRON_ORE -> 25;
                case GOLD_ORE -> 60;
                case DIAMOND_ORE -> 150;
                case EMERALD_ORE -> 300;
                default -> 5;
            };
            YamlConfiguration cfg = this.load(this.playerFile(p));
            if (cfg != null) {
                double bal = cfg.getDouble("moneyciv.balance", 0.0) + reward;
                cfg.set("moneyciv.balance", bal);
                this.save(cfg, this.playerFile(p));
            }
            Location loc = b.getLocation();
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (loc.getBlock().getType() == Material.AIR) {
                    Material nextOre = switch (this.random.nextInt(12)) {
                        case 0, 1 -> Material.COAL_ORE;
                        case 2, 3 -> Material.IRON_ORE;
                        case 4 -> Material.GOLD_ORE;
                        case 5 -> Material.DIAMOND_ORE;
                        case 6 -> Material.EMERALD_ORE;
                        default -> Material.STONE;
                    };
                    loc.getBlock().setType(nextOre, false);
                }
            }, 60L);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void place(BlockPlaceEvent e) {
        if (!this.mayBuild(e.getPlayer(), e.getBlock())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void move(PlayerMoveEvent e) {
        Player p = e.getPlayer();
        String g = group(p.getWorld());
        if (g.equals("tntrun")) {
            Block below = p.getLocation().clone().subtract(0, 1, 0).getBlock();
            if (below.getType() == Material.TNT) {
                Bukkit.getScheduler().runTaskLater(this, () -> {
                    if (below.getType() == Material.TNT) {
                        below.setType(Material.AIR, false);
                    }
                }, 8L);
            }
        } else if (g.equals("parkour")) {
            if (p.getLocation().getBlock().getType() == Material.LIGHT_WEIGHTED_PRESSURE_PLATE) {
                this.checkpoints.put(p.getUniqueId(), p.getLocation());
            }
            if (p.getLocation().getY() < 45) {
                p.teleport(this.checkpoints.getOrDefault(p.getUniqueId(), p.getWorld().getSpawnLocation()));
            }
        } else if ((g.equals("sumo") || g.equals("floorislava")) && p.getLocation().getY() < 45) {
            p.teleport(p.getWorld().getSpawnLocation());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void damage(EntityDamageEvent e) {
        String g = group(e.getEntity().getWorld());
        if (g.equals("hub") || g.equals("parkour") || g.equals("moneyciv")) {
            e.setCancelled(true);
        } else {
            this.waiting.remove(e.getEntity().getUniqueId());
        }
    }

    @EventHandler
    public void food(FoodLevelChangeEvent e) {
        String g = group(e.getEntity().getWorld());
        if (g.equals("hub") || g.equals("sumo") || g.equals("parkour") || g.equals("kbffa") || g.equals("moneyciv")) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void mobs(CreatureSpawnEvent e) {
        if (!this.spawningNpc && e.getLocation().getWorld().getName().equals(HUB)) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void portal(PlayerPortalEvent e) {
        if (!group(e.getPlayer().getWorld()).equals("survival")) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void portalMade(PortalCreateEvent e) {
        if (!group(e.getWorld()).equals("survival")) {
            e.setCancelled(true);
        }
    }
}
