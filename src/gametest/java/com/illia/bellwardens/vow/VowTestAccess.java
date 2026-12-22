package com.illia.bellwardens.vow;

/** Дає перевіркам доступ до змін книги обітниць, які в грі робить лише VowManager. */
public final class VowTestAccess {
    private VowTestAccess() {}

    public static void clearGrace(VowBook book, Vow vow) {
        book.grantGrace(vow, 0);
    }

    public static void age(VowBook book, Vow vow, int ticks) {
        book.put(vow, book.get(vow).aged(ticks));
    }

    public static void notch(VowBook book, Vow vow, int count) {
        book.addNotch(vow, count);
    }
}
