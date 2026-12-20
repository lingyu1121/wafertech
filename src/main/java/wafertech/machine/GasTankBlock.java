package wafertech.machine;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import wafertech.WaferTech;

/** 氣體儲罐：拿鋼瓶右鍵倒進去，拿空鋼瓶右鍵灌出來；疊起來會往下流。 */
public class GasTankBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public GasTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GasTankBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != WaferTech.GAS_TANK_ENTITY.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<GasTankBlockEntity>) GasTankBlockEntity::tick;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof GasTankBlockEntity tank)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        Gas full = Gas.of(stack.getItem());
        if (full != null) {
            // 一瓶倒進去，還你一個空瓶
            if (tank.insert(full.id, MachineBlockEntity.GAS_PER_CANISTER, true) < MachineBlockEntity.GAS_PER_CANISTER) {
                return refuse(level, player, tank);
            }
            if (!level.isClientSide) {
                tank.insert(full.id, MachineBlockEntity.GAS_PER_CANISTER, false);
                swap(stack, player, hand, WaferTech.EMPTY_CANISTER.get());
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.4F);
                status(player, tank);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(WaferTech.EMPTY_CANISTER)) {
            Gas stored = Gas.of(tank.gas());
            if (stored == null || tank.amount() < MachineBlockEntity.GAS_PER_CANISTER) {
                return refuse(level, player, tank);
            }
            if (!level.isClientSide) {
                tank.extract(MachineBlockEntity.GAS_PER_CANISTER, false);
                swap(stack, player, hand, stored.canister());
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.4F);
                status(player, tank);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** 空手右鍵看存量。 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof GasTankBlockEntity tank) {
            status(player, tank);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static ItemInteractionResult refuse(Level level, Player player, GasTankBlockEntity tank) {
        if (!level.isClientSide) {
            status(player, tank);
        }
        return ItemInteractionResult.CONSUME;
    }

    private static void swap(ItemStack stack, Player player, InteractionHand hand, Item result) {
        if (player.getAbilities().instabuild) {
            if (!player.getInventory().contains(new ItemStack(result))) {
                player.getInventory().add(new ItemStack(result));
            }
            return;
        }
        stack.shrink(1);
        if (stack.isEmpty()) {
            player.setItemInHand(hand, new ItemStack(result));
        } else {
            player.getInventory().placeItemBackInInventory(new ItemStack(result));
        }
    }

    private static void status(Player player, GasTankBlockEntity tank) {
        player.displayClientMessage(describe(tank.gas(), tank.amount(), GasTankBlockEntity.CAPACITY), true);
    }

    static Component describe(net.minecraft.resources.ResourceLocation gas, long amount, long capacity) {
        if (gas == null || amount <= 0) {
            return Component.translatable("block.wafertech.gas_tank.empty", capacity);
        }
        return Component.translatable("block.wafertech.gas_tank.amount", Gas.name(gas), amount, capacity);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GasTankBlockEntity.Contents contents = stack.get(WaferTech.TANK_CONTENTS.get());
        tooltip.add(describe(contents == null ? null : contents.gas(), contents == null ? 0 : contents.amount(), GasTankBlockEntity.CAPACITY).copy().withStyle(ChatFormatting.GRAY));
    }
}
