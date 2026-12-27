
package com.wahacraft.astartes;

import com.wahacraft.Wahacraft;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

@EventBusSubscriber(modid = Wahacraft.MODID)
public final class AstartesRegistry {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(Wahacraft.MODID);

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(
                    Registries.ENTITY_TYPE,
                    Wahacraft.MODID
            );

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(
                    Registries.CREATIVE_MODE_TAB,
                    Wahacraft.MODID
            );

    public static final DeferredHolder<
            EntityType<?>,
            EntityType<AstartesArmorEntity>
    > ARMOR = ENTITIES.register(
            "astartes_mark_vii",
            () -> EntityType.Builder
                    .of(
                        AstartesArmorEntity::new,
                        MobCategory.MISC
                    )
                    .sized(
                            (float) AstartesSettings.WIDTH,
                            (float) AstartesSettings.HEIGHT
                    )
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build("wahacraft:astartes_mark_vii")
    );

    public static final DeferredHolder<Item, AstartesArmorPartItem> LEGS =
            registerPart("astartes_legs", AstartesArmorPart.LEGS);

    public static final DeferredHolder<Item, AstartesArmorPartItem> CHESTPLATE =
            registerPart("astartes_chestplate", AstartesArmorPart.CHESTPLATE);

    public static final DeferredHolder<Item, AstartesArmorPartItem> PAULDRON =
            registerPart("astartes_pauldron", AstartesArmorPart.LEFT_PAULDRON);

    public static final DeferredHolder<Item, AstartesArmorPartItem> GAUNTLET =
            registerPart("astartes_gauntlet", AstartesArmorPart.LEFT_GAUNTLET);

    public static final DeferredHolder<Item, AstartesArmorPartItem> HELMET =
            registerPart("astartes_helmet", AstartesArmorPart.HELMET);

    public static final DeferredHolder<Item, AstartesArmorPartItem> POWER_PACK =
            registerPart("astartes_power_pack", AstartesArmorPart.POWER_PACK);

    public static final DeferredHolder<Item, AstartesPaintTemplateItem>
            IMPERIAL_FISTS_TEMPLATE = registerPaintTemplate(
                    "astartes_paint_template_imperial_fists", AstartesPaintScheme.IMPERIAL_FISTS);

    public static final DeferredHolder<Item, AstartesPaintTemplateItem>
            ULTRAMARINES_TEMPLATE = registerPaintTemplate(
                    "astartes_paint_template_ultramarines", AstartesPaintScheme.ULTRAMARINES);

    public static final DeferredHolder<Item, AstartesPaintTemplateItem>
            SALAMANDERS_TEMPLATE = registerPaintTemplate(
                    "astartes_paint_template_salamanders", AstartesPaintScheme.SALAMANDERS);

    private static DeferredHolder<Item, AstartesPaintTemplateItem> registerPaintTemplate(
            String name, AstartesPaintScheme scheme
    ) {
        return ITEMS.register(name,
                () -> new AstartesPaintTemplateItem(scheme, new Item.Properties().stacksTo(16)));
    }

    private static DeferredHolder<Item, AstartesArmorPartItem> registerPart(
            String name,
            AstartesArmorPart part
    ) {
        return ITEMS.register(
                name,
                () -> new AstartesArmorPartItem(
                        part,
                        new Item.Properties().stacksTo(16)
                )
        );
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab>
            ASTARTES_TAB = TABS.register(
                    "astartes",
                    () -> CreativeModeTab.builder()
                            .title(Component.translatable(
                                    "itemGroup.wahacraft.astartes"
                            ))
                            .icon(() -> HELMET.get().getDefaultInstance())
                            .displayItems((parameters, output) -> {
                                output.accept(LEGS.get());
                                output.accept(CHESTPLATE.get());
                                output.accept(PAULDRON.get());
                                output.accept(GAUNTLET.get());
                                output.accept(HELMET.get());
                                output.accept(POWER_PACK.get());
                                output.accept(IMPERIAL_FISTS_TEMPLATE.get());
                                output.accept(ULTRAMARINES_TEMPLATE.get());
                                output.accept(SALAMANDERS_TEMPLATE.get());
                            })
                            .build()
            );

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
    }

    @SubscribeEvent
    public static void registerAttributes(
            EntityAttributeCreationEvent event
    ) {
        event.put(
                ARMOR.get(),
                AstartesArmorEntity.createAttributes().build()
        );
    }

    private AstartesRegistry() {}
}
