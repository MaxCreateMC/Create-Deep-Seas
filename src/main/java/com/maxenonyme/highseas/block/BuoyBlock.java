package com.maxenonyme.highseas.block;

import com.maxenonyme.highseas.CreateHighSeas;
import com.maxenonyme.highseas.block.entity.BuoyBlockEntity;
import com.maxenonyme.highseas.block.entity.BuoySeatEntity;
import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.simulated_team.simulated.content.items.rope.RopeItem.RopeItem;
import java.util.Set;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public class BuoyBlock extends Block implements EntityBlock {

    public static final MapCodec<BuoyBlock> CODEC = simpleCodec(BuoyBlock::new);

    public static final BooleanProperty ROPED =
            BooleanProperty.create("roped");

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, -6, 16, 5, 0),
            Block.box(0, 0, 16, 16, 5, 22),
            Block.box(-6, 0, -6, 0, 5, 22),
            Block.box(16, 0, -6, 22, 5, 22));

    private static final VoxelShape COLLISION = Block.box(0.0, 0.0, 0.0, 16.0, 5.0, 16.0);

    private static final double SEAT_DROP = -0.5375;
    private static final double SEAT_X = 0.5;
    private static final double SEAT_Z = 0.5;

    public BuoyBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ROPED, false));
    }

    @Override
    protected void createBlockStateDefinition(
            StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROPED);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BuoyBlockEntity be) {
            be.destroy();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BuoyBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (type != CreateHighSeas.BUOY_BE.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> ((BuoyBlockEntity) be).tick();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isPassenger() || player.isShiftKeyDown() || holdsRope(player)) {
            return InteractionResult.PASS;
        }
        BuoySeatEntity seat = new BuoySeatEntity(level);
        seat.setBuoy(pos);
        seat.setPos(pos.getX() + SEAT_X, pos.getY() + SEAT_DROP, pos.getZ() + SEAT_Z);
        seat.setYRot(Direction.NORTH.toYRot());
        if (!level.addFreshEntity(seat)) {
            return InteractionResult.PASS;
        }
        if (!player.startRiding(seat, true)) {
            seat.discard();
            return InteractionResult.PASS;
        }
        return InteractionResult.CONSUME;
    }

    private static BlockState wool(RandomSource random) {
        return random.nextBoolean() ? Blocks.RED_WOOL.defaultBlockState() : Blocks.WHITE_WOOL.defaultBlockState();
    }

    @Override
    public boolean addLandingEffects(BlockState state, ServerLevel level, BlockPos pos, BlockState state2,
            LivingEntity entity, int count) {
        int red = count / 2;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_WOOL.defaultBlockState()).setPos(pos),
                entity.getX(), entity.getY(), entity.getZ(), red, 0.0, 0.0, 0.0, 0.15);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.WHITE_WOOL.defaultBlockState()).setPos(pos),
                entity.getX(), entity.getY(), entity.getZ(), count - red, 0.0, 0.0, 0.0, 0.15);
        return true;
    }

    @Override
    public boolean addRunningEffects(BlockState state, Level level, BlockPos pos, Entity entity) {
        RandomSource random = entity.getRandom();
        Vec3 motion = entity.getDeltaMovement();
        double x = entity.getX() + (random.nextDouble() - 0.5) * entity.getBbWidth();
        double z = entity.getZ() + (random.nextDouble() - 0.5) * entity.getBbWidth();
        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, wool(random)).setPos(pos),
                x, entity.getY() + 0.1, z, motion.x * -4.0, 1.5, motion.z * -4.0);
        return true;
    }

    @Override
    public void initializeClient(Consumer<IClientBlockExtensions> consumer) {
        consumer.accept(new IClientBlockExtensions() {
            @Override
            public boolean addHitEffects(BlockState state, Level level, HitResult target, ParticleEngine manager) {
                if (!(target instanceof BlockHitResult hit) || !(level instanceof ClientLevel client)) {
                    return true;
                }
                BlockPos pos = hit.getBlockPos();
                AABB box = COLLISION.bounds();
                RandomSource random = level.random;
                double x = pos.getX() + box.minX + 0.1 + random.nextDouble() * (box.maxX - box.minX - 0.2);
                double y = pos.getY() + box.minY + 0.1 + random.nextDouble() * (box.maxY - box.minY - 0.2);
                double z = pos.getZ() + box.minZ + 0.1 + random.nextDouble() * (box.maxZ - box.minZ - 0.2);
                switch (hit.getDirection()) {
                    case DOWN -> y = pos.getY() + box.minY - 0.1;
                    case UP -> y = pos.getY() + box.maxY + 0.1;
                    case NORTH -> z = pos.getZ() + box.minZ - 0.1;
                    case SOUTH -> z = pos.getZ() + box.maxZ + 0.1;
                    case WEST -> x = pos.getX() + box.minX - 0.1;
                    case EAST -> x = pos.getX() + box.maxX + 0.1;
                }
                BlockState wool = wool(random);
                manager.add(new TerrainParticle(client, x, y, z, 0.0, 0.0, 0.0, wool, pos)
                        .updateSprite(wool, pos).setPower(0.2F).scale(0.6F));
                return true;
            }

            @Override
            public boolean addDestroyEffects(BlockState state, Level level, BlockPos pos, ParticleEngine manager) {
                if (!(level instanceof ClientLevel client)) {
                    return true;
                }
                AABB box = COLLISION.bounds();
                int nx = Math.max(2, Mth.ceil(box.getXsize() / 0.25));
                int ny = Math.max(2, Mth.ceil(box.getYsize() / 0.25));
                int nz = Math.max(2, Mth.ceil(box.getZsize() / 0.25));
                for (int i = 0; i < nx; i++) {
                    for (int j = 0; j < ny; j++) {
                        for (int k = 0; k < nz; k++) {
                            double fx = (i + 0.5) / nx;
                            double fy = (j + 0.5) / ny;
                            double fz = (k + 0.5) / nz;
                            BlockState wool = wool(level.random);
                            manager.add(new TerrainParticle(client,
                                    pos.getX() + box.minX + fx * box.getXsize(),
                                    pos.getY() + box.minY + fy * box.getYsize(),
                                    pos.getZ() + box.minZ + fz * box.getZsize(),
                                    fx - 0.5, fy - 0.5, fz - 0.5, wool, pos).updateSprite(wool, pos));
                        }
                    }
                }
                return true;
            }
        });
    }

    private static boolean holdsRope(Player player) {
        return player.getMainHandItem()
                .getItem() instanceof RopeItem
                || player.getOffhandItem()
                        .getItem() instanceof RopeItem;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        setAfloat(level, pos);
    }

    public static void setAfloat(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof BuoyBlock)) {
            return;
        }
        SubLevelAccess current =
                SableCompanion.INSTANCE.getContaining(level, pos);
        if (current instanceof ServerSubLevel already) {
            BoundingBox3ic bb = already.getPlot().getBoundingBox();
            if (bb != null && bb.minX() == bb.maxX() && bb.minY() == bb.maxY() && bb.minZ() == bb.maxZ()) {
                return;
            }
        }

        try {
            BoundingBox3i bounds =
                    new BoundingBox3i(pos.getX(), pos.getY(), pos.getZ(),
                            pos.getX(), pos.getY(), pos.getZ());

            SubLevelAssemblyHelper.assembleBlocks(level, pos, Set.of(pos), bounds);
        } catch (Exception e) {
            CreateHighSeas.LOGGER.warn("Buoy at {} could not be floated", pos, e);
        }
    }
}
