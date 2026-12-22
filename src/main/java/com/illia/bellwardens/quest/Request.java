package com.illia.bellwardens.quest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;

/** Одне взяте прохання: вид, щабель, історія, де діло й кому відповідати. */
public record Request(QuestKind kind, int tier, int story, BlockPos giver, BlockPos place, UUID zone, int progress, boolean done) {
    public static final Codec<Request> CODEC = RecordCodecBuilder.create(i -> i.group(
            QuestKind.CODEC.fieldOf("kind").forGetter(Request::kind),
            Codec.INT.fieldOf("tier").forGetter(Request::tier),
            Codec.INT.fieldOf("story").forGetter(Request::story),
            BlockPos.CODEC.fieldOf("giver").forGetter(Request::giver),
            BlockPos.CODEC.fieldOf("place").forGetter(Request::place),
            UUIDUtil.CODEC.fieldOf("zone").forGetter(Request::zone),
            Codec.INT.fieldOf("progress").forGetter(Request::progress),
            Codec.BOOL.fieldOf("done").forGetter(Request::done)
    ).apply(i, Request::new));

    public int goal() {
        return kind.goal(tier);
    }

    /** Те саме прохання, просунуте на крок. */
    Request advanced() {
        int next = Math.min(goal(), progress + 1);
        return new Request(kind, tier, story, giver, place, zone, next, next >= goal());
    }

    /** Куди йти тепер: до тихого місця, а коли діло зроблено, назад. */
    public BlockPos target() {
        return done ? giver : place;
    }

    public int experience() {
        return QuestManager.experience(kind, tier);
    }
}
