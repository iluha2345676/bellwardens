package com.illia.bellwardens.registry;

import com.illia.bellwardens.Bellwardens;
import com.illia.bellwardens.combat.CombatState;
import com.illia.bellwardens.data.WardenData;
import com.illia.bellwardens.expanse.ReturnPoint;
import com.illia.bellwardens.quest.QuestLog;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Реєстр даних, які мод прикріплює до гравця. */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Bellwardens.MOD_ID);

    /** Прогрес дзвонаря: зберігається у файлі гравця й переживає смерть. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<WardenData>> WARDEN =
            TYPES.register("warden", () -> AttachmentType.builder(() -> new WardenData())
                    .serialize(WardenData.CODEC)
                    .copyOnDeath()
                    .build());

    /** Прохання: взяте, виконані й сьогоднішні. Зберігається й переживає смерть. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<QuestLog>> QUESTS =
            TYPES.register("quests", () -> AttachmentType.builder(() -> new QuestLog())
                    .serialize(QuestLog.CODEC)
                    .copyOnDeath()
                    .build());

    /** Звідки обшир забрав істоту. Зникає, щойно вона повернеться. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ReturnPoint>> RETURN_POINT =
            TYPES.register("return_point", () -> AttachmentType.<ReturnPoint>builder(() -> {
                throw new IllegalStateException("Return point must be set explicitly");
            }).serialize(ReturnPoint.CODEC).build());

    /** Комбо, такт, блок і ривок. Живе лише в пам'яті. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CombatState>> COMBAT =
            TYPES.register("combat", () -> AttachmentType.builder(() -> new CombatState()).build());

    private ModAttachments() {}
}
