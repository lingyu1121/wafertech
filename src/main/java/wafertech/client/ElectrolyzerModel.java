package wafertech.client;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * 電解槽：窗裡是一槽電解液，中間一道隔膜，左邊冒氫氣、右邊冒氯氣；
 * 上面的平台有兩個方形儲氣槽，中間的合成爐把兩種氣體燒成氯化氫。
 */
final class ElectrolyzerModel {
    private static final float FRONT = Cabinet.FRONT;
    private static final float WX0 = -0.95F;
    private static final float WX1 = 0.35F;
    private static final float WY0 = 0.7F;
    private static final float WY1 = 1.95F;
    /** 窗後面只留淺淺一層，擋住結構正中間那格真正的水。 */
    private static final float WINDOW_BACK = 0.52F;
    static final float DECK = 1.2F;
    static final float DECK_BACK = -1.2F;
    static final float DECK_FRONT = 0.6F;
    static final float DECK_TOP = 2.85F;
    private static final int HYDROGEN = 0xFFE8ECEE;
    private static final int CHLORINE = 0xFFC8D84A;

    private ElectrolyzerModel() {
    }

    static void draw(ShapePainter p, float time, boolean lit, boolean cylinder) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite paint = Cabinet.paint();
        int light = p.light;

        // 下半部：電解槽機櫃
        Cabinet.plinth(p);
        Cabinet.shell(p, Cabinet.LEFT, Cabinet.BACK, Cabinet.RIGHT, FRONT, Cabinet.BOTTOM, 2.2F, 0.2F, 1.98F);
        Cabinet.panel(p, FRONT, -1.2F, 0.25F, WX0, 2.2F);
        Cabinet.panel(p, FRONT, WX0, 0.25F, WX1, WY0);
        Cabinet.panel(p, FRONT, WX0, WY1, WX1, 2.2F);
        Cabinet.panel(p, FRONT, WX1, 0.25F, 1.2F, 2.2F);
        Cabinet.frame(p, FRONT, WX0, WY0, WX1, WY1);
        Cabinet.cavity(p, FRONT, WX0, WY0, WX1, WY1, WINDOW_BACK);
        Cabinet.vents(p, 1.4F, 0.5F, -0.9F, -0.2F);
        p.box(ShapePainter.mod("hazard"), WX0, 0.5F, FRONT, WX1, 0.58F, FRONT + 0.004F);
        cell(p, time, lit);

        // 右邊面板：電流表和兩種氣體的壓力
        p.box(dark, 0.5F, 1.2F, FRONT, 1.05F, 1.9F, FRONT + 0.02F);
        TextureAtlasSprite lamp = ShapePainter.vanilla("white_concrete");
        float[] levels = {lit ? 0.7F + 0.05F * Mth.sin(time * 0.3F) : 0.05F, lit ? 0.55F + 0.06F * Mth.sin(time * 0.11F) : 0.2F, lit ? 0.5F + 0.06F * Mth.sin(time * 0.13F + 1) : 0.2F};
        int[] colors = {0xFFFFB52E, HYDROGEN, CHLORINE};
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        for (int i = 0; i < 3; i++) {
            float y = 1.7F - i * 0.2F;
            p.color = i == 0 && !lit ? 0xFF30363A : colors[i];
            p.box(lamp, 0.56F, y, FRONT + 0.02F, 0.56F + 0.43F * levels[i], y + 0.12F, FRONT + 0.03F);
        }
        p.color = 0xFFFFFFFF;
        p.light = light;
        for (int i = 0; i < 5; i++) {
            p.box(dark, 0.55F, 0.45F + i * 0.1F, FRONT, 1.0F, 0.5F + i * 0.1F, FRONT + 0.015F);
        }
        // 直流電源的粗電纜，從側面接進槽體
        p.color = 0xFF2A2E32;
        p.tube(paint, 0.05F, false, ShapePainter.curve(new Vector3f(-1.42F, 0.6F, -0.9F),
                new Vector3f(-1.7F, 1.2F, -0.9F), new Vector3f(-1.42F, 1.7F, -0.5F)));
        p.color = 0xFFFFFFFF;
        p.box(ShapePainter.mod("copper"), -1.44F, 1.6F, -0.62F, -1.4F, 1.8F, -0.38F);

        // 上半部：管線平台
        Cabinet.shell(p, -DECK, DECK_BACK, DECK, DECK_FRONT, 2.2F, DECK_TOP, 0.2F, 2.68F);
        Cabinet.panel(p, DECK_FRONT, -DECK + 0.2F, 2.2F, DECK - 0.2F, DECK_TOP);
        p.box(dark, -0.8F, 2.42F, DECK_FRONT, 0.8F, 2.46F, DECK_FRONT + 0.01F);

        // 兩個方形儲氣槽：左邊氫氣、右邊氯氣
        tank(p, -0.72F, HYDROGEN, 0xFFC0392B, time, lit);
        tank(p, 0.72F, CHLORINE, 0xFF7A8A20, time, lit);

        // 中間的氯化氫合成爐，運轉時小窗透出火光
        float bz = -0.15F;
        p.color = Cabinet.WHITE;
        block(p, -0.26F, bz - 0.26F, 0.26F, bz + 0.26F, DECK_TOP, DECK_TOP + 0.5F, 0.08F, true);
        p.color = Cabinet.BLUE;
        block(p, -0.265F, bz - 0.265F, 0.265F, bz + 0.265F, DECK_TOP + 0.36F, DECK_TOP + 0.41F, 0.08F, false);
        p.color = 0xFFFFFFFF;
        p.box(dark, -0.14F, DECK_TOP + 0.1F, bz + 0.26F, 0.14F, DECK_TOP + 0.3F, bz + 0.27F);
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        float flame = lit ? 0.7F + 0.3F * Mth.sin(time * 0.9F) * Mth.sin(time * 0.37F) : 0;
        p.color = lit ? 0xFFFF001F | (int) ((0.45F + 0.25F * flame) * 255) << 8 : 0xFF3A2E28;
        p.box(lamp, -0.12F, DECK_TOP + 0.12F, bz + 0.27F, 0.12F, DECK_TOP + 0.28F, bz + 0.275F);
        p.color = 0xFFFFFFFF;
        p.light = light;
        p.lathe(steel, 0, bz, DECK_TOP + 0.5F, 0.07F, DECK_TOP + 0.62F, 0.07F, DECK_TOP + 0.62F, 0);

        // 兩條進氣管接到合成爐，一條產品管接到前面的灌裝口
        p.color = 0xFFD8DCDE;
        p.tube(paint, 0.04F, false, ShapePainter.curve(new Vector3f(-0.42F, DECK_TOP + 0.45F, bz),
                new Vector3f(-0.34F, DECK_TOP + 0.45F, bz), new Vector3f(-0.26F, DECK_TOP + 0.25F, bz)));
        p.color = CHLORINE;
        p.tube(paint, 0.04F, false, ShapePainter.curve(new Vector3f(0.42F, DECK_TOP + 0.45F, bz),
                new Vector3f(0.34F, DECK_TOP + 0.45F, bz), new Vector3f(0.26F, DECK_TOP + 0.25F, bz)));
        p.color = 0xFFFFFFFF;
        p.tube(steel, 0.035F, false, ShapePainter.curve(new Vector3f(0, DECK_TOP + 0.62F, bz),
                new Vector3f(0, DECK_TOP + 0.75F, 0.35F), new Vector3f(0, DECK_TOP, 0.4F)));
        p.lathe(steel, 0, 0.4F, DECK_TOP - 0.01F, 0.1F, DECK_TOP + 0.05F, 0.1F, DECK_TOP + 0.07F, 0.06F, DECK_TOP + 0.07F, 0);
        // 槽體冒出來的兩條氣管，從平台後面爬上儲氣槽
        p.tube(steel, 0.035F, false, ShapePainter.curve(new Vector3f(-0.72F, DECK_TOP, -1.0F),
                new Vector3f(-0.72F, DECK_TOP + 0.3F, -1.05F), new Vector3f(-0.72F, DECK_TOP + 0.55F, -0.72F)));
        p.tube(steel, 0.035F, false, ShapePainter.curve(new Vector3f(0.72F, DECK_TOP, -1.0F),
                new Vector3f(0.72F, DECK_TOP + 0.3F, -1.05F), new Vector3f(0.72F, DECK_TOP + 0.55F, -0.72F)));
    }

    /** 圓角方塊；ShapePainter.cabinet 不畫正面，這裡補上。 */
    private static void block(ShapePainter p, float x0, float z0, float x1, float z1, float y0, float y1, float r, boolean roof) {
        p.cabinet(Cabinet.paint(), x0, z0, x1, z1, y0, y1, r, roof);
        p.box(Cabinet.paint(), x0 + r, y0, z1 - 0.01F, x1 - r, y1, z1);
    }

    /** 方形儲氣槽，正面有壓力錶。運轉時錶針跟著抖。 */
    private static void tank(ShapePainter p, float x, int color, int band, float time, boolean lit) {
        TextureAtlasSprite paint = Cabinet.paint();
        float z = -0.45F;
        float r = 0.3F;
        p.color = color;
        block(p, x - r, z - r, x + r, z + r, DECK_TOP, DECK_TOP + 0.75F, 0.1F, true);
        p.color = band;
        block(p, x - r - 0.005F, z - r - 0.005F, x + r + 0.005F, z + r + 0.005F, DECK_TOP + 0.55F, DECK_TOP + 0.6F, 0.1F, false);
        p.color = 0xFFFFFFFF;
        // 正面的小壓力錶
        float y = DECK_TOP + 0.3F;
        p.box(ShapePainter.mod("dark_steel"), x - 0.12F, y - 0.12F, z + r, x + 0.12F, y + 0.12F, z + r + 0.02F);
        p.box(ShapePainter.vanilla("white_concrete"), x - 0.1F, y - 0.1F, z + r + 0.02F, x + 0.1F, y + 0.1F, z + r + 0.025F);
        float angle = lit ? 0.6F + 0.08F * Mth.sin(time * 0.5F + x) : -0.9F;
        float nx = 0.08F * Mth.sin(angle);
        float ny = 0.08F * Mth.cos(angle);
        p.color = 0xFFD03A2C;
        p.box(ShapePainter.vanilla("white_concrete"), x + nx * 0.5F - 0.012F, y + ny * 0.5F - 0.012F, z + r + 0.025F,
                x + nx * 0.5F + 0.012F, y + ny * 0.5F + 0.012F, z + r + 0.03F);
        p.box(ShapePainter.vanilla("white_concrete"), x + nx - 0.01F, y + ny - 0.01F, z + r + 0.025F, x + nx + 0.01F, y + ny + 0.01F, z + r + 0.03F);
        p.color = 0xFFFFFFFF;
    }

    /** 窗裡的電解液：左邊陰極冒氫氣，右邊陽極冒黃綠色的氯氣，中間隔膜分開。 */
    private static void cell(ShapePainter p, float time, boolean lit) {
        TextureAtlasSprite s = ShapePainter.vanilla("white_concrete");
        float surface = WY1 - 0.3F + (lit ? 0.01F * Mth.sin(time * 0.25F) : 0);
        float mid = (WX0 + WX1) / 2;
        // 液體：只畫正面看得到的那層
        p.color = 0xFF3D78B8;
        p.box(ShapePainter.vanilla("water_still"), WX0 + 0.03F, WY0 + 0.03F, WINDOW_BACK + 0.01F, WX1 - 0.03F, surface, FRONT - 0.08F);
        // 隔膜
        p.color = 0xFFE4E8EA;
        p.box(s, mid - 0.015F, WY0 + 0.03F, WINDOW_BACK + 0.01F, mid + 0.015F, WY1 - 0.08F, FRONT - 0.07F);
        // 兩片電極板
        p.color = 0xFF4A5258;
        p.box(ShapePainter.mod("dark_steel"), WX0 + 0.12F, WY0 + 0.12F, WINDOW_BACK + 0.04F, WX0 + 0.16F, WY1 - 0.05F, FRONT - 0.12F);
        p.color = 0xFFFFFFFF;
        p.box(ShapePainter.mod("copper"), WX1 - 0.16F, WY0 + 0.12F, WINDOW_BACK + 0.04F, WX1 - 0.12F, WY1 - 0.05F, FRONT - 0.12F);
        if (!lit) {
            p.color = 0xFFFFFFFF;
            return;
        }
        for (int i = 0; i < 16; i++) {
            boolean chlorine = i % 2 == 1;
            float rise = (time * (chlorine ? 0.022F : 0.03F) + i * 0.137F) % 1;
            float x0 = chlorine ? WX1 - 0.2F : WX0 + 0.2F;
            float x = x0 + (chlorine ? -1 : 1) * ((i * 0.31F) % 1) * 0.35F + 0.015F * Mth.sin(time * 0.4F + i);
            float y = WY0 + 0.15F + rise * (surface - WY0 - 0.2F);
            float r = 0.018F + 0.012F * rise;
            p.color = chlorine ? CHLORINE : HYDROGEN;
            p.box(s, x - r, y, FRONT - 0.13F, x + r, y + 2 * r, FRONT - 0.1F);
        }
        p.color = 0xFFFFFFFF;
    }

    static void glass(ShapePainter p) {
        Cabinet.glass(p, FRONT, WX0, WY0, WX1, WY1);
    }
}
