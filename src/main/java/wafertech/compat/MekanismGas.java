package wafertech.compat;

import mekanism.api.Action;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import wafertech.WaferTech;
import wafertech.machine.Gas;
import wafertech.machine.GasHolder;
import wafertech.machine.GasPipeBlock;
import wafertech.machine.GasPipeBlockEntity;
import wafertech.machine.GasTankBlockEntity;
import wafertech.machine.Machine;
import wafertech.machine.MachineBlockEntity;
import wafertech.machine.PartBlock;

/**
 * 有裝 Mekanism 時才會載入：讓接口接得上加壓管。
 * 還原爐、精餾塔的輸入接口收氫氣、氯化氫；電解槽的輸出接口把灌好的鋼瓶倒成氣體送出去，空瓶留在機器裡再用。
 * 1 瓶鋼瓶 = 1000 mB。
 */
public final class MekanismGas {
    /** 和 Mekanism 自己建立的是同一個（同名同型別就會拿到同一個）。 */
    private static final BlockCapability<IChemicalHandler, Direction> CHEMICAL =
            BlockCapability.createSided(ResourceLocation.fromNamespaceAndPath("mekanism", "chemical_handler"), IChemicalHandler.class);

    private MekanismGas() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlock(CHEMICAL, (level, pos, state, entity, side) -> {
            MachineBlockEntity machine = state.getValue(PartBlock.FORMED) ? Machine.findFormed(level, pos) : null;
            if (machine == null) {
                return null;
            }
            if (state.is(WaferTech.INPUT_PORT)) {
                Chemical chemical = chemical(machine.gasCanister());
                return chemical == null ? null : new Tank(machine, chemical);
            }
            // 電解槽的輸出接口要讓加壓管連得上，氣體則由機器主動推過去
            return machine.machine == Machine.ELECTROLYZER ? Outlet.INSTANCE : null;
        }, WaferTech.INPUT_PORT.get(), WaferTech.OUTPUT_PORT.get());
        MachineBlockEntity.gasOutput = MekanismGas::push;
        // 氣體儲罐：底部只出不進，其他面都能灌；什麼 Mekanism 氣體都能存
        event.registerBlockEntity(CHEMICAL, WaferTech.GAS_TANK_ENTITY.get(), (tank, side) -> new TankHandler(tank, side));
        GasTankBlockEntity.mekanismOutput = MekanismGas::pushTank;
        // 自己的管線：Mekanism 的管線接得上，也會往 Mekanism 送
        event.registerBlockEntity(CHEMICAL, WaferTech.GAS_PIPE_ENTITY.get(), (pipe, side) -> new TankHandler(pipe, side));
        GasPipeBlockEntity.mekanismOutput = MekanismGas::pushTank;
        GasPipeBlock.external = (level, pos) -> {
            if (level.getCapability(CHEMICAL, pos, null) != null) {
                return true;
            }
            for (Direction side : Direction.values()) {
                if (level.getCapability(CHEMICAL, pos, side) != null) {
                    return true;
                }
            }
            return false;
        };
        Gas.otherColor = id -> {
            Chemical chemical = byId(id);
            return chemical == null ? 0x9AA4AA : chemical.getTint();
        };
    }

    static Chemical byId(ResourceLocation id) {
        Chemical chemical = id == null ? null : MekanismAPI.CHEMICAL_REGISTRY.get(id);
        return chemical == null || chemical.isEmptyType() ? null : chemical;
    }

    static ResourceLocation idOf(ChemicalStack stack) {
        return stack.isEmpty() ? null : MekanismAPI.CHEMICAL_REGISTRY.getKey(stack.getChemical());
    }

    /** 儲罐往下送：回傳對方收下的量。 */
    private static long pushTank(Level level, BlockPos target, Direction face, ResourceLocation id, long amount) {
        Chemical chemical = byId(id);
        IChemicalHandler handler = chemical == null ? null : level.getCapability(CHEMICAL, target, face);
        if (handler == null) {
            return 0;
        }
        ChemicalStack left = handler.insertChemical(new ChemicalStack(chemical.getAsHolder(), amount), Action.EXECUTE);
        return amount - left.getAmount();
    }

    /** 鋼瓶對應的 Mekanism 氣體；沒有對應就回傳 null。 */
    static Chemical chemical(Item canister) {
        String name = canister == WaferTech.HYDROGEN_CANISTER.get() ? "hydrogen"
                : canister == WaferTech.HYDROGEN_CHLORIDE.get() ? "hydrogen_chloride" : null;
        if (name == null) {
            return null;
        }
        Chemical chemical = MekanismAPI.CHEMICAL_REGISTRY.get(ResourceLocation.fromNamespaceAndPath("mekanism", name));
        return chemical == null || chemical.isEmptyType() ? null : chemical;
    }

    /** 把一瓶的量整瓶送進旁邊的管線或儲槽；送不完整瓶就不送。 */
    private static boolean push(Level level, BlockPos target, Direction side, Item canister) {
        Chemical chemical = chemical(canister);
        IChemicalHandler handler = chemical == null ? null : level.getCapability(CHEMICAL, target, side);
        if (handler == null) {
            return false;
        }
        ChemicalStack gas = new ChemicalStack(chemical.getAsHolder(), MachineBlockEntity.GAS_PER_CANISTER);
        if (!handler.insertChemical(gas, Action.SIMULATE).isEmpty()) {
            return false;
        }
        handler.insertChemical(gas, Action.EXECUTE);
        return true;
    }

    /** 輸入接口：一個只能灌、不能抽的儲槽，存在控制器裡。 */
    private record Tank(MachineBlockEntity machine, Chemical chemical) implements IChemicalHandler {
        @Override
        public int getChemicalTanks() {
            return 1;
        }

        @Override
        public ChemicalStack getChemicalInTank(int tank) {
            return machine.gas() <= 0 ? ChemicalStack.EMPTY : new ChemicalStack(chemical.getAsHolder(), machine.gas());
        }

        @Override
        public void setChemicalInTank(int tank, ChemicalStack stack) {
            if (stack.isEmpty() || stack.is(chemical)) {
                machine.setGas(stack.isEmpty() ? 0 : stack.getAmount());
            }
        }

        @Override
        public long getChemicalTankCapacity(int tank) {
            return MachineBlockEntity.GAS_CAPACITY;
        }

        @Override
        public boolean isValid(int tank, ChemicalStack stack) {
            return tank == 0 && stack.is(chemical);
        }

        @Override
        public ChemicalStack insertChemical(int tank, ChemicalStack stack, Action action) {
            if (tank != 0 || stack.isEmpty() || !stack.is(chemical)) {
                return stack;
            }
            long taken = machine.fillGas(stack.getAmount(), action.simulate());
            return taken == stack.getAmount() ? ChemicalStack.EMPTY : stack.copyWithAmount(stack.getAmount() - taken);
        }

        @Override
        public ChemicalStack extractChemical(int tank, long amount, Action action) {
            return ChemicalStack.EMPTY;
        }
    }

    /** 氣體儲罐對 Mekanism 的樣子。 */
    private record TankHandler(GasHolder tank, Direction side) implements IChemicalHandler {
        @Override
        public int getChemicalTanks() {
            return 1;
        }

        @Override
        public ChemicalStack getChemicalInTank(int index) {
            Chemical chemical = byId(tank.gas());
            return chemical == null || tank.amount() <= 0 ? ChemicalStack.EMPTY : new ChemicalStack(chemical.getAsHolder(), tank.amount());
        }

        @Override
        public void setChemicalInTank(int index, ChemicalStack stack) {
            tank.set(idOf(stack), stack.isEmpty() ? 0 : stack.getAmount());
        }

        @Override
        public long getChemicalTankCapacity(int index) {
            return tank.capacity();
        }

        @Override
        public boolean isValid(int index, ChemicalStack stack) {
            ResourceLocation id = idOf(stack);
            return index == 0 && id != null && (tank.gas() == null || tank.gas().equals(id));
        }

        @Override
        public ChemicalStack insertChemical(int index, ChemicalStack stack, Action action) {
            if (index != 0 || stack.isEmpty() || (side != null && !tank.acceptsFrom(side))) {
                return stack;
            }
            long taken = tank.insert(idOf(stack), stack.getAmount(), action.simulate());
            return taken == stack.getAmount() ? ChemicalStack.EMPTY : stack.copyWithAmount(stack.getAmount() - taken);
        }

        @Override
        public ChemicalStack extractChemical(int index, long amount, Action action) {
            Chemical chemical = byId(tank.gas());
            if (index != 0 || chemical == null) {
                return ChemicalStack.EMPTY;
            }
            long taken = tank.extract(amount, action.simulate());
            return taken <= 0 ? ChemicalStack.EMPTY : new ChemicalStack(chemical.getAsHolder(), taken);
        }
    }

    /** 電解槽輸出接口：空的、什麼都不收，只是讓管線接得上。 */
    private enum Outlet implements IChemicalHandler {
        INSTANCE;

        @Override
        public int getChemicalTanks() {
            return 1;
        }

        @Override
        public ChemicalStack getChemicalInTank(int tank) {
            return ChemicalStack.EMPTY;
        }

        @Override
        public void setChemicalInTank(int tank, ChemicalStack stack) {
        }

        @Override
        public long getChemicalTankCapacity(int tank) {
            return 0;
        }

        @Override
        public boolean isValid(int tank, ChemicalStack stack) {
            return false;
        }

        @Override
        public ChemicalStack insertChemical(int tank, ChemicalStack stack, Action action) {
            return stack;
        }

        @Override
        public ChemicalStack extractChemical(int tank, long amount, Action action) {
            return ChemicalStack.EMPTY;
        }
    }
}
