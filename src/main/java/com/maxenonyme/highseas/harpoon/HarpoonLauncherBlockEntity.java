package com.maxenonyme.highseas.harpoon;

import com.maxenonyme.createsubmarine.submarine.network.CameraShakePayload;
import com.maxenonyme.highseas.CreateHighSeas;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.ryanhcode.sable.Sable;
import dev.simulated_team.simulated.index.SimSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.UUID;

public class HarpoonLauncherBlockEntity extends KineticBlockEntity {

    public static final int WIND_TICKS = 60;

    private static final float JAMMED_STRESS = 1.0e7f;
    private static final double LAUNCH_SPEED = 1.35 * 1.4;
    private static final double MOUTH_OFFSET = 0.625;
    private static final double REEL_PER_RPM = 0.4 / 256;
    private static final double SHORTEST_ROPE = 1.5;
    private static final double SHAKE_RANGE = 16;
    private static final double SHAKE = 1.2;
    private static final int LOST_TICKS = 40;

    private int wound;
    private int windDirection = 1;
    private boolean winding;
    private UUID plunger;
    private double ropeLength;
    private int missingTicks;

    private float spool;
    private float spoolO;
    private float pendingSpool;
    private double lastRopeOut = -1;
    private boolean spooled;

    public HarpoonLauncherBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static Vec3 mouthOf(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(HarpoonLauncherBlock.FACING);
        return Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(facing.getNormal()).scale(MOUTH_OFFSET));
    }

    public Vec3 mouth() {
        return mouthOf(worldPosition, getBlockState());
    }

    public boolean isLoaded() {
        return getBlockState().getValue(HarpoonLauncherBlock.LOADED);
    }

    public boolean owns(HarpoonPlunger entity) {
        return entity.getUUID().equals(plunger);
    }

    public double ropeLength() {
        return ropeLength;
    }

    public void unspool(double ropeOut) {
        if (lastRopeOut >= 0)
            pendingSpool += (float) (ropeOut - lastRopeOut);
        lastRopeOut = ropeOut;
        spooled = true;
    }

    public float spool(float partialTicks) {
        return Mth.lerp(partialTicks, spoolO, spool);
    }

    @Override
    public void tick() {
        super.tick();

        if (level != null && level.isClientSide) {
            spoolO = spool;
            spool += pendingSpool;
            pendingSpool = 0;
            if (!spooled)
                lastRopeOut = -1;
            spooled = false;
            return;
        }

        if (level == null || isLoaded())
            return;

        if (plunger != null) {
            reel();
            return;
        }

        wind();
    }

    private void wind() {
        float speed = getSpeed();
        if (speed == 0) {
            winding = false;
            return;
        }

        if (!winding)
            level.playSound(null, worldPosition, CreateHighSeas.HARPOON_LAUNCHER_WIND_SOUND.get(), SoundSource.BLOCKS,
                    1.0f, 1.0f);

        winding = true;
        windDirection = speed > 0 ? 1 : -1;
        wound++;

        if (wound >= WIND_TICKS) {
            wound = 0;
            winding = false;
            setLoaded(true);
            level.playSound(null, worldPosition, SoundEvents.CROSSBOW_LOADING_END.value(), SoundSource.BLOCKS, 1.0f,
                    0.7f);
        }

        setChanged();
    }

    private void reel() {
        HarpoonPlunger entity = plungerEntity();
        if (entity == null) {
            if (++missingTicks < LOST_TICKS)
                return;

            plunger = null;
            missingTicks = 0;
            setChanged();
            return;
        }

        missingTicks = 0;
        if (!entity.isPlunged())
            return;

        double span = entity.ropeSpan();
        double before = ropeLength;
        float speed = getSpeed();
        boolean reeling = getBlockState().getValue(HarpoonLauncherBlock.POWERED) && speed != 0
                && (speed > 0 ? 1 : -1) == -windDirection;
        if (reeling)
            ropeLength = Math.max(SHORTEST_ROPE, Math.min(ropeLength, span) - Math.abs(speed) * REEL_PER_RPM);
        else
            ropeLength = Math.max(ropeLength, span);

        entity.setRopeLength((float) ropeLength);
        if (ropeLength != before)
            setChanged();
    }

    public void onSignal(boolean powered) {
        if (powered)
            fire();
        else
            release();
    }

    private void fire() {
        if (!isLoaded())
            return;

        Direction facing = getBlockState().getValue(HarpoonLauncherBlock.FACING);
        Vec3 mouth = mouth();
        Vec3 start = Sable.HELPER.projectOutOfSubLevel(level, mouth);
        Vec3 aim = Sable.HELPER.projectOutOfSubLevel(level, mouth.add(Vec3.atLowerCornerOf(facing.getNormal())))
                .subtract(start)
                .normalize();

        HarpoonPlunger entity = new HarpoonPlunger(CreateHighSeas.HARPOON_PLUNGER.get(), level);
        entity.launch(start, aim.scale(LAUNCH_SPEED), worldPosition);
        level.addFreshEntity(entity);

        plunger = entity.getUUID();
        ropeLength = 0;
        level.playSound(null, worldPosition, SimSoundEvents.PLUNGER_LAUNCH.event(), SoundSource.BLOCKS, 1.0f, 0.8f);
        level.playSound(null, worldPosition, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 1.0f, 0.6f);
        setLoaded(false);

        if (level instanceof ServerLevel server)
            recoil(server, start, aim);
    }

    private void recoil(ServerLevel server, Vec3 start, Vec3 aim) {
        Vec3 smoke = start.add(aim.scale(0.3));
        server.sendParticles(ParticleTypes.POOF, smoke.x, smoke.y, smoke.z, 8, 0.15, 0.15, 0.15, 0.04);
        server.sendParticles(ParticleTypes.LARGE_SMOKE, smoke.x, smoke.y, smoke.z, 4, 0.1, 0.1, 0.1, 0.02);

        for (ServerPlayer player : server.players()) {
            double distance = player.position().distanceTo(start);
            if (distance < SHAKE_RANGE)
                PacketDistributor.sendToPlayer(player,
                        new CameraShakePayload((float) (SHAKE * (1 - distance / SHAKE_RANGE)), 6));
        }
    }

    private void release() {
        HarpoonPlunger entity = plungerEntity();
        if (entity != null)
            entity.discard();

        plunger = null;
        setChanged();
    }

    public void onPlunged(double span) {
        ropeLength = span;
        setChanged();
    }

    private HarpoonPlunger plungerEntity() {
        if (plunger == null || !(level instanceof ServerLevel server))
            return null;

        return server.getEntity(plunger) instanceof HarpoonPlunger entity ? entity : null;
    }

    private void setLoaded(boolean loaded) {
        level.setBlock(worldPosition, getBlockState().setValue(HarpoonLauncherBlock.LOADED, loaded), 3);

        if (hasNetwork())
            getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
    }

    @Override
    public float calculateStressApplied() {
        float impact = super.calculateStressApplied();
        if (!isLoaded())
            return impact;

        lastStressApplied = JAMMED_STRESS;
        return JAMMED_STRESS;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("Wound", wound);
        tag.putInt("WindDirection", windDirection);
        tag.putDouble("RopeLength", ropeLength);
        if (plunger != null)
            tag.putUUID("Plunger", plunger);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        wound = tag.getInt("Wound");
        windDirection = tag.getInt("WindDirection") < 0 ? -1 : 1;
        ropeLength = tag.getDouble("RopeLength");
        plunger = tag.hasUUID("Plunger") ? tag.getUUID("Plunger") : null;
    }
}
