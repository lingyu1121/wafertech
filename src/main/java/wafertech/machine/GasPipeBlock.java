package wafertech.machine;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import wafertech.WaferTech;

/** 不鏽鋼氣體管線：自動接上旁邊的管線、儲罐、機器接口和 Mekanism 的東西。 */
public class GasPipeBlock extends Block implements EntityBlock {
    public static final Map<Direction, BooleanProperty> PROPERTY = new EnumMap<>(Map.of(
            Direction.NORTH, BlockStateProperties.NORTH, Direction.EAST, BlockStateProperties.EAST,
            Direction.SOUTH, BlockStateProperties.SOUTH, Direction.WEST, BlockStateProperties.WEST,
            Direction.UP, BlockStateProperties.UP, Direction.DOWN, BlockStateProperties.DOWN));
    private static final VoxelShape CORE = Block.box(6, 6, 6, 10, 10, 10);
    private static final Map<Direction, VoxelShape> ARM = new EnumMap<>(Direction.class);
    /** 其他模組的氣體方塊也接；有裝 Mekanism 時才會設定。 */
    public static BiPredicate<Level, BlockPos> external;

    static {
        ARM.put(Direction.NORTH, Block.box(6, 6, 0, 10, 10, 6));
        ARM.put(Direction.SOUTH, Block.box(6, 6, 10, 10, 10, 16));
        ARM.put(Direction.WEST, Block.box(0, 6, 6, 6, 10, 10));
        ARM.put(Direction.EAST, Block.box(10, 6, 6, 16, 10, 10));
        ARM.put(Direction.DOWN, Block.box(6, 0, 6, 10, 6, 10));
        ARM.put(Direction.UP, Block.box(6, 10, 6, 10, 16, 10));
    }

    public GasPipeBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any();
        for (BooleanProperty property : PROPERTY.values()) {
            state = state.setValue(property, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        PROPERTY.values().forEach(builder::add);
    }

    /** 這一面接不接得上。 */
    public static boolean connects(LevelAccessor level, BlockPos pos, Direction side) {
        BlockPos next = pos.relative(side);
        BlockState there = level.getBlockState(next);
        if (there.is(WaferTech.GAS_PIPE) || there.is(WaferTech.GAS_TANK) || there.is(WaferTech.INPUT_PORT) || there.is(WaferTech.OUTPUT_PORT)) {
            return true;
        }
        return external != null && level instanceof Level real && !there.isAir() && external.test(real, next);
    }

    private BlockState connected(LevelAccessor level, BlockPos pos, BlockState state) {
        for (Map.Entry<Direction, BooleanProperty> entry : PROPERTY.entrySet()) {
            state = state.setValue(entry.getValue(), connects(level, pos, entry.getKey()));
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connected(context.getLevel(), context.getClickedPos(), defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.setValue(PROPERTY.get(side), connects(level, pos, side));
    }

    /** Mekanism 的東西換方塊狀態時不一定會通知，旁邊有變動就整個重看一次。 */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        BlockState updated = connected(level, pos, state);
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = CORE;
        for (Map.Entry<Direction, BooleanProperty> entry : PROPERTY.entrySet()) {
            if (state.getValue(entry.getValue())) {
                shape = Shapes.or(shape, ARM.get(entry.getKey()));
            }
        }
        return shape;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GasPipeBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != WaferTech.GAS_PIPE_ENTITY.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<GasPipeBlockEntity>) GasPipeBlockEntity::tick;
    }

    /** 空手右鍵看管線裡的氣體。 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof GasPipeBlockEntity pipe) {
            player.displayClientMessage(GasTankBlock.describe(pipe.gas(), pipe.amount(), GasPipeBlockEntity.CAPACITY), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
