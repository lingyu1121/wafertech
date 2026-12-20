package wafertech.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import wafertech.logistics.ConveyorBlockEntity;

/** 畫出輸送帶上的東西：一般物品平躺，方塊縮小立著。 */
public class ConveyorRenderer implements BlockEntityRenderer<ConveyorBlockEntity> {
    private static final float SURFACE = 6 / 16F;
    private final ItemRenderer items;

    public ConveyorRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(ConveyorBlockEntity belt, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction facing = belt.facing();
        Direction across = facing.getClockWise();
        int seed = 0;
        for (ConveyorBlockEntity.Carried carried : belt.items) {
            float along = Mth.lerp(partialTick, carried.prev, carried.pos) - 0.5F;
            float side = Mth.lerp(partialTick, carried.prevSide, carried.side);
            pose.pushPose();
            pose.translate(0.5F + facing.getStepX() * along + across.getStepX() * side, SURFACE, 0.5F + facing.getStepZ() * along + across.getStepZ() * side);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            BakedModel model = items.getModel(carried.stack, belt.getLevel(), null, seed++);
            if (model.isGui3d()) {
                pose.translate(0, 0.135F, 0);
                pose.scale(0.5F, 0.5F, 0.5F);
            } else {
                pose.translate(0, 0.015F, 0);
                pose.mulPose(Axis.XP.rotationDegrees(90));
                pose.scale(0.8F, 0.8F, 0.8F);
            }
            items.render(carried.stack, ItemDisplayContext.FIXED, false, pose, buffers, light, overlay, model);
            pose.popPose();
        }
    }
}