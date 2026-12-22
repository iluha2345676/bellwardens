package com.illia.bellwardens.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/** Очки навичок і відкриті вузли дерева. Незмінний: кожна дія повертає новий стан. */
public record SkillProgress(int points, Set<ResourceLocation> unlocked) {
    public static final SkillProgress EMPTY = new SkillProgress(0, Set.of());

    public static final Codec<SkillProgress> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("points", 0).forGetter(SkillProgress::points),
            ResourceLocation.CODEC.listOf().<Set<ResourceLocation>>xmap(Set::copyOf, List::copyOf)
                    .optionalFieldOf("unlocked", Set.of()).forGetter(SkillProgress::unlocked)
    ).apply(i, SkillProgress::new));

    public SkillProgress addPoints(int amount) {
        return new SkillProgress(points + amount, unlocked);
    }

    public boolean has(SkillNode node) {
        return unlocked.contains(node.id());
    }

    /** Чи відкритий попередній вузол. Корінь доступний завжди. */
    public boolean isReachable(SkillNode node) {
        return node.parent() == null || has(node.parent());
    }

    public boolean canUnlock(SkillNode node) {
        return !has(node) && isReachable(node) && points >= node.cost();
    }

    public SkillProgress unlock(SkillNode node) {
        Set<ResourceLocation> next = new HashSet<>(unlocked);
        next.add(node.id());
        return new SkillProgress(points - node.cost(), Set.copyOf(next));
    }

    /** Сума надбавок одного виду з усіх відкритих вузлів. */
    public float bonus(SkillNode.Bonus bonus) {
        float sum = 0;
        for (SkillNode node : SkillNode.values()) {
            if (node.bonus() == bonus && has(node)) {
                sum += node.value();
            }
        }
        return sum;
    }
}
