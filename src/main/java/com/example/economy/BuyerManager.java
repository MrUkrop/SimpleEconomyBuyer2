package com.example.economy;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import java.util.UUID;

public class BuyerManager {
    private final SimpleEconomyBuyer plugin;
    private final Database db;

    public BuyerManager(SimpleEconomyBuyer plugin, Database db) { this.plugin = plugin; this.db = db; }

    public double getEffectivePrice(Material mat, Player player) {
        Double base = plugin.getPrices().get(mat.name());
        if (base == null) return 0;
        return base * getGlobalMultiplier(mat) * getPlayerMultiplier(player.getUniqueId());
    }

    public double getGlobalMultiplier(Material mat) {
        long sold = db.getSoldToday(mat.name());
        int threshold = plugin.getConfig().getInt("dynamic.threshold", 1000);
        double minMult = plugin.getConfig().getDouble("dynamic.min-multiplier", 0.2);
        return Math.max(minMult, 1.0 / (1.0 + (double) sold / threshold));
    }

    public double getPlayerMultiplier(UUID uuid) {
        int level = db.getLevelData(uuid)[0];
        double perLevel = plugin.getConfig().getDouble("leveling.multiplier-per-level", 0.05);
        return 1.0 + (level - 1) * perLevel;
    }

    public int getPlayerLevel(UUID uuid) { return db.getLevelData(uuid)[0]; }
    public int getPlayerXp(UUID uuid) { return db.getLevelData(uuid)[1]; }
    public int getXpNeededForLevel(int level) { return plugin.getConfig().getInt("leveling.xp-base", 1000) * level; }

    public void recordSale(Player player, Material mat, int amount, double earned) {
        db.addSoldToday(mat.name(), amount);
        db.addTotalEarned(player.getUniqueId(), earned);
        double coinsPercent = plugin.getConfig().getDouble("leveling.asur-coins-percent", 0.0);
        if (coinsPercent > 0 && earned > 0) plugin.getEconomyManager().addCoins(player.getUniqueId(), earned * coinsPercent);

        int xpGain = (int) Math.round(earned * plugin.getConfig().getDouble("leveling.xp-per-coin", 1.0));
        if (xpGain <= 0) return;
        int[] data = db.getLevelData(player.getUniqueId());
        int level = data[0], xp = data[1] + xpGain;
        int needed = getXpNeededForLevel(level);
        while (xp >= needed) {
            xp -= needed; level++; needed = getXpNeededForLevel(level);
            player.sendMessage("§6§lСкупщик повышен! §eУровень " + level);
        }
        db.saveLevelData(player.getUniqueId(), level, xp);
    }
}
