package com.maxenonyme.createsubmarine.submarine.block.entity;

import com.maxenonyme.createsubmarine.CreateSubmarine;
import com.maxenonyme.vortexengine.light.PointLight;
import com.maxenonyme.vortexengine.light.VortexLights;
import dev.ryanhcode.sable.Sable;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public class HeadlightBlockEntity extends BlockEntity {

    public enum Tint {
        YELLOW(1, 0.8f, 0.4f),
        WHITE(1, 0.95f, 0.85f),
        COLD(0.75f, 0.88f, 1),
        RED(1, 0.2f, 0.15f),
        ORANGE(1, 0.5f, 0.1f),
        GREEN(0.3f, 1, 0.35f),
        CYAN(0.2f, 0.9f, 1),
        BLUE(0.25f, 0.4f, 1),
        PURPLE(0.7f, 0.3f, 1);

        public final float red;
        public final float green;
        public final float blue;

        Tint(float red, float green, float blue) {
            this.red = red;
            this.green = green;
            this.blue = blue;
        }

        public static Tint of(int index) {
            Tint[] all = values();
            return index >= 0 && index < all.length ? all[index] : YELLOW;
        }
    }

    public Tint tint = Tint.YELLOW;
    public int brightness = 100;
    public int angle = 30;
    public int range = 24;

    private Object light;
    private Tint shownTint;

    public HeadlightBlockEntity(BlockPos pos, BlockState state) {
        super(CreateSubmarine.HEADLIGHT_BE.get(), pos, state);
    }

    public void configure(Tint tint, int brightness, int angle, int range) {
        this.tint = tint;
        this.brightness = Mth.clamp(brightness, 0, 200);
        this.angle = Mth.clamp(angle, 5, 120);
        this.range = Mth.clamp(range, 4, 64);
    }

    public void sync() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public void tickClient() {
        if (level instanceof PonderLevel)
            return;

        if (!getBlockState().getValue(BlockStateProperties.POWERED) || !VortexLights.usable()) {
            freeLight();
            return;
        }

        Direction facing = getBlockState().getValue(BlockStateProperties.FACING);
        Vec3 beam = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 origin = Vec3.atCenterOf(worldPosition).add(beam.scale(0.4));
        Vec3 world = Sable.HELPER.projectOutOfSubLevel(level, origin);
        Vec3 ahead = Sable.HELPER.projectOutOfSubLevel(level, origin.add(beam)).subtract(world);

        PointLight point = light instanceof PointLight existing ? existing : VortexLights.add(new PointLight());
        if (shownTint != tint || point != light) {
            point.setColor(tint.red, tint.green, tint.blue);
            shownTint = tint;
        }

        point.setPosition(world.x, world.y, world.z)
                .setRadius(range)
                .setIntensity(brightness / 50f)
                .setBeam(ahead.x, ahead.y, ahead.z, angle / 2f);
        light = point;
    }

    private void freeLight() {
        if (light != null) {
            VortexLights.remove(light);
            light = null;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Tint", tint.ordinal());
        tag.putInt("Brightness", brightness);
        tag.putInt("Angle", angle);
        tag.putInt("Range", range);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        configure(Tint.of(tag.getInt("Tint")),
                tag.contains("Brightness") ? tag.getInt("Brightness") : 100,
                tag.contains("Angle") ? tag.getInt("Angle") : 30,
                tag.contains("Range") ? tag.getInt("Range") : 24);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && level.isClientSide)
            freeLight();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (level != null && level.isClientSide)
            freeLight();
    }
}
