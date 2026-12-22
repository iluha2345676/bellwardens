package com.illia.bellwardens.combat;

import com.illia.bellwardens.registry.ModAttachments;
import net.minecraft.world.entity.player.Player;

/** Тимчасовий бойовий стан гравця на сервері. У файл не пишеться, після смерті починається заново. */
public final class CombatState {
    // Комбо: скільки повних ударів поспіль і до якого тіку ланцюжок живий.
    int comboHits;
    long comboUntil;
    /** Ціль, по якій гравець саме б'є повним замахом, або -1. */
    int swingTarget = -1;

    // Удар у такт: коли почав хитатися язик дзвона, скільки тіків до стінки, ціль і сила удару, що його розгойдав.
    long beatStart = -1;
    int beatContact;
    int beatTarget;
    float beatDamage;
    /** Скільки влучань у такт іде поспіль. */
    int peal;
    long pealUntil;

    long dodgeUntil;
    long nextDodge;

    /** Коли гравець став у блок або -1. */
    long guardStart = -1;
    /** Чи дає цей блок право на парирування. */
    boolean canParry;
    long nextParry;

    public static CombatState get(Player player) {
        return player.getData(ModAttachments.COMBAT);
    }

    public boolean isGuarding() {
        return guardStart >= 0;
    }

    public int peal() {
        return peal;
    }

    public int comboHits() {
        return comboHits;
    }

    public boolean isBeatRinging() {
        return beatStart >= 0;
    }
}
