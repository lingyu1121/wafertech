using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.IO;

// 方塊材質與手冊底圖 (32x32)
public static class TechTextures {
    const int N = 32;

    class Pic {
        public int[,] a = new int[N, N], glow = new int[N, N];
        public void Set(int x, int y, int c) { if (x >= 0 && y >= 0 && x < N && y < N) a[x, y] = c | unchecked((int)0xFF000000); }
        public void Rect(int x, int y, int w, int h, int c) { for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) Set(x + i, y + j, c); }
        public void Lit(int x, int y, int c) { Set(x, y, c); if (x >= 0 && y >= 0 && x < N && y < N) glow[x, y] = c | unchecked((int)0xFF000000); }
    }
    static int Mix(int c, int d, double t) { t = Math.Max(0, Math.Min(1, t)); int r = 0; for (int s = 0; s <= 16; s += 8) r |= (int)(((c >> s) & 255) * (1 - t) + ((d >> s) & 255) * t) << s; return r; }
    static double H(int x, int y, int s) { unchecked { int h = x * 374761393 + y * 668265263 + s * 1274126177; h = (h ^ (h >> 13)) * 1274126177; return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0; } }
    static double Edge(int x, int y) { return Math.Min(Math.Min(x, 31 - x), Math.Min(y, 31 - y)); }
    static double Dist(int x, int y) { return Math.Sqrt((x - 15.5) * (x - 15.5) + (y - 15.5) * (y - 15.5)); }
    // 髮絲紋不鏽鋼
    static int Steel(int x, int y) { return Mix(Mix(0xA3A8A9, 0x8B9193, y / 31.0), H(x / 11, y, 1) > 0.5 ? 0xBFC4C4 : 0x7B8183, 0.16 + 0.1 * H(x / 5, y, 2)); }
    static int Dark(int x, int y) { return Mix(0x3B3F42, 0x2E3235, H(x / 6, y, 3)); }
    // 一片鈑金：邊緣受光、四周有接縫
    static Pic Sheet() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) m.Set(x, y, Edge(x, y) < 1 ? 0x4A4F52 : x == 1 || y == 1 ? 0xC9CDCC : x == 30 || y == 30 ? 0x6D7375 : Steel(x, y)); return m; }
    static void Bolt(Pic m, int x, int y) { m.Rect(x, y, 3, 3, 0x7B8183); m.Set(x, y, 0xD9DCDA); m.Set(x + 1, y, 0xC9CDCC); m.Set(x, y + 1, 0xC9CDCC); m.Set(x + 1, y + 1, 0x8B9193); m.Set(x + 2, y + 2, 0x3B3F42); m.Set(x + 1, y + 3, 0x62686A); m.Set(x + 2, y + 3, 0x62686A); }
    static void Warning(Pic m, int x, int y) { for (int j = 0; j < 7; j++) for (int i = 0; i <= j; i++) m.Set(x + 4 - j / 2 + i - (j % 2 == 1 ? 1 : 0), y + j, 0xE8B51E); m.Rect(x + 3, y + 2, 1, 3, 0x231F14); m.Set(x + 3, y + 6, 0x231F14); }
    static void Disc(Pic m, double r0, double r1, int light, int dark) { for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) { double r = Dist(x, y); if (r >= r0 && r < r1) m.Set(x, y, Mix(light, dark, 0.5 + (x + y - 31) / (2.2 * r1))); } }

    // 可拆的檢修門板：內框縫、四顆螺栓、轉扣與銘牌
    static Pic Casing() {
        Pic m = Sheet();
        for (int x = 5; x < 27; x++) for (int y = 5; y < 27; y++) { bool rim = x == 5 || y == 5 || x == 26 || y == 26; bool lip = x == 6 || y == 6; if (rim) m.Set(x, y, x == 5 || y == 5 ? 0x4A4F52 : 0xC9CDCC); else if (lip) m.Set(x, y, 0xBFC4C4); }
        foreach (int x in new int[] { 2, 27 }) foreach (int y in new int[] { 2, 27 }) Bolt(m, x, y);
        m.Rect(22, 13, 3, 6, 0x3B3F42); m.Rect(22, 13, 2, 5, 0x23272A); m.Rect(23, 14, 1, 3, 0xC9CDCC);
        m.Rect(9, 9, 8, 4, 0xD5D3C8); m.Rect(9, 12, 8, 1, 0x77756C); m.Rect(10, 10, 5, 1, 0x4A4F52);
        return m;
    }
    static Pic Side() { Pic m = Sheet(); for (int i = 0; i < 5; i++) { int y = 6 + i * 3; m.Rect(5, y, 22, 1, 0xC9CDCC); m.Rect(5, y + 1, 22, 1, 0x62686A); m.Rect(5, y + 2, 22, 1, 0x1C1F21); } Warning(m, 5, 22); m.Rect(15, 23, 12, 5, 0xD5D3C8); m.Rect(16, 24, 8, 1, 0x4A4F52); m.Rect(16, 26, 10, 1, 0x8B8A80); return m; }
    static Pic Top() { Pic m = Sheet(); Disc(m, 0, 12.5, 0x1C1F21, 0x0E1011); for (int k = 0; k < 5; k++) for (double r = 3; r < 11; r += 0.4) for (int w = 0; w < 3; w++) { double an = k * Math.PI * 0.4 + r * 0.07 + w * 0.12; m.Set((int)Math.Round(15.5 + r * Math.Cos(an)), (int)Math.Round(15.5 + r * Math.Sin(an)), w == 0 ? 0x62686A : 0x44494C); } for (int q = 5; q <= 13; q += 4) for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) { double r = Dist(x, y); if (r >= q - 0.4 && r < q + 0.5) m.Set(x, y, 0xA3A8A9); } Disc(m, 0, 3, 0xC9CDCC, 0x62686A); foreach (int x in new int[] { 2, 27 }) foreach (int y in new int[] { 2, 27 }) Bolt(m, x, y); return m; }
    static Pic Plate() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) m.Set(x, y, Steel(x, y)); return m; }
    static Pic Polished() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) m.Set(x, y, y == 31 ? 0x9AA2A7 : y == 0 ? 0xE9EDEE : Mix(0xCBD1D4, H(x / 16, y / 2, 13) > 0.5 ? 0xDDE2E4 : 0xB9C0C4, 0.3)); return m; }
    static Pic DarkSteel() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) m.Set(x, y, y == 0 ? 0x565C60 : y == 31 ? 0x1C1F21 : Dark(x, y)); for (int x = 3; x < 32; x += 8) { m.Rect(x, 4, 2, 2, 0x6D7375); m.Set(x + 1, 5, 0x1C1F21); } return m; }
    // 法蘭管口：八顆螺栓，管路流向標籤
    static Pic Port(bool input) {
        Pic m = Sheet(); Disc(m, 0, 13.6, 0x44494C, 0x2E3235); Disc(m, 0, 13, 0xC4C8C7, 0x777D7F); Disc(m, 0, 7.8, 0x4A4F52, 0xB0B5B5); Disc(m, 0, 6.6, 0x0E1011, 0x2A2E30);
        for (int k = 0; k < 8; k++) { double an = (k + 0.5) * Math.PI / 4; int x = (int)Math.Round(15.5 + 10.3 * Math.Cos(an)), y = (int)Math.Round(15.5 + 10.3 * Math.Sin(an)); m.Rect(x - 1, y - 1, 2, 2, 0x44494C); m.Set(x - 1, y - 1, 0xE3E5E3); }
        int c = input ? 0x2F6FA8 : 0xD9761E; m.Rect(8, 13, 16, 6, c); m.Rect(8, 13, 16, 1, Mix(c, 0xFFFFFF, 0.3)); m.Rect(8, 18, 16, 1, Mix(c, 0, 0.35));
        // 箭頭：輸入指向中央，輸出指向外側
        for (int i = 0; i < 4; i++) for (int s = -1; s <= 1; s += 2) { int a = input ? 10 + i : 13 - i; m.Set(a, 15 + (s < 0 ? -(3 - i) / 2 : 1 + (3 - i) / 2), 0xFFFFFF); m.Set(31 - a, 15 + (s < 0 ? -(3 - i) / 2 : 1 + (3 - i) / 2), 0xFFFFFF); }
        return m;
    }
    // 人機介面：流程圖畫面、啟動鈕、鑰匙開關、急停
    static Pic Controller() {
        Pic m = Sheet(); m.Rect(3, 3, 26, 17, 0x23272A); m.Rect(3, 20, 26, 1, 0xC9CDCC);
        for (int x = 4; x < 28; x++) for (int y = 4; y < 19; y++) m.Lit(x, y, y < 6 ? 0x2F5F8C : 0xC3CBCE);
        for (int x = 5; x < 12; x++) m.Lit(x, 4, 0xE6EEF2); m.Lit(26, 4, 0x6FD06A);
        for (int x = 7; x < 15; x++) for (int y = 10; y < 17; y++) { bool rim = x == 7 || x == 14 || y == 16 || y == 10; m.Lit(x, y, rim ? 0x3B4248 : y > 12 ? 0xE9862A : 0xE6EEF2); } foreach (int x in new int[] { 9, 12 }) for (int y = 7; y < 13; y++) m.Lit(x, y, 0x3B4248);
        for (int i = 0; i < 3; i++) { for (int x = 17; x < 26; x++) m.Lit(x, 8 + i * 3, 0x8F9A9F); for (int x = 17; x < 24 - i * 2; x++) m.Lit(x, 8 + i * 3, i == 1 ? 0xE9862A : 0x2E8B57); }
        for (int x = 16; x < 27; x++) m.Lit(x, 16, 0x2F5F8C);
        m.Rect(4, 23, 4, 4, 0x2E6B3C); m.Rect(4, 23, 3, 3, 0x4FB561); m.Rect(10, 23, 4, 4, 0x23272A); m.Rect(10, 23, 3, 3, 0xD5D3C8); m.Rect(16, 23, 3, 4, 0x62686A); m.Rect(17, 24, 1, 2, 0x111314);
        m.Rect(21, 21, 8, 8, 0xE8B51E); for (int x = 22; x < 28; x++) for (int y = 22; y < 28; y++) { double r = Math.Sqrt((x - 24.5) * (x - 24.5) + (y - 24.5) * (y - 24.5)); if (r < 3) m.Set(x, y, x + y < 48 ? 0xE04436 : 0xA32118); }
        return m;
    }
    static Pic GlassBlock() { Pic m = Sheet(); for (int x = 3; x < 29; x++) for (int y = 3; y < 29; y++) { double d = Math.Min(Math.Min(x - 3, 28 - x), Math.Min(y - 3, 28 - y)); if (d < 1) m.Set(x, y, 0x17191A); else if (d < 2) m.Set(x, y, 0x2E3235); else { int k = x + y; m.a[x, y] = (k >= 22 && k <= 26) || k == 29 ? unchecked((int)0x60E8EFEF) : unchecked((int)0x305F7F80); } } foreach (int p in new int[] { 1, 15, 28 }) { if (p == 15) continue; Bolt(m, p, 1); Bolt(m, p, 27); } return m; }
    static int Brick(int x, int y) { int row = y / 6, bx = (x + (row % 2) * 8) % 16; if (y % 6 == 5 || bx == 15) return 0x6E5A48; int c = Mix(0xC29A6B, 0xA87C52, H((x + (row % 2) * 8) / 16, row, 5)); if (y % 6 == 0) c = Mix(c, 0xFFFFFF, 0.18); return Mix(c, 0x7A5638, H(x, y, 6) * 0.18); }
    static Pic CrucibleTop() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) { double r = Dist(x, y); int c = Edge(x, y) < 1 ? 0x4A4F52 : Dark(x, y); if (r < 15) c = Steel(x, y); if (r < 13.6) c = Brick(x, y); if (r < 10.6) c = 0x2A1C14; if (r < 10) c = Mix(Mix(0xFFE9A0, 0xF58A24, r / 7), 0xA8380E, Math.Max(0, (r - 6) / 4) + (H(x / 3, y / 2, 7) - 0.5) * 0.45); m.Set(x, y, c); } return m; }
    static Pic CrucibleSide() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) m.Set(x, y, Brick(x, y)); foreach (int y in new int[] { 1, 26 }) { for (int x = 0; x < N; x++) for (int j = 0; j < 5; j++) m.Set(x, y + j, j == 0 ? 0xC9CDCC : j == 4 ? 0x2E3235 : Steel(x, y + j)); for (int x = 3; x < 32; x += 8) Bolt(m, x, y + 1); } return m; }
    static Pic RodSide() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) { int c = Mix(0x2B2D2F, 0x414446, H(x, y / 5, 8)); if (y == 4) c = 0x151617; if (y >= 12 && y < 21) c = y == 12 ? 0xE2A57C : y == 20 ? 0x55301F : Mix(0xB8734C, 0x8F5335, (y - 12) / 8.0); m.Set(x, y, c); } for (int x = 3; x < 32; x += 8) Bolt(m, x, 14); return m; }
    static Pic RodTop() { Pic m = Sheet(); Disc(m, 0, 13, 0xD0946C, 0x6E3E28); Disc(m, 0, 10, 0x1C1F21, 0x0E1011); Disc(m, 0, 9, 0x4A4D4F, 0x2B2D2F); Disc(m, 0, 3, 0x151617, 0x333638); foreach (int x in new int[] { 2, 27 }) foreach (int y in new int[] { 2, 27 }) Bolt(m, x, y); return m; }
    // 水冷爐壁：一排排鋼管
    static Pic Shell() { Pic m = new Pic(); int[] tube = { 0x8E9596, 0xB9BEBD, 0x9CA2A3, 0x757B7D, 0x53585B, 0x24282A }; for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) { int k = (y + 1) % 6; int c = tube[k]; c = Mix(c, 0x7A5236, H(x / 4, y / 6, 9) * 0.22); if (x == 0) c = Mix(c, 0x1C1F21, 0.6); if (x == 1) c = Mix(c, 0xFFFFFF, 0.15); m.Set(x, y, c); } return m; }
    static Pic Copper() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) m.Set(x, y, Mix(0xB8734C, H(x / 8, y, 10) > 0.5 ? 0xD0946C : 0x98593A, 0.35)); return m; }
    static Pic Ceramic() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) { int k = y % 5; m.Set(x, y, k == 0 ? 0xB06A45 : k < 3 ? 0x8F4E30 : k == 3 ? 0x6E3A24 : 0x3E2016); } return m; }
    static Pic Hazard() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) { int c = (x + y) % 16 < 8 ? 0xE0AE1C : 0x26282A; m.Set(x, y, Mix(c, 0x55504A, H(x, y, 11) * 0.18)); } return m; }
    static Pic Rubber() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) m.Set(x, y, y % 4 == 0 ? 0x3A3D3F : 0x222426); return m; }
    static Pic Yellow() { Pic m = new Pic(); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) m.Set(x, y, Mix(0xDDAA1C, 0xB98A14, H(x / 3, y / 3, 12) * 0.5)); return m; }

    static Bitmap Bmp(int[,] a) { Bitmap b = new Bitmap(N, N, PixelFormat.Format32bppArgb); for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) b.SetPixel(x, y, Color.FromArgb(a[x, y])); return b; }

    // 手冊底圖 396x224：不鏽鋼操作面板，內嵌灰色螢幕
    static Bitmap Manual() {
        int W = 396, T = 224; Bitmap b = new Bitmap(W, T, PixelFormat.Format32bppArgb);
        for (int x = 0; x < W; x++) for (int y = 0; y < T; y++) {
            double dx = Math.Max(0, Math.Max(4 - x, x - (W - 5))), dy = Math.Max(0, Math.Max(4 - y, y - (T - 5))), rr = Math.Sqrt(dx * dx + dy * dy); if (rr > 4.4) continue;
            int c = Mix(Mix(0xAEB3B3, 0x92989A, y / (double)T), H(x / 37, y, 1) > 0.5 ? 0xC4C8C7 : 0x7F8587, 0.14 + 0.08 * H(x / 13, y, 2));
            if (rr > 3.4 || x == 0 || y == 0 || x == W - 1 || y == T - 1) c = 0x3B3F42; else if (x == 1 || y == 1) c = 0xE0E3E1; else if (x == W - 2 || y == T - 2) c = 0x6D7375;
            if (x >= 5 && x < 335 && y >= 5 && y < 219) {
                bool sx = x >= 9 && x < 331, sy = y >= 8 && y < 216;
                c = x == 334 || y == 218 ? 0xD3D6D4 : 0x1E2123;
                if (sx && sy) { c = y < 22 ? Mix(0x46515A, 0x38424A, (y - 8) / 14.0) : y == 22 ? 0x1E2123 : x < 176 ? 0xB4BCBE : x == 176 ? 0x8A9496 : 0xD6DBDC; if (y > 22 && x < 176 && (x - 9) % 10 == 5 && (y - 23) % 10 == 5) c = 0xA5AEB0; }
            }
            b.SetPixel(x, y, Color.FromArgb(c | unchecked((int)0xFF000000)));
        }
        return b;
    }

    public static void Run(string assets, string preview) {
        var all = new List<KeyValuePair<string, Pic>>(); Action<string, Pic> add = (n, p) => all.Add(new KeyValuePair<string, Pic>(n, p));
        add("steel_plate", Plate()); add("polished_steel", Polished()); add("electrode_rod", RodSide()); add("console_screen", Controller()); add("furnace_shell", Shell()); add("copper", Copper()); add("ceramic", Ceramic()); add("dark_steel", DarkSteel()); add("hazard", Hazard()); add("rubber", Rubber()); add("yellow_paint", Yellow());
        string dir = Path.Combine(assets, "textures", "block"); Directory.CreateDirectory(dir);
        using (Bitmap sheet = new Bitmap(1168, 448)) using (Graphics g = Graphics.FromImage(sheet)) {
            g.Clear(Color.FromArgb(0x7C, 0x86, 0x80)); g.InterpolationMode = InterpolationMode.NearestNeighbor; g.PixelOffsetMode = PixelOffsetMode.Half;
            for (int i = 0; i < all.Count; i++) {
                using (Bitmap b = Bmp(all[i].Value.a)) { b.Save(Path.Combine(dir, all[i].Key + ".png"), ImageFormat.Png); g.DrawImage(b, new Rectangle(16 + (i % 8) * 144, 16 + (i / 8) * 144, 128, 128), new Rectangle(0, 0, N, N), GraphicsUnit.Pixel); }
            }
            sheet.Save(preview, ImageFormat.Png);
        }
        string gui = Path.Combine(assets, "textures", "gui"); Directory.CreateDirectory(gui); foreach (string f in Directory.GetFiles(gui, "*.png")) File.Delete(f);
        using (Bitmap b = Manual()) b.Save(Path.Combine(gui, "manual.png"), ImageFormat.Png);
    }
}
