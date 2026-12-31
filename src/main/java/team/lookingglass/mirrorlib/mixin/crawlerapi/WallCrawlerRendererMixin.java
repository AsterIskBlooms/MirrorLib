package team.lookingglass.mirrorlib.mixin.crawlerapi;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import team.lookingglass.mirrorlib.crawlerapi.WallCrawler;
import team.lookingglass.mirrorlib.crawlerapi.WallCrawlerPose;
import team.lookingglass.mirrorlib.crawlerapi.WallCrawlerRenderState;

@Mixin(LivingEntityRenderer.class)
public abstract class WallCrawlerRendererMixin {
   @Unique private static final float MIRRORLIB$HEAD_YAW_LIMIT = 60.0F;
   @Unique private static final float MIRRORLIB$HEAD_PITCH_LIMIT = 45.0F;

   @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
   private void mirrorlib$extract(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
      if (state instanceof WallCrawlerRenderState crawlerState && entity instanceof WallCrawler crawler) {
         WallCrawlerPose pose = crawler.wallCrawlerPose();
         Quaternionf rotation = pose.rotation(partialTicks);
         crawlerState.mirrorlib$setRotation(rotation);
         Vector3f look = new Quaternionf(rotation).conjugate().transform(entity.getViewVector(partialTicks).toVector3f());
         float yaw = (float)Math.toDegrees(Math.atan2(-look.x, look.z));
         float pitch = (float)(-Math.toDegrees(Math.asin(Math.clamp(look.y, -1.0F, 1.0F))));
         state.yRot = Math.clamp(yaw, -MIRRORLIB$HEAD_YAW_LIMIT, MIRRORLIB$HEAD_YAW_LIMIT);
         state.xRot = Math.clamp(pitch, -MIRRORLIB$HEAD_PITCH_LIMIT, MIRRORLIB$HEAD_PITCH_LIMIT);
         state.walkAnimationPos = pose.walkPos(partialTicks);
         state.walkAnimationSpeed = pose.walkSpeed(partialTicks);
      }
   }

   @ModifyVariable(method = {"setupRotations"}, at = {@At("HEAD")}, argsOnly = true, name = {"bodyRot"})
   private float mirrorlib$dropYaw(float bodyRot, LivingEntityRenderState state) {
      return state instanceof WallCrawlerRenderState crawler && crawler.mirrorlib$rotation() != null ? 0.0F : bodyRot;
   }

   @Inject(method = {"setupRotations"}, at = {@At("HEAD")})
   private void mirrorlib$orient(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo ci) {
      if (state instanceof WallCrawlerRenderState crawler) {
         Quaternionf rotation = crawler.mirrorlib$rotation();
         if (rotation != null) {
            Vector3f up = rotation.transform(new Vector3f(0.0F, 1.0F, 0.0F));
            float push = (state.boundingBoxWidth - state.boundingBoxHeight) * 0.5F * (1.0F - Math.abs(up.y)) / entityScale;
            float halfHeight = state.boundingBoxHeight * 0.5F / entityScale;
            poseStack.translate(-up.x * push, halfHeight, -up.z * push);
            poseStack.rotateAround(rotation, 0.0F, 0.0F, 0.0F);
            poseStack.translate(0.0F, -halfHeight, 0.0F);
         }
      }
   }
}