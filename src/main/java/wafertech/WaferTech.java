package wafertech;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.component.DataComponentType;
import wafertech.machine.GasPipeBlock;
import wafertech.machine.GasPipeBlockEntity;
import wafertech.machine.GasTankBlock;
import wafertech.machine.GasTankBlockEntity;
import wafertech.machine.MachineBlock;
import wafertech.machine.MachineBlockEntity;
import wafertech.machine.MachineMenu;
import wafertech.machine.MachineRecipe;
import wafertech.machine.Machine;
import wafertech.machine.PartBlock;
import wafertech.guide.GuideBookItem;
import wafertech.logistics.ConveyorBlock;
import wafertech.logistics.ConveyorBlockEntity;

@Mod(WaferTech.ID)
public class WaferTech {
    public static final String ID = "wafertech";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GasTankBlockEntity.Contents>> TANK_CONTENTS =
            COMPONENTS.register("tank_contents", () -> DataComponentType.<GasTankBlockEntity.Contents>builder()
                    .persistent(GasTankBlockEntity.Contents.CODEC).networkSynchronized(GasTankBlockEntity.Contents.STREAM_CODEC).build());

    public static final DeferredItem<Item> RAW_SILICON = ITEMS.registerSimpleItem("raw_silicon");
    public static final DeferredItem<Item> POLYSILICON = ITEMS.registerSimpleItem("polysilicon");
    public static final DeferredItem<Item> SILICON_INGOT = ITEMS.registerSimpleItem("silicon_ingot");
    public static final DeferredItem<Item> BLANK_WAFER = ITEMS.registerSimpleItem("blank_wafer");
    public static final DeferredItem<Item> SALT = ITEMS.registerSimpleItem("salt");
    public static final DeferredItem<Item> EMPTY_CANISTER = ITEMS.registerSimpleItem("empty_canister");
    public static final DeferredItem<Item> HYDROGEN_CANISTER = ITEMS.registerSimpleItem("hydrogen_canister");
    public static final DeferredItem<Item> HYDROGEN_CHLORIDE = ITEMS.registerSimpleItem("hydrogen_chloride");
    public static final DeferredItem<Item> TRICHLOROSILANE = ITEMS.registerSimpleItem("trichlorosilane");
    public static final DeferredItem<Item> SEED_CRYSTAL = ITEMS.registerSimpleItem("seed_crystal");
    public static final DeferredItem<Item> CUTTING_FLUID = ITEMS.registerSimpleItem("cutting_fluid");
    public static final DeferredItem<Item> SLICED_WAFER = ITEMS.registerSimpleItem("sliced_wafer");
    public static final DeferredItem<Item> POLISHING_SLURRY = ITEMS.registerSimpleItem("polishing_slurry");
    public static final DeferredItem<Item> POLISHED_WAFER = ITEMS.registerSimpleItem("polished_wafer");

    public static final DeferredItem<GuideBookItem> GUIDE_BOOK = ITEMS.registerItem("guide_book", GuideBookItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredBlock<PartBlock> MACHINE_CASING = part("machine_casing", machine());
    public static final DeferredBlock<PartBlock> CRUCIBLE = part("crucible", machine());
    public static final DeferredBlock<PartBlock> ELECTRODE = part("electrode", machine());
    public static final DeferredBlock<PartBlock> REINFORCED_GLASS = part("reinforced_glass", machine().noOcclusion().sound(SoundType.GLASS));
    public static final DeferredBlock<PartBlock> BELL_PANEL = part("bell_panel", machine());
    public static final DeferredBlock<PartBlock> HEATER = part("heater", machine());
    public static final DeferredBlock<PartBlock> PULLER_HEAD = part("crystal_puller_head", machine());
    public static final DeferredBlock<PartBlock> WIRE_ROLLER = part("wire_roller", machine());
    public static final DeferredBlock<PartBlock> DIAMOND_WIRE = part("diamond_wire", machine());
    public static final DeferredBlock<PartBlock> DISTILLATION_TRAY = part("distillation_tray", machine());
    public static final DeferredBlock<PartBlock> POLISHING_PAD = part("polishing_pad", machine());
    public static final DeferredBlock<PartBlock> CLEANING_TANK = part("cleaning_tank", machine());
    public static final DeferredBlock<PartBlock> INPUT_PORT = part("input_port", machine());
    public static final DeferredBlock<PartBlock> OUTPUT_PORT = part("output_port", machine());
    public static final DeferredBlock<ConveyorBlock> CONVEYOR = BLOCKS.registerBlock("conveyor", ConveyorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredItem<BlockItem> CONVEYOR_ITEM = ITEMS.registerSimpleBlockItem(CONVEYOR);
    public static final DeferredBlock<GasTankBlock> GAS_TANK = BLOCKS.registerBlock("gas_tank", GasTankBlock::new, machine().noOcclusion());
    public static final DeferredItem<BlockItem> GAS_TANK_ITEM = ITEMS.registerSimpleBlockItem(GAS_TANK);
    public static final DeferredBlock<GasPipeBlock> GAS_PIPE = BLOCKS.registerBlock("gas_pipe", GasPipeBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 6.0F).sound(SoundType.COPPER).noOcclusion());
    public static final DeferredItem<BlockItem> GAS_PIPE_ITEM = ITEMS.registerSimpleBlockItem(GAS_PIPE);
    public static final Map<Machine, DeferredBlock<MachineBlock>> CONTROLLERS = new EnumMap<>(Machine.class);
    public static final Map<Machine, DeferredHolder<RecipeType<?>, RecipeType<MachineRecipe>>> RECIPE_TYPE = new EnumMap<>(Machine.class);
    public static final Map<Machine, DeferredHolder<RecipeSerializer<?>, MachineRecipe.Serializer>> RECIPE_SERIALIZER = new EnumMap<>(Machine.class);

    static {
        for (Machine machine : Machine.values()) {
            // 只有真正燒得發紅的爐子才亮，其他機器運轉時只有工作燈的微光
            int glow = machine == Machine.ARC_FURNACE || machine == Machine.REDUCTION_FURNACE || machine == Machine.CRYSTAL_FURNACE ? 13 : 6;
            DeferredBlock<MachineBlock> block = BLOCKS.registerBlock(machine.id, p -> new MachineBlock(p, machine),
                    machine().lightLevel(state -> state.getValue(MachineBlock.LIT) ? glow : 0));
            ITEMS.registerSimpleBlockItem(block);
            CONTROLLERS.put(machine, block);
            RECIPE_TYPE.put(machine, RECIPE_TYPES.register(machine.recipeId, id -> RecipeType.simple(id)));
            RECIPE_SERIALIZER.put(machine, RECIPE_SERIALIZERS.register(machine.recipeId, () -> new MachineRecipe.Serializer(machine)));
        }
    }

    public static final DeferredBlock<MachineBlock> EVAPORATION_POND = CONTROLLERS.get(Machine.EVAPORATION_POND);
    public static final DeferredBlock<MachineBlock> ELECTROLYZER = CONTROLLERS.get(Machine.ELECTROLYZER);
    public static final DeferredBlock<MachineBlock> ARC_FURNACE = CONTROLLERS.get(Machine.ARC_FURNACE);
    public static final DeferredBlock<MachineBlock> CHLORINATION_TOWER = CONTROLLERS.get(Machine.CHLORINATION_TOWER);
    public static final DeferredBlock<MachineBlock> REDUCTION_FURNACE = CONTROLLERS.get(Machine.REDUCTION_FURNACE);
    public static final DeferredBlock<MachineBlock> CRYSTAL_FURNACE = CONTROLLERS.get(Machine.CRYSTAL_FURNACE);
    public static final DeferredBlock<MachineBlock> WIRE_SAW = CONTROLLERS.get(Machine.WIRE_SAW);
    public static final DeferredBlock<MachineBlock> POLISHER = CONTROLLERS.get(Machine.POLISHER);
    public static final DeferredBlock<MachineBlock> CLEANER = CONTROLLERS.get(Machine.CLEANER);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineBlockEntity>> MACHINE_ENTITY =
            BLOCK_ENTITIES.register("machine", () -> BlockEntityType.Builder.of(MachineBlockEntity::new,
                    CONTROLLERS.values().stream().map(DeferredBlock::get).toArray(MachineBlock[]::new)).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConveyorBlockEntity>> CONVEYOR_ENTITY =
            BLOCK_ENTITIES.register("conveyor", () -> BlockEntityType.Builder.of(ConveyorBlockEntity::new, CONVEYOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GasTankBlockEntity>> GAS_TANK_ENTITY =
            BLOCK_ENTITIES.register("gas_tank", () -> BlockEntityType.Builder.of(GasTankBlockEntity::new, GAS_TANK.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GasPipeBlockEntity>> GAS_PIPE_ENTITY =
            BLOCK_ENTITIES.register("gas_pipe", () -> BlockEntityType.Builder.of(GasPipeBlockEntity::new, GAS_PIPE.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> MACHINE_MENU =
            MENUS.register("machine", () -> IMenuTypeExtension.create(MachineMenu::new));
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.wafertech"))
            .icon(() -> BLANK_WAFER.get().getDefaultInstance())
            .displayItems((params, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    public WaferTech(IEventBus bus) {
        // 0.1.0 的存檔用的是舊名稱
        BLOCK_ENTITIES.addAlias(ResourceLocation.fromNamespaceAndPath(ID, "arc_furnace"), ResourceLocation.fromNamespaceAndPath(ID, "machine"));
        ITEMS.register(bus);
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        RECIPE_TYPES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
        TABS.register(bus);
        COMPONENTS.register(bus);
        bus.addListener(WaferTech::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(GuideBookItem::giveOnFirstJoin);
    }

    private static DeferredBlock<PartBlock> part(String name, BlockBehaviour.Properties properties) {
        DeferredBlock<PartBlock> block = BLOCKS.registerBlock(name, PartBlock::new, properties);
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, entity, side) -> {
            MachineBlockEntity machine = state.getValue(PartBlock.FORMED) ? Machine.findFormed(level, pos) : null;
            return machine == null ? null : state.is(INPUT_PORT) ? machine.input : machine.output;
        }, INPUT_PORT.get(), OUTPUT_PORT.get());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CONVEYOR_ENTITY.get(), (belt, side) -> belt.handler(side));
        // Mekanism 沒裝就不碰它的任何類別
        if (net.neoforged.fml.ModList.get().isLoaded("mekanism")) {
            wafertech.compat.MekanismGas.register(event);
        }
    }
}
