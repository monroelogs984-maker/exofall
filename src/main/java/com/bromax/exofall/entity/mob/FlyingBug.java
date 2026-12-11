package com.bromax.exofall.entity.mob;

import com.bromax.exofall.port.AttributeSupplier;
import com.bromax.exofall.port.Attributes;
import com.bromax.exofall.port.anim.AnimationState;
import com.bromax.exofall.port.anim.RawAnimation;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.ai.EntityFlyHelper;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateFlying;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public abstract class FlyingBug extends Bug {
    protected FlyingBug(World level) {
        super(level);
        this.moveHelper = new EntityFlyHelper(this);
    }

    public static AttributeSupplier.Builder flyingAttrs(double health, double damage, double armor, double flyingSpeed) {
        return attrs(health, damage, armor, 0.3).add(Attributes.FLYING_SPEED, flyingSpeed);
    }

    @Override
    protected PathNavigate createNavigator(World level) {
        PathNavigateFlying nav = new PathNavigateFlying(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanEnterDoors(true);
        return nav;
    }

    @Override
    public boolean isNoGravity() {
        return !isDeadOrDying();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void updateFallState(double y, boolean onGround, IBlockState state, BlockPos pos) {}

    @Override
    protected RawAnimation baseAnimation(AnimationState<? extends Bug> state) {
        return state.isMoving() ? FLY : IDLE;
    }
}
