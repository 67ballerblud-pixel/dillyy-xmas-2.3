package me.fix.xmas;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.trait.SkinTrait;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Citizens player NPC and physical advent calendar display. */
final class AdventNpc implements Listener {
    private static final String DISPLAY_TAG = "dillyxmas_advent_display";
    private static final String NPC_DATA_KEY = "dillyxmas_advent_santa_id";
    private static final String SKIN_OWNER = "b9nja";
    private final Xmas plugin;
    private NPC santa;
    private Location anchor;

    AdventNpc(Xmas plugin) {
        this.plugin = plugin;
        loadAnchor();
        removeOldDisplays();
        if (anchor != null) {
            buildCalendarDisplay();
            spawnSanta();
        }
    }

    boolean configured() { return anchor != null; }

    void shutdown() {
        if (santa != null && santa.isSpawned()) santa.despawn();
        santa = null;
        removeOldDisplays();
    }

    void setAt(Player admin) {
        removeDisplayEntities();
        if (santa != null) {
            if (santa.isSpawned()) santa.despawn();
            santa.destroy();
            santa = null;
        }
        anchor = admin.getLocation().getBlock().getLocation().add(0.5, 0, 0.5);
        anchor.setYaw(admin.getLocation().getYaw());
        anchor.setPitch(0);
        plugin.data().set("advent-npc.world", anchor.getWorld().getName());
        plugin.data().set("advent-npc.x", anchor.getX());
        plugin.data().set("advent-npc.y", anchor.getY());
        plugin.data().set("advent-npc.z", anchor.getZ());
        plugin.data().set("advent-npc.yaw", anchor.getYaw());
        plugin.data().set("advent-npc.pitch", 0);
        plugin.data().set(NPC_DATA_KEY, null);
        plugin.saveData();
        buildCalendarDisplay();
        spawnSanta();
        plugin.msg(admin, "&aSanta and the Advent Calendar have been set here.");
    }

    void remove(Player admin) {
        if (santa != null) {
            if (santa.isSpawned()) santa.despawn();
            santa.destroy();
            santa = null;
        } else {
            NPC saved = getSavedNpc();
            if (saved != null) {
                if (saved.isSpawned()) saved.despawn();
                saved.destroy();
            }
        }
        removeDisplayEntities();
        plugin.data().set("advent-npc", null);
        plugin.data().set(NPC_DATA_KEY, null);
        plugin.saveData();
        anchor = null;
        plugin.msg(admin, "&aSanta and the Advent Calendar were removed.");
    }

    private void loadAnchor() {
        String worldName = plugin.data().getString("advent-npc.world");
        if (worldName == null) return;
        var world = Bukkit.getWorld(worldName);
        if (world == null) return;
        anchor = new Location(world,
                plugin.data().getDouble("advent-npc.x"),
                plugin.data().getDouble("advent-npc.y"),
                plugin.data().getDouble("advent-npc.z"),
                (float) plugin.data().getDouble("advent-npc.yaw"), 0);
    }

    private NPC getSavedNpc() {
        int id = plugin.data().getInt(NPC_DATA_KEY, -1);
        return id < 0 ? null : CitizensAPI.getNPCRegistry().getById(id);
    }

    private void spawnSanta() {
        if (anchor == null) return;
        NPC saved = getSavedNpc();
        if (saved != null) {
            santa = saved;
            if (santa.isSpawned()) santa.despawn();
        } else {
            santa = CitizensAPI.getNPCRegistry().createNPC(org.bukkit.entity.EntityType.PLAYER, "Santa");
            plugin.data().set(NPC_DATA_KEY, santa.getId());
            plugin.saveData();
        }
        SkinTrait skin = santa.getOrAddTrait(SkinTrait.class);
        skin.setShouldUpdateSkins(false);
        skin.setSkinName(plugin.getConfig().getString("advent-npc.skin-owner", SKIN_OWNER), true);
        santa.setProtected(true);
        santa.spawn(anchor.clone());
    }

    private void removeOldDisplays() {
        for (var world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getScoreboardTags().contains(DISPLAY_TAG)) entity.remove();
            }
        }
    }

    private void removeDisplayEntities() {
        for (var world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity.getScoreboardTags().contains(DISPLAY_TAG)) entity.remove();
            }
        }
    }

    private void buildCalendarDisplay() {
        if (anchor == null) return;

        Vector forward = anchor.getDirection().setY(0).normalize();
        if (forward.lengthSquared() < 0.01) forward = new Vector(0, 0, 1);
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());

        // Santa stays at the configured anchor. The calendar is built beside him,
        // not behind him, so the NPC cannot obscure the presents or their labels.
        Location center = anchor.clone().add(right.clone().multiply(3.35)).add(0, 2.35, 0);
        Vector front = forward.clone().multiply(0.30);

        // Main wooden backing, with a visible gold inner trim and chunky timber frame.
        spawnBlock(center.clone().add(forward.clone().multiply(-0.10)),
                Material.DARK_OAK_PLANKS, 5.15f, 5.05f, 0.32f, forward, right);
        spawnBlock(center.clone().add(forward.clone().multiply(0.10)),
                Material.SPRUCE_PLANKS, 4.82f, 4.72f, 0.16f, forward, right);

        // Frame rails and corner caps.
        spawnBlock(center.clone().add(0, 2.48, 0).add(front), Material.SPRUCE_LOG,
                5.35f, 0.22f, 0.24f, forward, right);
        spawnBlock(center.clone().add(0, -2.48, 0).add(front), Material.SPRUCE_LOG,
                5.35f, 0.22f, 0.24f, forward, right);
        for (int side : new int[]{-1, 1}) {
            spawnBlock(center.clone().add(right.clone().multiply(side * 2.57)).add(front),
                    Material.SPRUCE_LOG, 0.22f, 4.95f, 0.24f, forward, right);
            for (int y : new int[]{-1, 1}) {
                spawnBlock(center.clone().add(right.clone().multiply(side * 2.57))
                                .add(0, y * 2.43, 0).add(forward.clone().multiply(0.16)),
                        Material.GOLD_BLOCK, 0.30f, 0.30f, 0.30f, forward, right);
            }
        }

        // Header sits above the presents, not over Santa.
        spawnText(center.clone().add(0, 2.78, 0).add(front),
                "&c&lDILLY SMP  &6&lADVENT CALENDAR", 2.8f);
        spawnText(center.clone().add(0, 2.52, 0).add(front),
                "&f&l25 DAYS OF CHRISTMAS", 1.5f);

        // Five-by-five gift grid. Each present has its own number directly below it.
        double spacing = 0.82;
        for (int day = 1; day <= 25; day++) {
            int row = (day - 1) / 5;
            int col = (day - 1) % 5;
            Location cell = center.clone()
                    .add(right.clone().multiply((col - 2) * spacing))
                    .add(0, (2 - row) * spacing, 0)
                    .add(front);

            Material gift = switch (day % 3) {
                case 0 -> Material.WHITE_SHULKER_BOX;
                case 1 -> Material.RED_SHULKER_BOX;
                default -> Material.GREEN_SHULKER_BOX;
            };
            spawnItem(cell, gift, 0.60f, forward);

            // A small gold ribbon accent on each individual present.
            spawnItem(cell.clone().add(0, 0.20, 0).add(forward.clone().multiply(0.10)),
                    Material.GOLD_NUGGET, 0.19f, forward);

            spawnText(cell.clone().add(0, -0.39, 0).add(forward.clone().multiply(0.12)),
                    String.format("&6&l%02d", day), 0.42f);
        }

        // Festive garland and alternating red/green/gold lights across the top.
        for (int i = -5; i <= 5; i++) {
            Location garland = center.clone().add(right.clone().multiply(i * 0.43))
                    .add(0, 2.30, 0).add(front.clone().multiply(0.12));
            spawnItem(garland, Material.GLOW_BERRIES, 0.25f, forward);
        }
        Material[] lightColors = {Material.REDSTONE_TORCH, Material.LANTERN, Material.SOUL_LANTERN};
        for (int side : new int[]{-1, 1}) {
            for (int row = -2; row <= 2; row++) {
                Location light = center.clone().add(right.clone().multiply(side * 2.70))
                        .add(0, row * 0.78, 0).add(front.clone().multiply(0.18));
                spawnItem(light, lightColors[Math.floorMod(row + side, lightColors.length)],
                        0.24f, forward);
            }
        }

        // Small snowy evergreen accents at the upper corners.
        for (int side : new int[]{-1, 1}) {
            Location sprig = center.clone().add(right.clone().multiply(side * 2.35))
                    .add(0, 2.12, 0).add(front.clone().multiply(0.18));
            spawnItem(sprig, Material.SPRUCE_LEAVES, 0.34f, forward);
        }

        // A simple label above Santa; no floating /advent text in front of his body.
        spawnText(anchor.clone().add(0, 2.35, 0).add(forward.clone().multiply(0.18)),
                "&e&l✦ &c&lSANTA &e&l✦", 1.1f);
    }

    private void spawnBlock(Location at, Material material, float width, float height, float depth,
                            Vector forward, Vector right) {
        BlockData data = material.createBlockData();
        at.getWorld().spawn(at, BlockDisplay.class, display -> {
            display.setBlock(data);
            display.setBillboard(Display.Billboard.FIXED);
            display.setTransformation(new Transformation(
                    new Vector3f(-width / 2f, -height / 2f, -depth / 2f),
                    new Quaternionf(), new Vector3f(width, height, depth), new Quaternionf()));
            display.setRotation(anchor.getYaw(), 0);
            display.setPersistent(false);
            display.addScoreboardTag(DISPLAY_TAG);
        });
    }

    private void spawnItem(Location at, Material material, float scale, Vector forward) {
        at.getWorld().spawn(at, ItemDisplay.class, display -> {
            display.setItemStack(new org.bukkit.inventory.ItemStack(material));
            display.setBillboard(Display.Billboard.FIXED);
            display.setTransformation(new Transformation(new Vector3f(-scale / 2f, -scale / 2f, 0),
                    new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
            display.setRotation(anchor.getYaw(), 0);
            display.setPersistent(false);
            display.addScoreboardTag(DISPLAY_TAG);
        });
    }

    private void spawnText(Location at, String legacy, float width) {
        at.getWorld().spawn(at, TextDisplay.class, text -> {
            text.text(Xmas.c(legacy));
            text.setBillboard(Display.Billboard.FIXED);
            text.setAlignment(TextDisplay.TextAlignment.CENTER);
            text.setSeeThrough(false);
            text.setShadowed(true);
            text.setBackgroundColor(Color.fromARGB(150, 20, 12, 8));
            text.setLineWidth(Math.max(80, (int) (width * 100)));
            text.setPersistent(false);
            text.addScoreboardTag(DISPLAY_TAG);
        });
    }

    @EventHandler
    public void onSantaClick(NPCRightClickEvent event) {
        if (santa == null || event.getNPC().getId() != santa.getId()) return;
        event.setCancelled(true);
        Player player = event.getClicker();
        plugin.advent().open(player);
        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_CHEST_OPEN, 0.8f, 1.2f);
    }

    @EventHandler
    public void onDisplayDamage(EntityDamageEvent event) {
        if (event.getEntity().getScoreboardTags().contains(DISPLAY_TAG)) event.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Citizens handles player NPC visibility for newly joining players.
    }
}
