package wafertech.client;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** 還原爐（西門子法）：高的白色機櫃，長窗裡是兩組通電發紅的 U 形矽芯，運轉時慢慢變粗，氫氣泡往上冒。 */
final class ReductionFurnaceModel {
    private static final float FRONT = Cabinet.FRONT;
    static final float TOP = 3.1F;
    private static final float WX0 = -0.85F;
    private static final float WX1 = 0.25F;
    private static final float WY0 = 0.75F;
    private static final float WY1 = 2.6F;
    private static final float ROD_Z = 0.05F;
    private static final float[] PINS = {-0.58F, -0.02F};

    private ReductionFurnaceModel() {
    }

    static void draw(ShapePainter p, float time, boolean lit, boolean cylinders) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite copper = ShapePainter.mod("copper");
        TextureAtlasSprite paint = Cabinet.paint();
        int light = p.light;

        Cabinet.plinth(p);
        Cabinet.shell(p, Cabinet.LEFT, Cabinet.BACK, Cabinet.RIGHT, FRONT, Cabinet.BOTTOM, TOP, 0.2F, 2.86F);
        Cabinet.panel(p, FRONT, -1.2F, 0.25F, WX0, TOP);
        Cabinet.panel(p, FRONT, WX0, 0.25F, WX1, WY0);
        Cabinet.panel(p, FRONT, WX0, WY1, WX1, TOP);
        Cabinet.panel(p, FRONT, WX1, 0.25F, 1.2F, TOP);
        Cabinet.frame(p, FRONT, WX0, WY0, WX1, WY1);
        Cabinet.cavity(p, FRONT, WX0, WY0, WX1, WY1, -0.4F);
        Cabinet.vents(p, 1.4F, 0.6F, -0.9F, -0.2F);
        p.box(ShapePainter.mod("hazard"), WX0, 0.55F, FRONT, WX1, 0.63F, FRONT + 0.004F);

        // 底板上的銅電極座
        p.box(copper, WX0 + 0.02F, WY0, ROD_Z - 0.2F, WX1 - 0.02F, WY0 + 0.06F, ROD_Z + 0.2F);
        // U 形矽芯：通電後發紅，一個週期裡越長越粗
        float grow = lit ? 0.03F + 0.035F * (time % 600) / 600 : 0.035F;
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        TextureAtlasSprite rod = lit ? ShapePainter.vanilla("lava_still") : ShapePainter.vanilla("iron_block");
        p.color = lit ? 0xFFFFC890 : 0xFF8C96A0;
        float top = WY1 - 0.22F;
        for (float x : PINS) {
            for (int k = -1; k <= 1; k += 2) {
                float lx = x + k * 0.12F;
                p.lathe(rod, lx, ROD_Z, WY0 + 0.06F, grow, top, grow);
            }
            p.box(rod, x - 0.12F - grow, top - grow, ROD_Z - grow, x + 0.12F + grow, top + grow, ROD_Z + grow);
        }
        // 往上冒的氫氣泡
        if (lit) {
            p.color = 0xFFFFF0DC;
            for (int i = 0; i < 10; i++) {
                float rise = (time * 0.012F + i / 10F) % 1;
                float y = WY0 + 0.1F + (WY1 - WY0 - 0.15F) * rise;
                float x = WX0 + 0.08F + (i * 0.37F % 1) * (WX1 - WX0 - 0.16F) + 0.02F * Mth.sin(time * 0.2F + i);
                p.box(paint, x - 0.016F, y, ROD_Z + 0.25F, x + 0.016F, y + 0.032F, ROD_Z + 0.28F);
            }
        }
        p.color = 0xFFFFFFFF;
        p.light = light;

        // 右邊的兩支氣體流量計，浮球跟著流量上下
        TextureAtlasSprite lamp = ShapePainter.vanilla("white_concrete");
        for (int i = 0; i < 2; i++) {
            float x = 0.55F + i * 0.3F;
            p.box(dark, x - 0.07F, 1.2F, FRONT, x + 0.07F, 2.3F, FRONT + 0.02F);
            p.color = 0xFFB8D8EC;
            p.box(lamp, x - 0.03F, 1.25F, FRONT + 0.02F, x + 0.03F, 2.25F, FRONT + 0.03F);
            float flow = lit ? 0.55F + 0.12F * Mth.sin(time * 0.11F + i * 1.7F) : 0.02F;
            float y = 1.27F + flow * 0.9F;
            p.color = i == 0 ? Cabinet.BLUE : 0xFFE04436;
            p.box(lamp, x - 0.04F, y, FRONT + 0.025F, x + 0.04F, y + 0.07F, FRONT + 0.04F);
            p.color = 0xFFFFFFFF;
        }
        for (int i = 0; i < 4; i++) {
            p.box(dark, 0.45F, 0.5F + i * 0.1F, FRONT, 1.0F, 0.55F + i * 0.1F, FRONT + 0.015F);
        }

        // 爐頂的進氣口、吊環和管線
        float cx = (WX0 + WX1) / 2;
        float cz = -0.3F;
        p.lathe(steel, cx, cz, TOP - 0.01F, 0.3F, TOP + 0.08F, 0.3F, TOP + 0.1F, 0.18F, TOP + 0.3F, 0.18F, TOP + 0.32F, 0.12F, TOP + 0.32F, 0);
        p.box(ShapePainter.mod("yellow_paint"), cx - 0.03F, TOP + 0.32F, cz - 0.1F, cx + 0.03F, TOP + 0.42F, cz + 0.1F);
        p.color = Cabinet.BLUE;
        p.tube(paint, 0.05F, false, ShapePainter.curve(new Vector3f(cx - 0.18F, TOP + 0.2F, cz),
                new Vector3f(-1.0F, TOP + 0.25F, cz), new Vector3f(-1.05F, TOP, -1.0F)));
        p.color = 0xFFFFFFFF;
        p.tube(steel, 0.05F, false, ShapePainter.curve(new Vector3f(cx + 0.18F, TOP + 0.2F, cz),
                new Vector3f(0.9F, TOP + 0.25F, cz), new Vector3f(0.95F, TOP, -1.0F)));
        for (float x : new float[]{-1.05F, 0.95F}) {
            p.lathe(dark, x, -1.0F, TOP - 0.01F, 0.09F, TOP + 0.04F, 0.09F, TOP + 0.04F, 0);
        }
    }

    static void glass(ShapePainter p) {
        Cabinet.glass(p, FRONT, WX0, WY0, WX1, WY1);
    }
}
