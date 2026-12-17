package com.example.economy;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.*;

public class PlaceholderManager extends PlaceholderExpansion {
    private final SimpleEconomyBuyer plugin;
    private final DecimalFormat formatter;
    private List<TopEntry> cachedTop = new ArrayList<>();
    private long lastUpdate = 0;
    private static final long CACHE_MS = 15_000L;
    public record TopEntry(String name, double value) {}

    public PlaceholderManager(SimpleEconomyBuyer plugin) {
        this.plugin = plugin;
        DecimalFormatSymbols s = new DecimalFormatSymbols(Locale.US);
        s.setGroupingSeparator(',');
        this.formatter = new DecimalFormat("#,##0.##", s);
    }

    @Override public @NotNull String getIdentifier() { return "asur"; }
    @Override public @NotNull String getAuthor() { return "AsuraMine"; }
    @Override public @NotNull String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        String p = params.toLowerCase();
        if (p.startsWith("top_")) return handleTop(p);
        if (player == null) return null;
        UUID uuid = player.getUniqueId();
        return switch (p) {
            case "coins" -> formatter.format(plugin.getEconomyManager().getCoins(uuid));
            case "coins_int" -> String.valueOf((long) plugin.getEconomyManager().getCoins(uuid));
            case "coins_raw" -> String.valueOf(plugin.getEconomyManager().getCoins(uuid));
            case "money", "balance", "bal" -> formatter.format(plugin.getEconomyManager().getBalance(uuid));
            case "money_int", "balance_int" -> String.valueOf((long) plugin.getEconomyManager().getBalance(uuid));
            case "money_raw", "balance_raw" -> String.valueOf(plugin.getEconomyManager().getBalance(uuid));
            case "level" -> String.valueOf(plugin.getBuyerManager().getPlayerLevel(uuid));
            case "xp" -> String.valueOf(plugin.getBuyerManager().getPlayerXp(uuid));
            case "xp_needed" -> String.valueOf(plugin.getBuyerManager().getXpNeededForLevel(plugin.getBuyerManager().getPlayerLevel(uuid)));
            case "multiplier" -> String.format(Locale.US, "%.2f", plugin.getBuyerManager().getPlayerMultiplier(uuid));
            default -> null;
        };
    }

    private String handleTop(String p) {
        String[] parts = p.split("_");
        if (parts.length != 3) return null;
        int pos; try { pos = Integer.parseInt(parts[1]); } catch (NumberFormatException e) { return null; }
        if (pos < 1 || pos > 10) return null;
        String type = parts[2];
        refreshTopIfNeeded();
        if (pos > cachedTop.size()) return type.equals("name") ? "—" : "0";
        TopEntry entry = cachedTop.get(pos - 1);
        return type.equals("name") ? entry.name() : type.equals("value") ? formatter.format(entry.value()) : null;
    }

    private void refreshTopIfNeeded() {
        long now = System.currentTimeMillis();
        if (now - lastUpdate < CACHE_MS) return;
        List<Map.Entry<UUID, Double>> raw = plugin.getDatabase().getTopEarners(10);
        List<TopEntry> list = new ArrayList<>();
        for (var e : raw) {
            String name = Bukkit.getOfflinePlayer(e.getKey()).getName();
            list.add(new TopEntry(name != null ? name : "Неизвестный", e.getValue()));
        }
        cachedTop = list; lastUpdate = now;
    }
}
