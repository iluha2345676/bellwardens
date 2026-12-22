package com.illia.bellwardens.expanse;

import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Список зайнятих ділянок. Якщо сервер упав посеред бою, за ним мод знайде й поверне істот. */
final class ExpanseLedger extends SavedData {
    private static final String NAME = "bellwardens_expanses";

    private final Set<Integer> plots = new TreeSet<>();

    static ExpanseLedger get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(ExpanseLedger::new, ExpanseLedger::load, null), NAME);
    }

    private static ExpanseLedger load(CompoundTag tag, HolderLookup.Provider registries) {
        ExpanseLedger ledger = new ExpanseLedger();
        for (int plot : tag.getIntArray("plots")) {
            ledger.plots.add(plot);
        }
        return ledger;
    }

    /** Займає першу вільну ділянку. */
    int take() {
        int plot = 0;
        while (!plots.add(plot)) {
            plot++;
        }
        setDirty();
        return plot;
    }

    void free(int plot) {
        plots.remove(plot);
        setDirty();
    }

    Set<Integer> plots() {
        return Set.copyOf(plots);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putIntArray("plots", plots.stream().toList());
        return tag;
    }
}
