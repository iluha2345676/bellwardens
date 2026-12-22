package com.illia.bellwardens.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Клієнтський конфіг: якість ефектів, розмиття при виснаженні та рядок на екрані F3. */
public final class ClientConfig {
    /** Рівень якості задає кількість частинок. */
    public enum Quality {
        LOW(1), MEDIUM(2), ULTRA(4);

        public final int particles;

        Quality(int particles) {
            this.particles = particles;
        }
    }

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<Quality> QUALITY = B
            .comment("Amount of particles: LOW, MEDIUM or ULTRA")
            .defineEnum("quality", Quality.MEDIUM);
    public static final ModConfigSpec.BooleanValue EXHAUSTION_BLUR = B
            .comment("Blur the screen while exhausted")
            .define("exhaustionBlur", true);
    public static final ModConfigSpec.BooleanValue DEBUG_LINE = B
            .comment("Show warden stats on the F3 screen")
            .define("debugLine", true);

    public static final ModConfigSpec.BooleanValue CUSTOM_TITLE = B
            .comment("Replace the vanilla title screen")
            .define("customTitle", true);
    public static final ModConfigSpec.BooleanValue TITLE_MUSIC = B
            .comment("Play Bellwardens music in the menus")
            .define("titleMusic", true);
    public static final ModConfigSpec.BooleanValue TRANSITIONS = B
            .comment("Animated transitions between title screen menus")
            .define("transitions", true);
    public static final ModConfigSpec.BooleanValue FLASHING = B
            .comment("Allow flickering: logo glitch and low resonance blinking")
            .define("flashing", true);
    public static final ModConfigSpec.BooleanValue SHOW_HUD = B
            .comment("Show the resonance bell")
            .define("showHud", true);
    public static final ModConfigSpec.IntValue HUD_X = B
            .comment("Horizontal offset of the resonance bell")
            .defineInRange("hudOffsetX", 0, -2000, 2000);
    public static final ModConfigSpec.IntValue HUD_Y = B
            .comment("Vertical offset of the resonance bell")
            .defineInRange("hudOffsetY", 0, -2000, 2000);

    public static final ModConfigSpec.BooleanValue CINEMATIC_CAMERA = B
            .comment("Show your character from the side when an expanse opens")
            .define("cinematicCamera", true);

    public static final ModConfigSpec.DoubleValue SCREEN_SHAKE = B
            .comment("Strength of camera shake, 0 turns it off")
            .defineInRange("screenShake", 1.0, 0.0, 3.0);
    public static final ModConfigSpec.BooleanValue DAMAGE_NUMBERS = B
            .comment("Show damage numbers")
            .define("damageNumbers", true);
    public static final ModConfigSpec.BooleanValue DOUBLE_TAP_DODGE = B
            .comment("Dodge by double-tapping a movement key")
            .define("doubleTapDodge", true);

    public static final ModConfigSpec SPEC = B.build();

    private ClientConfig() {}
}
