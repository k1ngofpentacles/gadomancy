package dev.movingcastle.gadomancy.manipulator;

import dev.movingcastle.gadomancy.Gadomancy;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * The original's {@code ancientStoneRecipes} option (default off: "skyblock") as a built-in data pack that is off by default: its research entry and two
 * recipes (arcane workbench: four ancient stones; cauldron: an ancient pedestal) live in {@code resourcepacks/ancient_stones} (written by
 * {@code tools/gen_g4_gate.py}), so no config code and no load conditions are needed in the host's research loader. The player turns it on in world
 * creation or with {@code /datapack enable "mod/gadomancy:resourcepacks/ancient_stones"}. Registered on the mod bus in {@link Gadomancy}.
 */
public final class AncientStonesPack {
    public static final String PACK = "resourcepacks/ancient_stones";

    private AncientStonesPack() {
    }

    public static void onAddPackFinders(AddPackFindersEvent event) {
        event.addPackFinders(Gadomancy.id(PACK), PackType.SERVER_DATA, Component.literal("Gadomancy: Ancient Stones"), PackSource.FEATURE, false,
                Pack.Position.TOP);
    }
}
