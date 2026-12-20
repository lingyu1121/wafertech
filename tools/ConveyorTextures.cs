using System.Drawing;
using System.Drawing.Imaging;
using System.IO;

// 輸送帶的材質：白色側板、深色滾筒端，以及會動的皮帶（8 格動畫，每 tick 往前 1 像素）
public static class ConveyorTextures {
    static Color C(int rgb) { return Color.FromArgb(255, (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255); }

    public static void Run(string assets) {
        string dir = Path.Combine(assets, "textures/block");
        using (Bitmap b = new Bitmap(16, 16)) {
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
                int c = y == 9 ? 0xF2F4F4 : y == 15 ? 0x8E9599 : y == 12 ? 0x2F6CA8 : y == 0 || x == 0 ? 0xEEF0F0 : 0xDADEDF;
                if (y >= 10 && y <= 14 && y != 12 && (x == 2 || x == 13)) c = 0x9AA1A4;
                if (y < 9 && (x + y) % 7 == 0) c = 0xD2D6D7;
                b.SetPixel(x, y, C(c));
            }
            b.Save(Path.Combine(dir, "conveyor_side.png"), ImageFormat.Png);
        }
        using (Bitmap b = new Bitmap(16, 16)) {
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
                int c = y <= 10 ? 0x3C4045 : y == 11 ? 0x6A7076 : y == 14 ? 0x23262A : 0x4A4F55;
                if (y >= 11 && x % 4 == 0) c = 0x8C9399;
                b.SetPixel(x, y, C(c));
            }
            b.Save(Path.Combine(dir, "conveyor_end.png"), ImageFormat.Png);
        }
        using (Bitmap b = new Bitmap(16, 128)) {
            for (int f = 0; f < 8; f++) for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
                int r = (y + f) % 8;
                int c = (x + y * 3) % 11 == 0 ? 0x34373C : 0x2E3035;
                if (r == 0) c = 0x4E5359;
                if (r == 1) c = 0x24262A;
                int mid = 7;
                if ((r == 3 && (x == mid || x == mid + 1)) || (r == 4 && (x == mid - 1 || x == mid + 2)) || (r == 5 && (x == mid - 2 || x == mid + 3))) c = 0xC9A227;
                if (x <= 2 || x >= 13) c = r < 4 ? 0x1E2023 : 0x27292D;
                b.SetPixel(x, f * 16 + y, C(c));
            }
            b.Save(Path.Combine(dir, "conveyor_belt.png"), ImageFormat.Png);
        }
        File.WriteAllText(Path.Combine(dir, "conveyor_belt.png.mcmeta"), "{ \"animation\": { \"frametime\": 1 } }\n");
    }
}