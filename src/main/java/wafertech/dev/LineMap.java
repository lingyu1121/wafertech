package wafertech.dev;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import wafertech.WaferTech;
import wafertech.machine.GasPipeBlock;
import wafertech.machine.GasPipeBlockEntity;
import wafertech.machine.Machine;
import wafertech.machine.MachineBlockEntity;

/**
 * 開發用：gradlew runLine 會建一張測試地圖，整條產線排成一排、全部接好，然後就留著給人玩。
 * 一切都蓋在一塊有邊框的地板上，不會蓋到外面去。不會包進模組檔。
 */
@EventBusSubscriber(modid = WaferTech.ID, value = Dist.CLIENT)
public class LineMap {
    private static final boolean ENABLED = Boolean.getBoolean("wafertech.line");
    private static boolean created;
    private static int ticks;

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!ENABLED) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!created && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            created = true;
            LevelSettings settings = new LevelSettings("晶圓產線測試", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("wafer_line_" + System.currentTimeMillis(), settings, new WorldOptions(1, false, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
        }
        if (mc.level == null || mc.player == null || ticks > 40) {
            return;
        }
        if (++ticks == 40) {
            ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            mc.getSingleplayerServer().execute(() -> prepare(player));
        }
    }

    /** 由左到右：蒸發池、電解槽（氯化氫）、電解槽（氫氣）、電弧爐、氯化精餾塔、還原爐、長晶爐、多線切割機、拋光機、清洗機。 */
    private static final Machine[] LINE = {Machine.EVAPORATION_POND, Machine.ELECTROLYZER, Machine.ELECTROLYZER, Machine.ARC_FURNACE,
            Machine.CHLORINATION_TOWER, Machine.REDUCTION_FURNACE, Machine.CRYSTAL_FURNACE, Machine.WIRE_SAW, Machine.POLISHER, Machine.CLEANER};

    private static void prepare(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(6000);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        BlockPos start = player.blockPosition();
        int floor = start.getY() - 1;
        int x0 = start.getX() - 22;
        int front = start.getZ() - 4;

        // 地板：淺灰，外圈黃黑邊框；左前方留一塊白色空地練習蓋機器
        for (int x = x0 - 3; x <= x0 + 46; x++) {
            for (int z = front - 9; z <= front + 14; z++) {
                boolean edge = x == x0 - 3 || x == x0 + 46 || z == front - 9 || z == front + 14;
                boolean practice = x >= x0 && x <= x0 + 14 && z >= front + 6 && z <= front + 12;
                BlockState state = edge ? ((x + z) % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState()
                        : practice ? Blocks.WHITE_CONCRETE.defaultBlockState() : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
                level.setBlockAndUpdate(new BlockPos(x, floor, z), state);
            }
        }

        BlockPos[] controllers = new BlockPos[LINE.length];
        for (int i = 0; i < LINE.length; i++) {
            controllers[i] = new BlockPos(x0 + 1 + i * 4, floor + 2, front);
            Screenshots.build(level, LINE[i], controllers[i], Direction.SOUTH, LINE[i].height);
        }
        BlockPos pond = controllers[0];
        BlockPos acid = controllers[1];
        BlockPos hydrogen = controllers[2];
        BlockPos arc = controllers[3];
        BlockPos tower = controllers[4];
        BlockPos reduction = controllers[5];
        BlockPos crystal = controllers[6];
        BlockPos saw = controllers[7];
        BlockPos polisher = controllers[8];
        BlockPos cleaner = controllers[9];

        // 物品：每台右側的輸出接口 → 中間一格輸送帶 → 下一台左側的輸入接口
        Screenshots.port(level, pond, false, 2, 0, 1);
        belt(level, pond.offset(2, -1, -1));
        Screenshots.port(level, acid, true, 0, 0, 1);
        for (int i = 3; i < LINE.length; i++) {
            if (i > 3) {
                Screenshots.port(level, controllers[i], true, 0, 0, 1);
            }
            Screenshots.port(level, controllers[i], false, 2, 0, 1);
            belt(level, controllers[i].offset(2, -1, -1));
        }
        BlockPos done = cleaner.offset(3, -1, -1);
        level.setBlockAndUpdate(done, Blocks.CHEST.defaultBlockState());

        // 耗材：正面下方的輸入接口，前面一格輸送帶、再前面一個補給箱
        supply(level, arc, new ItemStack(Items.SAND, 64), new ItemStack(Items.SAND, 64), new ItemStack(Items.SAND, 64), new ItemStack(Items.SAND, 64),
                new ItemStack(Items.SAND, 64), new ItemStack(Items.SAND, 64), new ItemStack(Items.COAL, 64), new ItemStack(Items.COAL, 64));
        supply(level, crystal, new ItemStack(WaferTech.SEED_CRYSTAL.get(), 64));
        supply(level, saw, new ItemStack(WaferTech.CUTTING_FLUID.get(), 64), new ItemStack(WaferTech.CUTTING_FLUID.get(), 64));
        supply(level, polisher, new ItemStack(WaferTech.POLISHING_SLURRY.get(), 64), new ItemStack(WaferTech.POLISHING_SLURRY.get(), 64));

        // 氣體：氯化氫管線貼著地面從後面走（精餾塔、清洗機背後的接口），氫氣管線在第 3 層高（還原爐背後）
        Screenshots.port(level, acid, false, 1, 0, 0);
        Screenshots.port(level, tower, true, 1, 0, 0);
        Screenshots.port(level, cleaner, true, 1, 0, 0);
        Screenshots.port(level, hydrogen, false, 1, 2, 0);
        Screenshots.port(level, reduction, true, 1, 2, 0);
        pipes(level, acid.offset(0, -1, -3), cleaner.getX(), "hydrogen_chloride");
        pipes(level, hydrogen.offset(0, 1, -3), reduction.getX(), "hydrogen");

        // 每台先放一點料，進來就看得到全部在動
        Screenshots.fill(level, acid, new ItemStack(WaferTech.SALT.get(), 32), new ItemStack(WaferTech.EMPTY_CANISTER.get(), 32));
        Screenshots.fill(level, hydrogen, ItemStack.EMPTY, new ItemStack(WaferTech.EMPTY_CANISTER.get(), 32));
        Screenshots.fill(level, arc, new ItemStack(Items.SAND, 32), new ItemStack(Items.COAL, 16));
        Screenshots.fill(level, tower, new ItemStack(WaferTech.RAW_SILICON.get(), 16), ItemStack.EMPTY);
        Screenshots.fill(level, reduction, new ItemStack(WaferTech.TRICHLOROSILANE.get(), 16), ItemStack.EMPTY);
        Screenshots.fill(level, crystal, new ItemStack(WaferTech.POLYSILICON.get(), 16), new ItemStack(WaferTech.SEED_CRYSTAL.get(), 4));
        Screenshots.fill(level, saw, new ItemStack(WaferTech.SILICON_INGOT.get(), 4), new ItemStack(WaferTech.CUTTING_FLUID.get(), 8));
        Screenshots.fill(level, polisher, new ItemStack(WaferTech.SLICED_WAFER.get(), 16), new ItemStack(WaferTech.POLISHING_SLURRY.get(), 8));
        Screenshots.fill(level, cleaner, new ItemStack(WaferTech.POLISHED_WAFER.get(), 16), ItemStack.EMPTY);
        for (BlockPos gas : new BlockPos[]{tower, reduction, cleaner}) {
            ((MachineBlockEntity) level.getBlockEntity(gas)).fillGas(MachineBlockEntity.GAS_CAPACITY, false);
        }

        // 玩家：站在產線正前方中間，手上拿手冊，快捷欄放各種零件和控制器
        player.getInventory().clearContent();
        player.getInventory().setItem(0, new ItemStack(WaferTech.GUIDE_BOOK.get()));
        player.getInventory().setItem(1, new ItemStack(WaferTech.MACHINE_CASING.get(), 64));
        player.getInventory().setItem(2, new ItemStack(WaferTech.CLEANER.get()));
        player.getInventory().setItem(3, new ItemStack(WaferTech.CLEANING_TANK.get(), 4));
        player.getInventory().setItem(4, new ItemStack(WaferTech.REINFORCED_GLASS.get(), 16));
        player.getInventory().setItem(5, new ItemStack(Items.WATER_BUCKET));
        player.getInventory().setItem(6, new ItemStack(WaferTech.CONVEYOR.get(), 32));
        player.getInventory().setItem(7, new ItemStack(WaferTech.INPUT_PORT.get(), 8));
        player.getInventory().setItem(8, new ItemStack(WaferTech.OUTPUT_PORT.get(), 8));
        player.getInventory().selected = 0;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        player.teleportTo(level, start.getX() + 0.5, floor + 1, front + 9.5, 180, 15);
        level.setDefaultSpawnPos(new BlockPos(start.getX(), floor + 1, front + 9), 180);
    }

    private static void belt(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, Screenshots.belt(Direction.EAST));
    }

    /** 正面下方（控制器正下方）換成輸入接口，前面一格往北的輸送帶，再前面一個裝滿的箱子。 */
    private static void supply(ServerLevel level, BlockPos controller, ItemStack... items) {
        Screenshots.port(level, controller, true, 1, 0, 2);
        level.setBlockAndUpdate(controller.offset(0, -1, 1), Screenshots.belt(Direction.NORTH));
        BlockPos chest = controller.offset(0, -1, 2);
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(chest) instanceof Container container) {
            for (int i = 0; i < items.length; i++) {
                container.setItem(i, items[i]);
            }
        }
    }

    /** 從 from 往東一路鋪到 x 為止，裝滿氣體，再把每一節的接頭接好。 */
    private static void pipes(ServerLevel level, BlockPos from, int toX, String gas) {
        java.util.List<BlockPos> laid = new java.util.ArrayList<>();
        for (int x = from.getX(); x <= toX; x++) {
            BlockPos pos = new BlockPos(x, from.getY(), from.getZ());
            level.setBlockAndUpdate(pos, WaferTech.GAS_PIPE.get().defaultBlockState());
            laid.add(pos);
        }
        for (BlockPos pos : laid) {
            BlockState state = level.getBlockState(pos);
            for (Direction side : Direction.values()) {
                state = state.setValue(GasPipeBlock.PROPERTY.get(side), GasPipeBlock.connects(level, pos, side));
            }
            level.setBlockAndUpdate(pos, state);
            if (level.getBlockEntity(pos) instanceof GasPipeBlockEntity pipe) {
                pipe.set(ResourceLocation.fromNamespaceAndPath("mekanism", gas), 4000);
            }
        }
    }
}
