package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.entity.expanse.AddressedLetterEntity;
import com.illia.bellwardens.entity.expanse.SortingBoxEntity;
import com.illia.bellwardens.expanse.Expanse;
import com.illia.bellwardens.expanse.ExpanseType;
import com.illia.bellwardens.registry.ModSounds;
import com.illia.bellwardens.technique.Attunement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * «Остання адреса». Зала з тисячами скриньок. Кожному гостеві зі стіни вилітає лист і невідступно пливе слідом.
 * Можна підвести його до відкритої скриньки, але вона прийме лише один і зачиниться.
 */
public final class LastAddressExpanse extends ExpanseType {
    private static final int BOXES = 8;
    private static final double BOX_RADIUS = 13.5;
    private static final double WALL_RADIUS = 23;
    private static final int MAX_LETTERS = 12;

    public LastAddressExpanse() {
        super(Attunement.POST);
    }

    @Override
    public void build(ServerLevel level, BlockPos center) {
        new PostHallTerrain().build(level, center);
    }

    @Override
    public void begin(Expanse expanse) {
        for (int i = 0; i < BOXES; i++) {
            float angle = Mth.TWO_PI * (i + 0.5f) / BOXES;
            Vec3 spot = expanse.centerVec().add(Mth.cos(angle) * BOX_RADIUS, 1, Mth.sin(angle) * BOX_RADIUS);
            // Щілина дивиться на середину зали.
            expanse.level().addFreshEntity(SortingBoxEntity.create(expanse.owner(), spot, angle * Mth.RAD_TO_DEG - 90));
        }
    }

    @Override
    public int ticksToStrike(int age) {
        return PostRhythm.ticksToDelivery(age);
    }

    @Override
    public void tick(Expanse expanse) {
        if (PostRhythm.phase(expanse.age()) != PostRhythm.DISPATCH) {
            return;
        }
        RandomSource random = expanse.level().random;
        int sent = 0;
        for (LivingEntity target : expanse.enemies()) {
            if (sent++ == MAX_LETTERS) {
                break;
            }
            float angle = random.nextFloat() * Mth.TWO_PI;
            Vec3 slot = expanse.centerVec().add(Mth.cos(angle) * WALL_RADIUS, 4 + random.nextInt(5), Mth.sin(angle) * WALL_RADIUS);
            expanse.level().addFreshEntity(AddressedLetterEntity.create(expanse.owner(), slot, target));
        }
        if (sent > 0) {
            expanse.play(ModSounds.HALL_DISPATCH.get(), 1);
        }
    }
}
