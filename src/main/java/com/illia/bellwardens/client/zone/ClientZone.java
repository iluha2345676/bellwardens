package com.illia.bellwardens.client.zone;

import com.illia.bellwardens.client.boss.BossTitle;
import com.illia.bellwardens.network.WorldTitlePayload;
import com.illia.bellwardens.network.ZoneStatePayload;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Що клієнт знає про найближчу тишу: де вона, як глибоко в ній гравець і скільки назбиралося гомону. */
public final class ClientZone {
    private static final int EDGE = 7;
    private static ZoneStatePayload state;
    private static float radius;
    private static float presence;
    private static float depth;
    private static float noise;

    private ClientZone() {}

    public static void accept(ZoneStatePayload next) {
        if (next != null && (state == null || !state.center().equals(next.center()))) {
            radius = next.radius();
            presence = 0;
        }
        if (next != null) {
            state = next;
        }
        alive = next != null;
    }

    /** Чи сервер досі каже, що тиша є. Після цього туман ще трохи розходиться. */
    private static boolean alive;

    public static void showTitle(WorldTitlePayload.Kind kind) {
        String name = kind.name().toLowerCase(Locale.ROOT);
        BossTitle.show(Component.translatable("title.bellwardens." + name), Component.translatable("title.bellwardens." + name + ".line"),
                kind == WorldTitlePayload.Kind.NIGHT ? 0x9FC0E0 : kind == WorldTitlePayload.Kind.NIGHT_WON ? 0xF0B04E : 0x8A8FA0);
    }

    public static void tick(Minecraft minecraft) {
        if (state != null) {
            presence = Mth.clamp(presence + (alive ? 0.03f : -0.02f), 0, 1);
            radius = Mth.lerp(0.05f, radius, state.radius());
            noise = Mth.lerp(0.25f, noise, state.noise());
            float wanted = alive ? Mth.clamp((radius - distance(minecraft.player.position())) / EDGE, 0, 1) : 0;
            depth = Mth.lerp(0.08f, depth, wanted);
            if (!alive && presence <= 0) {
                clear();
            }
        }
        ZoneAmbience.update(minecraft);
    }

    /** Відстань від середини тиші без огляду на висоту. */
    static float distance(Vec3 point) {
        return (float) Math.hypot(point.x - state.center().getX() - 0.5, point.z - state.center().getZ() - 0.5);
    }

    /** Стан тиші або null, якщо її поруч немає. */
    public static ZoneStatePayload state() {
        return state;
    }

    static float radius() {
        return radius;
    }

    static float presence() {
        return presence;
    }

    /** Від 0 за межею до 1 у глибині. */
    public static float depth() {
        return state == null ? 0 : depth;
    }

    static float noise() {
        return noise;
    }

    /** Чи стоїть гравець у тиші. */
    public static boolean isInside() {
        return depth() > 0.15f;
    }

    /** Чи мовчить дзвін у цій точці: під час ночі його голос сховано. */
    public static boolean isMuteBell(Vec3 place) {
        return state != null && alive && state.isNight() && state.freed() < state.bells() && place.distanceToSqr(Vec3.atCenterOf(state.center())) < 9;
    }

    // --- Туман ---

    public static void setupFog(ViewportEvent.RenderFog event) {
        if (depth() > 0.02f && event.getType() == FogType.NONE) {
            event.setNearPlaneDistance(Mth.lerp(depth, event.getNearPlaneDistance(), 5));
            event.setFarPlaneDistance(Mth.lerp(depth, Math.min(event.getFarPlaneDistance(), 110), 46));
            event.setCanceled(true);
        }
    }

    /** Туман тут світлий і вовняний: тиша не темрява, у ній просто нічого не чути. */
    public static void tintFog(ViewportEvent.ComputeFogColor event) {
        float share = depth() * 0.85f;
        if (share > 0.02f && Minecraft.getInstance().level != null) {
            float light = light();
            event.setRed(Mth.lerp(share, event.getRed(), 0.83f * light));
            event.setGreen(Mth.lerp(share, event.getGreen(), 0.87f * light));
            event.setBlue(Mth.lerp(share, event.getBlue(), 0.88f * light));
        }
    }

    /** Удень туман білий, уночі сизий, але ніколи не чорний. */
    static float light() {
        return 0.28f + 0.72f * Minecraft.getInstance().level.getSkyDarken(1);
    }

    public static void clear() {
        state = null;
        alive = false;
        presence = 0;
        depth = 0;
        noise = 0;
    }
}
