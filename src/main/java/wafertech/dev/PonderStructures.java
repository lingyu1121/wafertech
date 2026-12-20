package wafertech.dev;

import java.nio.file.Files;
import java.nio.file.Path;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import wafertech.WaferTech;
import wafertech.machine.Machine;

/**
 * 只在開發時用：測試伺服器啟動時，把每台機器（含底板和接口）存成 Ponder 用的結構檔，
 * 放在 assets/wafertech/ponder/&lt;機器 id&gt;.nbt。
 * 結構是 5×5 底板，機器在中間 3×3，控制器朝北（朝向 Ponder 的鏡頭）。
 */
@EventBusSubscriber(modid = WaferTech.ID)
public final class PonderStructures {
    private PonderStructures() {
    }

    @SubscribeEvent
    static void onStarted(ServerStartedEvent event) {
        String out = System.getProperty("wafertech.ponder");
        if (out == null) {
            return;
        }
        ServerLevel level = event.getServer().overworld();
        BlockPos origin = new BlockPos(2000, 100, 2000);
        try {
            Files.createDirectories(Path.of(out));
            for (Machine machine : Machine.values()) {
                save(level, machine, origin, Path.of(out, machine.id + ".nbt"));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not save Ponder structures", e);
        }
    }

    private static void save(ServerLevel level, Machine machine, BlockPos origin, Path file) throws Exception {
        int height = machine.height + 1;
        for (BlockPos pos : BlockPos.betweenClosed(origin, origin.offset(4, 7, 4))) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                boolean edge = x == 0 || z == 0 || x == 4 || z == 4;
                level.setBlock(origin.offset(x, 0, z), (edge ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState(), 2 | 16);
            }
        }
        // Ponder 的鏡頭從北邊看，所以機器正面朝北：控制器在 z=1
        BlockPos controller = origin.offset(2, 2, 1);
        build(level, machine, controller, Direction.NORTH, machine.height);
        port(level, controller, true, 0, 0, 1);
        port(level, controller, false, 2, 0, 1);
        switch (machine) {
            case CHLORINATION_TOWER, CLEANER -> port(level, controller, true, 1, 0, 0);
            case REDUCTION_FURNACE -> port(level, controller, true, 1, 2, 0);
            default -> {
            }
        }
        StructureTemplate template = new StructureTemplate();
        template.fillFromWorld(level, origin, new Vec3i(5, height, 5), false, null);
        CompoundTag tag = template.save(new CompoundTag());
        NbtIo.writeCompressed(tag, file);
    }

    private static void port(ServerLevel level, BlockPos controller, boolean input, int x, int y, int z) {
        level.setBlockAndUpdate(new Machine.Cell(x, y, z, Machine.Part.CASING).at(controller, Direction.NORTH), (input ? WaferTech.INPUT_PORT : WaferTech.OUTPUT_PORT).get().defaultBlockState());
    }

    private static void build(ServerLevel level, Machine machine, BlockPos controller, Direction facing, int layers) {
        for (Machine.Cell cell : machine.cells) {
            if (cell.y() < layers && cell.part() != Machine.Part.CONTROLLER) {
                level.setBlockAndUpdate(cell.at(controller, facing), machine.block(cell.part()).defaultBlockState());
            }
        }
        level.setBlockAndUpdate(controller, machine.block(Machine.Part.CONTROLLER).defaultBlockState().setValue(wafertech.machine.MachineBlock.FACING, facing));
    }
}
