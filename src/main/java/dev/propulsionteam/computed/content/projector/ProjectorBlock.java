package dev.propulsionteam.computed.content.projector;

import java.util.EnumMap;
import java.util.Map;

import com.mojang.serialization.MapCodec;
import dev.propulsionteam.computed.content.ComputedRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ProjectorBlock extends BaseEntityBlock {
    public static final MapCodec<ProjectorBlock> CODEC = simpleCodec(ProjectorBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        double[][] boxes = {
                {3, 1, 4, 13, 7, 14},
                {5, 1, 2, 11, 7, 4},
                {6, 2, 0, 10, 6, 2},
                {4, 0, 5, 12, 1, 13},
        };
        for (Direction direction : Direction.values()) {
            VoxelShape shape = Shapes.empty();
            for (double[] box : boxes) {
                shape = Shapes.or(shape, rotated(box, direction));
            }
            SHAPES.put(direction, shape);
        }
    }

    public ProjectorBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Rotates a box authored for the north-facing model (pixel units) onto another facing. */
    private static VoxelShape rotated(double[] b, Direction facing) {
        double[] lo = turn(b[0] - 8, b[1] - 8, b[2] - 8, facing);
        double[] hi = turn(b[3] - 8, b[4] - 8, b[5] - 8, facing);
        return Shapes.box(
                (Math.min(lo[0], hi[0]) + 8) / 16, (Math.min(lo[1], hi[1]) + 8) / 16, (Math.min(lo[2], hi[2]) + 8) / 16,
                (Math.max(lo[0], hi[0]) + 8) / 16, (Math.max(lo[1], hi[1]) + 8) / 16, (Math.max(lo[2], hi[2]) + 8) / 16);
    }

    /** Rotates a vector authored for the north-facing model onto the given facing. */
    public static double[] turn(double x, double y, double z, Direction facing) {
        return switch (facing) {
            case EAST -> new double[] {-z, y, x};
            case SOUTH -> new double[] {-x, y, -z};
            case WEST -> new double[] {z, y, -x};
            case UP -> new double[] {x, -z, y};
            case DOWN -> new double[] {x, z, -y};
            default -> new double[] {x, y, z};
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        refresh(level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
            BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        refresh(level, pos);
    }

    private static void refresh(Level level, BlockPos pos) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ProjectorBlockEntity projector) {
            projector.refreshPower();
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ProjectorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide || type != ComputedRegistries.PROJECTOR_BLOCK_ENTITY.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof ProjectorBlockEntity projector) {
                projector.serverTick();
            }
        };
    }
}
