package wafertech.client;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** 蒸發池：白色的矮機櫃，上面是一整池水，底下加熱；運轉時冒水氣，刮板來回把池邊的鹽刮起來。 */
final class EvaporationPondModel {
    private static final float FRONT = Cabinet.FRONT;
    private static final float FLOOR = 1.0F;
    private static final float RIM = 1.95F;
    /** 和中間那格真正的水方塊同高。 */
    private static final float WATER = 1.89F;
    private static final float WALL = 0.08F;
    private static final int SALT_TIME = 200;

    private EvaporationPondModel() {
    }

    static void draw(ShapePainter p, float time, boolean lit) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite paint = Cabinet.paint();
        int light = p.light;
        float x0 = Cabinet.LEFT;
        float x1 = Cabinet.RIGHT;
        float z0 = Cabinet.BACK;

        // 下半部：加熱器機櫃，正面有發紅的散熱柵
        Cabinet.plinth(p);
        Cabinet.shell(p, x0, z0, x1, FRONT, Cabinet.BOTTOM, FLOOR, 0.2F, 0.82F);
        Cabinet.panel(p, FRONT, -1.2F, 0.25F, -0.3F, FLOOR);
        Cabinet.panel(p, FRONT, 0.6F, 0.25F, 1.2F, FLOOR);
        Cabinet.panel(p, FRONT, -0.3F, 0.25F, 0.6F, 0.4F);
        Cabinet.panel(p, FRONT, -0.3F, 0.72F, 0.6F, FLOOR);
        p.box(dark, -0.3F, 0.4F, FRONT - 0.2F, 0.6F, 0.72F, FRONT - 0.18F);
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        p.color = lit ? 0xFFFF7A2A : 0xFF4A3A34;
        p.box(paint, -0.28F, 0.42F, FRONT - 0.18F, 0.58F, 0.7F, FRONT - 0.17F);
        p.color = 0xFFFFFFFF;
        p.light = light;
        for (int i = 0; i < 5; i++) {
            float y = 0.43F + i * 0.06F;
            p.box(dark, -0.3F, y, FRONT - 0.02F, 0.6F, y + 0.03F, FRONT);
        }
        Cabinet.frame(p, FRONT, -0.3F, 0.4F, 0.6F, 0.72F);
        Cabinet.vents(p, 1.4F, 0.4F, -0.9F, -0.2F);

        // 上半部：開口的池子，外面白、裡面深色
        p.color = Cabinet.WHITE;
        p.cabinet(paint, x0, z0, x1, FRONT, FLOOR, RIM, 0.2F, false);
        p.box(paint, x0 + 0.2F, FLOOR, FRONT - 0.06F, x1 - 0.2F, RIM, FRONT);
        p.color = Cabinet.BLUE;
        p.cabinet(paint, x0 - 0.005F, z0 - 0.005F, x1 + 0.005F, FRONT + 0.005F, 1.72F, 1.8F, 0.2F, false);
        p.box(paint, x0 + 0.2F, 1.72F, FRONT - 0.01F, x1 - 0.2F, 1.8F, FRONT + 0.005F);
        p.color = 0xFFFFFFFF;
        float ix0 = x0 + WALL;
        float ix1 = x1 - WALL;
        float iz0 = z0 + WALL;
        float iz1 = FRONT - WALL;
        p.box(dark, ix0, FLOOR, iz0, ix1, FLOOR + 0.02F, iz1);
        p.box(dark, x0 + 0.04F, FLOOR, iz0, ix0, RIM, iz1);
        p.box(dark, ix1, FLOOR, iz0, x1 - 0.04F, RIM, iz1);
        p.box(dark, ix0, FLOOR, z0 + 0.04F, ix1, RIM, iz0);
        p.box(dark, ix0, FLOOR, iz1, ix1, RIM, FRONT - 0.04F);
        p.color = Cabinet.WHITE;
        p.box(paint, x0 + 0.1F, RIM, z0 + 0.04F, x1 - 0.1F, RIM + 0.02F, iz0);
        p.box(paint, x0 + 0.1F, RIM, iz1, x1 - 0.1F, RIM + 0.02F, FRONT);
        p.box(paint, x0 + 0.04F, RIM, iz0, ix0, RIM + 0.02F, iz1);
        p.box(paint, ix1, RIM, iz0, x1 - 0.04F, RIM + 0.02F, iz1);
        p.color = 0xFFFFFFFF;

        water(p, time);
        // 池邊結出來的鹽，一個週期裡越積越多，刮走後重新開始
        float cycle = (time % SALT_TIME) / SALT_TIME;
        float crust = lit ? 0.06F + 0.16F * cycle : 0.1F;
        TextureAtlasSprite salt = ShapePainter.vanilla("white_concrete");
        p.color = 0xFFF4F6F6;
        p.box(salt, ix0, WATER - 0.01F, iz0, ix1, WATER + 0.018F, iz0 + crust);
        p.box(salt, ix0, WATER - 0.01F, iz1 - crust, ix1, WATER + 0.018F, iz1);
        p.box(salt, ix0, WATER - 0.01F, iz0 + crust, ix0 + crust, WATER + 0.018F, iz1 - crust);
        p.box(salt, ix1 - crust, WATER - 0.01F, iz0 + crust, ix1, WATER + 0.018F, iz1 - crust);
        p.color = 0xFFFFFFFF;

        // 沿著兩側池邊來回移動的刮板
        float sweep = lit ? 0.5F - 0.5F * Mth.cos(time * Mth.TWO_PI / SALT_TIME) : 0;
        float bz = Mth.lerp(sweep, iz0 + 0.15F, iz1 - 0.15F);
        p.box(steel, x0 + 0.02F, RIM + 0.02F, z0 + 0.1F, x0 + 0.1F, RIM + 0.06F, FRONT - 0.1F);
        p.box(steel, x1 - 0.1F, RIM + 0.02F, z0 + 0.1F, x1 - 0.02F, RIM + 0.06F, FRONT - 0.1F);
        p.box(ShapePainter.mod("yellow_paint"), x0 + 0.02F, RIM + 0.06F, bz - 0.08F, x1 - 0.02F, RIM + 0.16F, bz + 0.08F);
        p.box(dark, ix0 + 0.02F, WATER - 0.02F, bz - 0.015F, ix1 - 0.02F, RIM + 0.06F, bz + 0.015F);
        for (int side = -1; side <= 1; side += 2) {
            float x = side < 0 ? x0 + 0.06F : x1 - 0.06F;
            p.box(dark, x - 0.06F, RIM + 0.02F, bz - 0.1F, x + 0.06F, RIM + 0.2F, bz + 0.1F);
        }

        // 運轉時水面冒出的水氣
        if (lit) {
            p.color = 0xFFF0F4F6;
            for (int i = 0; i < 12; i++) {
                float rise = (time * 0.02F + i / 12F) % 1;
                float x = ix0 + 0.2F + (i * 0.618F % 1) * (ix1 - ix0 - 0.4F);
                float z = iz0 + 0.25F + (i * 0.37F % 1) * (iz1 - iz0 - 0.5F);
                float y = WATER + 0.05F + rise * 0.8F;
                float s = 0.03F * (1 - rise) + 0.01F;
                p.box(paint, x - s, y, z - s, x + s, y + 2 * s, z + s);
            }
            p.color = 0xFFFFFFFF;
        }

        // 後面接進來的補水管
        p.color = Cabinet.BLUE;
        p.tube(paint, 0.05F, false, ShapePainter.curve(new Vector3f(0.9F, 0.6F, z0 - 0.02F),
                new Vector3f(0.9F, RIM + 0.4F, z0 - 0.08F), new Vector3f(0.9F, RIM + 0.1F, z0 + 0.3F)));
        p.color = 0xFFFFFFFF;
        p.lathe(steel, 0.9F, z0 + 0.3F, RIM + 0.02F, 0.07F, RIM + 0.12F, 0.07F, RIM + 0.12F, 0);
    }

    /** 整池水面。畫成不透明，剛好蓋住結構中間那格真正的水方塊，看不出接縫。 */
    private static void water(ShapePainter p, float time) {
        float ripple = 0.003F * Mth.sin(time * 0.15F);
        p.color = 0xFF3A6FD0;
        p.box(ShapePainter.vanilla("water_still"), Cabinet.LEFT + WALL, WATER - 0.05F, Cabinet.BACK + WALL,
                Cabinet.RIGHT - WALL, WATER + 0.008F + ripple, FRONT - WALL);
        p.color = 0xFFFFFFFF;
    }
}
