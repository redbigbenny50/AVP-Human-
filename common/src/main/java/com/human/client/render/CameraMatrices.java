package com.human.client.render;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * The world-render camera state, captured each frame so HUD code can turn world positions into screen positions.
 * <p>
 * Capture, don't rebuild: {@code GameRenderer.getFov} is private and folds in sprint, underwater and mod FOV effects,
 * so a rebuilt projection drifts while moving. {@code RenderSystem} holds the GUI's orthographic matrix at HUD time.
 * Positions passed in must be camera-relative; the frustum matrix carries rotation only.
 */
public final class CameraMatrices {

    private static final Matrix4f frustum = new Matrix4f();

    private static final Matrix4f projection = new Matrix4f();

    private static Vec3 cameraPosition = Vec3.ZERO;

    private static boolean valid;

    public static void capture(Vec3 position, Matrix4f frustumMatrix, Matrix4f projectionMatrix) {
        cameraPosition = position;
        frustum.set(frustumMatrix);
        projection.set(projectionMatrix);
        valid = true;
    }

    public static void invalidate() {
        valid = false;
    }

    public static boolean isValid() {
        return valid;
    }

    public static Vec3 cameraPosition() {
        return cameraPosition;
    }

    /**
     * Projects a world position to GUI-scaled screen coordinates, or null if it is behind the camera.
     * <p>
     * Keep the {@code w <= 0} test: without it a point behind the player projects mirrored onto the screen.
     */
    public static float @Nullable [] project(Vec3 worldPosition, int guiWidth, int guiHeight) {
        if (!valid) {
            return null;
        }

        var vector = new Vector4f(
            (float) (worldPosition.x - cameraPosition.x),
            (float) (worldPosition.y - cameraPosition.y),
            (float) (worldPosition.z - cameraPosition.z),
            1.0F
        );

        vector.mul(frustum);
        vector.mul(projection);

        if (vector.w <= 0.0F) {
            return null;
        }

        var normalisedX = vector.x / vector.w;
        var normalisedY = vector.y / vector.w;

        return new float[] {
            (normalisedX * 0.5F + 0.5F) * guiWidth,
            (1.0F - (normalisedY * 0.5F + 0.5F)) * guiHeight
        };
    }

    private CameraMatrices() {
        throw new UnsupportedOperationException();
    }
}
