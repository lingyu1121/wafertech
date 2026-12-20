package wafertech.client;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** 每台機器共用的機櫃零件：底座、白色圓角外殼、正面面板、窗框和散熱柵。 */
final class Cabinet {
    static final int WHITE = 0xFFE4E8EA;
    static final int BLUE = 0xFF2F6CA8;
    /** 下半部機身的範圍，和切割機一樣。 */
    static final float LEFT = -1.4F;
    static final float RIGHT = 1.4F;
    static final float BACK = -1.35F;
    static final float FRONT = 0.8F;
    static final float BOTTOM = 0.25F;

    private Cabinet() {
    }

    static TextureAtlasSprite paint() {
        return ShapePainter.vanilla("white_concrete");
    }

    /** 深色底架與四支可調腳。 */
    static void plinth(ShapePainter p) {
        TextureAtlasSprite rubber = ShapePainter.mod("rubber");
        p.box(ShapePainter.mod("dark_steel"), -1.3F, 0.1F, -1.25F, 1.3F, BOTTOM + 0.01F, 0.72F);
        for (int x = -1; x <= 1; x += 2) {
            for (float z : new float[]{-1.1F, 0.55F}) {
                p.lathe(rubber, x * 1.12F, z, 0, 0.13F, 0.04F, 0.13F, 0.05F, 0.06F, 0.12F, 0.06F);
            }
        }
    }

    /** 白色圓角外殼（正面開口），band 是藍色飾帶的下緣，小於 0 就不畫。 */
    static void shell(ShapePainter p, float x0, float z0, float x1, float z1, float y0, float y1, float r, float band) {
        TextureAtlasSprite paint = paint();
        p.color = WHITE;
        p.cabinet(paint, x0, z0, x1, z1, y0, y1, r, true);
        if (band >= 0) {
            p.color = BLUE;
            p.cabinet(paint, x0 - 0.005F, z0 - 0.005F, x1 + 0.005F, z1 + 0.005F, band, band + 0.08F, r, false);
            p.box(paint, x0 + r, band, z1 - 0.01F, x1 - r, band + 0.08F, z1 + 0.005F);
        }
        p.color = 0xFFFFFFFF;
    }

    /** 正面的一塊白色面板。 */
    static void panel(ShapePainter p, float z, float x0, float y0, float x1, float y1) {
        p.color = WHITE;
        p.box(paint(), x0, y0, z - 0.06F, x1, y1, z);
        p.color = 0xFFFFFFFF;
    }

    /** 窗戶四周的深色框。 */
    static void frame(ShapePainter p, float z, float x0, float y0, float x1, float y1) {
        TextureAtlasSprite s = ShapePainter.mod("dark_steel");
        float w = 0.045F;
        p.box(s, x0 - w, y0 - w, z - 0.01F, x1 + w, y0, z + 0.03F);
        p.box(s, x0 - w, y1, z - 0.01F, x1 + w, y1 + w, z + 0.03F);
        p.box(s, x0 - w, y0, z - 0.01F, x0, y1, z + 0.03F);
        p.box(s, x1, y0, z - 0.01F, x1 + w, y1, z + 0.03F);
    }

    /** 窗戶後面的深色腔體，讓窗裡看起來有深度。 */
    static void cavity(ShapePainter p, float z, float x0, float y0, float x1, float y1, float back) {
        TextureAtlasSprite s = ShapePainter.mod("dark_steel");
        p.box(s, x0 - 0.04F, y0 - 0.04F, back - 0.04F, x1 + 0.04F, y1 + 0.04F, back);
        p.box(s, x0 - 0.04F, y0 - 0.04F, back, x1 + 0.04F, y0, z - 0.06F);
        p.box(s, x0 - 0.04F, y1, back, x1 + 0.04F, y1 + 0.04F, z - 0.06F);
        p.box(s, x0 - 0.04F, y0, back, x0, y1, z - 0.06F);
        p.box(s, x1, y0, back, x1 + 0.04F, y1, z - 0.06F);
    }

    /** 兩側的散熱柵。 */
    static void vents(ShapePainter p, float x, float y, float z0, float z1) {
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        for (int side = -1; side <= 1; side += 2) {
            float inner = side * (x - 0.01F);
            float outer = side * (x + 0.01F);
            for (int i = 0; i < 6; i++) {
                float h = y + i * 0.09F;
                p.box(dark, Math.min(inner, outer), h, z0, Math.max(inner, outer), h + 0.045F, z1);
            }
        }
    }

    /** 半透明的窗玻璃，要在其他東西畫完之後才畫。 */
    static void glass(ShapePainter p, float z, float x0, float y0, float x1, float y1) {
        p.color = 0x38406078;
        p.box(paint(), x0, y0, z - 0.005F, x1, y1, z);
        p.color = 0xFFFFFFFF;
    }
}
