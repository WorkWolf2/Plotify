package com.minegolem.plotify.service;

import com.minegolem.plotify.data.Data;
import com.minegolem.plotify.models.Plot;
import lombok.RequiredArgsConstructor;
import org.bukkit.Location;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public class PlotService {

    private final Data data;

    public Plot createPlot(Plot plot) {
        data.savePlot(plot);
        return plot;
    }

    public Plot getPlotById(UUID id) {
        return data.getPlotById(id);
    }

    public Plot getPlotAtLocation(Location location) {
        return data.getPlotAtLocation(location);
    }

    public List<Plot> getPlotsByOwner(UUID owner) {
        return data.getPlotsByOwner(owner);
    }

    public void deletePlot(UUID id) {
        data.deletePlot(id);
    }

    public void updatePlot(Plot plot) {
        data.updatePlot(plot);
    }
}
