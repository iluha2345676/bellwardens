package com.illia.bellwardens.gametest;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.data.Rank;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.network.AuraPayload;
import com.illia.bellwardens.technique.Attunement;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Перевіряє дані, з яких клієнт малює аури. */
@GameTestHolder(Bellwardens.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VisualTests {
    private VisualTests() {}

    /** Аура знає рівень і лад та переживає дорогу мережею. */
    @GameTest(template = "arena", batch = "visual1")
    public static void auraCarriesLevelAndAttunement(GameTestHelper helper) {
        ServerPlayer player = CoreTests.player(helper);
        WardenData data = WardenData.get(player);
        data.setAttunement(null);
        data.setLevel(1);
        helper.assertTrue(AuraPayload.of(player).attunement().isEmpty(), "Лад ще не прокинувся, а аура його має");
        for (Attunement attunement : Attunement.values()) {
            data.setAttunement(attunement);
            data.setLevel(47);
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            AuraPayload.STREAM_CODEC.encode(buffer, AuraPayload.of(player));
            AuraPayload read = AuraPayload.STREAM_CODEC.decode(buffer);
            helper.assertTrue(read.equals(AuraPayload.of(player)) && read.level() == 47 && read.attunement().orElseThrow() == attunement, "Аура зіпсувалася: " + read);
            helper.assertTrue(read.voiceless() == (attunement == Attunement.VOICELESS), "Хибна ознака Безголосого: " + read);
        }
        helper.succeed();
    }

    /** У межах рангу аура росте від нуля до одиниці й ніколи не зменшується. */
    @GameTest(template = "arena", batch = "visual2")
    public static void auraGrowsWithinRank(GameTestHelper helper) {
        for (int level = 1; level < 130; level++) {
            Rank rank = Rank.forLevel(level);
            float growth = rank.progress(level);
            helper.assertTrue(growth >= 0 && growth <= 1, "Ріст поза межами на рівні " + level + ": " + growth);
            if (Rank.forLevel(level + 1) == rank) {
                helper.assertTrue(rank.progress(level + 1) >= growth, "Аура зменшилася після рівня " + level);
            }
        }
        helper.assertTrue(Rank.HERALD.progress(10) == 0, "Новий ранг має починатися з нуля");
        helper.succeed();
    }
}
