package team.lookingglass.mirrorlib.crawlerapi;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Path;
import org.jspecify.annotations.Nullable;

public class WallCrawlerClingGoal extends Goal {
   private final Mob mob;
   private final float speed;
   @Nullable
   private Path path;
   private long nextAttempt;

   public WallCrawlerClingGoal(Mob mob, float speed) {
      this.mob = mob;
      this.speed = speed;
      this.setFlags(EnumSet.of(Flag.MOVE));
   }

   public boolean canUse() {
      long now = this.mob.level().getGameTime();
      if (this.mob.tickCount >= 100 && now >= this.nextAttempt && this.mob.getTarget() == null && !this.mob.isVehicle()) {
         this.nextAttempt = now + 40L + this.mob.getRandom().nextInt(60);
         RandomSource random = this.mob.getRandom();
         BlockPos origin = this.mob.blockPosition();

         for (int i = 0; i < 40; i++) {
            BlockPos pos = origin.offset(random.nextInt(17) - 8, random.nextInt(9) - 2, random.nextInt(17) - 8);
            if (WallCrawlerPathfinder.surface(this.mob.level(), pos) == WallCrawlerPathfinder.Surface.CLING) {
               this.path = this.mob.getNavigation().createPath(pos, 0);
               return this.path != null;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public boolean canContinueToUse() {
      return this.mob.getTarget() == null && !this.mob.isVehicle() && !this.mob.getNavigation().isDone();
   }

   public void start() {
      this.mob.getNavigation().moveTo(this.path, this.speed);
   }

   public void stop() {
      this.mob.getNavigation().stop();
      this.path = null;
   }
}
