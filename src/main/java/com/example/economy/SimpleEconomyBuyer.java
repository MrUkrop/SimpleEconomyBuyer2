package com.example.economy;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.SQLException;
import java.util.*;

public class SimpleEconomyBuyer extends JavaPlugin {
    private Database db;
    private EconomyManager economyManager;
    private BuyerManager buyerManager;
    private CoinManager coinManager;
    private final Map<String, Double> prices = new HashMap<>();
    private final Map<String, Category> categories = new LinkedHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadPricesAndCategories();
        try { db = new Database(new File(getDataFolder(), "economy.db"), getLogger()); }
        catch (SQLException e) { getLogger().severe("SQLite: " + e.getMessage()); getServer().getPluginManager().disablePlugin(this); return; }

        economyManager = new EconomyManager(this, db);
        buyerManager = new BuyerManager(this, db);
        coinManager = new CoinManager(this);

        if (getServer().getPluginManager().getPlugin("Vault") != null) {
            getServer().getServicesManager().register(Economy.class, economyManager, this, ServicePriority.Highest);
            getLogger().info("Vault-интеграция активна.");
        }
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderManager(this).register();
            getLogger().info("PlaceholderAPI (%asur_...%) активен.");
        }
        getServer().getPluginManager().registerEvents(new BuyerListener(this), this);
        getLogger().info("SimpleEconomyBuyer включён.");
    }

    @Override public void onDisable() { if (db != null) db.close(); }

    private void loadPricesAndCategories() {
        prices.clear(); categories.clear();
        var catSection = getConfig().getConfigurationSection("categories");
        if (catSection == null) return;
        for (String catId : catSection.getKeys(false)) {
            String name = catSection.getString(catId + ".name", catId);
            Material icon = Material.matchMaterial(catSection.getString(catId + ".icon", "CHEST"));
            if (icon == null) icon = Material.CHEST;
            var mats = catSection.getConfigurationSection(catId + ".materials");
            if (mats == null) continue;
            Map<String, Double> catMats = new LinkedHashMap<>();
            for (String k : mats.getKeys(false)) {
                double price = mats.getDouble(k);
                String upper = k.toUpperCase();
                catMats.put(upper, price); prices.put(upper, price);
            }
            categories.put(catId, new Category(name, icon, catMats));
        }
    }

    public Map<String, Double> getPrices() { return prices; }
    public Map<String, Category> getCategories() { return categories; }
    public EconomyManager getEconomyManager() { return economyManager; }
    public BuyerManager getBuyerManager() { return buyerManager; }
    public CoinManager getCoinManager() { return coinManager; }
    public Database getDatabase() { return db; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();
        if (cmd.equals("eco")) return handleEco(sender, args);
        if (cmd.equals("asur")) return handleAsur(sender, args);
        if (!(sender instanceof Player player)) { sender.sendMessage("Только для игроков."); return true; }

        switch (cmd) {
            case "bal" -> {
                player.sendMessage("§aВалюта: §e" + String.format("%.2f", economyManager.getBalance(player.getUniqueId())));
                player.sendMessage("§6Asur: §e" + String.format("%.2f", economyManager.getCoins(player.getUniqueId())));
                return true;
            }
            case "b" -> {
                if (args.length > 0 && args[0].equalsIgnoreCase("sell")) { sellAll(player); return true; }
                if (args.length > 0 && args[0].equalsIgnoreCase("top")) { showTop(player); return true; }
                BuyerGui.openMainMenu(player, this);
                return true;
            }
            case "blevel" -> {
                int lvl = buyerManager.getPlayerLevel(player.getUniqueId());
                int xp = buyerManager.getPlayerXp(player.getUniqueId());
                player.sendMessage("§6Уровень: §e" + lvl + " §7(§f" + xp + "§7/§f" + buyerManager.getXpNeededForLevel(lvl) + "§7)");
                return true;
            }
            case "coins" -> { return handleCoins(player, args); }
        }
        return false;
    }

    private boolean handleAsur(CommandSender sender, String[] args) {
        if (args.length == 0) { sender.sendMessage("§6/asur give|take|set|bal <игрок> [сумма]"); return true; }
        String sub = args[0].toLowerCase();
        if (sub.equals("pay")) {
            if (!(sender instanceof Player player)) return true;
            if (args.length < 3) { player.sendMessage("§c/asur pay <ник> <n>"); return true; }
            Player t = Bukkit.getPlayerExact(args[1]);
            if (t == null) { player.sendMessage("§cНе в сети."); return true; }
            try {
                double amt = Double.parseDouble(args[2]);
                if (amt <= 0 || !economyManager.takeCoins(player.getUniqueId(), amt)) { player.sendMessage("§cНедостаточно."); return true; }
                economyManager.addCoins(t.getUniqueId(), amt);
                player.sendMessage("§aПередано §e" + amt);
                t.sendMessage("§aПолучено §e" + amt);
            } catch (NumberFormatException e) { player.sendMessage("§cЧисло."); }
            return true;
        }
        if (!sender.hasPermission("simpleeconomy.admin")) { sender.sendMessage("§cНет прав."); return true; }
        if (args.length < 2) return true;
        UUID uuid = Bukkit.getOfflinePlayer(args[1]).getUniqueId();
        if (sub.equals("bal")) { sender.sendMessage("§eAsur " + args[1] + ": §a" + String.format("%.2f", economyManager.getCoins(uuid))); return true; }
        if (args.length < 3) { sender.sendMessage("§cУкажите сумму."); return true; }
        try {
            double amount = Double.parseDouble(args[2]);
            switch (sub) {
                case "give" -> economyManager.addCoins(uuid, amount);
                case "take" -> economyManager.setCoins(uuid, Math.max(0, economyManager.getCoins(uuid) - amount));
                case "set" -> economyManager.setCoins(uuid, amount);
                default -> { sender.sendMessage("§cНеизвестная подкоманда."); return true; }
            }
            sender.sendMessage("§aГотово. Asur: §e" + String.format("%.2f", economyManager.getCoins(uuid)));
        } catch (NumberFormatException e) { sender.sendMessage("§cСумма."); }
        return true;
    }

    private boolean handleCoins(Player player, String[] args) {
        if (args.length == 0) {
            player.sendMessage("§6Asur: §e" + String.format("%.2f", economyManager.getCoins(player.getUniqueId())));
            player.sendMessage("§7/coins deposit | withdraw <n> | convert <n> | pay <ник> <n>");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "deposit" -> { int added = coinManager.depositAll(player); player.sendMessage(added > 0 ? "§aЗачислено §e" + added : "§cНет монет."); return true; }
            case "withdraw" -> {
                if (args.length < 2) { player.sendMessage("§c/coins withdraw <n>"); return true; }
                try { int amount = Integer.parseInt(args[1]); player.sendMessage(coinManager.withdraw(player, amount) ? "§aВыведено §e" + amount : "§cНедостаточно."); }
                catch (NumberFormatException e) { player.sendMessage("§cЧисло."); }
                return true;
            }
            case "convert" -> {
                if (args.length < 2) { player.sendMessage("§c/coins convert <n>"); return true; }
                try {
                    double amount = Double.parseDouble(args[1]);
                    if (amount <= 0 || !economyManager.takeCoins(player.getUniqueId(), amount)) { player.sendMessage("§cНедостаточно."); return true; }
                    double rate = getConfig().getDouble("coins.money-per-coin", 100.0);
                    economyManager.addBalance(player.getUniqueId(), amount * rate);
                    player.sendMessage("§aОбменяно §e" + amount + " §aна §e" + String.format("%.2f", amount * rate));
                } catch (NumberFormatException e) { player.sendMessage("§cЧисло."); }
                return true;
            }
            case "pay" -> {
                if (args.length < 3) { player.sendMessage("§c/coins pay <ник> <n>"); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { player.sendMessage("§cНе в сети."); return true; }
                try {
                    double amount = Double.parseDouble(args[2]);
                    if (amount <= 0 || !economyManager.takeCoins(player.getUniqueId(), amount)) { player.sendMessage("§cНедостаточно."); return true; }
                    economyManager.addCoins(target.getUniqueId(), amount);
                    player.sendMessage("§aПередано §e" + amount + " §a" + target.getName());
                } catch (NumberFormatException e) { player.sendMessage("§cЧисло."); }
                return true;
            }
            default -> player.sendMessage("§cНеизвестная подкоманда.");
        }
        return true;
    }

    private boolean handleEco(CommandSender sender, String[] args) {
        if (!sender.hasPermission("simpleeconomy.admin")) { sender.sendMessage("§cНет прав."); return true; }
        if (args.length < 3) { sender.sendMessage("§c/eco <give|take|set|bal> <игрок> [сумма]"); return true; }
        String sub = args[0].toLowerCase();
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        UUID uuid = target.getUniqueId();
        if (sub.equals("bal")) { sender.sendMessage("§eБаланс: §a" + String.format("%.2f", economyManager.getBalance(uuid))); return true; }
        try {
            double amount = Double.parseDouble(args[2]);
            switch (sub) {
                case "give" -> economyManager.addBalance(uuid, amount);
                case "take" -> economyManager.setBalance(uuid, Math.max(0, economyManager.getBalance(uuid) - amount));
                case "set" -> economyManager.setBalance(uuid, amount);
                default -> { sender.sendMessage("§cНеизвестная подкоманда."); return true; }
            }
            sender.sendMessage("§aГотово. Баланс: §e" + String.format("%.2f", economyManager.getBalance(uuid)));
        } catch (NumberFormatException e) { sender.sendMessage("§cСумма."); }
        return true;
    }

    private void showTop(Player player) {
        List<Map.Entry<UUID, Double>> top = db.getTopEarners(10);
        player.sendMessage("§6§l━━━ Топ продавцов ━━━");
        if (top.isEmpty()) { player.sendMessage("§7Пусто."); return; }
        int i = 1;
        for (var e : top) {
            String name = Bukkit.getOfflinePlayer(e.getKey()).getName();
            player.sendMessage("§e" + i++ + ". §f" + (name != null ? name : "?") + " §7— §a" + String.format("%.2f", e.getValue()));
        }
    }

    private void sellAll(Player player) {
        Map<Material, Integer> soldByType = new HashMap<>();
        Map<Material, Double> earnedByType = new HashMap<>();
        int totalSold = 0; double totalEarned = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null) continue;
            Material mat = item.getType();
            if (!prices.containsKey(mat.name())) continue;
            double earned = buyerManager.getEffectivePrice(mat, player) * item.getAmount();
            totalSold += item.getAmount(); totalEarned += earned;
            soldByType.merge(mat, item.getAmount(), Integer::sum);
            earnedByType.merge(mat, earned, Double::sum);
        }
        if (totalSold == 0) { player.sendMessage("§cНет предметов."); return; }
        for (ItemStack item : player.getInventory().getContents())
            if (item != null && prices.containsKey(item.getType().name())) item.setAmount(0);
        economyManager.addBalance(player.getUniqueId(), totalEarned);
        for (var e : soldByType.entrySet())
            buyerManager.recordSale(player, e.getKey(), e.getValue(), earnedByType.get(e.getKey()));
        player.sendMessage("§aПродано §e" + totalSold + " §aна §e" + String.format("%.2f", totalEarned));
    }
}
