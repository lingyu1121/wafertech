package wafertech.client;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** 電弧爐：白色機櫃，窗裡是燒紅的坩堝；三根石墨電極從爐頂罩伸出來，運轉時上下調整。 */
final class ArcFurnaceModel {
    private static final float FRONT = Cabinet.FRONT;
    /** 觀察窗 */
    private static final float WX0 = -0.95F;
    private static final float WX1 = 0.35F;
    private static final float WY0 = 0.75F;
    private static final float WY1 = 1.75F;
    /** 爐頂罩 */
    static final float HOOD = 1.15F;
    static final float HOOD_BACK = -1.15F;
    static final float HOOD_FRONT = 0.55F;
    static final float HOOD_TOP = 3.0F;
    private static final float[][] RODS = {{-0.42F, -0.62F}, {0.42F, -0.62F}, {0, 0.1F}};
    private static final float POT_X = (WX0 + WX1) / 2;
    private static final float POT_Z = 0.05F;

    private ArcFurnaceModel() {
    }

    static void draw(ShapePainter p, float time, boolean lit) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite rubber = ShapePainter.mod("rubber");
        TextureAtlasSprite rod = ShapePainter.mod("electrode_rod");
        TextureAtlasSprite paint = Cabinet.paint();
        int light = p.light;

        Cabinet.plinth(p);
        Cabinet.shell(p, Cabinet.LEFT, Cabinet.BACK, Cabinet.RIGHT, FRONT, Cabinet.BOTTOM, 2.2F, 0.2F, 1.98F);
        Cabinet.panel(p, FRONT, -1.2F, 0.25F, WX0, 2.2F);
        Cabinet.panel(p, FRONT, WX0, 0.25F, WX1, WY0);
        Cabinet.panel(p, FRONT, WX0, WY1, WX1, 2.2F);
        Cabinet.panel(p, FRONT, WX1, 0.25F, 1.2F, 2.2F);
        Cabinet.frame(p, FRONT, WX0, WY0, WX1, WY1);
        Cabinet.cavity(p, FRONT, WX0, WY0, WX1, WY1, -0.45F);
        Cabinet.vents(p, 1.4F, 0.5F, -0.9F, -0.2F);
        p.box(ShapePainter.mod("hazard"), WX0, 0.55F, FRONT, WX1, 0.63F, FRONT + 0.004F);

        // 爐頂罩
        Cabinet.shell(p, -HOOD, HOOD_BACK, HOOD, HOOD_FRONT, 2.2F, HOOD_TOP, 0.18F, 2.8F);
        Cabinet.panel(p, HOOD_FRONT, -HOOD + 0.18F, 2.2F, HOOD - 0.18F, HOOD_TOP);
        p.box(dark, -0.6F, 2.42F, HOOD_FRONT, 0.6F, 2.46F, HOOD_FRONT + 0.01F);

        // 窗裡的坩堝和熔融的矽
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        p.lathe(ShapePainter.mod("ceramic"), POT_X, POT_Z, WY0, 0.3F, 1.12F, 0.38F, 1.12F, 0.33F, 0.85F, 0);
        if (lit) {
            int pulse = 200 + Math.round(55 * Mth.sin(time * 0.9F) * Mth.sin(time * 0.37F));
            p.color = 0xFFFF0000 | pulse << 8 | Math.max(0, pulse - 120);
        } else {
            p.color = 0xFF6A3A28;
        }
        p.lathe(ShapePainter.vanilla("lava_still"), POT_X, POT_Z, 1.08F, 0.33F, 1.09F, 0);
        p.color = 0xFFFFFFFF;
        // 伸進坩堝的三根電極尖端
        for (int i = 0; i < 3; i++) {
            float angle = i * 2.094F + 0.5F;
            float x = POT_X + Mth.cos(angle) * 0.15F;
            float z = POT_Z + Mth.sin(angle) * 0.12F;
            float tip = 1.2F + (lit ? 0.04F * Mth.sin(time * 0.15F + i * 2) : 0.3F);
            p.lathe(rod, x, z, tip, 0.05F, WY1 + 0.04F, 0.05F);
            if (lit) {
                sparks(p, x, tip, z, time, i);
            }
        }
        p.light = light;

        // 爐頂的三根電極、銅夾和電纜
        Vector3f bus = new Vector3f(0.95F, 3.25F, -1.05F);
        for (int i = 0; i < RODS.length; i++) {
            float x = RODS[i][0];
            float z = RODS[i][1];
            float lift = lit ? 0.12F * Mth.sin(time * 0.15F + i * 2) : 0;
            p.lathe(steel, x, z, HOOD_TOP - 0.01F, 0.16F, HOOD_TOP + 0.06F, 0.16F, HOOD_TOP + 0.08F, 0.12F, HOOD_TOP + 0.08F, 0);
            p.lathe(rod, x, z, HOOD_TOP, 0.085F, 3.9F + lift, 0.085F, 3.94F + lift, 0.05F, 3.94F + lift, 0);
            float clamp = 3.55F + lift;
            p.box(ShapePainter.mod("copper"), x - 0.13F, clamp, z - 0.13F, x + 0.13F, clamp + 0.16F, z + 0.13F);
            p.tube(rubber, 0.04F, false, ShapePainter.curve(new Vector3f(x + 0.13F, clamp + 0.08F, z),
                    new Vector3f((x + bus.x) / 2, clamp + 0.35F, (z + bus.z) / 2), bus));
        }
        // 後方的變壓器母線箱和排煙管
        p.color = Cabinet.WHITE;
        p.cabinet(paint, 0.65F, -1.32F, 1.3F, -0.9F, 2.2F, 3.3F, 0.08F, true);
        p.box(paint, 0.73F, 2.2F, -0.94F, 1.22F, 3.3F, -0.9F);
        p.color = 0xFFFFFFFF;
        p.box(ShapePainter.mod("yellow_paint"), 0.8F, 2.9F, -0.9F, 1.15F, 3.0F, -0.895F);
        p.box(steel, -1.28F, 2.2F, -1.32F, -0.78F, 3.65F, -0.88F);
        p.box(dark, -1.32F, 3.65F, -1.36F, -0.74F, 3.72F, -0.84F);
        p.box(dark, -1.22F, 3.72F, -1.26F, -0.84F, 3.75F, -0.94F);
        for (int i = 0; i < 3; i++) {
            p.box(dark, -1.29F, 2.5F + i * 0.35F, -1.33F, -0.77F, 2.53F + i * 0.35F, -0.87F);
        }

        // 右邊面板上的功率表，運轉時一格格亮
        p.box(dark, 0.5F, 1.3F, FRONT, 1.05F, 1.75F, FRONT + 0.02F);
        TextureAtlasSprite lamp = ShapePainter.vanilla("white_concrete");
        int level = lit ? 3 + Math.round(2 * Mth.sin(time * 0.3F)) : 0;
        for (int i = 0; i < 5; i++) {
            boolean on = i < level;
            p.color = on ? (i < 3 ? 0xFF55D860 : i < 4 ? 0xFFFFB52E : 0xFFE04436) : 0xFF30363A;
            p.light = on ? LightTexture.FULL_BRIGHT : light;
            float x = 0.56F + i * 0.095F;
            p.box(lamp, x, 1.38F, FRONT + 0.02F, x + 0.07F, 1.38F + 0.06F * (i + 1), FRONT + 0.03F);
        }
        p.color = 0xFFFFFFFF;
        p.light = light;
        for (int i = 0; i < 5; i++) {
            p.box(dark, 0.55F, 0.5F + i * 0.1F, FRONT, 1.0F, 0.55F + i * 0.1F, FRONT + 0.015F);
        }
    }

    /** 電極尖端跳動的火花。 */
    private static void sparks(ShapePainter p, float x, float y, float z, float time, int rod) {
        TextureAtlasSprite s = ShapePainter.vanilla("white_concrete");
        int color = p.color;
        p.color = 0xFFD8F0FF;
        int frame = (int) (time * 0.5F);
        for (int k = 0; k < 4; k++) {
            float angle = noise(frame * 7.13F + rod * 3.1F + k * 1.7F) * Mth.TWO_PI;
            float reach = 0.04F + 0.1F * noise(frame * 1.9F + k + rod * 5);
            float sx = x + Mth.cos(angle) * reach;
            float sz = z + Mth.sin(angle) * reach;
            float sy = y - 0.08F + 0.1F * noise(frame * 2.3F + k * 4 + rod);
            p.box(s, sx - 0.015F, sy, sz - 0.015F, sx + 0.015F, sy + 0.03F, sz + 0.015F);
        }
        p.color = color;
    }

    static void glass(ShapePainter p) {
        Cabinet.glass(p, FRONT, WX0, WY0, WX1, WY1);
    }

    private static float noise(float seed) {
        float v = Mth.sin(seed) * 43758.547F;
        return v - Mth.floor(v);
    }
}
