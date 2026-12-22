package vn.anarchy;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AnarchyCore extends JavaPlugin implements Listener {

    private final Random random = new Random();
    private final List<UUID> rtpQueue = new ArrayList<>();
    private static final int RTP_RADIUS = 3000;
    private static final Pattern RATE_SIGN_PATTERN = Pattern.compile("^@\\s*(\\d+(?:\\.\\d+)?)$");

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("AnarchyCore v1.0 (RTPQueue + BaseRate Sign) da hoat dong!");
    }

    // --- 1. CHẤM ĐIỂM BASE BẰNG BIỂN (@<điểm> -> Base Rate / Tên / ?/10) ---
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSignChange(SignChangeEvent event) {
        Component line0 = event.line(0);
        if (line0 == null) return;

        String rawText = PlainTextComponentSerializer.plainText().serialize(line0).trim();
        Matcher matcher = RATE_SIGN_PATTERN.matcher(rawText);

        if (matcher.matches()) {
            String rawScore = new BigDecimal(matcher.group(1)).stripTrailingZeros().toPlainString();
            Player player = event.getPlayer();

            event.line(0, MiniMessage.miniMessage().deserialize("<rainbow><bold>Base Rate</bold></rainbow>"));
            event.line(1, Component.text(player.getName(), NamedTextColor.GOLD));
            event.line(2, Component.text(rawScore + "/10", NamedTextColor.GREEN, TextDecoration.BOLD));
            event.line(3, Component.empty());

            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.3f);
        }
    }

    // --- 2. TÌM VỊ TRÍ AN TOÀN & GHÉP KÈO PVP (/RTPQUEUE) ---
    private Location findSafeLocation(World world, int centerX, int centerZ, int radius) {
        for (int attempt = 0; attempt < 30; attempt++) {
            int x = centerX + random.nextInt(radius * 2 + 1) - radius;
            int z = centerZ + random.nextInt(radius * 2 + 1) - radius;
            Block highest = world.getHighestBlockAt(x, z);
            Material mat = highest.getType();
            if (mat.isSolid() && mat != Material.LAVA && mat != Material.WATER && mat != Material.CACTUS && mat != Material.MAGMA_BLOCK) {
                return highest.getLocation().add(0.5, 1.0, 0.5);
            }
        }
        return world.getSpawnLocation();
    }

    private void tryMatchRtpQueue() {
        rtpQueue.removeIf(uuid -> Bukkit.getPlayer(uuid) == null);
        if (rtpQueue.size() < 2) return;

        Player p1 = Bukkit.getPlayer(rtpQueue.remove(0));
        Player p2 = Bukkit.getPlayer(rtpQueue.remove(0));
        if (p1 == null || p2 == null) return;

        World world = Bukkit.getWorlds().get(0);
        Location spawn = world.getSpawnLocation();
        Location center = findSafeLocation(world, spawn.getBlockX(), spawn.getBlockZ(), RTP_RADIUS);

        Location loc1 = center.clone().add(-8, 0, 0);
        loc1.setY(world.getHighestBlockYAt(loc1) + 1.0);
        loc1.setYaw(-90f);

        Location loc2 = center.clone().add(8, 0, 0);
        loc2.setY(world.getHighestBlockYAt(loc2) + 1.0);
        loc2.setYaw(90f);

        p1.teleport(loc1);
        p2.teleport(loc2);

        String matchMsg = "§c§l[RTP QUEUE] §aĐã tìm thấy đối thủ! §e" + p1.getName() + " §fvs §e" + p2.getName() + " §c- CHIẾN!";
        p1.sendMessage(matchMsg);
        p2.sendMessage(matchMsg);
        p1.playSound(p1.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.7f, 1.3f);
        p2.playSound(p2.getLocation(), Sound.ENTITY_WITHER_SPAWN, 0.7f, 1.3f);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        rtpQueue.remove(event.getPlayer().getUniqueId());
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!command.getName().equalsIgnoreCase("rtpqueue")) return false;

        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cChỉ người chơi mới có thể tìm trận!");
            return true;
        }

        UUID uuid = player.getUniqueId();
        if (rtpQueue.contains(uuid)) {
            rtpQueue.remove(uuid);
            player.sendMessage("§e§l[RTP QUEUE] §cBạn đã rời khỏi hàng chờ tìm trận PvP.");
        } else {
            rtpQueue.add(uuid);
            player.sendMessage("§a§l[RTP QUEUE] §fĐã vào hàng chờ tìm đối thủ PvP! (Gõ lại §e/rtpq §fđể hủy)");
            tryMatchRtpQueue();
        }
        return true;
    }
}
