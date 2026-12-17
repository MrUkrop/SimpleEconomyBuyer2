package com.example.economy;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.*;

public class BuyerGui {
    public static void openMainMenu(Player player, SimpleEconomyBuyer plugin) {
        Map<String, Category> categories = plugin.getCategories();
        int size = Math.max(9, Math.min(54, ((categories.size() + 8) / 9) * 9));
        BuyerGuiHolder holder = new BuyerGuiHolder();
        Inventory inv = Bukkit.createInventory(holder, size, "§8Скупщик — категории");
        holder.setInventory(inv);
        int slot = 0;
        for (Map.Entry<String, Category> entry : categories.entrySet()) {
            if (slot >= size) break;
            Category cat = entry.getValue();
            ItemStack item = new ItemStack(cat.icon());
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(cat.name());
                meta.setLore(List.of("§7Предметов: §f" + cat.materials().size(), "", "§eНажмите для открытия"));
                item.setItemMeta(meta);
            }
            inv.setItem(slot, item);
            holder.getSlotToCategory().put(slot, entry.getKey());
            slot++;
        }
        player.openInventory(inv);
    }

    public static void openCategory(Player player, SimpleEconomyBuyer plugin, String categoryId) {
        Category cat = plugin.getCategories().get(categoryId);
        if (cat == null) return;
        int rows = (cat.materials().size() + 1 + 8) / 9;
        int size = Math.max(9, Math.min(54, rows * 9));
        BuyerGuiHolder holder = new BuyerGuiHolder();
        Inventory inv = Bukkit.createInventory(holder, size, "§8" + cat.name());
        holder.setInventory(inv);
        holder.setCurrentCategory(categoryId);
        int idx = 0;
        for (String matName : cat.materials().keySet()) {
            if (idx >= size - 1) break;
            Material material = Material.matchMaterial(matName);
            if (material == null) continue;
            double base = cat.materials().get(matName);
            double gm = plugin.getBuyerManager().getGlobalMultiplier(material);
            double pm = plugin.getBuyerManager().getPlayerMultiplier(player.getUniqueId());
            ItemStack item = new ItemStack(material);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§e" + material.name());
                meta.setLore(List.of(
                        "§7База: §f" + base + " §8| §7рынок: §f" + String.format("%.2f", gm) + "x §8| §7ур.: §f" + String.format("%.2f", pm) + "x",
                        "§aИтог: §e" + String.format("%.2f", base * gm * pm) + " §aмонет/шт.",
                        "", "§7ЛКМ — продать всё"));
                item.setItemMeta(meta);
            }
            inv.setItem(idx++, item);
        }
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta bm = back.getItemMeta();
        if (bm != null) { bm.setDisplayName("§c← Назад"); back.setItemMeta(bm); }
        inv.setItem(size - 1, back);
        player.openInventory(inv);
    }
}
