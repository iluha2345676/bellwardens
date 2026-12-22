package com.illia.bellwardens.data;

import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.config.ServerConfig;
import com.illia.bellwardens.registry.ModAttachments;
import com.illia.bellwardens.shard.BellShard;
import com.illia.bellwardens.shard.ShardBook;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.voiceless.Silence;
import com.illia.bellwardens.vow.Vow;
import com.illia.bellwardens.vow.VowBook;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Стан дзвонаря: відгін, рівень, досвід, навички. Похідні характеристики рахує з рівня й конфігу. */
public final class WardenData {
    public static final int MAX_LEVEL = 100;
    /** Кожна зарубка за додержану обітницю додає стільки до запасу й сили. */
    public static final float NOTCH = 0.01f;
    /** Поки за гравцем ходить порушене слово, відгін відновлюється повільніше. */
    private static final float DEBT_REGEN = 0.6f;

    public static final Codec<WardenData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.optionalFieldOf("energy", -1f).forGetter(d -> d.energy),
            Codec.INT.optionalFieldOf("level", 1).forGetter(d -> d.level),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(d -> d.xp),
            Codec.INT.optionalFieldOf("exhausted_ticks", 0).forGetter(d -> d.exhaustedTicks),
            Codec.LONG.optionalFieldOf("meditation_day", -1L).forGetter(d -> d.meditationDay),
            Codec.INT.optionalFieldOf("meditation_xp", 0).forGetter(d -> d.meditationXp),
            SkillProgress.CODEC.optionalFieldOf("skills", SkillProgress.EMPTY).forGetter(d -> d.skills),
            Attunement.CODEC.optionalFieldOf("attunement").forGetter(d -> Optional.ofNullable(d.attunement)),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).optionalFieldOf("cooldowns", Map.of()).forGetter(d -> d.cooldowns),
            Codec.INT.optionalFieldOf("burnout", 0).forGetter(d -> d.burnout),
            Codec.INT.optionalFieldOf("silent_kills", 0).forGetter(d -> d.silentKills),
            Codec.BOOL.optionalFieldOf("second_breath", false).forGetter(d -> d.secondBreath),
            VowBook.CODEC.optionalFieldOf("vows").forGetter(d -> Optional.of(d.vows)),
            Codec.INT.optionalFieldOf("hushes", 0).forGetter(d -> d.hushes),
            ShardBook.CODEC.optionalFieldOf("shards").forGetter(d -> Optional.of(d.shards)),
            Bestiary.CODEC.optionalFieldOf("bestiary").forGetter(d -> Optional.of(d.bestiary))
    ).apply(i, WardenData::new));

    /** Від'ємне значення означає «новий гравець»: шкала заповнюється при першому вході. */
    private float energy;
    private int level;
    private int xp;
    private int exhaustedTicks;
    private long meditationDay;
    private int meditationXp;
    private SkillProgress skills;
    private Attunement attunement;
    /** Скільки тіків лишилося до готовності здібностей. */
    private final Map<ResourceLocation, Integer> cooldowns;
    /** Скільки тіків лад ще мовчатиме після обширу. */
    private int burnout;
    /** Скільки ворогів переможено, поки відгін або лад мовчав. */
    private int silentKills;
    private boolean secondBreath;
    private final VowBook vows;
    /** Скільки ворогів Безголосий захопив зненацька. */
    private int hushes;
    private final ShardBook shards;
    private final Bestiary bestiary;

    // Тимчасовий стан: у файл не пишеться, після входу чи смерті вимкнений.
    private boolean reinforcing;
    private Vec3 meditationSpot;
    private int meditationTicks;
    private Ability casting;
    private int castTicks;
    private BlockPos ritualBell;
    /** Тік поточного подиху або нуль, якщо гравець не лікується. */
    private int breathTicks;
    private int breathIndex;
    private Vec3 lastSpot;
    private boolean dirty = true;

    public WardenData() {
        this(-1f, 1, 0, 0, -1L, 0, SkillProgress.EMPTY, Optional.empty(), Map.of(), 0, 0, false, Optional.empty(), 0, Optional.empty(), Optional.empty());
    }

    private WardenData(float energy, int level, int xp, int exhaustedTicks,
                       long meditationDay, int meditationXp, SkillProgress skills,
                       Optional<Attunement> attunement, Map<ResourceLocation, Integer> cooldowns, int burnout,
                       int silentKills, boolean secondBreath, Optional<VowBook> vows, int hushes, Optional<ShardBook> shards,
                       Optional<Bestiary> bestiary) {
        this.energy = energy;
        this.level = Mth.clamp(level, 1, MAX_LEVEL);
        this.xp = Math.max(0, xp);
        this.exhaustedTicks = Math.max(0, exhaustedTicks);
        this.meditationDay = meditationDay;
        this.meditationXp = meditationXp;
        this.skills = skills;
        this.attunement = attunement.orElse(null);
        this.cooldowns = new HashMap<>(cooldowns);
        this.burnout = Math.max(0, burnout);
        this.silentKills = silentKills;
        this.secondBreath = secondBreath;
        this.vows = vows.orElseGet(VowBook::new);
        this.hushes = Math.max(0, hushes);
        this.shards = shards.orElseGet(ShardBook::new);
        this.bestiary = bestiary.orElseGet(Bestiary::new);
    }

    public static WardenData get(Player player) {
        return player.getData(ModAttachments.WARDEN);
    }

    // --- Характеристики, що залежать від рівня ---

    /** Безголосий не має відгону: та сама шкала показує в нього зібрану тишу. */
    public boolean isVoiceless() {
        return attunement == Attunement.VOICELESS;
    }

    public float maxEnergy() {
        if (isVoiceless()) {
            return Silence.capacity(hushes) * (1 + bonus(SkillNode.Bonus.MAX_ENERGY)) * capacityPrice();
        }
        return (float) (ServerConfig.BASE_MAX_ENERGY.get() * (1 + 0.08 * (level - 1))
                * (1 + bonus(SkillNode.Bonus.MAX_ENERGY) + vows.boon(Vow.HOME) + NOTCH * vows.notches()
                + Bestiary.KINDNESS * bestiary.heardKinds())) * capacityPrice();
    }

    /** Уламок «Ще одну гру» забирає десяту частину запасу. */
    private float capacityPrice() {
        return shards.wears(BellShard.GAME) ? 0.9f : 1;
    }

    public float regenPerSecond() {
        if (isVoiceless()) {
            return Silence.STILL * (1 + bonus(SkillNode.Bonus.REGEN));
        }
        float debt = vows.broken().isEmpty() ? 1 : DEBT_REGEN;
        return (float) (ServerConfig.BASE_REGEN.get() * (1 + 0.05 * (level - 1))
                * (1 + bonus(SkillNode.Bonus.REGEN) + vows.boon(Vow.LANTERN)) * debt);
    }

    /** Контроль: частка, на яку зменшуються витрати, від 0 до 0,5. */
    public float control() {
        return isVoiceless() ? 0 : Math.min(0.5f, 0.01f * (level - 1));
    }

    /** Вихід: множник сили здібностей. */
    public float output() {
        return (1 + 0.03f * (level - 1)) * (1 + (isVoiceless() ? Silence.POWER * Silence.degree(hushes) : NOTCH * vows.notches()));
    }

    public int xpForNextLevel() {
        return Math.round(40f * (float) Math.pow(level, 1.25));
    }

    public Rank rank() {
        return Rank.forLevel(level);
    }

    // --- Відгін ---

    public float energy() {
        return Mth.clamp(energy, 0, maxEnergy());
    }

    public boolean isNew() {
        return energy < 0;
    }

    public void setEnergy(float value) {
        float clamped = Mth.clamp(value, 0, maxEnergy());
        if (clamped != energy) {
            energy = clamped;
            dirty = true;
        }
    }

    public int exhaustedTicks() {
        return exhaustedTicks;
    }

    public boolean isExhausted() {
        return exhaustedTicks > 0;
    }

    public void setExhaustedTicks(int ticks) {
        if (ticks != exhaustedTicks) {
            exhaustedTicks = Math.max(0, ticks);
            dirty = true;
        }
    }

    // --- Рівень і навички ---

    public int level() {
        return level;
    }

    public int xp() {
        return xp;
    }

    public SkillProgress skills() {
        return skills;
    }

    public float bonus(SkillNode.Bonus bonus) {
        return skills.bonus(bonus);
    }

    /** Відкриває вузол, якщо вистачає очок і відкритий попередній. */
    public boolean unlock(SkillNode node) {
        if (!skills.canUnlock(node)) {
            return false;
        }
        skills = skills.unlock(node);
        dirty = true;
        return true;
    }

    public void addSkillPoints(int amount) {
        skills = skills.addPoints(amount);
        dirty = true;
    }

    /** Задає рівень напряму й обнуляє досвід. Очки навичок не змінює. */
    public void setLevel(int value) {
        level = Mth.clamp(value, 1, MAX_LEVEL);
        xp = 0;
        dirty = true;
    }

    /** Додає досвід і повертає кількість отриманих рівнів. Кожен рівень дає одне очко навичок. */
    public int addXp(int amount) {
        if (amount <= 0 || level >= MAX_LEVEL) {
            return 0;
        }
        int gained = 0;
        xp += amount;
        while (level < MAX_LEVEL && xp >= xpForNextLevel()) {
            xp -= xpForNextLevel();
            level++;
            gained++;
        }
        if (level >= MAX_LEVEL) {
            xp = 0;
        }
        skills = skills.addPoints(gained);
        dirty = true;
        return gained;
    }

    // --- Лад і здібності ---

    /** Лад гравця або null, якщо він ще не прокинувся. */
    public Attunement attunement() {
        return attunement;
    }

    public void setAttunement(Attunement value) {
        boolean wasVoiceless = isVoiceless();
        attunement = value;
        if (isVoiceless() != wasVoiceless) {
            // Відгін і тиша не перетікають одне в одне. А хто віддав голос, той не втримає й слова.
            energy = maxEnergy() / 2;
            exhaustedTicks = 0;
            burnout = 0;
            vows.clearHeld();
        }
        cooldowns.clear();
        stopCasting();
        dirty = true;
    }

    public int cooldown(ResourceLocation ability) {
        return cooldowns.getOrDefault(ability, 0);
    }

    public void setCooldown(ResourceLocation ability, int ticks) {
        if (ticks > 0) {
            cooldowns.put(ability, ticks);
            dirty = true;
        }
    }

    public void clearCooldowns() {
        cooldowns.clear();
        burnout = 0;
        dirty = true;
    }

    /** Клієнт зменшує перезарядку сам, тому щотикові зміни не надсилаються. */
    public void tickCooldowns() {
        cooldowns.replaceAll((id, ticks) -> ticks - 1);
        cooldowns.values().removeIf(ticks -> ticks <= 0);
        burnout = Math.max(0, burnout - 1);
    }

    /** Вигорання після обширу: поки воно триває, здібності недоступні. */
    public int burnout() {
        return burnout;
    }

    public void setBurnout(int ticks) {
        burnout = ticks;
        stopCasting();
        dirty = true;
    }

    public void relieveBurnout(int ticks) {
        burnout = Math.max(0, burnout - ticks);
        dirty = true;
    }

    // --- Друге дихання ---

    public boolean hasSecondBreath() {
        return secondBreath;
    }

    public void setSecondBreath(boolean value) {
        secondBreath = value;
        silentKills = 0;
        dirty = true;
    }

    public int silentKills() {
        return silentKills;
    }

    public int addSilentKill() {
        dirty = true;
        return ++silentKills;
    }

    public int breathTicks() {
        return breathTicks;
    }

    public int breathIndex() {
        return breathIndex;
    }

    public void setBreath(int ticks, int index) {
        breathTicks = ticks;
        breathIndex = index;
    }

    // --- Жест ---

    /** Здібність, жест якої триває, або null. */
    public Ability casting() {
        return casting;
    }

    public void startCasting(Ability ability, int ticks) {
        casting = ability;
        castTicks = ticks;
    }

    public void stopCasting() {
        casting = null;
        castTicks = 0;
    }

    /** Повертає true, коли жест завершено. */
    public boolean tickCasting() {
        return --castTicks <= 0;
    }

    public BlockPos ritualBell() {
        return ritualBell;
    }

    public void setRitualBell(BlockPos pos) {
        ritualBell = pos;
    }

    // --- Медитація ---

    /** Скільки досвіду медитація ще може дати цього дня. */
    public int takeMeditationXp(long day, int amount) {
        if (day != meditationDay) {
            meditationDay = day;
            meditationXp = 0;
        }
        int limit = Math.round(ServerConfig.MEDITATION_DAILY_XP.get() * (1 + bonus(SkillNode.Bonus.MEDITATION_XP)));
        int granted = Mth.clamp(limit - meditationXp, 0, amount);
        meditationXp += granted;
        return granted;
    }

    public boolean isMeditating() {
        return meditationSpot != null;
    }

    public Vec3 meditationSpot() {
        return meditationSpot;
    }

    public void setMeditationSpot(Vec3 spot) {
        meditationSpot = spot;
        meditationTicks = 0;
    }

    public int nextMeditationTick() {
        return ++meditationTicks;
    }

    // --- Уламки й Нечуті ---

    public ShardBook shards() {
        return shards;
    }

    public Bestiary bestiary() {
        return bestiary;
    }

    // --- Обітниці й тиша ---

    public VowBook vows() {
        return vows;
    }

    public int hushes() {
        return hushes;
    }

    public void setHushes(int value) {
        hushes = Math.max(0, value);
        dirty = true;
    }

    /** Де Безголосий стояв минулого тіку: з цього видно, чи шумить він кроками. */
    public Vec3 lastSpot() {
        return lastSpot;
    }

    public void setLastSpot(Vec3 spot) {
        lastSpot = spot;
    }

    public void markDirty() {
        dirty = true;
    }

    // --- Підсилення ---

    public boolean isReinforcing() {
        return reinforcing;
    }

    public void setReinforcing(boolean value) {
        reinforcing = value;
    }

    /** Повертає true один раз після кожної зміни, яку треба надіслати клієнту. */
    public boolean consumeDirty() {
        boolean result = dirty;
        dirty = false;
        return result;
    }
}
