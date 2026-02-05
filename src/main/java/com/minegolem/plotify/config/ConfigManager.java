package com.minegolem.plotify.config;

import com.minegolem.plotify.Plotify;
import lombok.Getter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.List;
import java.util.Map;

@Getter
public class ConfigManager {

    private final Plotify plugin;
    private FileConfiguration config;
    private FileConfiguration messages;

    private String prefix;
    private int defaultMaxPlots;
    private int maxRentDuration;
    private int minRentDuration;
    private double costPerDay;
    private int defaultMaxMembers;
    private double promotionCost;
    private int promotionCooldown;

    private List<String> worldGuardFlags;
    private String regionPrefix;
    private int regionPriority;

    private boolean schematicsEnabled;
    private String schematicsFolder;
    private String freeSchematic;
    private String occupiedSchematic;
    private String resetSchematic;

    private boolean signsEnabled;

    public ConfigManager(Plotify plugin) {
        this.plugin = plugin;
        loadConfigs();
    }

    public void loadConfigs() {
        if (!new File(plugin.getDataFolder(), "config.yml").exists()) {
            plugin.saveResource("config.yml", false);
        }

        if (!new File(plugin.getDataFolder(), "messages_it.yml").exists()) {
            plugin.saveResource("messages_it.yml", false);
        }

        this.config = plugin.getConfig();

        String language = config.getString("general.language", "it");
        File messagesFile = new File(plugin.getDataFolder(), "messages_" + language + ".yml");
        if (!messagesFile.exists()) {
            messagesFile = new File(plugin.getDataFolder(), "messages_it.yml");
        }
        this.messages = YamlConfiguration.loadConfiguration(messagesFile);

        loadSettings();

        plugin.getLogger().info("Configuration loaded successfully!");
    }

    private void loadSettings() {
        this.prefix = messages.getString("prefix", "&8[&6Plotify&8]&r ");

        this.defaultMaxPlots = config.getInt("plots.default-max-plots", 1);
        this.maxRentDuration = config.getInt("plots.max-rent-duration", 90);
        this.minRentDuration = config.getInt("plots.min-rent-duration", 1);
        this.costPerDay = config.getDouble("plots.cost-per-day", 100.0);
        this.defaultMaxMembers = config.getInt("plots.default-max-members", 5);
        this.promotionCost = config.getDouble("plots.promotion-cost", 500.0);
        this.promotionCooldown = config.getInt("plots.promotion-cooldown", 3600);

        this.worldGuardFlags = config.getStringList("worldguard.flags");
        this.regionPrefix = config.getString("worldguard.region-prefix", "plot_");
        this.regionPriority = config.getInt("worldguard.region-priority", 10);

        this.schematicsEnabled = config.getBoolean("schematics.enabled", true);
        this.schematicsFolder = config.getString("schematics.folder", "plugins/Plotify/schematics/");
        this.freeSchematic = config.getString("schematics.free-schematic", "plot_free");
        this.occupiedSchematic = config.getString("schematics.occupied-schematic", "plot_occupied");
        this.resetSchematic = config.getString("schematics.reset-schematic", "plot_reset");

        this.signsEnabled = config.getBoolean("signs.enabled", true);
    }

    public void reloadConfigs() {
        plugin.reloadConfig();
        loadConfigs();
    }

    public String getMessage(String path) {
        return colorize(messages.getString(path, "&cMessaggio non trovato: " + path));
    }

    public String getMessage(String path, Map<String, String> replacements) {
        String message = getMessage(path);
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            message = message.replace(entry.getKey(), entry.getValue());
        }
        return message;
    }

    public List<String> getMessageList(String path) {
        return messages.getStringList(path);
    }

    public String colorize(String message) {
        return message.replace("&", "§");
    }

    public int getMaxPlotsForPlayer(org.bukkit.entity.Player player) {
        for (int i = 100; i >= 1; i--) {
            if (player.hasPermission("plotify.maxplots." + i)) {
                return i;
            }
        }
        return defaultMaxPlots;
    }

    public String formatTime(long milliseconds) {
        long seconds = milliseconds / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days > 0) {
            return days + " giorni";
        } else if (hours > 0) {
            return hours + " ore";
        } else if (minutes > 0) {
            return minutes + " minuti";
        } else {
            return seconds + " secondi";
        }
    }

    public String formatDate(long timestamp) {
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm");
        return sdf.format(new java.util.Date(timestamp));
    }
}
