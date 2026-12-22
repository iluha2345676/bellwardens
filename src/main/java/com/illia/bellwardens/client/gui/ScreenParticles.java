package com.illia.bellwardens.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.RandomSource;

/** Двовимірні частинки для екранів: пил, іскри та скалки берести. */
public final class ScreenParticles {
    private static final int LIMIT = 600;

    private static final class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float gravity;
        float size;
        int color;
        int age;
        int life;
    }

    private final List<Particle> particles = new ArrayList<>();
    private final RandomSource random = RandomSource.create();

    public void tick() {
        particles.removeIf(p -> ++p.age >= p.life);
        for (Particle p : particles) {
            p.x += p.vx;
            p.y += p.vy;
            p.vy += p.gravity;
            p.vx *= 0.97f;
        }
    }

    public void render(GuiGraphics graphics, float partialTick) {
        for (Particle p : particles) {
            float life = (p.age + partialTick) / p.life;
            float alpha = Math.min(1, Math.min(life * 6, (1 - life) * 2));
            float x = p.x + p.vx * partialTick;
            float y = p.y + p.vy * partialTick;
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(p.size, p.size, 1);
            graphics.fill(0, 0, 1, 1, Shapes.alpha(p.color, alpha * 0.85f));
            graphics.pose().popPose();
        }
    }

    /** Пил і бурштинові жарини, що повільно піднімаються по всьому екрану. */
    public void ambient(int width, int height) {
        boolean ember = random.nextInt(4) == 0;
        add(random.nextFloat() * width, height * (0.3f + 0.7f * random.nextFloat()),
                (random.nextFloat() - 0.5f) * 0.4f, -0.1f - random.nextFloat() * 0.35f, 0,
                ember ? 1.2f : 0.7f, ember ? 0xF0B04E : 0x9CC9B6, 80 + random.nextInt(80));
    }

    /** Полум'я відгону вздовж краю кнопки. */
    public void flame(float x, float y, float width) {
        int[] colors = {0xFFE2A0, 0xF0B04E, 0x6FD0B0};
        add(x + random.nextFloat() * width, y, (random.nextFloat() - 0.5f) * 0.3f,
                -0.5f - random.nextFloat() * 0.9f, 0, 1 + random.nextFloat() * 1.6f,
                colors[random.nextInt(colors.length)], 8 + random.nextInt(12));
    }

    /** Бирка розлітається скалками. */
    public void shatter(float x, float y, float width, float height, int count) {
        int[] colors = {0xDDD0B4, 0xC7B896, 0x8F7D60, 0xF0B04E};
        for (int i = 0; i < count; i++) {
            float px = random.nextFloat();
            add(x + px * width, y + random.nextFloat() * height, (px - 0.5f) * 5 + (random.nextFloat() - 0.5f) * 2,
                    -1.5f - random.nextFloat() * 2, 0.22f, 1 + random.nextFloat() * 3,
                    colors[random.nextInt(colors.length)], 14 + random.nextInt(16));
        }
    }

    private void add(float x, float y, float vx, float vy, float gravity, float size, int color, int life) {
        if (particles.size() >= LIMIT) {
            return;
        }
        Particle p = new Particle();
        p.x = x;
        p.y = y;
        p.vx = vx;
        p.vy = vy;
        p.gravity = gravity;
        p.size = size;
        p.color = color;
        p.life = life;
        particles.add(p);
    }
}
