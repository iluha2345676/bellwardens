package com.illia.bellwardens.vow;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.data.Rank;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.energy.ResonanceManager;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.item.Trinkets;
import com.illia.bellwardens.network.CastPayload;
import com.illia.bellwardens.particle.RingOptions;
import com.illia.bellwardens.registry.ModItems;
import com.illia.bellwardens.registry.ModParticles;
import com.illia.bellwardens.registry.ModSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Серверні правила обітниць: дати слово, тримати його, порвати пасмо, порушити й додержати. */
public final class VowManager {
    public static final int BELL_RADIUS = 6;
    public static final int HOME_RADIUS = 32;
    /** Раз на стільки тіків перевіряються всі обітниці. */
    static final int STEP = 20;
    private static final int DARKNESS = 5;
    private static final int DARK_SECONDS = 10;
    /** Після розриву пасма є час схаменутися. */
    private static final int GRACE_TICKS = 100;
    /** Слово, дане ввечері, того ж вечора ще не питають. */
    private static final int FIRST_EVENING = 6000;
    private static final int WORD_RETURN = 600;
    private static final int KEPT_XP = 150;
    private static final ResourceLocation HEALTH = Bellwardens.id("vow_bread");

    private VowManager() {}

    /** Скільки обітниць можна тримати разом: дві, а Старшим і Голосам три. */
    public static int limit(WardenData data) {
        return data.rank().ordinal() >= Rank.ELDER.ordinal() ? 3 : 2;
    }

    // --- Дати й повернути слово ---

    /** Повертає true, якщо слово дано. */
    public static boolean swear(ServerPlayer player, Vow vow) {
        WardenData data = WardenData.get(player);
        VowBook book = data.vows();
        if (!player.isAlive() || player.isSpectator() || book.get(vow) != null) {
            return false;
        }
        if (data.isVoiceless()) {
            return refuse(player, Component.translatable("message.bellwardens.vow_voiceless"));
        }
        if (!book.broken().isEmpty()) {
            return refuse(player, Component.translatable("message.bellwardens.vow_debt"));
        }
        if (book.held().size() >= limit(data)) {
            return refuse(player, Component.translatable("message.bellwardens.vow_limit", limit(data)));
        }
        if (book.rest(vow) > 0) {
            return refuse(player, Component.translatable("message.bellwardens.vow_rest", minutes(book.rest(vow))));
        }
        BlockPos bell = findBell(player);
        if (bell == null) {
            return refuse(player, Component.translatable("message.bellwardens.vow_bell"));
        }
        bind(player, vow, bell);
        return true;
    }

    /** Прив'язує мотузку до дзвона без жодних умов. */
    public static void bind(ServerPlayer player, Vow vow, BlockPos bell) {
        WardenData data = WardenData.get(player);
        data.vows().put(vow, VowBook.Held.fresh(GlobalPos.of(player.level().dimension(), bell.immutable())));
        changed(player, data);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new CastPayload(player.getId(), Gesture.CINCH, 14));
        player.level().playSound(null, bell, ModSounds.VOW_SWEAR.get(), SoundSource.PLAYERS, 1, 1);
        RingOptions.send(player.serverLevel(), Vec3.atBottomCenterOf(bell), vow.color(), 4);
        player.displayClientMessage(Component.translatable("message.bellwardens.vow_sworn", vow.displayName()), true);
    }

    /** Чесно повернути слово біля дзвона: без чудовиська, але за половину відгону. */
    public static boolean release(ServerPlayer player, Vow vow) {
        WardenData data = WardenData.get(player);
        if (data.vows().get(vow) == null) {
            return false;
        }
        if (findBell(player) == null) {
            return refuse(player, Component.translatable("message.bellwardens.vow_bell"));
        }
        data.vows().remove(vow, VowBook.DAY);
        data.setEnergy(data.energy() / 2);
        changed(player, data);
        player.level().playSound(null, player.blockPosition(), ModSounds.VOW_FRAY.get(), SoundSource.PLAYERS, 0.8f, 0.7f);
        player.displayClientMessage(Component.translatable("message.bellwardens.vow_released", vow.displayName()), true);
        return true;
    }

    /** Найближчий дзвін, який чує гравця, або null. */
    public static BlockPos findBell(Player player) {
        BlockPos center = player.blockPosition();
        return BlockPos.findClosestMatch(center, BELL_RADIUS, BELL_RADIUS,
                pos -> player.level().getBlockState(pos).getBlock() instanceof BellBlock).orElse(null);
    }

    // --- Плин часу ---

    static void tick(ServerPlayer player) {
        if (player.tickCount % STEP == 0) {
            step(player);
        }
    }

    /** Одна секунда життя обітниць. */
    public static void step(ServerPlayer player) {
        WardenData data = WardenData.get(player);
        VowBook book = data.vows();
        book.tickRest(STEP);
        if (book.passDusk((player.server.overworld().getDayTime() + 11000) / VowBook.DAY)) {
            dusk(player);
        }
        if (!book.broken().isEmpty()) {
            callWord(player, book);
        }
        for (Vow vow : List.copyOf(book.held().keySet())) {
            if (vow == Vow.LANTERN) {
                watchLight(player, book);
            }
            VowBook.Held held = book.get(vow);
            if (held == null) {
                continue;
            }
            held = held.aged(STEP).endangered(isEndangered(player, vow, held));
            book.put(vow, held);
            data.markDirty();
            if (held.ticks() >= ServerConfig.VOW_DAYS.get() * VowBook.DAY) {
                fulfil(player, vow);
            }
        }
        applyHealth(player, book);
    }

    /** Вечір: час спитати за щоденні обіцянки. */
    public static void dusk(ServerPlayer player) {
        VowBook book = WardenData.get(player).vows();
        for (Vow vow : List.copyOf(book.held().keySet())) {
            VowBook.Held held = book.get(vow);
            if (!vow.isDaily()) {
                continue;
            }
            boolean kept = vow == Vow.HOME ? isHome(player, held) : held.done();
            book.put(vow, held.withDone(false));
            if (kept) {
                player.playNotifySound(ModSounds.VOW_KEPT.get(), SoundSource.PLAYERS, 0.5f, 1.3f);
                player.displayClientMessage(Component.translatable("message.bellwardens.vow_evening", vow.displayName()), true);
            } else if (held.ticks() >= FIRST_EVENING) {
                tear(player, vow);
            }
        }
    }

    private static void watchLight(ServerPlayer player, VowBook book) {
        VowBook.Held held = book.get(Vow.LANTERN);
        boolean dark = !ExpanseDimension.is(player.level()) && !player.isSleeping() && !player.isSpectator()
                && player.level().getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition())) < DARKNESS;
        int strain = dark ? held.strain() + 1 : Math.max(0, held.strain() - 2);
        book.put(Vow.LANTERN, held.strained(strain));
        if (strain >= DARK_SECONDS) {
            tear(player, Vow.LANTERN);
        }
    }

    private static boolean isEndangered(ServerPlayer player, Vow vow, VowBook.Held held) {
        long time = player.server.overworld().getDayTime() % VowBook.DAY;
        return switch (vow) {
            case LANTERN -> held.strain() >= 3;
            case HOME -> time > 11000 && time < 13000 && !isHome(player, held);
            case TREE -> time > 9500 && time < 13000 && !held.done();
            default -> false;
        };
    }

    private static boolean isHome(ServerPlayer player, VowBook.Held held) {
        // З чужого обширу додому не втечеш, тому за нього не карають.
        return ExpanseDimension.is(player.level()) || held.bell().dimension() == player.level().dimension()
                && held.bell().pos().closerToCenterThan(player.position(), HOME_RADIUS);
    }

    // --- Розрив, порушення, виконання ---

    /** Рве одне пасмо. Третій розрив порушує слово. */
    public static void tear(ServerPlayer player, Vow vow) {
        WardenData data = WardenData.get(player);
        VowBook book = data.vows();
        VowBook.Held held = book.get(vow);
        long now = player.level().getGameTime();
        if (held == null || player.isSpectator() || !player.isAlive() || book.hasGrace(vow, now)) {
            return;
        }
        book.grantGrace(vow, now + GRACE_TICKS);
        if (Trinkets.trigger(player, ModItems.MEMORY_KNOT, VowBook.DAY)) {
            // Вузлик нагадав про слово вчасно: перша спокуса дня минає без сліду.
            player.displayClientMessage(Component.translatable("message.bellwardens.knot_reminds", vow.displayName()), true);
            return;
        }
        held = held.torn();
        if (held.strands() <= 0) {
            breakVow(player, vow);
            return;
        }
        book.put(vow, held);
        data.markDirty();
        player.level().playSound(null, player.blockPosition(), ModSounds.VOW_FRAY.get(), SoundSource.PLAYERS, 1, 1);
        player.serverLevel().sendParticles(ModParticles.THREAD.get(), player.getX(), player.getY() + 1, player.getZ(), 14, 0.3, 0.4, 0.3, 0.12);
        player.displayClientMessage(Component.translatable("message.bellwardens.vow_torn", vow.displayName(), held.strands()), true);
    }

    private static void breakVow(ServerPlayer player, Vow vow) {
        WardenData data = WardenData.get(player);
        data.vows().remove(vow, VowBook.DAY);
        data.vows().addBroken(vow);
        changed(player, data);
        player.level().playSound(null, player.blockPosition(), ModSounds.VOW_BREAK.get(), SoundSource.PLAYERS, 1.2f, 1);
        RingOptions.send(player.serverLevel(), player.position(), 0x6E6A62, 8);
        player.sendSystemMessage(Component.translatable("message.bellwardens.vow_broken", vow.displayName()));
    }

    private static void fulfil(ServerPlayer player, Vow vow) {
        WardenData data = WardenData.get(player);
        data.vows().remove(vow, 0);
        data.vows().addNotch(vow, 1);
        changed(player, data);
        ResonanceManager.giveXp(player, KEPT_XP + 10 * data.level());
        player.level().playSound(null, player.blockPosition(), ModSounds.VOW_KEPT.get(), SoundSource.PLAYERS, 1, 1);
        RingOptions.send(player.serverLevel(), player.position(), vow.color(), 7);
        player.sendSystemMessage(Component.translatable("message.bellwardens.vow_kept", vow.displayName(), data.vows().notches(vow)));
    }

    // --- Порушене слово ---

    private static void callWord(ServerPlayer player, VowBook book) {
        if (BrokenWordEntity.of(player) != null || ExpanseDimension.is(player.level())) {
            return;
        }
        if (book.tickWord(STEP, WORD_RETURN)) {
            BrokenWordEntity.rise(player, book.broken().getFirst());
        }
    }

    /** Слово вислухано: зарубки лишаються цілі. Слово вбито або воно забрало своє: одна зарубка сходить. */
    public static void settle(ServerPlayer player, Vow vow, boolean heard) {
        WardenData data = WardenData.get(player);
        if (!data.vows().settle(vow)) {
            return;
        }
        if (!heard) {
            data.vows().addNotch(vow, -1);
        }
        changed(player, data);
        player.sendSystemMessage(Component.translatable(heard ? "message.bellwardens.word_heard" : "message.bellwardens.word_silenced",
                vow.displayName()));
    }

    /** Прокручує вік обітниць на кілька днів. Потрібно лише для випробувань. */
    public static void age(ServerPlayer player, int days) {
        VowBook book = WardenData.get(player).vows();
        for (Vow vow : List.copyOf(book.held().keySet())) {
            for (int day = 0; day < days; day++) {
                book.put(vow, book.get(vow).aged(VowBook.DAY));
            }
        }
        step(player);
    }

    /** Забирає порушене слово й надбавку до здоров'я, коли дані гравця починають заново. */
    public static void dismiss(ServerPlayer player) {
        BrokenWordEntity word = BrokenWordEntity.of(player);
        if (word != null) {
            word.discard();
        }
        applyHealth(player, new VowBook());
    }

    // --- Допоміжне ---

    /** Хліб на двох додає здоров'я через атрибут, який гра зберігає разом із гравцем. */
    static void applyHealth(ServerPlayer player, VowBook book) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        float bonus = book.boon(Vow.BREAD);
        AttributeModifier current = health.getModifier(HEALTH);
        if (current == null ? bonus == 0 : current.amount() == bonus) {
            return;
        }
        health.removeModifier(HEALTH);
        if (bonus > 0) {
            health.addPermanentModifier(new AttributeModifier(HEALTH, bonus, AttributeModifier.Operation.ADD_VALUE));
        }
        player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
    }

    private static void changed(ServerPlayer player, WardenData data) {
        applyHealth(player, data.vows());
        data.markDirty();
    }

    /** Скільки хвилин лишилося, з округленням угору. */
    public static int minutes(int ticks) {
        return (ticks + 1199) / 1200;
    }

    private static boolean refuse(ServerPlayer player, Component reason) {
        player.displayClientMessage(reason, true);
        return false;
    }
}
