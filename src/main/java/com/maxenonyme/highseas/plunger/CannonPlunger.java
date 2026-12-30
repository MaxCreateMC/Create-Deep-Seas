package com.maxenonyme.highseas.plunger;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.index.SimSoundEvents;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CannonPlunger extends ThrowableProjectile {

    private static final EntityDataAccessor<Boolean> PLUNGED = SynchedEntityData.defineId(CannonPlunger.class,
            EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Direction> PLUNGED_FACE = SynchedEntityData.defineId(CannonPlunger.class,
            EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<BlockPos> PLUNGED_POS = SynchedEntityData.defineId(CannonPlunger.class,
            EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<BlockPos> LAUNCHER = SynchedEntityData.defineId(CannonPlunger.class,
            EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Float> ROPE_LENGTH = SynchedEntityData.defineId(CannonPlunger.class,
            EntityDataSerializers.FLOAT);

    private static final double MAX_RANGE = 96;
    private static final double ATTACHMENT_OFFSET = 0.6;
    private static final int LOST_TICKS = 40;

    List<Vec3> lastPath;
    AABB ropeBounds;

    private boolean tracked;
    private int orphanTicks;

    public CannonPlunger(EntityType<? extends CannonPlunger> type, Level level) {
        super(type, level);
    }

    public void launch(Vec3 start, Vec3 velocity, BlockPos launcher) {
        setPos(start);
        setDeltaMovement(velocity);
        entityData.set(LAUNCHER, launcher);

        double horizontal = velocity.horizontalDistance();
        setYRot((float) Math.toDegrees(Math.atan2(velocity.x, velocity.z)));
        setXRot((float) Math.toDegrees(Math.atan2(velocity.y, horizontal)));
        setOldPosAndRot();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PLUNGED, false);
        builder.define(PLUNGED_FACE, Direction.UP);
        builder.define(PLUNGED_POS, BlockPos.ZERO);
        builder.define(LAUNCHER, BlockPos.ZERO);
        builder.define(ROPE_LENGTH, 0f);
    }

    @Override
    public void tick() {
        Level level = level();
        if (!tracked) {
            PlungerRope.track(this);
            tracked = true;
        }

        super.tick();

        PlungerCannonBlockEntity launcher = launcher();
        if (level.isClientSide) {
            if (launcher != null)
                launcher.unspool(isPlunged() ? ropeLength() : ropeSpan());
        } else if (launcher == null) {
            if (++orphanTicks >= LOST_TICKS) {
                discard();
                return;
            }
        } else if (!launcher.owns(this) || ropeSpan() > MAX_RANGE) {
            discard();
            return;
        } else {
            orphanTicks = 0;
        }

        if (!isPlunged())
            return;

        setDeltaMovement(Vec3.ZERO);
        Vec3 face = Vec3.atLowerCornerOf(plungedFace().getNormal());
        lookAt(EntityAnchorArgument.Anchor.FEET, position().add(face.scale(0.05)));

        BlockPos plungedPos = entityData.get(PLUNGED_POS);
        if (level.isLoaded(plungedPos) && level.getBlockState(plungedPos).isAir()) {
            SubLevel containing = Sable.HELPER.getContaining(this);
            if (containing != null)
                EntitySubLevelUtil.kickEntity(containing, this);

            unplunge();
            level.playSound(null, getX(), getY(), getZ(), SimSoundEvents.PLUNGER_RELEASE.event(), SoundSource.BLOCKS,
                    1.0f, 1.0f);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        noPhysics = true;

        SubLevel subLevel = Sable.HELPER.getContaining(level(), hit.getLocation());
        Vec3 self = position();
        if (subLevel != null)
            self = subLevel.logicalPose().transformPositionInverse(self);

        Vec3 diff = hit.getLocation().subtract(self);
        setDeltaMovement(diff);
        Vec3 nudge = diff.normalize().scale(0.05);
        setPosRaw(self.x - nudge.x, self.y - nudge.y, self.z - nudge.z);

        entityData.set(PLUNGED, true);
        entityData.set(PLUNGED_FACE, hit.getDirection());
        entityData.set(PLUNGED_POS, hit.getBlockPos());

        level().playSound(null, getX(), getY(), getZ(), SimSoundEvents.PLUNGER_PLACE.event(), SoundSource.BLOCKS,
                1.0f, 1.0f);

        PlungerCannonBlockEntity launcher = launcher();
        if (launcher != null)
            launcher.onPlunged(ropeSpan());
    }

    private void unplunge() {
        entityData.set(PLUNGED, false);
        entityData.set(PLUNGED_FACE, Direction.UP);
        entityData.set(PLUNGED_POS, BlockPos.ZERO);
        noPhysics = false;
    }

    @Nullable
    public PlungerCannonBlockEntity launcher() {
        BlockPos pos = entityData.get(LAUNCHER);
        if (!level().isLoaded(pos))
            return null;

        return level().getBlockEntity(pos) instanceof PlungerCannonBlockEntity launcher ? launcher : null;
    }

    public BlockPos launcherPos() {
        return entityData.get(LAUNCHER);
    }

    public boolean isPlunged() {
        return entityData.get(PLUNGED);
    }

    public Direction plungedFace() {
        return entityData.get(PLUNGED_FACE);
    }

    public float ropeLength() {
        return entityData.get(ROPE_LENGTH);
    }

    public void setRopeLength(float length) {
        entityData.set(ROPE_LENGTH, length);
    }

    public Vec3 attachment() {
        if (!isPlunged())
            return position();

        return position().add(Vec3.atLowerCornerOf(plungedFace().getNormal()).scale(ATTACHMENT_OFFSET));
    }

    public double ropeSpan() {
        BlockPos pos = launcherPos();
        BlockState state = level().getBlockState(pos);
        if (!(state.getBlock() instanceof PlungerCannonBlock))
            return 0;

        Vec3 mouth = Sable.HELPER.projectOutOfSubLevel(level(), PlungerCannonBlockEntity.mouthOf(pos, state));
        Vec3 anchor = Sable.HELPER.projectOutOfSubLevel(level(), attachment());
        return mouth.distanceTo(anchor);
    }

    public List<Vec3> ropePath() {
        BlockPos pos = launcherPos();
        BlockState state = level().getBlockState(pos);
        if (!(state.getBlock() instanceof PlungerCannonBlock))
            return List.of();

        Vec3 mouth = Sable.HELPER.projectOutOfSubLevel(level(), PlungerCannonBlockEntity.mouthOf(pos, state));
        Vec3 anchor = Sable.HELPER.projectOutOfSubLevel(level(), attachment());
        return PlungerRope.path(anchor, mouth, PlungerRope.sag(this, mouth.distanceTo(anchor)));
    }

    @Override
    protected AABB makeBoundingBox() {
        AABB box = getDimensions(getPose()).makeBoundingBox(position());
        return box.move(0, -box.getYsize() / 2, 0);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return false;
    }

    @Override
    public boolean skipAttackInteraction(Entity entity) {
        if (entity instanceof Player)
            discard();
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public float getPickRadius() {
        return 0;
    }

    @Override
    public @Nullable ItemStack getPickResult() {
        return null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            PlungerRope.untrack(this);
            playSound(SimSoundEvents.PLUNGER_RELEASE.event(), 1.0f, 0.9f + 0.2f * level().random.nextFloat());
        }

        super.remove(reason);
    }

    @Override
    public void onClientRemoval() {
        PlungerRope.untrack(this);
        super.onClientRemoval();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Plunged", isPlunged());
        tag.putInt("PlungedFace", plungedFace().get3DDataValue());
        tag.put("PlungedPos", NbtUtils.writeBlockPos(entityData.get(PLUNGED_POS)));
        tag.put("Launcher", NbtUtils.writeBlockPos(launcherPos()));
        tag.putFloat("RopeLength", ropeLength());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(PLUNGED, tag.getBoolean("Plunged"));
        entityData.set(PLUNGED_FACE, Direction.from3DDataValue(tag.getInt("PlungedFace")));
        entityData.set(PLUNGED_POS, NbtUtils.readBlockPos(tag, "PlungedPos").orElse(BlockPos.ZERO));
        entityData.set(LAUNCHER, NbtUtils.readBlockPos(tag, "Launcher").orElse(BlockPos.ZERO));
        entityData.set(ROPE_LENGTH, tag.getFloat("RopeLength"));
        noPhysics = isPlunged();
    }
}
