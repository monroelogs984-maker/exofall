package com.bromax.exofall.port;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.RangedAttribute;

/** 1.20 attribute names. 1.12 has no attack knockback attribute: Exofall adds its own. */
public final class Attributes {
    public static final IAttribute MAX_HEALTH = SharedMonsterAttributes.MAX_HEALTH;
    public static final IAttribute ATTACK_DAMAGE = SharedMonsterAttributes.ATTACK_DAMAGE;
    public static final IAttribute ARMOR = SharedMonsterAttributes.ARMOR;
    public static final IAttribute ARMOR_TOUGHNESS = SharedMonsterAttributes.ARMOR_TOUGHNESS;
    public static final IAttribute MOVEMENT_SPEED = SharedMonsterAttributes.MOVEMENT_SPEED;
    public static final IAttribute FLYING_SPEED = SharedMonsterAttributes.FLYING_SPEED;
    public static final IAttribute FOLLOW_RANGE = SharedMonsterAttributes.FOLLOW_RANGE;
    public static final IAttribute KNOCKBACK_RESISTANCE = SharedMonsterAttributes.KNOCKBACK_RESISTANCE;
    public static final IAttribute ATTACK_SPEED = SharedMonsterAttributes.ATTACK_SPEED;
    public static final IAttribute ATTACK_KNOCKBACK = new RangedAttribute(null, "exofall.attackKnockback", 0, 0, 5).setShouldWatch(true);

    private Attributes() {}
}
