package wafertech.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Vector3f;

/** 多線切割機：密閉的白色機櫃，隔著玻璃拉門看得到矽棒慢慢壓過一整排鑽石線。 */
final class WireSawModel {
    private static final int WHITE = 0xFFE4E8EA;
    private static final int BLUE = 0xFF2F6CA8;
    private static final float FRONT = 0.8F;
    /** 切割腔的中心（左右、前後）。右邊留給線輪艙。 */
    private static final float CHAMBER_X = -0.33F;
    private static final float CHAMBER_Z = 0.05F;
    private static final float ROLLER_Y = 1.1F;
    private static final float ROLLER_GAP = 0.4F;
    private static final float ROLLER_RADIUS = 0.2F;
    private static final float DOOR = 0.68F;
    private static final int WIRES = 13;
    private static final int CUT_TIME = 400;

    private WireSawModel() {
    }

    /** open：拉門打開的程度，0 是關上。 */
    static void draw(ShapePainter p, PoseStack pose, float time, boolean lit, float open) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite rubber = ShapePainter.mod("rubber");
        TextureAtlasSprite paint = ShapePainter.vanilla("white_concrete");

        // 底座與可調腳
        p.box(dark, -1.3F, 0.1F, -1.25F, 1.3F, 0.26F, 0.72F);
        for (int x = -1; x <= 1; x += 2) {
            for (float z : new float[]{-1.1F, 0.55F}) {
                p.lathe(rubber, x * 1.12F, z, 0, 0.13F, 0.04F, 0.13F, 0.05F, 0.06F, 0.12F, 0.06F);
            }
        }

        // 圓角機櫃：左右、背面和頂面，正面留給門
        p.color = WHITE;
        p.cabinet(paint, -1.4F, -1.35F, 1.4F, FRONT, 0.25F, 2.35F, 0.2F, true);
        front(p, paint, -1.2F, 0.25F, -1.0F, 2.35F);
        front(p, paint, 0.35F, 0.25F, 0.6F, 2.35F);
        front(p, paint, 1.1F, 0.25F, 1.2F, 2.35F);
        front(p, paint, -1.0F, 0.25F, 0.35F, 0.82F);
        front(p, paint, -1.0F, 1.98F, 0.35F, 2.35F);
        front(p, paint, 0.6F, 0.25F, 1.1F, 1.36F);
        front(p, paint, 0.6F, 1.98F, 1.1F, 2.35F);
        // 上緣的藍色飾帶
        p.color = BLUE;
        p.cabinet(paint, -1.405F, -1.355F, 1.405F, FRONT + 0.005F, 2.14F, 2.22F, 0.2F, false);
        p.box(paint, -1.2F, 2.14F, FRONT - 0.01F, 1.2F, 2.22F, FRONT + 0.005F);
        p.color = 0xFFFFFFFF;

        // 切割腔與線輪艙的內壁
        p.box(dark, -1.04F, 0.78F, -0.6F, 0.4F, 2.02F, -0.56F);
        p.box(dark, -1.04F, 0.78F, -0.56F, 0.4F, 0.82F, FRONT - 0.06F);
        p.box(dark, -1.04F, 1.98F, -0.56F, 0.4F, 2.02F, FRONT - 0.06F);
        p.box(dark, -1.04F, 0.82F, -0.56F, -1.0F, 1.98F, FRONT - 0.06F);
        p.box(dark, 0.35F, 0.82F, -0.56F, 0.39F, 1.98F, FRONT - 0.06F);
        p.box(dark, 0.55F, 1.3F, 0.3F, 1.15F, 2.02F, 0.34F);
        p.box(dark, 0.55F, 1.32F, 0.34F, 1.15F, 1.36F, FRONT - 0.06F);

        chamber(p, pose, time, lit);
        frames(p, steel, dark, open);

        // 線輪：金色的鑽石線一圈圈捲在上面
        pose.pushPose();
        pose.translate(0.66F, 1.67F, 0.56F);
        pose.mulPose(Axis.ZP.rotationDegrees(-90));
        if (lit) {
            pose.mulPose(Axis.YP.rotationDegrees(time * 12 % 360));
        }
        pose.scale(0.8F, 1.6F, 0.8F);
        ShapePainter reel = new ShapePainter(pose, p.out, p.light);
        reel.lathe(steel, 0, 0, 0, 0.25F, 0.04F, 0.25F, 0.04F, 0.17F);
        reel.color = 0xFFE0B040;
        reel.lathe(paint, 0, 0, 0.04F, 0.19F, 0.2F, 0.19F);
        reel.color = 0xFF9A6E1C;
        for (int i = 0; i < 4; i++) {
            float angle = i * 1.5708F;
            float cos = (float) Math.cos(angle) * 0.185F;
            float sin = (float) Math.sin(angle) * 0.185F;
            reel.box(paint, cos - 0.014F, 0.045F, sin - 0.014F, cos + 0.014F, 0.195F, sin + 0.014F);
        }
        reel.color = 0xFFFFFFFF;
        reel.lathe(steel, 0, 0, 0.2F, 0.17F, 0.2F, 0.25F, 0.24F, 0.25F, 0.24F, 0);
        for (int i = 0; i < 3; i++) {
            float angle = i * 2.0944F;
            reel.lathe(dark, (float) Math.cos(angle) * 0.13F, (float) Math.sin(angle) * 0.13F, 0.24F, 0.04F, 0.25F, 0.04F, 0.25F, 0);
        }
        pose.popPose();

        // 兩側的散熱柵、檢修門縫
        for (int side = -1; side <= 1; side += 2) {
            float inner = side * 1.39F;
            float outer = side * 1.41F;
            for (int i = 0; i < 6; i++) {
                float y = 0.5F + i * 0.09F;
                p.box(dark, Math.min(inner, outer), y, -0.9F, Math.max(inner, outer), y + 0.045F, -0.2F);
            }
            p.box(dark, Math.min(inner, outer), 0.4F, 0.05F, Math.max(inner, outer), 2.05F, 0.07F);
        }

        // 頂上的進給馬達、排風管和切削液管
        p.lathe(steel, CHAMBER_X, CHAMBER_Z, 2.34F, 0.34F, 2.4F, 0.34F, 2.42F, 0.26F);
        p.lathe(dark, CHAMBER_X, CHAMBER_Z, 2.4F, 0.24F, 2.72F, 0.24F, 2.76F, 0.19F, 2.76F, 0);
        p.lathe(steel, 0.75F, -0.8F, 2.34F, 0.3F, 2.4F, 0.3F, 2.41F, 0.22F, 2.86F, 0.22F, 2.87F, 0.27F, 2.92F, 0.27F, 2.92F, 0);
        p.color = BLUE;
        p.tube(paint, 0.05F, false, ShapePainter.curve(new Vector3f(0.6F, 2.5F, -0.8F), new Vector3f(0.1F, 2.75F, -0.8F), new Vector3f(CHAMBER_X, 2.36F, -0.45F)));
        p.color = 0xFFFFFFFF;
    }

    /** 正面的一塊面板。 */
    private static void front(ShapePainter p, TextureAtlasSprite s, float x0, float y0, float x1, float y1) {
        p.box(s, x0, y0, FRONT - 0.06F, x1, y1, FRONT);
    }

    /** 門框、拉門中縫和把手。 */
    private static void frames(ShapePainter p, TextureAtlasSprite steel, TextureAtlasSprite dark, float open) {
        frame(p, dark, -1.0F, 0.82F, 0.35F, 1.98F);
        frame(p, dark, 0.6F, 1.36F, 1.1F, 1.98F);
        // 左半邊固定，右半邊是可以往左滑開的拉門
        p.box(dark, CHAMBER_X - 0.03F, 0.82F, FRONT - 0.02F, CHAMBER_X, 1.98F, FRONT + 0.02F);
        float x0 = CHAMBER_X - DOOR * open;
        float x1 = x0 + DOOR;
        p.box(dark, x0, 0.82F, FRONT + 0.03F, x0 + 0.045F, 1.98F, FRONT + 0.05F);
        p.box(dark, x1 - 0.045F, 0.82F, FRONT + 0.03F, x1, 1.98F, FRONT + 0.05F);
        p.box(dark, x0, 0.8F, FRONT + 0.03F, x1, 0.85F, FRONT + 0.05F);
        p.box(dark, x0, 1.95F, FRONT + 0.03F, x1, 2.0F, FRONT + 0.05F);
        float handle = x0 + 0.1F;
        p.lathe(steel, handle, FRONT + 0.1F, 1.15F, 0.02F, 1.65F, 0.02F, 1.65F, 0);
        for (float y : new float[]{1.2F, 1.6F}) {
            p.tube(steel, 0.015F, false, new Vector3f(handle, y, FRONT + 0.04F), new Vector3f(handle, y, FRONT + 0.1F));
        }
        // 警告貼紙
        p.box(ShapePainter.mod("hazard"), -0.7F, 0.6F, FRONT, -0.3F, 0.7F, FRONT + 0.004F);
    }

    private static void frame(ShapePainter p, TextureAtlasSprite s, float x0, float y0, float x1, float y1) {
        float w = 0.045F;
        p.box(s, x0 - w, y0 - w, FRONT - 0.01F, x1 + w, y0, FRONT + 0.03F);
        p.box(s, x0 - w, y1, FRONT - 0.01F, x1 + w, y1 + w, FRONT + 0.03F);
        p.box(s, x0 - w, y0, FRONT - 0.01F, x0, y1, FRONT + 0.03F);
        p.box(s, x1, y0, FRONT - 0.01F, x1 + w, y1, FRONT + 0.03F);
    }

    /** 切割腔裡的導輪、線網、矽棒和切削液。 */
    private static void chamber(ShapePainter p, PoseStack pose, float time, boolean lit) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite paint = ShapePainter.vanilla("white_concrete");
        int light = p.light;
        // 開機時工作燈把腔內照亮
        int inside = lit ? LightTexture.FULL_BRIGHT : light;
        float web = ROLLER_Y + ROLLER_RADIUS;
        float cycle = (time % CUT_TIME) / CUT_TIME;
        float depth = cycle < 0.93F ? cycle / 0.93F : (1 - cycle) / 0.07F;
        float ingot = lit ? web + 0.27F - 0.33F * depth : web + 0.32F;

        for (int k = -1; k <= 1; k += 2) {
            pose.pushPose();
            pose.translate(CHAMBER_X, ROLLER_Y, CHAMBER_Z + k * ROLLER_GAP);
            pose.mulPose(Axis.ZP.rotationDegrees(-90));
            if (lit) {
                pose.mulPose(Axis.YP.rotationDegrees(time * 24 % 360));
            }
            ShapePainter roller = new ShapePainter(pose, p.out, inside);
            roller.lathe(ShapePainter.mod("rubber"), 0, 0, -0.57F, 0, -0.57F, ROLLER_RADIUS, 0.57F, ROLLER_RADIUS, 0.57F, 0);
            roller.lathe(steel, 0, 0, -0.68F, 0.08F, 0.68F, 0.08F);
            for (int i = 0; i < 6; i++) {
                float angle = i * 1.0472F;
                float cos = (float) Math.cos(angle) * ROLLER_RADIUS;
                float sin = (float) Math.sin(angle) * ROLLER_RADIUS;
                roller.color = 0xFF8A949C;
                roller.box(paint, cos - 0.012F, -0.56F, sin - 0.012F, cos + 0.012F, 0.56F, sin + 0.012F);
                roller.color = 0xFFFFFFFF;
            }
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(CHAMBER_X, ingot, CHAMBER_Z);
        pose.mulPose(Axis.ZP.rotationDegrees(-90));
        ShapePainter rod = new ShapePainter(pose, p.out, inside);
        rod.color = 0xFFB9C6D8;
        rod.lathe(ShapePainter.vanilla("iron_block"), 0, 0, -0.5F, 0, -0.5F, 0.22F, 0.5F, 0.22F, 0.5F, 0);
        pose.popPose();

        p.light = inside;
        p.box(ShapePainter.mod("yellow_paint"), CHAMBER_X - 0.46F, ingot + 0.19F, CHAMBER_Z - 0.11F, CHAMBER_X + 0.46F, ingot + 0.28F, CHAMBER_Z + 0.11F);
        p.lathe(steel, CHAMBER_X, CHAMBER_Z, ingot + 0.28F, 0.1F, 2.0F, 0.1F);
        for (int i = 0; i < WIRES; i++) {
            float x = CHAMBER_X - 0.48F + i * 0.96F / (WIRES - 1);
            p.color = lit && (i + (int) time) % 3 == 0 ? 0xFFFFF0B0 : 0xFFE0B040;
            float roll = CHAMBER_Z + ROLLER_GAP + ROLLER_RADIUS;
            p.box(paint, x - 0.008F, web, CHAMBER_Z - ROLLER_GAP, x + 0.008F, web + 0.014F, CHAMBER_Z + ROLLER_GAP);
            p.box(paint, x - 0.008F, ROLLER_Y - 0.13F, roll - 0.01F, x + 0.008F, ROLLER_Y + 0.13F, roll + 0.01F);
        }
        // 切削液噴管，運轉時往線網噴
        p.color = BLUE;
        for (int k = -1; k <= 1; k += 2) {
            float z = CHAMBER_Z + k * 0.36F;
            p.tube(paint, 0.03F, false, new Vector3f(-0.98F, 1.86F, z), new Vector3f(0.33F, 1.86F, z));
        }
        if (lit) {
            p.color = 0xFF9CCBE8;
            for (int i = 0; i < 14; i++) {
                float x = CHAMBER_X - 0.48F + i * 0.0738F;
                float fall = (time * 0.09F + i * 0.17F) % 0.4F;
                for (int k = -1; k <= 1; k += 2) {
                    float z = CHAMBER_Z + k * 0.36F;
                    p.box(paint, x - 0.008F, 1.7F - fall, z - 0.008F, x + 0.008F, 1.82F - fall, z + 0.008F);
                }
            }
        }
        p.color = 0xFFFFFFFF;
        p.box(lit ? paint : steel, -0.9F, 1.94F, 0.6F, 0.25F, 1.97F, 0.68F);
        p.light = light;
    }

    /** 半透明的玻璃要在其他部分都畫完之後才畫。 */
    static void glass(ShapePainter p, float open) {
        TextureAtlasSprite s = ShapePainter.vanilla("white_concrete");
        p.color = 0x38406078;
        p.box(s, -1.0F, 0.82F, FRONT - 0.005F, CHAMBER_X, 1.98F, FRONT);
        float x0 = CHAMBER_X - DOOR * open;
        p.box(s, x0 + 0.045F, 0.85F, FRONT + 0.035F, x0 + DOOR - 0.045F, 1.95F, FRONT + 0.04F);
        p.box(s, 0.6F, 1.36F, FRONT - 0.005F, 1.1F, 1.98F, FRONT);
        p.color = 0xFFFFFFFF;
    }
}
