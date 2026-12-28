
package com.example.rangeattack;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public class RangeAttack implements ModInitializer {

    // ===== 変更できる設定 =====

    public static final int SWORD_COOLDOWN = 2;
    public static final int AXE_COOLDOWN = 6;

    public static final float SWORD_DAMAGE = 6.0F;
    public static final float AXE_DAMAGE = 7.0F;

    public static final double ATTACK_DEPTH = 3.0;
    public static final double ATTACK_WIDTH = 4.0;
    public static final double ATTACK_HEIGHT = 3.0;

    // ========================

    @Override
    public void onInitialize() {

        UseItemCallback.EVENT.register((player, world, hand) -> {

            if (world.isClient()) {
                return ActionResult.PASS;
            }

            ItemStack stack = player.getStackInHand(hand);

            boolean isSword = stack.getItem() instanceof SwordItem;
            boolean isAxe = stack.getItem() instanceof AxeItem;

            if (!isSword && !isAxe) {
                return ActionResult.PASS;
            }

            int cooldown = isSword
                    ? SWORD_COOLDOWN
                    : AXE_COOLDOWN;

            float damage = isSword
                    ? SWORD_DAMAGE
                    : AXE_DAMAGE;

            if (player.getItemCooldownManager()
                    .isCoolingDown(stack.getItem())) {
                return ActionResult.PASS;
            }

            player.getItemCooldownManager()
                    .set(stack.getItem(), cooldown);

            attackNearbyMobs(player, damage);

            return ActionResult.SUCCESS;
        });
    }

    private void attackNearbyMobs(
            net.minecraft.entity.player.PlayerEntity player,
            float damage) {

        Vec3d forward = player.getRotationVec(1.0F)
                .multiply(1, 0, 1)
                .normalize();

        if (forward.lengthSquared() < 0.001) {
            return;
        }

        Vec3d right = new Vec3d(
                -forward.z,
                0,
                forward.x
        );

        Vec3d origin = player.getPos();

        Box searchBox = player.getBoundingBox().expand(5.0);

        for (LivingEntity target :
                player.getWorld().getEntitiesByClass(
                        LivingEntity.class,
                        searchBox,
                        entity -> entity.isAlive()
                )) {

            if (target == player) {
                continue;
            }

            Vec3d targetPos = target.getBoundingBox().getCenter();

            Vec3d difference = targetPos.subtract(origin);

            double frontDistance =
                    difference.x * forward.x
                    + difference.z * forward.z;

            double sideDistance =
                    difference.x * right.x
                    + difference.z * right.z;

            double heightDistance =
                    targetPos.y - origin.y;

            boolean inRange =
                    frontDistance >= 0
                    && frontDistance <= ATTACK_DEPTH
                    && Math.abs(sideDistance) <= ATTACK_WIDTH / 2.0
                    && heightDistance >= -0.5
                    && heightDistance <= ATTACK_HEIGHT;

            if (inRange) {
                target.damage(
                        player.getWorld()
                                .getDamageSources()
                                .playerAttack(player),
                        damage
                );
            }
        }
    }
}
