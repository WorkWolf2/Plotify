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
public class PlotRentGUI {

    private final Plotify plugin;
    private final Plot plot;
    private final Player player;
    private Inventory inventory;

    private static final int[] DURATIONS = {7, 14, 30, 60, 90};

    public PlotRentGUI(Plotify plugin, Plot plot, Player player) {
        this.plugin = plugin;
        this.plot = plot;
        this.player = player;
        createInventory();
    }

    private void createInventory() {
        String title = plugin.getConfigManager().colorize(
                plugin.getConfigManager().getMessage("gui.rent.title")
        );

        inventory = Bukkit.createInventory(null, 27, title);

        // Info lotto
        inventory.setItem(4, createPlotInfoItem());

        // Opzioni di durata
        int[] slots = {10, 11, 12, 14, 15, 16};
        for (int i = 0; i < DURATIONS.length && i < slots.length; i++) {
            inventory.setItem(slots[i], createDurationItem(DURATIONS[i]));
        }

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

    private ItemStack createPlotInfoItem() {
        ItemStack item = new ItemStack(Material.MAP);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(plugin.getConfigManager().colorize("&6Lotto: " + plot.getName()));

        List<String> lore = new ArrayList<>();
        lore.add(plugin.getConfigManager().colorize("&7Mondo: &e" + plot.getWorldName()));
        lore.add(plugin.getConfigManager().colorize("&7Costo: &e" + plot.getCostPerDay() + " /giorno"));
        lore.add("");
        lore.add(plugin.getConfigManager().colorize("&7Seleziona la durata dell'affitto"));

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createDurationItem(int days) {
        Material material = switch (days) {
            case 7 -> Material.LIME_CONCRETE;
            case 14 -> Material.YELLOW_CONCRETE;
            case 30 -> Material.ORANGE_CONCRETE;
            case 60 -> Material.RED_CONCRETE;
            case 90 -> Material.PURPLE_CONCRETE;
            default -> Material.WHITE_CONCRETE;
        };

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        double totalCost = days * plot.getCostPerDay();

        meta.setDisplayName(plugin.getConfigManager().colorize("&e" + days + " Giorni"));

        List<String> lore = new ArrayList<>();
        lore.add(plugin.getConfigManager().colorize("&7Costo totale: &a" + totalCost));
        lore.add("");
        lore.add(plugin.getConfigManager().colorize("&eClick per affittare!"));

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

    /**
     * Ottieni la durata dal slot cliccato
     */
    public int getDurationFromSlot(int slot) {
        int[] slots = {10, 11, 12, 14, 15, 16};
        for (int i = 0; i < slots.length && i < DURATIONS.length; i++) {
            if (slots[i] == slot) {
                return DURATIONS[i];
            }
        }
        return -1;
    }
}
