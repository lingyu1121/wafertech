package wafertech.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import wafertech.machine.Machine;
import wafertech.machine.MachineBlock;

/** 在介面上用真的方塊模型畫出機器的結構，給手冊的蓋法頁和演示畫面共用。 */
final class StructureView {
    private StructureView() {
    }

    /** 這一層的方塊照放的順序（由後往前、由左往右）。 */
    static List<Machine.Cell> order(Machine machine, int layer) {
        return machine.cells.stream().filter(c -> c.y() == layer && c.part() != Machine.Part.EMPTY).toList();
    }

    /**
     * 畫出第 0 層到 layer 層。shown 是 layer 這一層已經放了幾塊（-1 是全部），
     * fall 是最新那一塊還在半空中的高度（0 是落地）。
     */
    static void render(GuiGraphics g, Machine machine, int layer, int shown, float fall, float yaw, float x, float y, float zoom) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 150);
        pose.scale(zoom, -zoom, zoom);
        pose.mulPose(Axis.XP.rotationDegrees(25));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-1.5F, -machine.height / 2F, -1.5F);
        Lighting.setupFor3DItems();
        var buffers = g.bufferSource();
        var blocks = Minecraft.getInstance().getBlockRenderer();
        ShapePainter marks = new ShapePainter(pose, buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS)), LightTexture.FULL_BRIGHT);
        List<Machine.Cell> current = order(machine, layer);
        for (Machine.Cell cell : machine.cells) {
            if (cell.y() > layer || cell.part() == Machine.Part.EMPTY) {
                continue;
            }
            float lift = 0;
            if (cell.y() == layer && shown >= 0) {
                int index = current.indexOf(cell);
                if (index >= shown) {
                    continue;
                }
                if (index == shown - 1) {
                    lift = fall;
                }
            }
            if (cell.part() == Machine.Part.WATER) {
                marks.color = 0xC03F76E4;
                marks.box(ShapePainter.vanilla("water_still"), cell.x(), cell.y() + lift, cell.z(), cell.x() + 1, cell.y() + lift + 0.9F, cell.z() + 1);
                marks.color = 0xFFFFFFFF;
                continue;
            }
            pose.pushPose();
            pose.translate(cell.x(), cell.y() + lift, cell.z());
            BlockState state = machine.block(cell.part()).defaultBlockState();
            if (state.hasProperty(MachineBlock.FACING)) {
                state = state.setValue(MachineBlock.FACING, Direction.SOUTH);
            }
            blocks.renderSingleBlock(state, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        // 這一層的外框和正面的橘線
        TextureAtlasSprite paint = Cabinet.paint();
        marks.color = 0xFFE07A20;
        float t = 0.04F;
        for (float h : new float[]{layer, layer + 1}) {
            marks.box(paint, -t, h - t, -t, 3 + t, h + t, t);
            marks.box(paint, -t, h - t, 3 - t, 3 + t, h + t, 3 + t);
            marks.box(paint, -t, h - t, -t, t, h + t, 3 + t);
            marks.box(paint, 3 - t, h - t, -t, 3 + t, h + t, 3 + t);
        }
        marks.box(paint, 0, -0.03F, 3.15F, 3, 0, 3.35F);
        marks.color = 0xFFFFFFFF;
        g.flush();
        pose.popPose();
    }

    /** 蓋好的機器（成形後的模型），lit 時會動。 */
    static void formed(GuiGraphics g, Machine machine, float time, boolean lit, float yaw, float x, float y, float zoom) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 150);
        pose.scale(zoom, -zoom, zoom);
        pose.mulPose(Axis.XP.rotationDegrees(22));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        float middle = machine.height > 4 ? 2.9F : machine.height > 3 ? 1.8F : 1.4F;
        pose.translate(0, -middle, 0);
        Lighting.setupFor3DItems();
        MachineRenderer.renderMachine(machine, pose, g.bufferSource(), time, lit, 0, LightTexture.FULL_BRIGHT, 1, true);
        g.flush();
        pose.popPose();
    }
}
