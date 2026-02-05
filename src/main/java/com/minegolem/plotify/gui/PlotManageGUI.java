package com.minegolem.plotify.gui;

import com.minegolem.plotify.Plotify;
import com.minegolem.plotify.models.Plot;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

@Getter
public class PlotManageGUI {
    private final Plotify plugin;
    private final Plot plot;
    private final Player player;
    private Inventory inventory;

    public PlotManageGUI(Plotify plugin, Plot plot, Player player) {
        this.plugin = plugin;
        this.plot = plot;
        this.player = player;
        createInventory();
    }

    private void createInventory() {
        String title = plugin.getConfigManager().colorize(
                plugin.getConfigManager().getMessage("gui.manage.title")
        );

        inventory = Bukkit.createInventory(null, 27, title);

        // Info lotto
        inventory.setItem(10, createInfoItem());

        // Membri
        inventory.setItem(12, createMembersItem());

        // Rinnova affitto
        inventory.setItem(14, createRenewItem());

        // Promuovi
        inventory.setItem(16, createPromoteItem());

        // Chiudi lotto
        inventory.setItem(22, createCloseItem());

        // Bordo decorativo
        ItemStack border = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta borderMeta = border.getItemMeta();
        borderMeta.setDisplayName(" ");
        border.setItemMeta(borderMeta);

        for (int i = 0; i < 27; i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, border);
            }
        }
    }

    private ItemStack createInfoItem() {
        ItemStack item = new ItemStack(Material.BOOK);
        ItemMeta meta = item.getItemMeta();

        String plotStatus = plot.isFree() ?
                plugin.getConfigManager().getMessage("status.free") :
                plugin.getConfigManager().getMessage("status.occupied");

        meta.setDisplayName(plugin.getConfigManager().colorize("&6Informazioni Lotto"));

        List<String> lore = new ArrayList<>();
        lore.add(plugin.getConfigManager().colorize("&7Nome: &e" + plot.getName()));
        lore.add(plugin.getConfigManager().colorize("&7Stato: " + plotStatus));
        lore.add(plugin.getConfigManager().colorize("&7Membri: &e" + plot.getMemberCount() + "/" + plot.getMaxMembers()));

        if (!plot.isFree()) {
            String timeRemaining = plugin.getConfigManager().formatTime(plot.getTimeRemaining());
            String expiryDate = plugin.getConfigManager().formatDate(plot.getExpiresAt());
            lore.add(plugin.getConfigManager().colorize("&7Scadenza: &e" + expiryDate));
            lore.add(plugin.getConfigManager().colorize("&7Tempo rimasto: &e" + timeRemaining));
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createMembersItem() {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(plugin.getConfigManager().colorize("&eGestione Membri"));

        List<String> lore = new ArrayList<>();
        lore.add(plugin.getConfigManager().colorize("&7Click per gestire i membri"));
        lore.add(plugin.getConfigManager().colorize("&7Membri attuali: &e" + plot.getMemberCount()));

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createRenewItem() {
        ItemStack item = new ItemStack(Material.CLOCK);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(plugin.getConfigManager().colorize("&aRinnova Affitto"));

        List<String> lore = new ArrayList<>();
        lore.add(plugin.getConfigManager().colorize("&7Click per rinnovare l'affitto"));

        if (!plot.isFree()) {
            lore.add(plugin.getConfigManager().colorize("&7Costo: &e" + plot.getCostPerDay() + " /giorno"));
        } else {
            lore.add(plugin.getConfigManager().colorize("&cIl lotto non è affittato!"));
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createPromoteItem() {
        ItemStack item = new ItemStack(Material.BELL);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(plugin.getConfigManager().colorize("&6Promuovi in Chat"));

        List<String> lore = new ArrayList<>();
        lore.add(plugin.getConfigManager().colorize("&7Click per promuovere il lotto"));
        lore.add(plugin.getConfigManager().colorize("&7Costo: &e" + plugin.getConfigManager().getPromotionCost()));

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createCloseItem() {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(plugin.getConfigManager().colorize("&cChiudi Lotto"));

        List<String> lore = new ArrayList<>();
        lore.add(plugin.getConfigManager().colorize("&7Click per chiudere il lotto"));
        lore.add(plugin.getConfigManager().colorize("&c⚠ Il lotto verrà resettato!"));

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public void open() {
        player.openInventory(inventory);
    }

    public Plot getPlot() {
        return plot;
    }
}
