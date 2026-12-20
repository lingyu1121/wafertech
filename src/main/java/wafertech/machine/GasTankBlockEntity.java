package wafertech.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import wafertech.WaferTech;

/** 氣體儲罐：存一種氣體。上面和四周灌得進來；會灌進貼著的機器輸入接口，並從底部往下送。 */
public class GasTankBlockEntity extends BlockEntity implements GasHolder {
    public static final long CAPACITY = 64000;
    /** 每次往下送的量。 */
    private static final long FLOW = 4000;
    private static final int PUSH_INTERVAL = 10;

    /** 儲罐裡的東西，打掉時跟著方塊走。 */
    public record Contents(ResourceLocation gas, long amount) {
        public static final Codec<Contents> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("gas").forGetter(Contents::gas),
                Codec.LONG.fieldOf("amount").forGetter(Contents::amount)
        ).apply(i, Contents::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Contents> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Contents::gas, ByteBufCodecs.VAR_LONG, Contents::amount, Contents::new);
    }

    /** 往下送進 Mekanism 的管線或機器；有裝 Mekanism 時才會設定。回傳送出的量。 */
    public interface Output {
        /** face 是對方被接觸的那一面。 */
        long push(Level level, BlockPos target, Direction face, ResourceLocation gas, long amount);
    }

    public static Output mekanismOutput;

    private ResourceLocation gas;
    private long amount;

    public GasTankBlockEntity(BlockPos pos, BlockState state) {
        super(WaferTech.GAS_TANK_ENTITY.get(), pos, state);
    }

    @Override
    public long capacity() {
        return CAPACITY;
    }

    @Override
    public boolean acceptsFrom(Direction face) {
        return face != Direction.DOWN;
    }

    @Override
    public ResourceLocation gas() {
        return gas;
    }

    @Override
    public long amount() {
        return amount;
    }

    public float fill() {
        return amount / (float) CAPACITY;
    }

    /** 灌進來，回傳收下的量。不同種的氣體不收。 */
    @Override
    public long insert(ResourceLocation id, long offered, boolean simulate) {
        if (id == null || offered <= 0 || (gas != null && !gas.equals(id))) {
            return 0;
        }
        long taken = Math.min(offered, CAPACITY - amount);
        if (!simulate && taken > 0) {
            gas = id;
            amount += taken;
            changed();
        }
        return taken;
    }

    /** 抽出去，回傳抽出的量。 */
    @Override
    public long extract(long wanted, boolean simulate) {
        long taken = Math.min(Math.max(wanted, 0), amount);
        if (!simulate && taken > 0) {
            amount -= taken;
            if (amount == 0) {
                gas = null;
            }
            changed();
        }
        return taken;
    }

    public void set(ResourceLocation id, long value) {
        amount = id == null ? 0 : Math.clamp(value, 0, CAPACITY);
        gas = amount == 0 ? null : id;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, GasTankBlockEntity tank) {
        if (level.isClientSide || tank.amount == 0 || Math.floorMod(level.getGameTime() + pos.hashCode(), PUSH_INTERVAL) != 0) {
            return;
        }
        // 貼著的還原爐、精餾塔輸入接口：哪一面都可以
        Gas known = Gas.of(tank.gas);
        for (Direction side : Direction.values()) {
            BlockPos next = pos.relative(side);
            BlockState there = level.getBlockState(next);
            if (known != null && there.is(WaferTech.INPUT_PORT) && there.getValue(PartBlock.FORMED)) {
                MachineBlockEntity machine = Machine.findFormed(level, next);
                if (machine != null && machine.gasCanister() == known.canister()) {
                    tank.extract(machine.fillGas(Math.min(FLOW, tank.amount), false), false);
                }
            }
        }
        if (tank.amount == 0) {
            return;
        }
        // 底部往下：另一個儲罐，或 Mekanism 的管線和機器
        BlockPos below = pos.below();
        long offer = Math.min(FLOW, tank.amount);
        long moved = 0;
        if (level.getBlockEntity(below) instanceof GasHolder lower) {
            moved = lower.acceptsFrom(Direction.UP) ? lower.insert(tank.gas, offer, false) : 0;
        } else if (mekanismOutput != null && !level.getBlockState(below).is(WaferTech.INPUT_PORT)) {
            moved = mekanismOutput.push(level, below, Direction.UP, tank.gas, offer);
        }
        if (moved > 0) {
            tank.extract(moved, false);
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
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        amount = tag.getLong("Amount");
        gas = amount > 0 ? ResourceLocation.tryParse(tag.getString("Gas")) : null;
        if (gas == null) {
            amount = 0;
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (gas != null && amount > 0) {
            components.set(WaferTech.TANK_CONTENTS.get(), new Contents(gas, amount));
        }
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput input) {
        super.applyImplicitComponents(input);
        Contents contents = input.get(WaferTech.TANK_CONTENTS.get());
        if (contents != null) {
            gas = contents.gas();
            amount = Math.clamp(contents.amount(), 0, CAPACITY);
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Gas");
        tag.remove("Amount");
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
