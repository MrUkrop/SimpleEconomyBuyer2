package com.example.economy;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.List;
import java.util.UUID;

public class EconomyManager implements Economy {
    private final SimpleEconomyBuyer plugin;
    private final Database db;

    public EconomyManager(SimpleEconomyBuyer plugin, Database db) { this.plugin = plugin; this.db = db; }

    public double getBalance(UUID uuid) { return db.getBalance(uuid); }
    public void setBalance(UUID uuid, double amount) { db.setBalance(uuid, amount); }
    public void addBalance(UUID uuid, double amount) { db.setBalance(uuid, db.getBalance(uuid) + amount); }

    public double getCoins(UUID uuid) { return db.getCoins(uuid); }
    public void setCoins(UUID uuid, double amount) { db.setCoins(uuid, amount); }
    public void addCoins(UUID uuid, double amount) { db.setCoins(uuid, db.getCoins(uuid) + amount); }
    public boolean takeCoins(UUID uuid, double amount) {
        double c = db.getCoins(uuid);
        if (c < amount) return false;
        db.setCoins(uuid, c - amount);
        return true;
    }

    @Override public boolean isEnabled() { return plugin.isEnabled(); }
    @Override public String getName() { return "SimpleEconomyBuyer"; }
    @Override public boolean hasBankSupport() { return false; }
    @Override public int fractionalDigits() { return 2; }
    @Override public String format(double amount) { return String.format("%.2f", amount) + " монет"; }
    @Override public String currencyNamePlural() { return "монет"; }
    @Override public String currencyNameSingular() { return "монета"; }
    @Override public boolean hasAccount(String playerName) { return true; }
    @Override public boolean hasAccount(OfflinePlayer player) { return true; }
    @Override public boolean hasAccount(String playerName, String worldName) { return true; }
    @Override public boolean hasAccount(OfflinePlayer player, String worldName) { return true; }
    @Override public double getBalance(String playerName) { return db.getBalance(Bukkit.getOfflinePlayer(playerName).getUniqueId()); }
    @Override public double getBalance(OfflinePlayer player) { return db.getBalance(player.getUniqueId()); }
    @Override public double getBalance(String playerName, String world) { return getBalance(playerName); }
    @Override public double getBalance(OfflinePlayer player, String world) { return getBalance(player); }
    @Override public boolean has(String playerName, double amount) { return getBalance(playerName) >= amount; }
    @Override public boolean has(OfflinePlayer player, double amount) { return getBalance(player) >= amount; }
    @Override public boolean has(String playerName, String worldName, double amount) { return has(playerName, amount); }
    @Override public boolean has(OfflinePlayer player, String worldName, double amount) { return has(player, amount); }
    @Override public EconomyResponse withdrawPlayer(String playerName, double amount) { return withdrawPlayer(Bukkit.getOfflinePlayer(playerName), amount); }
    @Override public EconomyResponse withdrawPlayer(OfflinePlayer player, double amount) {
        if (amount < 0) return new EconomyResponse(0, getBalance(player), EconomyResponse.ResponseType.FAILURE, "Negative");
        double bal = getBalance(player);
        if (bal < amount) return new EconomyResponse(0, bal, EconomyResponse.ResponseType.FAILURE, "Funds");
        db.setBalance(player.getUniqueId(), bal - amount);
        return new EconomyResponse(amount, bal - amount, EconomyResponse.ResponseType.SUCCESS, null);
    }
    @Override public EconomyResponse withdrawPlayer(String playerName, String worldName, double amount) { return withdrawPlayer(playerName, amount); }
    @Override public EconomyResponse withdrawPlayer(OfflinePlayer player, String worldName, double amount) { return withdrawPlayer(player, amount); }
    @Override public EconomyResponse depositPlayer(String playerName, double amount) { return depositPlayer(Bukkit.getOfflinePlayer(playerName), amount); }
    @Override public EconomyResponse depositPlayer(OfflinePlayer player, double amount) {
        if (amount < 0) return new EconomyResponse(0, getBalance(player), EconomyResponse.ResponseType.FAILURE, "Negative");
        double bal = getBalance(player);
        db.setBalance(player.getUniqueId(), bal + amount);
        return new EconomyResponse(amount, bal + amount, EconomyResponse.ResponseType.SUCCESS, null);
    }
    @Override public EconomyResponse depositPlayer(String playerName, String worldName, double amount) { return depositPlayer(playerName, amount); }
    @Override public EconomyResponse depositPlayer(OfflinePlayer player, String worldName, double amount) { return depositPlayer(player, amount); }
    private EconomyResponse ns() { return new EconomyResponse(0, 0, EconomyResponse.ResponseType.NOT_IMPLEMENTED, "No banks"); }
    @Override public EconomyResponse createBank(String name, String player) { return ns(); }
    @Override public EconomyResponse createBank(String name, OfflinePlayer player) { return ns(); }
    @Override public EconomyResponse deleteBank(String name) { return ns(); }
    @Override public EconomyResponse bankBalance(String name) { return ns(); }
    @Override public EconomyResponse bankHas(String name, double amount) { return ns(); }
    @Override public EconomyResponse bankWithdraw(String name, double amount) { return ns(); }
    @Override public EconomyResponse bankDeposit(String name, double amount) { return ns(); }
    @Override public EconomyResponse isBankOwner(String name, String playerName) { return ns(); }
    @Override public EconomyResponse isBankOwner(String name, OfflinePlayer player) { return ns(); }
    @Override public EconomyResponse isBankMember(String name, String playerName) { return ns(); }
    @Override public EconomyResponse isBankMember(String name, OfflinePlayer player) { return ns(); }
    @Override public List<String> getBanks() { return List.of(); }
    @Override public boolean createPlayerAccount(String playerName) { return true; }
    @Override public boolean createPlayerAccount(OfflinePlayer player) { return true; }
    @Override public boolean createPlayerAccount(String playerName, String worldName) { return true; }
    @Override public boolean createPlayerAccount(OfflinePlayer player, String worldName) { return true; }
}
