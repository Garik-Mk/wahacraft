package com.wahacraft.client.astartes;

import com.wahacraft.Wahacraft;
import com.wahacraft.astartes.AstartesArmorEntity;
import com.wahacraft.mixin.ItemInHandRendererInvoker;
import com.mojang.blaze3d.vertex.PoseStack;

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
import net.neoforged.neoforge.client.event.RenderArmEvent;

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

    private static boolean renderedArmorHand;

    // The vanilla renderer may select either hand (e.g. a charged crossbow).
    // Render the suit's main arm once regardless of that selection.
    public static void beginHandRender() {
        renderedArmorHand = false;
    }

    @SubscribeEvent
    public static void renderArmorHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!insideArmor() || mc.getCameraEntity() != mc.player
                || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        // Never render the pilot's held items or skin.
        event.setCanceled(true);
        if (renderedArmorHand) {
            return;
        }
        renderedArmorHand = true;

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        try {
            // Reuse Minecraft's empty-hand camera pose, including its swing
            // transform. Don't use held-item equip progress for a fixed gauntlet.
            var handRenderer = mc.getEntityRenderDispatcher().getItemInHandRenderer();
            ((ItemInHandRendererInvoker) handRenderer).wahacraft$renderPlayerArm(
                    poseStack, event.getMultiBufferSource(), event.getPackedLight(),
                    0.0F, mc.player.getAttackAnim(event.getPartialTick()), mc.player.getMainArm());
        } finally {
            poseStack.popPose();
        }
    }

    @SubscribeEvent
    public static void replaceVanillaArm(RenderArmEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getPlayer() != mc.player || mc.getCameraEntity() != mc.player
                || !mc.options.getCameraType().isFirstPerson()
                || !(event.getPlayer().getVehicle() instanceof AstartesArmorEntity armor)) {
            return;
        }

        event.setCanceled(true);
        if (mc.getEntityRenderDispatcher().getRenderer(armor) instanceof AstartesArmorRenderer renderer) {
            renderer.renderFirstPersonArm(armor, event.getArm(), event.getPoseStack(),
                    event.getMultiBufferSource(), event.getPackedLight());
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

            // Swing even on a miss or blocked interaction, without mining.
            // The vanilla player swing also synchronizes to other clients.
            event.setSwingHand(true);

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