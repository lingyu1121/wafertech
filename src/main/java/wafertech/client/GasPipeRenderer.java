package wafertech.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import wafertech.machine.Gas;
import wafertech.machine.GasPipeBlock;
import wafertech.machine.GasPipeBlockEntity;

/** 玻璃管裡的氣體：照種類上色，越滿越濃。玻璃本身是方塊模型。 */
public class GasPipeRenderer implements BlockEntityRenderer<GasPipeBlockEntity> {
    private static final float PX = 1 / 16F;
    private static final float LOW = 6.4F * PX;
    private static final float HIGH = 9.6F * PX;

    public GasPipeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(GasPipeBlockEntity pipe, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (pipe.gas() == null || pipe.amount() <= 0) {
            return;
        }
        int alpha = (int) (110 + 120 * Math.min(1, pipe.fill() * 2));
        ShapePainter p = new ShapePainter(pose, buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS)), light);
        p.color = (alpha << 24) | (Gas.color(pipe.gas()) & 0xFFFFFF);
        TextureAtlasSprite paint = Cabinet.paint();
        BlockState state = pipe.getBlockState();
        p.box(paint, LOW, LOW, LOW, HIGH, HIGH, HIGH);
        for (Direction side : Direction.values()) {
            if (!state.getValue(GasPipeBlock.PROPERTY.get(side))) {
                continue;
            }
            // 從中間那塊一路畫到接頭內側
            float x0 = side == Direction.WEST ? 0.6F * PX : side == Direction.EAST ? HIGH : LOW;
            float x1 = side == Direction.WEST ? LOW : side == Direction.EAST ? 1 - 0.6F * PX : HIGH;
            float y0 = side == Direction.DOWN ? 0.6F * PX : side == Direction.UP ? HIGH : LOW;
            float y1 = side == Direction.DOWN ? LOW : side == Direction.UP ? 1 - 0.6F * PX : HIGH;
            float z0 = side == Direction.NORTH ? 0.6F * PX : side == Direction.SOUTH ? HIGH : LOW;
            float z1 = side == Direction.NORTH ? LOW : side == Direction.SOUTH ? 1 - 0.6F * PX : HIGH;
            p.box(paint, x0, y0, z0, x1, y1, z1);
        }
    }
}
