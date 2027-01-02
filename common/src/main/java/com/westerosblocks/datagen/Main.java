package com.westerosblocks.datagen;

import com.westerosblocks.datagen.type.ConnectorGenerator;
import com.westerosblocks.datagen.type.TallDoorGenerator;
import com.westerosblocks.datagen.type.BalconyGenerator;
import com.westerosblocks.datagen.type.AwningGenerator;
import com.westerosblocks.datagen.type.ArrowSlitGenerator;
import com.westerosblocks.datagen.type.ChairGenerator;
import com.westerosblocks.datagen.type.RowGenerator;
import com.westerosblocks.datagen.type.ParticleGenerator;
import com.westerosblocks.datagen.type.TorchGenerator;
import com.westerosblocks.datagen.type.FanGenerator;
import com.westerosblocks.datagen.type.MountedSlabGenerator;
import com.westerosblocks.datagen.type.MountedGenerator;
import com.westerosblocks.datagen.type.FireGenerator;
import com.westerosblocks.datagen.type.RailGenerator;
import com.westerosblocks.datagen.type.PaneGenerator;
import com.westerosblocks.datagen.type.BedGenerator;
import com.westerosblocks.datagen.type.VinesGenerator;
import com.westerosblocks.datagen.type.OrientedLadderGenerator;
import com.westerosblocks.datagen.type.LadderGenerator;
import com.westerosblocks.datagen.type.CropGenerator;
import com.westerosblocks.datagen.type.CuboidGenerator;
import com.westerosblocks.datagen.type.CrossGenerator;
import com.westerosblocks.datagen.type.CuboidFacingGenerator;
import com.westerosblocks.datagen.type.CuboidNsewGenerator;
import com.westerosblocks.datagen.type.CuboidTurnGenerator;
import com.westerosblocks.datagen.type.DoorGenerator;
import com.westerosblocks.datagen.type.BuntingGenerator;
import com.westerosblocks.datagen.type.FenceGateGenerator;
import com.westerosblocks.datagen.type.FlowerbedGenerator;
import com.westerosblocks.datagen.type.FurnaceGenerator;
import com.westerosblocks.datagen.type.TrapDoorGenerator;
import com.westerosblocks.datagen.type.FlowerPotGenerator;
import com.westerosblocks.datagen.type.LayerGenerator;
import com.westerosblocks.datagen.type.LeavesGenerator;
import com.westerosblocks.datagen.type.LogGenerator;
import com.westerosblocks.datagen.type.CuboidNsewStackGenerator;
import com.westerosblocks.datagen.type.SlabGenerator;
import com.westerosblocks.datagen.type.SolidGenerator;
import com.westerosblocks.datagen.type.BigDoorGenerator;
import com.westerosblocks.datagen.type.ItemFrameGenerator;
import com.westerosblocks.datagen.type.StairGenerator;
import com.westerosblocks.definition.BlockDefinition;
import com.westerosblocks.definition.Definitions;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Generates the blockstates, models and item definitions from the block definitions.
 * It needs no running game: run it with {@code gradlew :common:generateAssets}. The files
 * go to {@code common/src/generated/resources} and are committed.
 */
public final class Main {
    private static final Map<String, BlockGenerator> GENERATORS = new LinkedHashMap<>();

    static {
        GENERATORS.put("solid", new SolidGenerator());
        GENERATORS.put("bigdoor", new BigDoorGenerator());
        GENERATORS.put("item-frame", new ItemFrameGenerator());
        GENERATORS.put("slab", new SlabGenerator());
        GENERATORS.put("cuboid", new CuboidGenerator());
        GENERATORS.put("cuboid-nsew", new CuboidNsewGenerator());
        GENERATORS.put("cuboid-nsew-stack", new CuboidNsewStackGenerator());
        GENERATORS.put("plant", new CrossGenerator());
        GENERATORS.put("web", new CrossGenerator());
        GENERATORS.put("layer", new LayerGenerator());
        GENERATORS.put("flowerpot", new FlowerPotGenerator());
        GENERATORS.put("fencegate", new FenceGateGenerator());
        GENERATORS.put("sand", GENERATORS.get("solid"));
        GENERATORS.put("soul-sand", GENERATORS.get("solid"));
        GENERATORS.put("beacon", GENERATORS.get("cuboid"));
        GENERATORS.put("cuboid-ne", CuboidFacingGenerator.northEast());
        GENERATORS.put("cuboid-nsewud", CuboidFacingGenerator.sixWay());
        GENERATORS.put("cuboid-16way", CuboidTurnGenerator.sixteenWay());
        GENERATORS.put("cuboid-8way", CuboidTurnGenerator.eightWay());
        GENERATORS.put("log", new LogGenerator());
        GENERATORS.put("leaves", new LeavesGenerator());
        GENERATORS.put("door", new DoorGenerator(false));
        GENERATORS.put("halfdoor", new DoorGenerator(true));
        GENERATORS.put("trapdoor", new TrapDoorGenerator());
        GENERATORS.put("furnace", new FurnaceGenerator());
        GENERATORS.put("flowerbed", new FlowerbedGenerator());
        GENERATORS.put("bunting", new BuntingGenerator());
        GENERATORS.put("crop", new CropGenerator());
        GENERATORS.put("ladder", new LadderGenerator());
        GENERATORS.put("oriented_ladder", new OrientedLadderGenerator());
        GENERATORS.put("vines", new VinesGenerator());
        GENERATORS.put("bed", new BedGenerator());
        GENERATORS.put("pane", new PaneGenerator());
        GENERATORS.put("rail", new RailGenerator());
        GENERATORS.put("fire", new FireGenerator());
        GENERATORS.put("mounted", new MountedGenerator());
        GENERATORS.put("mounted_slab", new MountedSlabGenerator());
        GENERATORS.put("fan", new FanGenerator());
        GENERATORS.put("torch", new TorchGenerator());
        GENERATORS.put("particle", new ParticleGenerator());
        GENERATORS.put("table", RowGenerator.table());
        GENERATORS.put("bench", RowGenerator.bench());
        GENERATORS.put("chair", new ChairGenerator());
        GENERATORS.put("arrow-slit", new ArrowSlitGenerator());
        GENERATORS.put("awning", new AwningGenerator());
        GENERATORS.put("balcony", new BalconyGenerator());
        GENERATORS.put("talldoor", new TallDoorGenerator());
        GENERATORS.put("stair", new StairGenerator());
        GENERATORS.put("wall", new ConnectorGenerator(true));
        GENERATORS.put("fence", new ConnectorGenerator(false));
    }

    private Main() {
    }

    public static Output generate(Definitions definitions) {
        Output output = new Output();
        Assets assets = new Assets(output);
        for (BlockDefinition block : definitions.all()) {
            BlockGenerator generator = GENERATORS.get(block.type());
            if (generator != null) {
                generator.generate(block, assets);
            }
        }
        TagGenerator.generate(definitions, GENERATORS.keySet(), output);
        LangGenerator.generate(definitions, output);
        PolytoneGenerator.generate(definitions, GENERATORS.keySet(), output);
        return output;
    }

    public static void main(String[] args) {
        Path root = Path.of(args[0]);
        Definitions definitions = Definitions.load();
        Output output = generate(definitions);
        int written = output.writeTo(root);
        Map<String, Integer> waiting = new TreeMap<>();
        definitions.all().stream().filter(block -> !GENERATORS.containsKey(block.type()))
                .forEach(block -> waiting.merge(block.type(), 1, Integer::sum));
        System.out.println(output.files().size() + " files generated, " + written + " changed on disk");
        if (!waiting.isEmpty()) {
            System.out.println("Block types with no generator yet: " + waiting);
        }
    }
}
