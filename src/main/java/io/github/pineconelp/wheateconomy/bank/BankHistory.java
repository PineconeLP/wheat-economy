package io.github.pineconelp.wheateconomy.bank;

import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import dev.triumphteam.gui.guis.Gui;
import dev.triumphteam.gui.guis.GuiItem;
import dev.triumphteam.gui.guis.PaginatedGui;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public class BankHistory {
  private static final int HISTORY_LIMIT = 100;
  private static final int PAGE_SIZE = 45;
  private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d yyyy, HH:mm");

  private final BankRepository bankRepository;
  private final Plugin plugin;

  public BankHistory(BankRepository bankRepository, Plugin plugin) {
    this.bankRepository = bankRepository;
    this.plugin = plugin;
  }

  public void open(Player viewer, UUID targetPlayerId, String targetPlayerName) {
    Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
      List<BankLedgerEntry> entries;

      try {
        entries = bankRepository.getHistoryByPlayerId(targetPlayerId, HISTORY_LIMIT);
      } catch (SQLException e) {
        plugin.getLogger().log(Level.SEVERE, "Failed to load bank history for " + targetPlayerId, e);
        Bukkit.getScheduler().runTask(plugin, () -> viewer.sendMessage(
            Component.text("Failed to load bank history. Please try again later.", NamedTextColor.RED)));
        return;
      }

      Bukkit.getScheduler().runTask(plugin, () -> {
        if (!viewer.isOnline()) {
          return;
        }

        if (entries.isEmpty()) {
          viewer.sendMessage(Component.text(targetPlayerName + " has no bank history yet.", NamedTextColor.GRAY));
          return;
        }

        show(viewer, targetPlayerName, entries);
      });
    });
  }

  private void show(Player viewer, String targetPlayerName, List<BankLedgerEntry> entries) {
    PaginatedGui gui = Gui.paginated()
        .title(Component.text("Bank History: " + targetPlayerName))
        .rows(6)
        .pageSize(PAGE_SIZE)
        .disableAllInteractions()
        .create();

    for (BankLedgerEntry entry : entries) {
      gui.addItem(makeHistoryIcon(entry));
    }

    gui.setItem(48, new GuiItem(icon(
        Material.PAPER,
        Component.text("Previous Page", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false),
        List.of()), event -> gui.previous()));
    gui.setItem(50, new GuiItem(icon(
        Material.PAPER,
        Component.text("Next Page", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false),
        List.of()), event -> gui.next()));

    gui.open(viewer);
  }

  private GuiItem makeHistoryIcon(BankLedgerEntry entry) {
    NamedTextColor amountColor = entry.balanceChange() > 0
        ? NamedTextColor.GREEN
        : entry.balanceChange() < 0 ? NamedTextColor.RED : NamedTextColor.GRAY;
    String signedAmount = (entry.balanceChange() > 0 ? "+" : "")
        + String.format("%,d", entry.balanceChange()) + " wheat";
    String when = Instant.ofEpochMilli(entry.createdAt())
        .atZone(ZoneId.systemDefault())
        .format(DATE_FORMAT);

    List<Component> lore = new ArrayList<>();
    lore.add(lore("Amount: ").append(Component.text(signedAmount, amountColor)));
    lore.add(lore("Balance after: ").append(
        Component.text(String.format("%,d", entry.balanceAfter()) + " wheat", NamedTextColor.WHITE)));

    if (entry.targetPlayerId() != null) {
      String label = entry.type() == LedgerEntryType.RECEIVE ? "From: " : "To: ";
      lore.add(lore(label).append(Component.text(resolvePlayerName(entry.targetPlayerId()), NamedTextColor.WHITE)));
    }

    lore.add(lore("When: ").append(Component.text(when, NamedTextColor.WHITE)));

    Component name = Component.text(displayName(entry.type()), amountColor)
        .decoration(TextDecoration.ITALIC, false);
    return new GuiItem(icon(material(entry.type()), name, lore));
  }

  private String resolvePlayerName(UUID playerId) {
    String name = Bukkit.getOfflinePlayer(playerId).getName();
    return name == null ? playerId.toString() : name;
  }

  private String displayName(LedgerEntryType type) {
    return switch (type) {
      case DEPOSIT -> "Deposit";
      case WITHDRAW -> "Withdrawal";
      case SEND -> "Send";
      case RECEIVE -> "Receive";
      case ADMIN_SET -> "Admin Set";
      case ADMIN_ADD -> "Admin Add";
    };
  }

  private Material material(LedgerEntryType type) {
    return switch (type) {
      case DEPOSIT -> Material.EMERALD_BLOCK;
      case WITHDRAW -> Material.REDSTONE_BLOCK;
      case SEND -> Material.REDSTONE_BLOCK;
      case RECEIVE -> Material.EMERALD_BLOCK;
      case ADMIN_SET -> Material.COMMAND_BLOCK;
      case ADMIN_ADD -> Material.COMMAND_BLOCK;
    };
  }

  private Component lore(String text) {
    return Component.text(text, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false);
  }

  private ItemStack icon(Material material, Component name, List<Component> lore) {
    ItemStack item = new ItemStack(material);
    ItemMeta meta = item.getItemMeta();
    meta.displayName(name);
    meta.lore(lore);
    item.setItemMeta(meta);
    return item;
  }
}
