package com.illia.bellwardens.entity.unheard;

import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.item.Trinkets;
import com.illia.bellwardens.registry.ModItems;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Чуття дзвонаря: як чітко гравець бачить Нечутого. Тихі істоти губляться вже за кілька кроків, важкі видно здалеку. */
public final class Sense {
    /** Хто ще не має ладу, той бачить Нечутого лише впритул. */
    private static final double DEAF = 3;
    /** На цій частці відстані обрис тане. */
    private static final double EDGE = 1.35;

    private Sense() {}

    /** З якої відстані гравець бачить істоту чітко. Присівши й вслухавшись, він чує вдвічі далі. */
    public static double range(Player player, UnheardRank rank) {
        WardenData data = WardenData.get(player);
        if (data.attunement() == null) {
            return DEAF;
        }
        return rank.sight() * (1 + 0.01 * data.level()) * (player.isShiftKeyDown() ? 2 : 1) * (Trinkets.has(player, ModItems.CROW_FEATHER) ? 1.5 : 1);
    }

    /** Від 0 (лише мерехтіння) до 1 (видно повністю). */
    public static float clarity(Player player, Unheard unheard) {
        if (player.isCreative() || player.isSpectator() || !ServerConfig.UNHEARD_HIDDEN.get() || unheard.isCalm() || unheard.isLeaving()) {
            return 1;
        }
        double range = range(player, unheard.kind().rank());
        double distance = player.distanceTo(unheard);
        return (float) Mth.clamp((EDGE - distance / range) / (EDGE - 1), 0, 1);
    }
}
