package com.maxenonyme.highseas.mixin;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachment;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachmentPoint;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeStrand;
import dev.simulated_team.simulated.content.items.rope.RopeItem.RopeItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(value = ServerRopeStrand.class, remap = false)
public class RopeReloadMixin {

    @Inject(method = "onAddition", at = @At("HEAD"))
    private void createhighseas$followShip(SubLevelPhysicsSystem physicsSystem, CallbackInfo ci) {
        ServerRopeStrand strand = (ServerRopeStrand) (Object) this;
        RopeAttachment first = strand.getAttachment(RopeAttachmentPoint.START);
        RopeAttachment last = strand.getAttachment(RopeAttachmentPoint.END);
        if (first == null || last == null || first.subLevelID() == null
                || !first.subLevelID().equals(last.subLevelID()))
            return;

        ServerLevel level = physicsSystem.getLevel();
        Vec3 start = createhighseas$anchor(level, first);
        Vec3 end = createhighseas$anchor(level, last);
        List<Vector3d> points = strand.getPoints();
        if (start == null || end == null || points.size() < 2)
            return;

        Vector3d head = new Vector3d(start.x, start.y, start.z).sub(points.getFirst());
        Vector3d tail = new Vector3d(end.x, end.y, end.z).sub(points.getLast());
        if (head.lengthSquared() < 1.0 && tail.lengthSquared() < 1.0)
            return;

        Vector3d shift = new Vector3d();
        for (int i = 0; i < points.size(); i++) {
            head.lerp(tail, i / (double) (points.size() - 1), shift);
            points.get(i).add(shift);
        }
    }

    @Unique
    private static Vec3 createhighseas$anchor(ServerLevel level, RopeAttachment attachment) {
        RopeStrandHolderBehavior holder = RopeItem.getRopeHolder(level, attachment.blockAttachment());
        return holder == null ? null : Sable.HELPER.projectOutOfSubLevel(level, holder.getAttachmentPoint());
    }
}
