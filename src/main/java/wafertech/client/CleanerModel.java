package wafertech.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.joml.Vector3f;

/**
 * 清洗機（濕式清洗台）：大窗裡一排三個槽，左邊加熱的 SC-1、中間純水沖洗槽（就是結構裡那格水）、
 * 右邊 SC-2 鹽酸槽。頂上的吊臂夾著晶圓匣，依序泡進每一槽。
 */
final class CleanerModel {
    private static final int WHITE = 0xFFE4E8EA;
    private static final int BLUE = 0xFF2F6CA8;
    private static final int TANK = 0xFFC9CED1;
    private static final int PFA = 0xFFF2F2EC;
    private static final int WAFER = 0xFFC8D4E0;
    private static final float FRONT = 0.8F;
    private static final float TOP = 2.85F;
    private static final float WIN_X = 1.1F;
    private static final float WIN_LOW = 0.95F;
    private static final float WIN_HIGH = 2.6F;
    private static final float[] TANKS = {-0.8F, 0, 0.8F};
    /** 槽的半寬：中間那槽圍住真正的水方塊，兩邊比較窄。 */
    private static final float[] HALF = {0.2F, 0.475F, 0.2F};
    private static final float TANK_BACK = -0.45F;
    private static final float TANK_FRONT = 0.485F;
    private static final float TANK_LOW = 1.0F;
    private static final float RIM = 1.95F;
    private static final float LIQUID = 1.84F;
    private static final float BEAM = 2.45F;
    private static final int DOWN = 8;
    private static final int SOAK = 20;
    private static final int UP = 8;
    private static final int MOVE = 8;
    private static final int STEP = DOWN + SOAK + UP + MOVE;
    private static final int CYCLE = STEP * 3;

    private CleanerModel() {
    }

    static void draw(ShapePainter p, PoseStack pose, float time, boolean lit) {
        TextureAtlasSprite steel = ShapePainter.mod("steel_plate");
        TextureAtlasSprite dark = ShapePainter.mod("dark_steel");
        TextureAtlasSprite paint = Cabinet.paint();

        Cabinet.plinth(p);
        p.color = WHITE;
        p.cabinet(paint, -1.4F, -1.35F, 1.4F, FRONT, 0.25F, TOP, 0.2F, true);
        front(p, paint, -1.2F, 0.25F, -WIN_X, TOP);
        front(p, paint, WIN_X, 0.25F, 1.2F, TOP);
        front(p, paint, -WIN_X, 0.25F, WIN_X, WIN_LOW);
        front(p, paint, -WIN_X, WIN_HIGH, WIN_X, TOP);
        p.color = BLUE;
        p.cabinet(paint, -1.405F, -1.355F, 1.405F, FRONT + 0.005F, 2.66F, 2.74F, 0.2F, false);
        p.box(paint, -1.2F, 2.66F, FRONT - 0.01F, 1.2F, 2.74F, FRONT + 0.005F);
        p.color = 0xFFFFFFFF;
        Cabinet.vents(p, 1.4F, 0.5F, -0.9F, -0.2F);

        // 清洗腔內壁
        p.box(dark, -WIN_X - 0.04F, WIN_LOW - 0.04F, -0.7F, WIN_X + 0.04F, WIN_HIGH + 0.04F, -0.66F);
        p.box(dark, -WIN_X - 0.04F, WIN_LOW - 0.04F, -0.66F, WIN_X + 0.04F, WIN_LOW, FRONT - 0.06F);
        p.box(dark, -WIN_X - 0.04F, WIN_HIGH, -0.66F, WIN_X + 0.04F, WIN_HIGH + 0.04F, FRONT - 0.06F);
        p.box(dark, -WIN_X - 0.04F, WIN_LOW, -0.66F, -WIN_X, WIN_HIGH, FRONT - 0.06F);
        p.box(dark, WIN_X, WIN_LOW, -0.66F, WIN_X + 0.04F, WIN_HIGH, FRONT - 0.06F);

        int light = p.light;
        p.light = lit ? LightTexture.FULL_BRIGHT : light;
        tanks(p, time, lit, steel, paint);
        robot(p, pose, time, lit, steel, dark, paint);
        // 腔頂燈條：運轉時亮青光
        p.color = lit ? 0xFF9AF0FF : 0xFF6A7278;
        p.box(paint, -0.9F, WIN_HIGH - 0.04F, 0.6F, 0.9F, WIN_HIGH - 0.01F, 0.68F);
        p.color = 0xFFFFFFFF;
        p.light = light;

        Cabinet.frame(p, FRONT, -WIN_X, WIN_LOW, WIN_X, WIN_HIGH);
        p.box(ShapePainter.mod("hazard"), -0.75F, 0.55F, FRONT, -0.35F, 0.65F, FRONT + 0.004F);

        // 頂上：排風箱和純水、藥液的供應管
        p.box(steel, -1.05F, TOP, -1.1F, -0.35F, TOP + 0.05F, -0.6F);
        p.color = WHITE;
        p.box(paint, -1.0F, TOP + 0.05F, -1.05F, -0.4F, TOP + 0.35F, -0.65F);
        p.color = 0xFFFFFFFF;
        p.box(dark, -0.95F, TOP + 0.35F, -1.0F, -0.45F, TOP + 0.38F, -0.7F);
        p.color = BLUE;
        p.tube(paint, 0.035F, false, ShapePainter.curve(new Vector3f(1.1F, TOP + 0.01F, -1.0F), new Vector3f(0.3F, TOP + 0.3F, -1.0F), new Vector3f(0, TOP + 0.01F, -0.3F)));
        p.color = 0xFFD8E6B0;
        p.tube(paint, 0.03F, false, ShapePainter.curve(new Vector3f(1.1F, TOP + 0.01F, -0.6F), new Vector3f(0.9F, TOP + 0.22F, -0.2F), new Vector3f(0.8F, TOP + 0.01F, 0.1F)));
        p.color = 0xFFFFFFFF;
    }

    private static void front(ShapePainter p, TextureAtlasSprite s, float x0, float y0, float x1, float y1) {
        p.box(s, x0, y0, FRONT - 0.06F, x1, y1, FRONT);
    }

    /**
     * 這一刻晶圓匣在哪一槽上方、放下去多深（0 是吊在上面，1 是泡到底）、正在泡的是哪一槽，
     * 以及離開液面多久了（拿來畫滴水；-1 是沒有在滴）。
     */
    private record Pose(float x, float depth, int soaking, float dripping) {
    }

    private static float ease(float k) {
        return k * k * (3 - 2 * k);
    }

    private static Pose cassette(float time, boolean lit) {
        if (!lit) {
            return new Pose(TANKS[0], 0, -1, -1);
        }
        float t = time % CYCLE;
        int i = Math.min(2, (int) (t / STEP));
        float local = t - i * STEP;
        if (local < DOWN) {
            return new Pose(TANKS[i], ease(local / DOWN), -1, -1);
        }
        local -= DOWN;
        if (local < SOAK) {
            // 泡在槽裡時上下抖動攪拌
            return new Pose(TANKS[i], 0.92F + 0.08F * (float) Math.sin(local * 1.4F), i, -1);
        }
        local -= SOAK;
        if (local < UP) {
            return new Pose(TANKS[i], 1 - ease(local / UP), -1, local);
        }
        local -= UP;
        float next = TANKS[(i + 1) % 3];
        return new Pose(TANKS[i] + (next - TANKS[i]) * ease(local / MOVE), 0, -1, UP + local);
    }

    private static float bottom(Pose now) {
        return 2.04F - 0.9F * now.depth();
    }

    /** 晶圓匣泡下去時，液面跟著漲一點，攪拌時還會晃。 */
    private static float level(int tank, Pose now, float time) {
        if (Math.abs(now.x() - TANKS[tank]) > 0.05F) {
            return LIQUID;
        }
        float rise = 0.035F * Math.clamp((LIQUID - bottom(now)) / 0.6F, 0, 1);
        float wave = now.soaking() == tank ? 0.012F * (float) Math.sin(time * 1.4F) : 0;
        return LIQUID + rise + wave;
    }

    /** 三個槽的外框、加熱器、氣泡、噴淋；藥液本身在 glass() 畫。 */
    private static void tanks(ShapePainter p, float time, boolean lit, TextureAtlasSprite steel, TextureAtlasSprite paint) {
        p.box(steel, -WIN_X, WIN_LOW, -0.62F, WIN_X, TANK_LOW - 0.02F, 0.66F);
        for (int i = 0; i < 3; i++) {
            float x = TANKS[i];
            float h = HALF[i];
            p.color = TANK;
            p.box(paint, x - h - 0.055F, TANK_LOW - 0.02F, TANK_BACK - 0.05F, x + h + 0.055F, TANK_LOW, TANK_FRONT + 0.045F);
            p.box(paint, x - h - 0.055F, TANK_LOW, TANK_BACK - 0.05F, x - h, RIM, TANK_FRONT + 0.045F);
            p.box(paint, x + h, TANK_LOW, TANK_BACK - 0.05F, x + h + 0.055F, RIM, TANK_FRONT + 0.045F);
            p.box(paint, x - h, TANK_LOW, TANK_BACK - 0.05F, x + h, RIM, TANK_BACK);
            p.box(paint, x - h - 0.06F, RIM, TANK_BACK - 0.065F, x + h + 0.06F, RIM + 0.025F, TANK_BACK);
            p.box(paint, x - h - 0.06F, RIM, TANK_FRONT, x + h + 0.06F, RIM + 0.025F, TANK_FRONT + 0.06F);
            p.color = 0xFFFFFFFF;
        }
        // 左邊 SC-1 槽底的加熱器，運轉時一明一暗
        float glow = lit ? 0.75F + 0.25F * (float) Math.sin(time * 0.25F) : 0;
        p.color = lit ? 0xFF000000 | (int) (255 * glow) << 16 | (int) (120 * glow) << 8 | 0x20 : 0xFF5A4A40;
        p.box(paint, TANKS[0] - 0.15F, TANK_LOW, TANK_BACK + 0.05F, TANKS[0] + 0.15F, TANK_LOW + 0.035F, TANK_FRONT - 0.05F);
        // 中間槽後壁的噴淋管
        p.color = 0xFF8D969C;
        p.box(paint, TANKS[1] - 0.4F, 2.2F, TANK_BACK + 0.01F, TANKS[1] + 0.4F, 2.25F, TANK_BACK + 0.06F);
        p.color = 0xFFFFFFFF;
        if (!lit) {
            return;
        }
        Pose now = cassette(time, true);
        // 正在泡的那槽大量冒泡（超音波）；SC-1 加熱中也一直冒小泡
        for (int tank = 0; tank < 3; tank++) {
            int count = now.soaking() == tank ? 28 : tank == 0 ? 6 : 0;
            float speed = now.soaking() == tank ? 0.05F : 0.02F;
            float size = now.soaking() == tank ? 0.022F : 0.012F;
            float x = TANKS[tank];
            float h = HALF[tank] - 0.04F;
            float top = level(tank, now, time) - 0.03F;
            p.color = 0xFFF4FAFF;
            for (int i = 0; i < count; i++) {
                float rise = (time * speed + i * 0.173F) % (top - TANK_LOW - 0.06F);
                float bx = x - h + (i * 0.377F % 1) * 2 * h + 0.02F * (float) Math.sin(time * 0.3F + i);
                float bz = TANK_BACK + 0.06F + (i * 0.613F % 1) * (TANK_FRONT - TANK_BACK - 0.12F);
                float by = TANK_LOW + 0.05F + rise;
                float s = size * (0.6F + 0.6F * rise / (top - TANK_LOW));
                p.box(paint, bx - s, by, bz - s, bx + s, by + 2 * s, bz + s);
            }
        }
        // 晶圓匣剛離開液面：往下滴水
        if (now.dripping() >= 0 && now.dripping() < UP + MOVE) {
            float b = bottom(now);
            p.color = 0xFFB8E2F4;
            for (int i = 0; i < 6; i++) {
                float fall = (now.dripping() * 0.05F + i * 0.09F) % 0.45F;
                float y = b - 0.02F - fall;
                if (y > LIQUID + 0.01F) {
                    float dx = now.x() - 0.13F + i * 0.052F;
                    float dz = (i % 2 == 0 ? -0.08F : 0.08F);
                    p.box(paint, dx - 0.008F, y - 0.04F, dz - 0.008F, dx + 0.008F, y, dz + 0.008F);
                }
            }
        }
        // 晶圓匣在中間槽上方時，噴淋管往前噴水
        if (Math.abs(now.x() - TANKS[1]) < 0.3F && now.depth() < 0.5F) {
            p.color = 0xFFC8EAF8;
            for (int n = 0; n < 7; n++) {
                float nx = TANKS[1] - 0.36F + n * 0.12F;
                for (int k = 0; k < 4; k++) {
                    float s = (time * 0.12F + k * 0.25F + n * 0.11F) % 1;
                    float z = TANK_BACK + 0.07F + s * 0.4F;
                    float y = 2.21F - s * s * 0.35F;
                    p.box(paint, nx - 0.008F, y - 0.008F, z - 0.03F, nx + 0.008F, y + 0.008F, z);
                }
            }
        }
        p.color = 0xFFFFFFFF;
    }

    /** 吊臂與晶圓匣：匣子正面是開的，看得到裡面一片片晶圓。 */
    private static void robot(ShapePainter p, PoseStack pose, float time, boolean lit, TextureAtlasSprite steel, TextureAtlasSprite dark, TextureAtlasSprite paint) {
        Pose now = cassette(time, lit);
        float bottom = bottom(now);
        float top = bottom + 0.32F;
        float x = now.x();
        // 橫樑和滑座（滑座有一條藍色狀態燈，運轉時亮）
        p.box(steel, -WIN_X, BEAM, -0.12F, WIN_X, BEAM + 0.06F, 0);
        p.box(dark, -WIN_X, BEAM + 0.06F, -0.12F, WIN_X, BEAM + 0.08F, -0.08F);
        p.color = WHITE;
        p.box(paint, x - 0.12F, BEAM - 0.05F, -0.15F, x + 0.12F, BEAM + 0.12F, 0.06F);
        p.color = lit ? 0xFF5AB8FF : BLUE;
        p.box(paint, x - 0.1F, BEAM + 0.02F, 0.06F, x + 0.1F, BEAM + 0.05F, 0.065F);
        p.color = 0xFFFFFFFF;
        // 升降桿和夾爪
        p.box(steel, x - 0.03F, top + 0.05F, -0.07F, x + 0.03F, BEAM - 0.05F, -0.01F);
        p.box(dark, x - 0.05F, top + 0.03F, -0.2F, x + 0.05F, top + 0.06F, 0.2F);
        // 晶圓匣：四角立柱、底下兩條橫桿、頂上提把，正面不封板
        float hx = 0.17F;
        float hz = 0.2F;
        p.color = PFA;
        for (float sx : new float[]{-hx, hx - 0.03F}) {
            for (float sz : new float[]{-hz, hz - 0.03F}) {
                p.box(paint, x + sx, bottom, sz, x + sx + 0.03F, top, sz + 0.03F);
            }
            p.box(paint, x + sx, top - 0.03F, -hz, x + sx + 0.03F, top, hz);
            p.box(paint, x + sx, bottom + 0.1F, -hz, x + sx + 0.03F, bottom + 0.125F, hz);
        }
        for (float rx : new float[]{-0.08F, 0.08F}) {
            p.box(paint, x + rx - 0.015F, bottom, -hz, x + rx + 0.015F, bottom + 0.03F, hz);
        }
        p.box(paint, x - hx, top, -0.03F, x + hx, top + 0.03F, 0.03F);
        p.color = 0xFFFFFFFF;
        for (int i = 0; i < 6; i++) {
            float z = -hz + 0.055F + i * 0.058F;
            pose.pushPose();
            pose.translate(x, bottom + 0.165F, z);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            ShapePainter wafer = new ShapePainter(pose, p.out, p.light);
            wafer.color = i % 2 == 0 ? WAFER : 0xFF9DB0C6;
            wafer.lathe(paint, 0, 0, -0.005F, 0, -0.005F, 0.14F, 0.005F, 0.14F, 0.005F, 0);
            pose.popPose();
        }
    }

    /** 藥液、液面、SC-1 的蒸氣和玻璃要最後畫。 */
    static void glass(ShapePainter p, float time, boolean lit) {
        TextureAtlasSprite paint = Cabinet.paint();
        Pose now = cassette(time, lit);
        int[] liquid = {0xA8A8D8E8, 0x7848A0E0, 0xA8D8E6A8};
        int[] surface = {0xC8D8F0F8, 0xA890C8F0, 0xC8EAF2C8};
        for (int i = 0; i < 3; i++) {
            float top = level(i, now, time);
            p.color = liquid[i];
            p.box(paint, TANKS[i] - HALF[i], TANK_LOW, TANK_BACK, TANKS[i] + HALF[i], top - 0.01F, TANK_FRONT);
            p.color = surface[i];
            p.box(paint, TANKS[i] - HALF[i], top - 0.01F, TANK_BACK, TANKS[i] + HALF[i], top, TANK_FRONT);
        }
        // SC-1 是熱的，運轉時液面冒蒸氣
        if (lit) {
            for (int i = 0; i < 6; i++) {
                float k = (time * 0.015F + i / 6F) % 1;
                float s = 0.03F + 0.06F * k;
                float sx = TANKS[0] - 0.12F + (i * 0.41F % 1) * 0.24F + 0.04F * (float) Math.sin(time * 0.05F + i);
                float sz = -0.25F + (i * 0.67F % 1) * 0.5F;
                float sy = LIQUID + 0.02F + k * 0.5F;
                p.color = (int) (90 * (1 - k)) << 24 | 0xF2F6F8;
                p.box(paint, sx - s, sy, sz - s, sx + s, sy + s, sz + s);
            }
        }
        for (int i = 0; i < 3; i++) {
            p.color = 0x30B0C8D0;
            p.box(paint, TANKS[i] - HALF[i], TANK_LOW, TANK_FRONT, TANKS[i] + HALF[i], RIM, TANK_FRONT + 0.04F);
        }
        p.color = 0xFFFFFFFF;
        Cabinet.glass(p, FRONT, -WIN_X, WIN_LOW, WIN_X, WIN_HIGH);
    }
}