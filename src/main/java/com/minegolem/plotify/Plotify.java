package com.minegolem.plotify;

import com.minegolem.plotify.commands.PlotAdminCommand;
import com.minegolem.plotify.commands.PlotCommand;
import com.minegolem.plotify.config.ConfigManager;
import com.minegolem.plotify.data.Data;
import com.minegolem.plotify.data.SQLiteData;
import com.minegolem.plotify.listeners.GUIListener;
import com.minegolem.plotify.managers.PlotManager;
import com.minegolem.plotify.service.PlotService;
import lombok.Getter;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

@Getter
public final class Plotify extends JavaPlugin {

    private ConfigManager configManager;
    private Data data;
    private PlotService plotService;
    private PlotManager plotManager;
    private Economy economy;

    @Override
    public void onEnable() {
        // Banner
        getLogger().info("  ____  _       _   _  __       ");
        getLogger().info(" |  _ \\| | ___ | |_(_)/ _|_   _ ");
        getLogger().info(" | |_) | |/ _ \\| __| | |_| | | |");
        getLogger().info(" |  __/| | (_) | |_| |  _| |_| |");
        getLogger().info(" |_|   |_|\\___/ \\__|_|_|  \\__, |");
        getLogger().info("                          |___/ ");

        // Inizializza configuration
        configManager = new ConfigManager(this);

        // Setup economy (Vault)
        if (!setupEconomy()) {
            getLogger().warning("Vault non trovato! Le funzionalità di economia saranno disabilitate.");
        }

        // Inizializza database
        initializeDatabase();

        // Inizializza servizi
        plotService = new PlotService(data);
        plotManager = new PlotManager(this);

        // Registra comandi
        registerCommands();

        // Registra listeners
        registerListeners();

        getLogger().info("Plotify abilitato con successo!");
    }

    @Override
    public void onDisable() {
        // Chiudi connessione database
        if (data instanceof SQLiteData sqliteData) {
            sqliteData.close();
        }

        getLogger().info("Plotify disabilitato!");
    }

    private void initializeDatabase() {
        String dbType = getConfig().getString("database.type", "sqlite");

        if (dbType.equalsIgnoreCase("sqlite")) {
            data = new SQLiteData(this);
            getLogger().info("Database SQLite inizializzato!");
        } else {
            getLogger().severe("Tipo database non supportato: " + dbType);
            getLogger().severe("Uso SQLite come fallback.");
            data = new SQLiteData(this);
        }
    }

    private void registerCommands() {
        PlotCommand plotCommand = new PlotCommand(this);
        getCommand("plot").setExecutor(plotCommand);
        getCommand("plot").setTabCompleter(plotCommand);

        PlotAdminCommand plotAdminCommand = new PlotAdminCommand(this);
        getCommand("plotadmin").setExecutor(plotAdminCommand);
        getCommand("plotadmin").setTabCompleter(plotAdminCommand);

        getLogger().info("Comandi registrati!");
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(new GUIListener(this), this);
        getLogger().info("Listeners registrati!");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }

        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager()
                .getRegistration(Economy.class);

        if (rsp == null) {
            return false;
        }

        economy = rsp.getProvider();
        return economy != null;
    }
}