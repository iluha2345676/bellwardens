package com.illia.bellwardens.technique.glass;

import net.minecraft.server.level.ServerPlayer;

/** Скляна річ, яку розбиває спів келиха її власника. */
public interface Fragile {
    boolean belongsTo(ServerPlayer player);

    void shatter(ServerPlayer owner);
}
