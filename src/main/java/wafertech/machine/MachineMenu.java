package wafertech.machine;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;
import wafertech.WaferTech;

public class MachineMenu extends AbstractContainerMenu {
    private static final int MACHINE_SLOTS = 3;
    private final MachineBlockEntity entity;
    public final Machine machine;

    public MachineMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, (MachineBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public MachineMenu(int id, Inventory inventory, MachineBlockEntity entity) {
        super(WaferTech.MACHINE_MENU.get(), id);
        this.entity = entity;
        machine = entity.machine;
        addSlot(new SlotItemHandler(entity.items, MachineBlockEntity.MATERIAL, 35, 35));
        addSlot(new SlotItemHandler(entity.items, MachineBlockEntity.REDUCTANT, 57, 35));
        addSlot(new SlotItemHandler(entity.items, MachineBlockEntity.OUTPUT, 125, 35));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        addDataSlots(entity.data);
    }

    /** 管線送進來、還沒用掉的氣體（mB）。 */
    public int gas() {
        return entity.data.get(2);
    }

    /** 進度，0 到 1。 */
    public float progress() {
        int max = entity.data.get(1);
        return max == 0 ? 0 : Math.min(1F, entity.data.get(0) / (float) max);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < MACHINE_SLOTS
                ? moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, MachineBlockEntity.OUTPUT, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(entity.getLevel(), entity.getBlockPos()), player, machine.block(Machine.Part.CONTROLLER));
    }
}
