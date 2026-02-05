package com.minegolem.plotify.listeners;

import com.minegolem.plotify.Plotify;
import com.minegolem.plotify.gui.PlotManageGUI;
import com.minegolem.plotify.gui.PlotRentGUI;
import com.minegolem.plotify.managers.PlotManager;
import com.minegolem.plotify.models.Plot;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GUIListener implements Listener {

    private final Plotify plugin;
    private final PlotManager plotManager;
    private final Economy economy;

    // Cooldown per promozioni (player UUID -> timestamp)
    private final Map<UUID, Long> promotionCooldowns = new HashMap<>();

    public GUIListener(Plotify plugin) {
        this.plugin = plugin;
        this.plotManager = plugin.getPlotManager();
        this.economy = plugin.getEconomy();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = event.getView().getTitle();
        String manageTitle = plugin.getConfigManager().colorize(
                plugin.getConfigManager().getMessage("gui.manage.title")
        );
        String rentTitle = plugin.getConfigManager().colorize(
                plugin.getConfigManager().getMessage("gui.rent.title")
        );

        if (title.equals(manageTitle)) {
            handleManageGUI(event, player);
        } else if (title.equals(rentTitle)) {
            handleRentGUI(event, player);
        }
    }

    private void handleManageGUI(InventoryClickEvent event, Player player) {
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        // Trova il lotto dalla GUI
        Plot plot = findPlotFromInventory(event.getInventory());
        if (plot == null) return;

        // Verifica permessi
        if (!plot.hasPermission(player.getUniqueId()) && !player.hasPermission("plotify.admin")) {
            player.sendMessage(plugin.getConfigManager().getMessage("general.no-permission"));
            return;
        }

        int slot = event.getSlot();

        switch (slot) {
            case 12: // Gestione membri
                player.closeInventory();
                player.sendMessage(plugin.getConfigManager().colorize(
                        "&eUsa: /plot addmember <giocatore> o /plot removemember <giocatore>"
                ));
                break;

            case 14: // Rinnova affitto
                if (plot.isFree()) {
                    player.sendMessage(plugin.getConfigManager().getMessage("rent.not-available"));
                    return;
                }
                player.closeInventory();
                player.sendMessage(plugin.getConfigManager().colorize(
                        "&eUsa: /plot renew <giorni> per rinnovare l'affitto"
                ));
                break;

            case 16: // Promuovi
                handlePromotion(player, plot);
                break;

            case 22: // Chiudi lotto
                handleClosePlot(player, plot);
                break;
        }
    }

    private void handleRentGUI(InventoryClickEvent event, Player player) {
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        if (clicked.getType() == Material.GRAY_STAINED_GLASS_PANE) return;
        if (clicked.getType() == Material.MAP) return; // Info item

        // Trova il lotto e la durata
        Plot plot = findPlotFromInventory(event.getInventory());
        if (plot == null) return;

        int slot = event.getSlot();
        int[] validSlots = {10, 11, 12, 14, 15, 16};
        boolean isValidSlot = false;
        for (int s : validSlots) {
            if (s == slot) {
                isValidSlot = true;
                break;
            }
        }

        if (!isValidSlot) return;

        // Calcola durata dal nome dell'item
        String displayName = clicked.getItemMeta().getDisplayName();
        int days = extractDaysFromName(displayName);

        if (days > 0) {
            handleRent(player, plot, days);
        }
    }

    private void handleRent(Player player, Plot plot, int days) {
        player.closeInventory();

        // Verifica se il lotto è disponibile
        if (!plot.isFree()) {
            player.sendMessage(plugin.getConfigManager().getMessage("rent.not-available"));
            return;
        }

        // Verifica numero massimo lotti
        int maxPlots = plugin.getConfigManager().getMaxPlotsForPlayer(player);
        int currentPlots = plotManager.getPlayerPlotsCount(player.getUniqueId());

        if (currentPlots >= maxPlots && !player.hasPermission("plotify.bypass.maxplots")) {
            Map<String, String> replacements = new HashMap<>();
            replacements.put("%max%", String.valueOf(maxPlots));
            player.sendMessage(plugin.getConfigManager().getMessage("plot.max-plots-reached", replacements));
            return;
        }

        // Verifica durata
        int minDuration = plugin.getConfigManager().getMinRentDuration();
        int maxDuration = plugin.getConfigManager().getMaxRentDuration();

        if (days < minDuration || days > maxDuration) {
            Map<String, String> replacements = new HashMap<>();
            replacements.put("%min%", String.valueOf(minDuration));
            replacements.put("%max%", String.valueOf(maxDuration));
            player.sendMessage(plugin.getConfigManager().getMessage("rent.invalid-duration", replacements));
            return;
        }

        // Calcola costo
        double totalCost = days * plot.getCostPerDay();

        // Verifica soldi
        if (economy != null) {
            if (!economy.has(player, totalCost)) {
                Map<String, String> replacements = new HashMap<>();
                replacements.put("%cost%", String.valueOf(totalCost));
                player.sendMessage(plugin.getConfigManager().getMessage("rent.insufficient-funds", replacements));
                return;
            }

            // Ritira soldi
            economy.withdrawPlayer(player, totalCost);
        }

        // Affitta il lotto
        plotManager.rentPlot(plot, player.getUniqueId(), days, totalCost);

        // Messaggio successo
        Map<String, String> replacements = new HashMap<>();
        replacements.put("%name%", plot.getName());
        replacements.put("%days%", String.valueOf(days));
        player.sendMessage(plugin.getConfigManager().getMessage("rent.success", replacements));
    }

    private void handlePromotion(Player player, Plot plot) {
        player.closeInventory();

        // Verifica cooldown
        UUID playerUuid = player.getUniqueId();
        long cooldown = plugin.getConfigManager().getPromotionCooldown() * 1000L;

        if (promotionCooldowns.containsKey(playerUuid)) {
            long lastPromotion = promotionCooldowns.get(playerUuid);
            long timeLeft = (lastPromotion + cooldown) - System.currentTimeMillis();

            if (timeLeft > 0) {
                Map<String, String> replacements = new HashMap<>();
                replacements.put("%time%", String.valueOf(timeLeft / 1000));
                player.sendMessage(plugin.getConfigManager().getMessage("general.cooldown", replacements));
                return;
            }
        }

        // Verifica costo
        double cost = plugin.getConfigManager().getPromotionCost();

        if (economy != null) {
            if (!economy.has(player, cost)) {
                Map<String, String> replacements = new HashMap<>();
                replacements.put("%cost%", String.valueOf(cost));
                player.sendMessage(plugin.getConfigManager().getMessage("promotion.insufficient-funds", replacements));
                return;
            }

            economy.withdrawPlayer(player, cost);
        }

        // Invia messaggio in broadcast
        Map<String, String> replacements = new HashMap<>();
        replacements.put("%name%", plot.getName());
        replacements.put("%owner%", player.getName());

        String message = plugin.getConfigManager().getMessage("promotion.message", replacements);
        Bukkit.broadcastMessage(message);

        // Imposta cooldown
        promotionCooldowns.put(playerUuid, System.currentTimeMillis());

        player.sendMessage(plugin.getConfigManager().getMessage("promotion.success"));
    }

    private void handleClosePlot(Player player, Plot plot) {
        player.closeInventory();

        // Verifica owner
        if (plot.getOwner() == null || !plot.getOwner().equals(player.getUniqueId())) {
            if (!player.hasPermission("plotify.admin")) {
                player.sendMessage(plugin.getConfigManager().getMessage("plot.not-owner"));
                return;
            }
        }

        // Chiudi il lotto
        plotManager.closePlot(plot);

        Map<String, String> replacements = new HashMap<>();
        replacements.put("%name%", plot.getName());
        player.sendMessage(plugin.getConfigManager().getMessage("manage.closed"));
    }

    private Plot findPlotFromInventory(org.bukkit.inventory.Inventory inventory) {
        // Cerca nel primo slot un item con info
        ItemStack item = inventory.getItem(4);
        if (item == null) item = inventory.getItem(10);

        if (item != null && item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            String name = item.getItemMeta().getDisplayName();
            // Estrai il nome del lotto dal display name
            // Il formato è tipicamente "§6Lotto: §eNomeLotto" o simile
            String plotName = extractPlotName(name);

            if (plotName != null) {
                return plotManager.getPlotByName(plotName);
            }
        }

        return null;
    }

    private String extractPlotName(String displayName) {
        // Rimuovi colori
        String clean = displayName.replace("§", "&");

        // Cerca pattern "Lotto: NomeLotto" o "Informazioni Lotto"
        if (clean.contains(":")) {
            String[] parts = clean.split(":");
            if (parts.length > 1) {
                return parts[1].trim().replaceAll("&[0-9a-fk-or]", "");
            }
        }

        return null;
    }

    private int extractDaysFromName(String displayName) {
        // Rimuovi colori
        String clean = displayName.replaceAll("§[0-9a-fk-or]", "").trim();

        // Cerca il numero
        String[] words = clean.split(" ");
        for (String word : words) {
            try {
                return Integer.parseInt(word);
            } catch (NumberFormatException ignored) {
            }
        }

        return -1;
    }
}