package com.maxenonyme.highseas.harpoon;

import com.maxenonyme.highseas.CreateHighSeas;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;

public class HarpoonLauncherBlock extends DirectionalAxisKineticBlock implements IBE<HarpoonLauncherBlockEntity> {

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty LOADED = BooleanProperty.create("loaded");

    private static final VoxelShaper SHAPE = VoxelShaper.forDirectional(
            Shapes.or(Block.box(0, 0, 0, 16, 12, 16), Block.box(3.5, 12, 3.5, 12.5, 16, 12.5)), Direction.UP);

    public HarpoonLauncherBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POWERED, false).setValue(LOADED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED, LOADED);
        super.createBlockStateDefinition(builder);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context)
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from,
            boolean moving) {
        if (level.isClientSide)
            return;

        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED))
            return;

        level.setBlock(pos, state.setValue(POWERED, powered), 2);
        withBlockEntityDo(level, pos, launcher -> launcher.onSignal(powered));
    }

    public static Quaternionf orientation(BlockState state) {
        Direction facing = state.getValue(FACING);
        boolean first = state.getValue(AXIS_ALONG_FIRST_COORDINATE);
        int x = switch (facing) {
            case UP -> 0;
            case DOWN -> 180;
            default -> 90;
        };
        int y = switch (facing) {
            case UP, DOWN -> first ? 0 : 90;
            case NORTH -> 0;
            case SOUTH -> 180;
            case WEST -> 270;
            case EAST -> 90;
        };

        Quaternionf orientation = new Quaternionf().rotateYXZ(-y * Mth.DEG_TO_RAD, -x * Mth.DEG_TO_RAD, 0);
        boolean turned = facing.getAxis() == Direction.Axis.Z ? !first : facing.getAxis() == Direction.Axis.X && first;
        if (turned)
            orientation.rotateY(Mth.HALF_PI);
        return orientation;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(FACING));
    }

    @Override
    public Class<HarpoonLauncherBlockEntity> getBlockEntityClass() {
        return HarpoonLauncherBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HarpoonLauncherBlockEntity> getBlockEntityType() {
        return CreateHighSeas.HARPOON_LAUNCHER_BE.get();
    }
}
