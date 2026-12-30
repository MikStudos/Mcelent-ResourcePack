package ru.mikstudos.mikresourcepack;

import com.sun.net.httpserver.HttpServer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import java.util.Map;
import java.util.HashMap;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;

public final class MikResourcePack extends JavaPlugin implements Listener {
    private HttpServer http;
    private Path zip;

    @Override public void onEnable() {
        saveDefaultConfig();
        zip = getDataFolder().toPath().resolve(getConfig().getString("resource-pack.file", "resourcepack.zip"));
        try { Files.createDirectories(getDataFolder().toPath()); } catch (IOException e) { getLogger().severe(e.getMessage()); }
        getServer().getPluginManager().registerEvents(this, this);
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new McelentExpansion(this).register();
            getLogger().info("Mcelent rank placeholders registered.");
        } else {
            getLogger().warning("PlaceholderAPI not found; rank placeholders are disabled.");
        }
        startHttp();
        getLogger().info("MikResourcePack enabled. Put resourcepack.zip in the plugin folder.");
    }

    private void startHttp() {
        if (!getConfig().getBoolean("http.enabled", true)) return;
        try {
            http = HttpServer.create(new InetSocketAddress(getConfig().getString("http.bind", "0.0.0.0"), getConfig().getInt("http.port", 8123)), 0);
            http.createContext("/resourcepack.zip", exchange -> {
                if (!Files.isRegularFile(zip)) {
                    byte[] msg = "Resource pack ZIP is missing.".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(404, msg.length);
                    try (var out = exchange.getResponseBody()) { out.write(msg); }
                    return;
                }
                exchange.getResponseHeaders().set("Content-Type", "application/zip");
                exchange.sendResponseHeaders(200, Files.size(zip));
                try (var out = exchange.getResponseBody()) { Files.copy(zip, out); }
            });
            http.start();
        } catch (IOException e) { getLogger().severe("HTTP server failed: " + e.getMessage()); }
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        if (!getConfig().getBoolean("resource-pack.send-on-join", true)) return;
        Bukkit.getScheduler().runTaskLater(this, () -> sendPack(event.getPlayer()), 40L);
    }

    private void sendPack(org.bukkit.entity.Player player) {
        String url = getConfig().getString("http.public-url", "");
        if (!Files.isRegularFile(zip)) { player.sendMessage(ChatColor.RED + "Ресурс-пак ещё не загружен администратором."); return; }
        if (url == null || url.isBlank() || url.contains("YOUR_SERVER_IP")) { player.sendMessage(ChatColor.RED + "Адрес ресурс-пака не настроен."); return; }
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(zip));
            player.setResourcePack(url, hash, getConfig().getBoolean("resource-pack.required", false));
        } catch (Exception e) { getLogger().warning("Pack send failed: " + e.getMessage()); }
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("mikresourcepack.admin")) { sender.sendMessage(ChatColor.RED + "Нет прав."); return true; }
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            reloadConfig();
            sender.sendMessage(ChatColor.GREEN + "Конфиг перезагружен. Для изменения HTTP-порта перезапусти сервер.");
            return true;
        }
        sender.sendMessage(ChatColor.YELLOW + "Использование: /mikrpack reload");
        return true;
    }

    @Override public void onDisable() { if (http != null) http.stop(0); }

    private static final class McelentExpansion extends PlaceholderExpansion {
        private final MikResourcePack plugin;
        private final Map<String, String> glyphs = new HashMap<>();

        McelentExpansion(MikResourcePack plugin) {
            this.plugin = plugin;
            String[] ranks = {"igrok","vip","pro","titan","amethyst","gold","skeleton","geroy","dobry","zeus","ser","minister","mrbro","glavpom","mlpom","stpom","mlmoder","moder","stmoder","bog","podpischik","mladmin","admin","stadmin","sovladelec","vladelec","mechnik"};
            for (int i = 0; i < ranks.length; i++) glyphs.put(ranks[i], String.valueOf((char)(0xE000 + i)));
        }
        @Override public String getIdentifier() { return "mcelent_pack"; }
        @Override public String getAuthor() { return "MikStudos"; }
        @Override public String getVersion() { return plugin.getDescription().getVersion(); }
        @Override public boolean persist() { return true; }
        @Override public String onRequest(OfflinePlayer player, String params) {
            return glyphs.getOrDefault(params.toLowerCase(java.util.Locale.ROOT), "");
        }
    }
}
