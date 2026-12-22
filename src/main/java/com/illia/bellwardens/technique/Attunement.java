package com.illia.bellwardens.technique;

import com.illia.bellwardens.registry.ModAbilities;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Дев'ять ладів, вроджених способів володіти відгоном, і десятий шлях для тих, хто віддав голос. Колір задає вигляд знака й енергії. */
public enum Attunement implements StringRepresentable {
    TIDE(0x4E9FB8),
    GLASS(0x8FD6D2),
    CLAY(0xB8693C),
    KNOT(0xA33F4A),
    POST(0x4A6FA8),
    CLOCK(0xC79A3A),
    HIVE(0xE3A92B),
    RIME(0x7FB4D9),
    RUST(0x9A4F2C),
    /** Не лад, а його відсутність: Безголосий живе тишею. */
    VOICELESS(0xB9B2A2);

    /** Лише ті, що їх може пробудити дзвін. */
    public static final List<Attunement> BELLS = Stream.of(values()).filter(attunement -> attunement != VOICELESS).toList();

    public static final Codec<Attunement> CODEC = StringRepresentable.fromEnum(Attunement::values);

    private final int color;

    Attunement(int color) {
        this.color = color;
    }

    public int color() {
        return color;
    }

    /** Чи вже має лад хоч одну здібність. */
    public boolean isAvailable() {
        return ModAbilities.find(this, 0) != null;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable(key());
    }

    public Component description() {
        return Component.translatable(key() + ".desc");
    }

    public Component expanseName() {
        return Component.translatable(key() + ".expanse");
    }

    public Component expanseDescription() {
        return Component.translatable(key() + ".expanse.desc");
    }

    private String key() {
        return "attunement.bellwardens." + getSerializedName();
    }
}
