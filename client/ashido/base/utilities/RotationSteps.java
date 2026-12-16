package client.ashido.base.utilities;

import net.minecraft.client.Minecraft;
import net.minecraft.util.MathHelper;

/** Mouse rotation increments used by Minecraft 1.8.9. */
public final class RotationSteps {
    private RotationSteps() { }

    public static float mouseStep() {
        float sensitivity = Minecraft.getMinecraft().gameSettings.mouseSensitivity;
        float scaled = sensitivity * 0.6F + 0.2F;
        return scaled * scaled * scaled * 1.2F;
    }

    public static float yawDelta(float desired, float current, float maximum) {
        return snap(MathHelper.clamp_float(
                MathHelper.wrapAngleTo180_float(desired - current), -maximum, maximum));
    }

    public static float pitchDelta(float desired, float current, float maximum) {
        return snap(MathHelper.clamp_float(desired - current, -maximum, maximum));
    }

    public static float snap(float degrees) {
        float step = mouseStep();
        return Math.round(degrees / step) * step;
    }
}
