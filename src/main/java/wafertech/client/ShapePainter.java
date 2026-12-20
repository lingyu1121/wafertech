package wafertech.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import org.joml.Vector3f;
import wafertech.WaferTech;

/** 用方塊材質畫曲面：旋轉體、彎管和長方體。之後的機器也共用這個。 */
class ShapePainter {
    private static final int SIDES = 20;
    private static final int TUBE_SIDES = 10;

    private final PoseStack.Pose pose;
    final VertexConsumer out;
    int light;
    int color = 0xFFFFFFFF;
    /** 讓材質剛好鋪滿一個面，而不是每格重複。 */
    boolean fit;

    ShapePainter(PoseStack pose, VertexConsumer out, int light) {
        this.pose = pose.last();
        this.out = out;
        this.light = light;
    }

    static TextureAtlasSprite mod(String name) {
        return sprite(ResourceLocation.fromNamespaceAndPath(WaferTech.ID, "block/" + name));
    }

    static TextureAtlasSprite vanilla(String name) {
        return sprite(ResourceLocation.withDefaultNamespace("block/" + name));
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    /** 繞垂直軸旋轉的曲面。profile 由下往上，依序是「高度, 半徑」。 */
    void lathe(TextureAtlasSprite s, float cx, float cz, float... profile) {
        int rings = profile.length / 2;
        float widest = 0;
        for (int i = 0; i < rings; i++) {
            widest = Math.max(widest, profile[i * 2 + 1]);
        }
        // 每面的材質寬度取 1/16 的整數倍，維持像素密度
        float u = Math.max(1, Math.round(2 * widest * Mth.sin(Mth.PI / SIDES) * 16)) / 16F;
        float v = 0;
        for (int i = 0; i < rings - 1; i++) {
            float y0 = profile[i * 2];
            float r0 = profile[i * 2 + 1];
            float y1 = profile[i * 2 + 2];
            float r1 = profile[i * 2 + 3];
            float length = Mth.sqrt((y1 - y0) * (y1 - y0) + (r1 - r0) * (r1 - r0));
            if (length < 1e-4F) {
                continue;
            }
            float nr = (y1 - y0) / length;
            float ny = (r0 - r1) / length;
            for (float done = 0; done < length - 1e-4F; ) {
                if (v > 0.99F) {
                    v = 0;
                }
                float step = Math.min(length - done, 1 - v);
                band(s, cx, cz, Mth.lerp(done / length, y0, y1), Mth.lerp(done / length, r0, r1),
                        Mth.lerp((done + step) / length, y0, y1), Mth.lerp((done + step) / length, r0, r1), nr, ny, u, v, v + step);
                done += step;
                v += step;
            }
        }
    }

    private void band(TextureAtlasSprite s, float cx, float cz, float y0, float r0, float y1, float r1, float nr, float ny, float width, float v0, float v1) {
        float u = 0;
        for (int i = 0; i < SIDES; i++) {
            float a = i * Mth.TWO_PI / SIDES;
            float b = (i + 1) * Mth.TWO_PI / SIDES;
            float ca = Mth.cos(a);
            float sa = Mth.sin(a);
            float cb = Mth.cos(b);
            float sb = Mth.sin(b);
            if (u + width > 1.001F) {
                u = 0;
            }
            float u1 = Math.min(1, u + width);
            vertex(cx + cb * r1, y1, cz + sb * r1, s.getU(u1), s.getV(1 - v1), cb * nr, ny, sb * nr);
            vertex(cx + cb * r0, y0, cz + sb * r0, s.getU(u1), s.getV(1 - v0), cb * nr, ny, sb * nr);
            vertex(cx + ca * r0, y0, cz + sa * r0, s.getU(u), s.getV(1 - v0), ca * nr, ny, sa * nr);
            vertex(cx + ca * r1, y1, cz + sa * r1, s.getU(u), s.getV(1 - v1), ca * nr, ny, sa * nr);
            u = u1;
        }
    }

    /** 繞垂直軸的一段弧形板，角度用弧度；inside 畫朝內的那一面。 */
    void shell(TextureAtlasSprite s, float y0, float y1, float radius, float from, float to, boolean inside) {
        int steps = Math.max(1, Math.round((to - from) / Mth.TWO_PI * SIDES));
        float width = Math.max(1, Math.round((to - from) / steps * radius * 16)) / 16F;
        float facing = inside ? -1 : 1;
        for (float y = y0; y < y1 - 1e-4F; y += 1) {
            float top = Math.min(y + 1, y1);
            float u = 0;
            for (int i = 0; i < steps; i++) {
                float a = Mth.lerp(i / (float) steps, from, to);
                float b = Mth.lerp((i + 1) / (float) steps, from, to);
                if (inside) {
                    float swap = a;
                    a = b;
                    b = swap;
                }
                if (u + width > 1.001F) {
                    u = 0;
                }
                float u1 = Math.min(1, u + width);
                float ca = Mth.cos(a);
                float sa = Mth.sin(a);
                float cb = Mth.cos(b);
                float sb = Mth.sin(b);
                vertex(cb * radius, top, sb * radius, s.getU(u1), s.getV(1 - top + y), cb * facing, 0, sb * facing);
                vertex(cb * radius, y, sb * radius, s.getU(u1), s.getV(1), cb * facing, 0, sb * facing);
                vertex(ca * radius, y, sa * radius, s.getU(u), s.getV(1), ca * facing, 0, sa * facing);
                vertex(ca * radius, top, sa * radius, s.getU(u), s.getV(1 - top + y), ca * facing, 0, sa * facing);
                u = u1;
            }
        }
    }

    /** 沿著路徑延伸的圓管；capped 會把終點封起來。 */
    void tube(TextureAtlasSprite s, float radius, boolean capped, Vector3f... path) {
        int sides = capped ? SIDES : TUBE_SIDES;
        Vector3f[][] normals = new Vector3f[path.length][sides + 1];
        Vector3f side = null;
        for (int i = 0; i < path.length; i++) {
            Vector3f along = new Vector3f(path[Math.min(i + 1, path.length - 1)]).sub(path[Math.max(i - 1, 0)]).normalize();
            if (side == null) {
                side = Math.abs(along.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            }
            side = new Vector3f(side).sub(new Vector3f(along).mul(side.dot(along))).normalize();
            Vector3f other = new Vector3f(along).cross(side);
            for (int k = 0; k <= sides; k++) {
                float angle = k * Mth.TWO_PI / sides;
                normals[i][k] = new Vector3f(side).mul(Mth.cos(angle)).add(new Vector3f(other).mul(Mth.sin(angle)));
            }
        }
        float width = Math.min(1F / sides, 2 * radius * Mth.sin(Mth.PI / sides));
        float v = 0;
        for (int i = 0; i < path.length - 1; i++) {
            float length = Math.min(1, path[i].distance(path[i + 1]));
            if (v + length > 1) {
                v = 0;
            }
            for (int k = 0; k < sides; k++) {
                ring(s, path[i], normals[i][k], radius, k * width, v);
                ring(s, path[i], normals[i][k + 1], radius, (k + 1) * width, v);
                ring(s, path[i + 1], normals[i + 1][k + 1], radius, (k + 1) * width, v + length);
                ring(s, path[i + 1], normals[i + 1][k], radius, k * width, v + length);
            }
            v += length;
        }
        if (capped) {
            int end = path.length - 1;
            Vector3f n = new Vector3f(path[end]).sub(path[end - 1]).normalize();
            Vector3f c = path[end];
            for (int k = 0; k < sides; k++) {
                Vector3f a = normals[end][k];
                Vector3f b = normals[end][k + 1];
                vertex(c.x, c.y, c.z, s.getU(0.5F), s.getV(0.5F), n.x, n.y, n.z);
                cap(s, c, a, radius, n, k, sides);
                cap(s, c, b, radius, n, k + 1, sides);
                vertex(c.x, c.y, c.z, s.getU(0.5F), s.getV(0.5F), n.x, n.y, n.z);
            }
        }
    }

    private void ring(TextureAtlasSprite s, Vector3f center, Vector3f n, float radius, float u, float v) {
        vertex(center.x + n.x * radius, center.y + n.y * radius, center.z + n.z * radius, s.getU(u), s.getV(v), n.x, n.y, n.z);
    }

    private void cap(TextureAtlasSprite s, Vector3f center, Vector3f d, float radius, Vector3f n, int k, int sides) {
        float angle = k * Mth.TWO_PI / sides;
        vertex(center.x + d.x * radius, center.y + d.y * radius, center.z + d.z * radius,
                s.getU(0.5F + Mth.cos(angle) * radius), s.getV(0.5F + Mth.sin(angle) * radius), n.x, n.y, n.z);
    }

    /** 二次貝茲曲線，切成平滑的小段。 */
    static Vector3f[] curve(Vector3f a, Vector3f control, Vector3f b) {
        Vector3f[] points = new Vector3f[11];
        for (int i = 0; i < points.length; i++) {
            float t = i / (points.length - 1F);
            points[i] = new Vector3f(a).mul((1 - t) * (1 - t)).add(new Vector3f(control).mul(2 * t * (1 - t))).add(new Vector3f(b).mul(t * t));
        }
        return points;
    }

    /** 兩端是半圓的直立長條，正面朝 +z，用來做觀察窗。 */
    void stadium(TextureAtlasSprite s, float radius, float low, float high, float front) {
        tube(s, radius, true, new Vector3f(0, low, 0.8F), new Vector3f(0, low, front));
        tube(s, radius, true, new Vector3f(0, high, 0.8F), new Vector3f(0, high, front));
        box(s, -radius, low, 0.8F, radius, high, front);
    }

    void box(TextureAtlasSprite s, float x0, float y0, float z0, float x1, float y1, float z1) {
        float w = x1 - x0;
        float h = y1 - y0;
        float d = z1 - z0;
        face(s, x0, y1, z1, 1, 0, 0, 0, -1, 0, w, h, 0, 0, 1);
        face(s, x1, y1, z0, -1, 0, 0, 0, -1, 0, w, h, 0, 0, -1);
        face(s, x1, y1, z1, 0, 0, -1, 0, -1, 0, d, h, 1, 0, 0);
        face(s, x0, y1, z0, 0, 0, 1, 0, -1, 0, d, h, -1, 0, 0);
        face(s, x0, y1, z0, 1, 0, 0, 0, 0, 1, w, d, 0, 1, 0);
        face(s, x0, y0, z1, 1, 0, 0, 0, 0, -1, w, d, 0, -1, 0);
    }

    /** 圓角矩形的直立機櫃：左右、背面和四個圓角；正面不畫，roof 決定要不要頂面。 */
    void cabinet(TextureAtlasSprite s, float x0, float z0, float x1, float z1, float y0, float y1, float r, boolean roof) {
        float h = y1 - y0;
        float w = x1 - x0 - 2 * r;
        float d = z1 - z0 - 2 * r;
        face(s, x1 - r, y1, z0, -1, 0, 0, 0, -1, 0, w, h, 0, 0, -1);
        face(s, x1, y1, z1 - r, 0, 0, -1, 0, -1, 0, d, h, 1, 0, 0);
        face(s, x0, y1, z0 + r, 0, 0, 1, 0, -1, 0, d, h, -1, 0, 0);
        if (roof) {
            face(s, x0 + r, y1, z0, 1, 0, 0, 0, 0, 1, w, z1 - z0, 0, 1, 0);
            face(s, x0, y1, z0 + r, 1, 0, 0, 0, 0, 1, r, d, 0, 1, 0);
            face(s, x1 - r, y1, z0 + r, 1, 0, 0, 0, 0, 1, r, d, 0, 1, 0);
        }
        int steps = 5;
        for (int corner = 0; corner < 4; corner++) {
            float cx = corner == 0 || corner == 3 ? x1 - r : x0 + r;
            float cz = corner < 2 ? z1 - r : z0 + r;
            for (int i = 0; i < steps; i++) {
                float a = (corner + i / (float) steps) * Mth.HALF_PI;
                float b = (corner + (i + 1) / (float) steps) * Mth.HALF_PI;
                float ca = Mth.cos(a);
                float sa = Mth.sin(a);
                float cb = Mth.cos(b);
                float sb = Mth.sin(b);
                for (float top = y1; top > y0 + 1e-4F; top -= 1) {
                    float low = Math.max(y0, top - 1);
                    vertex(cx + cb * r, top, cz + sb * r, s.getU(0.1F), s.getV(0), cb, 0, sb);
                    vertex(cx + cb * r, low, cz + sb * r, s.getU(0.1F), s.getV(top - low), cb, 0, sb);
                    vertex(cx + ca * r, low, cz + sa * r, s.getU(0), s.getV(top - low), ca, 0, sa);
                    vertex(cx + ca * r, top, cz + sa * r, s.getU(0), s.getV(0), ca, 0, sa);
                }
                if (roof) {
                    vertex(cx, y1, cz, s.getU(0), s.getV(0), 0, 1, 0);
                    vertex(cx + cb * r, y1, cz + sb * r, s.getU(0.1F), s.getV(0.1F), 0, 1, 0);
                    vertex(cx + ca * r, y1, cz + sa * r, s.getU(0.1F), s.getV(0), 0, 1, 0);
                    vertex(cx, y1, cz, s.getU(0), s.getV(0), 0, 1, 0);
                }
            }
        }
    }

    /** 一個平面，超過 1 格的部分會重複材質；fit 時剛好鋪滿一次。 */
    private void face(TextureAtlasSprite s, float ox, float oy, float oz, float ux, float uy, float uz, float vx, float vy, float vz,
                      float lu, float lv, float nx, float ny, float nz) {
        float tileU = fit ? lu : 1;
        float tileV = fit ? lv : 1;
        for (float u0 = 0; u0 < lu - 1e-4F; u0 += tileU) {
            for (float v0 = 0; v0 < lv - 1e-4F; v0 += tileV) {
                float u1 = Math.min(lu, u0 + tileU);
                float v1 = Math.min(lv, v0 + tileV);
                float su = s.getU(fit ? 1 : u1 - u0);
                float sv = s.getV(fit ? 1 : v1 - v0);
                vertex(ox + ux * u0 + vx * v0, oy + uy * u0 + vy * v0, oz + uz * u0 + vz * v0, s.getU(0), s.getV(0), nx, ny, nz);
                vertex(ox + ux * u0 + vx * v1, oy + uy * u0 + vy * v1, oz + uz * u0 + vz * v1, s.getU(0), sv, nx, ny, nz);
                vertex(ox + ux * u1 + vx * v1, oy + uy * u1 + vy * v1, oz + uz * u1 + vz * v1, su, sv, nx, ny, nz);
                vertex(ox + ux * u1 + vx * v0, oy + uy * u1 + vy * v0, oz + uz * u1 + vz * v0, su, s.getV(0), nx, ny, nz);
            }
        }
    }

    private void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        out.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
