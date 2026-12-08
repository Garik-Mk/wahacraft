package com.wahacraft.astartes;

import com.wahacraft.Wahacraft;

import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

import net.neoforged.neoforge.event.level.BlockEvent;

import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Wahacraft.MODID)
public final class AstartesInteractionEvents {

    public static boolean insideArmor(Player player) {

        return player.getVehicle()
                instanceof AstartesArmorEntity;
    }

    @SubscribeEvent
    public static void rightClickBlock(
            PlayerInteractEvent.RightClickBlock event
    ) {

        if (insideArmor(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void rightClickItem(
            PlayerInteractEvent.RightClickItem event
    ) {

        if (insideArmor(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void interactEntity(
            PlayerInteractEvent.EntityInteract event
    ) {

        if (insideArmor(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void interactEntitySpecific(
            PlayerInteractEvent.EntityInteractSpecific event
    ) {

        if (insideArmor(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void leftClickBlock(
            PlayerInteractEvent.LeftClickBlock event
    ) {

        if (insideArmor(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void breakBlock(
            BlockEvent.BreakEvent event
    ) {

        if (insideArmor(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tickPlayer(
            PlayerTickEvent.Post event
    ) {

        Player player = event.getEntity();

        if (!insideArmor(player)) {
            return;
        }

        player.stopUsingItem();

        if (player instanceof ServerPlayer serverPlayer) {

            if (serverPlayer.containerMenu
                    != serverPlayer.inventoryMenu) {

                serverPlayer.closeContainer();
            }
        }
    }

    private AstartesInteractionEvents() {}
}