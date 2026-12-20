using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.Drawing.Text;
using System.IO;

// 16x16 畫布
public class P {
    public int[,] a = new int[16, 16];
    public static int Mul(int c, double f) {
        int r = Cl(((c >> 16) & 255) * f), g = Cl(((c >> 8) & 255) * f), b = Cl((c & 255) * f);
        return (c & unchecked((int)0xFF000000)) | (r << 16) | (g << 8) | b;
    }
    static int Cl(double v) { return v < 0 ? 0 : v > 255 ? 255 : (int)v; }
    public static int H(int x, int y, int s) {
        unchecked { int h = x * 374761393 + y * 668265263 + s * 1274126177; h = (h ^ (h >> 13)) * 1274126177; return (h ^ (h >> 16)) & 0x7fffffff; }
    }
    public bool On(int x, int y) { return x >= 0 && y >= 0 && x < 16 && y < 16 && a[x, y] != 0; }
    public P S(int x, int y, int c) { if (x >= 0 && y >= 0 && x < 16 && y < 16) a[x, y] = c | unchecked((int)0xFF000000); return this; }
    public P R(int x, int y, int w, int h, int c) { for (int i = 0; i < w; i++) for (int j = 0; j < h; j++) S(x + i, y + j, c); return this; }
    public P Box(int x, int y, int w, int h, int c) { R(x, y, w, 1, c); R(x, y + h - 1, w, 1, c); R(x, y, 1, h, c); return R(x + w - 1, y, 1, h, c); }
    public P Disc(double cx, double cy, double r, int c) {
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if ((x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r) S(x, y, c);
        return this;
    }
    public P L(int x0, int y0, int x1, int y1, int c) {
        int n = Math.Max(Math.Abs(x1 - x0), Math.Abs(y1 - y0));
        for (int i = 0; i <= n; i++) S((int)Math.Round(x0 + (x1 - x0) * (double)i / Math.Max(1, n)), (int)Math.Round(y0 + (y1 - y0) * (double)i / Math.Max(1, n)), c);
        return this;
    }
    public P M(int ox, int oy, string s, params int[] cols) {
        string[] rows = s.Split('/');
        for (int y = 0; y < rows.Length; y++) for (int x = 0; x < rows[y].Length; x++) if (rows[y][x] != '.') S(ox + x, oy + y, cols[rows[y][x] - '1']);
        return this;
    }
    public P Noise(int amt, int seed) {
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if (a[x, y] != 0) a[x, y] = Mul(a[x, y], 1 + (H(x, y, seed) % (2 * amt + 1) - amt) / 100.0);
        return this;
    }
    // 左上受光、右下陰影，再加深色外框
    public P Fin() {
        int[,] o = (int[,])a.Clone();
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if (o[x, y] != 0) {
            bool lt = x == 0 || y == 0 || o[x - 1, y] == 0 || o[x, y - 1] == 0;
            bool rb = x == 15 || y == 15 || o[x + 1, y] == 0 || o[x, y + 1] == 0;
            if (rb) a[x, y] = Mul(o[x, y], 0.74); else if (lt) a[x, y] = Mul(o[x, y], 1.22);
        }
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if (o[x, y] == 0) {
            int c = 0;
            if (y > 0 && o[x, y - 1] != 0) c = o[x, y - 1]; else if (x > 0 && o[x - 1, y] != 0) c = o[x - 1, y];
            else if (x < 15 && o[x + 1, y] != 0) c = o[x + 1, y]; else if (y < 15 && o[x, y + 1] != 0) c = o[x, y + 1];
            if (c != 0) a[x, y] = Mul(c, 0.36);
        }
        return this;
    }
    public Bitmap Bmp() {
        Bitmap b = new Bitmap(16, 16, PixelFormat.Format32bppArgb);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) b.SetPixel(x, y, Color.FromArgb(a[x, y]));
        return b;
    }
}

public class Tex { public string Sec, Id, Name; public bool Block; public P Pic; }

public static class Gen {
    const int W = 0xE3E6E9, D = 0x3D434B, K = 0x171B20, MT = 0x8B939C, T = 0x2FB79A, AM = 0xFFB52E, PU = 0x9A7CF0, OR = 0xFF6A2A, CU = 0xC9773F, BL = 0x5AA9E6, RD = 0xE24B4A, GN = 0x5FC46A, GD = 0xF2C230, SI = 0x9AA4B2, PCB = 0x2F7D4F;
    const string BOLT = "...11/..11./.111./11111/.111./.11../11...";
    const string DROP = "..11../..11../.1111./121111/122111/.1111.";
    const string AIN = "..11../..11../111111/.1111./..11..", AOUT = "..11../.1111./111111/..11../..11..";
    static List<Tex> all = new List<Tex>();
    static string sec; static bool blk;
    static void Add(string id, string name, P p) { Tex t = new Tex(); t.Sec = sec; t.Id = id; t.Name = name; t.Block = blk; t.Pic = p; all.Add(t); }

    // ---------- 物品形狀 ----------
    static P Lump(int c, int seed, double r) {
        P p = new P();
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            double dx = x - 7.5, dy = y - 8, t = Math.Atan2(dy, dx), d = Math.Sqrt(dx * dx + dy * dy * 1.35);
            if (d <= r + 0.9 * Math.Sin(3 * t + seed) + 0.6 * Math.Sin(5 * t + seed * 2)) {
                int f = (int)Math.Floor((dx * 0.9 + dy * 1.1 + 2 * Math.Sin(x * 1.1 + seed)) / 2.6);
                p.S(x, y, P.Mul(c, 1.02 - f * 0.11));
            }
        }
        return p;
    }
    static P Dust(int c, int seed) {
        P p = new P();
        int[] hw = { 1, 3, 4, 5, 6, 6 };
        for (int i = 0; i < 6; i++) for (int x = 8 - hw[i]; x < 8 + hw[i]; x++) p.S(x, 7 + i, P.Mul(c, 0.82 + (P.H(x, i, seed) % 5) * 0.09));
        p.S(6, 5, c).S(10, 4, c);
        return p.Fin();
    }
    static readonly int[] G4 = { 2, 5, 9, 12 };
    static P Wafer(int c, Func<int, int, int> die, int line) {
        P p = new P().Disc(7.5, 7.5, 6.8, c);
        if (die != null) {
            P m = new P();
            for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) m.R(G4[i], G4[j], 2, 2, die(i, j));
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if (p.On(x, y)) { if (m.On(x, y)) p.a[x, y] = m.a[x, y]; else if (line != 0) p.S(x, y, line); }
        } else {
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if (p.On(x, y)) { int k = x + y; if (k >= 10 && k <= 12) p.S(x, y, P.Mul(c, 1.3)); else if (k == 15) p.S(x, y, P.Mul(c, 1.16)); }
        }
        for (int x = 6; x < 10; x++) p.a[x, 14] = 0;
        return p.Fin();
    }
    static P Mask(string pat) {
        P p = new P().R(2, 2, 12, 12, D).R(3, 3, 10, 10, 0xB8DCEB);
        p.M(4, 4, pat, 0x46505C);
        p.S(3, 3, 0xFFFFFF).S(4, 3, 0xFFFFFF).S(3, 4, 0xFFFFFF);
        return p.Fin();
    }
    static P Bucket(int f) {
        P p = new P();
        p.R(3, 5, 10, 3, 0xC4C9CE).R(4, 8, 8, 4, 0xB0B6BC).R(5, 12, 6, 2, 0x9CA3AA);
        p.R(4, 3, 8, 1, 0xC4C9CE).R(3, 4, 10, 2, 0xD6DADD).R(4, 4, 8, 2, f).R(5, 4, 3, 1, P.Mul(f, 1.3));
        p.R(6, 8, 1, 4, 0xE0E3E6);
        return p.Fin();
    }
    static P Die(bool ok) {
        P p = new P().R(3, 3, 10, 10, 0x4A6A94).Box(4, 4, 8, 8, 0x7FA3CF).R(5, 5, 3, 3, ok ? T : 0x5A5F66).R(9, 5, 2, 2, GD).R(9, 8, 2, 3, 0x88A).R(5, 9, 3, 2, 0x6F8FBF);
        p.R(9, 8, 2, 3, 0xA08AE0);
        if (!ok) p.L(4, 3, 8, 8, RD).L(8, 8, 6, 11, RD).L(8, 8, 11, 10, RD);
        return p.Fin();
    }
    static P Chip(string g, int col) {
        P p = new P();
        for (int y = 3; y <= 12; y += 2) p.R(1, y, 2, 1, 0xC6CBD0).R(13, y, 2, 1, 0xC6CBD0);
        p.R(3, 2, 10, 12, 0x343A43);
        P q = p.Fin();
        q.S(4, 3, 0x7D8590).R(4, 12, 8, 1, col);
        return q.M(8 - (g.IndexOf('/') + 1) / 2, 5, g, col);
    }
    static P Board(int c) { return new P().R(1, 3, 14, 10, c); }
    static P Cable(int c, int plug) {
        P p = new P();
        p.Disc(7.5, 6.5, 5.8, c);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) if ((x - 7.5) * (x - 7.5) + (y - 6.5) * (y - 6.5) < 13 || (y > 10 && x > 4 && x < 11)) p.a[x, y] = 0;
        return p.R(2, 11, 3, 3, plug).R(11, 11, 3, 3, plug).Fin();
    }
    // 1U/2U 設備：斜俯視的扁盒
    static P Unit(int face, Action<P> front) {
        P p = new P();
        p.R(3, 4, 10, 1, 0x6B737D).R(2, 5, 12, 2, 0x59616B).R(1, 7, 14, 5, face);
        p = p.Fin(); front(p); return p;
    }

    // ---------- 方塊形狀 ----------
    static P Case(int c, int seed) {
        P p = new P().R(0, 0, 16, 16, c).Noise(2, seed);
        p.R(0, 0, 16, 1, P.Mul(c, 1.08)).R(0, 0, 1, 16, P.Mul(c, 1.08)).R(0, 15, 16, 1, P.Mul(c, 0.76)).R(15, 0, 1, 16, P.Mul(c, 0.76));
        return p;
    }
    static P Rivet(P p) { int c = 0x98A0A8; return p.S(2, 2, c).S(13, 2, c).S(2, 13, c).S(13, 13, c); }
    static P Port(int c, string g, int gw) {
        P p = Rivet(Case(W, 3)).R(2, 2, 12, 12, D).Box(3, 3, 10, 10, c).R(4, 4, 8, 8, K);
        return p.M(gw, g == BOLT ? 5 : 5, g, c, P.Mul(c, 1.35));
    }
    static P Front(int lamp, Action<P> inside) {
        P p = Case(W, 5).R(0, 14, 16, 2, D).R(2, 2, 12, 10, D).R(3, 3, 10, 8, K);
        inside(p);
        return p.R(3, 12, 4, 1, 0xB4BAC1).R(11, 12, 2, 1, lamp);
    }
    static P Dark(int seed) { return Case(0x4A515A, seed); }
    static P Fluid(int c, int seed) {
        P p = new P();
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            double v = Math.Sin((x + seed) * Math.PI / 4 + 1.6 * Math.Sin(y * Math.PI / 8)) + Math.Sin((y * 2 + x) * Math.PI / 8 + seed);
            p.S(x, y, P.Mul(c, 1 + Math.Round(v * 1.5) * 0.07));
        }
        return p;
    }
    static P Glass() {
        P p = new P();
        int tint = unchecked((int)0x38BFE3EE);
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) p.a[x, y] = tint;
        p.Box(0, 0, 16, 16, 0xC9D0D6).Box(1, 1, 14, 14, 0x7F8892);
        return p.L(3, 6, 6, 3, 0xF4FBFD).L(3, 8, 8, 3, 0xD5ECF3).L(10, 12, 12, 10, 0xD5ECF3);
    }

    // 沙沙：教學書的主角
    static P Sasa(int c, int spot, int cheek) {
        P p = new P().Disc(7.5, 8, 5.8, c);
        for (int x = 2; x < 14; x++) for (int y = 2; y < 15; y++) if (p.On(x, y) && P.H(x, y, 21) % 9 == 0) p.S(x, y, spot);
        p.Fin();
        p.R(5, 7, 2, 3, 0x2B2118).R(9, 7, 2, 3, 0x2B2118).S(5, 7, 0xFFFFFF).S(9, 7, 0xFFFFFF);
        return p.R(7, 11, 2, 1, 0x7A3B2E).R(3, 10, 2, 1, cheek).R(11, 10, 2, 1, cheek);
    }

    static void Items() {
        blk = false;
        sec = "教學書與沙沙";
        P gb = new P().R(3, 2, 10, 12, 0x1F8A74).R(3, 2, 2, 12, 0x155E50).R(12, 3, 1, 10, 0xF3EAD6).R(4, 13, 9, 1, 0xF3EAD6).Fin();
        gb.Disc(8, 7, 2.6, 0xF2D58A).S(7, 7, 0x2B2118).S(9, 7, 0x2B2118).R(6, 11, 5, 1, GD); Add("guide_book", "沙沙的晶圓手冊", gb);
        Add("sasa_sand", "沙沙（沙粒）", Sasa(0xF0D48C, 0xD9B566, 0xF29A7A));
        Add("sasa_hot", "沙沙（高溫）", Sasa(0xFF9A3C, 0xFFD25A, 0xE24B3A));
        Add("sasa_silicon", "沙沙（矽）", Sasa(0xB9C9E0, 0x93A6C4, 0xE8A0B8));
        sec = "原料";
        Add("raw_silicon", "粗矽", Lump(0x6E747D, 2, 5.4).Fin());
        P ps = Lump(0xA9B7C9, 5, 5.2).Fin(); ps.S(6, 5, 0xFFFFFF).S(5, 6, 0xFFFFFF).S(10, 8, 0xEAF4FF); Add("purified_silicon", "高純度矽", ps);
        P sc = new P(); for (int i = 0; i < 9; i++) sc.R(3 + i, 11 - i, 3, 2, i < 3 ? 0xA98BE8 : 0xC3CCDA); sc.Fin(); sc.L(5, 10, 11, 4, 0xF4F0FF); Add("seed_crystal", "晶種", sc);
        P ig = new P(); int[] sh = { 0x8A94A2, 0xC5CEDA, 0xE6ECF3, 0xABB5C3, 0x929CAB, 0x727C8A };
        for (int i = 0; i < 8; i++) ig.R(4 + i, 6, 1, 8, sh[i * 6 / 8]); ig.R(5, 5, 6, 1, 0xC5CEDA).R(6, 4, 4, 1, 0xB9C3D0).R(7, 1, 2, 3, 0xA5AFBD); Add("silicon_ingot", "矽晶棒", ig.Fin());
        Add("phosphorus_dust", "磷粉", Dust(0xE9D58E, 4));
        Add("boron_dust", "硼粉（後期）", Dust(0x6A5648, 9));
        Add("photoresist_bucket", "光阻桶", Bucket(0xD9822B));
        Add("etchant_bucket", "蝕刻液桶", Bucket(0x9BD83A));
        Add("coolant_bucket", "冷卻液桶", Bucket(0x39C6D6));
        Add("transistor_mask", "電晶體光罩", Mask("11.11.11/11.11.11/......../11.11.11/11.11.11/......../11.11.11/11.11.11"));
        Add("metal_mask", "金屬光罩", Mask("11111111/1......./1.111111/1.1....1/1.1.11.1/1.1.11.1/1.1....1/1.111111"));

        sec = "晶圓（加工順序）";
        Add("blank_wafer", "空白晶圓", Wafer(SI, null, 0));
        Add("wafer_oxide", "1 氧化層", Wafer(0x6C7FD8, null, 0));
        Add("wafer_transistor_exposed", "2 電晶體圖案", Wafer(0xD9822B, (i, j) => 0xF0B060, 0xB8661C));
        Add("wafer_transistor_etched", "3 電晶體蝕刻", Wafer(0x6C7FD8, (i, j) => 0x3B478C, 0x7C8EE0));
        Add("wafer_doped", "4 已摻雜", Wafer(0x6C7FD8, (i, j) => 0xB58CF5, 0x4A549C));
        Add("wafer_copper", "5 銅層", Wafer(CU, null, 0));
        Add("wafer_metal_exposed", "6 線路圖案", Wafer(CU, (i, j) => 0xF0B060, 0x9C5527));
        Add("finished_wafer", "7 完成晶圓", Wafer(SI, (i, j) => new int[] { 0x58C7C0, 0x7F9DF0, 0xB58CF5, 0xE59AC0 }[(i + j) % 4], 0x4B5566));
        Add("tested_wafer", "已測晶圓", Wafer(SI, (i, j) => (i == 1 && j == 2) || (i == 3 && j == 1) ? RD : GN, 0x39424E));

        sec = "晶粒與晶片";
        Add("good_die", "良好晶粒", Die(true));
        Add("defective_die", "不良晶粒", Die(false));
        P sb = new P().R(2, 2, 12, 12, PCB).Fin(); for (int i = 3; i < 13; i += 2) sb.S(i, 3, GD).S(i, 12, GD).S(3, i, GD).S(12, i, GD); sb.R(5, 5, 6, 6, 0x9CC9AC).R(6, 6, 4, 4, 0xC8CED4); Add("package_substrate", "封裝基板", sb);
        Add("chip_untested", "未測晶片", Chip("111/..1/.1./.../.1.", 0xC6CBD0));
        Add("chip_burned_in", "已燒機晶片", Chip("....1/...11/1.11./111../.1...", OR));
        Add("chip_s", "S 級晶片", Chip("111/1../111/..1/111", GD));
        Add("chip_a", "A 級晶片", Chip("111/1.1/111/1.1/1.1", 0x3FE0BC));
        Add("chip_b", "B 級晶片", Chip("11./1.1/11./1.1/11.", BL));
        Add("chip_defective", "不良晶片", Chip("1.1/1.1/.1./1.1/1.1", RD));

        sec = "機器零件";
        P cc = new P().R(2, 3, 12, 10, 0x1F8A74).Fin(); cc.R(6, 6, 4, 4, K).L(3, 5, 5, 7, GD).L(10, 8, 12, 10, GD).R(3, 10, 2, 2, AM).R(11, 4, 2, 2, 0xC6CBD0).L(4, 4, 9, 4, 0x7FE3CB); Add("control_circuit", "控制電路", cc);
        P mo = new P().R(2, 5, 9, 7, 0x7D8590).R(11, 7, 3, 3, 0xD0D5DA).R(4, 5, 1, 7, CU).R(6, 5, 1, 7, CU).R(8, 5, 1, 7, CU).R(3, 12, 7, 1, D); Add("precision_motor", "精密馬達", mo.Fin());
        P le = new P().Disc(7.5, 7.5, 6.3, MT).Disc(7.5, 7.5, 4.8, 0x8FD3EE); le.Fin(); le.L(5, 7, 7, 5, 0xFFFFFF).L(5, 8, 8, 5, 0xDDF4FC); Add("optical_lens", "光學透鏡", le);
        P la = new P().R(2, 6, 8, 5, D).R(3, 7, 5, 1, CU).R(10, 7, 1, 3, 0xC6CBD0); la.Fin(); la.R(11, 8, 4, 1, 0xC79BFF).S(12, 7, 0xE5D2FF).S(12, 9, 0xE5D2FF); Add("laser_module", "雷射模組", la);
        P vp = new P().R(2, 6, 8, 7, 0x6F8296).R(4, 3, 3, 3, 0xB0B6BC).R(10, 8, 4, 3, 0xB0B6BC).Disc(5.5, 9.5, 2.2, D); vp.Fin(); vp.S(5, 9, RD).S(6, 8, RD); Add("vacuum_pump", "真空幫浦", vp);
        P he = new P().R(3, 2, 2, 12, 0xB0B6BC).R(11, 2, 2, 12, 0xB0B6BC); for (int y = 3; y < 13; y += 3) he.R(5, y, 6, 2, OR); Add("heating_coil", "加熱線圈", he.Fin());
        P bp = new P().R(2, 2, 12, 12, 0x2F62B5); bp.Fin(); bp.Box(4, 4, 8, 8, 0xBFD6FF).R(4, 7, 5, 1, 0xBFD6FF).R(8, 7, 1, 5, 0xBFD6FF).S(10, 5, 0xFFFFFF); Add("multiblock_blueprint", "結構藍圖", bp);
        P wr = new P(); wr.L(4, 12, 10, 6, 0x2FB79A).L(3, 12, 9, 6, T).L(4, 13, 10, 7, T).M(8, 2, "..11.../.11..../.11..1./.11111./..111..", 0xC6CBD0); Add("wrench", "維修扳手", wr.Fin());

        sec = "伺服器零件";
        P pb = Board(PCB).Fin(); pb.L(3, 5, 8, 5, 0x77C493).L(8, 5, 11, 8, 0x77C493).L(3, 10, 7, 10, 0x77C493).L(7, 10, 9, 8, 0x77C493).S(3, 5, GD).S(11, 8, GD).S(3, 10, GD).S(12, 5, GD).S(12, 10, GD); Add("printed_circuit_board", "印刷電路板", pb);
        P mb = new P().R(1, 1, 14, 14, 0x27526B).Fin(); mb.R(3, 3, 5, 5, 0xC6CBD0).R(4, 4, 3, 3, 0x7D8590).R(10, 2, 1, 7, K).R(12, 2, 1, 7, K).R(3, 10, 9, 1, 0xE9EDF0).R(3, 12, 9, 1, 0xE9EDF0).R(12, 11, 2, 2, GD); Add("server_motherboard", "伺服器主機板", mb);
        P cp = new P().R(2, 2, 12, 12, PCB).Fin(); cp.R(4, 4, 8, 8, 0xC3C9CF).Box(4, 4, 8, 8, 0x9AA2AA).R(6, 6, 4, 1, 0x7D8590).R(6, 8, 3, 1, 0x7D8590).S(3, 12, GD); Add("cpu", "CPU", cp);
        P gp = new P().R(1, 4, 14, 7, 0x30363F).R(3, 11, 8, 2, GD).Fin(); gp.Disc(5, 7.4, 2.4, 0x7D8590).Disc(11, 7.4, 2.4, 0x7D8590).R(5, 7, 1, 1, K).R(11, 7, 1, 1, K).R(7, 5, 2, 1, PU); Add("gpu", "GPU 加速卡", gp);
        P rm = new P().R(1, 5, 14, 6, PCB).R(1, 11, 6, 1, GD).R(8, 11, 7, 1, GD).Fin(); for (int i = 2; i < 14; i += 3) rm.R(i, 6, 2, 3, K); Add("ram_module", "記憶體", rm);
        P sd = new P().R(2, 3, 12, 10, 0x4C5561).Fin(); sd.R(4, 5, 8, 4, 0xDDE2E6).R(5, 6, 4, 1, BL).R(5, 7, 5, 1, MT).R(4, 11, 5, 1, GD); Add("ssd", "固態硬碟", sd);
        P pw = new P().R(1, 3, 14, 10, 0x68717C).Fin(); pw.Disc(5.5, 7.5, 3.3, K).Box(5, 7, 2, 2, MT).L(3, 7, 8, 7, 0x59616B).L(5, 5, 5, 10, 0x59616B).M(10, 5, "..1/.11/111/.1./1..", GD); Add("power_supply", "電源供應器", pw);
        P nc = new P().R(2, 3, 11, 8, 0x27526B).R(4, 11, 6, 2, GD).R(13, 2, 1, 12, 0xC6CBD0).Fin(); nc.R(10, 4, 3, 2, K).R(10, 7, 3, 2, K).R(4, 5, 4, 4, K).S(9, 4, GN).S(9, 7, AM); Add("network_card", "網路卡", nc);
        P hs = new P().R(2, 11, 12, 2, CU); for (int i = 2; i < 14; i += 2) hs.R(i, 3, 1, 8, 0xC6CBD0); for (int i = 3; i < 14; i += 2) hs.R(i, 4, 1, 7, 0x6B737D); Add("heat_sink", "散熱鰭片", hs.Fin());
        P fn = new P().R(2, 2, 12, 12, D).Fin(); fn.Disc(7.5, 7.5, 5.1, K).L(7, 7, 4, 4, MT).L(8, 7, 11, 4, MT).L(8, 8, 11, 11, MT).L(7, 8, 4, 11, MT).L(5, 4, 4, 5, 0x68717C).L(11, 5, 10, 4, 0x68717C).L(4, 10, 5, 11, 0x68717C).L(10, 11, 11, 10, 0x68717C).R(7, 7, 2, 2, T); Add("cooling_fan", "散熱風扇", fn);
        P co = new P().R(2, 6, 12, 7, CU).R(4, 2, 2, 4, 0x39C6D6).R(10, 2, 2, 4, RD).Fin(); co.Box(4, 8, 8, 3, 0xF0B487); Add("cold_plate", "水冷板", co);

        sec = "機櫃設備與線材";
        Add("server_chassis", "空機殼", Unit(0x4A515A, p => p.R(2, 8, 12, 3, K)));
        Add("cpu_server", "CPU 伺服器", Unit(0x4A515A, p => { for (int i = 2; i < 10; i += 2) p.R(i, 8, 1, 3, MT); p.S(12, 8, GN).S(13, 8, BL).S(12, 10, GN); }));
        Add("gpu_server", "GPU 伺服器", Unit(0x4A515A, p => p.R(2, 8, 3, 3, PU).R(6, 8, 3, 3, PU).S(3, 9, K).S(7, 9, K).R(10, 8, 1, 3, MT).S(12, 8, GN).S(13, 10, PU)));
        Add("storage_server", "儲存伺服器", Unit(0x4A515A, p => { for (int i = 2; i < 13; i += 3) p.R(i, 8, 2, 1, 0xC6CBD0).R(i, 10, 2, 1, 0xC6CBD0).S(i + 1, 8, BL).S(i + 1, 10, BL); }));
        Add("network_switch", "網路交換器", Unit(0x2C6A78, p => { for (int i = 2; i < 12; i += 2) p.S(i, 8, K).S(i, 10, K).S(i + 1, 8, i % 4 == 0 ? GN : AM).S(i + 1, 10, GN); }));
        Add("power_distribution_unit", "配電單元 PDU", Unit(0x343A43, p => { for (int i = 2; i < 11; i += 3) p.R(i, 8, 2, 3, 0xDDE2E6).S(i, 9, K).S(i + 1, 9, K); p.R(12, 8, 2, 2, RD); }));
        Add("uninterruptible_power_supply", "不斷電系統 UPS", Unit(0x343A43, p => p.R(2, 8, 5, 3, 0x123C35).R(3, 9, 3, 1, GN).R(9, 8, 4, 3, GD).R(10, 9, 2, 1, K)));
        Add("ethernet_cable", "網路線", Cable(BL, 0xDDE2E6));
        Add("fiber_cable", "光纖線", Cable(0xFFC83A, 0x3FE0BC));
        Add("power_cable", "電源線", Cable(0x59616B, OR));
    }

    static void Blocks() {
        blk = true;
        sec = "多方塊共用";
        Add("machine_casing", "機器外殼", Rivet(Case(W, 1)));
        Add("reinforced_glass", "強化玻璃", Glass());
        P ct = Rivet(Case(W, 2)).R(2, 3, 12, 10, D).R(3, 4, 10, 5, 0x123C35).R(4, 5, 6, 1, 0x3FE0BC).R(4, 7, 4, 1, T).R(10, 6, 2, 2, AM).R(3, 10, 2, 2, T).R(6, 10, 2, 2, AM).R(9, 10, 2, 2, MT); Add("controller", "控制器", ct);
        Add("energy_port", "能源接口", Port(OR, "...11./..11../.1111./..11../.11.../.1....", 5));
        Add("input_port", "輸入接口", Port(T, AIN, 5));
        Add("output_port", "輸出接口", Port(GD, AOUT, 5));
        Add("fluid_port", "流體接口", Port(BL, DROP, 5));

        sec = "曝光機內部";
        P tr = Dark(2).R(0, 3, 16, 2, 0xC6CBD0).R(0, 11, 16, 2, 0xC6CBD0); for (int i = 1; i < 16; i += 4) tr.R(i, 6, 2, 4, 0x2B3037); Add("transfer_rail", "傳送軌", tr);
        Add("wafer_stage", "晶圓台", Dark(3).Box(1, 1, 14, 14, MT).Disc(7.5, 7.5, 5.4, K).Disc(7.5, 7.5, 4.6, PU).L(5, 7, 7, 5, 0xDCD0FF).R(7, 7, 2, 2, 0x6A50C0));
        Add("projection_lens", "投影鏡組", Dark(4).Disc(7.5, 7.5, 6.6, MT).Disc(7.5, 7.5, 5.4, K).Disc(7.5, 7.5, 4.4, 0x3F86B8).Disc(7.5, 7.5, 2.6, 0x8FD3EE).L(5, 6, 6, 5, 0xFFFFFF));
        Add("mask_stage", "光罩台", Dark(5).R(2, 2, 12, 12, MT).R(3, 3, 10, 10, 0xB8DCEB).M(4, 4, "11.11.11/11.11.11/......../11.11.11/11.11.11/......../11.11.11/11.11.11", 0x46505C));
        Add("light_source_90nm", "光源 ArF 乾式", Dark(6).R(2, 2, 12, 12, K).Box(3, 3, 10, 10, MT).Disc(7.5, 7.5, 3.6, AM).Disc(7.5, 7.5, 1.8, 0xFFF0B8));
        Add("light_source_28nm", "光源 ArF 浸潤式", Dark(7).R(2, 2, 12, 12, K).Box(3, 3, 10, 10, BL).Disc(7.5, 7.5, 3.6, 0x39C6D6).Disc(7.5, 7.5, 1.8, 0xE2FBFF));
        Add("light_source_euv", "光源 EUV", Dark(8).R(2, 2, 12, 12, K).Box(3, 3, 10, 10, GD).Disc(7.5, 7.5, 3.6, PU).Disc(7.5, 7.5, 1.8, 0xF6EEFF).L(4, 4, 11, 11, 0xE2D4FF).L(11, 4, 4, 11, 0xE2D4FF));

        sec = "電弧爐零件";
        P es = Case(0x3A3F46, 30); for (int x = 2; x < 14; x += 4) es.R(x, 0, 1, 16, 0x555C65).R(x + 2, 0, 1, 16, 0x2A2E34); Add("electrode_side", "石墨電極側面", es.R(0, 2, 16, 2, CU).R(0, 2, 16, 1, 0xE79A62).R(0, 12, 16, 2, CU).R(0, 12, 16, 1, 0xE79A62));
        Add("electrode_top", "石墨電極頂部", Case(0x3A3F46, 31).Disc(7.5, 7.5, 5.6, CU).Disc(7.5, 7.5, 4.4, 0x2A2E34).Disc(7.5, 7.5, 2, 0x68717C));

        sec = "長晶爐與離子植入機內部";
        Add("crucible", "坩堝", Dark(9).Disc(7.5, 7.5, 6.6, 0xD9D3C6).Disc(7.5, 7.5, 5.2, 0xB4431A).Disc(7.5, 7.5, 4.6, OR).Disc(6.5, 6.5, 2.3, 0xFFB052));
        P ht = Dark(10); for (int y = 2; y < 14; y += 3) ht.R(2, y, 12, 2, OR).R(4, y, 8, 1, 0xFFC04A); Add("heater", "加熱器", ht);
        Add("crystal_puller_head", "提拉機", Rivet(Case(W, 11)).Disc(7.5, 7.5, 5.2, MT).Disc(7.5, 7.5, 3.6, D).R(7, 2, 2, 12, 0xC6CBD0).R(6, 6, 4, 4, T));
        Add("ion_source", "離子源", Dark(12).Disc(7.5, 7.5, 6.6, CU).Disc(7.5, 7.5, 5, K).Disc(7.5, 7.5, 3.6, PU).Disc(7.5, 7.5, 1.6, 0xF1EAFF));
        P mg = Case(0xA33B3B, 13); for (int y = 2; y < 14; y += 3) mg.R(2, y, 12, 2, CU).R(2, y, 12, 1, 0xE79A62); Add("analyzer_magnet", "分析磁鐵", mg.R(6, 0, 4, 16, 0x7A2A2A).R(7, 0, 2, 16, PU));
        P ac = Dark(14); for (int i = 1; i < 15; i += 4) ac.R(i, 1, 2, 14, 0xC6CBD0).R(i + 1, 1, 1, 14, MT); Add("accelerator_tube", "加速管", ac.R(0, 6, 16, 4, K).R(0, 7, 16, 2, PU));
        Add("target_chamber", "晶圓靶室", Rivet(Case(W, 15)).Disc(7.5, 7.5, 5.8, D).Disc(7.5, 7.5, 4.6, SI).L(7, 3, 7, 12, 0x5C6572).L(3, 7, 12, 7, 0x5C6572).R(6, 6, 4, 4, PU));

        sec = "單方塊機器";
        P ms = Case(W, 16).R(0, 14, 16, 2, D); for (int y = 4; y < 11; y += 2) ms.R(4, y, 8, 1, 0x7D8590); Add("machine_side", "機器側面", ms);
        Add("machine_top", "機器頂部", Rivet(Case(W, 17)).Box(3, 3, 10, 10, 0xB4BAC1).R(5, 5, 6, 6, 0xCDD2D6));
        Add("machine_bottom", "機器底部", Dark(18).Box(3, 3, 10, 10, 0x343A43));
        Add("arc_furnace_front", "電弧爐", Front(OR, p => p.R(3, 8, 10, 3, OR).R(4, 8, 8, 1, 0xFFC04A).R(4, 3, 2, 4, MT).R(7, 3, 2, 4, MT).R(10, 3, 2, 4, MT).S(5, 7, 0xFFFFFF).S(8, 7, 0xFFFFFF).S(10, 7, 0xFFFFFF)));
        Add("purifier_front", "純化器", Front(BL, p => p.R(4, 4, 3, 7, BL).R(9, 5, 3, 6, BL).R(4, 3, 3, 1, MT).R(9, 4, 3, 1, MT).S(5, 6, 0xE2F4FF).S(6, 8, 0xE2F4FF).S(10, 7, 0xE2F4FF).R(7, 9, 2, 1, MT)));
        Add("wafer_slicer_front", "切片機", Front(T, p => { p.R(3, 6, 10, 4, 0xABB5C3).R(3, 6, 10, 1, 0xE6ECF3); for (int i = 4; i < 13; i += 2) p.R(i, 4, 1, 7, CU); }));
        Add("chemical_mixer_front", "化學混合機", Front(PU, p => p.R(4, 6, 8, 5, PU).R(4, 6, 8, 1, 0xCDBBFF).R(7, 3, 2, 6, MT).R(5, 8, 6, 1, MT).S(5, 9, 0xE5D2FF).S(10, 7, 0xE5D2FF)));
        Add("deposition_chamber_front", "沉積機", Front(BL, p => p.R(4, 3, 8, 2, MT).S(5, 6, BL).S(8, 5, BL).S(10, 6, BL).S(6, 8, BL).S(9, 7, BL).S(7, 7, BL).R(4, 9, 8, 1, CU).R(5, 10, 6, 1, MT)));
        Add("etcher_front", "蝕刻機", Front(0xE05AD0, p => p.R(4, 3, 8, 1, MT).R(4, 5, 8, 3, 0xE05AD0).R(5, 6, 6, 1, 0xFFC6F8).S(3, 6, 0x8A3580).S(12, 6, 0x8A3580).R(4, 9, 8, 1, SI).R(5, 10, 6, 1, MT)));
        Add("wafer_prober_front", "探針台", Front(T, p => p.R(5, 3, 6, 2, MT).R(6, 5, 1, 3, AM).R(9, 5, 1, 3, AM).R(4, 9, 8, 1, GN).S(6, 9, RD).R(5, 10, 6, 1, MT)));
        Add("wafer_dicer_front", "切割機", Front(T, p => p.Disc(7.5, 6, 2.9, 0xC6CBD0).R(7, 6, 2, 1, D).S(5, 9, AM).S(4, 8, AM).R(3, 9, 5, 1, PU).R(9, 9, 4, 1, PU).R(3, 10, 10, 1, MT)));
        Add("chip_packager_front", "封裝機", Front(AM, p => p.R(7, 3, 2, 4, AM).R(6, 6, 4, 1, MT).R(3, 10, 10, 1, MT).R(4, 8, 2, 2, 0x59616B).R(7, 8, 2, 2, 0x59616B).R(10, 8, 2, 2, 0x59616B).S(7, 8, GD).S(4, 8, GD).S(10, 8, GD)));
        Add("burn_in_oven_front", "燒機爐", Front(OR, p => { p.R(3, 3, 10, 8, 0x6A2A12); for (int y = 4; y < 11; y += 3) { p.R(3, y + 1, 10, 1, OR); for (int i = 4; i < 13; i += 3) p.R(i, y, 2, 1, K); } }));
        Add("chip_sorter_front", "分級機", Front(T, p => p.R(3, 4, 10, 1, MT).R(6, 5, 2, 2, AM).R(3, 8, 2, 3, GD).R(6, 8, 2, 3, T).R(8, 8, 2, 3, BL).R(11, 8, 2, 3, RD)));

        sec = "流體";
        Add("photoresist_still", "光阻", Fluid(0xD9822B, 1));
        Add("etchant_still", "蝕刻液", Fluid(0x8CC534, 4));
        Add("coolant_still", "冷卻液", Fluid(0x2FB4C6, 7));

        sec = "機房";
        P rs = Case(0x2B3037, 20); for (int y = 3; y < 13; y += 2) for (int x = 3 + (y / 2) % 2; x < 13; x += 2) rs.S(x, y, K); Add("rack_side", "機櫃側面", rs);
        P re = Case(0x2B3037, 21).R(2, 1, 12, 14, K); for (int y = 2; y < 15; y += 2) re.S(2, y, 0xC6CBD0).S(13, y, 0xC6CBD0); Add("rack_front_empty", "機櫃正面（空）", re);
        P rf = Case(0x2B3037, 22).R(2, 1, 12, 14, K); for (int u = 0; u < 4; u++) { int y = 1 + u * 4 - (u > 0 ? 0 : 0); int h = u == 3 ? 2 : 3; rf.R(2, y, 12, h, 0x4A515A); for (int i = 3; i < 9; i += 2) rf.R(i, y + 1, 1, 1, MT); rf.S(11, y + 1, u == 2 ? AM : GN).S(12, y + 1, u == 1 ? PU : BL); } Add("rack_front_filled", "機櫃正面（滿）", rf);
        P ac2 = Case(W, 23).R(0, 14, 16, 2, D).Disc(7.5, 7, 5.5, D).Disc(7.5, 7, 4.5, K).L(7, 6, 4, 4, BL).L(8, 6, 11, 4, BL).L(8, 7, 11, 10, BL).L(7, 7, 4, 10, BL).R(7, 6, 2, 2, 0xE2F4FF); Add("cooling_unit_front", "機房空調", ac2);
        P rfl = Case(0xC3C9CF, 24); for (int y = 3; y < 13; y += 3) for (int x = 3; x < 13; x += 3) rfl.R(x, y, 1, 1, 0x59616B); Add("raised_floor", "高架地板", rfl);
        P ctt = Dark(25).R(0, 5, 16, 2, BL).R(0, 8, 16, 1, 0xFFC83A).R(0, 10, 16, 1, OR); for (int i = 2; i < 16; i += 6) ctt.R(i, 2, 1, 12, 0xC6CBD0); Add("cable_tray", "線槽", ctt);
        P mc = Case(0x2B3037, 26).R(1, 2, 14, 10, K).R(2, 3, 12, 8, 0x102A36).L(3, 9, 5, 7, T).L(5, 7, 7, 8, T).L(7, 8, 10, 4, T).R(11, 8, 1, 2, AM).R(12, 6, 1, 4, GN).R(3, 4, 4, 1, BL).R(6, 13, 4, 1, MT); Add("monitoring_console", "監控台", mc);
    }

    static void Sheet(string path, bool block) {
        List<Tex> ts = all.FindAll(t => t.Block == block);
        int cols = 8, cw = 120, ch = 116, head = 44, h = 16; string s = null; int n = 0;
        foreach (Tex t in ts) { if (t.Sec != s) { if (n > 0) h += ch; h += head; s = t.Sec; n = 0; } if (n == cols) { h += ch; n = 0; } n++; }
        h += ch + 12;
        using (Bitmap b = new Bitmap(cols * cw + 24, h)) using (Graphics g = Graphics.FromImage(b))
        using (Font f1 = new Font("Microsoft JhengHei", 18, FontStyle.Bold, GraphicsUnit.Pixel)) using (Font f2 = new Font("Microsoft JhengHei", 13, GraphicsUnit.Pixel))
        using (StringFormat sf = new StringFormat()) using (SolidBrush slot = new SolidBrush(Color.FromArgb(0x6C, 0x74, 0x7E))) {
            sf.Alignment = StringAlignment.Center; sf.FormatFlags = StringFormatFlags.NoWrap;
            g.Clear(Color.FromArgb(0x24, 0x28, 0x2E)); g.TextRenderingHint = TextRenderingHint.AntiAliasGridFit;
            g.InterpolationMode = InterpolationMode.NearestNeighbor; g.PixelOffsetMode = PixelOffsetMode.Half;
            int y = 16; s = null; n = 0;
            foreach (Tex t in ts) {
                if (t.Sec != s) { if (n > 0) y += ch; g.DrawString(t.Sec, f1, Brushes.White, 18, y + 8); y += head; s = t.Sec; n = 0; }
                if (n == cols) { y += ch; n = 0; }
                int x = 12 + n * cw + 20;
                if (!block) g.FillRectangle(slot, x - 4, y - 4, 88, 88);
                using (Bitmap i = t.Pic.Bmp()) g.DrawImage(i, new Rectangle(x, y, 80, 80), new Rectangle(0, 0, 16, 16), GraphicsUnit.Pixel);
                g.DrawString(t.Name, f2, Brushes.Gainsboro, new RectangleF(x - 22, y + 86, 124, 22), sf);
                n++;
            }
            b.Save(path, ImageFormat.Png);
        }
    }
    public static string Run(string root) {
        all.Clear(); Items(); Blocks();
        int i = 0, k = 0;
        foreach (string d in new string[] { "item", "block" }) Directory.CreateDirectory(Path.Combine(root, "textures", d));
        HashSet<string> ids = new HashSet<string>();
        foreach (Tex t in all) {
            if (!ids.Add(t.Block + t.Id)) throw new Exception("duplicate " + t.Id);
            using (Bitmap b = t.Pic.Bmp()) b.Save(Path.Combine(root, "textures", t.Block ? "block" : "item", t.Id + ".png"), ImageFormat.Png);
            if (t.Block) k++; else i++;
        }
        Sheet(Path.Combine(root, "overview_items.png"), false); Sheet(Path.Combine(root, "overview_blocks.png"), true);
        return "items=" + i + " blocks=" + k;
    }
}
