package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** Теги моду, які може змінити датапак. */
public final class ModTags {
    /** Руда, що озивається на дзвін. */
    public static final TagKey<Block> CHIME_ORES = TagKey.create(Registries.BLOCK, Bellwardens.id("chime_ores"));
    /** Гаряче поруч розігріває ливарницький стрій. */
    public static final TagKey<Block> HOT = TagKey.create(Registries.BLOCK, Bellwardens.id("hot"));

    private ModTags() {}
}
