package wafertech.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import wafertech.WaferTech;
import wafertech.machine.Machine;
import wafertech.machine.MachineBlock;
import wafertech.machine.MachineBlockEntity;

/**
 * 蓋機器的幫手：世界裡的投影（這一層要放的方塊會閃、放錯的標紅、其他層淡淡的），
 * 以及準心下方的提示（第幾層、準心那格要放什麼、這一層還缺多少）。
 * 從手冊按「在世界中顯示」時，投影先跟著準心走，按右鍵放下，蹲下空手右鍵取消。
 */
@EventBusSubscriber(modid = WaferTech.ID, value = Dist.CLIENT)
public final class BuildHelper {
    private static Machine planned;
    private static BlockPos anchor;
    private static Direction anchorFacing = Direction.NORTH;

    /** 提示要看的那台：機器、控制器位置、朝向、是不是手冊放下的投影。 */
    private record Target(Machine machine, BlockPos controller, Direction facing, boolean planned) {
    }

    private static Target target;

    private BuildHelper() {
    }

    public static void plan(Machine machine) {
        planned = machine;
        anchor = null;
    }

    public static void cancel() {
        planned = null;
        anchor = null;
    }

    public static Machine planned() {
        return planned;
    }

    /** 還沒放好的最低一層；全部放好回傳 -1。 */
    static int currentLayer(Machine machine, Level level, BlockPos controller, Direction facing) {
        return machine.cells.stream().filter(c -> machine.check(level, controller, facing, c) != Machine.Status.OK)
                .mapToInt(Machine.Cell::y).min().orElse(-1);
    }

    /** 投影還沒放下時跟著準心：準心指的那格上面就是第 1 層，正面朝向玩家。 */
    private static Target floating(Minecraft mc) {
        if (anchor != null) {
            return new Target(planned, anchor, anchorFacing, true);
        }
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos place = hit.getBlockPos().relative(hit.getDirection());
            return new Target(planned, place.above(), mc.player.getDirection().getOpposite(), true);
        }
        return null;
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            target = null;
            return;
        }
        if (planned != null && anchor != null) {
            // 控制器放下去之後，換成控制器自己的投影
            if (mc.level.getBlockState(anchor).getBlock() == WaferTech.CONTROLLERS.get(planned).get()) {
                cancel();
            } else if (mc.player.distanceToSqr(Vec3.atCenterOf(anchor)) > 64 * 64) {
                cancel();
            }
        }
        if (planned != null) {
            target = floating(mc);
            return;
        }
        if (mc.level.getGameTime() % 5 == 0 || target == null || target.planned()) {
            target = nearest(mc);
        }
    }

    /** 附近 10 格內最近、還沒蓋好的控制器。 */
    private static Target nearest(Minecraft mc) {
        BlockPos me = mc.player.blockPosition();
        Target best = null;
        double bestDistance = 100;
        for (int cx = (me.getX() >> 4) - 1; cx <= (me.getX() >> 4) + 1; cx++) {
            for (int cz = (me.getZ() >> 4) - 1; cz <= (me.getZ() >> 4) + 1; cz++) {
                if (!mc.level.hasChunk(cx, cz)) {
                    continue;
                }
                for (BlockEntity entity : mc.level.getChunk(cx, cz).getBlockEntities().values()) {
                    if (entity instanceof MachineBlockEntity machine && !machine.isFormed()) {
                        double distance = entity.getBlockPos().distSqr(me);
                        if (distance < bestDistance) {
                            bestDistance = distance;
                            best = new Target(machine.machine, entity.getBlockPos(), entity.getBlockState().getValue(MachineBlock.FACING), false);
                        }
                    }
                }
            }
        }
        return best;
    }

    @SubscribeEvent
    static void use(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (planned == null || !event.isUseItem() || mc.player == null) {
            return;
        }
        if (mc.player.isShiftKeyDown() && mc.player.getMainHandItem().isEmpty()) {
            cancel();
            mc.player.displayClientMessage(Component.translatable("hud.wafertech.cancelled"), true);
            event.setCanceled(true);
            event.setSwingHand(false);
            return;
        }
        if (anchor == null) {
            Target here = floating(mc);
            if (here != null) {
                anchor = here.controller();
                anchorFacing = here.facing();
                mc.player.displayClientMessage(Component.translatable("hud.wafertech.placed"), true);
            }
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    @SubscribeEvent
    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || planned == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Target here = floating(mc);
        if (here == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        pose.pushPose();
        pose.translate(here.controller().getX() - camera.x, here.controller().getY() - camera.y, here.controller().getZ() - camera.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float time = mc.level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        ghost(here.machine(), mc.level, here.controller(), here.facing(), pose, buffers, time);
        buffers.endBatch();
        pose.popPose();
    }

    /** 畫投影；pose 的原點在控制器。 */
    static void ghost(Machine machine, Level level, BlockPos controller, Direction facing, PoseStack pose, MultiBufferSource buffers, float time) {
        int layer = currentLayer(machine, level, controller, facing);
        ShapePainter p = new ShapePainter(pose, buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS)), LightTexture.FULL_BRIGHT);
        int pulse = 0x70 + (int) (0x50 * (0.5F + 0.5F * Math.sin(time * 0.2F)));
        for (Machine.Cell cell : machine.cells) {
            Machine.Status status = machine.check(level, controller, facing, cell);
            if (status == Machine.Status.OK) {
                continue;
            }
            BlockPos o = cell.at(BlockPos.ZERO, facing);
            if (status == Machine.Status.WRONG) {
                p.color = 0x90FF3030;
                p.box(ShapePainter.vanilla("white_concrete"), o.getX() - 0.01F, o.getY() - 0.01F, o.getZ() - 0.01F, o.getX() + 1.01F, o.getY() + 1.01F, o.getZ() + 1.01F);
                continue;
            }
            boolean now = cell.y() == layer;
            float inset = now ? 0.08F : 0.2F;
            p.color = now ? pulse << 24 | 0xFFFFFF : 0x30FFFFFF;
            p.box(MachineRenderer.sprite(machine, cell.part()), o.getX() + inset, o.getY() + inset, o.getZ() + inset,
                    o.getX() + 1 - inset, o.getY() + 1 - inset, o.getZ() + 1 - inset);
        }
        p.color = 0xFFFFFFFF;
    }

    // ---------- 準心下方的提示 ----------

    @EventBusSubscriber(modid = WaferTech.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Layers {
        @SubscribeEvent
        static void register(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.CROSSHAIR, ResourceLocation.fromNamespaceAndPath(WaferTech.ID, "build_hud"), BuildHelper::hud);
        }
    }

    private static void hud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Target t = target;
        if (t == null || mc.level == null || mc.options.hideGui || mc.screen != null) {
            return;
        }
        Machine machine = t.machine();
        Level level = mc.level;
        int layer = currentLayer(machine, level, t.controller(), t.facing());
        if (layer < 0 && !t.planned()) {
            return;
        }
        var font = mc.font;
        int cx = g.guiWidth() / 2;
        // 放在畫面最上方，不擋準心前面的視線
        int y = 8;

        // 第一行：機器名稱和第幾層
        Component title = layer < 0 ? Component.translatable("hud.wafertech.complete", Component.translatable("container.wafertech." + machine.id))
                : Component.translatable("hud.wafertech.layer", Component.translatable("container.wafertech." + machine.id), layer + 1, machine.height);
        g.drawString(font, title, cx - font.width(title) / 2, y, 0xFFFFFFFF, true);
        y += 12;

        // 準心那格
        Component hint = null;
        int hintColor = 0xFFFFE070;
        ItemStack hintIcon = ItemStack.EMPTY;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            for (Machine.Cell cell : machine.cells) {
                BlockPos at = cell.at(t.controller(), t.facing());
                Machine.Status status = machine.check(level, t.controller(), t.facing(), cell);
                if (at.equals(hit.getBlockPos()) && status == Machine.Status.WRONG) {
                    hint = cell.part() == Machine.Part.EMPTY ? Component.translatable("hud.wafertech.clear")
                            : Component.translatable("hud.wafertech.wrong", machine.icon(cell.part()).getHoverName());
                    hintColor = 0xFFFF6050;
                    hintIcon = machine.icon(cell.part());
                    break;
                }
                if (at.equals(hit.getBlockPos().relative(hit.getDirection())) && status == Machine.Status.MISSING) {
                    ItemStack need = machine.icon(cell.part());
                    boolean holding = mc.player.getMainHandItem().is(need.getItem());
                    hint = Component.translatable(holding ? "hud.wafertech.here_ok" : "hud.wafertech.here", need.getHoverName());
                    hintColor = holding ? 0xFF70FF70 : 0xFFFFE070;
                    hintIcon = need;
                    break;
                }
            }
        }
        if (hint != null) {
            int w = font.width(hint) + 20;
            g.renderItem(hintIcon, cx - w / 2, y - 4);
            g.drawString(font, hint, cx - w / 2 + 20, y, hintColor, true);
            y += 18;
        }

        // 這一層還缺的（按住 Shift 看整台還缺的）
        boolean all = Screen.hasShiftDown();
        Map<Item, Integer> missing = new LinkedHashMap<>();
        int wrong = 0;
        for (Machine.Cell cell : machine.cells) {
            Machine.Status status = machine.check(level, t.controller(), t.facing(), cell);
            if (status == Machine.Status.WRONG) {
                wrong++;
            } else if (status == Machine.Status.MISSING && (all || cell.y() == layer)) {
                missing.merge(machine.icon(cell.part()).getItem(), 1, Integer::sum);
            }
        }
        if (!missing.isEmpty()) {
            Component label = Component.translatable(all ? "hud.wafertech.need_all" : "hud.wafertech.need_layer");
            int w = font.width(label) + 4 + missing.size() * 30;
            int x = cx - w / 2;
            g.fill(x - 3, y - 3, x + w + 3, y + 19, 0x80000000);
            g.drawString(font, label, x, y + 4, 0xFFE0E0E0, true);
            x += font.width(label) + 4;
            for (var entry : missing.entrySet()) {
                ItemStack stack = new ItemStack(entry.getKey());
                if (mc.player.getMainHandItem().is(entry.getKey())) {
                    g.fill(x - 1, y - 1, x + 17, y + 17, 0x8040C040);
                }
                g.renderItem(stack, x, y);
                g.drawString(font, "×" + entry.getValue(), x + 16, y + 8, 0xFFFFFFFF, true);
                x += 30;
            }
            y += 24;
        }
        if (wrong > 0) {
            Component text = Component.translatable("hud.wafertech.wrong_count", wrong);
            g.drawString(font, text, cx - font.width(text) / 2, y, 0xFFFF6050, true);
            y += 11;
        }
        Component tip = Component.translatable(t.planned() && anchor == null ? "hud.wafertech.tip_place" : t.planned() ? "hud.wafertech.tip_cancel" : "hud.wafertech.tip_shift");
        if (!(all && !t.planned())) {
            g.drawString(font, tip, cx - font.width(tip) / 2, y, 0xFFA0A0A0, true);
        }
    }
}
