package com.illia.bellwardens.casting;

import com.illia.bellwardens.item.VoicedItem;
import com.illia.bellwardens.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Рецепт лиття: data/&lt;мод&gt;/recipe/casting/*.json. Речі беруться прямо з інвентарю, тому сітки в рецепта немає. */
public record CastingRecipe(List<SizedIngredient> ingredients, ItemStack result, int fill) implements Recipe<RecipeInput> {
    public static final MapCodec<CastingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            SizedIngredient.FLAT_CODEC.listOf(1, 4).fieldOf("ingredients").forGetter(CastingRecipe::ingredients),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CastingRecipe::result),
            Codec.intRange(20, 100).optionalFieldOf("fill", 44).forGetter(CastingRecipe::fill)
    ).apply(i, CastingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CastingRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), CastingRecipe::ingredients,
            ItemStack.STREAM_CODEC, CastingRecipe::result,
            ByteBufCodecs.VAR_INT, CastingRecipe::fill,
            CastingRecipe::new);

    /** Чи має виливок голос: зброя й броня мають, а решта речей ллється без гри на влучність. */
    public boolean hasVoice() {
        return result.getItem() instanceof VoicedItem;
    }

    /** Скільки потрібних речей є в гравця. */
    public int count(Player player, SizedIngredient needed) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (needed.ingredient().test(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    public boolean canCast(Player player) {
        return player.hasInfiniteMaterials() || ingredients.stream().allMatch(needed -> count(player, needed) >= needed.count());
    }

    /** Забирає речі з інвентарю. */
    void consume(ServerPlayer player) {
        if (player.hasInfiniteMaterials()) {
            return;
        }
        for (SizedIngredient needed : ingredients) {
            player.getInventory().clearOrCountMatchingItems(needed.ingredient(), needed.count(), player.inventoryMenu.getCraftSlots());
        }
        player.containerMenu.broadcastChanges();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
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

    /** Книга рецептів Minecraft лиття не показує: для цього є екран столу. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<CastingRecipe> getSerializer() {
        return ModRecipes.CASTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<CastingRecipe> getType() {
        return ModRecipes.CASTING.get();
    }
}
