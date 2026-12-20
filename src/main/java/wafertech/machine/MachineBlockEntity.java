package wafertech.machine;

import java.util.Comparator;
import java.util.Optional;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import wafertech.WaferTech;

public class MachineBlockEntity extends BlockEntity implements MenuProvider {
    public static final int MATERIAL = 0;
    public static final int REDUCTANT = 1;
    public static final int OUTPUT = 2;
    private static final int CHECK_INTERVAL = 10;
    private static final int PUSH_INTERVAL = 8;
    /** 管線送進來的氣體：1 瓶鋼瓶 = 1000 mB。 */
    public static final long GAS_PER_CANISTER = 1000;
    public static final long GAS_CAPACITY = 16000;

    /** 把一瓶氣體倒進旁邊的管線；有裝 Mekanism 時才會設定。 */
    public interface GasOutput {
        boolean push(Level level, BlockPos target, Direction side, Item canister);
    }

    public static GasOutput gasOutput;

    public final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != OUTPUT && isUsedInSlot(slot, stack);
        }
    };

    public final IItemHandler input = new PortHandler(true);
    public final IItemHandler output = new PortHandler(false);

    /** 輸入接口只能放入，輸出接口只能取出成品。 */
    private class PortHandler implements IItemHandler {
        private final boolean inserts;

        PortHandler(boolean inserts) {
            this.inserts = inserts;
        }

        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inserts ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return !inserts && slot == OUTPUT ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inserts && items.isItemValid(slot, stack);
        }
    }

    public final Machine machine;
    private int progress;
    private int maxProgress = 200;
    private long gas;
    private float door;
    private float doorTime;

    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? progress : index == 1 ? maxProgress : (int) gas;
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                progress = value;
            } else if (index == 1) {
                maxProgress = value;
            } else {
                gas = value;
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        super(WaferTech.MACHINE_ENTITY.get(), pos, state);
        machine = ((MachineBlock) state.getBlock()).machine;
    }

    /** 只在畫面上用：拉門慢慢滑開或關上。回傳 0（關）到 1（開）。 */
    public float slideDoor(float time, boolean opening) {
        float passed = Math.clamp(time - doorTime, 0, 5);
        doorTime = time;
        door = Math.clamp(door + (opening ? passed : -passed) / 24, 0, 1);
        return door * door * (3 - 2 * door);
    }

    /** 這台機器第二格用的氣體鋼瓶，也就是管線可以直接送進來的氣體；不收氣體就回傳 null。 */
    public Item gasCanister() {
        return switch (machine) {
            case REDUCTION_FURNACE -> WaferTech.HYDROGEN_CANISTER.get();
            case CHLORINATION_TOWER, CLEANER -> WaferTech.HYDROGEN_CHLORIDE.get();
            default -> null;
        };
    }

    public long gas() {
        return gas;
    }

    public void setGas(long amount) {
        gas = Math.clamp(amount, 0, GAS_CAPACITY);
        setChanged();
    }

    /** 灌氣體進來，回傳實際收下的量。 */
    public long fillGas(long amount, boolean simulate) {
        long taken = gasCanister() == null ? 0 : Math.max(0, Math.min(amount, GAS_CAPACITY - gas));
        if (!simulate && taken > 0) {
            gas += taken;
            setChanged();
        }
        return taken;
    }

    public boolean isFormed() {
        return getBlockState().getValue(PartBlock.FORMED);
    }

    private boolean isUsedInSlot(int slot, ItemStack stack) {
        return level == null || level.getRecipeManager().getAllRecipesFor(WaferTech.RECIPE_TYPE.get(machine).get()).stream().map(RecipeHolder::value)
                .anyMatch(r -> slot == MATERIAL ? r.material().map(i -> i.ingredient().test(stack)).orElse(false) : r.reductant().map(i -> i.ingredient().test(stack)).orElse(false));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineBlockEntity entity) {
        boolean formed = state.getValue(PartBlock.FORMED);
        if (Math.floorMod(level.getGameTime() + pos.hashCode(), CHECK_INTERVAL) == 0) {
            Direction facing = state.getValue(MachineBlock.FACING);
            if (entity.machine.isLoaded(level, pos, facing) && entity.machine.isComplete(level, pos, facing) != formed) {
                entity.setFormed(!formed);
                return;
            }
        }
        boolean working = formed && entity.work(level);
        if (formed && Math.floorMod(level.getGameTime() + pos.hashCode(), PUSH_INTERVAL) == 0) {
            entity.pushOutput(level, pos, state.getValue(MachineBlock.FACING));
        }
        if (state.getValue(MachineBlock.LIT) != working) {
            level.setBlockAndUpdate(pos, state.setValue(MachineBlock.LIT, working));
        }
    }

    /** 輸出接口主動把成品送進旁邊的容器：箱子、漏斗、輸送帶，或下一台機器的輸入接口。 */
    private void pushOutput(Level level, BlockPos controller, Direction facing) {
        for (Machine.Cell cell : machine.cells) {
            if (items.getStackInSlot(OUTPUT).isEmpty()) {
                return;
            }
            BlockPos port = cell.at(controller, facing);
            if (!level.getBlockState(port).is(WaferTech.OUTPUT_PORT)) {
                continue;
            }
            for (Direction side : Direction.values()) {
                BlockPos target = port.relative(side);
                IItemHandler handler = level.isLoaded(target) ? level.getCapability(Capabilities.ItemHandler.BLOCK, target, side.getOpposite()) : null;
                if (handler == null) {
                    pushGas(level, target, side.getOpposite());
                    continue;
                }
                if (handler == input || handler == output) {
                    continue;
                }
                ItemStack stored = items.getStackInSlot(OUTPUT);
                ItemStack left = ItemHandlerHelper.insertItemStacked(handler, stored.copy(), false);
                if (left.getCount() != stored.getCount()) {
                    items.setStackInSlot(OUTPUT, left);
                }
            }
        }
    }

    /** 電解槽灌好的鋼瓶倒進管線，空瓶放回第二格繼續用。 */
    private void pushGas(Level level, BlockPos target, Direction side) {
        ItemStack stored = items.getStackInSlot(OUTPUT);
        ItemStack empty = new ItemStack(WaferTech.EMPTY_CANISTER.get());
        Gas gas = Gas.of(stored.getItem());
        if (machine != Machine.ELECTROLYZER || gas == null || !items.insertItem(REDUCTANT, empty, true).isEmpty()) {
            return;
        }
        boolean pushed;
        if (level.getBlockEntity(target) instanceof GasHolder tank) {
            // 自己的儲罐或管線：整瓶收得下才倒
            pushed = tank.acceptsFrom(side) && tank.insert(gas.id, GAS_PER_CANISTER, true) == GAS_PER_CANISTER
                    && tank.insert(gas.id, GAS_PER_CANISTER, false) == GAS_PER_CANISTER;
        } else {
            pushed = gasOutput != null && gasOutput.push(level, target, side, stored.getItem());
        }
        if (pushed) {
            items.extractItem(OUTPUT, 1, false);
            items.insertItem(REDUCTANT, empty, false);
        }
    }

    /** 切換整台機器的成形狀態。解除時物品和進度都保留在控制器裡。 */
    void setFormed(boolean formed) {
        Direction facing = getBlockState().getValue(MachineBlock.FACING);
        for (Machine.Cell cell : machine.cells) {
            BlockPos pos = cell.at(worldPosition, facing);
            BlockState state = level.getBlockState(pos);
            if (!state.hasProperty(PartBlock.FORMED) || (cell.part() == Machine.Part.CONTROLLER && !state.is(machine.block(cell.part())))) {
                continue;
            }
            state = state.setValue(PartBlock.FORMED, formed);
            if (!formed && state.hasProperty(MachineBlock.LIT)) {
                state = state.setValue(MachineBlock.LIT, false);
            }
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
            level.invalidateCapabilities(pos);
        }
        if (formed && level instanceof ServerLevel server) {
            BlockPos center = worldPosition.relative(facing.getOpposite());
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, 60, 1.2, 1.4, 1.2, 0.15);
            server.playSound(null, center, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8F, 1.3F);
            server.getEntitiesOfClass(ServerPlayer.class, new AABB(center).inflate(12)).forEach(player -> {
                AdvancementHolder advancement = server.getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath(WaferTech.ID, machine.advancement));
                if (advancement != null) {
                    player.getAdvancements().award(advancement, "done");
                }
            });
        }
    }

    /** 原料被拿走時進度歸零；輸出格滿了則只暫停。 */
    private boolean work(Level level) {
        // 管線送進來的氣體，當成第二格多了幾瓶鋼瓶
        ItemStack reductant = items.getStackInSlot(REDUCTANT);
        Item canister = gasCanister();
        int piped = canister != null && (reductant.isEmpty() || reductant.is(canister)) ? (int) (gas / GAS_PER_CANISTER) : 0;
        if (piped > 0) {
            reductant = new ItemStack(canister, reductant.getCount() + piped);
        }
        MachineRecipe.Input slots = new MachineRecipe.Input(items.getStackInSlot(MATERIAL), reductant);
        // 不用原版的配方快取：它遇到兩格都空就直接放棄，蒸發池卻不需要放任何東西
        Optional<RecipeHolder<MachineRecipe>> found = level.getRecipeManager().getAllRecipesFor(WaferTech.RECIPE_TYPE.get(machine).get()).stream()
                .filter(holder -> holder.value().matches(slots, level))
                // 有指定原料的配方優先：電解槽放了鹽就做氯化氫，沒放才電解水做氫氣
                .min(Comparator.comparing(holder -> holder.value().material().isEmpty()));
        if (found.isEmpty()) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return false;
        }
        MachineRecipe recipe = found.get().value();
        ItemStack result = recipe.assemble(slots, level.registryAccess());
        ItemStack stored = items.getStackInSlot(OUTPUT);
        if (!stored.isEmpty() && !ItemStack.isSameItemSameComponents(stored, result)) {
            return false;
        }
        int batches = Math.min(machine.parallel, (result.getMaxStackSize() - stored.getCount()) / result.getCount());
        if (recipe.material().isPresent()) {
            batches = Math.min(batches, slots.material().getCount() / recipe.material().get().count());
        }
        if (recipe.reductant().isPresent()) {
            batches = Math.min(batches, slots.reductant().getCount() / recipe.reductant().get().count());
        }
        if (batches <= 0) {
            return false;
        }
        maxProgress = recipe.time();
        if (++progress >= maxProgress) {
            progress = 0;
            int done = batches;
            recipe.material().ifPresent(m -> items.extractItem(MATERIAL, m.count() * done, false));
            recipe.reductant().ifPresent(r -> {
                int need = r.count() * done;
                int fromSlot = Math.min(need, items.getStackInSlot(REDUCTANT).getCount());
                items.extractItem(REDUCTANT, fromSlot, false);
                gas -= (long) (need - fromSlot) * GAS_PER_CANISTER;
            });
            items.setStackInSlot(OUTPUT, result.copyWithCount(stored.getCount() + result.getCount() * done));
        }
        setChanged();
        return true;
    }

    void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < items.getSlots(); i++) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), items.getStackInSlot(i));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Progress", progress);
        tag.putLong("Gas", gas);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        progress = tag.getInt("Progress");
        gas = tag.getLong("Gas");
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.wafertech." + machine.id);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(id, inventory, this);
    }
}
