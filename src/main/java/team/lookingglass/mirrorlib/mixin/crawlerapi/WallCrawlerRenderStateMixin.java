package team.lookingglass.mirrorlib.mixin.crawlerapi;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import team.lookingglass.mirrorlib.crawlerapi.WallCrawlerRenderState;

@Mixin(LivingEntityRenderState.class)
public abstract class WallCrawlerRenderStateMixin implements WallCrawlerRenderState {
   @Unique private Quaternionf mirrorlib$rotation;
   @Override
   public void mirrorlib$setRotation(@Nullable Quaternionf rotation) {
      this.mirrorlib$rotation = rotation;
   }
   @Nullable
   @Override
   public Quaternionf mirrorlib$rotation() {
      return this.mirrorlib$rotation;
   }
}
