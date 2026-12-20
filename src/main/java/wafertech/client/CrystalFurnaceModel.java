package wafertech.client;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** 長晶爐：下面是爐腔機櫃，中間是較窄的上腔，最上面是方形提拉塔；窗裡看得到矽棒邊轉邊長。 */
final class CrystalFurnaceModel {
    private static final float FRONT = Cabinet.FRONT;
    private static final float WX0 = -0.9F;
    private static final float WX1 = 0.3F;
    private static final float WY0 = 0.72F;
    private static final float WY1 = 1.92F;
    /** 上腔 */
    static final float UPPER = 1.2F;
    static final float UPPER_BACK = -1.2F;
    static final float UPPER_FRONT = 0.6F;
    static final float UPPER_TOP = 3.6F;
    /** 提拉塔，中心對準爐腔 */
    static final float TOWER = 0.42F;
    static final float TOWER_Z = -0.25F;
    static final float TOWER_TOP = 5.55F;
    private static final float AXIS_X = (WX0 + WX1) / 2;
    private static final float POT_Z = 0.0F;
    private static final int GROW_TIME = 300;

    private CrystalFurnaceModel() {
    }

    /** 提拉軸（晶棒和提拉塔）的左右位置。 */
    static float axis() {
        return AXIS_X;
    }

    static void draw(ShapePainter p, float time, boolean lit, boolean cylinder) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite yellow = ShapePainter.mod("yellow_paint");
        TextureAtlasSprite paint = Cabinet.paint();
        int light = p.light;

        // 下爐腔
        Cabinet.plinth(p);
        Cabinet.shell(p, Cabinet.LEFT, Cabinet.BACK, Cabinet.RIGHT, FRONT, Cabinet.BOTTOM, 2.2F, 0.2F, 1.98F);
        Cabinet.panel(p, FRONT, -1.2F, 0.25F, WX0, 2.2F);
        Cabinet.panel(p, FRONT, WX0, 0.25F, WX1, WY0);
        Cabinet.panel(p, FRONT, WX0, WY1, WX1, 2.2F);
        Cabinet.panel(p, FRONT, WX1, 0.25F, 1.2F, 2.2F);
        Cabinet.frame(p, FRONT, WX0, WY0, WX1, WY1);
        Cabinet.cavity(p, FRONT, WX0, WY0, WX1, WY1, -0.5F);
        Cabinet.vents(p, 1.4F, 0.5F, -0.9F, -0.2F);
        p.box(ShapePainter.mod("hazard"), WX0, 0.52F, FRONT, WX1, 0.6F, FRONT + 0.004F);

        // 上腔
        Cabinet.shell(p, -UPPER, UPPER_BACK, UPPER, UPPER_FRONT, 2.2F, UPPER_TOP, 0.2F, 3.38F);
        Cabinet.panel(p, UPPER_FRONT, -UPPER + 0.2F, 2.2F, UPPER - 0.2F, UPPER_TOP);
        p.box(dark, -0.7F, 2.5F, UPPER_FRONT, 0.7F, 2.54F, UPPER_FRONT + 0.01F);

        // 提拉塔，正面有一條長窗
        float tz0 = TOWER_Z - TOWER;
        float tz1 = TOWER_Z + TOWER;
        float tx0 = AXIS_X - TOWER;
        float tx1 = AXIS_X + TOWER;
        Cabinet.shell(p, tx0, tz0, tx1, tz1, UPPER_TOP, TOWER_TOP, 0.1F, 5.25F);
        Cabinet.panel(p, tz1, tx0 + 0.1F, UPPER_TOP, AXIS_X - 0.12F, TOWER_TOP);
        Cabinet.panel(p, tz1, AXIS_X + 0.12F, UPPER_TOP, tx1 - 0.1F, TOWER_TOP);
        Cabinet.panel(p, tz1, AXIS_X - 0.12F, UPPER_TOP, AXIS_X + 0.12F, 3.85F);
        Cabinet.panel(p, tz1, AXIS_X - 0.12F, 5.1F, AXIS_X + 0.12F, TOWER_TOP);
        Cabinet.frame(p, tz1, AXIS_X - 0.12F, 3.85F, AXIS_X + 0.12F, 5.1F);
        p.box(dark, AXIS_X - 0.16F, 3.85F, TOWER_Z - 0.1F, AXIS_X + 0.16F, 5.1F, TOWER_Z - 0.06F);

        float cycle = (time % GROW_TIME) / GROW_TIME;
        float grown = lit ? 0.62F * cycle : 0.18F;
        float surface = WY0 + 0.35F;
        // 坩堝和熔湯
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        p.lathe(ShapePainter.mod("ceramic"), AXIS_X, POT_Z, WY0, 0.28F, surface + 0.02F, 0.4F, surface + 0.02F, 0.35F, WY0 + 0.1F, 0);
        p.color = lit ? 0xFFFFB060 : 0xFF6A4A3A;
        p.lathe(ShapePainter.vanilla("lava_still"), AXIS_X, POT_Z, surface - 0.01F, 0.35F, surface, 0);
        p.color = 0xFFFFFFFF;
        p.light = light;
        // 晶棒：從熔湯表面往上長，邊長邊轉
        TextureAtlasSprite silicon = ShapePainter.vanilla("iron_block");
        float bottom = surface + 0.03F;
        float rodTop = bottom + grown;
        p.color = 0xFFB9C6D8;
        p.lathe(silicon, AXIS_X, POT_Z, bottom, 0.03F, bottom + 0.05F, 0.14F, rodTop, 0.14F, rodTop + 0.08F, 0.03F, rodTop + 0.08F, 0);
        p.color = 0xFF8C9FB8;
        for (int k = 0; k < 3; k++) {
            float spin = (lit ? time * 0.15F : 0) + k * 2.094F;
            if (Mth.cos(spin) > 0.2F) {
                float lx = AXIS_X + Mth.sin(spin) * 0.142F;
                float lz = POT_Z + Mth.cos(spin) * 0.142F;
                p.box(silicon, lx - 0.008F, bottom + 0.06F, lz - 0.008F, lx + 0.008F, rodTop, lz + 0.008F);
            }
        }
        p.color = 0xFFFFFFFF;
        // 吊著晶棒的鋼索，一路通到塔頂
        p.lathe(steel, AXIS_X, POT_Z, rodTop + 0.08F, 0.012F, WY1 + 0.04F, 0.012F);
        p.lathe(steel, AXIS_X, TOWER_Z, 3.85F, 0.012F, 5.1F, 0.012F);
        float marker = 3.9F + (lit ? 1.1F * cycle : 0.2F);
        p.box(yellow, AXIS_X - 0.05F, marker, TOWER_Z - 0.05F, AXIS_X + 0.05F, marker + 0.08F, TOWER_Z + 0.05F);

        // 塔頂的提拉馬達，運轉時標記會轉
        p.lathe(steel, AXIS_X, TOWER_Z, TOWER_TOP - 0.01F, 0.3F, TOWER_TOP + 0.06F, 0.3F, TOWER_TOP + 0.08F, 0.22F, TOWER_TOP + 0.08F, 0);
        p.lathe(dark, AXIS_X, TOWER_Z, TOWER_TOP + 0.08F, 0.2F, TOWER_TOP + 0.34F, 0.2F, TOWER_TOP + 0.37F, 0.15F, TOWER_TOP + 0.37F, 0);
        float spin = lit ? time * 0.12F : 0;
        float mx = AXIS_X + Mth.cos(spin) * 0.1F;
        float mz = TOWER_Z + Mth.sin(spin) * 0.1F;
        p.box(yellow, mx - 0.03F, TOWER_TOP + 0.36F, mz - 0.03F, mx + 0.03F, TOWER_TOP + 0.39F, mz + 0.03F);

        // 上腔頂上的氬氣管和真空管
        p.color = Cabinet.BLUE;
        p.tube(paint, 0.045F, false, ShapePainter.curve(new Vector3f(0.95F, UPPER_TOP, -0.9F),
                new Vector3f(0.95F, 4.3F, TOWER_Z), new Vector3f(tx1, 4.4F, TOWER_Z)));
        p.color = 0xFFFFFFFF;
        p.lathe(dark, 0.95F, -0.9F, UPPER_TOP - 0.01F, 0.09F, UPPER_TOP + 0.05F, 0.09F, UPPER_TOP + 0.05F, 0);
        p.box(steel, -1.1F, UPPER_TOP, -1.1F, -0.7F, UPPER_TOP + 0.35F, -0.7F);
        p.lathe(dark, -0.9F, -0.9F, UPPER_TOP + 0.35F, 0.12F, UPPER_TOP + 0.42F, 0.12F, UPPER_TOP + 0.42F, 0);

        // 右邊面板：溫度和轉速
        p.box(dark, 0.5F, 1.25F, FRONT, 1.05F, 1.85F, FRONT + 0.02F);
        TextureAtlasSprite lamp = ShapePainter.vanilla("white_concrete");
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        p.color = lit ? 0xFFFFB52E : 0xFF30363A;
        p.box(lamp, 0.56F, 1.6F, FRONT + 0.02F, 0.56F + 0.43F * (lit ? 0.85F : 0.1F), 1.76F, FRONT + 0.03F);
        p.color = lit ? 0xFF55D860 : 0xFF30363A;
        p.box(lamp, 0.56F, 1.34F, FRONT + 0.02F, 0.56F + 0.43F * (lit ? 0.3F + 0.6F * cycle : 0.1F), 1.5F, FRONT + 0.03F);
        p.color = 0xFFFFFFFF;
        p.light = light;
        for (int i = 0; i < 5; i++) {
            p.box(dark, 0.55F, 0.45F + i * 0.1F, FRONT, 1.0F, 0.5F + i * 0.1F, FRONT + 0.015F);
        }
    }

    static void glass(ShapePainter p) {
        Cabinet.glass(p, FRONT, WX0, WY0, WX1, WY1);
        Cabinet.glass(p, TOWER_Z + TOWER, AXIS_X - 0.12F, 3.85F, AXIS_X + 0.12F, 5.1F);
    }
}
