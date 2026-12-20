package wafertech.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Vector3f;

/**
 * 拋光機：白色機櫃，隔著玻璃看得到轉動的拋光盤、壓著晶圓來回擺的研磨頭、
 * 滴拋光液的噴嘴和修整盤。右邊的小窗是拋光液槽，運轉時液面慢慢下降。
 */
final class PolisherModel {
    private static final int WHITE = 0xFFE4E8EA;
    private static final int BLUE = 0xFF2F6CA8;
    private static final int SLURRY = 0xFFE8E4D8;
    private static final int PAD = 0xFFD9C89C;
    private static final float FRONT = 0.8F;
    private static final float PLATEN_X = -0.2F;
    private static final float PLATEN_Z = -0.08F;
    private static final float PLATEN_Y = 1.0F;
    private static final float PLATEN_R = 0.5F;
    private static final float PAD_TOP = PLATEN_Y + 0.025F;
    private static final int CYCLE = 200;

    private PolisherModel() {
    }

    static void draw(ShapePainter p, PoseStack pose, float time, boolean lit) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite paint = Cabinet.paint();

        Cabinet.plinth(p);
        // 機櫃：正面留拋光腔的大窗和右邊的拋光液小窗
        p.color = WHITE;
        p.cabinet(paint, -1.4F, -1.35F, 1.4F, FRONT, 0.25F, 2.35F, 0.2F, true);
        front(p, paint, -1.2F, 0.25F, -1.0F, 2.35F);
        front(p, paint, -1.0F, 0.25F, 0.6F, 0.82F);
        front(p, paint, -1.0F, 1.98F, 0.6F, 2.35F);
        front(p, paint, 0.6F, 0.25F, 0.74F, 2.35F);
        front(p, paint, 1.1F, 0.25F, 1.2F, 2.35F);
        front(p, paint, 0.74F, 0.25F, 1.1F, 1.0F);
        front(p, paint, 0.74F, 1.9F, 1.1F, 2.35F);
        p.color = BLUE;
        p.cabinet(paint, -1.405F, -1.355F, 1.405F, FRONT + 0.005F, 2.14F, 2.22F, 0.2F, false);
        p.box(paint, -1.2F, 2.14F, FRONT - 0.01F, 1.2F, 2.22F, FRONT + 0.005F);
        p.color = 0xFFFFFFFF;
        Cabinet.vents(p, 1.4F, 0.5F, -0.9F, -0.2F);

        // 拋光腔內壁
        p.box(dark, -1.04F, 0.78F, -0.7F, 0.64F, 2.02F, -0.66F);
        p.box(dark, -1.04F, 0.78F, -0.66F, 0.64F, 0.82F, FRONT - 0.06F);
        p.box(dark, -1.04F, 1.98F, -0.66F, 0.64F, 2.02F, FRONT - 0.06F);
        p.box(dark, -1.04F, 0.82F, -0.66F, -1.0F, 1.98F, FRONT - 0.06F);
        p.box(dark, 0.6F, 0.82F, -0.66F, 0.64F, 1.98F, FRONT - 0.06F);

        int light = p.light;
        int inside = lit ? LightTexture.FULL_BRIGHT : light;
        p.light = inside;
        chamber(p, pose, time, lit, steel, dark, paint);
        p.light = inside;
        slurryTank(p, time, lit, dark, paint);
        p.light = light;

        Cabinet.frame(p, FRONT, -1.0F, 0.82F, 0.6F, 1.98F);
        Cabinet.frame(p, FRONT, 0.74F, 1.0F, 1.1F, 1.9F);
        p.box(ShapePainter.mod("hazard"), -0.6F, 0.55F, FRONT, -0.2F, 0.65F, FRONT + 0.004F);

        // 頂上：研磨頭的主軸馬達箱、排風箱、拋光液供應管
        p.box(steel, PLATEN_X + 0.05F, 2.35F, PLATEN_Z - 0.28F, PLATEN_X + 0.6F, 2.42F, PLATEN_Z + 0.28F);
        p.color = WHITE;
        p.box(paint, PLATEN_X + 0.1F, 2.42F, PLATEN_Z - 0.23F, PLATEN_X + 0.55F, 2.72F, PLATEN_Z + 0.23F);
        p.color = BLUE;
        p.box(paint, PLATEN_X + 0.095F, 2.62F, PLATEN_Z - 0.235F, PLATEN_X + 0.555F, 2.66F, PLATEN_Z + 0.235F);
        p.color = 0xFFFFFFFF;
        p.box(dark, PLATEN_X + 0.2F, 2.72F, PLATEN_Z - 0.12F, PLATEN_X + 0.45F, 2.76F, PLATEN_Z + 0.12F);
        p.box(steel, -1.1F, 2.35F, -1.15F, -0.6F, 2.75F, -0.75F);
        p.box(dark, -1.05F, 2.75F, -1.1F, -0.65F, 2.78F, -0.8F);
        p.color = BLUE;
        p.tube(paint, 0.035F, false, ShapePainter.curve(new Vector3f(0.92F, 2.36F, 0.0F), new Vector3f(0.9F, 2.6F, -0.6F), new Vector3f(0.2F, 2.36F, -0.9F)));
        p.color = 0xFFFFFFFF;
    }

    private static void front(ShapePainter p, TextureAtlasSprite s, float x0, float y0, float x1, float y1) {
        p.box(s, x0, y0, FRONT - 0.06F, x1, y1, FRONT);
    }

    /** 拋光盤、研磨頭、修整盤和拋光液噴嘴。 */
    private static void chamber(ShapePainter p, PoseStack pose, float time, boolean lit, TextureAtlasSprite steel, TextureAtlasSprite dark, TextureAtlasSprite paint) {
        // 底下的承液盆與轉軸座
        p.box(steel, -0.96F, 0.82F, -0.62F, 0.56F, 0.86F, FRONT - 0.1F);
        p.box(steel, -0.96F, 0.86F, -0.62F, 0.56F, 0.96F, -0.58F);
        p.box(steel, -0.96F, 0.86F, FRONT - 0.14F, 0.56F, 0.96F, FRONT - 0.1F);
        p.lathe(dark, PLATEN_X, PLATEN_Z, 0.86F, 0.2F, 0.93F, 0.2F, 0.93F, 0);

        // 拋光盤：鋼盤上貼一層拋光墊，上面的溝槽跟著轉
        pose.pushPose();
        pose.translate(PLATEN_X, PLATEN_Y, PLATEN_Z);
        if (lit) {
            pose.mulPose(Axis.YP.rotationDegrees(time * 9 % 360));
        }
        ShapePainter platen = new ShapePainter(pose, p.out, p.light);
        platen.lathe(steel, 0, 0, -0.07F, 0, -0.07F, PLATEN_R + 0.02F, 0, PLATEN_R + 0.02F, 0, 0);
        platen.color = PAD;
        platen.lathe(Cabinet.paint(), 0, 0, 0, PLATEN_R, 0.025F, PLATEN_R, 0.025F, 0);
        platen.color = 0xFFA89870;
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 45));
            ShapePainter groove = new ShapePainter(pose, p.out, p.light);
            groove.color = 0xFFA89870;
            groove.box(paint, -PLATEN_R + 0.03F, 0.025F, -0.008F, PLATEN_R - 0.03F, 0.028F, 0.008F);
            pose.popPose();
        }
        if (lit) {
            // 拋光液在墊子上抹開的一圈
            platen.color = 0xFFEDE8DA;
            platen.lathe(Cabinet.paint(), 0, 0, 0.026F, 0.34F, 0.029F, 0.34F, 0.029F, 0.2F, 0.026F, 0.2F);
        }
        pose.popPose();
        p.color = 0xFFFFFFFF;

        // 研磨頭：從頂上的橫樑吊下來，壓著晶圓在盤上來回擺
        float sweep = lit ? (float) Math.sin(time * 0.06F) * 0.09F : 0;
        float hx = PLATEN_X + 0.24F + sweep;
        float hz = PLATEN_Z - 0.02F;
        p.box(steel, hx - 0.09F, 1.84F, hz - 0.09F, 0.6F, 1.96F, hz + 0.09F);
        p.lathe(steel, hx, hz, 1.12F, 0.045F, 1.84F, 0.045F);
        p.lathe(dark, hx, hz, PAD_TOP, 0.215F, PAD_TOP + 0.04F, 0.215F, PAD_TOP + 0.04F, 0);
        pose.pushPose();
        pose.translate(hx, 0, hz);
        if (lit) {
            pose.mulPose(Axis.YP.rotationDegrees(-time * 14 % 360));
        }
        ShapePainter head = new ShapePainter(pose, p.out, p.light);
        head.lathe(steel, 0, 0, PAD_TOP + 0.04F, 0.19F, PAD_TOP + 0.1F, 0.19F, PAD_TOP + 0.12F, 0.12F, PAD_TOP + 0.12F, 0);
        head.color = BLUE;
        head.box(paint, 0.1F, PAD_TOP + 0.1F, -0.025F, 0.17F, PAD_TOP + 0.125F, 0.025F);
        pose.popPose();
        p.color = 0xFFFFFFFF;

        // 修整盤：鑽石小盤在另一邊掃過墊子
        float cx = PLATEN_X - 0.22F + (lit ? (float) Math.sin(time * 0.045F + 1) * 0.1F : 0);
        float cz = PLATEN_Z + 0.27F;
        p.box(steel, -1.0F, PAD_TOP + 0.08F, cz - 0.03F, cx, PAD_TOP + 0.12F, cz + 0.03F);
        p.lathe(dark, cx, cz, PAD_TOP, 0.085F, PAD_TOP + 0.07F, 0.085F, PAD_TOP + 0.12F, 0.04F, PAD_TOP + 0.12F, 0);

        // 拋光液噴嘴：從後牆伸到盤子中間，運轉時一滴滴落下
        float nx = PLATEN_X - 0.05F;
        float nz = PLATEN_Z - 0.12F;
        p.color = BLUE;
        p.tube(paint, 0.025F, false, new Vector3f(nx, 1.45F, -0.66F), new Vector3f(nx, 1.45F, nz), new Vector3f(nx, 1.3F, nz));
        p.color = 0xFFFFFFFF;
        if (lit) {
            p.color = SLURRY;
            for (int i = 0; i < 3; i++) {
                float fall = (time * 0.03F + i * 0.09F) % 0.27F;
                p.box(paint, nx - 0.012F, 1.27F - fall, nz - 0.012F, nx + 0.012F, 1.3F - fall, nz + 0.012F);
            }
            p.color = 0xFFFFFFFF;
        }
        // 工作燈
        p.box(lit ? paint : steel, -0.9F, 1.94F, 0.6F, 0.5F, 1.97F, 0.68F);
    }

    /** 右邊的拋光液槽：乳白色的液面，運轉時慢慢降下、做完一批再補滿。 */
    private static void slurryTank(ShapePainter p, float time, boolean lit, TextureAtlasSprite dark, TextureAtlasSprite paint) {
        p.box(dark, 0.7F, 0.96F, 0.28F, 1.14F, 1.94F, 0.32F);
        p.box(dark, 0.7F, 0.96F, 0.32F, 1.14F, 1.0F, FRONT - 0.06F);
        p.box(dark, 0.7F, 1.9F, 0.32F, 1.14F, 1.94F, FRONT - 0.06F);
        float cycle = (time % CYCLE) / CYCLE;
        float level = 1.0F + 0.72F * (lit ? 1 - 0.35F * cycle : 1);
        p.color = SLURRY;
        p.box(paint, 0.74F, 1.0F, 0.32F, 1.1F, level, FRONT - 0.08F);
        p.color = 0xFFFFFFFF;
        p.box(paint, 0.74F, level - 0.01F, FRONT - 0.09F, 1.1F, level, FRONT - 0.08F);
        // 攪拌棒，運轉時上下抖
        float bob = lit ? (float) Math.sin(time * 0.5F) * 0.01F : 0;
        p.box(ShapePainter.mod("steel_plate"), 0.9F, level - 0.5F + bob, 0.5F, 0.93F, 1.9F, 0.53F);
        for (int i = 1; i < 4; i++) {
            float y = 1.0F + i * 0.225F;
            p.box(dark, 1.04F, y - 0.005F, FRONT - 0.075F, 1.1F, y + 0.005F, FRONT - 0.07F);
        }
    }

    static void glass(ShapePainter p) {
        Cabinet.glass(p, FRONT, -1.0F, 0.82F, 0.6F, 1.98F);
        Cabinet.glass(p, FRONT, 0.74F, 1.0F, 1.1F, 1.9F);
    }
}
