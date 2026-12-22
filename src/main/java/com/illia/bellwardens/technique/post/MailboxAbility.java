package com.illia.bellwardens.technique.post;

import com.illia.bellwardens.ability.AbilityContext;
import com.illia.bellwardens.ability.Gesture;
import com.illia.bellwardens.entity.construct.MailboxEntity;

/** Скринька: стоїть у землі, сама розсилає листи й приймає гравця з пневмопошти. Нова замінює попередню. */
public final class MailboxAbility extends PostAbility {
    public MailboxAbility(int slot) {
        super(slot, Gesture.STAMP);
    }

    @Override
    public void cast(AbilityContext context) {
        MailboxEntity old = MailboxEntity.of(context.player());
        if (old != null) {
            old.fold();
        }
        context.level().addFreshEntity(MailboxEntity.create(context));
    }
}
