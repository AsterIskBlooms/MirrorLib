package team.lookingglass.mirrorlib.crawlerapi;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class WallCrawlerNavigation extends WallClimberNavigation {
   private static final float SPEED_SCALE = 0.8F;
   private static final float GRIP = 0.08F;
   private static final float REACHED = 0.25F;
   private static final int REPLAN_TICKS = 10;
   private static final int STUCK_LIMIT = 40;
   private final Mob mob;
   private List<BlockPos> route = List.of();
   private int index;
   private int stuck;
   private double closest;
   private float speed;
   @Nullable
   private Entity chased;
   private long plannedAt;

   public WallCrawlerNavigation(Mob mob, Level level) {
      super(mob, level);
      this.mob = mob;
   }

   @Nullable
   public Path createPath(Entity target, int reach) {
      return this.plan(target.position().add(0.0, 0.3, 0.0));
   }

   @Nullable
   public Path createPath(BlockPos pos, int reach) {
      return this.plan(Vec3.atCenterOf(pos));
   }

   public boolean moveTo(@Nullable Path path, double speed) {
      if (path == null) {
         return false;
      } else {
         List<BlockPos> cells = new ArrayList<>(path.getNodeCount());

         for (int i = 0; i < path.getNodeCount(); i++) {
            cells.add(path.getNode(i).asBlockPos());
         }

         this.route = cells;
         this.index = 1;
         this.speed = (float)speed;
         this.resetProgress();
         return true;
      }
   }

   public boolean moveTo(Entity target, double speed) {
      long now = this.mob.level().getGameTime();
      if (this.chased == target && now - this.plannedAt < REPLAN_TICKS && !this.isDone()) {
         this.speed = (float)speed;
         return true;
      } else {
         this.chased = target;
         this.plannedAt = now;
         return this.moveTo(this.createPath(target, 0), speed);
      }
   }

   public boolean isDone() {
      return this.index >= this.route.size();
   }

   public void stop() {
      this.route = List.of();
      this.chased = null;
      super.stop();
   }

   public void tick() {
      WallCrawlerBody body = ((WallCrawler)this.mob).wallCrawlerBody();
      body.update();
      if (body.yielding()) {
         this.mob.setNoGravity(false);
      } else {
         this.advance();
         if (this.isDone()) {
            this.rest(body);
         } else {
            this.steer(body);
         }
      }
   }

   private void advance() {
      Vec3 pos = this.mob.position();

      while (this.index < this.route.size()) {
         Vec3 point = this.point(this.index);
         boolean passed = false;
         if (this.index + 1 < this.route.size()) {
            Vec3 after = this.point(this.index + 1);
            passed = pos.distanceToSqr(after) < point.distanceToSqr(after) && pos.distanceToSqr(point) < 1.0;
         }

         if (!passed && pos.distanceToSqr(point) > REACHED * REACHED) {
            return;
         }

         this.index++;
         this.resetProgress();
      }
   }

   private Vec3 point(int i) {
      return WallCrawlerPathfinder.restPoint(this.mob, this.route.get(i));
   }

   private void rest(WallCrawlerBody body) {
      boolean cling = body.attached() && body.normal().y < 0.8;
      this.mob.setNoGravity(cling);
      if (cling) {
         this.mob.setDeltaMovement(body.normal().scale(-GRIP));
      }
   }

   private void steer(WallCrawlerBody body) {
      Vec3 to = this.point(this.index).subtract(this.mob.position());
      double pace = this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * SPEED_SCALE * this.speed;
      boolean dropping = this.route.get(this.index - 1).getY() - this.route.get(this.index).getY() > 1;
      if (!dropping && body.attached()) {
         Vec3 normal = body.normal();
         Vec3 along = to.subtract(normal.scale(to.dot(normal)));
         Vec3 heading = along.lengthSqr() > to.lengthSqr() * 0.04 ? along.normalize() : to.normalize();
         this.mob.setNoGravity(true);
         this.mob.setDeltaMovement(heading.scale(Math.min(pace, to.length())).subtract(normal.scale(GRIP)));
      } else {
         Vec3 flat = new Vec3(to.x, 0.0, to.z);
         Vec3 drift = flat.length() > pace ? flat.normalize().scale(pace) : flat;
         this.mob.setNoGravity(false);
         this.mob.setDeltaMovement(drift.x, this.mob.getDeltaMovement().y, drift.z);
      }

      this.face(to);
      double distance = to.lengthSqr();
      if (distance < this.closest - 0.001) {
         this.closest = distance;
         this.stuck = 0;
      } else if (++this.stuck > STUCK_LIMIT) {
         this.stop();
      }
   }

   private void face(Vec3 to) {
      if (!(to.x * to.x + to.z * to.z < 0.001)) {
         float want = (float)(Mth.atan2(to.z, to.x) * 180.0 / (float) Math.PI) - 90.0F;
         float yaw = Mth.rotLerp(0.35F, this.mob.getYRot(), want);
         this.mob.setYRot(yaw);
         this.mob.setYHeadRot(yaw);
         this.mob.setYBodyRot(yaw);
      }
   }

   private void resetProgress() {
      this.stuck = 0;
      this.closest = Double.MAX_VALUE;
   }

   private Path plan(Vec3 goal) {
      List<BlockPos> cells = WallCrawlerPathfinder.find(this.mob, goal);
      List<Node> nodes = new ArrayList<>(cells.size());

      for (BlockPos cell : cells) {
         nodes.add(new Node(cell.getX(), cell.getY(), cell.getZ()));
      }

      return new Path(nodes, cells.getLast(), true);
   }
}
