package com.illia.bellwardens.client.render;

import com.illia.bellwardens.client.aura.PalmRings;
import com.illia.bellwardens.client.expanse.ExpanseSky;
import com.illia.bellwardens.client.expanse.ExpanseTravelScreen;
import com.illia.bellwardens.client.particle.DropletParticle;
import com.illia.bellwardens.client.particle.RingParticle;
import com.illia.bellwardens.expanse.ExpanseDimension;
import com.illia.bellwardens.registry.ModEntities;
import com.illia.bellwardens.registry.ModParticles;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Пов'язує сутності й частинки з тим, як вони малюються. */
public final class ClientRenderers {
    private ClientRenderers() {}

    public static void registerEntities(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SHORE_WAVE.get(), ShoreWaveRenderer::new);
        event.registerEntityRenderer(ModEntities.ANCHOR.get(), AnchorRenderer::new);
        event.registerEntityRenderer(ModEntities.SHALLOWS.get(), ShallowsRenderer::new);
        event.registerEntityRenderer(ModEntities.DROWNED_BELL.get(), DrownedBellRenderer::new);
        event.registerEntityRenderer(ModEntities.SHARD.get(), ShardRenderer::new);
        event.registerEntityRenderer(ModEntities.PANE.get(), PaneRenderer::new);
        event.registerEntityRenderer(ModEntities.BUBBLE.get(), BubbleRenderer::new);
        event.registerEntityRenderer(ModEntities.LENS.get(), LensRenderer::new);
        event.registerEntityRenderer(ModEntities.CLAY_LUMP.get(), ClayLumpRenderer::new);
        event.registerEntityRenderer(ModEntities.POTTERS_WHEEL.get(), PottersWheelRenderer::new);
        event.registerEntityRenderer(ModEntities.KILN.get(), KilnRenderer::new);
        event.registerEntityRenderer(ModEntities.MAKITRA.get(), MakitraRenderer::new);
        event.registerEntityRenderer(ModEntities.BAKED_SHELL.get(), BakedShellRenderer::new);
        event.registerEntityRenderer(ModEntities.WINDOW.get(), WindowRenderer::new);
        event.registerEntityRenderer(ModEntities.LIGHT_RAY.get(), LightRayRenderer::new);
        event.registerEntityRenderer(ModEntities.LASSO.get(), LassoRenderer::new);
        event.registerEntityRenderer(ModEntities.TRIP_LINE.get(), TripLineRenderer::new);
        event.registerEntityRenderer(ModEntities.SWING_ROPE.get(), SwingRopeRenderer::new);
        event.registerEntityRenderer(ModEntities.NET.get(), NetRenderer::new);
        event.registerEntityRenderer(ModEntities.KNOT.get(), KnotRenderer::new);
        event.registerEntityRenderer(ModEntities.STAMP.get(), StampRenderer::new);
        event.registerEntityRenderer(ModEntities.LETTER.get(), context -> new LetterRenderer<>(context, 1));
        event.registerEntityRenderer(ModEntities.ADDRESSED_LETTER.get(), context -> new LetterRenderer<>(context, 2.6f));
        event.registerEntityRenderer(ModEntities.PARCEL.get(), ParcelRenderer::new);
        event.registerEntityRenderer(ModEntities.CAPSULE.get(), CapsuleRenderer::new);
        event.registerEntityRenderer(ModEntities.MAILBOX.get(), context -> new MailboxRenderer<>(context, 1.1f));
        event.registerEntityRenderer(ModEntities.SORTING_BOX.get(), context -> new MailboxRenderer<>(context, 2));
        event.registerEntityRenderer(ModEntities.GEAR.get(), GearRenderer::new);
        event.registerEntityRenderer(ModEntities.PENDULUM.get(), PendulumRenderer::new);
        event.registerEntityRenderer(ModEntities.CUCKOO.get(), CuckooRenderer::new);
        event.registerEntityRenderer(ModEntities.ALARM_CLOCK.get(), AlarmClockRenderer::new);
        event.registerEntityRenderer(ModEntities.SWARM.get(), SwarmRenderer::new);
        event.registerEntityRenderer(ModEntities.BEE.get(), BeeRenderer::new);
        event.registerEntityRenderer(ModEntities.SMOKE_CLOUD.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.BEE_BALL.get(), BeeBallRenderer::new);
        event.registerEntityRenderer(ModEntities.FROST_PATCH.get(), FrostPatchRenderer::new);
        event.registerEntityRenderer(ModEntities.FERN.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.EAVES.get(), EavesRenderer::new);
        event.registerEntityRenderer(ModEntities.ICICLE.get(), IcicleRenderer::new);
        event.registerEntityRenderer(ModEntities.BLIZZARD.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.MAGNET.get(), MagnetRenderer::new);
        event.registerEntityRenderer(ModEntities.BEAM.get(), BeamRenderer::new);
        event.registerEntityRenderer(ModEntities.CONVEYOR.get(), ConveyorRenderer::new);
        event.registerEntityRenderer(ModEntities.CRANE.get(), CraneRenderer::new);
        event.registerEntityRenderer(ModEntities.WOOL_BALL.get(), WoolBallRenderer::new);
        event.registerEntityRenderer(ModEntities.FOOTSTEPS.get(), FootstepsRenderer::new);
        event.registerEntityRenderer(ModEntities.NOOK.get(), NookRenderer::new);
        event.registerEntityRenderer(ModEntities.GREAT_HUSH.get(), GreatHushRenderer::new);
        event.registerEntityRenderer(ModEntities.BROKEN_WORD.get(), BrokenWordRenderer::new);
        ModEntities.UNHEARD.forEach((kind, type) -> event.registerEntityRenderer(type.get(), context -> new UnheardRenderer(context, kind)));
        ModEntities.PROMISES.forEach((kind, type) -> event.registerEntityRenderer(type.get(), context -> new PromiseRenderer(context, kind)));
        event.registerEntityRenderer(ModEntities.FAIR_TENT.get(), FairTentRenderer::new);
        event.registerEntityRenderer(ModEntities.UNHEARD_SHOT.get(), context -> new ThrownItemRenderer<>(context, 1.3f, false));
        ModEntities.FOLK.forEach((kind, type) -> event.registerEntityRenderer(type.get(), context -> new FolkRenderer(context, kind)));
        event.registerEntityRenderer(ModEntities.STRAY.get(), StrayRenderer::new);
        event.registerEntityRenderer(ModEntities.MUFFLED_BELL.get(), context -> new ZonePropRenderer<>(context, "muffled_bell"));
        event.registerEntityRenderer(ModEntities.BUNDLE.get(), context -> new ZonePropRenderer<>(context, "bundle"));
        event.registerEntityRenderer(ModEntities.HUNG_LANTERN.get(), HungLanternRenderer::new);
        event.registerEntityRenderer(ModEntities.PLOT.get(), PlotRenderer::new);
        event.registerEntityRenderer(ModEntities.EXPANSE_SHELL.get(), ExpanseShellRenderer::new);
        event.registerEntityRenderer(ModEntities.SMALL_CIRCLE.get(), SmallCircleRenderer::new);
    }

    /** Кола навколо долонь малюються на обох моделях гравця: зі звичайними й тонкими руками. */
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new PalmRings.Layer(renderer));
            }
        }
    }

    public static void registerSky(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ExpanseDimension.KEY.location(), new ExpanseSky());
    }

    public static void registerTravelScreens(RegisterDimensionTransitionScreenEvent event) {
        event.registerIncomingEffect(ExpanseDimension.KEY, ExpanseTravelScreen::new);
        event.registerOutgoingEffect(ExpanseDimension.KEY, ExpanseTravelScreen::new);
    }

    public static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.LINT.get(), sprites -> new DropletParticle.Provider(sprites, 0.03f, 40));
        event.registerSpriteSet(ModParticles.DROPLET.get(), sprites -> new DropletParticle.Provider(sprites, -0.02f, 24));
        event.registerSpriteSet(ModParticles.FOAM.get(), sprites -> new DropletParticle.Provider(sprites, 0.6f, 18));
        event.registerSpriteSet(ModParticles.NOTCH.get(), sprites -> new DropletParticle.Provider(sprites, 0.45f, 16));
        event.registerSpriteSet(ModParticles.SHARD.get(), sprites -> new DropletParticle.Provider(sprites, 0.8f, 16));
        event.registerSpriteSet(ModParticles.CLAY.get(), sprites -> new DropletParticle.Provider(sprites, 0.9f, 18));
        event.registerSpriteSet(ModParticles.POTSHERD.get(), sprites -> new DropletParticle.Provider(sprites, 1, 22));
        event.registerSpriteSet(ModParticles.EMBER.get(), sprites -> new DropletParticle.Provider(sprites, -0.06f, 26));
        event.registerSpriteSet(ModParticles.THREAD.get(), sprites -> new DropletParticle.Provider(sprites, 0.18f, 26));
        event.registerSpriteSet(ModParticles.PAPER.get(), sprites -> new DropletParticle.Provider(sprites, 0.1f, 40));
        event.registerSpriteSet(ModParticles.COG.get(), sprites -> new DropletParticle.Provider(sprites, 0.8f, 20));
        event.registerSpriteSet(ModParticles.WAX.get(), sprites -> new DropletParticle.Provider(sprites, 0.5f, 22));
        event.registerSpriteSet(ModParticles.POLLEN.get(), sprites -> new DropletParticle.Provider(sprites, -0.01f, 30));
        event.registerSpriteSet(ModParticles.FLAKE.get(), sprites -> new DropletParticle.Provider(sprites, 0.04f, 34));
        event.registerSpriteSet(ModParticles.RUST.get(), sprites -> new DropletParticle.Provider(sprites, 0.25f, 26));
        event.registerSpriteSet(ModParticles.RING.get(), RingParticle.Provider::new);
    }
}
