package com.wahacraft.client.astartes;

import com.wahacraft.Wahacraft;
import com.wahacraft.astartes.AstartesArmorEntity;

import net.minecraft.client.Minecraft;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;

import net.minecraft.world.phys.HitResult;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;

@EventBusSubscriber(
        modid = Wahacraft.MODID,
        value = Dist.CLIENT
)
public final class AstartesControlEvents {

    private static boolean insideArmor() {

        Minecraft mc = Minecraft.getInstance();

        return mc.player != null
                && mc.player.getVehicle()
                        instanceof AstartesArmorEntity;
    }

    @SubscribeEvent
    public static void openScreen(
            ScreenEvent.Opening event
    ) {

        if (!insideArmor()) {
            return;
        }

        if (event.getNewScreen()
                instanceof InventoryScreen
                || event.getNewScreen()
                instanceof CreativeModeInventoryScreen) {

            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void hideHands(
            RenderHandEvent event
    ) {

        if (insideArmor()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void scroll(
            InputEvent.MouseScrollingEvent event
    ) {

        if (insideArmor()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void interact(
            InputEvent.InteractionKeyMappingTriggered event
    ) {

        if (!insideArmor()) {
            return;
        }

        if (event.isAttack()) {

            Minecraft mc = Minecraft.getInstance();

            if (mc.hitResult == null
                    || mc.hitResult.getType()
                        != HitResult.Type.ENTITY) {

                event.setCanceled(true);
            }

            event.setSwingHand(false);

            return;
        }

        event.setCanceled(true);
        event.setSwingHand(false);
    }

    @SubscribeEvent
    public static void clientTick(
            ClientTickEvent.Pre event
    ) {

        if (!insideArmor()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        while (mc.options.keyInventory.consumeClick()) {}
        while (mc.options.keyDrop.consumeClick()) {}
        while (mc.options.keySwapOffhand.consumeClick()) {}
        while (mc.options.keyPickItem.consumeClick()) {}

        for (var key : mc.options.keyHotbarSlots) {
            while (key.consumeClick()) {}
        }

        mc.options.keyJump.setDown(false);
    }

    private AstartesControlEvents() {}
}