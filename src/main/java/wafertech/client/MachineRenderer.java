package wafertech.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import wafertech.WaferTech;
import wafertech.machine.Machine;
import wafertech.machine.MachineBlock;
import wafertech.machine.MachineBlockEntity;

/** 成形後畫出整台機器；還沒成形時，投影出目前這一層缺少的方塊。 */
public class MachineRenderer implements BlockEntityRenderer<MachineBlockEntity> {
    public MachineRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MachineBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = entity.getLevel();
        Direction facing = entity.getBlockState().getValue(MachineBlock.FACING);
        if (!entity.isFormed()) {
            renderProjection(entity.machine, level, entity.getBlockPos(), facing, pose, buffers);
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(0, -1, -1);
        boolean frontLeft = false;
        boolean frontRight = false;
        boolean left = false;
        for (Machine.Cell cell : entity.machine.cells) {
            BlockState state = level.getBlockState(cell.at(entity.getBlockPos(), facing));
            if (state.is(WaferTech.INPUT_PORT) || state.is(WaferTech.OUTPUT_PORT)) {
                renderPort(entity.machine, pose, buffers, cell, state.is(WaferTech.INPUT_PORT), light, level, cell.at(entity.getBlockPos(), facing), facing);
                if (cell.y() < 2) {
                    frontLeft |= cell.x() == 0 && cell.z() == 2;
                    frontRight |= cell.x() == 2 && cell.z() == 2;
                }
            }
        }
        // 被接口占用的位置就不放操作台和鋼瓶，避免重疊
        int consoleSide = !frontRight ? 1 : !frontLeft ? -1 : 0;
        boolean lit = entity.getBlockState().getValue(MachineBlock.LIT);
        float time = (level.getGameTime() % 24000) + partialTick;
        renderMachine(entity.machine, pose, buffers, time, lit, entity.slideDoor(time, !lit), light, consoleSide, consoleSide == 1 && !frontLeft);
        pose.popPose();
    }

    /** 以底部中心為原點畫整台機器，正面朝 +z。手冊的插圖也用這個。 */
    static void renderMachine(Machine machine, PoseStack pose, MultiBufferSource buffers, float time, boolean lit, float open, int light, int consoleSide, boolean leftFree) {
        pose.pushPose();
        fitCabinet(pose);
        ShapePainter p = painter(pose, buffers, light);
        switch (machine) {
            case EVAPORATION_POND -> EvaporationPondModel.draw(p, time, lit);
            case ELECTROLYZER -> ElectrolyzerModel.draw(p, time, lit, leftFree);
            case ARC_FURNACE -> ArcFurnaceModel.draw(p, time, lit);
            case CHLORINATION_TOWER -> ChlorinationTowerModel.draw(p, time, lit, leftFree);
            case REDUCTION_FURNACE -> ReductionFurnaceModel.draw(p, time, lit, leftFree);
            case CRYSTAL_FURNACE -> CrystalFurnaceModel.draw(p, time, lit, leftFree);
            case WIRE_SAW -> WireSawModel.draw(p, pose, time, lit, open);
            case POLISHER -> PolisherModel.draw(p, pose, time, lit);
            case CLEANER -> CleanerModel.draw(p, pose, time, lit);
        }
        statusLamps(machine, painter(pose, buffers, light), lit, consoleSide);
        pose.popPose();
        if (consoleSide != 0) {
            pose.pushPose();
            pose.translate(0, 0, 0.1F);
            console(painter(pose, buffers, light), pose, lit, consoleSide);
            pose.popPose();
        }
        pose.pushPose();
        fitCabinet(pose);
        ShapePainter glass = new ShapePainter(pose, buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS)), light);
        switch (machine) {
            case ELECTROLYZER -> ElectrolyzerModel.glass(glass);
            case ARC_FURNACE -> ArcFurnaceModel.glass(glass);
            case CHLORINATION_TOWER -> ChlorinationTowerModel.glass(glass);
            case REDUCTION_FURNACE -> ReductionFurnaceModel.glass(glass);
            case CRYSTAL_FURNACE -> CrystalFurnaceModel.glass(glass);
            case WIRE_SAW -> WireSawModel.glass(glass, open);
            case POLISHER -> PolisherModel.glass(glass);
            case CLEANER -> CleanerModel.glass(glass, time, lit);
        }
        pose.popPose();
    }

    /** 讓機櫃的兩側和背面貼齊方塊邊界，外面的輸送帶才不會留縫。 */
    private static void fitCabinet(PoseStack pose) {
        pose.translate(0, 0, -0.0185F);
        pose.scale(1.06F, 1, 1.086F);
    }

    private static ShapePainter painter(PoseStack pose, MultiBufferSource buffers, int light) {
        return new ShapePainter(pose, buffers.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS)), light);
    }

    /** 操作台與三色警示燈，每台機器共用。 */
    private static void console(ShapePainter p, PoseStack pose, boolean lit, int side) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        int light = p.light;
        float cx = 0.98F * side;
        p.lathe(ShapePainter.mod("dark_steel"), cx, 1.0F, 0.15F, 0.16F, 0.2F, 0.15F, 0.22F, 0.06F, 0.8F, 0.05F);
        pose.pushPose();
        pose.translate(cx, 0.98F, 1.06F);
        pose.mulPose(Axis.YP.rotationDegrees(18 * side));
        pose.mulPose(Axis.XP.rotationDegrees(-20));
        ShapePainter screen = new ShapePainter(pose, p.out, light);
        screen.box(steel, -0.3F, -0.28F, -0.08F, 0.3F, 0.28F, 0.03F);
        screen.fit = true;
        screen.box(ShapePainter.mod("console_screen"), -0.28F, -0.26F, 0.03F, 0.28F, 0.26F, 0.04F);
        pose.popPose();
    }

    /** 三色警示燈：立在機櫃頂面正面的角落（操作台那一側），綠=運轉、黃=待機。 */
    private static void statusLamps(Machine machine, ShapePainter p, boolean lit, int consoleSide) {
        int light = p.light;
        float x = consoleSide == -1 ? -1.27F : 1.27F;
        float z = 0.68F;
        float top = wafertech.machine.Footprint.baseTop(machine);
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        p.lathe(ShapePainter.mod("dark_steel"), x, z, top, 0.06F, top + 0.03F, 0.06F, top + 0.03F, 0);
        p.lathe(steel, x, z, top, 0.02F, top + 0.3F, 0.02F);
        TextureAtlasSprite lamp = ShapePainter.vanilla("white_concrete");
        int[] on = {0xFF55D860, 0xFFFFB52E, 0xFFE04436};
        int[] off = {0xFF2B5A30, 0xFF6B5020, 0xFF5E2520};
        for (int i = 0; i < 3; i++) {
            boolean active = i == (lit ? 0 : 1);
            p.color = active ? on[i] : off[i];
            p.light = active ? LightTexture.FULL_BRIGHT : light;
            float y = top + 0.3F + i * 0.085F;
            p.lathe(lamp, x, z, y, 0.045F, y + 0.075F, 0.045F, y + 0.08F, 0);
        }
        p.color = 0xFFFFFFFF;
        p.light = light;
        p.lathe(steel, x, z, top + 0.555F, 0.03F, top + 0.575F, 0.03F, top + 0.58F, 0);
    }
    /** 接口成形後是嵌在機身上的方形面板，跟外殼切齊，沒有管子。綠色是輸入、黃色是輸出。 */
    private static void renderPort(Machine machine, PoseStack pose, MultiBufferSource buffers, Machine.Cell cell, boolean input, int light, Level level, BlockPos at, Direction facing) {
        int x = cell.x() - 1;
        int y = cell.y();
        int z = cell.z() - 1;
        Hatch hatch = new Hatch(pose, buffers, light, ShapePainter.mod(input ? "input_port" : "output_port"));
        // 機櫃都是平面：露在外面的每一面都放，從哪一邊接都行
        Face f = face(machine, y);
        float middle = (f.back + f.front) / 2;
        float half = (f.front - f.back) / 2;
        if (x != 0) {
            Direction side = x > 0 ? facing.getCounterClockWise() : facing.getClockWise();
            float plane = f.x + x * (f.half + 0.01F);
            if (belt(level, at, side)) {
                mouth(pose, buffers, light, input, plane, y, z, x * 90, Math.abs(x * 1.5F - plane));
            } else {
                hatch.draw(plane, f.height, middle + z * half * 0.6F, x * 90, 0, f.size, 0.06F);
            }
        }
        if (z == -1) {
            if (belt(level, at, facing.getOpposite())) {
                mouth(pose, buffers, light, input, x, y, f.back - 0.01F, 180, Math.abs(-1.5F - f.back));
            } else {
                hatch.draw(f.x + x * f.half * 0.64F, f.height, f.back - 0.01F, 180, 0, f.size, 0.06F);
            }
        } else if (z == 1 && f.frontPorts) {
            if (belt(level, at, facing)) {
                mouth(pose, buffers, light, input, x, y, f.front + 0.012F, 0, Math.abs(1.5F - f.front));
            } else {
                hatch.draw(f.x + x * f.half * 0.64F, f.height, f.front + 0.012F, 0, 0, f.size, 0.06F);
            }
        } else if (x == 0 && z == 0 && f.roof > 0) {
            hatch.draw(f.x, f.roof + 0.005F, middle, 0, 90, 0.5F, 0.06F);
        }
    }

    /** 接口那一面旁邊有沒有接輸送帶。 */
    private static boolean belt(Level level, BlockPos port, Direction side) {
        return level != null && level.getBlockState(port.relative(side)).getBlock() instanceof wafertech.logistics.ConveyorBlock;
    }

    /**
     * 接了輸送帶的接口：機身上開一個跟輸送帶一樣高的送料口（框是綠色＝輸入、橘色＝輸出），
     * 再伸出一段滑槽，一路接到輸送帶上，看起來就是輸送帶送進機器裡。
     * 座標：(a, b) 是這一面上送料口中心的水平位置，y 是這一層的底，reach 是機身到方塊邊緣的距離。
     */
    private static void mouth(PoseStack pose, MultiBufferSource buffers, int light, boolean input, float a, int y, float b, float yaw, float reach) {
        pose.pushPose();
        if (yaw == 0 || yaw == 180) {
            pose.translate(a, y, b);
        } else {
            pose.translate(a, y, b);
        }
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        ShapePainter p = painter(pose, buffers, light);
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite paint = ShapePainter.vanilla("white_concrete");
        float belt = 7 / 16F;
        // 彩色外框
        p.color = input ? 0xFF40C86E : 0xFFF0A02C;
        p.box(paint, -0.44F, 0.24F, -0.02F, 0.44F, 0.74F, 0.012F);
        // 黑色的開口（往機身裡凹）
        p.color = 0xFF16191B;
        p.box(dark, -0.37F, belt - 0.02F, -0.06F, 0.37F, 0.67F, 0.016F);
        // 開口上緣的擋簾
        p.color = 0xFF3A4044;
        for (int i = 0; i < 6; i++) {
            float sx = -0.35F + i * 0.12F;
            p.box(dark, sx, belt + 0.06F, 0.012F, sx + 0.1F, 0.66F, 0.02F);
        }
        p.color = 0xFFFFFFFF;
        // 滑槽：底板和兩側的欄杆，從機身一直伸到方塊邊緣
        float out = Math.max(0.02F, reach);
        p.box(steel, -0.4F, belt - 0.06F, 0, 0.4F, belt - 0.01F, out);
        p.box(steel, -0.44F, belt - 0.06F, 0, -0.4F, belt + 0.1F, out);
        p.box(steel, 0.4F, belt - 0.06F, 0, 0.44F, belt + 0.1F, out);
        pose.popPose();
    }
    /** 某一層接口所在的那段機身：中心、半寬、背面、正面、接口高度（都已換算成方塊座標）。 */
    private record Face(float x, float half, float back, float front, float height, boolean frontPorts, float roof, float size) {
    }

    private static Face face(float x0, float z0, float x1, float z1, float height, boolean frontPorts, float roof, float size) {
        return new Face((x0 + x1) / 2 * 1.06F, (x1 - x0) / 2 * 1.06F, z0 * 1.086F - 0.0185F, z1 * 1.086F - 0.0185F, height, frontPorts, roof, size);
    }

    private static Face face(Machine machine, int y) {
        float[] heights = switch (machine) {
            case EVAPORATION_POND -> new float[]{0.55F, 1.45F};
            case ELECTROLYZER -> new float[]{0.55F, 1.3F, 2.55F};
            case ARC_FURNACE -> new float[]{0.55F, 1.25F, 1.85F, 2.62F};
            case CHLORINATION_TOWER -> new float[]{0.55F, 1.3F, 1.95F, 2.6F, 3.95F, 4.95F};
            case REDUCTION_FURNACE -> new float[]{0.55F, 1.3F, 2.05F, 2.8F};
            case CRYSTAL_FURNACE -> new float[]{0.55F, 1.3F, 1.95F, 2.9F, 4.25F, 5.0F};
            case WIRE_SAW, POLISHER -> new float[]{0.53F, 1.25F, 1.84F};
            case CLEANER -> new float[]{0.53F, 1.25F, 2.3F};
        };
        if (machine == Machine.ARC_FURNACE && y == 3) {
            return face(-ArcFurnaceModel.HOOD, ArcFurnaceModel.HOOD_BACK, ArcFurnaceModel.HOOD, ArcFurnaceModel.HOOD_FRONT, heights[y], true, ArcFurnaceModel.HOOD_TOP, 0.46F);
        }
        if (machine == Machine.CRYSTAL_FURNACE && y == 3) {
            return face(-CrystalFurnaceModel.UPPER, CrystalFurnaceModel.UPPER_BACK, CrystalFurnaceModel.UPPER, CrystalFurnaceModel.UPPER_FRONT, heights[y], true, -1, 0.46F);
        }
        if (machine == Machine.CRYSTAL_FURNACE && y > 3) {
            float axis = CrystalFurnaceModel.axis();
            float r = CrystalFurnaceModel.TOWER;
            float z = CrystalFurnaceModel.TOWER_Z;
            return face(axis - r, z - r, axis + r, z + r, heights[y], true, CrystalFurnaceModel.TOWER_TOP, 0.3F);
        }
        if (machine == Machine.ELECTROLYZER && y == 2) {
            return face(-ElectrolyzerModel.DECK, ElectrolyzerModel.DECK_BACK, ElectrolyzerModel.DECK, ElectrolyzerModel.DECK_FRONT, heights[y], true, -1, 0.46F);
        }
        if (machine == Machine.CHLORINATION_TOWER && y == 3) {
            return face(-ChlorinationTowerModel.DECK, ChlorinationTowerModel.DECK_BACK, ChlorinationTowerModel.DECK, ChlorinationTowerModel.DECK_FRONT, heights[y], true, -1, 0.46F);
        }
        if (machine == Machine.CHLORINATION_TOWER && y > 3) {
            float r = ChlorinationTowerModel.TOWER;
            float x = ChlorinationTowerModel.TOWER_X;
            float z = ChlorinationTowerModel.TOWER_Z;
            return face(x - r, z - r, x + r, z + r, heights[y], true, -1, 0.3F);
        }
        float roof = machine == Machine.REDUCTION_FURNACE ? ReductionFurnaceModel.TOP : -1;
        return face(Cabinet.LEFT, Cabinet.BACK, Cabinet.RIGHT, Cabinet.FRONT, heights[y], y == 0, roof, 0.46F);
    }

    private record Hatch(PoseStack pose, MultiBufferSource buffers, int light, TextureAtlasSprite face) {
        /** 座標是面板正面的中心；yaw 是朝向，tilt 是往上仰的角度，depth 是埋進機身的厚度。 */
        void draw(float x, float y, float z, float yaw, float tilt, float size, float depth) {
            pose.pushPose();
            pose.translate(x, y, z);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.mulPose(Axis.XP.rotationDegrees(-tilt));
            ShapePainter p = painter(pose, buffers, light);
            float h = size / 2;
            p.box(ShapePainter.mod("steel_plate"), -h, -h, -depth, h, h, 0);
            p.fit = true;
            p.box(face, -h, -h, 0, h, h, 0.004F);
            pose.popPose();
        }
    }

    private static void renderProjection(Machine machine, Level level, BlockPos pos, Direction facing, PoseStack pose, MultiBufferSource buffers) {
        BuildHelper.ghost(machine, level, pos, facing, pose, buffers, level.getGameTime());
    }

    /** 零件從正面看的材質。 */
    static TextureAtlasSprite sprite(Machine machine, Machine.Part part) {
        if (part == Machine.Part.WATER) {
            return ShapePainter.vanilla("water_still");
        }
        return ShapePainter.mod(switch (part) {
            case CONTROLLER -> switch (machine) {
                // 路徑太長 Windows 存不了，這三台的正面材質用短名字
                case EVAPORATION_POND -> "pond_front";
                case ELECTROLYZER -> "cell_front";
                case CHLORINATION_TOWER -> "tower_front";
                default -> machine.id + "_front";
            };
            case CRUCIBLE -> "crucible";
            case GLASS -> "reinforced_glass";
            case ELECTRODE -> "electrode_side";
            case BELL_PANEL -> "bell_panel";
            case HEATER -> "heater";
            case PULLER_HEAD -> "crystal_puller_head";
            case WIRE_ROLLER -> "wire_roller";
            case DIAMOND_WIRE -> "diamond_wire";
            case TRAY -> "distillation_tray";
            case POLISHING_PAD -> "polishing_pad";
            case CLEANING_TANK -> "cleaning_tank";
            default -> "machine_casing";
        });
    }

    @Override
    public AABB getRenderBoundingBox(MachineBlockEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(entity.machine.height);
    }

    @EventBusSubscriber(modid = WaferTech.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static class Registration {
        @SubscribeEvent
        static void register(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(WaferTech.MACHINE_ENTITY.get(), MachineRenderer::new);
            event.registerBlockEntityRenderer(WaferTech.CONVEYOR_ENTITY.get(), ConveyorRenderer::new);
            event.registerBlockEntityRenderer(WaferTech.GAS_TANK_ENTITY.get(), GasTankRenderer::new);
            event.registerBlockEntityRenderer(WaferTech.GAS_PIPE_ENTITY.get(), GasPipeRenderer::new);
        }
    }
}
