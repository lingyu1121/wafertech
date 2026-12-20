package wafertech.machine;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import wafertech.WaferTech;

/** 機器配方：主原料和還原劑都可以省略（蒸發池只靠結構裡的水）。 */
public record MachineRecipe(Machine machine, Optional<SizedIngredient> material, Optional<SizedIngredient> reductant, ItemStack result, int time) implements Recipe<MachineRecipe.Input> {

    public record Input(ItemStack material, ItemStack reductant) implements RecipeInput {
        @Override
        public ItemStack getItem(int slot) {
            return slot == 0 ? material : reductant;
        }

        @Override
        public int size() {
            return 2;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return material.map(m -> m.test(input.material())).orElse(true) && reductant.map(r -> r.test(input.reductant())).orElse(true);
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    /** 不顯示在原版配方書。 */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return WaferTech.RECIPE_SERIALIZER.get(machine).get();
    }

    @Override
    public RecipeType<?> getType() {
        return WaferTech.RECIPE_TYPE.get(machine).get();
    }

    public static class Serializer implements RecipeSerializer<MachineRecipe> {
        private final MapCodec<MachineRecipe> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec;

        public Serializer(Machine machine) {
            codec = RecordCodecBuilder.mapCodec(i -> i.group(
                    SizedIngredient.FLAT_CODEC.optionalFieldOf("material").forGetter(MachineRecipe::material),
                    SizedIngredient.FLAT_CODEC.optionalFieldOf("reductant").forGetter(MachineRecipe::reductant),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MachineRecipe::result),
                    ExtraCodecs.POSITIVE_INT.optionalFieldOf("time", 200).forGetter(MachineRecipe::time)
            ).apply(i, (material, reductant, result, time) -> new MachineRecipe(machine, material, reductant, result, time)));
            streamCodec = StreamCodec.composite(
                    ByteBufCodecs.optional(SizedIngredient.STREAM_CODEC), MachineRecipe::material,
                    ByteBufCodecs.optional(SizedIngredient.STREAM_CODEC), MachineRecipe::reductant,
                    ItemStack.STREAM_CODEC, MachineRecipe::result,
                    ByteBufCodecs.VAR_INT, MachineRecipe::time,
                    (material, reductant, result, time) -> new MachineRecipe(machine, material, reductant, result, time));
        }

        @Override
        public MapCodec<MachineRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec() {
            return streamCodec;
        }
    }
}