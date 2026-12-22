package com.illia.bellwardens.technique.knot;

/** Мотузка, яку гравець зараз тримає натягнутою. Що їх більше, то сильніший Вузлярський лад. */
public interface Rope {
    /** Номер сутності власника. Його знає й клієнт. */
    int holderId();
}
