package com.minegolem.plotify.models;

import com.sk89q.worldedit.math.BlockVector3;
import lombok.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Data
@AllArgsConstructor
public class Plot {
    private final UUID id;
    private String name;
    private final String worldName;

    private final BlockVector3 minCorner;
    private final BlockVector3 maxCorner;

    private UUID owner;
    private final Set<UUID> trustedPlayers = new HashSet<>();

    private PlotStatus status = PlotStatus.FREE;

    private long createdAt;
    private long lastModified;
    private long rentedAt;
    private long expiresAt;

    private int maxMembers = 5;
    private double costPerDay = 100.0;

    private String regionName;

    private BlockVector3 spawnLocation;

    public Plot(UUID id, String name, String worldName, BlockVector3 minCorner, BlockVector3 maxCorner) {
        this.id = id;
        this.name = name;
        this.worldName = worldName;
        this.minCorner = minCorner;
        this.maxCorner = maxCorner;
        this.createdAt = System.currentTimeMillis();
        this.lastModified = System.currentTimeMillis();
        this.regionName = "plot_" + id.toString().substring(0, 8);

        int centerX = (minCorner.x() + maxCorner.x()) / 2;
        int centerZ = (minCorner.z() + maxCorner.z()) / 2;
        int groundY = minCorner.y();
        this.spawnLocation = BlockVector3.at(centerX, groundY, centerZ);
    }

    public void setOwner(UUID uuid) {
        this.owner = uuid;
        if (uuid != null && !this.trustedPlayers.contains(uuid)) {
            this.trustedPlayers.add(uuid);
        }
        touch();
    }

    public void addTrustedPlayer(UUID uuid) {
        this.trustedPlayers.add(uuid);
        touch();
    }

    public void removeTrustedPlayer(UUID uuid) {
        this.trustedPlayers.remove(uuid);
        touch();
    }

    public void rent(UUID playerUuid, int days, double totalCost) {
        this.owner = playerUuid;
        this.status = PlotStatus.OCCUPIED;
        this.rentedAt = System.currentTimeMillis();
        this.expiresAt = System.currentTimeMillis() + (days * 24L * 60 * 60 * 1000);
        this.trustedPlayers.clear();
        this.trustedPlayers.add(playerUuid);
        touch();
    }

    public void renew(int additionalDays) {
        long currentExpiry = Math.max(this.expiresAt, System.currentTimeMillis());
        this.expiresAt = currentExpiry + (additionalDays * 24L * 60 * 60 * 1000);
        touch();
    }

    public void closePlot() {
        this.owner = null;
        this.status = PlotStatus.FREE;
        this.trustedPlayers.clear();
        this.rentedAt = 0;
        this.expiresAt = 0;
        touch();
    }

    public boolean isExpired() {
        return status == PlotStatus.OCCUPIED &&
                expiresAt > 0 &&
                System.currentTimeMillis() > expiresAt;
    }

    public boolean isExpiringSoon(long warningTime) {
        if (status != PlotStatus.OCCUPIED || expiresAt == 0) {
            return false;
        }
        long timeLeft = expiresAt - System.currentTimeMillis();
        return timeLeft > 0 && timeLeft <= warningTime;
    }

    public long getTimeRemaining() {
        if (status != PlotStatus.OCCUPIED || expiresAt == 0) {
            return 0;
        }
        return Math.max(0, expiresAt - System.currentTimeMillis());
    }

    public boolean isFree() {
        return status == PlotStatus.FREE || isExpired();
    }

    public boolean hasPermission(UUID playerUuid) {
        return trustedPlayers.contains(playerUuid) ||
                (owner != null && owner.equals(playerUuid));
    }

    public int getMemberCount() {
        return trustedPlayers.size();
    }

    public boolean canAddMember() {
        return getMemberCount() < maxMembers;
    }

    public void touch() {
        this.lastModified = System.currentTimeMillis();
    }

    public enum PlotStatus {
        FREE,
        OCCUPIED,
        EXPIRED
    }
}
