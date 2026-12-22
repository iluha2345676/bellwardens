package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.ability.Ability;
import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.clay.ClayCoatAbility;
import com.illia.bellwardens.technique.clay.ClayLumpAbility;
import com.illia.bellwardens.technique.clay.KilnAbility;
import com.illia.bellwardens.technique.clay.MakitraAbility;
import com.illia.bellwardens.technique.clay.PottersWheelAbility;
import com.illia.bellwardens.technique.clock.AlarmAbility;
import com.illia.bellwardens.technique.clock.CuckooAbility;
import com.illia.bellwardens.technique.clock.GearAbility;
import com.illia.bellwardens.technique.clock.OilAbility;
import com.illia.bellwardens.technique.clock.PendulumAbility;
import com.illia.bellwardens.technique.glass.BubbleAbility;
import com.illia.bellwardens.technique.glass.LensAbility;
import com.illia.bellwardens.technique.glass.PaneAbility;
import com.illia.bellwardens.technique.glass.ShardFanAbility;
import com.illia.bellwardens.technique.glass.SingingGlassAbility;
import com.illia.bellwardens.technique.hive.CombAbility;
import com.illia.bellwardens.technique.hive.HarvestAbility;
import com.illia.bellwardens.technique.hive.SmokerAbility;
import com.illia.bellwardens.technique.hive.StingAbility;
import com.illia.bellwardens.technique.hive.SwarmingAbility;
import com.illia.bellwardens.technique.knot.CinchAbility;
import com.illia.bellwardens.technique.knot.LassoAbility;
import com.illia.bellwardens.technique.knot.NetAbility;
import com.illia.bellwardens.technique.knot.SwingAbility;
import com.illia.bellwardens.technique.knot.TripLineAbility;
import com.illia.bellwardens.technique.post.ForwardingAbility;
import com.illia.bellwardens.technique.post.LettersAbility;
import com.illia.bellwardens.technique.post.MailboxAbility;
import com.illia.bellwardens.technique.post.ParcelAbility;
import com.illia.bellwardens.technique.post.TubeAbility;
import com.illia.bellwardens.technique.rime.BlizzardAbility;
import com.illia.bellwardens.technique.rime.EavesAbility;
import com.illia.bellwardens.technique.rime.FernAbility;
import com.illia.bellwardens.technique.rime.HoarfrostAbility;
import com.illia.bellwardens.technique.rime.IcebreakerAbility;
import com.illia.bellwardens.technique.rust.BeamAbility;
import com.illia.bellwardens.technique.rust.ConveyorAbility;
import com.illia.bellwardens.technique.rust.CorrosionAbility;
import com.illia.bellwardens.technique.rust.CraneAbility;
import com.illia.bellwardens.technique.rust.MagnetAbility;
import com.illia.bellwardens.technique.tide.AnchorAbility;
import com.illia.bellwardens.technique.tide.DrownedBellAbility;
import com.illia.bellwardens.technique.tide.HeavyStepAbility;
import com.illia.bellwardens.technique.tide.ShallowsAbility;
import com.illia.bellwardens.technique.tide.ShoreWaveAbility;
import com.illia.bellwardens.technique.voiceless.FootstepsAbility;
import com.illia.bellwardens.technique.voiceless.GreatHushAbility;
import com.illia.bellwardens.technique.voiceless.NookAbility;
import com.illia.bellwardens.technique.voiceless.SidestepAbility;
import com.illia.bellwardens.technique.voiceless.WoolBallAbility;
import java.util.Comparator;
import java.util.List;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Реєстр здібностей усіх ладів. */
public final class ModAbilities {
    /** Кількість місць на колесі. */
    public static final int SLOTS = 8;

    public static final DeferredRegister<Ability> ABILITIES =
            DeferredRegister.create(ModRegistries.ABILITY_KEY, Bellwardens.MOD_ID);

    public static final DeferredHolder<Ability, ShoreWaveAbility> SHORE_WAVE =
            ABILITIES.register("shore_wave", () -> new ShoreWaveAbility(0));
    public static final DeferredHolder<Ability, AnchorAbility> ANCHOR =
            ABILITIES.register("anchor", () -> new AnchorAbility(1));
    public static final DeferredHolder<Ability, ShallowsAbility> SHALLOWS =
            ABILITIES.register("shallows", () -> new ShallowsAbility(2));
    public static final DeferredHolder<Ability, HeavyStepAbility> HEAVY_STEP =
            ABILITIES.register("heavy_step", () -> new HeavyStepAbility(3));
    public static final DeferredHolder<Ability, DrownedBellAbility> DROWNED_BELL =
            ABILITIES.register("drowned_bell", () -> new DrownedBellAbility(4));

    public static final DeferredHolder<Ability, ShardFanAbility> SHARD_FAN =
            ABILITIES.register("shard_fan", () -> new ShardFanAbility(0));
    public static final DeferredHolder<Ability, PaneAbility> PANE =
            ABILITIES.register("pane", () -> new PaneAbility(1));
    public static final DeferredHolder<Ability, BubbleAbility> BUBBLE =
            ABILITIES.register("bubble", () -> new BubbleAbility(2));
    public static final DeferredHolder<Ability, LensAbility> LENS =
            ABILITIES.register("lens", () -> new LensAbility(3));
    public static final DeferredHolder<Ability, SingingGlassAbility> SINGING_GLASS =
            ABILITIES.register("singing_glass", () -> new SingingGlassAbility(4));

    public static final DeferredHolder<Ability, ClayLumpAbility> CLAY_LUMP =
            ABILITIES.register("clay_lump", () -> new ClayLumpAbility(0));
    public static final DeferredHolder<Ability, MakitraAbility> MAKITRA =
            ABILITIES.register("makitra", () -> new MakitraAbility(1));
    public static final DeferredHolder<Ability, PottersWheelAbility> POTTERS_WHEEL =
            ABILITIES.register("potters_wheel", () -> new PottersWheelAbility(2));
    public static final DeferredHolder<Ability, ClayCoatAbility> CLAY_COAT =
            ABILITIES.register("clay_coat", () -> new ClayCoatAbility(3));
    public static final DeferredHolder<Ability, KilnAbility> KILN =
            ABILITIES.register("kiln", () -> new KilnAbility(4));

    public static final DeferredHolder<Ability, LassoAbility> LASSO =
            ABILITIES.register("lasso", () -> new LassoAbility(0));
    public static final DeferredHolder<Ability, TripLineAbility> TRIP_LINE =
            ABILITIES.register("trip_line", () -> new TripLineAbility(1));
    public static final DeferredHolder<Ability, SwingAbility> SWING =
            ABILITIES.register("swing", () -> new SwingAbility(2));
    public static final DeferredHolder<Ability, NetAbility> NET =
            ABILITIES.register("net", () -> new NetAbility(3));
    public static final DeferredHolder<Ability, CinchAbility> CINCH =
            ABILITIES.register("cinch", () -> new CinchAbility(4));

    public static final DeferredHolder<Ability, LettersAbility> LETTERS =
            ABILITIES.register("letters", () -> new LettersAbility(0));
    public static final DeferredHolder<Ability, MailboxAbility> MAILBOX =
            ABILITIES.register("mailbox", () -> new MailboxAbility(1));
    public static final DeferredHolder<Ability, TubeAbility> TUBE =
            ABILITIES.register("tube", () -> new TubeAbility(2));
    public static final DeferredHolder<Ability, ParcelAbility> PARCEL =
            ABILITIES.register("parcel", () -> new ParcelAbility(3));
    public static final DeferredHolder<Ability, ForwardingAbility> FORWARDING =
            ABILITIES.register("forwarding", () -> new ForwardingAbility(4));

    public static final DeferredHolder<Ability, GearAbility> GEAR =
            ABILITIES.register("gear", () -> new GearAbility(0));
    public static final DeferredHolder<Ability, PendulumAbility> PENDULUM =
            ABILITIES.register("pendulum", () -> new PendulumAbility(1));
    public static final DeferredHolder<Ability, OilAbility> OIL =
            ABILITIES.register("oil", () -> new OilAbility(2));
    public static final DeferredHolder<Ability, CuckooAbility> CUCKOO =
            ABILITIES.register("cuckoo", () -> new CuckooAbility(3));
    public static final DeferredHolder<Ability, AlarmAbility> ALARM =
            ABILITIES.register("alarm", () -> new AlarmAbility(4));

    public static final DeferredHolder<Ability, StingAbility> STING =
            ABILITIES.register("sting", () -> new StingAbility(0));
    public static final DeferredHolder<Ability, SmokerAbility> SMOKER =
            ABILITIES.register("smoker", () -> new SmokerAbility(1));
    public static final DeferredHolder<Ability, CombAbility> COMB =
            ABILITIES.register("comb", () -> new CombAbility(2));
    public static final DeferredHolder<Ability, HarvestAbility> HARVEST =
            ABILITIES.register("harvest", () -> new HarvestAbility(3));
    public static final DeferredHolder<Ability, SwarmingAbility> SWARMING =
            ABILITIES.register("swarming", () -> new SwarmingAbility(4));

    public static final DeferredHolder<Ability, FernAbility> FERN =
            ABILITIES.register("fern", () -> new FernAbility(0));
    public static final DeferredHolder<Ability, EavesAbility> EAVES =
            ABILITIES.register("eaves", () -> new EavesAbility(1));
    public static final DeferredHolder<Ability, HoarfrostAbility> HOARFROST =
            ABILITIES.register("hoarfrost", () -> new HoarfrostAbility(2));
    public static final DeferredHolder<Ability, BlizzardAbility> BLIZZARD =
            ABILITIES.register("blizzard", () -> new BlizzardAbility(3));
    public static final DeferredHolder<Ability, IcebreakerAbility> ICEBREAKER =
            ABILITIES.register("icebreaker", () -> new IcebreakerAbility(4));

    public static final DeferredHolder<Ability, MagnetAbility> MAGNET =
            ABILITIES.register("magnet", () -> new MagnetAbility(0));
    public static final DeferredHolder<Ability, BeamAbility> BEAM =
            ABILITIES.register("beam", () -> new BeamAbility(1));
    public static final DeferredHolder<Ability, CorrosionAbility> CORROSION =
            ABILITIES.register("corrosion", () -> new CorrosionAbility(2));
    public static final DeferredHolder<Ability, ConveyorAbility> CONVEYOR =
            ABILITIES.register("conveyor", () -> new ConveyorAbility(3));
    public static final DeferredHolder<Ability, CraneAbility> CRANE =
            ABILITIES.register("crane", () -> new CraneAbility(4));

    public static final DeferredHolder<Ability, WoolBallAbility> WOOL_BALL =
            ABILITIES.register("wool_ball", () -> new WoolBallAbility(0));
    public static final DeferredHolder<Ability, FootstepsAbility> FOOTSTEPS =
            ABILITIES.register("footsteps", () -> new FootstepsAbility(1));
    public static final DeferredHolder<Ability, NookAbility> NOOK =
            ABILITIES.register("nook", () -> new NookAbility(2));
    public static final DeferredHolder<Ability, SidestepAbility> SIDESTEP =
            ABILITIES.register("sidestep", () -> new SidestepAbility(3));
    public static final DeferredHolder<Ability, GreatHushAbility> GREAT_HUSH =
            ABILITIES.register("great_hush", () -> new GreatHushAbility(4));

    private ModAbilities() {}

    public static List<Ability> of(Attunement attunement) {
        return ModRegistries.ABILITIES.stream()
                .filter(ability -> ability.attunement() == attunement)
                .sorted(Comparator.comparingInt(Ability::slot))
                .toList();
    }

    /** Здібність на вказаному місці колеса або null. */
    public static Ability find(Attunement attunement, int slot) {
        for (Ability ability : ModRegistries.ABILITIES) {
            if (ability.attunement() == attunement && ability.slot() == slot) {
                return ability;
            }
        }
        return null;
    }
}
