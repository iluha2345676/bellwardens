package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.entity.boss.ClassroomEntity;
import com.illia.bellwardens.entity.boss.FairEntity;
import com.illia.bellwardens.entity.boss.FairTentEntity;
import com.illia.bellwardens.entity.boss.FieldWatchEntity;
import com.illia.bellwardens.entity.boss.GreatPromise;
import com.illia.bellwardens.entity.boss.PromiseKind;
import com.illia.bellwardens.entity.boss.SilentEntity;
import com.illia.bellwardens.entity.boss.SwitchmanEntity;
import com.illia.bellwardens.entity.construct.AlarmClockEntity;
import com.illia.bellwardens.entity.construct.BakedShellEntity;
import com.illia.bellwardens.entity.construct.CapsuleEntity;
import com.illia.bellwardens.entity.construct.KilnEntity;
import com.illia.bellwardens.entity.construct.MailboxEntity;
import com.illia.bellwardens.entity.construct.MakitraEntity;
import com.illia.bellwardens.entity.expanse.AddressedLetterEntity;
import com.illia.bellwardens.entity.expanse.ExpanseShellEntity;
import com.illia.bellwardens.entity.expanse.LightRayEntity;
import com.illia.bellwardens.entity.expanse.SmallCircleEntity;
import com.illia.bellwardens.entity.expanse.SortingBoxEntity;
import com.illia.bellwardens.entity.expanse.WindowEntity;
import com.illia.bellwardens.entity.folk.BundleEntity;
import com.illia.bellwardens.entity.folk.FolkEntity;
import com.illia.bellwardens.entity.folk.FolkKind;
import com.illia.bellwardens.entity.folk.MuffledBellEntity;
import com.illia.bellwardens.entity.folk.StrayEntity;
import com.illia.bellwardens.entity.projectile.AnchorEntity;
import com.illia.bellwardens.entity.projectile.BeamEntity;
import com.illia.bellwardens.entity.projectile.BeeBallEntity;
import com.illia.bellwardens.entity.projectile.BeeEntity;
import com.illia.bellwardens.entity.projectile.BlizzardEntity;
import com.illia.bellwardens.entity.projectile.BubbleEntity;
import com.illia.bellwardens.entity.projectile.ClayLumpEntity;
import com.illia.bellwardens.entity.projectile.ConveyorEntity;
import com.illia.bellwardens.entity.projectile.CraneEntity;
import com.illia.bellwardens.entity.projectile.CuckooEntity;
import com.illia.bellwardens.entity.projectile.DrownedBellEntity;
import com.illia.bellwardens.entity.projectile.EavesEntity;
import com.illia.bellwardens.entity.projectile.FernEntity;
import com.illia.bellwardens.entity.projectile.FootstepsEntity;
import com.illia.bellwardens.entity.projectile.FrostPatchEntity;
import com.illia.bellwardens.entity.projectile.GearEntity;
import com.illia.bellwardens.entity.projectile.GreatHushEntity;
import com.illia.bellwardens.entity.projectile.HungLanternEntity;
import com.illia.bellwardens.entity.projectile.IcicleEntity;
import com.illia.bellwardens.entity.projectile.KnotEntity;
import com.illia.bellwardens.entity.projectile.LassoEntity;
import com.illia.bellwardens.entity.projectile.LensEntity;
import com.illia.bellwardens.entity.projectile.LetterEntity;
import com.illia.bellwardens.entity.projectile.MagnetEntity;
import com.illia.bellwardens.entity.projectile.NetEntity;
import com.illia.bellwardens.entity.projectile.NookEntity;
import com.illia.bellwardens.entity.projectile.PaneEntity;
import com.illia.bellwardens.entity.projectile.ParcelEntity;
import com.illia.bellwardens.entity.projectile.PendulumEntity;
import com.illia.bellwardens.entity.projectile.PlotEntity;
import com.illia.bellwardens.entity.projectile.PottersWheelEntity;
import com.illia.bellwardens.entity.projectile.ShallowsEntity;
import com.illia.bellwardens.entity.projectile.ShardEntity;
import com.illia.bellwardens.entity.projectile.ShoreWaveEntity;
import com.illia.bellwardens.entity.projectile.SmokeCloudEntity;
import com.illia.bellwardens.entity.projectile.StampEntity;
import com.illia.bellwardens.entity.projectile.SwarmEntity;
import com.illia.bellwardens.entity.projectile.SwingRopeEntity;
import com.illia.bellwardens.entity.projectile.TripLineEntity;
import com.illia.bellwardens.entity.projectile.WoolBallEntity;
import com.illia.bellwardens.entity.unheard.AccordionEntity;
import com.illia.bellwardens.entity.unheard.BridgeEntity;
import com.illia.bellwardens.entity.unheard.BrokenWordEntity;
import com.illia.bellwardens.entity.unheard.CarouselHorseEntity;
import com.illia.bellwardens.entity.unheard.ChoirEntity;
import com.illia.bellwardens.entity.unheard.InkwellEntity;
import com.illia.bellwardens.entity.unheard.KettleEntity;
import com.illia.bellwardens.entity.unheard.KeyEntity;
import com.illia.bellwardens.entity.unheard.KiteEntity;
import com.illia.bellwardens.entity.unheard.LighthouseEntity;
import com.illia.bellwardens.entity.unheard.LongTableEntity;
import com.illia.bellwardens.entity.unheard.MatchEntity;
import com.illia.bellwardens.entity.unheard.MittenEntity;
import com.illia.bellwardens.entity.unheard.RockingChairEntity;
import com.illia.bellwardens.entity.unheard.Unheard;
import com.illia.bellwardens.entity.unheard.UnheardKind;
import com.illia.bellwardens.entity.unheard.UnheardRank;
import com.illia.bellwardens.entity.unheard.UnheardShot;
import com.illia.bellwardens.entity.unheard.WardrobeEntity;
import com.illia.bellwardens.entity.unheard.WindmillEntity;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Реєстр сутностей. Сутності здібностей живуть кілька секунд, тому у світ не записуються. */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Bellwardens.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<ShoreWaveEntity>> SHORE_WAVE =
            effect("shore_wave", ShoreWaveEntity::new, 3f, 2f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<AnchorEntity>> ANCHOR =
            effect("anchor", AnchorEntity::new, 0.6f, 0.6f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<ShallowsEntity>> SHALLOWS =
            effect("shallows", ShallowsEntity::new, 6f, 0.5f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<DrownedBellEntity>> DROWNED_BELL =
            effect("drowned_bell", DrownedBellEntity::new, 2.5f, 3.5f, 20);

    public static final DeferredHolder<EntityType<?>, EntityType<ExpanseShellEntity>> EXPANSE_SHELL =
            effect("expanse_shell", ExpanseShellEntity::new, 2.6f, 3.4f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<SmallCircleEntity>> SMALL_CIRCLE =
            effect("small_circle", SmallCircleEntity::new, 5f, 0.5f, 20);

    public static final DeferredHolder<EntityType<?>, EntityType<ShardEntity>> SHARD =
            effect("shard", ShardEntity::new, 0.3f, 0.3f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<PaneEntity>> PANE =
            effect("pane", PaneEntity::new, 2.4f, 2.8f, 10);
    public static final DeferredHolder<EntityType<?>, EntityType<BubbleEntity>> BUBBLE =
            effect("bubble", BubbleEntity::new, 1.4f, 1.4f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<LensEntity>> LENS =
            effect("lens", LensEntity::new, 1.5f, 0.5f, 2);
    public static final DeferredHolder<EntityType<?>, EntityType<ClayLumpEntity>> CLAY_LUMP =
            effect("clay_lump", ClayLumpEntity::new, 0.5f, 0.5f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<PottersWheelEntity>> POTTERS_WHEEL =
            effect("potters_wheel", PottersWheelEntity::new, 6f, 0.5f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<KilnEntity>> KILN =
            effect("kiln", KilnEntity::new, 2.4f, 2.6f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<BakedShellEntity>> BAKED_SHELL =
            effect("baked_shell", BakedShellEntity::new, 1f, 2f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<WindowEntity>> WINDOW =
            effect("window", WindowEntity::new, 2.2f, 4.4f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<LightRayEntity>> LIGHT_RAY =
            effect("light_ray", LightRayEntity::new, 1f, 1f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<LassoEntity>> LASSO =
            effect("lasso", LassoEntity::new, 0.5f, 0.5f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<TripLineEntity>> TRIP_LINE =
            effect("trip_line", TripLineEntity::new, 0.5f, 0.5f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<SwingRopeEntity>> SWING_ROPE =
            effect("swing_rope", SwingRopeEntity::new, 0.5f, 0.5f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<NetEntity>> NET =
            effect("net", NetEntity::new, 1f, 0.6f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<KnotEntity>> KNOT =
            effect("knot", KnotEntity::new, 0.6f, 0.6f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<StampEntity>> STAMP =
            effect("stamp", StampEntity::new, 0.5f, 0.5f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<LetterEntity>> LETTER =
            effect("letter", LetterEntity::new, 0.4f, 0.3f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<ParcelEntity>> PARCEL =
            effect("parcel", ParcelEntity::new, 0.9f, 0.9f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<MailboxEntity>> MAILBOX =
            effect("mailbox", MailboxEntity::new, 0.9f, 1.9f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<CapsuleEntity>> CAPSULE =
            effect("capsule", CapsuleEntity::new, 1.2f, 1.6f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<SortingBoxEntity>> SORTING_BOX =
            effect("sorting_box", SortingBoxEntity::new, 1.6f, 3.2f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<AddressedLetterEntity>> ADDRESSED_LETTER =
            effect("addressed_letter", AddressedLetterEntity::new, 1f, 1f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<GearEntity>> GEAR =
            effect("gear", GearEntity::new, 1.5f, 1.5f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<PendulumEntity>> PENDULUM =
            effect("pendulum", PendulumEntity::new, 2f, 4.6f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<CuckooEntity>> CUCKOO =
            effect("cuckoo", CuckooEntity::new, 0.6f, 0.6f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<AlarmClockEntity>> ALARM_CLOCK =
            effect("alarm_clock", AlarmClockEntity::new, 0.8f, 1.1f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<SwarmEntity>> SWARM =
            effect("swarm", SwarmEntity::new, 1f, 1f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<BeeEntity>> BEE =
            effect("bee", BeeEntity::new, 0.3f, 0.3f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<SmokeCloudEntity>> SMOKE_CLOUD =
            effect("smoke_cloud", SmokeCloudEntity::new, 1f, 1f, 5);
    public static final DeferredHolder<EntityType<?>, EntityType<BeeBallEntity>> BEE_BALL =
            effect("bee_ball", BeeBallEntity::new, 1f, 1f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<FrostPatchEntity>> FROST_PATCH =
            effect("frost_patch", FrostPatchEntity::new, 2f, 0.2f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<FernEntity>> FERN =
            effect("fern", FernEntity::new, 0.3f, 0.3f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<EavesEntity>> EAVES =
            effect("eaves", EavesEntity::new, 1f, 0.6f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<IcicleEntity>> ICICLE =
            effect("icicle", IcicleEntity::new, 0.4f, 1f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<BlizzardEntity>> BLIZZARD =
            effect("blizzard", BlizzardEntity::new, 1f, 3.6f, 2);
    public static final DeferredHolder<EntityType<?>, EntityType<MagnetEntity>> MAGNET =
            effect("magnet", MagnetEntity::new, 0.8f, 0.8f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<BeamEntity>> BEAM =
            effect("beam", BeamEntity::new, 1f, 1.1f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<ConveyorEntity>> CONVEYOR =
            effect("conveyor", ConveyorEntity::new, 1f, 0.3f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<CraneEntity>> CRANE =
            effect("crane", CraneEntity::new, 0.8f, 0.8f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<WoolBallEntity>> WOOL_BALL =
            effect("wool_ball", WoolBallEntity::new, 0.6f, 0.6f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<FootstepsEntity>> FOOTSTEPS =
            effect("footsteps", FootstepsEntity::new, 0.6f, 0.4f, 1);
    public static final DeferredHolder<EntityType<?>, EntityType<NookEntity>> NOOK =
            effect("nook", NookEntity::new, 8f, 3f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<GreatHushEntity>> GREAT_HUSH =
            effect("great_hush", GreatHushEntity::new, 4f, 2f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<HungLanternEntity>> HUNG_LANTERN =
            effect("hung_lantern", HungLanternEntity::new, 0.5f, 2f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<PlotEntity>> PLOT =
            effect("plot", PlotEntity::new, 8f, 1f, 20);
    public static final DeferredHolder<EntityType<?>, EntityType<BrokenWordEntity>> BROKEN_WORD =
            ENTITIES.register("broken_word", () -> EntityType.Builder.of(BrokenWordEntity::new, MobCategory.MISC)
                    .sized(0.8f, 2.1f).eyeHeight(1.7f).clientTrackingRange(8).noSave().noSummon().build("broken_word"));
    public static final DeferredHolder<EntityType<?>, EntityType<MakitraEntity>> MAKITRA =
            ENTITIES.register("makitra", () -> EntityType.Builder.of(MakitraEntity::new, MobCategory.MISC)
                    .sized(1.1f, 1.3f).eyeHeight(1).clientTrackingRange(8).noSave().noSummon().fireImmune().build("makitra"));
    public static final DeferredHolder<EntityType<?>, EntityType<UnheardShot>> UNHEARD_SHOT = ENTITIES.register("unheard_shot",
            () -> EntityType.Builder.<UnheardShot>of(UnheardShot::new, MobCategory.MISC).sized(0.4f, 0.4f).clientTrackingRange(6).updateInterval(5).noSave().build("unheard_shot"));
    /** Усі п'ятнадцять Нечутих за видом. */
    public static final Map<UnheardKind, DeferredHolder<EntityType<?>, EntityType<? extends Unheard>>> UNHEARD = unheard();

    /** П'ять великих обіцянок. */
    public static final Map<PromiseKind, DeferredHolder<EntityType<?>, EntityType<? extends GreatPromise>>> PROMISES = promises();
    public static final DeferredHolder<EntityType<?>, EntityType<FairTentEntity>> FAIR_TENT = ENTITIES.register("fair_tent",
            () -> EntityType.Builder.<FairTentEntity>of(FairTentEntity::new, MobCategory.MISC).sized(2.4f, 3).clientTrackingRange(8)
                    .updateInterval(1).noSave().noSummon().fireImmune().build("fair_tent"));

    /** Люди, з якими можна поговорити. */
    public static final Map<FolkKind, DeferredHolder<EntityType<?>, EntityType<FolkEntity>>> FOLK = folk();
    public static final DeferredHolder<EntityType<?>, EntityType<StrayEntity>> STRAY = ENTITIES.register("stray",
            () -> EntityType.Builder.<StrayEntity>of(StrayEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.6f).clientTrackingRange(8).build("stray"));
    public static final DeferredHolder<EntityType<?>, EntityType<MuffledBellEntity>> MUFFLED_BELL = ENTITIES.register("muffled_bell",
            () -> EntityType.Builder.<MuffledBellEntity>of(MuffledBellEntity::new, MobCategory.MISC).sized(1.3f, 2.1f).clientTrackingRange(8).fireImmune().build("muffled_bell"));
    public static final DeferredHolder<EntityType<?>, EntityType<BundleEntity>> BUNDLE = ENTITIES.register("bundle",
            () -> EntityType.Builder.<BundleEntity>of(BundleEntity::new, MobCategory.MISC).sized(0.9f, 0.8f).clientTrackingRange(6).fireImmune().build("bundle"));

    private ModEntities() {}

    private static Map<FolkKind, DeferredHolder<EntityType<?>, EntityType<FolkEntity>>> folk() {
        Map<FolkKind, DeferredHolder<EntityType<?>, EntityType<FolkEntity>>> result = new EnumMap<>(FolkKind.class);
        for (FolkKind kind : FolkKind.values()) {
            String name = kind.getSerializedName();
            result.put(kind, ENTITIES.register(name, () -> EntityType.Builder.<FolkEntity>of((type, level) -> new FolkEntity(type, level, kind), MobCategory.MISC)
                    .sized(0.7f, 1.9f).eyeHeight(1.65f).clientTrackingRange(8).build(name)));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Map<PromiseKind, DeferredHolder<EntityType<?>, EntityType<? extends GreatPromise>>> promises() {
        Map<PromiseKind, DeferredHolder<EntityType<?>, EntityType<? extends GreatPromise>>> result = new EnumMap<>(PromiseKind.class);
        for (PromiseKind kind : PromiseKind.values()) {
            String name = kind.getSerializedName();
            result.put(kind, ENTITIES.register(name, () -> EntityType.Builder.<GreatPromise>of((type, level) -> create(kind, type, level), MobCategory.MONSTER)
                    .sized(kind.width(), kind.height()).clientTrackingRange(12).fireImmune().build(name)));
        }
        return Collections.unmodifiableMap(result);
    }

    private static GreatPromise create(PromiseKind kind, EntityType<GreatPromise> type, Level level) {
        return switch (kind) {
            case FIELD_WATCH -> new FieldWatchEntity(type, level);
            case FAIR -> new FairEntity(type, level);
            case CLASSROOM -> new ClassroomEntity(type, level);
            case SWITCHMAN -> new SwitchmanEntity(type, level);
            case SILENT -> new SilentEntity(type, level);
        };
    }


    private static Map<UnheardKind, DeferredHolder<EntityType<?>, EntityType<? extends Unheard>>> unheard() {
        Map<UnheardKind, DeferredHolder<EntityType<?>, EntityType<? extends Unheard>>> result = new EnumMap<>(UnheardKind.class);
        for (UnheardKind kind : UnheardKind.values()) {
            String name = kind.getSerializedName();
            result.put(kind, ENTITIES.register(name, () -> EntityType.Builder.<Unheard>of((type, level) -> create(kind, type, level), MobCategory.MONSTER)
                    .sized(kind.width(), kind.height()).clientTrackingRange(kind.rank() == UnheardRank.DEEP ? 10 : 8).build(name)));
        }
        return Collections.unmodifiableMap(result);
    }

    private static Unheard create(UnheardKind kind, EntityType<Unheard> type, Level level) {
        return switch (kind) {
            case MATCH -> new MatchEntity(type, level);
            case MITTEN -> new MittenEntity(type, level);
            case KEY -> new KeyEntity(type, level);
            case INKWELL -> new InkwellEntity(type, level);
            case ROCKING_CHAIR -> new RockingChairEntity(type, level);
            case KITE -> new KiteEntity(type, level);
            case CAROUSEL_HORSE -> new CarouselHorseEntity(type, level);
            case KETTLE -> new KettleEntity(type, level);
            case WARDROBE -> new WardrobeEntity(type, level);
            case LIGHTHOUSE -> new LighthouseEntity(type, level);
            case ACCORDION -> new AccordionEntity(type, level);
            case WINDMILL -> new WindmillEntity(type, level);
            case BRIDGE -> new BridgeEntity(type, level);
            case CHOIR -> new ChoirEntity(type, level);
            case LONG_TABLE -> new LongTableEntity(type, level);
        };
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(MAKITRA.get(), MakitraEntity.attributes().build());
        event.put(BROKEN_WORD.get(), BrokenWordEntity.attributes().build());
        UNHEARD.forEach((kind, type) -> event.put(type.get(), kind.attributes().build()));
        FOLK.forEach((kind, type) -> event.put(type.get(), FolkEntity.attributes().build()));
        event.put(STRAY.get(), StrayEntity.attributes().build());
        PROMISES.forEach((kind, type) -> event.put(type.get(), kind.attributes().build()));
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> effect(
            String name, EntityType.EntityFactory<T> factory, float width, float height, int updateInterval) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(width, height)
                .clientTrackingRange(8)
                .updateInterval(updateInterval)
                .noSave()
                .noSummon()
                .fireImmune()
                .build(name));
    }
}
