using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.IO;

// 模組實際使用的 16x16 材質，依原版的作法：少量柔和色階、低對比雜點、左上受光
public class Tile {
    public int[,] a = new int[16, 16];
    public static double H(int x, int y, int s) { unchecked { int h = x * 374761393 + y * 668265263 + s * 1274126177; h = (h ^ (h >> 13)) * 1274126177; return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0; } }
    public void Set(int x, int y, int c) { if (x >= 0 && y >= 0 && x < 16 && y < 16) a[x, y] = c | unchecked((int)0xFF000000); }
    public void P(int x, int y, int[] r, int i) { Set(x, y, r[Math.Max(0, Math.Min(r.Length - 1, i))]); }
    public void T(int x, int y, int[] r, double t) { P(x, y, r, (int)Math.Round(t * (r.Length - 1))); }
    public void R(int x, int y, int w, int h, int[] r, int i) { for (int k = 0; k < w; k++) for (int j = 0; j < h; j++) P(x + k, y + j, r, i); }
    public void Outline(int c) {
        int[,] o = (int[,])a.Clone();
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if (o[x, y] == 0 && ((x > 0 && o[x - 1, y] != 0) || (x < 15 && o[x + 1, y] != 0) || (y > 0 && o[x, y - 1] != 0) || (y < 15 && o[x, y + 1] != 0))) Set(x, y, c);
    }
    public Bitmap Bmp() { Bitmap b = new Bitmap(16, 16, PixelFormat.Format32bppArgb); for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) b.SetPixel(x, y, Color.FromArgb(a[x, y])); return b; }
}

public static class ModTextures {
    static readonly int[] ST = { 0x3F4044, 0x515357, 0x636569, 0x74767A, 0x85888B, 0x989B9D, 0xAFB2B2 };
    static readonly int[] CO = { 0x6B3328, 0x8A4A38, 0xA5573F, 0xBD694C, 0xD17F5C, 0xE59C77 };
    static readonly int[] CE = { 0x84796A, 0x9F9483, 0xB9AF9C, 0xCFC6B3, 0xE1DACA };
    static readonly int[] CL = { 0x1E1E22, 0x2A2A2E, 0x36363A, 0x434347, 0x54545A, 0x6B6B72 };
    static readonly int[] HO = { 0x8A2A0A, 0xC24A10, 0xDE701E, 0xEE9430, 0xF7BD4C, 0xFCE28C };
    static readonly int[] SI = { 0x2E384A, 0x4A5870, 0x697B96, 0x8C9FB8, 0xB2C2D4, 0xDCE7F0 };
    static readonly int[] RS = { 0x2B2D35, 0x3F424D, 0x565A67, 0x707583, 0x9096A3, 0xBCC1CB };
    static readonly int[] TE = { 0x12302C, 0x1D4A43, 0x2F7468, 0x55A897, 0x93D6C5 };
    static readonly int[] BK = { 0x1D2A47, 0x283B63, 0x34507F, 0x43679B, 0x5C85B8 };
    static readonly int[] GO = { 0x8A5A1E, 0xB98228, 0xDDB13F, 0xF6DC74 };
    static readonly int[] SA = { 0xB58C4C, 0xCFAA66, 0xE0C384, 0xEFD9A0, 0xFAECC2 };

    static Tile Raw() {
        Tile m = new Tile(); double[] px = { 4, 8, 12, 4, 8, 11, 6, 10 }, py = { 5, 3, 6, 9, 8, 10, 12, 13 }; int[] br = { 4, 5, 3, 3, 4, 2, 2, 1 };
        for (int x = 1; x < 15; x++) for (int y = 1; y < 15; y++) { double dx = x - 7.5, dy = y - 8, an = Math.Atan2(dy, dx), r = Math.Sqrt(dx * dx + dy * dy * 1.15); if (r > 5.9 + 0.8 * Math.Sin(3 * an + 0.6) + 0.5 * Math.Sin(5 * an + 2)) continue; int b = 0; double q = 1e9; for (int i = 0; i < 8; i++) { double d = (x - px[i]) * (x - px[i]) + (y - py[i]) * (y - py[i]); if (d < q) { q = d; b = i; } } m.P(x, y, RS, br[b]); }
        m.Outline(0x1B1C22); return m;
    }
    static void Ball(Tile m, double cx, double cy, double r) { for (int x = 1; x < 15; x++) for (int y = 1; y < 15; y++) { double dx = (x - cx) / r, dy = (y - cy) / r, q = dx * dx + dy * dy; if (q > 1) continue; double l = -0.5 * dx - 0.62 * dy + 0.6 * Math.Sqrt(1 - q); m.P(x, y, SI, l > 0.88 ? 5 : l > 0.6 ? 4 : l > 0.25 ? 3 : l > -0.1 ? 2 : 1); } }
    static Tile Poly() { Tile m = new Tile(); Ball(m, 10.5, 5, 3.2); Ball(m, 5, 6, 3.2); Ball(m, 11, 10.5, 3); Ball(m, 4.5, 11, 2.7); Ball(m, 8, 9.5, 3.6); m.Outline(0x1E2636); return m; }
    static Tile Ingot() {
        Tile m = new Tile();
        for (int x = 1; x < 15; x++) for (int y = 1; y < 15; y++) { double u = (x - y) * 0.7071, v = (x + y - 15) * 0.7071, r = u < 3.5 ? 3.1 : u < 6.2 ? 3.1 - (u - 3.5) * 0.85 : 0.6; if (u < -7.6 || Math.Abs(v) > r) continue; double k = v / r; m.P(x, y, SI, k < -0.7 ? 3 : k < -0.2 ? 5 : k < 0.25 ? 4 : k < 0.7 ? 3 : 2); }
        m.Outline(0x1E2636); return m;
    }
    static Tile Wafer() {
        Tile m = new Tile(); int[] tint = { 0x9DB4DC, 0xA5D0D8, 0xBBA9DA, 0xD6B4C8 };
        for (int x = 1; x < 15; x++) for (int y = 1; y < 15; y++) { double dx = x - 7.5, dy = y - 7.5, r = Math.Sqrt(dx * dx + dy * dy); if (r > 6.8 || (y == 14 && Math.Abs(dx) < 2)) continue; int k = x + y; if (r > 5.9) m.P(x, y, SI, dx + dy < 0 ? 5 : 2); else if (k == 11 || k == 12) m.P(x, y, SI, 5); else if (k == 14) m.P(x, y, SI, 4); else m.Set(x, y, tint[(k < 11 ? 0 : 1) + (x > y ? 2 : 0)]); }
        m.Outline(0x2A3346); return m;
    }
    // 手持操作面板：灰色機身、黃色護角、螢幕和按鍵
    static Tile Book() {
        Tile m = new Tile(); int[] body = { 0x2E3235, 0x53585B, 0x7B8183, 0xA3A8A9, 0xD3D6D4 };
        m.R(2, 2, 12, 12, body, 2); m.R(2, 2, 12, 1, body, 4); m.R(2, 2, 1, 12, body, 3); m.R(2, 13, 12, 1, body, 1);
        m.R(3, 3, 8, 8, body, 0); for (int x = 4; x < 10; x++) for (int y = 4; y < 10; y++) m.Set(x, y, y == 4 ? 0x46515A : 0xC9D0D2);
        m.R(5, 6, 2, 3, HO, 2); m.Set(8, 6, 0x2E8B57); m.Set(9, 6, 0x2E8B57); m.Set(8, 8, 0x62686A); m.Set(9, 8, 0x62686A);
        m.R(12, 4, 1, 1, body, 4); m.R(12, 6, 1, 1, body, 4); m.Set(12, 8, 0x4FB561); m.Set(12, 10, 0xD03A2C); m.R(4, 12, 6, 1, body, 1);
        foreach (int x in new int[] { 2, 13 }) foreach (int y in new int[] { 2, 13 }) { int sx = x == 2 ? 1 : -1, sy = y == 2 ? 1 : -1; m.Set(x, y, 0xE8B51E); m.Set(x + sx, y, 0xE8B51E); m.Set(x, y + sy, 0xC7950F); }
        m.Outline(0x17191B); return m;
    }
    static Tile FromFile(string path) { Tile m = new Tile(); using (Bitmap b = new Bitmap(path)) for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) m.a[x, y] = b.GetPixel(x, y).ToArgb(); return m; }
    static Tile Canister() {
        Tile m = new Tile(); int[] red = { 0x6E1712, 0x96231B, 0xBE3227, 0xDB5443, 0xF08A78 };
        for (int x = 5; x < 11; x++) for (int y = 4; y < 15; y++) { if (y == 4 && (x == 5 || x == 10)) continue; m.P(x, y, red, x == 5 ? 2 : x == 6 ? 4 : x == 7 ? 3 : x < 10 ? 2 : 1); }
        m.R(5, 8, 6, 3, CE, 4); m.R(10, 8, 1, 3, CE, 2); m.Set(6, 8, 0x3B3F42); m.Set(6, 9, 0x3B3F42); m.Set(6, 10, 0x3B3F42); m.Set(8, 8, 0x3B3F42); m.Set(8, 9, 0x3B3F42); m.Set(8, 10, 0x3B3F42); m.Set(7, 9, 0x3B3F42);
        m.R(7, 2, 2, 2, CO, 4); m.R(6, 1, 4, 1, CO, 3); m.Outline(0x24100E); return m;
    }
    static Tile BellPanel() {
        Tile m = new Tile(); int[] s = { 0x7F888E, 0xA4ADB2, 0xBCC4C8, 0xCBD2D5, 0xDCE1E3, 0xF1F4F5 };
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) { int d = x + y; int i = d > 9 && d < 14 ? 4 : d == 16 ? 4 : 3; if (y == 0 || x == 0) i = 5; if (y == 15 || x == 15) i = 1; if (y == 7) i = 1; if (y == 8) i = 5; m.P(x, y, s, i); }
        for (int x = 2; x < 16; x += 5) { m.P(x, 2, s, 0); m.P(x, 13, s, 0); } return m;
    }
    static Tile ReductionFront(string casing) {
        Tile m = FromFile(casing); int[] g = { 0x2B2F33, 0x555C62, 0x8D969C, 0xC3CBCF };
        for (int x = 4; x < 12; x++) for (int y = 1; y < 12; y++) { bool corner = (x == 4 || x == 11) && (y == 1 || y == 11); if (corner) continue; bool rim = x == 4 || x == 11 || y == 1 || y == 11; m.P(x, y, g, rim ? (x == 4 || y == 1 ? 3 : 1) : 0); }
        foreach (int x in new int[] { 6, 9 }) for (int y = 3; y < 11; y++) m.Set(x, y, y == 3 ? 0xFFD27A : 0xF08A2A); m.Set(7, 3, 0xFFD27A); m.Set(8, 3, 0xFFD27A);
        m.Set(4, 13, 0x4FB561); m.Set(6, 13, 0xF0A030); for (int x = 8; x < 12; x++) m.P(x, 13, g, 1); return m;
    }
    static Tile Seed() {
        Tile m = new Tile();
        for (int y = 2; y < 14; y++) { int w = y < 4 ? y - 2 : y > 11 ? 13 - y : 2; for (int x = 7 - w; x <= 8 + w; x++) m.P(x, y, SI, x < 7 ? 5 : x == 7 ? 4 : x == 8 ? 3 : 2); }
        m.Set(6, 6, 0xFFFFFF); m.Outline(0x1E2636); return m;
    }
    static Tile CrystalFront(string casing) {
        Tile m = FromFile(casing); int[] g = { 0x2B2F33, 0x555C62, 0x8D969C, 0xC3CBCF };
        for (int x = 2; x < 14; x++) for (int y = 1; y < 13; y++) { double d = Math.Sqrt((x - 7.5) * (x - 7.5) + (y - 6.5) * (y - 6.5)); if (d > 5.6) continue; m.P(x, y, g, d > 4.6 ? (x + y < 14 ? 3 : 1) : 0); if (d <= 4.6 && y >= 9) m.Set(x, y, y == 9 ? 0xFFD27A : 0xF08A2A); }
        for (int y = 5; y < 9; y++) { m.P(6, y, SI, 5); m.P(7, y, SI, 4); m.P(8, y, SI, 3); m.P(9, y, SI, 2); } m.P(7, 4, SI, 4); m.P(8, 4, SI, 3); m.P(7, 3, SI, 3); m.P(7, 2, SI, 2);
        m.Set(4, 14, 0x4FB561); m.Set(6, 14, 0xF0A030); for (int x = 8; x < 12; x++) m.P(x, 14, g, 1); return m;
    }
    static Tile Slice() {
        Tile m = new Tile();
        for (int x = 1; x < 15; x++) for (int y = 1; y < 15; y++) { double dx = x - 7.5, dy = y - 7.5, r = Math.Sqrt(dx * dx + dy * dy); if (r > 6.8 || (y == 14 && Math.Abs(dx) < 2)) continue; m.P(x, y, RS, r > 5.9 ? (dx + dy < 0 ? 5 : 2) : y % 3 == 0 ? 3 : Tile.H(x, y, 5) > 0.8 ? 5 : 4); }
        m.Outline(0x1B1C22); return m;
    }
    static Tile Fluid() {
        Tile m = new Tile(); int[] w = { 0x7F888E, 0xA4ADB2, 0xCBD2D5, 0xE6EAEC, 0xFFFFFF };
        for (int x = 4; x < 12; x++) for (int y = 5; y < 15; y++) { if (y == 5 && (x == 4 || x == 11)) continue; m.P(x, y, w, x == 4 ? 3 : x == 5 ? 4 : x < 10 ? 2 : 1); }
        m.R(4, 8, 8, 5, BK, 3); m.R(4, 8, 1, 5, BK, 4); m.R(10, 8, 2, 5, BK, 1); m.Set(7, 9, 0xCFE6F7); m.Set(6, 10, 0xCFE6F7); m.Set(7, 10, 0xCFE6F7); m.Set(8, 10, 0xCFE6F7); m.Set(6, 11, 0xCFE6F7); m.Set(7, 11, 0xCFE6F7); m.Set(8, 11, 0xCFE6F7);
        m.R(6, 2, 4, 2, BK, 2); m.R(6, 2, 4, 1, BK, 4); m.R(7, 4, 2, 1, w, 1); m.Outline(0x1B2330); return m;
    }
    static Tile Roller(string casing) {
        Tile m = FromFile(casing);
        for (int x = 2; x < 14; x++) for (int y = 3; y < 13; y++) { bool end = x == 2 || x == 13; if (end && (y == 3 || y == 12)) continue; m.P(x, y, CL, end ? 5 : y == 3 ? 1 : y < 6 ? 4 : y < 9 ? 3 : 1); if (!end && x % 2 == 0) m.P(x, y, GO, y < 6 ? 3 : y < 9 ? 2 : 0); }
        return m;
    }
    static Tile Wires(string casing) {
        Tile m = FromFile(casing); m.R(2, 2, 12, 12, CL, 1); m.R(2, 2, 12, 1, CL, 0);
        for (int x = 3; x < 13; x += 2) for (int y = 2; y < 14; y++) m.P(x, y, GO, (x + y) % 5 == 0 ? 3 : 2);
        m.R(2, 4, 12, 1, ST, 5); m.R(2, 11, 12, 1, ST, 4); return m;
    }
    static Tile SawFront(string casing) {
        Tile m = FromFile(casing); int[] g = { 0x2B2F33, 0x555C62, 0x8D969C, 0xC3CBCF };
        for (int x = 2; x < 14; x++) for (int y = 2; y < 12; y++) { bool corner = (x == 2 || x == 13) && (y == 2 || y == 11); if (corner) continue; bool rim = x == 2 || x == 13 || y == 2 || y == 11; m.P(x, y, g, rim ? (x == 2 || y == 2 ? 3 : 1) : 0); }
        for (int x = 4; x < 12; x++) { m.P(x, 4, SI, 4); m.P(x, 5, SI, 5); m.P(x, 6, SI, 3); }
        for (int x = 4; x < 12; x += 2) for (int y = 6; y < 11; y++) m.P(x, y, GO, 2);
        m.Set(4, 13, 0x4FB561); m.Set(6, 13, 0xF0A030); for (int x = 8; x < 12; x++) m.P(x, 13, g, 1); return m;
    }
    public static void Run(string assets, string preview) {
        var all = new List<KeyValuePair<string, Tile>>(); Action<string, Tile> add = (n, i) => all.Add(new KeyValuePair<string, Tile>(n, i));
        add("item/hydrogen_canister", Canister()); add("block/bell_panel", BellPanel()); add("block/reduction_furnace_front", ReductionFront(Path.Combine(assets, "textures/block/machine_casing.png")));
        add("item/seed_crystal", Seed()); add("block/crystal_furnace_front", CrystalFront(Path.Combine(assets, "textures/block/machine_casing.png")));
        string casing = Path.Combine(assets, "textures/block/machine_casing.png");
        add("item/cutting_fluid", Fluid()); add("item/sliced_wafer", Slice()); add("block/wire_roller", Roller(casing)); add("block/diamond_wire", Wires(casing)); add("block/wire_saw_front", SawFront(casing));
        add("item/raw_silicon", Raw()); add("item/polysilicon", Poly()); add("item/silicon_ingot", Ingot()); add("item/blank_wafer", Wafer()); add("item/guide_book", Book());
        foreach (string d in new string[] { "item" }) { string dir = Path.Combine(assets, "textures", d); Directory.CreateDirectory(dir); foreach (string f in Directory.GetFiles(dir, "*.png")) File.Delete(f); }
        int cols = 8, cell = 144;
        using (Bitmap sheet = new Bitmap(cols * cell + 16, ((all.Count + cols - 1) / cols) * cell + 16)) using (Graphics g = Graphics.FromImage(sheet)) {
            g.Clear(Color.FromArgb(0x8B, 0x8B, 0x8B)); g.InterpolationMode = InterpolationMode.NearestNeighbor; g.PixelOffsetMode = PixelOffsetMode.Half;
            for (int i = 0; i < all.Count; i++) using (Bitmap b = all[i].Value.Bmp()) { b.Save(Path.Combine(assets, "textures", all[i].Key + ".png"), ImageFormat.Png); g.DrawImage(b, new Rectangle(16 + (i % cols) * cell, 16 + (i / cols) * cell, 128, 128), new Rectangle(0, 0, 16, 16), GraphicsUnit.Pixel); }
            sheet.Save(preview, ImageFormat.Png);
        }
    }
}
