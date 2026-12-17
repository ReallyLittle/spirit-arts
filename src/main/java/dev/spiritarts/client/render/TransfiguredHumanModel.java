package dev.spiritarts.client.render;

import dev.spiritarts.entity.TransfiguredHumanEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.ZombieVillagerEntityModel;
import net.minecraft.util.math.MathHelper;

/**
 * The zombie villager's body, posed wrong: the head lolls onto one shoulder and snaps around in sudden twitches, and the
 * arms are stretched long and hang to the floor.
 */
public class TransfiguredHumanModel extends ZombieVillagerEntityModel<TransfiguredHumanEntity> {
    public TransfiguredHumanModel(ModelPart root) { super(root); }

    @Override
    public void setAngles(TransfiguredHumanEntity e, float limbAngle, float limbDistance, float age, float headYaw, float headPitch) {
        super.setAngles(e, limbAngle, limbDistance, age, headYaw, headPitch);
        long beat = (long) (age / 5) + e.getId() * 977L;
        float twitch = noise(beat) > 0.8f ? (noise(beat * 31 + 7) - 0.5f) * 1.4f : 0f;
        head.roll = 1.2f + twitch;
        head.pitch = 0.3f + twitch * 0.6f;
        head.yaw += twitch * 0.8f;
        hat.copyTransform(head);
        float sway = MathHelper.sin(age * 0.06f) * 0.06f;
        rightArm.pitch = 0.05f + sway + MathHelper.cos(limbAngle * 0.6662f) * limbDistance * 0.4f;
        leftArm.pitch = 0.05f - sway - MathHelper.cos(limbAngle * 0.6662f) * limbDistance * 0.4f;
        rightArm.roll = 0.1f;
        leftArm.roll = -0.1f;
        rightArm.yScale = leftArm.yScale = 1.8f;
    }

    private static float noise(long n) {
        n = (n ^ (n >>> 13)) * 0x5bd1e995L;
        return ((n ^ (n >>> 15)) & 0xFFFF) / 65535f;
    }
}
