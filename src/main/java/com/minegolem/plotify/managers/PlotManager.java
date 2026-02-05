package com.minegolem.plotify.managers;

import com.minegolem.plotify.Plotify;
import com.minegolem.plotify.adapter.WorldGuardAdapter;
import com.minegolem.plotify.models.Plot;
import com.minegolem.plotify.service.PlotService;
import com.sk89q.worldedit.math.BlockVector3;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class PlotManager {

    private final Plotify plugin;
    private final PlotService plotService;
    private final WorldGuardAdapter worldGuardAdapter;
    private final SchematicManager schematicManager;

    // Cache dei lotti
    private final Map<UUID, Plot> plotCache = new HashMap<>();

    public PlotManager(Plotify plugin) {
        this.plugin = plugin;
        this.plotService = plugin.getPlotService();
        this.worldGuardAdapter = new WorldGuardAdapter(plugin);
        this.schematicManager = new SchematicManager(plugin);

        loadAllPlots();
        startExpirationChecker();
    }

    /**
     * Carica tutti i lotti nel cache
     */
    private void loadAllPlots() {
        List<Plot> plots = plotService.getAllPlots();
        for (Plot plot : plots) {
            plotCache.put(plot.getId(), plot);
        }
        plugin.getLogger().info("Caricati " + plots.size() + " lotti!");
    }

    /**
     * Avvia il task di controllo scadenze
     */
    private void startExpirationChecker() {
        new BukkitRunnable() {
            @Override
            public void run() {
                checkExpiredPlots();
            }
        }.runTaskTimer(plugin, 20L * 60, 20L * 60 * 5); // Ogni 5 minuti
    }

    /**
     * Controlla e gestisce i lotti scaduti
     */
    private void checkExpiredPlots() {
        for (Plot plot : plotCache.values()) {
            if (plot.isExpired()) {
                handleExpiredPlot(plot);
            } else if (plot.isExpiringSoon(24 * 60 * 60 * 1000L)) { // 24 ore
                notifyExpiringSoon(plot);
            }
        }
    }

    /**
     * Gestisce un lotto scaduto
     */
    private void handleExpiredPlot(Plot plot) {
        plugin.getLogger().info("Lotto scaduto: " + plot.getName());

        // Notifica owner
        if (plot.getOwner() != null) {
            Player owner = Bukkit.getPlayer(plot.getOwner());
            if (owner != null && owner.isOnline()) {
                Map<String, String> replacements = new HashMap<>();
                replacements.put("%name%", plot.getName());
                owner.sendMessage(plugin.getConfigManager().getMessage("rent.expired", replacements));
            }
        }

        // Chiudi il lotto
        closePlot(plot);
    }

    /**
     * Notifica che un lotto sta per scadere
     */
    private void notifyExpiringSoon(Plot plot) {
        if (plot.getOwner() != null) {
            Player owner = Bukkit.getPlayer(plot.getOwner());
            if (owner != null && owner.isOnline()) {
                String timeLeft = plugin.getConfigManager().formatTime(plot.getTimeRemaining());
                Map<String, String> replacements = new HashMap<>();
                replacements.put("%name%", plot.getName());
                replacements.put("%time%", timeLeft);
                owner.sendMessage(plugin.getConfigManager().getMessage("rent.expiring-soon", replacements));
            }
        }
    }

    /**
     * Crea un nuovo lotto
     */
    public Plot createPlot(String name, String worldName, BlockVector3 min, BlockVector3 max, Player creator) {
        UUID plotId = UUID.randomUUID();
        Plot plot = new Plot(plotId, name, worldName, min, max);

        // Imposta impostazioni di default
        plot.setMaxMembers(plugin.getConfigManager().getDefaultMaxMembers());
        plot.setCostPerDay(plugin.getConfigManager().getCostPerDay());

        // Salva nel database
        plotService.createPlot(plot);

        // Aggiungi al cache
        plotCache.put(plotId, plot);

        // Crea regione WorldGuard
        World world = Bukkit.getWorld(worldName);
        if (world != null) {
            worldGuardAdapter.createRegion(plot, world);
        }

        // Posiziona schematica lotto libero
        if (world != null) {
            schematicManager.pasteFreeSchematic(plot, world);
        }

        return plot;
    }

    /**
     * Affitta un lotto
     */
    public void rentPlot(Plot plot, UUID playerUuid, int days, double totalCost) {
        plot.rent(playerUuid, days, totalCost);

        // Aggiorna database
        plotService.updatePlot(plot);

        // Aggiorna regione WorldGuard
        World world = Bukkit.getWorld(plot.getWorldName());
        if (world != null) {
            worldGuardAdapter.updateRegionMembers(plot, world);

            // Posiziona schematica lotto occupato
            schematicManager.pasteOccupiedSchematic(plot, world);
        }
    }

    /**
     * Rinnova l'affitto di un lotto
     */
    public void renewPlot(Plot plot, int additionalDays) {
        plot.renew(additionalDays);

        // Aggiorna database
        plotService.updatePlot(plot);
    }

    /**
     * Chiude un lotto
     */
    public void closePlot(Plot plot) {
        plot.closePlot();

        // Aggiorna database
        plotService.updatePlot(plot);

        // Resetta regione WorldGuard
        World world = Bukkit.getWorld(plot.getWorldName());
        if (world != null) {
            worldGuardAdapter.resetRegionMembers(plot, world);

            // Resetta schematica
            schematicManager.resetPlotSchematic(plot, world);
        }
    }

    /**
     * Elimina un lotto
     */
    public void deletePlot(Plot plot) {
        // Rimuovi dal cache
        plotCache.remove(plot.getId());

        // Elimina dal database
        plotService.deletePlot(plot.getId());

        // Elimina regione WorldGuard
        World world = Bukkit.getWorld(plot.getWorldName());
        if (world != null) {
            worldGuardAdapter.deleteRegion(plot.getRegionName(), world);
        }
    }

    /**
     * Aggiunge un membro a un lotto
     */
    public void addMember(Plot plot, UUID memberUuid) {
        plot.addTrustedPlayer(memberUuid);

        // Aggiorna database
        plotService.updatePlot(plot);

        // Aggiorna regione WorldGuard
        World world = Bukkit.getWorld(plot.getWorldName());
        if (world != null) {
            worldGuardAdapter.updateRegionMembers(plot, world);
        }
    }

    /**
     * Rimuove un membro da un lotto
     */
    public void removeMember(Plot plot, UUID memberUuid) {
        plot.removeTrustedPlayer(memberUuid);

        // Aggiorna database
        plotService.updatePlot(plot);

        // Aggiorna regione WorldGuard
        World world = Bukkit.getWorld(plot.getWorldName());
        if (world != null) {
            worldGuardAdapter.updateRegionMembers(plot, world);
        }
    }

    /**
     * Cambia il proprietario di un lotto
     */
    public void setOwner(Plot plot, UUID newOwner) {
        plot.setOwner(newOwner);

        // Aggiorna database
        plotService.updatePlot(plot);

        // Aggiorna regione WorldGuard
        World world = Bukkit.getWorld(plot.getWorldName());
        if (world != null) {
            worldGuardAdapter.updateRegionMembers(plot, world);
        }
    }

    /**
     * Cambia il nome di un lotto
     */
    public void setPlotName(Plot plot, String name) {
        plot.setName(name);
        plot.touch();

        // Aggiorna database
        plotService.updatePlot(plot);
    }

    /**
     * Ottiene un lotto per ID
     */
    public Plot getPlotById(UUID id) {
        return plotCache.get(id);
    }

    /**
     * Ottiene un lotto per nome
     */
    public Plot getPlotByName(String name) {
        return plotCache.values().stream()
                .filter(plot -> plot.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    /**
     * Ottiene il lotto alla posizione specificata
     */
    public Plot getPlotAtLocation(Location location) {
        return plotService.getPlotAtLocation(location);
    }

    /**
     * Ottiene tutti i lotti di un giocatore
     */
    public List<Plot> getPlayerPlots(UUID playerUuid) {
        return plotCache.values().stream()
                .filter(plot -> playerUuid.equals(plot.getOwner()))
                .toList();
    }

    /**
     * Ottiene il numero di lotti di un giocatore
     */
    public int getPlayerPlotsCount(UUID playerUuid) {
        return (int) plotCache.values().stream()
                .filter(plot -> playerUuid.equals(plot.getOwner()))
                .count();
    }

    /**
     * Ottiene tutti i lotti
     */
    public Collection<Plot> getAllPlots() {
        return plotCache.values();
    }

    /**
     * Ottiene i lotti liberi
     */
    public List<Plot> getFreePlots() {
        return plotCache.values().stream()
                .filter(Plot::isFree)
                .toList();
    }

    /**
     * Ottiene il SchematicManager
     */
    public SchematicManager getSchematicManager() {
        return schematicManager;
    }

    /**
     * Ottiene il WorldGuardAdapter
     */
    public WorldGuardAdapter getWorldGuardAdapter() {
        return worldGuardAdapter;
    }

    /**
     * Ricarica tutti i lotti
     */
    public void reloadPlots() {
        plotCache.clear();
        loadAllPlots();
    }
}