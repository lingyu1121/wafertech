package wafertech.machine;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import wafertech.WaferTech;

/** 多方塊機器的控制器。 */
public class MachineBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty FORMED = PartBlock.FORMED;

    public final Machine machine;

    public MachineBlock(Properties properties, Machine machine) {
        super(properties);
        this.machine = machine;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(FORMED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(properties -> new MachineBlock(properties, machine));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, FORMED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        // 方塊快取（判斷實心、水能不能沖掉）不是真的世界，一律當整格
        if (!state.getValue(FORMED) || !(level instanceof Level)) {
            return super.getShape(state, level, pos, context);
        }
        for (Machine.Cell cell : machine.cells) {
            if (cell.part() == Machine.Part.CONTROLLER) {
                return Footprint.shape(machine, cell, state.getValue(FACING));
            }
        }
        return super.getShape(state, level, pos, context);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(FORMED) ? Shapes.empty() : super.getOcclusionShape(state, level, pos);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(FORMED) || super.propagatesSkylightDown(state, level, pos);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(FORMED) ? 1F : super.getShadeBrightness(state, level, pos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, WaferTech.MACHINE_ENTITY.get(), MachineBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof MachineBlockEntity furnace) {
            if (state.getValue(FORMED)) {
                serverPlayer.openMenu(furnace, pos);
            } else {
                serverPlayer.displayClientMessage(describeProblems(level, pos, state.getValue(FACING)), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private Component describeProblems(Level level, BlockPos pos, Direction facing) {
        Map<Machine.Part, Integer> missing = new EnumMap<>(Machine.Part.class);
        int wrong = 0;
        for (Machine.Cell cell : machine.cells) {
            switch (machine.check(level, pos, facing, cell)) {
                case MISSING -> missing.merge(cell.part(), 1, Integer::sum);
                case WRONG -> wrong++;
                default -> { }
            }
        }
        MutableComponent text = Component.empty().withStyle(ChatFormatting.YELLOW);
        if (wrong > 0) {
            text.append(Component.translatable("message.wafertech.wrong", wrong).withStyle(ChatFormatting.RED)).append("  ");
        }
        if (!missing.isEmpty()) {
            text.append(Component.translatable("message.wafertech.missing"));
            missing.forEach((part, count) -> text.append(" ").append(machine.block(part).getName()).append("×" + count));
        }
        return text;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof MachineBlockEntity furnace) {
            if (!level.isClientSide && state.getValue(FORMED)) {
                furnace.setFormed(false);
            }
            furnace.dropContents(level, pos);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        if (machine != Machine.ARC_FURNACE) {
            return;
        }
        BlockPos center = pos.relative(state.getValue(FACING).getOpposite());
        for (int i = 0; i < 3; i++) {
            // 從爐頂罩上電極穿出的地方冒出來
            double x = center.getX() + 0.5 + (random.nextDouble() - 0.5) * 1.0;
            double z = center.getZ() + 0.5 + (random.nextDouble() - 0.5) * 1.0;
            level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SMOKE, x, center.getY() + 2.1, z, 0, 0.05, 0);
        }
    }
}
