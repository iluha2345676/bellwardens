package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.casting.CastingRecipe;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Реєстр виду рецептів для ливарного столу. */
public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Bellwardens.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Bellwardens.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<CastingRecipe>> CASTING =
            TYPES.register("casting", () -> RecipeType.simple(Bellwardens.id("casting")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CastingRecipe>> CASTING_SERIALIZER =
            SERIALIZERS.register("casting", () -> new RecipeSerializer<>() {
                @Override
                public MapCodec<CastingRecipe> codec() {
                    return CastingRecipe.CODEC;
                }

                @Override
                public StreamCodec<RegistryFriendlyByteBuf, CastingRecipe> streamCodec() {
                    return CastingRecipe.STREAM_CODEC;
                }
            });

    private ModRecipes() {}
}
