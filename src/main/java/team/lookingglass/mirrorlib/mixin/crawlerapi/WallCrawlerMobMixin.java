package team.lookingglass.mirrorlib.mixin.crawlerapi;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import team.lookingglass.mirrorlib.crawlerapi.WallCrawler;

@Mixin(Mob.class)
public abstract class WallCrawlerMobMixin {
   @Inject(method = "tick", at = @At("TAIL"))
   private void mirrorlib$tickWallCrawler(CallbackInfo ci) {
      Mob self = (Mob)(Object)this;
      if (self instanceof WallCrawler crawler) {
         if (self.level().isClientSide()) {
            crawler.wallCrawlerBody().update();
            crawler.wallCrawlerPose().tick(self, crawler.wallCrawlerBody().normal(), crawler.wallCrawlerFacesLook());
         } else {
            self.resetFallDistance();
         }
      }
   }
}
