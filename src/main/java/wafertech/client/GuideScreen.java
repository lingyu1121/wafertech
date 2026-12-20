package wafertech.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.state.BlockState;
import java.util.LinkedHashMap;
import wafertech.machine.MachineBlock;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.ItemLike;
import org.lwjgl.glfw.GLFW;
import wafertech.WaferTech;
import wafertech.machine.Machine;
import wafertech.machine.MachineRecipe;

/** 晶圓製造手冊：操作面板造型。每台機器三頁（材料、怎麼蓋、怎麼用），物品都可以點開看配方。 */
public class GuideScreen extends Screen {
    private static final ResourceLocation PANEL = ResourceLocation.fromNamespaceAndPath(WaferTech.ID, "textures/gui/manual.png");
    private static final int WIDTH = 396;
    private static final int HEIGHT = 224;
    private static final int TEXT_X = 184;
    private static final int TEXT_WIDTH = 142;
    private static final int KEY_X = 342;
    private static final int KEY_Y = 10;
    private static final int KEY_STEP = 26;
    private static final int ARROW_Y = 170;
    private static final int CLOSE_Y = 196;
    private static final int INK = 0xFF23292D;
    private static final int LINE = 0xFF3F4A50;
    private static final int FAINT = 0xFF717C80;
    private static final int ACCENT = 0xFFB8520E;
    private static final int PANE = 0xFFB4BCBE;

    private interface Drawing {
        void draw(GuideScreen book);
    }

    /** kind：0 一般頁、1 材料、2 蓋法、3 使用。 */
    private record Sheet(int chapter, String key, Drawing drawing, Machine machine, int kind) {
        Sheet(int chapter, String key, Drawing drawing) {
            this(chapter, key, drawing, null, 0);
        }
    }

    private static final String[] CHAPTERS = {"overview", "arc", "chem", "tower", "reduction", "crystal", "saw", "polish", "clean", "ports", "trouble"};

    private static Sheet parts(int chapter, Machine machine, Machine also, ItemLike... extras) {
        return new Sheet(chapter, "parts", b -> b.materials(machine, also, extras), machine, 1);
    }

    private static Sheet build(int chapter, Machine machine) {
        return new Sheet(chapter, "build", b -> b.build(machine), machine, 2);
    }

    private static Sheet use(int chapter, Machine machine, String key) {
        return new Sheet(chapter, key, b -> b.process(machine), machine, 3);
    }

    private static final List<Sheet> SHEETS = List.of(
            new Sheet(0, "toc", GuideScreen::toc),
            new Sheet(0, "flow", GuideScreen::flow),
            parts(1, Machine.ARC_FURNACE, null),
            build(1, Machine.ARC_FURNACE),
            use(1, Machine.ARC_FURNACE, "smelt"),
            parts(2, Machine.EVAPORATION_POND, Machine.ELECTROLYZER, WaferTech.EMPTY_CANISTER.get()),
            build(2, Machine.EVAPORATION_POND),
            build(2, Machine.ELECTROLYZER),
            use(2, Machine.ELECTROLYZER, "e_use"),
            parts(3, Machine.CHLORINATION_TOWER, null),
            build(3, Machine.CHLORINATION_TOWER),
            use(3, Machine.CHLORINATION_TOWER, "t_use"),
            parts(4, Machine.REDUCTION_FURNACE, null),
            build(4, Machine.REDUCTION_FURNACE),
            use(4, Machine.REDUCTION_FURNACE, "r_use"),
            parts(5, Machine.CRYSTAL_FURNACE, null, WaferTech.SEED_CRYSTAL.get()),
            build(5, Machine.CRYSTAL_FURNACE),
            use(5, Machine.CRYSTAL_FURNACE, "c_use"),
            parts(6, Machine.WIRE_SAW, null, WaferTech.CUTTING_FLUID.get()),
            build(6, Machine.WIRE_SAW),
            use(6, Machine.WIRE_SAW, "s_use"),
            parts(7, Machine.POLISHER, null, WaferTech.POLISHING_SLURRY.get()),
            build(7, Machine.POLISHER),
            use(7, Machine.POLISHER, "p_use"),
            parts(8, Machine.CLEANER, null),
            build(8, Machine.CLEANER),
            use(8, Machine.CLEANER, "q_use"),
            new Sheet(9, "ports", b -> b.recipes("input_port", "output_port")),
            new Sheet(9, "belt", GuideScreen::belt),
            new Sheet(9, "gas", b -> b.recipes("gas_tank", "gas_pipe")),
            new Sheet(10, "trouble", b -> b.front(Machine.ARC_FURNACE, true)));

    /** 機器蓋好時那一步要顯示的說明。 */
    private static final Map<Machine, String> FORMED = Map.of(
            Machine.ARC_FURNACE, "formed", Machine.EVAPORATION_POND, "e_pond_formed", Machine.ELECTROLYZER, "e_formed",
            Machine.CHLORINATION_TOWER, "t_formed", Machine.REDUCTION_FURNACE, "r_formed", Machine.CRYSTAL_FURNACE, "c_formed",
            Machine.WIRE_SAW, "s_formed", Machine.POLISHER, "p_formed", Machine.CLEANER, "q_formed");

    /** 點擊區：圖面上畫出來的按鈕，每一格都記住面板座標和要做的事。 */
    private record Hotspot(double x, double y, double w, double h, Runnable action) {
    }

    private final List<Hotspot> hotspots = new ArrayList<>();
    /** 蓋法頁現在顯示到第幾層；等於機器高度代表「完工」。 */
    private static int step;
    /** 蓋法頁 3D 圖的轉角。 */
    private static float yaw = -32;
    /** 點了物品後跳出來的配方卡；空的代表沒開。 */
    private static ItemStack card = ItemStack.EMPTY;
    /** 總流程頁每一列對應的章：沙子沒有章，其餘是做出它的那台機器。 */
    private static final int[] FLOW_CHAPTER = {-1, 1, 3, 4, 5, 6, 7, 8};
    private static final int FLOW_TOP = 14;
    private static final int FLOW_STEP = 24;
    /** 記住上次看到的頁。 */
    private static int sheet;

    private GuiGraphics g;
    private float scale;
    private float left;
    private float top;
    private double mx;
    private double my;
    private ItemStack hovered = ItemStack.EMPTY;

    private GuideScreen() {
        super(Component.translatable("item.wafertech.guide_book"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideScreen());
    }

    public static int pageCount() {
        return SHEETS.size();
    }

    /** 截圖用：蓋法頁的某一層、配方卡。 */
    public void preview(int extra) {
        int base = 0;
        for (int i = 0; i < SHEETS.size(); i++) {
            if (SHEETS.get(i).machine() == Machine.CLEANER && SHEETS.get(i).kind() == 1) {
                base = i;
            }
        }
        switch (extra) {
            case 0 -> {
                show(base + 1);
                step = 1;
            }
            case 1 -> {
                show(base + 1);
                step = Machine.CLEANER.height;
            }
            case 2 -> {
                show(base);
                card = new ItemStack(WaferTech.CLEANING_TANK.get());
            }
            default -> {
                show(base + 2);
                card = new ItemStack(WaferTech.POLISHED_WAFER.get());
            }
        }
    }

    public void show(int target) {
        int next = Mth.clamp(target, 0, SHEETS.size() - 1);
        if (next != sheet) {
            step = 0;
            yaw = -32;
        }
        sheet = next;
        card = ItemStack.EMPTY;
    }

    private void turn(int target) {
        if (target >= 0 && target < SHEETS.size() && target != sheet) {
            show(target);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        }
    }

    @Override
    protected void init() {
        scale = Math.min(1, Math.min((width - 4F) / WIDTH, (height - 4F) / HEIGHT));
        left = Math.round((width - WIDTH * scale) / 2);
        top = Math.round((height - HEIGHT * scale) / 2);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        g = graphics;
        mx = (mouseX - left) / scale;
        my = (mouseY - top) / scale;
        hovered = ItemStack.EMPTY;
        hotspots.clear();
        Sheet current = SHEETS.get(sheet);
        int key = keyAt(mx, my);
        boolean close = onClose(mx, my);
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1);
        g.blit(PANEL, 0, 0, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        keys(current.chapter());
        text(current);
        // 圖面座標的原點在左側畫面內
        g.pose().translate(-5, 9, 0);
        mx += 5;
        my -= 9;
        current.drawing().draw(this);
        if (!card.isEmpty()) {
            drawCard();
        }
        g.pose().popPose();

        if (key >= 0) {
            g.renderTooltip(font, tr("chapter." + CHAPTERS[key]), mouseX, mouseY);
        } else if (close) {
            g.renderTooltip(font, tr("close"), mouseX, mouseY);
        } else if (!hovered.isEmpty()) {
            g.renderTooltip(font, hovered, mouseX, mouseY);
        }
    }

    // ---------- 機台 ----------

    /** 右側的實體按鍵：每章一顆，目前所在的章節會亮綠燈。 */
    private static ItemLike[] icons() {
        return new ItemLike[]{WaferTech.BLANK_WAFER.get(), WaferTech.ARC_FURNACE.get(), WaferTech.ELECTROLYZER.get(), WaferTech.CHLORINATION_TOWER.get(), WaferTech.REDUCTION_FURNACE.get(), WaferTech.CRYSTAL_FURNACE.get(), WaferTech.WIRE_SAW.get(), WaferTech.POLISHER.get(), WaferTech.CLEANER.get(), WaferTech.INPUT_PORT.get(), Items.SPYGLASS};
    }

    private void keys(int active) {
        ItemLike[] icons = icons();
        for (int i = 0; i < icons.length; i++) {
            int x = KEY_X + i % 2 * 24;
            int y = KEY_Y + i / 2 * KEY_STEP;
            boolean on = i == active;
            button(x, y, 22, 24, on);
            int down = on ? 1 : 0;
            g.renderItem(new ItemStack(icons[i]), x + 3, y + 2 + down);
            g.fill(x + 6, y + 19 + down, x + 16, y + 22 + down, on ? 0xFF55D860 : 0xFF2B5A30);
        }
        arrow(KEY_X, -1, sheet > 0);
        arrow(KEY_X + 24, 1, sheet < SHEETS.size() - 1);
        boolean over = onClose(mx, my);
        g.fill(KEY_X, CLOSE_Y, KEY_X + 46, CLOSE_Y + 18, 0xFFE8B51E);
        g.fill(KEY_X + 14, CLOSE_Y + 2, KEY_X + 32, CLOSE_Y + 16, 0xFF7E1812);
        g.fill(KEY_X + 13, CLOSE_Y + 4, KEY_X + 33, CLOSE_Y + 14, 0xFF7E1812);
        g.fill(KEY_X + 15, CLOSE_Y + 2, KEY_X + 31, CLOSE_Y + 14, over ? 0xFFF05A4A : 0xFFD03A2C);
        g.fill(KEY_X + 17, CLOSE_Y + 3, KEY_X + 27, CLOSE_Y + 5, 0xFFF58A7C);
    }

    private void button(int x, int y, int w, int h, boolean pressed) {
        g.fill(x, y, x + w, y + h, 0xFF2E3235);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, pressed ? 0xFF62686A : 0xFFE3E5E3);
        g.fill(x + 2, y + 2, x + w - 1, y + h - 1, pressed ? 0xFFB9BEBD : 0xFF777D7F);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, pressed ? 0xFFA3A8A9 : 0xFFC4C8C7);
    }

    private static int keyAt(double x, double y) {
        if (x < KEY_X || x >= KEY_X + 46 || y < KEY_Y) {
            return -1;
        }
        int key = (int) ((y - KEY_Y) / KEY_STEP) * 2 + (x >= KEY_X + 24 ? 1 : 0);
        boolean gap = (y - KEY_Y) % KEY_STEP >= 24 || (x - KEY_X) % 24 >= 22;
        return key < CHAPTERS.length && !gap ? key : -1;
    }

    private static boolean onClose(double x, double y) {
        return x >= KEY_X && x < KEY_X + 46 && y >= CLOSE_Y && y < CLOSE_Y + 18;
    }

    /** 畫面上方的標題列：頁名、頁碼。 */
    private void text(Sheet current) {
        g.drawString(font, title(current), 14, 11, 0xFFF2F5F5, false);
        // 右上角：章名和這一章的第幾頁，比總頁碼好懂
        int first = chapterStart(current.chapter());
        int count = 0;
        for (Sheet s : SHEETS) {
            if (s.chapter() == current.chapter()) {
                count++;
            }
        }
        String number = (sheet - first + 1) + " / " + count;
        Component chapter = tr("chapter." + CHAPTERS[current.chapter()]);
        g.drawString(font, number, 326 - font.width(number), 11, 0xFFF2F5F5, false);
        g.drawString(font, chapter, 320 - font.width(number) - font.width(chapter), 11, 0xFF9FD8F0, false);
        int y = 30;
        for (var line : wrap(body(current), TEXT_WIDTH)) {
            g.drawString(font, line, TEXT_X, y, INK, false);
            y += 10;
        }
    }

    private static int chapterStart(int chapter) {
        for (int i = 0; i < SHEETS.size(); i++) {
            if (SHEETS.get(i).chapter() == chapter) {
                return i;
            }
        }
        return 0;
    }

    /** 總流程頁上滑鼠指著的那一列（可以點去那台機器的章），沒有就是 -1。 */
    private int flowRow(double x, double y) {
        if (!SHEETS.get(sheet).key().equals("flow")) {
            return -1;
        }
        // 圖面座標相對畫面偏移 (-5, 9)
        double fx = x + 5;
        double fy = y - 9;
        int row = (int) Math.floor((fy - FLOW_TOP) / FLOW_STEP);
        if (fx < 26 || fx > 172 || fy < FLOW_TOP || row < 0 || row >= FLOW_CHAPTER.length || FLOW_CHAPTER[row] < 0) {
            return -1;
        }
        return row;
    }

    private void arrow(int x, int direction, boolean enabled) {
        boolean over = enabled && arrowAt(mx, my) == direction;
        button(x, ARROW_Y, 22, 18, false);
        int color = over ? ACCENT : enabled ? INK : 0xFF9DA3A4;
        for (int i = 0; i < 5; i++) {
            int column = direction > 0 ? x + 8 + i : x + 13 - i;
            g.fill(column, ARROW_Y + 4 + i, column + 1, ARROW_Y + 14 - i, color);
        }
    }

    private static int arrowAt(double x, double y) {
        if (y < ARROW_Y || y >= ARROW_Y + 18) {
            return 0;
        }
        return x >= KEY_X && x < KEY_X + 22 ? -1 : x >= KEY_X + 24 && x < KEY_X + 46 ? 1 : 0;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = (mouseX - left) / scale;
        double y = (mouseY - top) / scale;
        if (onClose(x, y)) {
            onClose();
            return true;
        }
        int tab = keyAt(x, y);
        if (tab >= 0) {
            for (int i = 0; i < SHEETS.size(); i++) {
                if (SHEETS.get(i).chapter() == tab) {
                    turn(i);
                    break;
                }
            }
            return true;
        }
        for (Hotspot spot : List.copyOf(hotspots)) {
            if (x >= spot.x() && x < spot.x() + spot.w() && y >= spot.y() && y < spot.y() + spot.h()) {
                spot.action().run();
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                return true;
            }
        }
        if (!hovered.isEmpty()) {
            card = hovered.copyWithCount(1);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
            return true;
        }
        if (!card.isEmpty()) {
            card = ItemStack.EMPTY;
            return true;
        }
        int row = flowRow(x, y);
        if (row >= 0) {
            turn(chapterStart(FLOW_CHAPTER[row]));
            return true;
        }
        int direction = arrowAt(x, y);
        if (direction != 0) {
            turn(sheet + direction);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        Sheet current = SHEETS.get(sheet);
        if (button == 0 && current.kind() == 2 && step < current.machine().height) {
            yaw += (float) (dragX / scale) * 1.5F;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        turn(sheet - (int) Math.signum(scrollY));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            turn(sheet + 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_PAGE_UP) {
            turn(sheet - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && !card.isEmpty()) {
            card = ItemStack.EMPTY;
            return true;
        }
        if (key == GLFW.GLFW_KEY_HOME || key == GLFW.GLFW_KEY_BACKSPACE) {
            turn(0);
            return true;
        }
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    // ---------- 製圖工具 ----------

    private static Component tr(String key, Object... args) {
        return Component.translatable("guide.wafertech." + key, args);
    }

    /** 中文照字斷行，不拆開數字，標點也不放在行首；其他語言用原版的斷行。 */
    private List<FormattedCharSequence> wrap(Component text, int width) {
        String all = text.getString();
        if (all.codePoints().noneMatch(Character::isIdeographic)) {
            return font.split(text, width);
        }
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String rest : all.split("\n", -1)) {
            while (font.width(rest) > width) {
                int cut = font.plainSubstrByWidth(rest, width).length();
                while (cut > 1 && ("，。、：；！？）".indexOf(rest.charAt(cut)) >= 0
                        || Character.isDigit(rest.charAt(cut)) && Character.isDigit(rest.charAt(cut - 1)))) {
                    cut--;
                }
                lines.add(FormattedCharSequence.forward(rest.substring(0, cut).stripTrailing(), Style.EMPTY));
                rest = rest.substring(cut).stripLeading();
            }
            lines.add(FormattedCharSequence.forward(rest, Style.EMPTY));
        }
        return lines;
    }

    private void note(Component text, int x, int y, int width, int color) {
        for (var line : wrap(text, width)) {
            g.drawString(font, line, x, y, color, false);
            y += 9;
        }
    }

    private void frame(int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void line(int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        for (int i = 0; i <= steps; i++) {
            int x = Math.round(Mth.lerp(i / (float) steps, x0, x1));
            int y = Math.round(Mth.lerp(i / (float) steps, y0, y1));
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    private void callout(int x, int y, int tx, int ty, Component text, boolean labelLeft) {
        int elbow = labelLeft ? tx + font.width(text) + 2 : tx - 2;
        line(x, y, elbow, ty + 4, INK);
        g.fill(x - 1, y - 1, x + 2, y + 2, ACCENT);
        g.drawString(font, text, tx, ty, INK, false);
    }

    private void rightArrow(int x, int y, int length) {
        g.fill(x, y, x + length, y + 1, LINE);
        line(x + length - 4, y - 3, x + length - 1, y, LINE);
        line(x + length - 4, y + 3, x + length - 1, y, LINE);
    }

    private void slot(ItemStack stack, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, FAINT);
        g.fill(x, y, x + 16, y + 16, 0xFF8A9396);
        item(stack, x, y);
    }

    private void item(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) {
            return;
        }
        g.renderItem(stack, x, y);
        g.renderItemDecorations(font, stack, x, y);
        boolean blocked = !card.isEmpty() && !drawingCard && inCard(mx, my);
        if (!blocked && mx >= x && mx < x + 16 && my >= y && my < y + 16) {
            hovered = stack;
        }
    }

    /** 記一個可以點的區域（圖面座標）。 */
    private void hotspot(int x, int y, int w, int h, Runnable action) {
        hotspots.add(new Hotspot(x - 5, y + 9, w, h, action));
    }

    private boolean over(int x, int y, int w, int h) {
        return (card.isEmpty() || drawingCard || !inCard(mx, my)) && mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ---------- 標題與內文 ----------

    private static Component machineName(Machine machine) {
        return Component.translatable("container.wafertech." + machine.id);
    }

    private Component title(Sheet current) {
        return switch (current.kind()) {
            case 1 -> current.machine() == Machine.EVAPORATION_POND ? tr("title.parts", tr("chapter.chem")) : tr("title.parts", machineName(current.machine()));
            case 2 -> tr("title.build", machineName(current.machine()));
            case 3 -> tr("title.use", machineName(current.machine()));
            default -> tr(current.key() + ".title");
        };
    }

    private Component body(Sheet current) {
        Machine machine = current.machine();
        return switch (current.kind()) {
            case 1 -> tr("parts_text");
            case 2 -> step >= machine.height ? tr(FORMED.get(machine)) : Component.literal(tr("build_text").getString() + "\n\n" + layerText(machine, step));
            default -> tr(current.key());
        };
    }

    /** 這一層要放什麼，直接從結構算出來，改了結構手冊也會對。 */
    static String layerText(Machine machine, int layer) {
        StringBuilder text = new StringBuilder(tr("layer_now", layer + 1, machine.height).getString());
        boolean hole = false;
        for (var entry : machine.count(layer).entrySet()) {
            text.append("\n・");
            if (entry.getKey() == Machine.Part.WATER) {
                text.append(tr("water_note").getString());
            } else {
                text.append(machine.icon(entry.getKey()).getHoverName().getString()).append(" ×").append(entry.getValue());
            }
        }
        for (Machine.Cell cell : machine.cells) {
            hole |= cell.y() == layer && cell.part() == Machine.Part.EMPTY;
        }
        if (hole) {
            text.append("\n\n").append(tr("keep_empty").getString());
        }
        return text.toString();
    }

    // ---------- 圖紙 ----------

    private void flow() {
        ItemLike[] items = {Items.SAND, WaferTech.RAW_SILICON.get(), WaferTech.TRICHLOROSILANE.get(), WaferTech.POLYSILICON.get(), WaferTech.SILICON_INGOT.get(), WaferTech.SLICED_WAFER.get(), WaferTech.POLISHED_WAFER.get(), WaferTech.BLANK_WAFER.get()};
        int over = flowRow(mx - 5, my + 9);
        for (int i = 0; i < items.length; i++) {
            int y = FLOW_TOP + i * FLOW_STEP;
            boolean ready = true;
            if (i == over) {
                g.fill(24, y, 172, y + FLOW_STEP, 0x40B8520E);
                g.drawString(font, "›", 164, y + 8, ACCENT, false);
            }
            frame(27, y + 1, 22, 22, ready ? ACCENT : FAINT);
            item(new ItemStack(items[i]), 30, y + 4);
            g.drawString(font, new ItemStack(items[i]).getHoverName(), 62, y + 3, INK, false);
            if (i > 0) {
                g.drawString(font, tr("flow." + i), 62, y + 13, ready ? ACCENT : FAINT, false);
                g.fill(38, y - 3, 39, y, LINE);
                line(36, y - 2, 38, y, LINE);
                line(40, y - 2, 38, y, LINE);
            }
        }
    }

    /** 配方直接讀遊戲資料，改了配方手冊也會跟著變。 */
    private void recipe(String name, int y) {
        var found = minecraft.level.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(WaferTech.ID, name));
        if (found.isEmpty() || !(found.get().value() instanceof ShapedRecipe recipe)) {
            return;
        }
        ItemStack result = recipe.getResultItem(minecraft.level.registryAccess());
        g.drawString(font, result.getHoverName(), 22, y, INK, false);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                boolean used = row < recipe.getHeight() && col < recipe.getWidth();
                Ingredient ingredient = used ? recipe.getIngredients().get(row * recipe.getWidth() + col) : Ingredient.EMPTY;
                slot(ingredient.isEmpty() ? ItemStack.EMPTY : ingredient.getItems()[0], 26 + col * 18, y + 17 + row * 18);
            }
        }
        rightArrow(88, y + 43, 26);
        frame(124, y + 31, 24, 24, ACCENT);
        item(result, 128, y + 35);
    }

    private void recipes(String first, String second) {
        recipe(first, 20);
        g.fill(20, 106, 172, 107, FAINT);
        recipe(second, 114);
    }

    /** 輸送帶的配方，以及兩種接法。 */
    private void belt() {
        recipe("conveyor", 20);
        g.fill(20, 106, 172, 107, FAINT);
        ItemLike[][] rows = {{Items.CHEST, WaferTech.CONVEYOR.get(), WaferTech.INPUT_PORT.get()}, {WaferTech.OUTPUT_PORT.get(), WaferTech.CONVEYOR.get(), Items.CHEST}};
        for (int row = 0; row < rows.length; row++) {
            int y = 122 + row * 36;
            for (int i = 0; i < 3; i++) {
                int x = 30 + i * 52;
                frame(x - 4, y - 4, 24, 24, i == 1 ? ACCENT : LINE);
                item(new ItemStack(rows[row][i]), x, y);
                if (i < 2) {
                    rightArrow(x + 22, y + 8, 24);
                }
            }
        }
    }

    private void recipeAndList(String name, Machine machine) {
        recipe(name, 20);
        g.fill(20, 106, 172, 107, FAINT);
        g.drawString(font, tr("list", Component.translatable("container.wafertech." + machine.id)), 22, 114, INK, false);
        int i = 0;
        for (var entry : machine.count(-1).entrySet()) {
            int x = 22 + i % 3 * 50;
            int y = 130 + i / 3 * 25;
            slot(machine.icon(entry.getKey()), x, y);
            g.drawString(font, "×" + entry.getValue(), x + 20, y + 5, LINE, false);
            i++;
        }
    }

    private void front(Machine machine, boolean broken) {
        int size = Math.min(30, 120 / machine.height);
        int gx = 34;
        int gy = 32;
        for (Machine.Cell cell : machine.cells) {
            if (cell.z() != 2) {
                continue;
            }
            int x = gx + cell.x() * size;
            int y = gy + (machine.height - 1 - cell.y()) * size;
            boolean missing = broken && cell.x() == 2 && cell.y() == 3;
            boolean wrong = broken && cell.x() == 0 && cell.y() == 2;
            if (missing) {
                for (int k = 0; k < size; k += 6) {
                    g.fill(x + k, y + 3, x + k + 3, y + 4, INK);
                    g.fill(x + k, y + size - 4, x + k + 3, y + size - 3, INK);
                    g.fill(x + 3, y + k, x + 4, y + k + 3, INK);
                    g.fill(x + size - 4, y + k, x + size - 3, y + k + 3, INK);
                }
                continue;
            }
            g.blit(x, y, 0, size, size, wrong ? ShapePainter.vanilla("dirt") : MachineRenderer.sprite(machine, cell.part()));
            if (wrong) {
                g.fill(x, y, x + size, y + size, 0x90D8281C);
                line(x + 5, y + 5, x + size - 6, y + size - 6, INK);
                line(x + size - 6, y + 5, x + 5, y + size - 6, INK);
            }
        }
        frame(gx, gy, size * 3, size * machine.height, LINE);
        // 尺寸標註
        g.fill(22, gy, 23, gy + size * machine.height, FAINT);
        g.fill(19, gy, 27, gy + 1, FAINT);
        g.fill(19, gy + size * machine.height - 1, 27, gy + size * machine.height, FAINT);
        int half = gy + size * machine.height / 2;
        g.fill(17, half - 6, 28, half + 6, PANE);
        g.drawString(font, String.valueOf(machine.height), 20, half - 4, INK, false);
        int dim = gy + size * machine.height + 11;
        g.fill(gx, dim, gx + size * 3, dim + 1, FAINT);
        g.fill(gx, dim - 4, gx + 1, dim + 4, FAINT);
        g.fill(gx + size * 3 - 1, dim - 4, gx + size * 3, dim + 4, FAINT);
        int middle = gx + size * 3 / 2;
        g.fill(middle - 6, dim - 5, middle + 6, dim + 6, PANE);
        g.drawString(font, "3", middle - 2, dim - 4, INK, false);
        if (broken) {
            callout(gx + size * 3 - 6, gy + 15, 128, gy + 2, tr("missing"), false);
            callout(gx + 15, gy + size + 15, 128, gy + 42, tr("wrong"), false);
        } else {
            int glass = gy + size * (machine.height - 3) + size / 2;
            callout(middle, glass, 128, glass - 17, tr("glass"), false);
            callout(middle, glass + size, 128, glass + size - 1, tr("controller"), false);
        }
        note(tr(broken ? "trouble.caption" : "front.caption"), 20, 182, 154, LINE);
    }

    private void layers(Machine machine, int first) {
        int shown = Math.min(2, machine.height - first);
        for (int n = 0; n < shown; n++) {
            int layer = first + n;
            int y = 18 + n * 97;
            g.drawString(font, tr("layer", layer + 1), 22, y, INK, false);
            Map<Machine.Part, Integer> counts = new EnumMap<>(Machine.Part.class);
            for (Machine.Cell cell : machine.cells) {
                if (cell.y() == layer) {
                    boolean empty = cell.part() == Machine.Part.EMPTY;
                    slot(empty ? ItemStack.EMPTY : machine.icon(cell.part()), 30 + cell.x() * 20, y + 13 + cell.z() * 20);
                    if (!empty) {
                        counts.merge(cell.part(), 1, Integer::sum);
                    }
                }
            }
            g.drawString(font, tr("facing"), 58 - font.width(tr("facing")) / 2, y + 75, ACCENT, false);
            int row = 0;
            for (var entry : counts.entrySet()) {
                int ly = y + 13 + row++ * 20;
                item(machine.icon(entry.getKey()), 112, ly);
                g.drawString(font, "×" + entry.getValue(), 132, ly + 4, LINE, false);
            }
        }
        if (shown > 1) {
            g.fill(20, 107, 172, 108, FAINT);
        }
    }

    private void machine(Machine machine) {
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(96, 112, 150);
        // 高的機器縮小一點，並把視線移到機身中間
        float zoom = machine.height > 4 ? 25 : 32;
        float middle = machine.height > 4 ? 2.9F : machine.height > 3 ? 1.8F : 1.4F;
        pose.scale(zoom, -zoom, zoom);
        pose.mulPose(Axis.XP.rotationDegrees(22));
        pose.mulPose(Axis.YP.rotationDegrees(-32));
        pose.translate(0, -middle, 0);
        Lighting.setupFor3DItems();
        MachineRenderer.renderMachine(machine, pose, g.bufferSource(), 560, true, 0, LightTexture.FULL_BRIGHT, 1, true);
        g.flush();
        pose.popPose();
        pose.pushPose();
        pose.translate(0, 0, 320);
        switch (machine) {
            case EVAPORATION_POND -> {
                callout(96, 96, 20, 40, tr("pool"), true);
                callout(70, 82, 20, 70, tr("scraper"), true);
                callout(101, 150, 140, 172, tr("console"), false);
            }
            case ELECTROLYZER -> {
                callout(77, 55, 20, 34, tr("gas_tanks"), true);
                callout(82, 128, 16, 104, tr("window"), true);
                callout(101, 157, 140, 172, tr("console"), false);
            }
            case ARC_FURNACE -> {
                callout(95, 50, 20, 36, tr("electrode"), true);
                callout(82, 132, 16, 104, tr("window"), true);
                callout(102, 152, 140, 172, tr("console"), false);
            }
            case CHLORINATION_TOWER -> {
                callout(97, 37, 20, 30, tr("condenser"), true);
                callout(96, 80, 20, 70, tr("column"), true);
                callout(86, 152, 16, 120, tr("bed"), true);
                callout(101, 169, 140, 186, tr("console"), false);
            }
            case REDUCTION_FURNACE -> {
                callout(92, 61, 20, 40, tr("bell"), true);
                callout(47, 141, 16, 100, tr("hydrogen"), true);
                callout(77, 114, 16, 186, tr("window"), true);
                callout(101, 157, 140, 172, tr("console"), false);
            }
            case CRYSTAL_FURNACE -> {
                callout(92, 41, 20, 34, tr("puller"), true);
                callout(86, 150, 16, 100, tr("ingot"), true);
                callout(101, 169, 140, 186, tr("console"), false);
            }
            case WIRE_SAW -> {
                callout(83, 105, 16, 50, tr("ingot"), true);
                callout(76, 119, 16, 168, tr("roller"), true);
                callout(105, 143, 140, 168, tr("console"), false);
            }
            case CLEANER -> {
                callout(84, 96, 16, 50, tr("cassette"), true);
                callout(96, 122, 16, 168, tr("tanks"), true);
                callout(105, 143, 140, 168, tr("console"), false);
            }
            case POLISHER -> {
                callout(82, 119, 16, 50, tr("head"), true);
                callout(95, 123, 16, 168, tr("platen"), true);
                callout(105, 143, 140, 168, tr("console"), false);
            }
        }
        pose.popPose();
    }

    private void process(Machine machine) {
        var recipes = minecraft.level.getRecipeManager().getAllRecipesFor(WaferTech.RECIPE_TYPE.get(machine).get());
        if (recipes.isEmpty()) {
            return;
        }
        MachineRecipe first = recipes.get(recipes.size() - 1).value();
        g.drawString(font, tr("slots"), 22, 20, INK, false);
        steps(first, 38);
        g.drawString(font, "1", 36, 58, ACCENT, false);
        g.drawString(font, "2", 68, 58, ACCENT, false);
        Component time = tr("seconds", first.time() / 20);
        g.drawString(font, time, 104 - font.width(time) / 2, 33, ACCENT, false);
        g.fill(20, 76, 172, 77, FAINT);
        g.drawString(font, tr("recipes"), 22, 84, INK, false);
        int y = 102;
        for (var holder : recipes) {
            steps(holder.value(), y);
            if (holder.value().reductant().isPresent()) {
                g.drawString(font, "+", 52, y + 5, LINE, false);
            }
            y += 26;
        }
    }

    // ---------- 目錄 ----------

    private void toc() {
        ItemLike[] icons = icons();
        for (int i = 1; i < CHAPTERS.length; i++) {
            int y = 14 + (i - 1) * 18;
            int chapter = i;
            int pages = (int) SHEETS.stream().filter(s -> s.chapter() == chapter).count();
            if (over(22, y, 150, 18)) {
                g.fill(22, y, 172, y + 18, 0x40B8520E);
            }
            g.renderItem(new ItemStack(icons[i]), 26, y + 1);
            g.drawString(font, tr("chapter." + CHAPTERS[i]), 48, y + 5, INK, false);
            Component count = tr("pages", pages);
            g.drawString(font, count, 168 - font.width(count), y + 5, FAINT, false);
            hotspot(22, y, 150, 18, () -> turn(chapterStart(chapter)));
        }
    }

    // ---------- 材料頁 ----------

    /** 蓋一座（或兩座）要的全部方塊，加上運轉時要另外做的東西；每一列都能點開配方。 */
    private void materials(Machine machine, Machine also, ItemLike[] extras) {
        Map<Item, Integer> need = new LinkedHashMap<>();
        for (Machine m : also == null ? new Machine[]{machine} : new Machine[]{machine, also}) {
            for (var entry : m.count(-1).entrySet()) {
                need.merge(m.icon(entry.getKey()).getItem(), entry.getValue(), Integer::sum);
            }
        }
        Component heading = also == null ? tr("list", machineName(machine)) : tr("need_both", machineName(machine), machineName(also));
        g.drawString(font, heading, 22, 16, ACCENT, false);
        int y = 28;
        int row = extras.length > 0 ? 17 : 19;
        for (var entry : need.entrySet()) {
            materialRow(new ItemStack(entry.getKey()), "×" + entry.getValue(), y, row);
            y += row;
        }
        if (extras.length > 0) {
            y += 4;
            g.drawString(font, tr("extras"), 22, y, ACCENT, false);
            y += 12;
            for (ItemLike extra : extras) {
                materialRow(new ItemStack(extra), "", y, row);
                y += row;
            }
        }
    }

    private void materialRow(ItemStack stack, String count, int y, int height) {
        if (over(20, y, 152, height)) {
            g.fill(20, y, 172, y + height, 0x40B8520E);
            g.drawString(font, "›", 164, y + (height - 8) / 2, ACCENT, false);
        }
        g.renderItem(stack, 24, y + (height - 16) / 2);
        g.drawString(font, stack.getHoverName(), 44, y + (height - 8) / 2, INK, false);
        g.drawString(font, count, 156 - font.width(count), y + (height - 8) / 2, LINE, false);
        hotspot(20, y, 152, height, () -> card = stack.copyWithCount(1));
    }

    // ---------- 蓋法頁 ----------

    /** 上方一排層數按鍵，左邊 3D 疊到這一層為止，右邊列出這一層要放的方塊。 */
    private void build(Machine machine) {
        int x = 22;
        for (int i = 0; i <= machine.height; i++) {
            boolean done = i == machine.height;
            Component label = done ? tr("done") : Component.literal(String.valueOf(i + 1));
            int w = done ? font.width(label) + 10 : 16;
            int layer = i;
            button(x, 14, w, 15, i == step);
            g.drawString(font, label, x + (w - font.width(label)) / 2, 18 + (i == step ? 1 : 0), i == step ? ACCENT : INK, false);
            hotspot(x, 14, w, 15, () -> step = layer);
            x += w + 2;
        }
        // 底下兩顆：在世界中顯示投影、看演示動畫
        boolean showing = BuildHelper.planned() == machine;
        Component world = tr(showing ? "hide_world" : "show_world");
        Component demo = tr("watch_demo");
        int ww = font.width(world) + 12;
        int dw = font.width(demo) + 12;
        button(22, 186, ww, 16, showing);
        g.drawString(font, world, 28, 190, over(22, 186, ww, 16) ? ACCENT : INK, false);
        hotspot(22, 186, ww, 16, () -> {
            if (showing) {
                BuildHelper.cancel();
            } else {
                BuildHelper.plan(machine);
                onClose();
            }
        });
        button(26 + ww, 186, dw, 16, false);
        g.drawString(font, demo, 32 + ww, 190, over(26 + ww, 186, dw, 16) ? ACCENT : INK, false);
        hotspot(26 + ww, 186, dw, 16, () -> net.createmod.catnip.gui.ScreenOpener.transitionTo(net.createmod.ponder.foundation.ui.PonderUI.of(new ItemStack(machine.block(Machine.Part.CONTROLLER)))));
        if (step >= machine.height) {
            machine(machine);
            return;
        }
        StructureView.render(g, machine, step, -1, 0, yaw, 70, 112, Math.min(24, 112F / (machine.height + 1.6F)));
        g.drawString(font, tr("this_layer"), 128, 38, ACCENT, false);
        int y = 50;
        for (var entry : machine.count(step).entrySet()) {
            item(machine.icon(entry.getKey()), 128, y);
            g.drawString(font, "×" + entry.getValue(), 148, y + 4, LINE, false);
            y += 20;
        }
    }

    // ---------- 配方卡 ----------

    private static final int CARD_X = 18;
    private static final int CARD_Y = 30;
    private static final int CARD_W = 156;
    private static final int CARD_H = 150;
    private boolean drawingCard;

    private boolean inCard(double x, double y) {
        return x >= CARD_X && x < CARD_X + CARD_W && y >= CARD_Y && y < CARD_Y + CARD_H;
    }

    /** 點了物品跳出的卡片：工作台配方，或是哪台機器做的，或是原版物品。 */
    private void drawCard() {
        drawingCard = true;
        hotspots.clear();
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(CARD_X - 2, CARD_Y - 2, CARD_X + CARD_W + 2, CARD_Y + CARD_H + 2, 0x60000000);
        g.fill(CARD_X, CARD_Y, CARD_X + CARD_W, CARD_Y + CARD_H, LINE);
        g.fill(CARD_X + 1, CARD_Y + 1, CARD_X + CARD_W - 1, CARD_Y + CARD_H - 1, 0xFFDCE1E1);
        g.fill(CARD_X + 1, CARD_Y + 1, CARD_X + CARD_W - 1, CARD_Y + 21, 0xFF3A4448);
        g.renderItem(card, CARD_X + 4, CARD_Y + 3);
        g.drawString(font, card.getHoverName(), CARD_X + 24, CARD_Y + 7, 0xFFF2F5F5, false);
        int y = CARD_Y + 28;
        CraftingRecipe crafting = craftingFor(card.getItem());
        Machine maker = crafting == null ? makerOf(card.getItem()) : null;
        if (crafting != null) {
            g.drawString(font, tr("card.craft"), CARD_X + 6, y, ACCENT, false);
            var ingredients = crafting.getIngredients();
            int width = crafting instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
            for (int i = 0; i < ingredients.size(); i++) {
                Ingredient ingredient = ingredients.get(i);
                slot(ingredient.isEmpty() ? ItemStack.EMPTY : ingredient.getItems()[0], CARD_X + 12 + i % width * 18, y + 14 + i / width * 18);
            }
            for (int i = ingredients.size(); i < 9 && width == 3; i++) {
                slot(ItemStack.EMPTY, CARD_X + 12 + i % 3 * 18, y + 14 + i / 3 * 18);
            }
            rightArrow(CARD_X + 76, y + 40, 26);
            ItemStack result = crafting.getResultItem(minecraft.level.registryAccess());
            frame(CARD_X + 110, y + 28, 24, 24, ACCENT);
            item(result, CARD_X + 114, y + 32);
            note(tr("card.more"), CARD_X + 6, y + 74, CARD_W - 12, LINE);
        } else if (maker != null) {
            g.drawString(font, tr("card.machine", machineName(maker)), CARD_X + 6, y, ACCENT, false);
            MachineRecipe recipe = machineRecipe(maker, card.getItem());
            if (recipe != null) {
                g.pose().pushPose();
                g.pose().translate(CARD_X - 12, y + 18 - 38, 0);
                double oldX = mx;
                double oldY = my;
                mx -= CARD_X - 12;
                my -= y + 18 - 38;
                steps(recipe, 38);
                mx = oldX;
                my = oldY;
                g.pose().popPose();
            }
            Component go = tr("card.goto");
            int bx = CARD_X + 6;
            int by = y + 50;
            int bw = font.width(go) + 12;
            button(bx, by, bw, 16, false);
            g.drawString(font, go, bx + 6, by + 4, over(bx, by, bw, 16) ? ACCENT : INK, false);
            hotspot(bx, by, bw, 16, () -> turn(useSheet(maker)));
        } else {
            note(tr("card.vanilla"), CARD_X + 6, y, CARD_W - 12, LINE);
        }
        g.drawString(font, tr("card.close"), CARD_X + 6, CARD_Y + CARD_H - 12, FAINT, false);
        g.pose().popPose();
        drawingCard = false;
    }

    private CraftingRecipe craftingFor(Item item) {
        CraftingRecipe found = null;
        for (var holder : minecraft.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            CraftingRecipe recipe = holder.value();
            if (!(recipe instanceof ShapedRecipe) && !(recipe instanceof ShapelessRecipe)) {
                continue;
            }
            if (recipe.getResultItem(minecraft.level.registryAccess()).is(item)) {
                // 本模組的配方優先
                if (holder.id().getNamespace().equals(WaferTech.ID)) {
                    return recipe;
                }
                if (found == null) {
                    found = recipe;
                }
            }
        }
        return found;
    }

    private MachineRecipe machineRecipe(Machine machine, Item item) {
        for (var holder : minecraft.level.getRecipeManager().getAllRecipesFor(WaferTech.RECIPE_TYPE.get(machine).get())) {
            if (holder.value().result().is(item)) {
                return holder.value();
            }
        }
        return null;
    }

    private Machine makerOf(Item item) {
        for (Machine machine : Machine.values()) {
            if (machineRecipe(machine, item) != null) {
                return machine;
            }
        }
        return null;
    }

    private static int useSheet(Machine machine) {
        for (int i = 0; i < SHEETS.size(); i++) {
            Sheet s = SHEETS.get(i);
            if (s.kind() == 3 && (s.machine() == machine || machine == Machine.EVAPORATION_POND && s.machine() == Machine.ELECTROLYZER)) {
                return i;
            }
        }
        return 0;
    }
    private void steps(MachineRecipe recipe, int y) {
        // 沒有原料的配方（蒸發池）用水桶代表結構裡的水
        slot(recipe.material().map(m -> m.getItems()[0]).orElse(new ItemStack(Items.WATER_BUCKET)), 30, y);
        recipe.reductant().ifPresent(r -> slot(r.getItems()[0], 62, y));
        rightArrow(86, y + 8, 36);
        slot(recipe.result(), 132, y);
    }
}