package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.entity.folk.FolkKind;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.entity.unheard.UnheardRank;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Реєстр звукових подій. Файли описані в sounds.json. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, Bellwardens.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> TITLE_MUSIC = sound("music.title");
    public static final DeferredHolder<SoundEvent, SoundEvent> TAG_HOVER = sound("ui.tag_hover");
    public static final DeferredHolder<SoundEvent, SoundEvent> TAG_PRESS = sound("ui.tag_press");
    public static final DeferredHolder<SoundEvent, SoundEvent> CODEX_OPEN = sound("ui.codex_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKILL_UNLOCK = sound("ui.skill_unlock");
    public static final DeferredHolder<SoundEvent, SoundEvent> RANK_UP = sound("ui.rank_up");

    public static final DeferredHolder<SoundEvent, SoundEvent> TIDE_WAVE = sound("tide.wave");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDE_ANCHOR = sound("tide.anchor");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDE_SHALLOWS = sound("tide.shallows");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDE_SLAM = sound("tide.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDE_TOLL = sound("tide.toll");

    public static final DeferredHolder<SoundEvent, SoundEvent> EXPANSE_CHARGE = sound("expanse.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPANSE_OPEN = sound("expanse.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPANSE_CLOSE = sound("expanse.close");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPANSE_CRACK = sound("expanse.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPANSE_CLASH = sound("expanse.clash");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPANSE_TOLL = sound("expanse.toll");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEABED_SURGE = sound("expanse.seabed_surge");
    public static final DeferredHolder<SoundEvent, SoundEvent> SEABED_AMBIENT = sound("expanse.seabed_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIRCLE_OPEN = sound("circle.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> CIRCLE_COUNTER = sound("circle.counter");

    public static final DeferredHolder<SoundEvent, SoundEvent> BEAT_HIT = sound("beat.hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAT_MISS = sound("beat.miss");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAT_FULL = sound("beat.full");

    public static final DeferredHolder<SoundEvent, SoundEvent> COMBO_SWING = sound("combo.swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMBO_ROUND = sound("combo.round");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMBO_TOLL = sound("combo.toll");
    public static final DeferredHolder<SoundEvent, SoundEvent> DODGE = sound("combat.dodge");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARD = sound("combat.guard");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARD_BREAK = sound("combat.guard_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARRY = sound("combat.parry");

    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_IN = sound("breath.in");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_OUT = sound("breath.out");
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH_AWAKEN = sound("breath.awaken");

    public static final DeferredHolder<SoundEvent, SoundEvent> GLASS_SHARDS = sound("glass.shards");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLASS_PANE = sound("glass.pane");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLASS_BUBBLE = sound("glass.bubble");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLASS_LENS = sound("glass.lens");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLASS_SING = sound("glass.sing");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLASS_SHATTER = sound("glass.shatter");

    public static final DeferredHolder<SoundEvent, SoundEvent> CLAY_KNEAD = sound("clay.knead");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLAY_SPLAT = sound("clay.splat");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLAY_WHEEL = sound("clay.wheel");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLAY_KILN = sound("clay.kiln");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLAY_BAKE = sound("clay.bake");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLAY_CRACK = sound("clay.crack");

    public static final DeferredHolder<SoundEvent, SoundEvent> WINDOW_AIM = sound("expanse.window_aim");
    public static final DeferredHolder<SoundEvent, SoundEvent> WINDOW_FLASH = sound("expanse.window_flash");
    public static final DeferredHolder<SoundEvent, SoundEvent> WINDOW_AMBIENT = sound("expanse.window_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> WORKSHOP_SPIN = sound("expanse.workshop_spin");
    public static final DeferredHolder<SoundEvent, SoundEvent> WORKSHOP_HEAT = sound("expanse.workshop_heat");
    public static final DeferredHolder<SoundEvent, SoundEvent> WORKSHOP_AMBIENT = sound("expanse.workshop_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> KNOT_THROW = sound("knot.throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNOT_SNARE = sound("knot.snare");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNOT_STRETCH = sound("knot.stretch");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNOT_PLUCK = sound("knot.pluck");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNOT_SWING = sound("knot.swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> KNOT_CINCH = sound("knot.cinch");

    public static final DeferredHolder<SoundEvent, SoundEvent> POST_LETTER = sound("post.letter");
    public static final DeferredHolder<SoundEvent, SoundEvent> POST_STAMP = sound("post.stamp");
    public static final DeferredHolder<SoundEvent, SoundEvent> POST_BOX = sound("post.box");
    public static final DeferredHolder<SoundEvent, SoundEvent> POST_TUBE = sound("post.tube");
    public static final DeferredHolder<SoundEvent, SoundEvent> POST_PARCEL = sound("post.parcel");
    public static final DeferredHolder<SoundEvent, SoundEvent> POST_BURST = sound("post.burst");

    public static final DeferredHolder<SoundEvent, SoundEvent> LOOM_LIFT = sound("expanse.loom_lift");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOOM_BEAT = sound("expanse.loom_beat");
    public static final DeferredHolder<SoundEvent, SoundEvent> LOOM_AMBIENT = sound("expanse.loom_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> HALL_DISPATCH = sound("expanse.hall_dispatch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HALL_AMBIENT = sound("expanse.hall_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> CLOCK_WIND = sound("clock.wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOCK_TICK = sound("clock.tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOCK_GEAR = sound("clock.gear");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOCK_PENDULUM = sound("clock.pendulum");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOCK_OIL = sound("clock.oil");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOCK_CUCKOO = sound("clock.cuckoo");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOCK_ALARM = sound("clock.alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIVE_BUZZ = sound("hive.buzz");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIVE_STING = sound("hive.sting");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIVE_SMOKE = sound("hive.smoke");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIVE_WAX = sound("hive.wax");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIVE_CELL = sound("hive.cell");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIVE_HONEY = sound("hive.honey");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIVE_SWARM = sound("hive.swarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIAL_WIND = sound("expanse.dial_wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIAL_STRIKE = sound("expanse.dial_strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIAL_AMBIENT = sound("expanse.dial_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMB_WARN = sound("expanse.comb_warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMB_SWARM = sound("expanse.comb_swarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMB_AMBIENT = sound("expanse.comb_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> RIME_FERN = sound("rime.fern");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIME_EAVES = sound("rime.eaves");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIME_ICICLE = sound("rime.icicle");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIME_HOAR = sound("rime.hoar");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIME_BLIZZARD = sound("rime.blizzard");
    public static final DeferredHolder<SoundEvent, SoundEvent> RIME_SHATTER = sound("rime.shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> RUST_MAGNET = sound("rust.magnet");
    public static final DeferredHolder<SoundEvent, SoundEvent> RUST_CLANK = sound("rust.clank");
    public static final DeferredHolder<SoundEvent, SoundEvent> RUST_BEAM = sound("rust.beam");
    public static final DeferredHolder<SoundEvent, SoundEvent> RUST_CORRODE = sound("rust.corrode");
    public static final DeferredHolder<SoundEvent, SoundEvent> RUST_BELT = sound("rust.belt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RUST_CRANE = sound("rust.crane");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHT_WARN = sound("expanse.night_warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHT_FALL = sound("expanse.night_fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHT_AMBIENT = sound("expanse.night_ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> YARD_WARN = sound("expanse.yard_warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> YARD_STRIKE = sound("expanse.yard_strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> YARD_AMBIENT = sound("expanse.yard_ambient");

    public static final DeferredHolder<SoundEvent, SoundEvent> VOW_SWEAR = sound("vow.swear");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOW_FRAY = sound("vow.fray");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOW_BREAK = sound("vow.break");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOW_KEPT = sound("vow.kept");
    public static final DeferredHolder<SoundEvent, SoundEvent> WORD_RISE = sound("word.rise");
    public static final DeferredHolder<SoundEvent, SoundEvent> WORD_WHISPER = sound("word.whisper");
    public static final DeferredHolder<SoundEvent, SoundEvent> WORD_REST = sound("word.rest");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICELESS_VOW = sound("voiceless.vow");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICELESS_CATCH = sound("voiceless.catch");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICELESS_WOOL = sound("voiceless.wool");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICELESS_STEP = sound("voiceless.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICELESS_DRAPE = sound("voiceless.drape");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICELESS_SLIP = sound("voiceless.slip");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICELESS_HUSH = sound("voiceless.hush");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICELESS_RETURN = sound("voiceless.return");

    public static final DeferredHolder<SoundEvent, SoundEvent> ORE_ANSWER = sound("ore.answer");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASTING_POUR = sound("casting.pour");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASTING_RING = sound("casting.ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> CASTING_DULL = sound("casting.dull");
    public static final DeferredHolder<SoundEvent, SoundEvent> YOKE_SPILL = sound("gear.yoke");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERN_PLANT = sound("gear.lantern");
    public static final DeferredHolder<SoundEvent, SoundEvent> VANE_GUST = sound("gear.vane");
    public static final DeferredHolder<SoundEvent, SoundEvent> OAR_SHOVE = sound("gear.oar");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHALK_MARK = sound("gear.chalk");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHALK_CLOSE = sound("gear.chalk_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> GEAR_BELLS = sound("gear.bells");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARD_FIND = sound("shard.find");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARD_WEAR = sound("shard.wear");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARD_WHOLE = sound("shard.whole");

    public static final DeferredHolder<SoundEvent, SoundEvent> UNHEARD_HURT = sound("unheard.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNHEARD_FADE = sound("unheard.fade");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNHEARD_GIFT = sound("unheard.gift");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNHEARD_KETTLE_WHISTLE = sound("unheard.whistle");
    /** Голос кожного рангу. */
    public static final Map<UnheardRank, DeferredHolder<SoundEvent, SoundEvent>> UNHEARD_VOICES = each(UnheardRank.values(), "unheard.voice.");
    /** Звук прийому кожної істоти. */
    public static final Map<UnheardKind, DeferredHolder<SoundEvent, SoundEvent>> UNHEARD_ACTS = each(UnheardKind.values(), "unheard.act.");

    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_RISE = sound("boss.rise");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_STUN = sound("boss.stun");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_FALL = sound("boss.fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_RATTLE = sound("boss.rattle");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_SWEEP = sound("boss.sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_STOMP = sound("boss.stomp");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_CROWS = sound("boss.crows");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_HOOP = sound("boss.hoop");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_BARKER = sound("boss.barker");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_CHALK = sound("boss.chalk");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_SCHOOL_BELL = sound("boss.school_bell");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_WHISTLE = sound("boss.whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_TRAIN = sound("boss.train");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_SWITCH = sound("boss.switch");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_HUSH = sound("boss.hush");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_NOTE = sound("boss.note");
    /** Музика кожного боса. */
    public static final Map<PromiseKind, DeferredHolder<SoundEvent, SoundEvent>> BOSS_MUSIC = each(PromiseKind.values(), "music.boss.");

    // --- Світ ---
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_AMBIENT = sound("zone.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_UNWRAP = sound("zone.unwrap");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_FREE = sound("zone.free");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_LIFT = sound("zone.lift");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_LOSE = sound("zone.lose");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZONE_BUNDLE = sound("zone.bundle");
    public static final DeferredHolder<SoundEvent, SoundEvent> BELL_NIGHT_FALL = sound("bell_night.fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> BELL_NIGHT_DAWN = sound("bell_night.dawn");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEST_TAKE = sound("quest.take");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEST_STEP = sound("quest.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUEST_DONE = sound("quest.done");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOLK_WAKE = sound("folk.wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOLK_TRADE = sound("folk.trade");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOLK_REST = sound("folk.rest");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECHO_KNOCK = sound("echo.knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECHO_OPEN = sound("echo.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUSE_KNOCK = sound("house.knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> WELL_ANSWER = sound("well.answer");
    /** Голоси людей: кожен гомонить по-своєму, без слів. */
    public static final Map<FolkKind, DeferredHolder<SoundEvent, SoundEvent>> FOLK_VOICES = each(FolkKind.values(), "folk.voice.");

    private ModSounds() {}

    private static <E extends Enum<E>> Map<E, DeferredHolder<SoundEvent, SoundEvent>> each(E[] values, String prefix) {
        Map<E, DeferredHolder<SoundEvent, SoundEvent>> result = new HashMap<>();
        for (E value : values) {
            result.put(value, sound(prefix + value.name().toLowerCase(Locale.ROOT)));
        }
        return Collections.unmodifiableMap(result);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Bellwardens.id(name)));
    }
}
