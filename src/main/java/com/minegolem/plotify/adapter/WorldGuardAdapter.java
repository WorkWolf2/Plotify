package com.minegolem.plotify.adapter;

import com.minegolem.plotify.Plotify;
import com.minegolem.plotify.models.Plot;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import com.sk89q.worldguard.domains.DefaultDomain;
import org.bukkit.World;

import java.util.List;
import java.util.UUID;

public class WorldGuardAdapter {

    private final Plotify plugin;
    private final RegionContainer regionContainer;

    public WorldGuardAdapter(Plotify plugin) {
        this.plugin = plugin;
        this.regionContainer = WorldGuard.getInstance().getPlatform().getRegionContainer();
    }

    public boolean createRegion(Plot plot, World world) {
        try {
            RegionManager regionManager = regionContainer.get(BukkitAdapter.adapt(world));
            if (regionManager == null) {
                plugin.getLogger().warning("RegionManager non disponibile per il mondo: " + world.getName());
                return false;
            }

            ProtectedCuboidRegion region = new ProtectedCuboidRegion(
                    plot.getRegionName(),
                    plot.getMinCorner(),
                    plot.getMaxCorner()
            );

            region.setPriority(plugin.getConfigManager().getRegionPriority());

            applyDefaultFlags(region);

            if (plot.getOwner() != null) {
                DefaultDomain owners = new DefaultDomain();
                owners.addPlayer(plot.getOwner());
                region.setOwners(owners);
            }

            if (!plot.getTrustedPlayers().isEmpty()) {
                DefaultDomain members = new DefaultDomain();
                for (UUID uuid : plot.getTrustedPlayers()) {
                    members.addPlayer(uuid);
                }
                region.setMembers(members);
            }

            regionManager.addRegion(region);

            plugin.getLogger().info("Regione creata: " + plot.getRegionName());
            return true;

        } catch (Exception e) {
            plugin.getLogger().severe("Errore nella creazione della regione: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateRegionMembers(Plot plot, World world) {
        try {
            RegionManager regionManager = regionContainer.get(BukkitAdapter.adapt(world));
            if (regionManager == null) return false;

            ProtectedRegion region = regionManager.getRegion(plot.getRegionName());
            if (region == null) {
                return createRegion(plot, world);
            }

            DefaultDomain owners = new DefaultDomain();
            if (plot.getOwner() != null) {
                owners.addPlayer(plot.getOwner());
            }
            region.setOwners(owners);

            DefaultDomain members = new DefaultDomain();
            for (UUID uuid : plot.getTrustedPlayers()) {
                members.addPlayer(uuid);
            }
            region.setMembers(members);

            return true;

        } catch (Exception e) {
            plugin.getLogger().severe("Errore nell'aggiornamento dei membri della regione: " + e.getMessage());
            return false;
        }
    }

    public boolean deleteRegion(String regionName, World world) {
        try {
            RegionManager regionManager = regionContainer.get(BukkitAdapter.adapt(world));
            if (regionManager == null) return false;

            ProtectedRegion region = regionManager.getRegion(regionName);
            if (region != null) {
                regionManager.removeRegion(regionName);
                plugin.getLogger().info("Regione eliminata: " + regionName);
                return true;
            }

            return false;

        } catch (Exception e) {
            plugin.getLogger().severe("Errore nell'eliminazione della regione: " + e.getMessage());
            return false;
        }
    }

    public boolean resetRegionMembers(Plot plot, World world) {
        try {
            RegionManager regionManager = regionContainer.get(BukkitAdapter.adapt(world));
            if (regionManager == null) return false;

            ProtectedRegion region = regionManager.getRegion(plot.getRegionName());
            if (region == null) return false;

            region.setOwners(new DefaultDomain());
            region.setMembers(new DefaultDomain());

            return true;

        } catch (Exception e) {
            plugin.getLogger().severe("Errore nel reset dei membri della regione: " + e.getMessage());
            return false;
        }
    }

    private void applyDefaultFlags(ProtectedRegion region) {
        List<String> flags = plugin.getConfigManager().getWorldGuardFlags();

        for (String flagString : flags) {
            try {
                String[] parts = flagString.split(":");
                if (parts.length != 2) continue;

                String flagName = parts[0].trim();
                String flagValue = parts[1].trim();

                Flag<?> flag = Flags.fuzzyMatchFlag(WorldGuard.getInstance().getFlagRegistry(), flagName);

                if (flag instanceof StateFlag stateFlag) {
                    StateFlag.State state = flagValue.equalsIgnoreCase("allow")
                            ? StateFlag.State.ALLOW
                            : StateFlag.State.DENY;
                    region.setFlag(stateFlag, state);
                }

            } catch (Exception e) {
                plugin.getLogger().warning("Impossibile applicare il flag: " + flagString);
            }
        }
    }

    public boolean regionExists(String regionName, World world) {
        RegionManager regionManager = regionContainer.get(BukkitAdapter.adapt(world));
        if (regionManager == null) return false;

        return regionManager.hasRegion(regionName);
    }

    public ProtectedRegion getRegion(String regionName, World world) {
        RegionManager regionManager = regionContainer.get(BukkitAdapter.adapt(world));
        if (regionManager == null) return null;

        return regionManager.getRegion(regionName);
    }
}