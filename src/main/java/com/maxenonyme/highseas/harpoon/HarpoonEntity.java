package com.maxenonyme.highseas.harpoon;

import com.maxenonyme.highseas.CreateHighSeas;
import com.maxenonyme.highseas.mixin.FlyingTicksAccessor;
import dev.ryanhcode.sable.Sable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class HarpoonEntity extends ThrowableProjectile {

    private static final EntityDataAccessor<Integer> IMPALED = SynchedEntityData.defineId(HarpoonEntity.class,
            EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(HarpoonEntity.class,
            EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GRAPPLING = SynchedEntityData.defineId(HarpoonEntity.class,
            EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> TWIST = SynchedEntityData.defineId(HarpoonEntity.class,
            EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT = SynchedEntityData.defineId(HarpoonEntity.class,
            EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STRUGGLE = SynchedEntityData.defineId(HarpoonEntity.class,
            EntityDataSerializers.FLOAT);

    public static final int RELOAD_TICKS = 30;
    public static final float SPEED = 2.5f;

    private static final Set<HarpoonEntity> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Set<HarpoonEntity> CLIENT_ACTIVE = ConcurrentHashMap.newKeySet();

    private static final float DAMAGE = 8;
    private static final double MAX_RANGE = 48;
    private static final double PULL = 0.4;
    private static final double RETRACT = 1.5;
    private static final double WINCH_SPEED = 0.4;
    private static final double WINCH_ACCELERATION = 0.03;
    private static final double SHORTEST_ROPE = 1.2;
    private static final double ROPE_STRETCH = 0.8;
    private static final double SWING = 0.985 / 0.91;
    private static final double CLOSE_ENOUGH = 2;
    private static final float ESCAPE_PRESSES = 15;
    private static final float ESCAPE_DECAY = 0.008f;
    private static final float WATER_DRAG = 0.99f / 0.8f;
    private static final double CHEST = 0.62;

    private boolean retracting;
    private double ropeLength;
    private double winch;
    private int reelTicks;

    public HarpoonEntity(EntityType<? extends HarpoonEntity> type, Level level) {
        super(type, level);
    }

    public HarpoonEntity(LivingEntity owner, Level level) {
        super(CreateHighSeas.HARPOON.get(), owner, level);
    }

    @Nullable
    public static HarpoonEntity of(Entity owner) {
        for (HarpoonEntity harpoon : active(owner.level()))
            if (harpoon.level() == owner.level() && !harpoon.isRemoved() && harpoon.getOwner() == owner)
                return harpoon;
        return null;
    }

    @Nullable
    public static HarpoonEntity impaling(Entity target) {
        for (HarpoonEntity harpoon : active(target.level()))
            if (harpoon.level() == target.level() && !harpoon.isRemoved() && harpoon.impaledId() == target.getId())
                return harpoon;
        return null;
    }

    public static void forgetOthers(Level level) {
        CLIENT_ACTIVE.removeIf(harpoon -> harpoon.level() != level);
    }

    private static Set<HarpoonEntity> active(Level level) {
        return level.isClientSide ? CLIENT_ACTIVE : ACTIVE;
    }

    public static void struggle(ServerPlayer player) {
        HarpoonEntity harpoon = impaling(player);
        if (harpoon == null)
            return;

        float struggle = harpoon.struggle() + 1 / ESCAPE_PRESSES;
        if (struggle < 1) {
            harpoon.entityData.set(STRUGGLE, struggle);
            return;
        }

        player.hurt(player.damageSources().generic(), 2);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RETURN,
                SoundSource.PLAYERS, 1.0f, 0.8f);
        harpoon.discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(IMPALED, -1);
        builder.define(STUCK, false);
        builder.define(GRAPPLING, false);
        builder.define(TWIST, 0f);
        builder.define(TILT, 0f);
        builder.define(STRUGGLE, 0f);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        active(level()).add(this);
    }

    @Override
    public void tick() {
        if (!level().isClientSide && !ownerInReach()) {
            discard();
            return;
        }

        if (reelTicks > 0)
            reelTicks--;

        Entity target = impaled();
        if (impaledId() >= 0) {
            if (target == null || !target.isAlive()) {
                if (!level().isClientSide)
                    discard();
                return;
            }

            baseTick();
            setPos(chest(target));
            setDeltaMovement(Vec3.ZERO);
            if (!level().isClientSide)
                hold(target);
            return;
        }

        if (retracting) {
            baseTick();
            retract();
            return;
        }

        if (isStuck()) {
            baseTick();
            if (reelTicks > 0 && !level().isClientSide) {
                setPos(Sable.HELPER.projectOutOfSubLevel(level(), position()));
                entityData.set(STUCK, false);
                retracting = true;
            } else if (isGrappling() && getOwner() instanceof ServerPlayer owner) {
                owner.resetFallDistance();
                ((FlyingTicksAccessor) owner.connection).createhighseas$setAboveGroundTickCount(0);
            }
            return;
        }

        super.tick();
        if (isInWater())
            setDeltaMovement(getDeltaMovement().scale(WATER_DRAG));
        if (reelTicks > 0 && !level().isClientSide)
            retracting = true;
    }

    private boolean ownerInReach() {
        if (!(getOwner() instanceof Player owner) || !owner.isAlive() || owner.level() != level())
            return false;
        if (!(owner.getMainHandItem().getItem() instanceof HarpoonItem)
                && !(owner.getOffhandItem().getItem() instanceof HarpoonItem))
            return false;
        return worldPosition().distanceTo(owner.position()) < MAX_RANGE;
    }

    private void hold(Entity target) {
        if (target instanceof Player)
            entityData.set(STRUGGLE, Math.max(0, struggle() - ESCAPE_DECAY));

        if (reelTicks <= 0 || !(getOwner() instanceof Player owner))
            return;

        Vec3 toOwner = owner.position().add(0, owner.getBbHeight() / 2, 0)
                .subtract(target.position().add(0, target.getBbHeight() / 2, 0));
        if (toOwner.length() < CLOSE_ENOUGH)
            return;

        Vec3 pull = toOwner.normalize().scale(PULL);
        target.setDeltaMovement(target.getDeltaMovement().scale(0.5).add(pull).add(0, 0.04, 0));
        target.hasImpulse = true;
        target.hurtMarked = true;
    }

    private void retract() {
        if (!(getOwner() instanceof Player owner))
            return;

        Vec3 toOwner = owner.getEyePosition().subtract(position());
        double distance = toOwner.length();
        if (distance < CLOSE_ENOUGH) {
            if (!level().isClientSide)
                discard();
            return;
        }

        Vec3 step = toOwner.scale(Math.min(1, RETRACT / distance));
        setDeltaMovement(step);
        setPos(position().add(step));
    }

    public void reel() {
        reelTicks = 2;
    }

    public void grapple(boolean pulling) {
        entityData.set(GRAPPLING, pulling);
    }

    public void pullOwner(Player owner) {
        Vec3 way = worldPosition().subtract(chest(owner));
        double distance = way.length();
        winch = Math.min(WINCH_SPEED, winch + WINCH_ACCELERATION);
        ropeLength = Math.max(SHORTEST_ROPE, Math.max(ropeLength - winch, distance - ROPE_STRETCH));

        Vec3 motion = owner.getDeltaMovement();
        if (!owner.onGround() && !owner.isInWater() && !owner.getAbilities().flying && !owner.isFallFlying())
            motion = motion.multiply(SWING, 1, SWING);

        double stretch = distance - ropeLength;
        if (stretch > 0) {
            Vec3 rope = way.scale(1 / distance);
            motion = motion.add(rope.scale(Math.max(0, stretch - motion.dot(rope))));
        }
        owner.setDeltaMovement(motion);
    }

    public void tighten(Player owner) {
        ropeLength = worldPosition().distanceTo(chest(owner));
        winch = 0;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level().isClientSide)
            return;

        Entity target = hit.getEntity();
        Entity owner = getOwner();
        target.hurt(damageSources().trident(this, owner == null ? this : owner), DAMAGE);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.0f, 0.8f);

        if (!target.isAlive()) {
            discard();
            return;
        }

        Vec3 motion = getDeltaMovement();
        float yaw = (float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG);
        float body = target instanceof LivingEntity living ? living.yBodyRot : target.getYRot();
        entityData.set(TWIST, yaw - body);
        entityData.set(TILT, (float) (Mth.atan2(motion.y, motion.horizontalDistance()) * Mth.RAD_TO_DEG));
        entityData.set(IMPALED, target.getId());
        setDeltaMovement(Vec3.ZERO);
        noPhysics = true;
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        Vec3 motion = getDeltaMovement();
        Vec3 back = motion.normalize().scale(0.6);
        setPos(hit.getLocation().subtract(back));
        setDeltaMovement(Vec3.ZERO);
        entityData.set(STUCK, true);
        noPhysics = true;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 1.0f,
                0.8f);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && entity != getOwner() && !(entity instanceof HarpoonEntity);
    }

    @Nullable
    public Entity impaled() {
        int id = impaledId();
        return id < 0 ? null : level().getEntity(id);
    }

    public int impaledId() {
        return entityData.get(IMPALED);
    }

    public boolean isStuck() {
        return entityData.get(STUCK);
    }

    public boolean isGrappling() {
        return entityData.get(GRAPPLING);
    }

    public float twist() {
        return entityData.get(TWIST);
    }

    public float tilt() {
        return entityData.get(TILT);
    }

    public float struggle() {
        return entityData.get(STRUGGLE);
    }

    public Vec3 worldPosition() {
        return Sable.HELPER.projectOutOfSubLevel(level(), position());
    }

    public static Vec3 chest(Entity target) {
        return target.position().add(0, target.getBbHeight() * CHEST, 0);
    }

    public static Vec3 chest(Entity target, float partialTicks) {
        return target.getPosition(partialTicks).add(0, target.getBbHeight() * CHEST, 0);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            ACTIVE.remove(this);
            if (getOwner() instanceof ServerPlayer owner)
                reload(owner);
        }

        super.remove(reason);
    }

    @Override
    public void onClientRemoval() {
        CLIENT_ACTIVE.remove(this);
        super.onClientRemoval();
    }

    private static void reload(ServerPlayer owner) {
        owner.getCooldowns().addCooldown(CreateHighSeas.HARPOON_ITEM.get(), RELOAD_TICKS);
        owner.level().playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.CROSSBOW_LOADING_MIDDLE,
                SoundSource.PLAYERS, 1.0f, 0.8f);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(owner, new HarpoonReloadPayload(owner.getId(), false));
    }
}
