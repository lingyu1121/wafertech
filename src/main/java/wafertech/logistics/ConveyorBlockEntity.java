package wafertech.logistics;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import wafertech.WaferTech;

/**
 * 輸送帶上的東西。每個位置從 0（後端）走到 1（前端），一次一個；side 是從側面進來時離中線的距離。
 * 伺服器和畫面兩邊用同樣的規則移動，只有放上、拿走時才同步。
 */
public class ConveyorBlockEntity extends BlockEntity {
    /** 每 tick 走 1/16 格，和輸送帶材質的動畫一樣快。 */
    public static final float STEP = 1 / 16F;
    private static final float GAP = 0.45F;
    private static final int MAX = 4;
    private static final int PULL_INTERVAL = 8;

    public static final class Carried {
        public ItemStack stack;
        public float pos;
        public float prev;
        public float side;
        public float prevSide;

        Carried(ItemStack stack, float pos, float side) {
            this.stack = stack;
            this.pos = pos;
            this.prev = pos;
            this.side = side;
            this.prevSide = side;
        }
    }

    /** 由前到後排好。 */
    public final List<Carried> items = new ArrayList<>();

    public ConveyorBlockEntity(BlockPos pos, BlockState state) {
        super(WaferTech.CONVEYOR_ENTITY.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(ConveyorBlock.FACING);
    }

    /** 前面接的是輸送帶就走到底，否則停在邊緣，不會插進機器裡。 */
    private float end() {
        return level != null && level.getBlockState(worldPosition.relative(facing())).getBlock() instanceof ConveyorBlock ? 1 : 0.8F;
    }

    private boolean room(float at) {
        if (items.size() >= MAX) {
            return false;
        }
        for (Carried carried : items) {
            if (Math.abs(carried.pos - at) < GAP) {
                return false;
            }
        }
        return true;
    }

    boolean add(ItemStack one, float at, float side) {
        if (one.isEmpty() || !room(at)) {
            return false;
        }
        int i = 0;
        while (i < items.size() && items.get(i).pos > at) {
            i++;
        }
        items.add(i, new Carried(one, at, side));
        changed();
        return true;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ConveyorBlockEntity belt) {
        belt.move();
        if (!level.isClientSide) {
            belt.deliver();
            if (Math.floorMod(level.getGameTime() + pos.hashCode(), PULL_INTERVAL) == 0) {
                belt.pull();
            }
        }
    }

    private void move() {
        float limit = end();
        for (Carried carried : items) {
            carried.prev = carried.pos;
            carried.prevSide = carried.side;
            if (carried.side != 0) {
                carried.side = carried.side > 0 ? Math.max(0, carried.side - STEP) : Math.min(0, carried.side + STEP);
            } else {
                carried.pos = Math.max(carried.pos, Math.min(limit, carried.pos + STEP));
            }
            limit = carried.pos - GAP;
        }
    }

    private void deliver() {
        if (items.isEmpty()) {
            return;
        }
        Carried first = items.get(0);
        if (first.side != 0 || first.pos < end() - 1e-4F) {
            return;
        }
        Direction facing = facing();
        IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, worldPosition.relative(facing), facing.getOpposite());
        if (target == null) {
            return;
        }
        ItemStack left = ItemHandlerHelper.insertItemStacked(target, first.stack.copy(), false);
        if (left.getCount() == first.stack.getCount()) {
            return;
        }
        if (left.isEmpty()) {
            items.remove(0);
        } else {
            first.stack = left;
        }
        changed();
    }

    /** 從後面的箱子（或機器的輸出接口）一次拿一個。 */
    private void pull() {
        if (!room(0)) {
            return;
        }
        Direction facing = facing();
        BlockPos back = worldPosition.relative(facing.getOpposite());
        if (level.getBlockEntity(back) instanceof ConveyorBlockEntity) {
            return;
        }
        IItemHandler source = level.getCapability(Capabilities.ItemHandler.BLOCK, back, facing);
        if (source == null) {
            return;
        }
        for (int slot = 0; slot < source.getSlots(); slot++) {
            if (!source.extractItem(slot, 1, true).isEmpty()) {
                add(source.extractItem(slot, 1, false), 0, 0);
                return;
            }
        }
    }

    void catchItem(ItemEntity entity) {
        ItemStack stack = entity.getItem();
        if (add(stack.copyWithCount(1), 0.5F, 0)) {
            stack.shrink(1);
            if (stack.isEmpty()) {
                entity.discard();
            } else {
                entity.setItem(stack);
            }
        }
    }

    ItemStack takeFront() {
        if (items.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = items.remove(0).stack;
        changed();
        return stack;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** 從後面進來放在 0，從側面或上面進來放在中間；前面不收。 */
    public IItemHandler handler(Direction side) {
        Direction facing = facing();
        if (side == facing) {
            return null;
        }
        if (side == facing.getOpposite()) {
            return new Entry(0, 0);
        }
        if (side == null || side.getAxis() == Direction.Axis.Y) {
            return new Entry(0.5F, 0);
        }
        return new Entry(0.5F, side == facing.getClockWise() ? 0.5F : -0.5F);
    }

    private class Entry implements IItemHandler {
        private final float at;
        private final float side;

        Entry(float at, float side) {
            this.at = at;
            this.side = side;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.isEmpty() ? ItemStack.EMPTY : items.get(0).stack;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !room(at)) {
                return stack;
            }
            if (!simulate) {
                add(stack.copyWithCount(1), at, side);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (items.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            Carried first = items.get(0);
            ItemStack out = first.stack.copyWithCount(Math.min(amount, first.stack.getCount()));
            if (!simulate) {
                first.stack.shrink(out.getCount());
                if (first.stack.isEmpty()) {
                    items.remove(0);
                }
                changed();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return true;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (Carried carried : items) {
            CompoundTag entry = new CompoundTag();
            entry.put("Item", carried.stack.save(registries));
            entry.putFloat("Pos", carried.pos);
            entry.putFloat("Prev", carried.prev);
            entry.putFloat("Side", carried.side);
            entry.putFloat("PrevSide", carried.prevSide);
            list.add(entry);
        }
        tag.put("Items", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            if (!stack.isEmpty()) {
                Carried carried = new Carried(stack, entry.getFloat("Pos"), entry.getFloat("Side"));
                carried.prev = entry.getFloat("Prev");
                carried.prevSide = entry.getFloat("PrevSide");
                items.add(carried);
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}