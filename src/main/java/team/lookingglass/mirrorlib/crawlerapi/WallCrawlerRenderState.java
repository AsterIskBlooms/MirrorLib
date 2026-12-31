package team.lookingglass.mirrorlib.crawlerapi;

import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

public interface WallCrawlerRenderState {
   void mirrorlib$setRotation(@Nullable Quaternionf rotation);

   @Nullable
   Quaternionf mirrorlib$rotation();
}
