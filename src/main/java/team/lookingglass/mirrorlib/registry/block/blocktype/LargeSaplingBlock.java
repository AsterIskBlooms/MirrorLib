package team.lookingglass.mirrorlib.registry.block.blocktype;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import team.lookingglass.mirrorlib.world.grower.LargeTreeGrower;

public class LargeSaplingBlock extends SaplingBlock {
    private static final TreeGrower UNUSED = new TreeGrower(WeightedList.of(), WeightedList.of(), WeightedList.of(), null);

    private final LargeTreeGrower baobabGrower;

    public LargeSaplingBlock(final LargeTreeGrower baobabGrower, final BlockBehaviour.Properties properties) {
        super(UNUSED, properties);
        this.baobabGrower = baobabGrower;
    }

    @Override
    public void advanceTree(final ServerLevel level, final BlockPos pos, final BlockState state, final RandomSource random) {
        if (state.getValue(STAGE) == 0) {
            level.setBlock(pos, state.cycle(STAGE), 260);
        } else {
            this.baobabGrower.growTree(level, level.getChunkSource().getGenerator(), pos, state, random);
        }
    }

    @Override
    public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final BonemealSource source) {
        return level instanceof ServerLevel serverLevel && this.baobabGrower.canGrow(serverLevel, pos, state);
    }
}