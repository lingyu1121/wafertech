package wafertech.machine;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import wafertech.WaferTech;

/**
 * 有鋼瓶的氣體。名字跟 Mekanism 一樣，裝了 Mekanism 時就是同一種氣體。
 * 儲罐也能存其他 Mekanism 氣體，只是那些沒有鋼瓶可以倒。
 */
public enum Gas {
    HYDROGEN("hydrogen", 0xFFCFE4F4),
    HYDROGEN_CHLORIDE("hydrogen_chloride", 0xFFC8D84A);

    public final ResourceLocation id;
    public final int color;

    Gas(String name, int color) {
        id = ResourceLocation.fromNamespaceAndPath("mekanism", name);
        this.color = color;
    }

    public Item canister() {
        return this == HYDROGEN ? WaferTech.HYDROGEN_CANISTER.get() : WaferTech.HYDROGEN_CHLORIDE.get();
    }

    public static Gas of(Item canister) {
        for (Gas gas : values()) {
            if (gas.canister() == canister) {
                return gas;
            }
        }
        return null;
    }

    public static Gas of(ResourceLocation id) {
        for (Gas gas : values()) {
            if (gas.id.equals(id)) {
                return gas;
            }
        }
        return null;
    }

    /** 其他模組氣體的顏色；有裝 Mekanism 時才會設定。 */
    public static java.util.function.ToIntFunction<ResourceLocation> otherColor;

    public static int color(ResourceLocation id) {
        Gas gas = of(id);
        if (gas != null) {
            return gas.color;
        }
        return otherColor != null ? 0xFF000000 | otherColor.applyAsInt(id) : 0xFF9AA4AA;
    }

    /** 顯示用的名字；其他模組的氣體用它自己的翻譯。 */
    public static Component name(ResourceLocation id) {
        Gas gas = of(id);
        return gas != null ? Component.translatable("gas.wafertech." + gas.id.getPath())
                : Component.translatableWithFallback("chemical." + id.getNamespace() + "." + id.getPath(), id.toString());
    }
}
