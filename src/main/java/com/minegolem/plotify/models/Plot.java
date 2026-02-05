package com.minegolem.plotify.models;

import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.math.Vector3;
import lombok.*;

import java.util.Set;
import java.util.UUID;

@RequiredArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode
public class Plot {
    private final UUID id;
    private final String worldName;

    private final BlockVector3 minCorner;
    private final BlockVector3 maxCorner;

    private UUID owner;
    private final Set<UUID> trustedPlayers;

    private long createdAt;
    private long lastModified;

    public void setOwner(UUID uuid) {
        this.trustedPlayers.add(uuid);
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

    public void touch() {
        this.lastModified = System.currentTimeMillis();
    }
}
