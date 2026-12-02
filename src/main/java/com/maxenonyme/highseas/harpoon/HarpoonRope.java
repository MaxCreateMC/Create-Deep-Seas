package com.maxenonyme.highseas.harpoon;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class HarpoonRope {

    private static final Set<HarpoonPlunger> PLUNGERS = ConcurrentHashMap.newKeySet();
    private static final Map<HarpoonPlunger, List<Vec3>> LAST_PATHS = new ConcurrentHashMap<>();
    private static final Map<HarpoonPlunger, AABB> ROPE_BOUNDS = new ConcurrentHashMap<>();

    private static final double CORRECTION_RATE = 4.0;
    private static final double MAX_CORRECTION = 8.0;
    private static final double MAX_ACCELERATION = 16.0;
    private static final double ROPE_STEP = 0.5;
    private static final double MAX_SAG = 4.0;
    private static final double ROPE_RADIUS = 0.125;
    private static final double KNOT_SPACING = 0.2;

    public static void track(HarpoonPlunger plunger) {
        PLUNGERS.add(plunger);
    }

    public static void untrack(HarpoonPlunger plunger) {
        PLUNGERS.remove(plunger);
    }

    public static List<Vec3> path(Vec3 start, Vec3 end, double sag) {
        Vec3 span = end.subtract(start);
        double length = span.length();
        List<Vec3> points = new ArrayList<>();
        points.add(start);
        for (double along = 0.01; along < length; along += ROPE_STEP) {
            double delta = along / length;
            double drop = sag * 4 * delta * (1 - delta);
            points.add(start.add(span.scale(delta)).subtract(0, drop, 0));
        }

        points.add(end);
        return points;
    }

    public static double sag(HarpoonPlunger plunger, double span) {
        if (!plunger.isPlunged())
            return 0;

        return Math.min(MAX_SAG, Math.max(0, plunger.ropeLength() - span));
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        PLUNGERS.removeIf(plunger -> plunger.isRemoved()
                || level.isClientSide && plunger.level().isClientSide && plunger.level() != level);
        LAST_PATHS.keySet().retainAll(PLUNGERS);
        ROPE_BOUNDS.keySet().retainAll(PLUNGERS);

        for (HarpoonPlunger plunger : PLUNGERS) {
            if (plunger.level() != level)
                continue;

            List<Vec3> path = plunger.isPlunged() ? plunger.ropePath() : List.of();
            if (path.size() < 2) {
                LAST_PATHS.remove(plunger);
                ROPE_BOUNDS.remove(plunger);
                continue;
            }

            AABB bounds = new AABB(path.getFirst(), path.getLast());
            for (Vec3 point : path)
                bounds = bounds.minmax(new AABB(point, point));
            ROPE_BOUNDS.put(plunger, bounds.inflate(ROPE_RADIUS));

            List<Vec3> last = LAST_PATHS.put(plunger, path);
            if (last == null || last.size() < 2)
                continue;

            for (Vec3 point : last)
                bounds = bounds.minmax(new AABB(point, point));

            for (Entity entity : level.getEntities((Entity) null, bounds.inflate(1), entity -> rides(entity, level)))
                carry(entity, path, last);
        }
    }

    private static boolean rides(Entity entity, Level level) {
        if (!entity.isAlive() || entity.isPassenger() || entity.isSpectator() || entity instanceof HarpoonPlunger)
            return false;

        if (level.isClientSide)
            return entity instanceof Player player && player.isLocalPlayer();

        return !(entity instanceof Player);
    }

    private static void carry(Entity entity, List<Vec3> path, List<Vec3> last) {
        Vec3 feet = entity.position();
        double reach = ROPE_RADIUS + entity.getBbWidth() / 2;
        for (int i = 0; i < last.size() - 1; i++) {
            Vec3 a = last.get(i);
            Vec3 b = last.get(i + 1);
            double along = along(a, b, feet);
            Vec3 point = a.lerp(b, along);
            double rise = point.y + ROPE_RADIUS - feet.y;
            if (rise < -0.1 || rise > 0.6 || feet.subtract(point).horizontalDistance() > reach)
                continue;

            Vec3 after = sample(path, (i + along) / (last.size() - 1));
            Vec3 shift = after.subtract(point);
            double top = after.y + ROPE_RADIUS;
            entity.setPos(feet.x + shift.x, Math.max(feet.y + shift.y, top), feet.z + shift.z);

            Vec3 motion = entity.getDeltaMovement();
            if (motion.y < 0)
                entity.setDeltaMovement(motion.x, 0, motion.z);

            entity.setOnGround(true);
            entity.resetFallDistance();
            return;
        }
    }

    private static double along(Vec3 a, Vec3 b, Vec3 point) {
        Vec3 span = b.subtract(a);
        double length = span.lengthSqr();
        if (length < 1.0e-6)
            return 0;

        return Mth.clamp(point.subtract(a).dot(span) / length, 0, 1);
    }

    private static Vec3 sample(List<Vec3> path, double fraction) {
        double index = Mth.clamp(fraction, 0, 1) * (path.size() - 1);
        int i = Math.min((int) index, path.size() - 2);
        return path.get(i).lerp(path.get(i + 1), index - i);
    }

    public static List<VoxelShape> withRope(Entity entity, AABB area, List<VoxelShape> shapes) {
        if (PLUNGERS.isEmpty() || entity instanceof HarpoonPlunger)
            return shapes;

        List<VoxelShape> collisions = shapes;
        for (HarpoonPlunger plunger : PLUNGERS) {
            AABB bounds = ROPE_BOUNDS.get(plunger);
            List<Vec3> points = LAST_PATHS.get(plunger);
            if (plunger.level() != entity.level() || bounds == null || points == null || !bounds.intersects(area))
                continue;

            for (int i = 0; i < points.size() - 1; i++) {
                Vec3 a = points.get(i);
                Vec3 b = points.get(i + 1);
                if (!new AABB(a, b).inflate(ROPE_RADIUS).intersects(area))
                    continue;

                int knots = Math.max(1, (int) Math.ceil(a.distanceTo(b) / KNOT_SPACING));
                for (int knot = 0; knot <= knots; knot++) {
                    Vec3 point = a.lerp(b, knot / (double) knots);
                    AABB box = new AABB(point, point).inflate(ROPE_RADIUS);
                    if (!box.intersects(area))
                        continue;

                    if (collisions == shapes)
                        collisions = new ArrayList<>(shapes);
                    collisions.add(Shapes.create(box));
                }
            }
        }

        return collisions;
    }

    public static void onPhysicsTick(ForgeSablePrePhysicsTickEvent event) {
        if (PLUNGERS.isEmpty())
            return;

        SubLevelPhysicsSystem system = event.getPhysicsSystem();
        ServerLevel level = system.getLevel();
        for (HarpoonPlunger plunger : PLUNGERS) {
            if (plunger.level() != level || plunger.isRemoved() || !plunger.isPlunged())
                continue;

            HarpoonLauncherBlockEntity launcher = plunger.launcher();
            if (launcher != null)
                pull(system, level, plunger, launcher, event.getTimeStep());
        }
    }

    private static void pull(SubLevelPhysicsSystem system, ServerLevel level, HarpoonPlunger plunger,
            HarpoonLauncherBlockEntity launcher, double timeStep) {
        Vec3 plungerLocal = plunger.attachment();
        Vec3 mouthLocal = launcher.mouth();
        ServerSubLevel plungerShip = ship(Sable.HELPER.getContaining(plunger));
        ServerSubLevel launcherShip = ship(Sable.HELPER.getContaining(level, mouthLocal));
        if (plungerShip == launcherShip)
            return;

        Vector3d plungerWorld = world(plungerShip, plungerLocal);
        Vector3d mouthWorld = world(launcherShip, mouthLocal);
        Vector3d direction = mouthWorld.sub(plungerWorld, new Vector3d());
        double span = direction.length();
        double stretch = span - launcher.ropeLength();
        if (stretch <= 0 || span < 1.0e-4)
            return;

        direction.div(span);

        Vector3d plungerVelocity = velocity(level, plungerShip, plungerLocal);
        Vector3d mouthVelocity = velocity(level, launcherShip, mouthLocal);
        double separating = mouthVelocity.sub(plungerVelocity).dot(direction);
        double pull = Math.min(separating + Math.min(stretch * CORRECTION_RATE, MAX_CORRECTION),
                MAX_ACCELERATION * timeStep);
        if (pull <= 0)
            return;

        double inverseMass = inverseMass(plungerShip, plungerLocal, direction)
                + inverseMass(launcherShip, mouthLocal, direction);
        if (inverseMass <= 0)
            return;

        Vector3d impulse = direction.mul(pull / inverseMass, new Vector3d());
        push(system, plungerShip, plungerLocal, impulse);
        push(system, launcherShip, mouthLocal, impulse.negate(new Vector3d()));
    }

    private static ServerSubLevel ship(SubLevel subLevel) {
        return subLevel instanceof ServerSubLevel server ? server : null;
    }

    private static Vector3d world(ServerSubLevel ship, Vec3 local) {
        Vec3 position = ship == null ? local : ship.logicalPose().transformPosition(local);
        return new Vector3d(position.x, position.y, position.z);
    }

    private static Vector3d velocity(ServerLevel level, ServerSubLevel ship, Vec3 local) {
        if (ship == null)
            return new Vector3d();

        return Sable.HELPER.getVelocity(level, ship, new Vector3d(local.x, local.y, local.z), new Vector3d());
    }

    private static double inverseMass(ServerSubLevel ship, Vec3 local, Vector3d direction) {
        if (ship == null)
            return 0;

        Vector3d localDirection = ship.logicalPose().transformNormalInverse(direction, new Vector3d());
        return ship.getMassTracker().getInverseNormalMass(new Vector3d(local.x, local.y, local.z), localDirection);
    }

    private static void push(SubLevelPhysicsSystem system, ServerSubLevel ship, Vec3 local, Vector3d impulse) {
        if (ship == null)
            return;

        RigidBodyHandle handle = system.getPhysicsHandle(ship);
        if (handle == null || !handle.isValid())
            return;

        Vector3d localImpulse = ship.logicalPose().transformNormalInverse(impulse, new Vector3d());
        handle.applyImpulseAtPoint(new Vector3d(local.x, local.y, local.z), localImpulse);
    }
}
