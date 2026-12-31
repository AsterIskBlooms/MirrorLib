package team.lookingglass.mirrorlib.world.grower;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class LargeTreeGrower {
    private final int size;
    private final int megaSize;
    private final WeightedList<ResourceKey<Feature>> trees;
    private final WeightedList<ResourceKey<Feature>> megaTrees;

    public LargeTreeGrower(final int size, final int megaSize, final WeightedList<ResourceKey<Feature>> trees, final WeightedList<ResourceKey<Feature>> megaTrees) {
        this.size = size;
        this.trees = trees;
        this.megaSize = megaSize;
        this.megaTrees = megaTrees;
    }

    public boolean growTree(final ServerLevel level, final ChunkGenerator generator, final BlockPos pos, final BlockState state, final RandomSource random) {
        if (!this.megaTrees.isEmpty()) {
            Optional<Square> megaSquare = findSquare(level, state, pos, this.megaSize);
            if (megaSquare.isPresent()) {
                return placeTree(level, generator, random, megaSquare.get(), this.megaSize, this.megaTrees);
            }
        }

        Optional<Square> square = findSquare(level, state, pos, this.size);
        return square.isPresent() && placeTree(level, generator, random, square.get(), this.size, this.trees);
    }

    private static boolean placeTree(final ServerLevel level, final ChunkGenerator generator, final RandomSource random,
                                     final Square square, final int size, final WeightedList<ResourceKey<Feature>> choices) {
        ResourceKey<Feature> featureKey = choices.getRandom(random).orElse(null);
        if (featureKey == null) {
            return false;
        }
        Holder<Feature> featureHolder = level.registryAccess().lookupOrThrow(Registries.FEATURE).get(featureKey).orElse(null);
        if (featureHolder == null) {
            return false;
        }

        List<Pair<BlockState, BlockPos>> saplings = square.saplings();
        BlockPos origin = square.corner().offset((size - 1) / 2, 0, (size - 1) / 2);

        removeSaplings(level, saplings);
        if (featureHolder.value().place(level, generator, random, origin)) {
            return true;
        }
        resetSaplings(level, saplings);
        return false;
    }

    public boolean canGrow(final ServerLevel level, final BlockPos pos, final BlockState state) {
        return findSquare(level, state, pos, this.size).isPresent()
                || !this.megaTrees.isEmpty() && findSquare(level, state, pos, this.megaSize).isPresent();
    }

    private static Optional<Square> findSquare(final ServerLevel level, final BlockState state, final BlockPos pos, final int size) {
        Block block = state.getBlock();

        for (int dx = 0; dx > -size; dx--) {
            for (int dz = 0; dz > -size; dz--) {
                BlockPos corner = pos.offset(dx, 0, dz);
                List<Pair<BlockState, BlockPos>> saplings = new ArrayList<>(size * size);
                boolean full = true;

                for (int x = 0; x < size && full; x++) {
                    for (int z = 0; z < size; z++) {
                        BlockPos p = corner.offset(x, 0, z);
                        BlockState s = level.getBlockState(p);
                        if (!s.is(block)) {
                            full = false;
                            break;
                        }
                        saplings.add(Pair.of(s, p));
                    }
                }

                if (full) {
                    return Optional.of(new Square(corner, saplings));
                }
            }
        }
        return Optional.empty();
    }

    private Optional<Square> findSquare(final ServerLevel level, final BlockState state, final BlockPos pos) {
        Block block = state.getBlock();

        for (int dx = 0; dx > -this.size; dx--) {
            for (int dz = 0; dz > -this.size; dz--) {
                BlockPos corner = pos.offset(dx, 0, dz);
                List<Pair<BlockState, BlockPos>> saplings = new ArrayList<>(this.size * this.size);
                boolean full = true;

                for (int x = 0; x < this.size && full; x++) {
                    for (int z = 0; z < this.size; z++) {
                        BlockPos p = corner.offset(x, 0, z);
                        BlockState s = level.getBlockState(p);
                        if (!s.is(block)) {
                            full = false;
                            break;
                        }
                        saplings.add(Pair.of(s, p));
                    }
                }

                if (full) {
                    return Optional.of(new Square(corner, saplings));
                }
            }
        }
        return Optional.empty();
    }

    private static void removeSaplings(final ServerLevel level, final List<Pair<BlockState, BlockPos>> saplings) {
        for (Pair<BlockState, BlockPos> sapling : saplings) {
            BlockPos p = sapling.getSecond();
            level.setBlock(p, level.getFluidState(p).createLegacyBlock(), 818);
        }
    }

    private static void resetSaplings(final ServerLevel level, final List<Pair<BlockState, BlockPos>> saplings) {
        for (Pair<BlockState, BlockPos> sapling : saplings) {
            level.setBlock(sapling.getSecond(), sapling.getFirst(), 260);
        }
    }

    private record Square(BlockPos corner, List<Pair<BlockState, BlockPos>> saplings) {
    }
}