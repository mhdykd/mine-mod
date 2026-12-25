package dev.mahdi.excavator.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.mahdi.excavator.ExcavatorEntity;
import dev.mahdi.excavator.ExcavatorMod;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Applies the joint animations to the parts in ExcavatorModel. */
public class ExcavatorRenderer extends EntityRenderer<ExcavatorEntity, ExcavatorRenderState> {
	private static final Identifier TEXTURE = ExcavatorMod.id("textures/entity/white.png");

	public ExcavatorRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.shadowRadius = 2.2f;
	}

	@Override
	public ExcavatorRenderState createRenderState() {
		return new ExcavatorRenderState();
	}

	@Override
	public void extractRenderState(ExcavatorEntity entity, ExcavatorRenderState state, float partial) {
		super.extractRenderState(entity, state, partial);
		state.yaw = Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
		state.turret = Mth.lerp(partial, entity.turretO, entity.turretA);
		state.boom = Mth.lerp(partial, entity.boomO, entity.boomA);
		state.bucket = Mth.lerp(partial, entity.bucketO, entity.bucketA);
		state.dig = entity.digA == 0 ? 0 : Mth.lerp(partial, entity.digO, entity.digA) / ExcavatorEntity.DIG_TIME;
		state.leftTrack = Mth.lerp(partial, entity.leftO, entity.leftA);
		state.rightTrack = Mth.lerp(partial, entity.rightO, entity.rightA);
	}

	@Override
	public void submit(ExcavatorRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		int light = state.lightCoords;
		float swing = state.dig <= 0 ? 0 : Mth.sin(Math.clamp(state.dig, 0f, 1f) * Mth.PI);

		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(-state.yaw));
		part(pose, collector, light, ExcavatorModel.undercarriage());
		part(pose, collector, light, ExcavatorModel.track(1.15f, state.leftTrack));
		part(pose, collector, light, ExcavatorModel.track(-1.15f, state.rightTrack));

		pose.mulPose(Axis.YP.rotationDegrees(-state.turret));
		part(pose, collector, light, ExcavatorModel.house());

		float boom = state.boom - swing * 30f;
		pose.translate(0f, 1.7f, 0.7f);
		pose.mulPose(Axis.XP.rotationDegrees(-boom));
		part(pose, collector, light, ExcavatorModel.boom());

		float arm = -100f - swing * 20f;
		pose.translate(0f, 0f, ExcavatorModel.BOOM_LENGTH);
		pose.mulPose(Axis.XP.rotationDegrees(-arm));
		part(pose, collector, light, ExcavatorModel.arm());

		float bucket = state.bucket + swing * 70f;
		pose.translate(0f, 0f, ExcavatorModel.ARM_LENGTH);
		// Cancel the joints above so the bucket angle is measured from the ground.
		pose.mulPose(Axis.XP.rotationDegrees(boom + arm - bucket));
		part(pose, collector, light, ExcavatorModel.bucket());
		pose.popPose();

		super.submit(state, pose, collector, camera);
	}

	private void part(PoseStack pose, SubmitNodeCollector collector, int light, ExcavatorModel.Mesh mesh) {
		collector.submitCustomGeometry(pose, RenderTypes.entitySolid(TEXTURE),
				(matrix, buffer) -> mesh.draw(matrix, buffer, light));
	}
}
