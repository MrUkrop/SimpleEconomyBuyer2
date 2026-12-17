package com.example.economy;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

public class CoinManager {
    private final SimpleEconomyBuyer plugin;
    private final NamespacedKey coinKey;

    public CoinManager(SimpleEconomyBuyer plugin) {
        this.plugin = plugin;
        this.coinKey = new NamespacedKey(plugin, "asur_coin");
    }

    public Material getCoinMaterial() {
        Material m = Material.matchMaterial(plugin.getConfig().getString("coins.item-material", "SUNFLOWER"));
        return m != null ? m : Material.SUNFLOWER;
    }

    public ItemStack createPhysicalCoin(int amount) {
        ItemStack item = new ItemStack(getCoinMaterial(), Math.min(64, Math.max(1, amount)));
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(plugin.getConfig().getString("coins.item-name", "§6Монета Asur"));
            meta.setLore(List.of("§7Номинал: §e" + amount + " монет", "§7ПКМ или /coins deposit — зачислить"));
            meta.getPersistentDataContainer().set(coinKey, PersistentDataType.INTEGER, amount);
            item.setItemMeta(meta);
        }
        return item;
    }

    public int getPhysicalCoinValue(ItemStack item) {
        if (item == null || item.getType().isAir()) return 0;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return 0;
        Integer val = meta.getPersistentDataContainer().get(coinKey, PersistentDataType.INTEGER);
        if (val != null && val > 0) return val;
        if (plugin.getConfig().getBoolean("coins.mobcoins-compat", true) && item.getType() == getCoinMaterial()) {
            String name = meta.hasDisplayName() ? meta.getDisplayName().toLowerCase() : "";
            if (name.contains("монет")) return item.getAmount();
        }
        return 0;
    }

    public int depositAll(Player player) {
        int total = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null) continue;
            int val = getPhysicalCoinValue(item);
            if (val > 0) { total += val * item.getAmount(); item.setAmount(0); }
        }
        if (total > 0) plugin.getEconomyManager().addCoins(player.getUniqueId(), total);
        return total;
    }

    public boolean withdraw(Player player, int amount) {
        if (amount <= 0 || !plugin.getEconomyManager().takeCoins(player.getUniqueId(), amount)) return false;
        int left = amount;
        while (left > 0) {
            int stack = Math.min(64, left);
            player.getInventory().addItem(createPhysicalCoin(stack));
            left -= stack;
        }
        return true;
    }
}
