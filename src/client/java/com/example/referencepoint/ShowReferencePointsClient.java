package com.example.referencepoint;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.ARGB;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import net.minecraft.world.phys.Vec3;

public class ShowReferencePointsClient implements ClientModInitializer {

    private static final String MOD_ID = "showreferencepoints";

    // Your target pitch and yaw
    private static final float TARGET_PITCH = -54.2f; // Minecraft XRot
    private static final float TARGET_YAW = -114.8f;  // Minecraft YRot

    @Override
    public void onInitializeClient() {
        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                ResourceLocation.fromNamespaceAndPath(MOD_ID, "before_chat"),
                ShowReferencePointsClient::render
        );
    }

    private static void render(GuiGraphics context, DeltaTracker tickCounter) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        Camera camera = mc.gameRenderer.getMainCamera();

        // Compute target world point based on player's position and desired pitch/yaw
        Vec3 playerPos = player.position(); // absolute world coordinates

        // Correct yaw/pitch conversion
        double yawRad   = Math.toRadians(TARGET_YAW);
        double pitchRad = Math.toRadians(-TARGET_PITCH); // note the negative

        double dirX = -Math.sin(yawRad) * Math.cos(pitchRad);
        double dirY = Math.sin(pitchRad);
        double dirZ = Math.cos(yawRad) * Math.cos(pitchRad);

        Vec3 targetPoint = playerPos.add(dirX * 5.0, dirY * 5.0, dirZ * 5.0);


        // Build view matrix (camera transforms)
        Vec3 camPos = camera.position();
        Matrix4f view = new Matrix4f().identity()
                .rotateX((float) Math.toRadians(camera.getXRot()))
                .rotateY((float) Math.toRadians(camera.getYRot()))
                .translate((float) -camPos.x, (float) -camPos.y, (float) -camPos.z);

        // Projection matrix
        Matrix4f proj = mc.gameRenderer.getProjectionMatrix(mc.options.fov().get());

        // Transform target point into clip space
        Vector4f pos = new Vector4f((float) targetPoint.x, (float) targetPoint.y, (float) targetPoint.z, 1f);
        view.transform(pos);
        proj.transform(pos);

        // Discard points behind camera
        if (pos.w() <= 0) return;

        // Convert to normalized device coordinates [-1, 1]
        float ndcX = pos.x / pos.w;
        float ndcY = pos.y / pos.w;

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        int screenX = (int) ((ndcX * 0.5f + 0.5f) * screenWidth);
        int screenY = (int) ((1f - (ndcY * 0.5f + 0.5f)) * screenHeight);

        // Animate color
        int color = ARGB.lerp(Mth.abs(Mth.sin((float) (Util.getMillis() / 1000.0))), 0xFFFF0000, 0xFF00FF00);

        // Draw rectangle at projected point
        context.fill(screenX, screenY, screenX + 10, screenY + 10, color);
    }
}
