package wafertech.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import wafertech.WaferTech;
import wafertech.logistics.ConveyorBlock;
import wafertech.machine.Machine;
import net.minecraft.resources.ResourceLocation;
import wafertech.machine.GasPipeBlock;
import wafertech.machine.GasPipeBlockEntity;
import wafertech.machine.GasTankBlockEntity;
import wafertech.machine.MachineBlock;
import wafertech.machine.MachineBlockEntity;
import wafertech.machine.PartBlock;

/** 在遊戲伺服器裡實際搭建並運轉每台機器：gradlew runGameTestServer */
@GameTestHolder(WaferTech.ID)
@PrefixGameTestTemplate(false)
public class MachineTests {
    private static final BlockPos CONTROLLER = new BlockPos(3, 3, 4);
    private static final BlockPos CENTER = new BlockPos(3, 3, 3);

    private static void build(GameTestHelper helper, Machine machine, BlockPos controller, Direction facing) {
        for (Machine.Cell cell : machine.cells) {
            if (cell.part() != Machine.Part.CONTROLLER) {
                helper.setBlock(cell.at(controller, facing), machine.block(cell.part()));
            }
        }
        helper.setBlock(controller, machine.block(Machine.Part.CONTROLLER).defaultBlockState().setValue(MachineBlock.FACING, facing));
    }

    private static void build(GameTestHelper helper, Machine machine) {
        build(helper, machine, CONTROLLER, Direction.SOUTH);
    }

    private static void load(GameTestHelper helper, Item material, int count, Item reductant, int reductantCount) {
        MachineBlockEntity entity = helper.getBlockEntity(CONTROLLER);
        entity.items.setStackInSlot(MachineBlockEntity.MATERIAL, new ItemStack(material, count));
        entity.items.setStackInSlot(MachineBlockEntity.REDUCTANT, new ItemStack(reductant, reductantCount));
    }

    private static void expect(GameTestHelper helper, int material, int reductant, Item result, int count) {
        MachineBlockEntity entity = helper.getBlockEntity(CONTROLLER);
        var items = entity.items;
        String found = items.getStackInSlot(0) + ", " + items.getStackInSlot(1) + ", " + items.getStackInSlot(2);
        helper.assertTrue(items.getStackInSlot(0).getCount() == material && items.getStackInSlot(1).getCount() == reductant
                && items.getStackInSlot(2).getCount() == count && (count == 0 || items.getStackInSlot(2).is(result)), "unexpected contents: " + found);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void arcFurnaceSmeltsTwoBatchesAtOnce(GameTestHelper helper) {
        build(helper, Machine.ARC_FURNACE);
        load(helper, Items.SAND, 12, Items.COAL, 3);
        helper.runAfterDelay(100, () -> {
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, true);
            expect(helper, 12, 3, Items.AIR, 0);
        });
        helper.runAfterDelay(220, () -> {
            expect(helper, 4, 1, WaferTech.RAW_SILICON.get(), 2);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void reductionFurnaceMakesPolysilicon(GameTestHelper helper) {
        build(helper, Machine.REDUCTION_FURNACE);
        load(helper, WaferTech.TRICHLOROSILANE.get(), 5, WaferTech.HYDROGEN_CANISTER.get(), 3);
        helper.runAfterDelay(300, () -> {
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, true);
            expect(helper, 5, 3, Items.AIR, 0);
        });
        helper.runAfterDelay(430, () -> {
            expect(helper, 1, 1, WaferTech.POLYSILICON.get(), 2);
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, false);
            helper.succeed();
        });
    }

    /** 加壓管送進來的氫氣（1000 mB 一瓶）可以取代第二格的鋼瓶，先用鋼瓶再用氣體。 */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void reductionFurnaceUsesPipedHydrogen(GameTestHelper helper) {
        build(helper, Machine.REDUCTION_FURNACE);
        load(helper, WaferTech.TRICHLOROSILANE.get(), 4, WaferTech.HYDROGEN_CANISTER.get(), 1);
        MachineBlockEntity entity = helper.getBlockEntity(CONTROLLER);
        helper.assertTrue(entity.fillGas(2500, false) == 2500, "furnace refused hydrogen");
        helper.assertTrue(entity.fillGas(MachineBlockEntity.GAS_CAPACITY, true) == MachineBlockEntity.GAS_CAPACITY - 2500, "tank capacity wrong");
        helper.runAfterDelay(430, () -> {
            expect(helper, 0, 0, WaferTech.POLYSILICON.get(), 2);
            helper.assertTrue(entity.gas() == 1500, "gas left: " + entity.gas());
            helper.succeed();
        });
    }

    private static final ResourceLocation HCL = ResourceLocation.fromNamespaceAndPath("mekanism", "hydrogen_chloride");
    private static final ResourceLocation H2 = ResourceLocation.fromNamespaceAndPath("mekanism", "hydrogen");

    /** 電解槽把灌好的鋼瓶倒進旁邊的儲罐，空瓶回到第二格。 */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void electrolyzerFillsGasTank(GameTestHelper helper) {
        build(helper, Machine.ELECTROLYZER);
        BlockPos port = CENTER.offset(1, -1, 0);
        helper.setBlock(port, WaferTech.OUTPUT_PORT.get());
        helper.setBlock(port.east(), WaferTech.GAS_TANK.get());
        MachineBlockEntity entity = helper.getBlockEntity(CONTROLLER);
        entity.items.setStackInSlot(MachineBlockEntity.OUTPUT, new ItemStack(WaferTech.HYDROGEN_CHLORIDE.get(), 3));
        helper.succeedWhen(() -> {
            GasTankBlockEntity tank = helper.getBlockEntity(port.east());
            helper.assertTrue(HCL.equals(tank.gas()) && tank.amount() == 3000, "tank " + tank.gas() + " " + tank.amount());
            expect(helper, 0, 3, Items.AIR, 0);
        });
    }

    /** 儲罐貼著還原爐的輸入接口，就會灌氫氣進去。 */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void gasTankFeedsReductionFurnace(GameTestHelper helper) {
        build(helper, Machine.REDUCTION_FURNACE);
        BlockPos port = CENTER.offset(1, -1, 0);
        helper.setBlock(port, WaferTech.INPUT_PORT.get());
        helper.setBlock(port.east(), WaferTech.GAS_TANK.get());
        GasTankBlockEntity tank = helper.getBlockEntity(port.east());
        tank.set(H2, 3000);
        helper.assertTrue(tank.insert(HCL, 1000, true) == 0, "tank mixed gases");
        load(helper, WaferTech.TRICHLOROSILANE.get(), 4, Items.AIR, 0);
        MachineBlockEntity entity = helper.getBlockEntity(CONTROLLER);
        helper.runAfterDelay(450, () -> {
            expect(helper, 0, 0, WaferTech.POLYSILICON.get(), 2);
            helper.assertTrue(tank.amount() == 0 && entity.gas() == 1000, "tank " + tank.amount() + ", furnace " + entity.gas());
            helper.succeed();
        });
    }

    /** 測試裡直接放的方塊不會算連接，照玩家放下時的規則補上。 */
    private static void connectPipes(GameTestHelper helper, BlockPos... pipes) {
        for (BlockPos pipe : pipes) {
            net.minecraft.world.level.block.state.BlockState state = helper.getBlockState(pipe);
            for (Direction side : Direction.values()) {
                state = state.setValue(GasPipeBlock.PROPERTY.get(side), GasPipeBlock.connects(helper.getLevel(), helper.absolutePos(pipe), side));
            }
            helper.setBlock(pipe, state);
        }
    }

    /** 電解槽 → 管線 → 儲罐；管線會自己接上兩頭。 */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void pipeCarriesGasIntoTank(GameTestHelper helper) {
        build(helper, Machine.ELECTROLYZER);
        BlockPos port = CENTER.offset(1, -1, 0);
        helper.setBlock(port, WaferTech.OUTPUT_PORT.get());
        BlockPos tankPos = port.east(3);
        helper.setBlock(tankPos, WaferTech.GAS_TANK.get());
        helper.setBlock(port.east(), WaferTech.GAS_PIPE.get());
        helper.setBlock(port.east(2), WaferTech.GAS_PIPE.get());
        connectPipes(helper, port.east(), port.east(2));
        helper.assertBlockProperty(port.east(), GasPipeBlock.PROPERTY.get(Direction.WEST), true);
        helper.assertBlockProperty(port.east(), GasPipeBlock.PROPERTY.get(Direction.EAST), true);
        helper.assertBlockProperty(port.east(), GasPipeBlock.PROPERTY.get(Direction.UP), false);
        MachineBlockEntity entity = helper.getBlockEntity(CONTROLLER);
        entity.items.setStackInSlot(MachineBlockEntity.OUTPUT, new ItemStack(WaferTech.HYDROGEN_CHLORIDE.get(), 3));
        helper.succeedWhen(() -> {
            GasTankBlockEntity tank = helper.getBlockEntity(tankPos);
            GasPipeBlockEntity a = helper.getBlockEntity(port.east());
            GasPipeBlockEntity b = helper.getBlockEntity(port.east(2));
            helper.assertTrue(tank.amount() == 3000 && a.amount() == 0 && b.amount() == 0,
                    "tank " + tank.amount() + ", pipes " + a.amount() + " " + b.amount());
            expect(helper, 0, 3, Items.AIR, 0);
        });
    }

    /** 儲罐底部接管線，管線接到還原爐的輸入接口。 */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void pipeFeedsReductionFurnaceFromTank(GameTestHelper helper) {
        build(helper, Machine.REDUCTION_FURNACE);
        BlockPos port = CENTER.offset(1, -1, 0);
        helper.setBlock(port, WaferTech.INPUT_PORT.get());
        helper.setBlock(port.east(), WaferTech.GAS_PIPE.get());
        helper.setBlock(port.east(2), WaferTech.GAS_PIPE.get());
        helper.setBlock(port.east(2).above(), WaferTech.GAS_TANK.get());
        connectPipes(helper, port.east(), port.east(2));
        GasTankBlockEntity tank = helper.getBlockEntity(port.east(2).above());
        tank.set(H2, 3000);
        load(helper, WaferTech.TRICHLOROSILANE.get(), 4, Items.AIR, 0);
        helper.runAfterDelay(450, () -> {
            expect(helper, 0, 0, WaferTech.POLYSILICON.get(), 2);
            helper.succeed();
        });
    }

    /** 疊起來的儲罐往下流；打掉時氣體跟著物品走。 */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void gasTanksStackAndKeepContents(GameTestHelper helper) {
        BlockPos low = new BlockPos(2, 2, 2);
        helper.setBlock(low, WaferTech.GAS_TANK.get());
        helper.setBlock(low.above(), WaferTech.GAS_TANK.get());
        GasTankBlockEntity top = helper.getBlockEntity(low.above());
        top.set(H2, 10000);
        helper.succeedWhen(() -> {
            GasTankBlockEntity bottom = helper.getBlockEntity(low);
            helper.assertTrue(top.amount() == 0 && bottom.amount() == 10000, "top " + top.amount() + ", bottom " + bottom.amount());
            helper.getLevel().destroyBlock(helper.absolutePos(low), true);
            var drops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(helper.absolutePos(low)).inflate(2));
            helper.assertTrue(drops.size() == 1, "drops " + drops.size());
            GasTankBlockEntity.Contents contents = drops.get(0).getItem().get(WaferTech.TANK_CONTENTS.get());
            helper.assertTrue(contents != null && contents.amount() == 10000 && H2.equals(contents.gas()), "contents " + contents);
        });
    }

    /** 不用氣體的機器不收氣體。 */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void arcFurnaceRefusesGas(GameTestHelper helper) {
        build(helper, Machine.ARC_FURNACE);
        MachineBlockEntity entity = helper.getBlockEntity(CONTROLLER);
        helper.assertTrue(entity.fillGas(1000, false) == 0 && entity.gas() == 0, "arc furnace took gas");
        helper.succeed();
    }

    /** 材料夠拉兩根時，一次也只拉一根。 */
    @GameTest(template = "empty", timeoutTicks = 800)
    public static void crystalFurnacePullsOneIngotAtATime(GameTestHelper helper) {
        build(helper, Machine.CRYSTAL_FURNACE);
        load(helper, WaferTech.POLYSILICON.get(), 9, WaferTech.SEED_CRYSTAL.get(), 3);
        helper.runAfterDelay(500, () -> {
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, true);
            expect(helper, 9, 3, Items.AIR, 0);
        });
        helper.runAfterDelay(640, () -> {
            expect(helper, 5, 2, WaferTech.SILICON_INGOT.get(), 1);
            helper.succeed();
        });
    }

    /** 最頂端的零件離控制器最遠，拆掉也要能解除。 */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void breakingThePullerStopsTheCrystalFurnace(GameTestHelper helper) {
        build(helper, Machine.CRYSTAL_FURNACE);
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(CONTROLLER, PartBlock.FORMED, true);
            helper.setBlock(CENTER.above(4), Blocks.AIR);
            helper.assertBlockProperty(CONTROLLER, PartBlock.FORMED, false);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void wireSawSlicesOneIngotAtATime(GameTestHelper helper) {
        build(helper, Machine.WIRE_SAW);
        load(helper, WaferTech.SILICON_INGOT.get(), 2, WaferTech.CUTTING_FLUID.get(), 2);
        helper.runAfterDelay(300, () -> {
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, true);
            expect(helper, 2, 2, Items.AIR, 0);
        });
        helper.runAfterDelay(430, () -> {
            expect(helper, 1, 1, WaferTech.SLICED_WAFER.get(), 8);
            helper.succeed();
        });
    }

    /** 兩台機器的配方不會互相混用。 */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void machinesDoNotShareRecipes(GameTestHelper helper) {
        build(helper, Machine.REDUCTION_FURNACE);
        load(helper, Items.SAND, 8, Items.COAL, 2);
        helper.runAfterDelay(230, () -> {
            helper.assertBlockProperty(CONTROLLER, PartBlock.FORMED, true);
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, false);
            expect(helper, 8, 2, Items.AIR, 0);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void controllerAloneDoesNothing(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, WaferTech.ARC_FURNACE.get());
        load(helper, Items.SAND, 8, Items.COAL, 2);
        helper.runAfterDelay(230, () -> {
            helper.assertBlockProperty(CONTROLLER, PartBlock.FORMED, false);
            expect(helper, 8, 2, Items.AIR, 0);
            helper.succeed();
        });
    }

    private static void formsInEveryDirection(GameTestHelper helper, Machine machine) {
        int delay = 1;
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos controller = CENTER.relative(facing);
            helper.runAfterDelay(delay, () -> build(helper, machine, controller, facing));
            helper.runAfterDelay(delay + 20, () -> {
                helper.assertBlockProperty(controller, PartBlock.FORMED, true);
                helper.assertBlockProperty(CENTER.below(), PartBlock.FORMED, true);
                for (BlockPos pos : BlockPos.betweenClosed(CENTER.offset(-1, -1, -1), CENTER.offset(1, machine.height - 2, 1))) {
                    helper.setBlock(pos.immutable(), Blocks.AIR);
                }
            });
            delay += 30;
        }
        helper.runAfterDelay(delay, helper::succeed);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void arcFurnaceFormsInEveryDirection(GameTestHelper helper) {
        formsInEveryDirection(helper, Machine.ARC_FURNACE);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void reductionFurnaceFormsInEveryDirection(GameTestHelper helper) {
        formsInEveryDirection(helper, Machine.REDUCTION_FURNACE);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void towerMakesTrichlorosilane(GameTestHelper helper) {
        build(helper, Machine.CHLORINATION_TOWER);
        load(helper, WaferTech.RAW_SILICON.get(), 5, WaferTech.HYDROGEN_CHLORIDE.get(), 3);
        helper.runAfterDelay(100, () -> {
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, true);
            expect(helper, 5, 3, Items.AIR, 0);
        });
        helper.runAfterDelay(230, () -> {
            expect(helper, 1, 1, WaferTech.TRICHLOROSILANE.get(), 4);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void towerFormsInEveryDirection(GameTestHelper helper) {
        formsInEveryDirection(helper, Machine.CHLORINATION_TOWER);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void towerHoppersWorkThroughPorts(GameTestHelper helper) {
        hoppersWork(helper, Machine.CHLORINATION_TOWER, new ItemStack(WaferTech.RAW_SILICON.get(), 2), new ItemStack(WaferTech.HYDROGEN_CHLORIDE.get()), WaferTech.TRICHLOROSILANE.get());
    }

    /** 蒸發池不用放東西，只靠結構中間那格水。 */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void pondDriesSaltFromWater(GameTestHelper helper) {
        build(helper, Machine.EVAPORATION_POND);
        helper.runAfterDelay(100, () -> {
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, true);
            expect(helper, 0, 0, Items.AIR, 0);
        });
        helper.runAfterDelay(230, () -> {
            expect(helper, 0, 0, WaferTech.SALT.get(), 2);
            helper.succeed();
        });
    }

    /** 把水舀走，蒸發池就散掉。 */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void pondFallsApartWithoutWater(GameTestHelper helper) {
        build(helper, Machine.EVAPORATION_POND);
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(CONTROLLER, PartBlock.FORMED, true);
            helper.setBlock(CENTER, Blocks.AIR);
        });
        helper.runAfterDelay(60, () -> {
            helper.assertBlockProperty(CONTROLLER, PartBlock.FORMED, false);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void electrolyzerMakesHydrogenChlorideFromSalt(GameTestHelper helper) {
        build(helper, Machine.ELECTROLYZER);
        load(helper, WaferTech.SALT.get(), 3, WaferTech.EMPTY_CANISTER.get(), 4);
        helper.runAfterDelay(100, () -> {
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, true);
            expect(helper, 3, 4, Items.AIR, 0);
        });
        helper.runAfterDelay(230, () -> {
            expect(helper, 1, 0, WaferTech.HYDROGEN_CHLORIDE.get(), 4);
            helper.succeed();
        });
    }

    /** 沒放鹽，就是電解水做氫氣。 */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void electrolyzerMakesHydrogenWithoutSalt(GameTestHelper helper) {
        build(helper, Machine.ELECTROLYZER);
        load(helper, Items.AIR, 0, WaferTech.EMPTY_CANISTER.get(), 3);
        helper.runAfterDelay(150, () -> {
            expect(helper, 0, 1, WaferTech.HYDROGEN_CANISTER.get(), 2);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void pondFormsInEveryDirection(GameTestHelper helper) {
        formsInEveryDirection(helper, Machine.EVAPORATION_POND);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void electrolyzerFormsInEveryDirection(GameTestHelper helper) {
        formsInEveryDirection(helper, Machine.ELECTROLYZER);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void electrolyzerHoppersWorkThroughPorts(GameTestHelper helper) {
        hoppersWork(helper, Machine.ELECTROLYZER, new ItemStack(WaferTech.SALT.get()), new ItemStack(WaferTech.EMPTY_CANISTER.get(), 2), WaferTech.HYDROGEN_CHLORIDE.get());
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void crystalFurnaceFormsInEveryDirection(GameTestHelper helper) {
        formsInEveryDirection(helper, Machine.CRYSTAL_FURNACE);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void wireSawFormsInEveryDirection(GameTestHelper helper) {
        formsInEveryDirection(helper, Machine.WIRE_SAW);
    }

    /** 4 片拋光晶圓、1 瓶氯化氫，洗成 4 片空白晶圓；一次做兩份。 */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cleanerCleansWafers(GameTestHelper helper) {
        build(helper, Machine.CLEANER);
        load(helper, WaferTech.POLISHED_WAFER.get(), 9, WaferTech.HYDROGEN_CHLORIDE.get(), 3);
        helper.runAfterDelay(270, () -> {
            expect(helper, 1, 1, WaferTech.BLANK_WAFER.get(), 8);
            helper.succeed();
        });
    }

    /** 管線送來的氯化氫一樣能用。 */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cleanerUsesPipedHydrogenChloride(GameTestHelper helper) {
        build(helper, Machine.CLEANER);
        load(helper, WaferTech.POLISHED_WAFER.get(), 4, Items.AIR, 0);
        MachineBlockEntity entity = helper.getBlockEntity(CONTROLLER);
        helper.assertTrue(entity.fillGas(1000, false) == 1000, "cleaner refused gas");
        helper.runAfterDelay(270, () -> {
            helper.assertTrue(entity.items.getStackInSlot(MachineBlockEntity.OUTPUT).getCount() == 4, "gas " + entity.gas() + ", formed " + entity.isFormed()
                    + ", reductant " + entity.items.getStackInSlot(MachineBlockEntity.REDUCTANT) + ", lit " + helper.getBlockState(CONTROLLER).getValue(MachineBlock.LIT));
            expect(helper, 0, 0, WaferTech.BLANK_WAFER.get(), 4);
            helper.assertTrue(entity.gas() == 0, "gas left " + entity.gas());
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void cleanerFormsInEveryDirection(GameTestHelper helper) {
        formsInEveryDirection(helper, Machine.CLEANER);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void cleanerHoppersWorkThroughPorts(GameTestHelper helper) {
        hoppersWork(helper, Machine.CLEANER, new ItemStack(WaferTech.POLISHED_WAFER.get(), 4), new ItemStack(WaferTech.HYDROGEN_CHLORIDE.get()), WaferTech.BLANK_WAFER.get());
    }

    /** 兩片矽切片、一份拋光液，拋成兩片拋光晶圓；一次做兩份。 */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void polisherPolishesWafers(GameTestHelper helper) {
        build(helper, Machine.POLISHER);
        load(helper, WaferTech.SLICED_WAFER.get(), 5, WaferTech.POLISHING_SLURRY.get(), 3);
        helper.runAfterDelay(230, () -> {
            expect(helper, 1, 1, WaferTech.POLISHED_WAFER.get(), 4);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void polisherFormsInEveryDirection(GameTestHelper helper) {
        formsInEveryDirection(helper, Machine.POLISHER);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void polisherHoppersWorkThroughPorts(GameTestHelper helper) {
        hoppersWork(helper, Machine.POLISHER, new ItemStack(WaferTech.SLICED_WAFER.get(), 2), new ItemStack(WaferTech.POLISHING_SLURRY.get()), WaferTech.POLISHED_WAFER.get());
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void breakingAPartStopsIt(GameTestHelper helper) {
        build(helper, Machine.ARC_FURNACE);
        load(helper, Items.SAND, 8, Items.COAL, 2);
        BlockPos corner = CENTER.offset(-1, -1, -1);
        helper.runAfterDelay(30, () -> {
            helper.assertBlockProperty(CENTER, PartBlock.FORMED, true);
            helper.setBlock(corner, Blocks.AIR);
            helper.assertBlockProperty(CENTER, PartBlock.FORMED, false);
            helper.assertBlockProperty(CONTROLLER, PartBlock.FORMED, false);
            helper.assertBlockProperty(CONTROLLER, MachineBlock.LIT, false);
            expect(helper, 8, 2, Items.AIR, 0);
            helper.setBlock(corner, WaferTech.MACHINE_CASING.get());
        });
        helper.runAfterDelay(60, () -> {
            helper.assertBlockProperty(CONTROLLER, PartBlock.FORMED, true);
            helper.succeed();
        });
    }

    private static void hoppersWork(GameTestHelper helper, Machine machine, ItemStack material, ItemStack reductant, Item result) {
        build(helper, machine);
        BlockPos in = CENTER.offset(-1, Math.min(2, machine.height - 2), -1);
        BlockPos out = CENTER.offset(1, -1, 1);
        helper.setBlock(in, WaferTech.INPUT_PORT.get());
        helper.setBlock(out, WaferTech.OUTPUT_PORT.get());
        helper.setBlock(out.below(), Blocks.HOPPER);
        helper.setBlock(in.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        HopperBlockEntity feed = helper.getBlockEntity(in.above());
        feed.setItem(0, material);
        feed.setItem(1, reductant);
        helper.succeedWhen(() -> {
            MachineBlockEntity entity = helper.getBlockEntity(CONTROLLER);
            HopperBlockEntity drain = helper.getBlockEntity(out.below());
            boolean found = false;
            StringBuilder state = new StringBuilder("tick " + helper.getTick() + ", formed " + entity.isFormed() + ", machine");
            for (int i = 0; i < 3; i++) {
                state.append(' ').append(entity.items.getStackInSlot(i));
            }
            state.append(", feed ").append(feed.getItem(0)).append(' ').append(feed.getItem(1)).append(", drain");
            for (int i = 0; i < drain.getContainerSize(); i++) {
                found |= drain.getItem(i).is(result);
                state.append(' ').append(drain.getItem(i));
            }
            helper.assertTrue(found, state.toString());
        });
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void arcFurnaceHoppersWorkThroughPorts(GameTestHelper helper) {
        hoppersWork(helper, Machine.ARC_FURNACE, new ItemStack(Items.QUARTZ), new ItemStack(Items.CHARCOAL), WaferTech.RAW_SILICON.get());
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void reductionFurnaceHoppersWorkThroughPorts(GameTestHelper helper) {
        hoppersWork(helper, Machine.REDUCTION_FURNACE, new ItemStack(WaferTech.TRICHLOROSILANE.get(), 2), new ItemStack(WaferTech.HYDROGEN_CANISTER.get()), WaferTech.POLYSILICON.get());
    }

    @GameTest(template = "empty", timeoutTicks = 900)
    public static void crystalFurnaceHoppersWorkThroughPorts(GameTestHelper helper) {
        hoppersWork(helper, Machine.CRYSTAL_FURNACE, new ItemStack(WaferTech.POLYSILICON.get(), 4), new ItemStack(WaferTech.SEED_CRYSTAL.get()), WaferTech.SILICON_INGOT.get());
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void wireSawHoppersWorkThroughPorts(GameTestHelper helper) {
        hoppersWork(helper, Machine.WIRE_SAW, new ItemStack(WaferTech.SILICON_INGOT.get()), new ItemStack(WaferTech.CUTTING_FLUID.get()), WaferTech.SLICED_WAFER.get());
    }

    /** 輸出接口不靠漏斗，也會自己把成品送進側面的箱子。 */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void outputPortPushesSideways(GameTestHelper helper) {
        build(helper, Machine.ARC_FURNACE);
        BlockPos out = CENTER.offset(1, 0, 0);
        helper.setBlock(out, WaferTech.OUTPUT_PORT.get());
        helper.setBlock(out.east(), Blocks.CHEST);
        load(helper, Items.SAND, 4, Items.COAL, 1);
        helper.succeedWhen(() -> {
            helper.assertContainerContains(out.east(), WaferTech.RAW_SILICON.get());
            expect(helper, 0, 0, Items.AIR, 0);
        });
    }

    /** 不用漏斗：箱子 → 輸送帶 → 電弧爐 → 輸送帶轉彎 → 箱子。 */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void conveyorsFeedAndCollect(GameTestHelper helper) {
        build(helper, Machine.ARC_FURNACE);
        BlockPos in = CENTER.offset(-1, -1, 0);
        BlockPos out = CENTER.offset(1, -1, 0);
        helper.setBlock(in, WaferTech.INPUT_PORT.get());
        helper.setBlock(out, WaferTech.OUTPUT_PORT.get());
        helper.setBlock(in.west(), belt(Direction.EAST));
        helper.setBlock(in.west(2), Blocks.CHEST);
        BlockPos turn = out.east();
        helper.setBlock(turn, belt(Direction.SOUTH));
        helper.setBlock(turn.south(), belt(Direction.EAST));
        BlockPos collect = turn.south().east();
        helper.setBlock(collect, Blocks.CHEST);
        ChestBlockEntity source = helper.getBlockEntity(in.west(2));
        source.setItem(0, new ItemStack(Items.SAND, 4));
        source.setItem(1, new ItemStack(Items.COAL, 1));
        helper.succeedWhen(() -> helper.assertContainerContains(collect, WaferTech.RAW_SILICON.get()));
    }

    /** 拆掉輸送帶時，上面的東西會掉出來，不會不見。 */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void brokenConveyorDropsItems(GameTestHelper helper) {
        BlockPos pos = CENTER.below();
        helper.setBlock(pos, belt(Direction.EAST));
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(handler != null, "conveyor has no item handler");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.DIAMOND, 3), false).getCount() == 2, "conveyor took more than one item at once");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.EAST) == null, "front side accepts items");
        helper.setBlock(pos, Blocks.AIR);
        helper.succeedWhen(() -> helper.assertItemEntityCountIs(Items.DIAMOND, pos, 2.0, 1));
    }

    private static BlockState belt(Direction facing) {
        return WaferTech.CONVEYOR.get().defaultBlockState().setValue(ConveyorBlock.FACING, facing);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void portsFilterItems(GameTestHelper helper) {
        build(helper, Machine.ARC_FURNACE);
        BlockPos port = CENTER.offset(-1, 0, 0);
        helper.setBlock(port, WaferTech.INPUT_PORT.get());
        helper.runAfterDelay(30, () -> {
            IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(port), Direction.WEST);
            helper.assertTrue(handler != null, "formed port has no item handler");
            helper.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt accepted");
            helper.assertTrue(handler.insertItem(1, new ItemStack(Items.SAND), false).getCount() == 1, "sand accepted as coal");
            helper.assertTrue(handler.insertItem(0, new ItemStack(Items.SAND), false).isEmpty(), "sand refused");
            helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "input port gave an item back");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void breakingControllerDropsContents(GameTestHelper helper) {
        build(helper, Machine.ARC_FURNACE);
        load(helper, Items.SAND, 3, Items.COAL, 0);
        helper.runAfterDelay(30, () -> {
            helper.setBlock(CONTROLLER, Blocks.AIR);
            helper.assertBlockProperty(CENTER, PartBlock.FORMED, false);
            helper.succeedWhen(() -> helper.assertItemEntityCountIs(Items.SAND, CONTROLLER, 2.0, 3));
        });
    }
}
