package wafertech.client;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * 氯化精餾塔：下面是流化床反應器的機櫃，窗裡的矽粉被氯化氫吹得上下翻騰；
 * 中間是管線平台；上面是一座細高的方形精餾塔，側窗看得到一層層塔板上的液體和往上冒的蒸氣，塔頂是冷凝器。
 */
final class ChlorinationTowerModel {
    private static final float FRONT = Cabinet.FRONT;
    private static final float WX0 = -0.9F;
    private static final float WX1 = 0.3F;
    private static final float WY0 = 0.72F;
    private static final float WY1 = 1.92F;
    /** 管線平台 */
    static final float DECK = 1.2F;
    static final float DECK_BACK = -1.2F;
    static final float DECK_FRONT = 0.6F;
    static final float DECK_TOP = 2.95F;
    /** 精餾塔，對準中間那一排方塊 */
    static final float TOWER = 0.42F;
    static final float TOWER_X = 0;
    static final float TOWER_Z = -0.25F;
    static final float TOWER_TOP = 5.75F;
    private static final float SIGHT_Y0 = 3.2F;
    private static final float SIGHT_Y1 = 5.45F;
    private static final int TRAYS = 6;

    private ChlorinationTowerModel() {
    }

    static void draw(ShapePainter p, float time, boolean lit, boolean cylinder) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite paint = Cabinet.paint();
        int light = p.light;

        // 流化床反應器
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
        bed(p, time, lit);

        // 管線平台
        Cabinet.shell(p, -DECK, DECK_BACK, DECK, DECK_FRONT, 2.2F, DECK_TOP, 0.2F, 2.76F);
        Cabinet.panel(p, DECK_FRONT, -DECK + 0.2F, 2.2F, DECK - 0.2F, DECK_TOP);
        p.box(dark, -0.8F, 2.45F, DECK_FRONT, 0.8F, 2.49F, DECK_FRONT + 0.01F);

        // 精餾塔：每隔一段有塔板的接縫，正面一條長窗
        float x0 = TOWER_X - TOWER;
        float x1 = TOWER_X + TOWER;
        float z0 = TOWER_Z - TOWER;
        float z1 = TOWER_Z + TOWER;
        Cabinet.shell(p, x0, z0, x1, z1, DECK_TOP, TOWER_TOP, 0.1F, 5.52F);
        Cabinet.panel(p, z1, x0 + 0.1F, DECK_TOP, TOWER_X - 0.13F, TOWER_TOP);
        Cabinet.panel(p, z1, TOWER_X + 0.13F, DECK_TOP, x1 - 0.1F, TOWER_TOP);
        Cabinet.panel(p, z1, TOWER_X - 0.13F, DECK_TOP, TOWER_X + 0.13F, SIGHT_Y0);
        Cabinet.panel(p, z1, TOWER_X - 0.13F, SIGHT_Y1, TOWER_X + 0.13F, TOWER_TOP);
        Cabinet.frame(p, z1, TOWER_X - 0.13F, SIGHT_Y0, TOWER_X + 0.13F, SIGHT_Y1);
        Cabinet.cavity(p, z1, TOWER_X - 0.13F, SIGHT_Y0, TOWER_X + 0.13F, SIGHT_Y1, TOWER_Z);
        trays(p, time, lit);

        // 塔頂冷凝器：橫躺的冷凝管，藍色冷卻水管接回平台
        float top = TOWER_TOP;
        p.lathe(steel, TOWER_X, TOWER_Z, top - 0.01F, 0.2F, top + 0.12F, 0.2F, top + 0.12F, 0);
        p.color = Cabinet.WHITE;
        p.cabinet(paint, -0.6F, TOWER_Z - 0.17F, 0.6F, TOWER_Z + 0.17F, top + 0.12F, top + 0.42F, 0.12F, true);
        p.box(paint, -0.48F, top + 0.12F, TOWER_Z + 0.11F, 0.48F, top + 0.42F, TOWER_Z + 0.17F);
        p.color = Cabinet.BLUE;
        p.box(paint, -0.605F, top + 0.22F, TOWER_Z - 0.175F, 0.605F, top + 0.27F, TOWER_Z + 0.175F);
        p.tube(paint, 0.045F, false, ShapePainter.curve(new Vector3f(0.6F, top + 0.3F, TOWER_Z),
                new Vector3f(0.95F, top + 0.2F, TOWER_Z), new Vector3f(0.95F, DECK_TOP, -0.85F)));
        p.color = 0xFFFFFFFF;
        p.lathe(dark, 0.95F, -0.85F, DECK_TOP - 0.01F, 0.08F, DECK_TOP + 0.05F, 0.08F, DECK_TOP + 0.05F, 0);
        // 回流管：冷凝下來的三氯矽烷流回塔裡
        p.tube(steel, 0.035F, false, ShapePainter.curve(new Vector3f(-0.6F, top + 0.27F, TOWER_Z),
                new Vector3f(-0.75F, top, TOWER_Z), new Vector3f(x0, 5.2F, TOWER_Z)));
        // 產品管：從塔底送到平台右前方的灌裝口
        p.tube(steel, 0.04F, false, ShapePainter.curve(new Vector3f(x1, 3.3F, TOWER_Z),
                new Vector3f(0.8F, 3.3F, TOWER_Z), new Vector3f(0.8F, DECK_TOP, 0.2F)));
        p.lathe(steel, 0.8F, 0.2F, DECK_TOP - 0.01F, 0.12F, DECK_TOP + 0.05F, 0.12F, DECK_TOP + 0.07F, 0.07F, DECK_TOP + 0.07F, 0);
        // 氯化氫進氣管：從平台左側接到反應器
        p.color = 0xFFC8C84A;
        p.tube(paint, 0.04F, false, ShapePainter.curve(new Vector3f(-0.85F, DECK_TOP, -0.85F),
                new Vector3f(-0.85F, DECK_TOP + 0.35F, TOWER_Z), new Vector3f(x0, 3.4F, TOWER_Z)));
        p.color = 0xFFFFFFFF;
        p.lathe(dark, -0.85F, -0.85F, DECK_TOP - 0.01F, 0.08F, DECK_TOP + 0.05F, 0.08F, DECK_TOP + 0.05F, 0);

        // 右邊面板：反應器溫度和塔頂壓力
        p.box(dark, 0.5F, 1.25F, FRONT, 1.05F, 1.85F, FRONT + 0.02F);
        TextureAtlasSprite lamp = ShapePainter.vanilla("white_concrete");
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        p.color = lit ? 0xFFFFB52E : 0xFF30363A;
        p.box(lamp, 0.56F, 1.6F, FRONT + 0.02F, 0.56F + 0.43F * (lit ? 0.62F + 0.04F * Mth.sin(time * 0.2F) : 0.1F), 1.76F, FRONT + 0.03F);
        p.color = lit ? 0xFF55D860 : 0xFF30363A;
        p.box(lamp, 0.56F, 1.34F, FRONT + 0.02F, 0.56F + 0.43F * (lit ? 0.45F + 0.08F * Mth.sin(time * 0.07F) : 0.1F), 1.5F, FRONT + 0.03F);
        p.color = 0xFFFFFFFF;
        p.light = light;
        for (int i = 0; i < 5; i++) {
            p.box(dark, 0.55F, 0.45F + i * 0.1F, FRONT, 1.0F, 0.5F + i * 0.1F, FRONT + 0.015F);
        }
    }

    /** 流化床：底下的加熱板，矽粉在氣流裡上下翻滾，氣泡往上冒。 */
    private static void bed(ShapePainter p, float time, boolean lit) {
        TextureAtlasSprite s = ShapePainter.vanilla("white_concrete");
        int light = p.light;
        float floor = WY0 + 0.06F;
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        p.color = lit ? 0xFFE8641A : 0xFF5A4A40;
        p.box(s, WX0 + 0.04F, WY0, -0.45F, WX1 - 0.04F, floor, FRONT - 0.1F);
        p.light = light;
        p.color = 0xFF7C848C;
        p.box(ShapePainter.vanilla("gravel"), WX0 + 0.04F, floor, -0.45F, WX1 - 0.04F, floor + 0.12F, FRONT - 0.1F);
        for (int i = 0; i < 28; i++) {
            float seed = i * 1.618F;
            float x = WX0 + 0.08F + (seed % 1) * (WX1 - WX0 - 0.16F);
            float z = -0.35F + ((i * 0.37F) % 1) * 0.95F;
            float h = lit ? 0.5F * Math.abs(Mth.sin(time * 0.09F + i * 1.3F)) * (0.4F + (i * 0.53F % 1)) : 0;
            float y = floor + 0.12F + h;
            p.color = i % 3 == 0 ? 0xFF9AA2A8 : 0xFF6A7278;
            p.box(s, x - 0.025F, y, z - 0.025F, x + 0.025F, y + 0.05F, z + 0.025F);
        }
        if (lit) {
            p.color = 0xFFE6EBC0;
            for (int i = 0; i < 8; i++) {
                float rise = (time * 0.015F + i / 8F) % 1;
                float y = floor + 0.15F + rise * (WY1 - floor - 0.2F);
                float x = WX0 + 0.1F + (i * 0.29F % 1) * (WX1 - WX0 - 0.2F) + 0.02F * Mth.sin(time * 0.3F + i);
                p.box(s, x - 0.02F, y, FRONT - 0.2F, x + 0.02F, y + 0.04F, FRONT - 0.16F);
            }
        }
        p.color = 0xFFFFFFFF;
    }

    /** 塔窗裡：每層塔板積著一層液體，運轉時液體往下滴、蒸氣往上冒。 */
    private static void trays(ShapePainter p, float time, boolean lit) {
        TextureAtlasSprite s = ShapePainter.vanilla("white_concrete");
        float z1 = TOWER_Z + TOWER;
        float x0 = TOWER_X - 0.13F;
        float x1 = TOWER_X + 0.13F;
        float step = (SIGHT_Y1 - SIGHT_Y0) / TRAYS;
        for (int i = 0; i < TRAYS; i++) {
            float y = SIGHT_Y0 + i * step;
            p.color = 0xFF8D969C;
            p.box(s, x0, y + 0.02F, TOWER_Z, x1, y + 0.04F, z1 - 0.07F);
            float level = lit ? 0.04F + 0.015F * Mth.sin(time * 0.2F + i) : 0.025F;
            p.color = 0xFFB9D9C8;
            p.box(s, x0, y + 0.04F, TOWER_Z, x1, y + 0.04F + level, z1 - 0.07F);
            if (lit) {
                // 從塔板邊緣往下滴
                float fall = (time * 0.03F + i * 0.37F) % 1;
                float dy = y + 0.04F - fall * (step - 0.04F);
                p.box(s, x1 - 0.04F, dy - 0.03F, z1 - 0.12F, x1 - 0.025F, dy, z1 - 0.105F);
                // 蒸氣泡往上冒
                p.color = 0xFFEEF2F4;
                float rise = (time * 0.04F + i * 0.61F) % 1;
                float by = y + 0.07F + rise * (step - 0.1F);
                float bx = x0 + 0.05F + 0.02F * Mth.sin(time * 0.4F + i);
                p.box(s, bx - 0.018F, by, z1 - 0.12F, bx + 0.018F, by + 0.036F, z1 - 0.1F);
            }
        }
        p.color = 0xFFFFFFFF;
    }

    static void glass(ShapePainter p) {
        Cabinet.glass(p, FRONT, WX0, WY0, WX1, WY1);
        Cabinet.glass(p, TOWER_Z + TOWER, TOWER_X - 0.13F, SIGHT_Y0, TOWER_X + 0.13F, SIGHT_Y1);
    }
}
