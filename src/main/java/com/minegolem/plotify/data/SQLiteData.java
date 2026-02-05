package com.minegolem.plotify.data;

import com.minegolem.plotify.Plotify;
import com.minegolem.plotify.models.Plot;
import com.sk89q.worldedit.math.BlockVector3;
import org.bukkit.Location;

import java.io.File;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SQLiteData implements Data {

    private final Plotify plugin;
    private Connection connection;
    private final File databaseFile;

    public SQLiteData(Plotify plugin) {
        this.plugin = plugin;
        String fileName = plugin.getConfigManager().getConfig().getString("database.sqlite-file", "plots.db");
        this.databaseFile = new File(plugin.getDataFolder(), fileName);

        connect();
        createTables();
    }

    private void connect() {
        try {
            Class.forName("org.sqlite.JDBC");
            String url = "jdbc:sqlite:" + databaseFile.getAbsolutePath();
            connection = DriverManager.getConnection(url);
            plugin.getLogger().info("Database SQLite connesso!");
        } catch (Exception e) {
            plugin.getLogger().severe("Errore connessione database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void createTables() {
        String createPlotsTable = """
            CREATE TABLE IF NOT EXISTS plots (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                world_name TEXT NOT NULL,
                min_x INTEGER NOT NULL,
                min_y INTEGER NOT NULL,
                min_z INTEGER NOT NULL,
                max_x INTEGER NOT NULL,
                max_y INTEGER NOT NULL,
                max_z INTEGER NOT NULL,
                spawn_x INTEGER,
                spawn_y INTEGER,
                spawn_z INTEGER,
                owner TEXT,
                status TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                last_modified INTEGER NOT NULL,
                rented_at INTEGER,
                expires_at INTEGER,
                max_members INTEGER DEFAULT 5,
                cost_per_day REAL DEFAULT 100.0,
                region_name TEXT
            )
        """;

        String createMembersTable = """
            CREATE TABLE IF NOT EXISTS plot_members (
                plot_id TEXT NOT NULL,
                player_uuid TEXT NOT NULL,
                added_at INTEGER NOT NULL,
                PRIMARY KEY (plot_id, player_uuid),
                FOREIGN KEY (plot_id) REFERENCES plots(id) ON DELETE CASCADE
            )
        """;

        try (Statement stmt = connection.createStatement()) {
            stmt.execute(createPlotsTable);
            stmt.execute(createMembersTable);
            plugin.getLogger().info("Tabelle database create/verificate!");
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore creazione tabelle: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void savePlot(Plot plot) {
        String sql = """
            INSERT INTO plots (id, name, world_name, min_x, min_y, min_z, max_x, max_y, max_z,
                              spawn_x, spawn_y, spawn_z, owner, status, created_at, last_modified,
                              rented_at, expires_at, max_members, cost_per_day, region_name)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, plot.getId().toString());
            pstmt.setString(2, plot.getName());
            pstmt.setString(3, plot.getWorldName());
            pstmt.setInt(4, plot.getMinCorner().x());
            pstmt.setInt(5, plot.getMinCorner().y());
            pstmt.setInt(6, plot.getMinCorner().z());
            pstmt.setInt(7, plot.getMaxCorner().x());
            pstmt.setInt(8, plot.getMaxCorner().y());
            pstmt.setInt(9, plot.getMaxCorner().z());

            BlockVector3 spawn = plot.getSpawnLocation();
            pstmt.setInt(10, spawn.x());
            pstmt.setInt(11, spawn.y());
            pstmt.setInt(12, spawn.z());

            pstmt.setString(13, plot.getOwner() != null ? plot.getOwner().toString() : null);
            pstmt.setString(14, plot.getStatus().name());
            pstmt.setLong(15, plot.getCreatedAt());
            pstmt.setLong(16, plot.getLastModified());
            pstmt.setLong(17, plot.getRentedAt());
            pstmt.setLong(18, plot.getExpiresAt());
            pstmt.setInt(19, plot.getMaxMembers());
            pstmt.setDouble(20, plot.getCostPerDay());
            pstmt.setString(21, plot.getRegionName());

            pstmt.executeUpdate();

            // Salva i membri
            savePlotMembers(plot);

        } catch (SQLException e) {
            plugin.getLogger().severe("Errore salvataggio lotto: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void savePlotMembers(Plot plot) {
        // Prima rimuovi tutti i membri esistenti
        String deleteSql = "DELETE FROM plot_members WHERE plot_id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(deleteSql)) {
            pstmt.setString(1, plot.getId().toString());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore rimozione membri: " + e.getMessage());
        }

        // Poi inserisci i nuovi membri
        String insertSql = "INSERT INTO plot_members (plot_id, player_uuid, added_at) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(insertSql)) {
            for (UUID memberUuid : plot.getTrustedPlayers()) {
                pstmt.setString(1, plot.getId().toString());
                pstmt.setString(2, memberUuid.toString());
                pstmt.setLong(3, System.currentTimeMillis());
                pstmt.executeUpdate();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore inserimento membri: " + e.getMessage());
        }
    }

    @Override
    public Plot getPlotById(UUID id) {
        String sql = "SELECT * FROM plots WHERE id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, id.toString());
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return plotFromResultSet(rs);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore recupero lotto: " + e.getMessage());
        }

        return null;
    }

    @Override
    public Plot getPlotAtLocation(Location location) {
        String sql = "SELECT * FROM plots WHERE world_name = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, location.getWorld().getName());
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                Plot plot = plotFromResultSet(rs);

                // Verifica se la location è dentro il lotto
                if (isLocationInPlot(location, plot)) {
                    return plot;
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore ricerca lotto: " + e.getMessage());
        }

        return null;
    }

    private boolean isLocationInPlot(Location loc, Plot plot) {
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();

        BlockVector3 min = plot.getMinCorner();
        BlockVector3 max = plot.getMaxCorner();

        return x >= min.x() && x <= max.x() &&
                y >= min.y() && y <= max.y() &&
                z >= min.z() && z <= max.z();
    }

    @Override
    public List<Plot> getPlotsByOwner(UUID owner) {
        List<Plot> plots = new ArrayList<>();
        String sql = "SELECT * FROM plots WHERE owner = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, owner.toString());
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                plots.add(plotFromResultSet(rs));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore recupero lotti owner: " + e.getMessage());
        }

        return plots;
    }

    @Override
    public List<Plot> getAllPlots() {
        List<Plot> plots = new ArrayList<>();
        String sql = "SELECT * FROM plots";

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                plots.add(plotFromResultSet(rs));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore recupero tutti i lotti: " + e.getMessage());
        }

        return plots;
    }

    @Override
    public void updatePlot(Plot plot) {
        String sql = """
            UPDATE plots SET name = ?, owner = ?, status = ?, last_modified = ?,
                           rented_at = ?, expires_at = ?, max_members = ?, cost_per_day = ?
            WHERE id = ?
        """;

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, plot.getName());
            pstmt.setString(2, plot.getOwner() != null ? plot.getOwner().toString() : null);
            pstmt.setString(3, plot.getStatus().name());
            pstmt.setLong(4, plot.getLastModified());
            pstmt.setLong(5, plot.getRentedAt());
            pstmt.setLong(6, plot.getExpiresAt());
            pstmt.setInt(7, plot.getMaxMembers());
            pstmt.setDouble(8, plot.getCostPerDay());
            pstmt.setString(9, plot.getId().toString());

            pstmt.executeUpdate();

            // Aggiorna i membri
            savePlotMembers(plot);

        } catch (SQLException e) {
            plugin.getLogger().severe("Errore aggiornamento lotto: " + e.getMessage());
        }
    }

    @Override
    public void deletePlot(UUID id) {
        String sql = "DELETE FROM plots WHERE id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, id.toString());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore eliminazione lotto: " + e.getMessage());
        }
    }

    @Override
    public boolean plotExists(UUID id) {
        String sql = "SELECT COUNT(*) FROM plots WHERE id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, id.toString());
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore verifica esistenza lotto: " + e.getMessage());
        }

        return false;
    }

    private Plot plotFromResultSet(ResultSet rs) throws SQLException {
        UUID id = UUID.fromString(rs.getString("id"));
        String name = rs.getString("name");
        String worldName = rs.getString("world_name");

        BlockVector3 minCorner = BlockVector3.at(
                rs.getInt("min_x"),
                rs.getInt("min_y"),
                rs.getInt("min_z")
        );

        BlockVector3 maxCorner = BlockVector3.at(
                rs.getInt("max_x"),
                rs.getInt("max_y"),
                rs.getInt("max_z")
        );

        BlockVector3 spawnLocation = BlockVector3.at(
                rs.getInt("spawn_x"),
                rs.getInt("spawn_y"),
                rs.getInt("spawn_z")
        );

        String ownerStr = rs.getString("owner");
        UUID owner = ownerStr != null ? UUID.fromString(ownerStr) : null;

        Plot.PlotStatus status = Plot.PlotStatus.valueOf(rs.getString("status"));

        Plot plot = new Plot(id, name, worldName, minCorner, maxCorner);
        plot.setOwner(owner);
        plot.setStatus(status);
        plot.setCreatedAt(rs.getLong("created_at"));
        plot.setLastModified(rs.getLong("last_modified"));
        plot.setRentedAt(rs.getLong("rented_at"));
        plot.setExpiresAt(rs.getLong("expires_at"));
        plot.setMaxMembers(rs.getInt("max_members"));
        plot.setCostPerDay(rs.getDouble("cost_per_day"));
        plot.setRegionName(rs.getString("region_name"));
        plot.setSpawnLocation(spawnLocation);

        // Carica i membri
        loadPlotMembers(plot);

        return plot;
    }

    private void loadPlotMembers(Plot plot) {
        String sql = "SELECT player_uuid FROM plot_members WHERE plot_id = ?";

        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, plot.getId().toString());
            ResultSet rs = pstmt.executeQuery();

            while (rs.next()) {
                UUID memberUuid = UUID.fromString(rs.getString("player_uuid"));
                plot.getTrustedPlayers().add(memberUuid);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore caricamento membri: " + e.getMessage());
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                plugin.getLogger().info("Database chiuso!");
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Errore chiusura database: " + e.getMessage());
        }
    }
}

