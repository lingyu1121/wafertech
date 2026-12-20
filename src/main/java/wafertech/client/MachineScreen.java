package wafertech.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import wafertech.WaferTech;
import wafertech.machine.MachineMenu;

public class MachineScreen extends AbstractContainerScreen<MachineMenu> {
    private static final int ARC_X = 83;
    private static final int ARC_Y = 43;
    private static final int ARC_WIDTH = 32;
    private static final int[] ARC = {0, -2, -4, -1, 2, 4, 1, -3, -5, -2, 1, 3, 5, 2, -1, -4};

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        // 氣體量表：滑鼠指著才顯示數字，不會蓋到格子
        if (usesGas() && mouseX >= leftPos + GAUGE_X - 1 && mouseX < leftPos + GAUGE_X + 9 && mouseY >= topPos + 19 && mouseY < topPos + 70) {
            graphics.renderTooltip(font, Component.translatable("gui.wafertech.gas_gauge", menu.gas(), CAPACITY), mouseX, mouseY);
        }
    }

    private static final int GAUGE_X = 14;
    private static final int CAPACITY = 16000;

    private boolean usesGas() {
        return switch (menu.machine) {
            case CHLORINATION_TOWER, REDUCTION_FURNACE, CLEANER -> true;
            default -> menu.gas() > 0;
        };
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // 標題寫在深色的標題列上
        graphics.drawString(font, title, 8, 5, 0xFFF2F5F6, false);
        boolean running = menu.progress() > 0;
        Component status = running
                ? Component.translatable("gui.wafertech.running", Math.round(menu.progress() * 100))
                : Component.translatable("gui.wafertech.idle");
        int width = font.width(status);
        graphics.drawString(font, status, imageWidth - 20 - width, 5, running ? 0xFF7FE08A : 0xFFFFC46A, false);
        // 格子下面的小字
        label(graphics, "gui.wafertech.slot_in", 35 + 8, 53);
        label(graphics, "gui.wafertech.slot_aux", 57 + 8, 53);
        label(graphics, "gui.wafertech.slot_out", 125 + 8, 53);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF23292D, false);
    }

    private void label(GuiGraphics graphics, String key, int centerX, int y) {
        Component text = Component.translatable(key);
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, y, 0);
        graphics.pose().scale(0.75F, 0.75F, 1);
        graphics.drawString(font, text, -font.width(text) / 2, 0, 0xFF3C4A50, false);
        graphics.pose().popPose();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        int right = x + imageWidth;
        int bottom = y + imageHeight;
        // 四角削掉的鈦金屬外框
        g.fill(x + 2, y, right - 2, bottom, 0xFF3B3F42);
        g.fill(x, y + 2, right, bottom - 2, 0xFF3B3F42);
        g.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFF3B3F42);
        g.fill(x + 1, y + 2, right - 2, bottom - 2, 0xFFE0E3E1);
        g.fillGradient(x + 2, y + 2, right - 2, bottom - 2, 0xFFB4B9B9, 0xFF959B9D);
        for (int row = 4; row < imageHeight - 4; row += 3) {
            g.fill(x + 3, y + row, right - 3, y + row + 1, row % 2 == 0 ? 0x14FFFFFF : 0x10000000);
        }
        // 深色標題列＋藍色細線，跟機台的藍色腰帶一樣
        g.fill(x + 2, y + 2, right - 2, y + 15, 0xFF2A3034);
        g.fill(x + 2, y + 15, right - 2, y + 16, 0xFF2F6CA8);
        int lamp = menu.progress() > 0 ? 0xFF55D860 : 0xFFFFB52E;
        g.fill(right - 16, y + 4, right - 8, y + 12, 0xFF15181A);
        g.fill(right - 15, y + 5, right - 9, y + 11, lamp);
        g.fill(right - 14, y + 6, right - 12, y + 7, 0xB0FFFFFF);

        g.fill(x + 7, y + 17, right - 7, y + 71, 0xFF1E2123);
        g.fill(x + 8, y + 18, right - 8, y + 70, 0xFFB4BCBE);
        for (int gx = 8; gx < 160; gx += 8) {
            g.fill(x + 8 + gx, y + 18, x + 9 + gx, y + 70, 0x18717C80);
        }
        for (int gy = 8; gy < 52; gy += 8) {
            g.fill(x + 8, y + 18 + gy, right - 8, y + 19 + gy, 0x18717C80);
        }
        int line = 0xFF4A565C;
        g.fill(x + 27, y + ARC_Y, x + 34, y + ARC_Y + 1, line);
        g.fill(x + 74, y + ARC_Y, x + 79, y + ARC_Y + 1, line);
        g.fill(x + 119, y + ARC_Y, x + 124, y + ARC_Y + 1, line);
        g.fill(x + 142, y + ARC_Y, x + 149, y + ARC_Y + 1, line);

        for (Slot slot : menu.slots) {
            int sx = x + slot.x;
            int sy = y + slot.y;
            boolean machine = slot.y < 71;
            g.fill(sx - 1, sy - 1, sx + 17, sy + 17, machine ? 0xFF717C80 : 0xFF4E5456);
            g.fill(sx, sy, sx + 16, sy + 16, machine ? 0xFF8A9396 : 0xFF7B8183);
        }

        switch (menu.machine) {
            case EVAPORATION_POND -> drawPond(g, x, y);
            case ELECTROLYZER -> drawCell(g, x, y);
            case ARC_FURNACE -> drawArc(g, x, y, line);
            case CHLORINATION_TOWER -> drawTower(g, x, y);
            case REDUCTION_FURNACE -> drawRods(g, x, y);
            case CRYSTAL_FURNACE -> drawCrystal(g, x, y);
            case WIRE_SAW -> drawSaw(g, x, y);
            case POLISHER -> drawPolish(g, x, y);
            case CLEANER -> drawClean(g, x, y);
        }
        // 管線送進來的氣體：左邊一支直立量表
        if (usesGas()) {
            int gx = x + GAUGE_X;
            g.fill(gx - 1, y + 19, gx + 9, y + 70, 0xFF1E2123);
            g.fill(gx, y + 20, gx + 8, y + 69, 0xFF2A2F33);
            int fill = Math.round(49 * Math.min(1F, menu.gas() / (float) CAPACITY));
            g.fillGradient(gx, y + 69 - fill, gx + 8, y + 69, 0xFF8ED0F0, 0xFF2F6CA8);
            for (int tick = 1; tick < 4; tick++) {
                g.fill(gx, y + 20 + tick * 12, gx + 3, y + 21 + tick * 12, 0x90FFFFFF);
            }
            g.fill(gx + 1, y + 21, gx + 2, y + 68, 0x30FFFFFF);
        }
    }

    private void drawArc(GuiGraphics g, int x, int y, int line) {
        // 左右電極與電弧
        for (int ex : new int[]{ARC_X - 4, ARC_X + ARC_WIDTH}) {
            g.fill(x + ex, y + ARC_Y - 7, x + ex + 4, y + ARC_Y + 8, 0xFF0B0E12);
            g.fill(x + ex, y + ARC_Y - 3, x + ex + 4, y + ARC_Y + 4, 0xFFC9784F);
        }
        g.fill(x + ARC_X, y + ARC_Y - 8, x + ARC_X + ARC_WIDTH, y + ARC_Y + 9, 0xFF23272A);
        int lit = Math.round(menu.progress() * ARC_WIDTH);
        long flicker = minecraft.level.getGameTime() / 2;
        for (int i = 0; i < ARC_WIDTH; i++) {
            int px = x + ARC_X + i;
            if (i >= lit) {
                if (i % 4 < 2) {
                    g.fill(px, y + ARC_Y, px + 1, y + ARC_Y + 1, line);
                }
                continue;
            }
            int from = ARC[(int) ((i + flicker * 5) % ARC.length)];
            int to = ARC[(int) ((i + 1 + flicker * 5) % ARC.length)];
            int low = Math.min(from, to);
            int high = Math.max(from, to);
            g.fill(px, y + ARC_Y + low - 1, px + 1, y + ARC_Y + high + 2, 0xFFFF8A2A);
            g.fill(px, y + ARC_Y + low, px + 1, y + ARC_Y + high + 1, 0xFFFFF0B0);
        }
    }

    /** 進度是精餾塔裡一層層積起來的液體，蒸氣往上冒。 */
    private void drawTower(GuiGraphics g, int x, int y) {
        int center = x + ARC_X + ARC_WIDTH / 2;
        g.fill(center - 9, y + 20, center + 9, y + 66, 0xFF4E5456);
        g.fill(center - 7, y + 22, center + 7, y + 64, 0xFF23272A);
        g.fill(center - 15, y + 18, center + 15, y + 22, 0xFF4E5456);
        g.fill(center - 21, y + 66, center + 21, y + 69, 0xFF3B3F42);
        float progress = menu.progress();
        long now = minecraft.level.getGameTime();
        for (int tray = 0; tray < 5; tray++) {
            int ty = y + 60 - tray * 8;
            g.fill(center - 7, ty, center + 7, ty + 1, 0xFF8D969C);
            if (progress * 5 > tray) {
                g.fill(center - 7, ty - 2, center + 7, ty, 0xFF8FC9A8);
            }
            if (progress > 0) {
                int dy = (int) ((now / 2 + tray * 3) % 7);
                g.fill(center - 4 + tray % 3 * 3, ty - 2 - dy, center - 3 + tray % 3 * 3, ty - 1 - dy, 0xFFEEF2F4);
            }
        }
    }

    /** 池子的水慢慢曬乾，池底的鹽越積越厚。 */
    private void drawPond(GuiGraphics g, int x, int y) {
        int center = x + ARC_X + ARC_WIDTH / 2;
        g.fill(center - 24, y + 40, center + 24, y + 64, 0xFF4E5456);
        g.fill(center - 22, y + 40, center + 22, y + 62, 0xFF23272A);
        float progress = menu.progress();
        int water = Math.round(16 * (1 - progress * 0.7F));
        int salt = Math.round(6 * progress);
        g.fill(center - 22, y + 62 - salt - water, center + 22, y + 62 - salt, 0xFF3A6FD0);
        g.fill(center - 22, y + 62 - salt, center + 22, y + 62, 0xFFF0F2F2);
        if (progress > 0) {
            long now = minecraft.level.getGameTime();
            for (int i = 0; i < 4; i++) {
                int dy = (int) ((now / 3 + i * 5) % 18);
                g.fill(center - 15 + i * 10, y + 58 - salt - water - dy, center - 13 + i * 10, y + 60 - salt - water - dy, 0xFFE6ECEE);
            }
        }
    }

    /** 電解液裡兩片電極，左邊冒氫氣、右邊冒黃綠色的氯氣。 */
    private void drawCell(GuiGraphics g, int x, int y) {
        int center = x + ARC_X + ARC_WIDTH / 2;
        g.fill(center - 22, y + 24, center + 22, y + 64, 0xFF4E5456);
        g.fill(center - 20, y + 26, center + 20, y + 62, 0xFF23272A);
        g.fill(center - 20, y + 34, center + 20, y + 62, 0xFF2E5C94);
        g.fill(center, y + 26, center + 1, y + 62, 0xFFE4E8EA);
        g.fill(center - 15, y + 22, center - 12, y + 58, 0xFF4A5258);
        g.fill(center + 12, y + 22, center + 15, y + 58, 0xFFC9784F);
        float progress = menu.progress();
        if (progress > 0) {
            long now = minecraft.level.getGameTime();
            for (int i = 0; i < 6; i++) {
                int side = i % 2 == 0 ? -1 : 1;
                int dy = (int) ((now / 2 + i * 4) % 26);
                int bx = center + side * (5 + i % 3 * 2);
                g.fill(bx, y + 58 - dy, bx + 2, y + 60 - dy, side < 0 ? 0xFFEEF2F4 : 0xFFC8D84A);
            }
        }
    }

    /** 進度是鐘罩裡越長越粗的矽棒。 */
    private void drawRods(GuiGraphics g, int x, int y) {
        int left = x + ARC_X - 4;
        int width = ARC_WIDTH + 8;
        g.fill(left + 3, y + 23, left + width - 3, y + 61, 0xFF4E5456);
        g.fill(left + 1, y + 25, left + width - 1, y + 61, 0xFF4E5456);
        g.fill(left, y + 28, left + width, y + 61, 0xFF4E5456);
        g.fill(left + 4, y + 24, left + width - 4, y + 61, 0xFF23272A);
        g.fill(left + 1, y + 28, left + width - 1, y + 61, 0xFF23272A);
        g.fill(left - 2, y + 61, left + width + 2, y + 64, 0xFF3B3F42);
        float progress = menu.progress();
        int thick = 1 + Math.round(progress * 4);
        int edge = progress > 0 ? 0xFFE8641A : 0xFF8A929C;
        int core = progress > 0 ? 0xFFFFD98A : 0xFFB4BCC4;
        int top = y + 30;
        for (int pair = 0; pair < 2; pair++) {
            int a = left + 6 + pair * 18;
            int b = a + 10;
            g.fill(a - thick / 2, top, a - thick / 2 + thick, y + 61, edge);
            g.fill(b - thick / 2, top, b - thick / 2 + thick, y + 61, edge);
            g.fill(a - thick / 2, top, b - thick / 2 + thick, top + thick, edge);
            g.fill(a, top + thick / 2, a + 1, y + 61, core);
            g.fill(b, top + thick / 2, b + 1, y + 61, core);
            g.fill(a, top + thick / 2, b + 1, top + thick / 2 + 1, core);
        }
    }
    /** 進度是從熔融矽裡慢慢拉高的矽棒。 */
    private void drawCrystal(GuiGraphics g, int x, int y) {
        int center = x + ARC_X + ARC_WIDTH / 2;
        // 拉晶筒、爐腔、底座
        g.fill(center - 11, y + 20, center + 11, y + 42, 0xFF4E5456);
        g.fill(center - 16, y + 39, center + 16, y + 65, 0xFF4E5456);
        g.fill(center - 19, y + 42, center + 19, y + 65, 0xFF4E5456);
        g.fill(center - 9, y + 22, center + 9, y + 42, 0xFF23272A);
        g.fill(center - 14, y + 41, center + 14, y + 63, 0xFF23272A);
        g.fill(center - 17, y + 44, center + 17, y + 63, 0xFF23272A);
        g.fill(center - 21, y + 65, center + 21, y + 68, 0xFF3B3F42);
        float progress = menu.progress();
        boolean hot = progress > 0;
        int surface = y + 55;
        // 坩堝和熔融矽，兩側是加熱器
        g.fill(center - 12, surface - 2, center + 12, y + 62, 0xFF8A7A66);
        g.fill(center - 10, surface - 2, center + 10, surface, 0xFF23272A);
        g.fill(center - 10, surface, center + 10, y + 60, hot ? 0xFFE8641A : 0xFF6B7278);
        g.fill(center - 10, surface, center + 10, surface + 1, hot ? 0xFFFFD98A : 0xFF8A929C);
        for (int row = 0; row < 3; row++) {
            int hy = surface - 1 + row * 3;
            g.fill(center - 16, hy, center - 13, hy + 2, hot ? 0xFFFF8A2A : 0xFF5A4A40);
            g.fill(center + 13, hy, center + 16, hy + 2, hot ? 0xFFFF8A2A : 0xFF5A4A40);
        }
        int top = surface - Math.round(progress * 28);
        g.fill(center, y + 22, center + 1, Math.max(top, y + 24), 0xFFB4BCC4);
        if (hot) {
            for (int row = top; row < surface; row++) {
                int half = Math.min(5, 1 + row - top);
                g.fill(center - half, row, center + half + 1, row + 1, 0xFF8C9FB8);
                g.fill(center - half + 1, row, center - half + 2 + half / 3, row + 1, 0xFFDCE7F0);
            }
            g.fill(center - 4, surface - 1, center + 5, surface, 0xFFFFB060);
        }
    }

    /** 三個槽：晶圓匣依序泡進 SC-1、純水、SC-2；進度條是槽底亮起的燈。 */
    private void drawClean(GuiGraphics g, int x, int y) {
        int center = x + ARC_X + ARC_WIDTH / 2;
        g.fill(center - 25, y + 22, center + 25, y + 66, 0xFF4E5456);
        g.fill(center - 23, y + 24, center + 23, y + 64, 0xFF23272A);
        int[] liquid = {0xFF9CC8DA, 0xFF3A6FD0, 0xFFC8D89A};
        float progress = menu.progress();
        for (int i = 0; i < 3; i++) {
            int tx = center - 22 + i * 15;
            g.fill(tx, y + 44, tx + 14, y + 62, 0xFF8D969C);
            g.fill(tx + 1, y + 46, tx + 13, y + 61, liquid[i]);
            g.fill(tx + 1, y + 61, tx + 13, y + 62, progress * 3 > i ? 0xFF55D860 : 0xFF2B5A30);
        }
        g.fill(center - 23, y + 28, center + 23, y + 30, 0xFF8D969C);
        int tank = Math.min(2, (int) (progress * 3));
        long now = minecraft.level.getGameTime();
        int dip = progress > 0 ? (int) Math.round((Math.sin(now * 0.2) + 1) * 4) : 0;
        int cx = center - 15 + tank * 15;
        g.fill(cx - 1, y + 30, cx + 1, y + 38 + dip, 0xFFB4BCC4);
        g.fill(cx - 5, y + 38 + dip, cx + 6, y + 50 + dip, 0xFFF2F2EC);
        for (int i = 0; i < 4; i++) {
            g.fill(cx - 4 + i * 3, y + 39 + dip, cx - 3 + i * 3, y + 49 + dip, 0xFFC8D4E0);
        }
    }

    /** 轉動的拋光盤上，研磨頭壓著晶圓來回擺；進度是晶圓表面越磨越亮。 */
    private void drawPolish(GuiGraphics g, int x, int y) {
        int center = x + ARC_X + ARC_WIDTH / 2;
        g.fill(center - 24, y + 22, center + 24, y + 66, 0xFF4E5456);
        g.fill(center - 22, y + 24, center + 22, y + 64, 0xFF23272A);
        float progress = menu.progress();
        long now = minecraft.level.getGameTime();
        // 拋光盤（從側面看）與上面的拋光墊
        g.fill(center - 20, y + 54, center + 20, y + 60, 0xFF8D969C);
        g.fill(center - 20, y + 52, center + 20, y + 54, 0xFFD9C89C);
        g.fill(center - 3, y + 60, center + 3, y + 64, 0xFF4E5456);
        if (progress > 0) {
            for (int i = 0; i < 5; i++) {
                int gx = (int) ((now + i * 8) % 40);
                g.fill(center - 20 + gx, y + 52, center - 19 + gx, y + 54, 0xFFA89870);
            }
        }
        // 研磨頭與晶圓，運轉時左右擺
        int sweep = progress > 0 ? (int) Math.round(Math.sin(now * 0.15) * 5) : 0;
        int hx = center + 4 + sweep;
        g.fill(hx - 1, y + 24, hx + 1, y + 44, 0xFF8D969C);
        g.fill(hx - 9, y + 44, hx + 9, y + 50, 0xFFB4BCC4);
        int shine = Math.round(progress * 16);
        g.fill(hx - 8, y + 50, hx + 8, y + 52, 0xFF697B96);
        g.fill(hx - 8, y + 50, hx - 8 + shine, y + 52, 0xFFDCE7F0);
        // 拋光液噴嘴
        g.fill(center - 14, y + 26, center - 12, y + 40, 0xFF2F6CA8);
        if (progress > 0) {
            int dy = (int) (now / 2 % 12);
            g.fill(center - 14, y + 40 + dy, center - 12, y + 42 + dy, 0xFFE8E4D8);
        }
    }

    /** 進度是鑽石線往上切進矽棒的深度。 */
    private void drawSaw(GuiGraphics g, int x, int y) {
        int left = x + ARC_X - 3;
        int right = left + ARC_WIDTH + 6;
        g.fill(left + 2, y + 21, right - 2, y + 66, 0xFF4E5456);
        g.fill(left, y + 23, right, y + 64, 0xFF4E5456);
        g.fill(left + 2, y + 23, right - 2, y + 64, 0xFF23272A);
        float progress = menu.progress();
        // 進給座和矽棒
        g.fill(left + 15, y + 23, right - 15, y + 27, 0xFF8D969C);
        g.fill(left + 5, y + 27, right - 5, y + 29, 0xFFE8B51E);
        int top = y + 29;
        int bottom = y + 45;
        for (int row = top; row < bottom; row++) {
            int shade = row < top + 3 ? 0xFFB2C2D4 : row < top + 6 ? 0xFFDCE7F0 : row < top + 11 ? 0xFF8C9FB8 : 0xFF697B96;
            g.fill(left + 5, row, right - 5, row + 1, shade);
        }
        // 導輪
        g.fill(left + 3, y + 50, right - 3, y + 62, 0xFF36363A);
        g.fill(left + 3, y + 52, right - 3, y + 54, 0xFF54545A);
        int cut = Math.round(progress * (bottom - top));
        long flicker = minecraft.level.getGameTime() / 2;
        for (int i = 0; i < 9; i++) {
            int wx = left + 7 + i * 3;
            g.fill(wx, bottom - cut, wx + 1, bottom, 0xFF23272A);
            int color = progress > 0 && (i + flicker) % 3 == 0 ? 0xFFFFF0B0 : 0xFFE0B040;
            g.fill(wx, bottom - cut, wx + 1, bottom - cut + 1, color);
            g.fill(wx, y + 48, wx + 1, y + 62, color);
        }
        if (progress > 0) {
            for (int i = 0; i < 4; i++) {
                int dy = (int) ((minecraft.level.getGameTime() + i * 5) % 12);
                g.fill(left + 6 + i * 8, y + 46 + dy, left + 7 + i * 8, y + 48 + dy, 0xFF6FB4E8);
            }
        }
    }

    @EventBusSubscriber(modid = WaferTech.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static class Registration {
        @SubscribeEvent
        static void registerScreens(RegisterMenuScreensEvent event) {
            event.register(WaferTech.MACHINE_MENU.get(), MachineScreen::new);
        }
    }
}
