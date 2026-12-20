package wafertech.dev;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import wafertech.WaferTech;
import wafertech.machine.MachineBlock;
import wafertech.machine.MachineBlockEntity;
import wafertech.machine.Machine;
import wafertech.client.GuideScreen;

/** 開發用：gradlew runShots 會建立測試世界、擺好機器並自動截圖。不會包進模組檔。 */
@EventBusSubscriber(modid = WaferTech.ID, value = Dist.CLIENT)
public class Screenshots {
    private static final boolean ENABLED = Boolean.getBoolean("wafertech.shots");
    private static boolean created;
    private static int ticks;
    private static BlockPos running;

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!ENABLED) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!created && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            created = true;
            LevelSettings settings = new LevelSettings("shots", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("shots" + System.currentTimeMillis(), settings, new WorldOptions(1, false, false),
                    access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
        }
        if (mc.level == null || mc.player == null) {
            return;
        }
        ticks++;
        ServerPlayer player = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
        if (ticks == 40) {
            mc.getSingleplayerServer().execute(() -> prepare(player));
        } else if (ticks == 140) {
            mc.setScreen(null);
        } else if (ticks == 142) {
            shot(mc, "1_world");
        } else if (ticks >= 180 && ticks < 180 + (GuideScreen.pageCount() + 6) * 12) {
            int page = (ticks - 180) / 12;
            if ((ticks - 180) % 12 == 0) {
                int extra = page - GuideScreen.pageCount();
                if (extra >= 4) {
                    // Ponder：清洗機蓋到一半、組好運轉中
                    net.createmod.ponder.foundation.ui.PonderUI ponder = net.createmod.ponder.foundation.ui.PonderUI.of(new net.minecraft.world.item.ItemStack(WaferTech.CLEANER.get()));
                    mc.setScreen(ponder);
                    ponder.seekToTime(extra == 4 ? 75 : 520);
                } else if (page < GuideScreen.pageCount()) {
                    if (!(mc.screen instanceof GuideScreen)) {
                        GuideScreen.open();
                    }
                    ((GuideScreen) mc.screen).show(page);
                } else {
                    if (!(mc.screen instanceof GuideScreen)) {
                        GuideScreen.open();
                    }
                    ((GuideScreen) mc.screen).preview(extra);
                }
            } else if ((ticks - 180) % 12 == 10) {
                shot(mc, String.format("guide_%02d", page + 1));
            }
        } else {
            // 每台機器的操作畫面各拍一張，再拍外觀
            int base = 180 + (GuideScreen.pageCount() + 6) * 12 + 2;
            int gui = GUIS.size() * 24;
            if (ticks >= base && ticks < base + gui) {
                int k = (ticks - base) / 24;
                int r = (ticks - base) % 24;
                BlockPos at = GUIS.get(k);
                if (r == 0) {
                    mc.setScreen(null);
                    mc.getSingleplayerServer().execute(() -> {
                        player.teleportTo(player.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 4.5, 180, 0);
                        player.openMenu((MachineBlockEntity) player.serverLevel().getBlockEntity(at), at);
                    });
                } else if (r == 22) {
                    shot(mc, "2_gui_" + ((MachineBlockEntity) mc.level.getBlockEntity(at)).machine.id);
                }
            } else if (ticks == base + gui + 3) {
                mc.setScreen(null);
            } else if (ticks == base + gui + 9) {
                shot(mc, "3_close");
            } else if (ticks == base + gui + 15 + VIEWS.length * 14) {
                mc.stop();
            } else if (ticks >= base + gui + 15) {
                int step = ticks - base - gui - 15;
                float[] v = VIEWS[step / 14];
                if (step % 14 == 0) {
                    mc.options.hideGui = true;
                    mc.getSingleplayerServer().execute(() -> look(player, v));
                } else if (step % 14 == 12) {
                    shot(mc, "4_ports_" + step / 14);
                }
            }
        }
    }

    private static final java.util.List<BlockPos> GUIS = new java.util.ArrayList<>();
    /** 近看接口：目標的位置（相對 running）和鏡頭的偏移。 */
    private static float[][] VIEWS = {
            {0, 0, -1, -4, 2, 3.5F}, {0, 0, -1, -3.5F, 2, -4}, {10, 1, 1, -3, 1.5F, 5}, {10, 1, 1, 3, 2, -5},
            {-5, 1, -4, 5, 1, 3}, {-5, 1, -4, -5, 1, -3}, {0, 1, -7, 1.2F, 1.5F, 3.4F}, {0, 1, -7, 4, 2, -4.5F}, {0, 0.6F, -1, -2.6F, 1.3F, 4}, {0, -1, -3, 3, 2, -1.5F}, {8, 0.6F, -4, -3.6F, 0.8F, 1}, {-2.5F, -1, 0, -1.4F, 1.5F, 2.4F}, {-6, 2, 4, 4, 1, 6}, {-6, 2, 4, -4, 2, -6.5F},
            {-10, 0.5F, 2, -2.5F, 2.8F, 5}, {-14, 1, 2, -3.5F, 1.8F, 5.5F}, {-13, 1, 2, 3, 4, 9}, {-17, -0.3F, 2.6F, -2.2F, 1.6F, 3.8F}, {-16.4F, -0.5F, 2.6F, -0.6F, 1.1F, 1.9F}, {14, 0.4F, 2, 2.2F, 1.6F, 4.6F}, {13.7F, 0.4F, 2, 0.5F, 0.5F, 2.6F}, {18, 0.6F, 2, 1.6F, 1.6F, 4.8F}, {18, 0.8F, 2, 0.3F, 0.9F, 2.7F}};

    private static void look(ServerPlayer player, float[] v) {
        double yaw = Math.toDegrees(Math.atan2(v[3], -v[5]));
        double pitch = Math.toDegrees(Math.atan2(v[4], Math.hypot(v[3], v[5])));
        player.teleportTo(player.serverLevel(), running.getX() + 0.5 + v[0] + v[3], running.getY() + 0.5 + v[1] + v[4] - 1.62,
                running.getZ() + 0.5 + v[2] + v[5], (float) yaw, (float) pitch);
    }

    static net.minecraft.world.level.block.state.BlockState belt(Direction facing) {
        return WaferTech.CONVEYOR.get().defaultBlockState().setValue(wafertech.logistics.ConveyorBlock.FACING, facing);
    }

    static void port(ServerLevel level, BlockPos controller, boolean input, int x, int y, int z) {
        level.setBlockAndUpdate(controller.offset(x - 1, y - 1, z - 2), (input ? WaferTech.INPUT_PORT : WaferTech.OUTPUT_PORT).get().defaultBlockState());
    }

    private static void prepare(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(5000);
        BlockPos origin = player.blockPosition();
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        // 全部機器照製程順序排成一直線，正面朝南，間隔 6 格；最右邊是蓋到一半的切割機
        java.util.function.IntFunction<BlockPos> slot = i -> origin.offset((i - 4) * 6, 1, -4);
        player.teleportTo(level, origin.getX() + 30.5, origin.getY() + 2, origin.getZ() + 1.5, 180, 12);

        running = slot.apply(6);
        build(level, Machine.WIRE_SAW, running, Direction.SOUTH, Machine.WIRE_SAW.height);
        fill(level, running, new ItemStack(WaferTech.SILICON_INGOT.get(), 16), new ItemStack(WaferTech.CUTTING_FLUID.get(), 16));

        level.setBlockAndUpdate(running.offset(-1, 1, -2), WaferTech.INPUT_PORT.get().defaultBlockState());
        level.setBlockAndUpdate(running.offset(-1, -1, 0), WaferTech.OUTPUT_PORT.get().defaultBlockState());

        BlockPos half = slot.apply(9);
        build(level, Machine.WIRE_SAW, half, Direction.SOUTH, 1);

        BlockPos crystal = slot.apply(5);
        build(level, Machine.CRYSTAL_FURNACE, crystal, Direction.SOUTH, Machine.CRYSTAL_FURNACE.height);
        fill(level, crystal, new ItemStack(WaferTech.POLYSILICON.get(), 32), new ItemStack(WaferTech.SEED_CRYSTAL.get(), 8));

        BlockPos bell = slot.apply(4);
        build(level, Machine.REDUCTION_FURNACE, bell, Direction.SOUTH, Machine.REDUCTION_FURNACE.height);
        fill(level, bell, new ItemStack(WaferTech.TRICHLOROSILANE.get(), 32), new ItemStack(WaferTech.HYDROGEN_CANISTER.get(), 16));

        port(level, running, true, 0, 0, 2);
        port(level, running, false, 1, 0, 0);
        // 箱子 → 輸送帶 → 切割機 → 輸送帶 → 箱子
        level.setBlockAndUpdate(running.offset(-2, -1, 0), belt(Direction.EAST));
        level.setBlockAndUpdate(running.offset(-3, -1, 0), Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(running.offset(0, -1, -3), belt(Direction.NORTH));
        level.setBlockAndUpdate(running.offset(0, -1, -4), belt(Direction.NORTH));
        level.setBlockAndUpdate(running.offset(0, -1, -5), Blocks.CHEST.defaultBlockState());
        if (level.getBlockEntity(running.offset(-3, -1, 0)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(WaferTech.SILICON_INGOT.get(), 8));
            chest.setItem(1, new ItemStack(WaferTech.CUTTING_FLUID.get(), 8));
        }
        if (level.getBlockEntity(running.offset(0, -1, -3)) instanceof wafertech.logistics.ConveyorBlockEntity first) {
            first.handler(Direction.SOUTH).insertItem(0, new ItemStack(WaferTech.SLICED_WAFER.get()), false);
        }
        if (level.getBlockEntity(running.offset(-2, -1, 0)) instanceof wafertech.logistics.ConveyorBlockEntity feed) {
            feed.handler(Direction.WEST).insertItem(0, new ItemStack(WaferTech.SILICON_INGOT.get()), false);
        }
        port(level, crystal, true, 2, 2, 1);
        port(level, crystal, false, 2, 0, 2);
        port(level, crystal, true, 0, 1, 0);
        port(level, crystal, true, 0, 3, 1);
        port(level, crystal, true, 1, 5, 0);
        port(level, bell, true, 0, 1, 1);
        port(level, bell, true, 0, 3, 2);
        port(level, bell, false, 1, 0, 2);
        port(level, bell, true, 2, 2, 0);
        port(level, bell, false, 1, 1, 0);
        BlockPos arc = slot.apply(2);
        build(level, Machine.ARC_FURNACE, arc, Direction.SOUTH, Machine.ARC_FURNACE.height);
        port(level, arc, false, 0, 0, 1);
        port(level, arc, false, 0, 0, 2);
        port(level, arc, true, 0, 2, 0);
        port(level, arc, true, 1, 3, 2);
        port(level, arc, true, 1, 1, 0);
        port(level, arc, true, 2, 1, 1);

        BlockPos tower = slot.apply(3);
        build(level, Machine.CHLORINATION_TOWER, tower, Direction.SOUTH, Machine.CHLORINATION_TOWER.height);
        fill(level, tower, new ItemStack(WaferTech.RAW_SILICON.get(), 32), new ItemStack(WaferTech.HYDROGEN_CHLORIDE.get(), 16));
        port(level, tower, true, 0, 0, 2);
        port(level, tower, false, 2, 1, 0);
        port(level, tower, true, 1, 4, 0);

        BlockPos pond = slot.apply(0);
        build(level, Machine.EVAPORATION_POND, pond, Direction.SOUTH, Machine.EVAPORATION_POND.height);
        port(level, pond, false, 0, 0, 2);
        BlockPos cell = slot.apply(1);
        build(level, Machine.ELECTROLYZER, cell, Direction.SOUTH, Machine.ELECTROLYZER.height);
        fill(level, cell, new ItemStack(WaferTech.SALT.get(), 32), new ItemStack(WaferTech.EMPTY_CANISTER.get(), 32));
        port(level, cell, true, 2, 0, 2);
        port(level, cell, false, 2, 1, 0);
        // 電解槽輸出接口旁的兩個儲罐，另一個裝氫氣
        port(level, cell, false, 0, 1, 1);
        // 輸出接口 → 管線 → 兩個疊起來的儲罐
        BlockPos[] pipes = {cell.offset(-2, 0, -1), cell.offset(-2, -1, -1), cell.offset(-2, -1, 0), cell.offset(-3, -1, 0)};
        for (BlockPos pipe : pipes) {
            level.setBlockAndUpdate(pipe, WaferTech.GAS_PIPE.get().defaultBlockState());
        }
        tank(level, cell.offset(-4, -1, 0), "hydrogen_chloride", 64000);
        tank(level, cell.offset(-4, 0, 0), "hydrogen_chloride", 41000);
        tank(level, cell.offset(-4, -1, 1), "hydrogen", 12000);
        for (BlockPos pipe : pipes) {
            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pipe);
            for (Direction side : Direction.values()) {
                state = state.setValue(wafertech.machine.GasPipeBlock.PROPERTY.get(side), wafertech.machine.GasPipeBlock.connects(level, pipe, side));
            }
            level.setBlockAndUpdate(pipe, state);
            if (level.getBlockEntity(pipe) instanceof wafertech.machine.GasPipeBlockEntity filled) {
                filled.set(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mekanism", "hydrogen_chloride"), 4000);
            }
        }

        BlockPos polisher = slot.apply(7);
        build(level, Machine.POLISHER, polisher, Direction.SOUTH, Machine.POLISHER.height);
        fill(level, polisher, new ItemStack(WaferTech.SLICED_WAFER.get(), 32), new ItemStack(WaferTech.POLISHING_SLURRY.get(), 16));
        port(level, polisher, true, 0, 0, 2);
        port(level, polisher, false, 2, 1, 0);

        BlockPos cleaner = slot.apply(8);
        build(level, Machine.CLEANER, cleaner, Direction.SOUTH, Machine.CLEANER.height);
        fill(level, cleaner, new ItemStack(WaferTech.POLISHED_WAFER.get(), 64), new ItemStack(WaferTech.HYDROGEN_CHLORIDE.get(), 16));
        port(level, cleaner, false, 2, 1, 0);

        GUIS.clear();
        GUIS.addAll(java.util.List.of(pond, cell, arc, tower, bell, crystal, running, polisher, cleaner));
        // 外觀照：每台從左前方、右後方各拍一張（座標相對於運轉中的切割機）
        java.util.List<float[]> views = new java.util.ArrayList<>();
        for (BlockPos at : GUIS) {
            float dx = at.getX() - running.getX();
            views.add(new float[]{dx, 1, 0, -3.5F, 2.2F, 5.5F});
            views.add(new float[]{dx, 1, -1, 4F, 2.5F, -5.5F});
        }
        VIEWS = views.toArray(new float[0][]);
    }

    static void tank(ServerLevel level, BlockPos pos, String gas, long amount) {
        level.setBlockAndUpdate(pos, WaferTech.GAS_TANK.get().defaultBlockState().setValue(wafertech.machine.GasTankBlock.FACING, Direction.SOUTH));
        if (level.getBlockEntity(pos) instanceof wafertech.machine.GasTankBlockEntity tank) {
            tank.set(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mekanism", gas), amount);
        }
    }

    static void fill(ServerLevel level, BlockPos pos, ItemStack material, ItemStack reductant) {
        MachineBlockEntity entity = (MachineBlockEntity) level.getBlockEntity(pos);
        entity.items.setStackInSlot(MachineBlockEntity.MATERIAL, material);
        entity.items.setStackInSlot(MachineBlockEntity.REDUCTANT, reductant);
    }

    static void build(ServerLevel level, Machine machine, BlockPos controller, Direction facing, int layers) {
        for (Machine.Cell cell : machine.cells) {
            if (cell.y() < layers && cell.part() != Machine.Part.CONTROLLER) {
                level.setBlockAndUpdate(cell.at(controller, facing), machine.block(cell.part()).defaultBlockState());
            }
        }
        level.setBlockAndUpdate(controller, machine.block(Machine.Part.CONTROLLER).defaultBlockState().setValue(MachineBlock.FACING, facing));
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), message -> { });
    }
}
