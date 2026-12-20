package wafertech.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.lwjgl.glfw.GLFW;
import wafertech.WaferTech;
import wafertech.machine.Machine;
import wafertech.machine.MachineRecipe;

/**
 * 演示：一步一步動畫示範一台機器怎麼蓋、蓋好長怎樣、怎麼用。
 * 滑鼠指著控制器物品按住 Shift 就會打開；手冊的蓋法頁也有按鈕。
 */
public class DemoScreen extends Screen {
    private static final int INK = 0xFF23292D;
    private static final int ACCENT = 0xFFE07A20;

    private final Machine machine;
    private final Screen parent;
    /** 每一步：前幾步是各層，接著是完工、運轉。 */
    private final int steps;
    private int step;
    private int ticks;
    private boolean paused;
    private float yaw = -32;
    private final List<int[]> buttons = new ArrayList<>();

    public DemoScreen(Machine machine, Screen parent) {
        super(Component.translatable("demo.wafertech.title", Component.translatable("container.wafertech." + machine.id)));
        this.machine = machine;
        this.parent = parent;
        steps = machine.height + 2;
    }

    public static void open(Machine machine) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new DemoScreen(machine, mc.screen));
    }

    private int duration(int s) {
        if (s < machine.height) {
            return 16 + StructureView.order(machine, s).size() * 6;
        }
        return s == machine.height ? 50 : 160;
    }

    @Override
    public void tick() {
        if (paused) {
            return;
        }
        ticks++;
        if (ticks >= duration(step) && step < steps - 1) {
            go(step + 1);
        }
    }

    /** 截圖用：直接跳到某一步的某個時間點。 */
    public void jump(int target, int at) {
        go(target);
        ticks = at;
        paused = true;
    }

    private void go(int target) {
        step = Math.max(0, Math.min(steps - 1, target));
        ticks = 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        buttons.clear();
        int w = Math.min(440, width - 20);
        int h = Math.min(260, height - 20);
        int left = (width - w) / 2;
        int top = (height - h) / 2;
        // 外框：跟手冊同一套操作面板配色
        g.fill(left - 2, top - 2, left + w + 2, top + h + 2, 0xFF2E3235);
        g.fill(left, top, left + w, top + h, 0xFFC9CED0);
        g.fill(left, top, left + w, top + 18, 0xFF3A4448);
        g.drawString(font, title, left + 8, top + 5, 0xFFF2F5F5, false);
        Component where = Component.translatable("demo.wafertech.step", step + 1, steps);
        g.drawString(font, where, left + w - 8 - font.width(where), top + 5, 0xFF9FD8F0, false);

        // 場景
        int sceneW = w * 3 / 5;
        int sceneH = h - 18 - 30;
        g.fill(left + 6, top + 22, left + sceneW, top + 18 + sceneH, 0xFFDCE1E1);
        float t = ticks + (paused ? 0 : partialTick);
        float cx = left + 6 + (sceneW - 6) / 2F;
        float cy = top + 22 + sceneH * 0.58F;
        float zoom = Math.min(sceneH / (machine.height + 2.2F), (sceneW - 6) / 5.2F);
        g.enableScissor(left + 6, top + 22, left + sceneW, top + 18 + sceneH);
        if (step < machine.height) {
            int count = StructureView.order(machine, step).size();
            float placed = Math.max(0, (t - 6) / 6F);
            int shown = Math.min(count, (int) placed + 1);
            float fall = shown >= count && placed >= count ? 0 : Math.max(0, 1.4F * (1 - (placed - (int) placed) * 1.6F));
            if (placed >= count) {
                fall = 0;
            }
            StructureView.render(g, machine, step, t < 6 ? 0 : shown, fall, yaw, cx, cy, zoom);
        } else {
            boolean run = step == machine.height + 1;
            StructureView.formed(g, machine, run ? t : 0, run, yaw, cx, cy + zoom * 0.4F, zoom);
        }
        g.disableScissor();

        // 說明
        int textX = left + sceneW + 8;
        int textW = w - sceneW - 14;
        int y = top + 26;
        for (FormattedCharSequence line : font.split(caption(), textW)) {
            g.drawString(font, line, textX, y, INK, false);
            y += 10;
        }
        if (step == machine.height + 1) {
            recipeRow(g, textX, y + 8, mouseX, mouseY);
        }

        // 控制列
        int by = top + h - 24;
        int bx = left + 8;
        bx = button(g, bx, by, "◀", mouseX, mouseY, 0);
        bx = button(g, bx, by, paused ? "▶" : "Ⅱ", mouseX, mouseY, 1);
        bx = button(g, bx, by, "▶▶", mouseX, mouseY, 2);
        bx = button(g, bx, by, "↺", mouseX, mouseY, 3);
        // 每一步一個點，可以直接點過去
        bx += 8;
        for (int i = 0; i < steps; i++) {
            boolean on = i == step;
            int size = on ? 8 : 6;
            int dy = by + 9 - size / 2;
            g.fill(bx, dy, bx + size, dy + size, i < step ? 0xFF8BC48F : on ? ACCENT : 0xFF8D969C);
            buttons.add(new int[]{bx - 2, by + 2, size + 4, 16, 10 + i});
            bx += size + 6;
        }
        Component hint = Component.translatable("demo.wafertech.drag");
        g.drawString(font, hint, left + w - 8 - font.width(hint), by + 6, 0xFF717C80, false);
        // 這一步的進度
        float progress = Math.min(1, ticks / (float) duration(step));
        g.fill(left + 6, top + h - 28, left + w - 6, top + h - 27, 0xFF8D969C);
        g.fill(left + 6, top + h - 28, left + 6 + (int) ((w - 12) * progress), top + h - 27, ACCENT);
    }

    private Component caption() {
        if (step < machine.height) {
            return Component.literal(GuideScreen.layerText(machine, step));
        }
        if (step == machine.height) {
            return Component.translatable("demo.wafertech.formed");
        }
        return Component.translatable("demo.wafertech.run");
    }

    /** 運轉那一步：原料 → 成品。 */
    private void recipeRow(GuiGraphics g, int x, int y, int mouseX, int mouseY) {
        var recipes = minecraft.level.getRecipeManager().getAllRecipesFor(WaferTech.RECIPE_TYPE.get(machine).get());
        if (recipes.isEmpty()) {
            return;
        }
        MachineRecipe recipe = recipes.get(recipes.size() - 1).value();
        ItemStack material = recipe.material().map(m -> m.getItems()[0]).orElse(new ItemStack(Items.WATER_BUCKET));
        int dx = x;
        dx = slot(g, material, dx, y, mouseX, mouseY);
        if (recipe.reductant().isPresent()) {
            g.drawString(font, "+", dx + 2, y + 5, INK, false);
            dx = slot(g, recipe.reductant().get().getItems()[0], dx + 10, y, mouseX, mouseY);
        }
        g.drawString(font, "→", dx + 4, y + 5, ACCENT, false);
        slot(g, recipe.result(), dx + 16, y, mouseX, mouseY);
        Component time = Component.translatable("guide.wafertech.seconds", recipe.time() / 20);
        g.drawString(font, time, x, y + 22, 0xFF717C80, false);
    }

    private int slot(GuiGraphics g, ItemStack stack, int x, int y, int mouseX, int mouseY) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF717C80);
        g.fill(x, y, x + 16, y + 16, 0xFF8A9396);
        g.renderItem(stack, x, y);
        g.renderItemDecorations(font, stack, x, y);
        if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
            g.renderTooltip(font, stack, mouseX, mouseY);
        }
        return x + 20;
    }

    private int button(GuiGraphics g, int x, int y, String label, int mouseX, int mouseY, int id) {
        int w = Math.max(18, font.width(label) + 8);
        boolean over = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 18;
        g.fill(x, y, x + w, y + 18, 0xFF2E3235);
        g.fill(x + 1, y + 1, x + w - 1, y + 17, over ? 0xFFE3E5E3 : 0xFFC4C8C7);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + 5, over ? ACCENT : INK, false);
        buttons.add(new int[]{x, y, w, 18, id});
        return x + w + 3;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int[] b : buttons) {
            if (mouseX >= b[0] && mouseX < b[0] + b[2] && mouseY >= b[1] && mouseY < b[1] + b[3]) {
                switch (b[4]) {
                    case 0 -> go(step - 1);
                    case 1 -> paused = !paused;
                    case 2 -> go(step + 1);
                    case 3 -> {
                        go(0);
                        paused = false;
                    }
                    default -> go(b[4] - 10);
                }
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0) {
            yaw += (float) dragX * 1.5F;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_SPACE -> paused = !paused;
            case GLFW.GLFW_KEY_RIGHT -> go(step + 1);
            case GLFW.GLFW_KEY_LEFT -> go(step - 1);
            default -> {
                return super.keyPressed(key, scan, modifiers);
            }
        }
        return true;
    }

    // ---------- 物品說明：按住 Shift 打開演示 ----------

    // 已改用 Ponder（按住 W），不再註冊 Shift 提示
    static final class Hold {
        private static final long HOLD_MS = 800;
        private static Machine holding;
        private static long since;
        private static long lastSeen;
        private static Machine pending;

        private static Machine machineOf(Item item) {
            for (Machine machine : Machine.values()) {
                if (WaferTech.CONTROLLERS.get(machine).get().asItem() == item) {
                    return machine;
                }
            }
            return null;
        }

        @SubscribeEvent
        static void tooltip(ItemTooltipEvent event) {
            Machine machine = machineOf(event.getItemStack().getItem());
            if (machine == null || event.getEntity() == null) {
                return;
            }
            long now = System.currentTimeMillis();
            if (!Screen.hasShiftDown()) {
                holding = null;
                event.getToolTip().add(Component.translatable("demo.wafertech.hold").withStyle(s -> s.withColor(0xA0A0A0)));
                return;
            }
            if (holding != machine || now - lastSeen > 200) {
                holding = machine;
                since = now;
            }
            lastSeen = now;
            float progress = Math.min(1, (now - since) / (float) HOLD_MS);
            int filled = Math.round(progress * 10);
            event.getToolTip().add(Component.translatable("demo.wafertech.holding").withStyle(s -> s.withColor(0xFFE070))
                    .append(Component.literal(" " + "■".repeat(filled) + "□".repeat(10 - filled)).withStyle(s -> s.withColor(0xE07A20))));
            if (progress >= 1) {
                pending = machine;
                holding = null;
            }
        }

        @SubscribeEvent
        static void tick(ClientTickEvent.Post event) {
            if (pending != null) {
                Machine machine = pending;
                pending = null;
                open(machine);
            }
        }
    }
}
