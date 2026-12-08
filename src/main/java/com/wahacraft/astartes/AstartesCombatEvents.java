package com.wahacraft.astartes;

import com.wahacraft.Wahacraft;

import net.minecraft.world.entity.player.Player;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = Wahacraft.MODID)
public final class AstartesCombatEvents {

    @SubscribeEvent
    public static void onAttack(
            AttackEntityEvent event
    ) {

        Player player = event.getEntity();

        if (!(player.getVehicle()
                instanceof AstartesArmorEntity armor)) {

            return;
        }

        // Prevent normal weapon attacks.
        event.setCanceled(true);

        if (!player.level().isClientSide) {

            armor.powerPunch(
                    player,
                    event.getTarget()
            );
        }
    }

    @SubscribeEvent
    public static void onPilotDamage(
            LivingIncomingDamageEvent event
    ) {

        if (!(event.getEntity()
                instanceof Player player)) {

            return;
        }

        if (!(player.getVehicle()
                instanceof AstartesArmorEntity armor)) {

            return;
        }

        if (!armor.isComplete()
                || !armor.isAlive()) {

            return;
        }

        // Only redirect attacks and projectile damage.
        // Environmental damage remains active.

        if (event.getSource().getEntity() == null) {
            return;
        }

        if (player.level().isClientSide) {
            return;
        }

        event.setCanceled(true);

        armor.hurt(
                event.getSource(),
                event.getAmount()
        );
    }

    private AstartesCombatEvents() {}
}