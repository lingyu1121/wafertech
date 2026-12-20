package wafertech.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import wafertech.WaferTech;

/**
 * 氣體管線的一段：自己存一點氣體，每 tick 往外送。
 * 先灌進貼著的機器輸入接口和儲罐，剩下的分給比自己少的管線，最後才送進 Mekanism。
 */
public class GasPipeBlockEntity extends BlockEntity implements GasHolder {
    public static final long CAPACITY = 4000;
    /** 每一面每 tick 最多送的量。 */
    private static final long FLOW = 1000;

    /** 送進 Mekanism 的管線或機器；有裝 Mekanism 時才會設定。 */
    public static GasTankBlockEntity.Output mekanismOutput;

    private ResourceLocation gas;
    private long amount;
    /** 上次告訴客戶端的樣子：氣體種類和大概的量（0 到 4），變了才同步。 */
    private ResourceLocation shownGas;
    private int shownLevel;

    public GasPipeBlockEntity(BlockPos pos, BlockState state) {
        super(WaferTech.GAS_PIPE_ENTITY.get(), pos, state);
    }

    @Override
    public ResourceLocation gas() {
        return gas;
    }

    @Override
    public long amount() {
        return amount;
    }

    @Override
    public long capacity() {
        return CAPACITY;
    }

    @Override
    public boolean acceptsFrom(Direction face) {
        return true;
    }

    @Override
    public long insert(ResourceLocation id, long offered, boolean simulate) {
        if (id == null || offered <= 0 || (gas != null && !gas.equals(id))) {
            return 0;
        }
        long taken = Math.min(offered, CAPACITY - amount);
        if (!simulate && taken > 0) {
            gas = id;
            amount += taken;
            setChanged();
        }
        return taken;
    }

    @Override
    public long extract(long wanted, boolean simulate) {
        long taken = Math.min(Math.max(wanted, 0), amount);
        if (!simulate && taken > 0) {
            amount -= taken;
            if (amount == 0) {
                gas = null;
            }
            setChanged();
        }
        return taken;
    }

    @Override
    public void set(ResourceLocation id, long value) {
        amount = id == null ? 0 : Math.clamp(value, 0, CAPACITY);
        gas = amount == 0 ? null : id;
        setChanged();
    }

    /** 畫面用：0 到 1。 */
    public float fill() {
        return amount / (float) CAPACITY;
    }

    private int level() {
        return amount == 0 ? 0 : 1 + (int) Math.min(3, amount * 4 / CAPACITY);
    }

    private void sync() {
        if (level != null && !level.isClientSide && (level() != shownLevel || !java.util.Objects.equals(gas, shownGas))) {
            shownLevel = level();
            shownGas = gas;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, GasPipeBlockEntity pipe) {
        pipe.sync();
        if (pipe.amount == 0) {
            return;
        }
        Gas known = Gas.of(pipe.gas);
        // 先餵機器和儲罐
        for (Direction side : Direction.values()) {
            if (pipe.amount == 0 || !state.getValue(GasPipeBlock.PROPERTY.get(side))) {
                continue;
            }
            BlockPos next = pos.relative(side);
            BlockState there = level.getBlockState(next);
            long offer = Math.min(FLOW, pipe.amount);
            if (there.is(WaferTech.INPUT_PORT) && there.getValue(PartBlock.FORMED)) {
                MachineBlockEntity machine = Machine.findFormed(level, next);
                if (known != null && machine != null && machine.gasCanister() == known.canister()) {
                    pipe.extract(machine.fillGas(offer, false), false);
                }
            } else if (level.getBlockEntity(next) instanceof GasTankBlockEntity tank && tank.acceptsFrom(side.getOpposite())) {
                pipe.extract(tank.insert(pipe.gas, offer, false), false);
            }
        }
        // 再分給比自己少的管線：各分到一樣多為止
        for (Direction side : Direction.values()) {
            if (pipe.amount == 0 || !state.getValue(GasPipeBlock.PROPERTY.get(side))) {
                continue;
            }
            if (level.getBlockEntity(pos.relative(side)) instanceof GasPipeBlockEntity other && other.amount < pipe.amount) {
                long share = Math.min(FLOW, (pipe.amount - other.amount + 1) / 2);
                if (share > 0) {
                    pipe.extract(other.insert(pipe.gas, share, false), false);
                }
            }
        }
        // 最後是 Mekanism 的管線或機器
        if (mekanismOutput != null && !level.isClientSide) {
            for (Direction side : Direction.values()) {
                if (pipe.amount == 0 || !state.getValue(GasPipeBlock.PROPERTY.get(side))) {
                    continue;
                }
                BlockPos next = pos.relative(side);
                BlockState there = level.getBlockState(next);
                if (there.is(WaferTech.GAS_PIPE) || there.is(WaferTech.GAS_TANK) || there.is(WaferTech.INPUT_PORT) || there.is(WaferTech.OUTPUT_PORT)) {
                    continue;
                }
                pipe.extract(mekanismOutput.push(level, next, side.getOpposite(), pipe.gas, Math.min(FLOW, pipe.amount)), false);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (gas != null && amount > 0) {
            tag.putString("Gas", gas.toString());
            tag.putLong("Amount", amount);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        amount = tag.getLong("Amount");
        gas = amount > 0 ? ResourceLocation.tryParse(tag.getString("Gas")) : null;
        if (gas == null) {
            amount = 0;
        }
    }
}
