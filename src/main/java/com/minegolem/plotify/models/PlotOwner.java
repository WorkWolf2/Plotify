package com.minegolem.plotify.models;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@AllArgsConstructor
@Getter
@Setter
public class PlotOwner {
    private final UUID uuid;
    private String lastKnownName;
    private int maxPlots;
}
