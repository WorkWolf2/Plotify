package com.minegolem.plotify.utils;

import com.minegolem.plotify.models.Plot;
import com.sk89q.worldedit.math.BlockVector3;
import lombok.experimental.UtilityClass;
import org.bukkit.Location;

@UtilityClass
public class PlotUtils {
    public static boolean isInside(Plot plot, Location location) {
        if (!location.getWorld().getName().equals(plot.getWorldName())) {
            return false;
        }

        BlockVector3 min = plot.getMinCorner();
        BlockVector3 max = plot.getMaxCorner();

        int x = location.getBlockX();
        int y = location.getBlockY();
        int z = location.getBlockZ();

        return x >= min.x() && x <= max.x()
                && y >= min.y() && y <= max.y()
                && z >= min.z() && z <= max.z();
    }
}
