package team.lookingglass.mirrorlib.crawlerapi;

import java.util.List;
import java.util.Objects;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public final class WallCrawlerBody {
   private static final float REACH = 0.5F;
   private static final float TURN = 0.35F;
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
   private final Mob mob;
   private Vec3 normal = UP;
   @Nullable
   private Vec3 surface;
   @Nullable
   private Vec3 sensedAt;
   private int sensedTick;

   public WallCrawlerBody(Mob mob) {
      this.mob = mob;
   }

   public Vec3 normal() {
      return this.normal;
   }

   public boolean attached() {
      return this.surface != null;
   }

   public void update() {
      if (this.yielding()) {
         this.surface = null;
         this.sensedAt = null;
      } else if (!Objects.equals(this.mob.position(), this.sensedAt) || this.mob.tickCount - this.sensedTick >= 5) {
         this.sensedAt = this.mob.position();
         this.sensedTick = this.mob.tickCount;
         this.surface = this.sense();
      }

      Vec3 target = this.surface != null ? this.surface : UP;
      if (this.normal.dot(target) < -0.9) {
         this.normal = target;
      } else {
         Vec3 blended = this.normal.add(target.subtract(this.normal).scale(TURN));
         this.normal = blended.lengthSqr() < 0.05 ? target : blended.normalize();
      }
   }

   @Nullable
   private Vec3 sense() {
      AABB box = this.mob.getBoundingBox().deflate(0.01);
      Vec3 sum = Vec3.ZERO;
      boolean touched = false;

      for (Direction direction : Direction.values()) {
         Vec3 probe = new Vec3(direction.getStepX() * REACH, direction.getStepY() * REACH, direction.getStepZ() * REACH);
         double gap = Entity.collideBoundingBox(this.mob, probe, box, this.mob.level(), List.of()).length();
         if (gap < REACH - 0.001F) {
            double weight = 1.0 - gap / REACH;
            sum = sum.subtract(probe.normalize().scale(weight * weight));
            touched = true;
         }
      }

      if (touched) {
         return sum.lengthSqr() < 1.0E-6 ? UP : sum.normalize();
      } else {
         return this.nearestEdge(box);
      }
   }

   @Nullable
   private Vec3 nearestEdge(AABB box) {
      Vec3 center = box.getCenter();
      Vec3 best = null;
      double reach = this.mob.getBbWidth() * 0.5F + REACH;
      double closest = reach * reach;

      for (VoxelShape shape : this.mob.level().getBlockCollisions(this.mob, box.inflate(REACH))) {
         for (AABB block : shape.toAabbs()) {
            Vec3 away = center.subtract(
               Math.clamp(center.x, block.minX, block.maxX), Math.clamp(center.y, block.minY, block.maxY), Math.clamp(center.z, block.minZ, block.maxZ)
            );
            if (away.lengthSqr() < closest) {
               closest = away.lengthSqr();
               best = away;
            }
         }
      }

      return best == null ? null : best.normalize();
   }

   public boolean yielding() {
      if (this.mob.hurtTime <= 0 && !this.mob.isInWater()) {
         for (WrappedGoal goal : this.mob.getGoalSelector().getAvailableGoals()) {
            if (goal.isRunning() && goal.getFlags().contains(Flag.JUMP)) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }
}
