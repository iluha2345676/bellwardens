package com.illia.bellwardens.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Серверний конфіг: баланс відгону, підсилення, медитації та досвіду. Гравцям надсилається автоматично. */
public final class ServerConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue BASE_MAX_ENERGY = B
            .comment("Maximum resonance at level 1")
            .defineInRange("baseMaxEnergy", 100.0, 10.0, 10000.0);
    public static final ModConfigSpec.DoubleValue BASE_REGEN = B
            .comment("Resonance restored per second at level 1")
            .defineInRange("baseRegenPerSecond", 1.5, 0.0, 1000.0);
    public static final ModConfigSpec.IntValue EXHAUSTION_SECONDS = B
            .comment("How long exhaustion lasts after resonance drops to zero, in seconds")
            .defineInRange("exhaustionSeconds", 30, 0, 600);

    public static final ModConfigSpec.DoubleValue REINFORCE_COST = B
            .comment("Resonance spent per second by body reinforcement")
            .defineInRange("reinforceCostPerSecond", 4.0, 0.0, 1000.0);
    public static final ModConfigSpec.DoubleValue REINFORCE_POWER = B
            .comment("Attack damage bonus of body reinforcement at level 1 (0.3 = +30%)")
            .defineInRange("reinforcePower", 0.3, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue MEDITATION_REGEN = B
            .comment("Resonance regeneration multiplier while meditating")
            .defineInRange("meditationRegenMultiplier", 4.0, 1.0, 100.0);
    public static final ModConfigSpec.IntValue MEDITATION_DAILY_XP = B
            .comment("Experience that meditation can give per Minecraft day")
            .defineInRange("meditationDailyXp", 60, 0, 100000);

    public static final ModConfigSpec.DoubleValue XP_MULTIPLIER = B
            .comment("Multiplier for all warden experience")
            .defineInRange("xpMultiplier", 1.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue DAMAGE_MULTIPLIER = B
            .comment("Multiplier for the damage of all abilities")
            .defineInRange("damageMultiplier", 1.0, 0.0, 100.0);
    public static final ModConfigSpec.BooleanValue ABILITY_PVP = B
            .comment("Whether abilities can affect other players")
            .define("abilityPvp", true);
    public static final ModConfigSpec.DoubleValue PVP_DAMAGE = B
            .comment("Damage multiplier of abilities, expanses and on-beat strikes against other players")
            .defineInRange("pvpDamageMultiplier", 0.5, 0.0, 10.0);
    public static final ModConfigSpec.IntValue BIND_RESPITE = B
            .comment("How many ticks a player cannot be stunned or silenced again after such an effect ends. 0 turns this protection off")
            .defineInRange("bindRespite", 40, 0, 1200);
    public static final ModConfigSpec.BooleanValue RANDOM_ATTUNEMENT = B
            .comment("Give a random attunement on first join. If false, it is chosen only through the bell ritual")
            .define("randomAttunement", true);
    public static final ModConfigSpec.IntValue RITUAL_COST = B
            .comment("Amethyst shards spent by the attunement ritual")
            .defineInRange("ritualCost", 4, 0, 64);

    public static final ModConfigSpec.IntValue EXPANSE_LEVEL = B
            .comment("Warden level required to open an expanse")
            .defineInRange("expanseLevel", 10, 1, 100);
    public static final ModConfigSpec.DoubleValue EXPANSE_DURATION = B
            .comment("Multiplier for the duration of all expanses")
            .defineInRange("expanseDurationMultiplier", 1.0, 0.1, 20.0);

    public static final ModConfigSpec.IntValue BEAT_WINDOW = B
            .comment("Length of the on-beat strike window, in ticks")
            .defineInRange("beatWindow", 3, 1, 8);
    public static final ModConfigSpec.DoubleValue BEAT_DAMAGE = B
            .comment("Damage multiplier of on-beat strikes")
            .defineInRange("beatDamageMultiplier", 1.0, 0.0, 20.0);
    public static final ModConfigSpec.IntValue PARRY_WINDOW = B
            .comment("How many ticks after raising the guard a hit is parried")
            .defineInRange("parryWindow", 5, 0, 20);
    public static final ModConfigSpec.DoubleValue DODGE_COST = B
            .comment("Resonance spent by a dodge")
            .defineInRange("dodgeCost", 6.0, 0.0, 1000.0);
    public static final ModConfigSpec.BooleanValue HIT_STOP = B
            .comment("Freeze struck creatures for a few ticks on heavy hits")
            .define("hitStop", true);
    public static final ModConfigSpec.IntValue BREATH_KILLS = B
            .comment("Enemies to defeat in silence (exhausted or burnt out) to awaken Second Breath")
            .defineInRange("breathKills", 5, 1, 1000);
    public static final ModConfigSpec.DoubleValue BREATH_HEALING = B
            .comment("Healing multiplier of Second Breath")
            .defineInRange("breathHealingMultiplier", 1.0, 0.0, 20.0);

    public static final ModConfigSpec.IntValue VOW_DAYS = B
            .comment("How many Minecraft days a vow must be kept")
            .defineInRange("vowDays", 3, 1, 100);

    public static final ModConfigSpec.DoubleValue UNHEARD_SPAWN_RATE = B
            .comment("How often the Unheard appear at night. 0 turns natural spawning off")
            .defineInRange("unheardSpawnRate", 1.0, 0.0, 10.0);
    public static final ModConfigSpec.BooleanValue UNHEARD_HIDDEN = B
            .comment("The Unheard are only a flicker until a warden comes close enough to sense them")
            .define("unheardHidden", true);

    public static final ModConfigSpec.DoubleValue BOSS_HEALTH = B
            .comment("Health multiplier of the Great Promises")
            .defineInRange("bossHealthMultiplier", 1.0, 0.1, 20.0);
    public static final ModConfigSpec.DoubleValue BOSS_DAMAGE = B
            .comment("Damage multiplier of the Great Promises")
            .defineInRange("bossDamageMultiplier", 1.0, 0.0, 20.0);

    public static final ModConfigSpec.DoubleValue BELL_NIGHT_CHANCE = B
            .comment("Chance each dusk that a frightened village loses the voice of its bell (Night Without Bells). 0 turns it off")
            .defineInRange("bellNightChance", 0.25, 0.0, 1.0);

    public static final ModConfigSpec SPEC = B.build();

    private ServerConfig() {}
}
