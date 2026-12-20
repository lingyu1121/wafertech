package wafertech.client;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import wafertech.WaferTech;
import wafertech.machine.Machine;
import wafertech.machine.MachineBlock;
import wafertech.machine.PartBlock;

/**
 * 用 Ponder（Create 的演示系統）介紹每台機器：拿著機器的控制器，在物品欄裡指著它按住 W。
 * 每個場景：一層一層蓋起來 → 自動組合 → 接口 → 開始運轉。
 * 場景的文字在語言檔 wafertech.ponder.&lt;機器 id&gt;.*。
 */
public class WaferPonder implements PonderPlugin {
    /** 控制器在結構檔裡的位置（見 dev/PonderStructures）。 */
    private static final BlockPos CONTROLLER = new BlockPos(2, 2, 1);

    @Override
    public String getModId() {
        return WaferTech.ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        for (Machine machine : Machine.values()) {
            ResourceLocation item = BuiltInRegistries.BLOCK.getKey(machine.block(Machine.Part.CONTROLLER));
            helper.forComponents(item).addStoryBoard(machine.id, (scene, util) -> scene(machine, scene, util));
        }
    }

    private static boolean usesGas(Machine machine) {
        return machine == Machine.CHLORINATION_TOWER || machine == Machine.REDUCTION_FURNACE || machine == Machine.CLEANER;
    }

    private static void scene(Machine machine, SceneBuilder scene, SceneBuildingUtil util) {
        // 文字的英文預設值；中文在 zh_tw 語言檔
        scene.title(machine.id, "Building the machine");
        scene.configureBasePlate(0, 0, 5);
        Selection all = util.select().everywhere();
        // 結構檔裡的機器可能已經組好，先拆回零件的樣子
        scene.world().modifyBlocks(all, state -> state.hasProperty(PartBlock.FORMED) ? state.setValue(PartBlock.FORMED, false) : state, false);
        scene.world().modifyBlocks(all, state -> state.hasProperty(MachineBlock.LIT) ? state.setValue(MachineBlock.LIT, false) : state, false);
        scene.showBasePlate();
        scene.idle(10);

        Vec3 base = util.vector().topOf(2, 0, 2);
        scene.overlay().showText(70).text("This machine is built layer by layer, starting from the bottom")
                .pointAt(base).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        for (int layer = 0; layer < machine.height; layer++) {
            scene.world().showSection(util.select().fromTo(1, layer + 1, 1, 3, layer + 1, 3), Direction.DOWN);
            scene.idle(layer == 0 ? 50 : 18);
        }
        scene.idle(10);

        Vec3 controller = util.vector().blockSurface(CONTROLLER, Direction.NORTH);
        scene.overlay().showOutline(PonderPalette.GREEN, "controller", util.select().position(CONTROLLER), 70);
        scene.overlay().showText(70).text("The controller sits on the front. Whichever way it faces is the front of the machine")
                .pointAt(controller).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        scene.world().modifyBlocks(all, state -> state.hasProperty(PartBlock.FORMED) ? state.setValue(PartBlock.FORMED, true) : state, false);
        scene.overlay().showText(60).text("Once every part is in place, the machine assembles itself")
                .pointAt(util.vector().centerOf(2, 2, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(70);

        scene.overlay().showText(70).text("Green ports take items in, orange ports send products out. Hook them up with conveyors")
                .pointAt(util.vector().blockSurface(new BlockPos(3, 1, 2), Direction.EAST)).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        if (usesGas(machine)) {
            BlockPos gasPort = machine == Machine.REDUCTION_FURNACE ? new BlockPos(2, 3, 3) : new BlockPos(2, 1, 3);
            scene.overlay().showText(70).text("This machine also needs gas: run a gas pipe into the input port on the back")
                    .pointAt(util.vector().blockSurface(gasPort, Direction.SOUTH)).placeNearTarget().attachKeyFrame();
            scene.idle(80);
        }

        scene.world().modifyBlock(CONTROLLER, state -> state.setValue(MachineBlock.LIT, true), false);
        scene.overlay().showText(80).text("Right-click the machine to open its screen. Put the materials in and it starts running")
                .pointAt(controller).placeNearTarget().attachKeyFrame();
        scene.idle(120);
        scene.markAsFinished();
    }

    @EventBusSubscriber(modid = WaferTech.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static class Registration {
        @SubscribeEvent
        static void setup(FMLClientSetupEvent event) {
            PonderIndex.addPlugin(new WaferPonder());
        }
    }
}
