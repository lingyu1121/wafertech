package wafertech.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import wafertech.WaferTech;

/**
 * 每台多方塊機器的定義。底面是 3x3，每層最後一排是正面，控制器固定在第二層正面中間。
 * C 外殼、K 控制器、U 坩堝、G 玻璃、E 電極、S 不鏽鋼罩板、H 加熱器、P 提拉機、R 導輪、D 鑽石線網、T 精餾塔板、L 拋光盤、W 清洗槽、~ 水源、- 空氣、空格不屬於機器
 */
public enum Machine {
    EVAPORATION_POND("evaporation_pond", "evaporation", "pond_formed", 2, new String[][]{
            {"CCC", "CHC", "CCC"},
            {"CCC", "C~C", "CKC"}}),
    ELECTROLYZER("electrolyzer", "electrolysis", "electrolyzer_formed", 2, new String[][]{
            {"CCC", "CEC", "CCC"},
            {"CCC", "C~C", "CKC"},
            {"CCC", "CEC", "CGC"}}),
    ARC_FURNACE("arc_furnace", "arc_smelting", "formed", 2, new String[][]{
            {"CCC", "CCC", "CCC"},
            {"CCC", "CUC", "CKC"},
            {"CCC", "C-C", "CGC"},
            {"CEC", "ECE", "CCC"}}),
    CHLORINATION_TOWER("chlorination_tower", "chlorination", "tower_formed", 2, new String[][]{
            {"CCC", "CCC", "CCC"},
            {"CCC", "CHC", "CKC"},
            {"CCC", "C-C", "CGC"},
            {"SSS", "STS", "SSS"},
            {" S ", "STS", " S "},
            {" S ", "STS", " S "}}),
    REDUCTION_FURNACE("reduction_furnace", "silicon_reduction", "reduction_formed", 2, new String[][]{
            {"CCC", "CEC", "CCC"},
            {"SSS", "S-S", "SKS"},
            {"SSS", "S-S", "SGS"},
            {"SSS", "SSS", "SSS"}}),
    CRYSTAL_FURNACE("crystal_furnace", "crystal_growing", "crystal_formed", 1, new String[][]{
            {"CCC", "CCC", "CCC"},
            {"SHS", "HUH", "SKS"},
            {"SSS", "S-S", "SGS"},
            {"SSS", "S-S", "SSS"},
            {" S ", "S-S", " S "},
            {" S ", "SPS", " S "}}),
    WIRE_SAW("wire_saw", "wire_sawing", "saw_formed", 1, new String[][]{
            {"CCC", "CCC", "CCC"},
            {"CCC", "RDR", "CKC"},
            {"CCC", "C-C", "GGG"}}),
    CLEANER("cleaner", "cleaning", "cleaner_formed", 2, new String[][]{
            {"CCC", "CCC", "CCC"},
            {"CCC", "W~W", "CKC"},
            {"CCC", "C-C", "GGG"}}),
    POLISHER("polisher", "polishing", "polisher_formed", 2, new String[][]{
            {"CCC", "CCC", "CCC"},
            {"CCC", "CLC", "CKC"},
            {"CCC", "C-C", "GGG"}});

    private static final int TALLEST = Arrays.stream(values()).mapToInt(m -> m.height).max().orElseThrow();

    public enum Part { CASING, CONTROLLER, CRUCIBLE, GLASS, ELECTRODE, BELL_PANEL, HEATER, PULLER_HEAD, WIRE_ROLLER, DIAMOND_WIRE, TRAY, POLISHING_PAD, CLEANING_TANK, WATER, EMPTY }

    public enum Status { OK, MISSING, WRONG }

    /** x 由左到右、y 由下到上、z 由後到前，都是從正面看。 */
    public record Cell(int x, int y, int z, Part part) {
        public BlockPos at(BlockPos controller, Direction facing) {
            return controller.relative(facing.getOpposite(), 2 - z).relative(facing.getCounterClockWise(), x - 1).above(y - 1);
        }
    }

    public final String id;
    public final String recipeId;
    /** 第一次蓋好時給的進度。 */
    public final String advancement;
    /** 一次最多同時處理幾份。 */
    public final int parallel;
    public final int height;
    public final List<Cell> cells;

    Machine(String id, String recipeId, String advancement, int parallel, String[][] layers) {
        this.id = id;
        this.recipeId = recipeId;
        this.advancement = advancement;
        this.parallel = parallel;
        height = layers.length;
        List<Cell> parsed = new ArrayList<>();
        for (int y = 0; y < layers.length; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 3; x++) {
                    char symbol = layers[y][z].charAt(x);
                    if (symbol == ' ') {
                        continue;
                    }
                    parsed.add(new Cell(x, y, z, switch (symbol) {
                        case 'C' -> Part.CASING;
                        case 'K' -> Part.CONTROLLER;
                        case 'U' -> Part.CRUCIBLE;
                        case 'G' -> Part.GLASS;
                        case 'E' -> Part.ELECTRODE;
                        case 'S' -> Part.BELL_PANEL;
                        case 'H' -> Part.HEATER;
                        case 'P' -> Part.PULLER_HEAD;
                        case 'R' -> Part.WIRE_ROLLER;
                        case 'D' -> Part.DIAMOND_WIRE;
                        case 'T' -> Part.TRAY;
                        case 'L' -> Part.POLISHING_PAD;
                        case 'W' -> Part.CLEANING_TANK;
                        case '~' -> Part.WATER;
                        default -> Part.EMPTY;
                    }));
                }
            }
        }
        cells = List.copyOf(parsed);
    }

    public Block block(Part part) {
        return switch (part) {
            case CASING -> WaferTech.MACHINE_CASING.get();
            case CONTROLLER -> WaferTech.CONTROLLERS.get(this).get();
            case CRUCIBLE -> WaferTech.CRUCIBLE.get();
            case GLASS -> WaferTech.REINFORCED_GLASS.get();
            case ELECTRODE -> WaferTech.ELECTRODE.get();
            case BELL_PANEL -> WaferTech.BELL_PANEL.get();
            case HEATER -> WaferTech.HEATER.get();
            case PULLER_HEAD -> WaferTech.PULLER_HEAD.get();
            case WIRE_ROLLER -> WaferTech.WIRE_ROLLER.get();
            case DIAMOND_WIRE -> WaferTech.DIAMOND_WIRE.get();
            case TRAY -> WaferTech.DISTILLATION_TRAY.get();
            case POLISHING_PAD -> WaferTech.POLISHING_PAD.get();
            case CLEANING_TANK -> WaferTech.CLEANING_TANK.get();
            case WATER -> Blocks.WATER;
            case EMPTY -> Blocks.AIR;
        };
    }

    /** 手冊和清單上代表這個零件的物品；水用水桶表示。 */
    public ItemStack icon(Part part) {
        return part == Part.WATER ? new ItemStack(Items.WATER_BUCKET) : new ItemStack(block(part));
    }

    /** 外殼和罩板的位置也可以換成接口。 */
    private boolean accepts(Part part, BlockState state) {
        return switch (part) {
            case EMPTY -> state.isAir();
            case WATER -> state.is(Blocks.WATER) && state.getFluidState().isSource();
            case CASING, BELL_PANEL -> state.is(block(part)) || state.is(WaferTech.INPUT_PORT) || state.is(WaferTech.OUTPUT_PORT);
            default -> state.is(block(part));
        };
    }

    public Status check(Level level, BlockPos controller, Direction facing, Cell cell) {
        BlockState state = level.getBlockState(cell.at(controller, facing));
        if (accepts(cell.part(), state)) {
            return Status.OK;
        }
        return cell.part() != Part.EMPTY && state.canBeReplaced() ? Status.MISSING : Status.WRONG;
    }

    public boolean isComplete(Level level, BlockPos controller, Direction facing) {
        return cells.stream().allMatch(cell -> check(level, controller, facing, cell) == Status.OK);
    }

    boolean isLoaded(Level level, BlockPos controller, Direction facing) {
        return cells.stream().allMatch(cell -> level.isLoaded(cell.at(controller, facing)));
    }

    /** 各種零件的數量；layer 給負數代表整台。 */
    public Map<Part, Integer> count(int layer) {
        Map<Part, Integer> counts = new EnumMap<>(Part.class);
        cells.stream().filter(c -> c.part() != Part.EMPTY && (layer < 0 || c.y() == layer)).forEach(c -> counts.merge(c.part(), 1, Integer::sum));
        return counts;
    }

    /** 找出包含這個方塊、而且已成形的機器；沒有就回傳 null。 */
    public static MachineBlockEntity findFormed(Level level, BlockPos part) {
        for (BlockPos pos : BlockPos.betweenClosed(part.offset(-2, 2 - TALLEST, -2), part.offset(2, 1, 2))) {
            if (level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof MachineBlock
                    && level.getBlockEntity(pos) instanceof MachineBlockEntity entity && entity.isFormed()) {
                Direction facing = entity.getBlockState().getValue(MachineBlock.FACING);
                if (entity.machine.cells.stream().anyMatch(cell -> cell.at(entity.getBlockPos(), facing).equals(part))) {
                    return entity;
                }
            }
        }
        return null;
    }
}
