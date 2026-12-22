package com.illia.bellwardens.casting;

import com.illia.bellwardens.item.VoicedItem;
import com.illia.bellwardens.registry.ModBlocks;
import com.illia.bellwardens.registry.ModComponents;
import com.illia.bellwardens.registry.ModSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.Vec3;

/** Лиття на сервері. Метал підіймається у формі, і спинити його треба біля позначки: від цього залежить голос речі. */
public final class Casting {
    /** Де у формі стоїть позначка, як частка висоти. */
    public static final float MARK = 0.78f;
    /** На скільки можна схибити, щоб голос вийшов чистим або рівним. */
    public static final float CLEAR = 0.05f;
    public static final float EVEN = 0.14f;
    private static final int MAX_LAG = 8;
    private static final double REACH = 64;

    private record Pour(ResourceLocation recipe, BlockPos table, long start) {}

    /** Хто саме ллє. Після виходу гравця запис зникає сам. */
    private static final Map<ServerPlayer, Pour> POURS = new WeakHashMap<>();

    private Casting() {}

    /** Починає лиття. Речі без голосу готові одразу. */
    public static void begin(ServerPlayer player, BlockPos table, ResourceLocation id) {
        CastingRecipe recipe = find(player, id);
        POURS.remove(player);
        if (recipe == null || !isNear(player, table) || !recipe.canCast(player)) {
            return;
        }
        if (!recipe.hasVoice()) {
            finish(player, table, recipe, 0);
            return;
        }
        POURS.put(player, new Pour(id, table, player.level().getGameTime()));
        player.level().playSound(null, table, ModSounds.CASTING_POUR.get(), SoundSource.BLOCKS, 0.8f, 1);
    }

    /** Гравець спинив метал. Клієнт каже, скільки налито, а сервер звіряє це зі своїм часом. */
    public static void stop(ServerPlayer player, float level) {
        Pour pour = POURS.remove(player);
        CastingRecipe recipe = pour == null ? null : find(player, pour.recipe);
        if (recipe == null || !isNear(player, pour.table) || !recipe.canCast(player)) {
            return;
        }
        float seen = (float) (player.level().getGameTime() - pour.start) / recipe.fill();
        float slack = (float) (MAX_LAG + player.connection.latency() / 50) / recipe.fill();
        finish(player, pour.table, recipe, voice(Mth.clamp(level, seen - slack, seen + slack)));
    }

    public static int voice(float level) {
        float miss = Math.abs(level - MARK);
        return miss <= CLEAR ? 2 : miss <= EVEN ? 1 : 0;
    }

    private static void finish(ServerPlayer player, BlockPos table, CastingRecipe recipe, int voice) {
        recipe.consume(player);
        ItemStack result = recipe.result().copy();
        if (recipe.hasVoice()) {
            result.set(ModComponents.VOICE, voice);
            player.displayClientMessage(Component.translatable("message.bellwardens.cast", result.getHoverName(), VoicedItem.voiceName(voice)), true);
        }
        player.getInventory().placeItemBackInInventory(result);
        player.serverLevel().sendParticles(ParticleTypes.LAVA, table.getX() + 0.5, table.getY() + 1, table.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0);
        player.level().playSound(null, table, recipe.hasVoice() && voice == 0 ? ModSounds.CASTING_DULL.get() : ModSounds.CASTING_RING.get(),
                SoundSource.BLOCKS, 1, voice == 2 ? 1.2f : 1);
    }

    private static CastingRecipe find(ServerPlayer player, ResourceLocation id) {
        return player.level().getRecipeManager().byKey(id).map(RecipeHolder::value)
                .filter(CastingRecipe.class::isInstance).map(CastingRecipe.class::cast).orElse(null);
    }

    private static boolean isNear(ServerPlayer player, BlockPos table) {
        return player.isAlive() && !player.isSpectator() && player.distanceToSqr(Vec3.atCenterOf(table)) < REACH
                && player.level().getBlockState(table).is(ModBlocks.CASTING_TABLE);
    }
}
