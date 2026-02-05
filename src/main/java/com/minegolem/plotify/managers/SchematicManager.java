package com.minegolem.plotify.managers;

import com.fastasyncworldedit.core.FaweAPI;
import com.minegolem.plotify.Plotify;
import com.minegolem.plotify.models.Plot;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.session.ClipboardHolder;
import org.bukkit.World;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

public class SchematicManager {

    private final Plotify plugin;
    private final File schematicsFolder;

    public SchematicManager(Plotify plugin) {
        this.plugin = plugin;
        String folderPath = plugin.getConfigManager().getSchematicsFolder();
        this.schematicsFolder = new File(folderPath);

        if (!schematicsFolder.exists()) {
            schematicsFolder.mkdirs();
            plugin.getLogger().info("Cartella schematics creata: " + schematicsFolder.getAbsolutePath());
        }
    }

    public boolean pasteSchematic(String schematicName, Plot plot, World world) {
        if (!plugin.getConfigManager().isSchematicsEnabled()) {
            return false;
        }

        File schematicFile = getSchematicFile(schematicName);
        if (!schematicFile.exists()) {
            plugin.getLogger().warning("Schematica non trovata: " + schematicFile.getAbsolutePath());
            return false;
        }

        try {
            ClipboardFormat format = ClipboardFormats.findByFile(schematicFile);
            if (format == null) {
                plugin.getLogger().warning("Formato schematica non supportato: " + schematicFile.getName());
                return false;
            }

            Clipboard clipboard;
            try (FileInputStream fis = new FileInputStream(schematicFile);
                 ClipboardReader reader = format.getReader(fis)) {
                clipboard = reader.read();
            }

            com.sk89q.worldedit.world.World weWorld = BukkitAdapter.adapt(world);
            try (EditSession editSession = WorldEdit.getInstance().newEditSession(weWorld)) {

                BlockVector3 pastePosition = plot.getMinCorner();

                Operation operation = new ClipboardHolder(clipboard)
                        .createPaste(editSession)
                        .to(pastePosition)
                        .ignoreAirBlocks(false)
                        .build();

                Operations.complete(operation);

                plugin.getLogger().info("Schematica posizionata: " + schematicName + " nel lotto " + plot.getName());
                return true;
            }

        } catch (Exception e) {
            plugin.getLogger().severe("Errore nel posizionare la schematica: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public boolean pasteFreeSchematic(Plot plot, World world) {
        String schematicName = plugin.getConfigManager().getFreeSchematic();
        return pasteSchematic(schematicName, plot, world);
    }

    public boolean pasteOccupiedSchematic(Plot plot, World world) {
        String schematicName = plugin.getConfigManager().getOccupiedSchematic();
        return pasteSchematic(schematicName, plot, world);
    }

    public boolean resetPlotSchematic(Plot plot, World world) {
        String schematicName = plugin.getConfigManager().getResetSchematic();
        return pasteSchematic(schematicName, plot, world);
    }

    public boolean saveSchematic(String name, Plot plot, World world) {
        if (!plugin.getConfigManager().isSchematicsEnabled()) {
            return false;
        }

        try {
            com.sk89q.worldedit.world.World weWorld = BukkitAdapter.adapt(world);

            com.sk89q.worldedit.regions.CuboidRegion region =
                    new com.sk89q.worldedit.regions.CuboidRegion(
                            weWorld,
                            plot.getMinCorner(),
                            plot.getMaxCorner()
                    );

            try (EditSession editSession = WorldEdit.getInstance().newEditSession(weWorld)) {
                com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard clipboard =
                        new com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard(region);

                clipboard.setOrigin(plot.getMinCorner());

                com.sk89q.worldedit.function.operation.ForwardExtentCopy copy =
                        new com.sk89q.worldedit.function.operation.ForwardExtentCopy(
                                editSession, region, clipboard, region.getMinimumPoint()
                        );

                Operations.complete(copy);

                File outputFile = getSchematicFile(name);
                ClipboardFormat format = ClipboardFormats.findByFile(outputFile);
                if (format == null) {
                    format = ClipboardFormats.findByAlias("sponge");
                }

                if (format != null) {
                    try (var writer = format.getWriter(new java.io.FileOutputStream(outputFile))) {
                        writer.write(clipboard);
                    }

                    plugin.getLogger().info("Schematica salvata: " + name);
                    return true;
                }
            }

        } catch (Exception e) {
            plugin.getLogger().severe("Errore nel salvare la schematica: " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    private File getSchematicFile(String name) {
        if (!name.endsWith(".schem") && !name.endsWith(".schematic")) {
            name += ".schem";
        }
        return new File(schematicsFolder, name);
    }

    public boolean schematicExists(String name) {
        return getSchematicFile(name).exists();
    }
}
