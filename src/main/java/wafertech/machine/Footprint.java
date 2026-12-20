package wafertech.machine;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 成形後機器的碰撞外形：跟著模型的機身走，空著的地方（前面一排、塔旁邊）就能直接走過去，
 * 不會撞到看不見的牆。座標跟 MachineRenderer 一樣：原點在控制器後面那格的底部中心，正面朝 +z。
 */
public final class Footprint {
    /** x0, z0, x1, z1, y0, y1（模型座標，未套用機櫃的伸縮）。 */
    private static final Map<Machine, float[][]> BOXES = new EnumMap<>(Machine.class);

    static {
        float[] cabinet = {-1.4F, -1.35F, 1.4F, 0.8F, 0, 0};
        BOXES.put(Machine.EVAPORATION_POND, new float[][]{with(cabinet, 0, 1.8F)});
        BOXES.put(Machine.ELECTROLYZER, new float[][]{with(cabinet, 0, 2.2F), {-1.2F, -1.2F, 1.2F, 0.6F, 2.2F, 2.85F}});
        BOXES.put(Machine.ARC_FURNACE, new float[][]{with(cabinet, 0, 2.2F), {-1.15F, -1.15F, 1.15F, 0.55F, 2.2F, 3.0F}});
        BOXES.put(Machine.CHLORINATION_TOWER, new float[][]{with(cabinet, 0, 2.2F), {-1.2F, -1.2F, 1.2F, 0.6F, 2.2F, 2.95F},
                {-0.42F, -0.67F, 0.42F, 0.17F, 2.95F, 5.75F}});
        BOXES.put(Machine.REDUCTION_FURNACE, new float[][]{with(cabinet, 0, 3.1F)});
        BOXES.put(Machine.CRYSTAL_FURNACE, new float[][]{with(cabinet, 0, 2.2F), {-1.2F, -1.2F, 1.2F, 0.6F, 2.2F, 3.6F},
                {-0.72F, -0.67F, 0.12F, 0.17F, 3.6F, 5.55F}});
        BOXES.put(Machine.WIRE_SAW, new float[][]{with(cabinet, 0, 2.35F)});
        BOXES.put(Machine.POLISHER, new float[][]{with(cabinet, 0, 2.35F)});
        BOXES.put(Machine.CLEANER, new float[][]{with(cabinet, 0, 2.85F)});
    }

    private Footprint() {
    }

    /** 主機櫃頂面的高度（模型座標），三色燈就立在這上面。 */
    public static float baseTop(Machine machine) {
        return BOXES.get(machine)[0][5];
    }

    private static float[] with(float[] box, float y0, float y1) {
        return new float[]{box[0], box[1], box[2], box[3], y0, y1};
    }

    /** 某一格零件的碰撞形狀（方塊座標 0..1）；整格都在機身外面就回傳空的。 */
    public static VoxelShape shape(Machine machine, Machine.Cell cell, Direction facing) {
        VoxelShape shape = Shapes.empty();
        // 這格在模型座標裡的範圍
        float cx0 = cell.x() - 1.5F;
        float cz0 = cell.z() - 1.5F;
        float cy0 = cell.y();
        for (float[] b : BOXES.get(machine)) {
            // 機櫃在畫的時候有伸縮，讓兩側和背面貼齊方塊邊界
            double x0 = b[0] * 1.06 - cx0;
            double x1 = b[2] * 1.06 - cx0;
            double z0 = b[1] * 1.086 - 0.0185 - cz0;
            double z1 = b[3] * 1.086 - 0.0185 - cz0;
            double y0 = b[4] - cy0;
            double y1 = b[5] - cy0;
            x0 = clamp(x0);
            x1 = clamp(x1);
            z0 = clamp(z0);
            z1 = clamp(z1);
            y0 = clamp(y0);
            y1 = clamp(y1);
            if (x1 - x0 < 0.01 || z1 - z0 < 0.01 || y1 - y0 < 0.01) {
                continue;
            }
            shape = Shapes.joinUnoptimized(shape, rotate(x0, y0, z0, x1, y1, z1, facing), BooleanOp.OR);
        }
        return shape.optimize();
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    /** 模型座標朝南（+z），依控制器朝向轉過去。模型的 +x 是 facing 的逆時針方向。 */
    private static VoxelShape rotate(double x0, double y0, double z0, double x1, double y1, double z1, Direction facing) {
        return switch (facing) {
            case SOUTH -> box(x0, y0, z0, x1, y1, z1);
            case NORTH -> box(1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0);
            case EAST -> box(z0, y0, 1 - x1, z1, y1, 1 - x0);
            default -> box(1 - z1, y0, x0, 1 - z0, y1, x1);
        };
    }

    private static VoxelShape box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return Block.box(x0 * 16, y0 * 16, z0 * 16, x1 * 16, y1 * 16, z1 * 16);
    }

    /** 找出這格零件屬於哪台成形的機器，算出它的碰撞形狀。找不到就當整格。 */
    public static VoxelShape forPart(BlockGetter getter, BlockPos pos) {
        if (!(getter instanceof net.minecraft.world.level.Level level)) {
            return Shapes.block();
        }
        String key = level.dimension().location() + "@" + pos.asLong();
        Entry cached = CACHE.get(key);
        // 快取記住是哪台機器；那台還在、方向沒變才用
        if (cached != null) {
            var state = level.getBlockState(cached.controller());
            if (state.getBlock() instanceof MachineBlock && state.getValue(MachineBlock.FORMED) && state.getValue(MachineBlock.FACING) == cached.facing()) {
                return cached.shape();
            }
            CACHE.remove(key);
        }
        MachineBlockEntity entity = Machine.findFormed(level, pos);
        if (entity == null) {
            return Shapes.block();
        }
        Direction facing = entity.getBlockState().getValue(MachineBlock.FACING);
        for (Machine.Cell cell : entity.machine.cells) {
            if (cell.at(entity.getBlockPos(), facing).equals(pos)) {
                VoxelShape shape = shape(entity.machine, cell, facing);
                CACHE.put(key, new Entry(entity.getBlockPos(), facing, shape));
                return shape;
            }
        }
        return Shapes.block();
    }

    private record Entry(BlockPos controller, Direction facing, VoxelShape shape) {
    }

    private static final Map<String, Entry> CACHE = new java.util.concurrent.ConcurrentHashMap<>();
}