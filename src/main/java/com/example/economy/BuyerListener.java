package com.example.economy;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class BuyerListener implements Listener {
    private final SimpleEconomyBuyer plugin;
    public BuyerListener(SimpleEconomyBuyer plugin) { this.plugin = plugin; }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!plugin.getConfig().getBoolean("coins.right-click-deposit", true)) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null) return;
        int val = plugin.getCoinManager().getPhysicalCoinValue(item);
        if (val <= 0) return;
        event.setCancelled(true);
        Player p = event.getPlayer();
        int total = val * item.getAmount();
        item.setAmount(0);
        plugin.getEconomyManager().addCoins(p.getUniqueId(), total);
        p.sendMessage("§aЗачислено §e" + total + " §aмонет Asur.");
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof BuyerGuiHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() == null || !event.getClickedInventory().equals(top)) return;
        int slot = event.getRawSlot();
        if (holder.getCurrentCategory() == null) {
            String catId = holder.getSlotToCategory().get(slot);
            if (catId != null) BuyerGui.openCategory(player, plugin, catId);
            return;
        }
        if (slot == top.getSize() - 1) { BuyerGui.openMainMenu(player, plugin); return; }
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;
        Material mat = clicked.getType();
        if (!plugin.getPrices().containsKey(mat.name())) return;

        int totalSold = 0;
        for (ItemStack it : player.getInventory().getContents()) if (it != null && it.getType() == mat) totalSold += it.getAmount();
        if (totalSold == 0) { player.sendMessage("§cУ вас нет §e" + mat.name()); return; }
        double earned = plugin.getBuyerManager().getEffectivePrice(mat, player) * totalSold;
        for (ItemStack it : player.getInventory().getContents()) if (it != null && it.getType() == mat) it.setAmount(0);
        plugin.getEconomyManager().addBalance(player.getUniqueId(), earned);
        plugin.getBuyerManager().recordSale(player, mat, totalSold, earned);
        player.sendMessage("§aПродано §e" + totalSold + " шт. §aна §e" + String.format("%.2f", earned));
        player.closeInventory();
    }
}
