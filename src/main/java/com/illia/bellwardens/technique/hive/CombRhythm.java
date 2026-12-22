package com.illia.bellwardens.technique.hive;

import net.minecraft.util.Mth;

/**
 * Ритм «Вулика літа». Підлога складається з 19 шестикутних чарунок. Два крила рою разом обходять зовнішнє коло,
 * кожні кілька секунд залітаючи в нові чарунки, а в ті, які щойно спорожніли, одразу не повертаються.
 */
public final class CombRhythm {
    public static final int PERIOD = 70;
    /** Чарунки, куди рій полетить далі, починають дзижчати з цієї миті. */
    public static final int WARN = 24;
    /** Відстань від середини чарунки до її кута. */
    public static final double SIZE = 5.3;
    public static final int CELLS = 19;
    private static final int RING = 12;
    private static final double[] X = new double[CELLS];
    private static final double[] Z = new double[CELLS];

    static {
        // Перша чарунка середня, далі шість внутрішніх, потім дванадцять зовнішніх по колу.
        double step = Math.sqrt(3) * SIZE;
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3;
            X[1 + i] = Math.cos(angle) * step;
            Z[1 + i] = Math.sin(angle) * step;
        }
        for (int i = 0; i < RING; i++) {
            double angle = i * Math.PI / 6;
            double reach = i % 2 == 0 ? step * 2 : step * Math.sqrt(3);
            X[7 + i] = Math.cos(angle) * reach;
            Z[7 + i] = Math.sin(angle) * reach;
        }
    }

    private CombRhythm() {}

    public static int phase(int age) {
        return age % PERIOD;
    }

    public static int ticksToStrike(int age) {
        return PERIOD - phase(age);
    }

    public static double x(int cell) {
        return X[cell];
    }

    public static double z(int cell) {
        return Z[cell];
    }

    /** Чарунка, у якій лежить точка. Край підлоги належить найближчій. */
    public static int cell(double x, double z) {
        int nearest = 0;
        for (int i = 1; i < CELLS; i++) {
            if (Mth.square(x - X[i]) + Mth.square(z - Z[i]) < Mth.square(x - X[nearest]) + Mth.square(z - Z[nearest])) {
                nearest = i;
            }
        }
        return nearest;
    }

    /** Чи залітає рій у цю чарунку з цим ударом. */
    public static boolean isSwarmed(int beat, int cell) {
        if (cell == 0) {
            // Серединою рій пролітає через раз.
            return beat % 2 == 1;
        }
        int lead = beat * 2 % RING;
        int place = cell <= 6 ? (cell - 1) * 2 : cell - 7;
        // Крило накриває дві сусідні зовнішні чарунки, а у внутрішньому колі одну.
        int behind = Math.floorMod(place - lead, RING / 2);
        return cell <= 6 ? behind == 0 : behind < 2;
    }

    /** Попередження від 0 до 1. */
    public static float warning(float age) {
        return Mth.clamp((age % PERIOD - WARN) / (PERIOD - WARN), 0, 1);
    }
}
