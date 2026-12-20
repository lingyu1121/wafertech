package wafertech.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import wafertech.machine.Gas;
import wafertech.machine.GasTankBlock;
import wafertech.machine.GasTankBlockEntity;

/** 儲罐正面窗裡的氣體柱、刻度和玻璃。外殼是方塊模型。 */
public class GasTankRenderer implements BlockEntityRenderer<GasTankBlockEntity> {
    private static final float PX = 1 / 16F;
    private static final float X0 = 5 * PX;
    private static final float X1 = 11 * PX;
    private static final float Y0 = 3 * PX;
    private static final float Y1 = 11 * PX;

    public GasTankRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(GasTankBlockEntity tank, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - tank.getBlockState().getValue(GasTankBlock.FACING).toYRot()));
        pose.translate(-0.5, 0, -0.5);
        TextureAtlasSprite paint = Cabinet.paint();
        ShapePainter p = new ShapePainter(pose, buffers.getBuffer(RenderType.entitySolid(InventoryMenu.BLOCK_ATLAS)), light);
        float fill = tank.fill();
        if (fill > 0) {
            // 氣體表面輕輕起伏
            float time = tank.getLevel() == null ? 0 : (tank.getLevel().getGameTime() + partialTick);
            float wave = fill < 0.999F ? Mth.sin(time * 0.15F) * 0.15F * PX : 0;
            float top = Math.min(Y1, Y0 + Math.max(PX * 0.5F, fill * (Y1 - Y0)) + wave);
            p.color = Gas.color(tank.gas());
            p.box(paint, X0, Y0, 1.88F * PX, X1, top, 1.95F * PX);
            // 表面亮一點的那條
            p.color = 0xFFFFFFFF;
            p.box(paint, X0, top - 0.25F * PX, 1.85F * PX, X1, top, 1.88F * PX);
        }
        // 刻度：每四分之一一條
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        p.color = 0xFFFFFFFF;
        for (int i = 1; i < 4; i++) {
            float y = Y0 + i * (Y1 - Y0) / 4;
            p.box(dark, X1 - 1.6F * PX, y - 0.15F * PX, 1.7F * PX, X1, y + 0.15F * PX, 1.8F * PX);
        }
        ShapePainter glass = new ShapePainter(pose, buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS)), light);
        glass.color = 0x38406078;
        glass.box(paint, X0, Y0, 1.2F * PX, X1, Y1, 1.25F * PX);
        pose.popPose();
    }
}
