package com.minegolem.plotify.data;

import com.minegolem.plotify.models.Plot;
import org.bukkit.Location;

import java.util.List;
import java.util.UUID;

public interface Data {

    // save
    void savePlot(Plot plot);

    Plot getPlotById(UUID id);

    Plot getPlotAtLocation(Location location);

    // get
    List<Plot> getPlotsByOwner(UUID owner);

    List<Plot> getAllPlots();

    // update / delete / utility
    void updatePlot(Plot plot);

    void deletePlot(UUID id);

    boolean plotExists(UUID id);

}
