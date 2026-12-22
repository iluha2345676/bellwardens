package com.illia.bellwardens.expanse;

import com.illia.bellwardens.technique.Attunement;
import com.illia.bellwardens.technique.clay.GiantWorkshopExpanse;
import com.illia.bellwardens.technique.clock.ThirteenthHourExpanse;
import com.illia.bellwardens.technique.glass.ThousandWindowsExpanse;
import com.illia.bellwardens.technique.hive.SummerHiveExpanse;
import com.illia.bellwardens.technique.knot.GreatLoomExpanse;
import com.illia.bellwardens.technique.post.LastAddressExpanse;
import com.illia.bellwardens.technique.rime.LongNightExpanse;
import com.illia.bellwardens.technique.rust.MachineYardExpanse;
import com.illia.bellwardens.technique.tide.SeabedExpanse;
import java.util.EnumMap;
import java.util.Map;

/** Який обшир відкриває кожен лад. */
public final class ExpanseTypes {
    private static final Map<Attunement, ExpanseType> TYPES = new EnumMap<>(Attunement.class);

    static {
        add(new SeabedExpanse());
        add(new ThousandWindowsExpanse());
        add(new GiantWorkshopExpanse());
        add(new GreatLoomExpanse());
        add(new LastAddressExpanse());
        add(new ThirteenthHourExpanse());
        add(new SummerHiveExpanse());
        add(new LongNightExpanse());
        add(new MachineYardExpanse());
    }

    private ExpanseTypes() {}

    private static void add(ExpanseType type) {
        TYPES.put(type.attunement(), type);
    }

    /** Наступний лад, що має обшир: його бере відлуння, щоб два простори добре відрізнялися. */
    static Attunement next(Attunement attunement) {
        Attunement[] all = Attunement.values();
        Attunement next = attunement;
        do {
            next = all[(next.ordinal() + 1) % all.length];
        } while (!TYPES.containsKey(next));
        return next;
    }

    /** Обшир ладу або null, якщо лад його ще не має. */
    public static ExpanseType of(Attunement attunement) {
        return attunement == null ? null : TYPES.get(attunement);
    }
}
