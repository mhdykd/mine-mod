package dev.mahdi.excavator.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import java.util.ArrayList;
import java.util.List;

/** The 3D model, built from coloured boxes. Units are blocks; +z is forward, +x is left. */
public final class ExcavatorModel {
	public static final float BOOM_LENGTH = 4.0f;
	public static final float ARM_LENGTH = 2.8f;

	private static final int ORANGE = 0xF28C13, DARK_ORANGE = 0xC86E0A, BLACK = 0x1B1B1D,
			GREY = 0x45474C, STEEL = 0xB9BEC4, LAMP = 0xFFF2B0;

	public static final class Mesh {
		private record Box(float x1, float y1, float z1, float x2, float y2, float z2, int color) {}

		private final List<Box> boxes = new ArrayList<>();

		Mesh box(float x1, float y1, float z1, float x2, float y2, float z2, int color) {
			boxes.add(new Box(x1, y1, z1, x2, y2, z2, color));
			return this;
		}

		void draw(PoseStack.Pose p, VertexConsumer v, int light) {
			for (Box b : boxes) {
				float a = b.x1, c = b.y1, e = b.z1, d = b.x2, f = b.y2, g = b.z2;
				int k = b.color;
				quad(p, v, light, k, 0, -1, 0, a, c, e, d, c, e, d, c, g, a, c, g);
				quad(p, v, light, k, 0, 1, 0, a, f, e, a, f, g, d, f, g, d, f, e);
				quad(p, v, light, k, 0, 0, -1, a, c, e, a, f, e, d, f, e, d, c, e);
				quad(p, v, light, k, 0, 0, 1, a, c, g, d, c, g, d, f, g, a, f, g);
				quad(p, v, light, k, -1, 0, 0, a, c, e, a, c, g, a, f, g, a, f, e);
				quad(p, v, light, k, 1, 0, 0, d, c, e, d, f, e, d, f, g, d, c, g);
			}
		}

		private static void quad(PoseStack.Pose p, VertexConsumer v, int light, int color,
				float nx, float ny, float nz, float... q) {
			for (int i = 0; i < 4; i++) {
				v.addVertex(p, q[i * 3], q[i * 3 + 1], q[i * 3 + 2])
						.setColor(0xFF000000 | color)
						.setUv(i < 2 ? 0f : 1f, i == 1 || i == 2 ? 1f : 0f)
						.setOverlay(OverlayTexture.NO_OVERLAY)
						.setLight(light)
						.setNormal(p, nx, ny, nz);
			}
		}
	}

	public static Mesh undercarriage() {
		return new Mesh()
				.box(-0.8f, 0.35f, -1.5f, 0.8f, 0.8f, 1.5f, BLACK)
				.box(-0.7f, 0.8f, -0.7f, 0.7f, 1.0f, 0.7f, GREY); // slew ring
	}

	/** One crawler track. The pads travel around it as the distance grows. */
	public static Mesh track(float x, float distance) {
		Mesh m = new Mesh()
				.box(x - 0.28f, 0.15f, -2.3f, x + 0.28f, 0.75f, 2.3f, BLACK)
				.box(x - 0.31f, 0.3f, -1.7f, x + 0.31f, 0.6f, 1.7f, GREY);
		for (float z : new float[] {-2.15f, -0.9f, 0f, 0.9f, 2.15f}) {
			m.box(x - 0.33f, 0.28f, z - 0.17f, x + 0.33f, 0.62f, z + 0.17f, STEEL);
		}
		float length = 4.6f, height = 0.75f, loop = 2 * (length + height), spacing = loop / 34;
		for (int i = 0; i < 34; i++) {
			float s = ((i * spacing - distance) % loop + loop) % loop;
			float y, z;
			if (s < length) { z = -2.3f + s; y = 0.77f; }              // top
			else if (s < length + height) { z = 2.32f; y = 0.77f - (s - length); }
			else if (s < 2 * length + height) { z = 2.3f - (s - length - height); y = 0.06f; }
			else { z = -2.32f; y = 0.06f + (s - 2 * length - height); }
			m.box(x - 0.36f, y - 0.06f, z - 0.09f, x + 0.36f, y + 0.07f, z + 0.09f, GREY);
		}
		return m;
	}

	/** Upper structure: deck, engine cover, counterweight and open-window cab. */
	public static Mesh house() {
		Mesh m = new Mesh()
				.box(-1.5f, 1.0f, -2.2f, 1.5f, 1.35f, 1.4f, BLACK)        // deck
				.box(-1.45f, 1.35f, -2.0f, 0.3f, 2.35f, 0.2f, ORANGE)     // engine bay
				.box(-1.45f, 1.35f, 0.2f, -0.45f, 1.9f, 1.3f, ORANGE)     // tool box
				.box(0.3f, 1.35f, -2.0f, 1.45f, 2.0f, -0.6f, ORANGE)
				.box(-1.5f, 1.2f, -2.75f, 1.5f, 2.3f, -2.0f, ORANGE)      // counterweight
				.box(-1.52f, 1.45f, -2.77f, 1.52f, 1.65f, -2.0f, BLACK)
				.box(-1.0f, 2.35f, -1.7f, -0.8f, 3.1f, -1.5f, BLACK)      // exhaust
				.box(0.35f, 1.35f, -0.55f, 1.47f, 2.0f, 1.45f, ORANGE)    // cab base
				.box(0.33f, 3.55f, -0.57f, 1.49f, 3.72f, 1.47f, ORANGE)   // roof
				.box(0.36f, 2.0f, -0.55f, 1.46f, 2.7f, -0.45f, ORANGE)    // cab back
				.box(0.7f, 2.0f, -0.35f, 1.15f, 2.45f, -0.2f, GREY)       // seat back
				.box(0.55f, 3.72f, 1.25f, 0.75f, 3.85f, 1.4f, LAMP)
				.box(1.05f, 3.72f, 1.25f, 1.25f, 3.85f, 1.4f, LAMP);
		for (float x : new float[] {0.35f, 1.39f}) {
			for (float z : new float[] {-0.55f, 0.55f, 1.37f}) {
				m.box(x, 2.0f, z, x + 0.08f, 3.55f, z + 0.08f, BLACK);   // pillars
			}
		}
		for (int i = 0; i < 5; i++) {
			m.box(-1.47f, 1.55f + i * 0.14f, -1.6f, -1.44f, 1.62f + i * 0.14f, -0.6f, BLACK); // vents
		}
		return m;
	}

	public static Mesh boom() {
		return new Mesh()
				.box(-0.3f, -0.28f, -0.2f, 0.2f, 0.28f, 1.4f, ORANGE)
				.box(-0.3f, -0.1f, 1.2f, 0.2f, 0.55f, 2.8f, ORANGE)       // the bend
				.box(-0.29f, -0.22f, 2.6f, 0.19f, 0.24f, 4.1f, ORANGE)
				.box(-0.12f, -0.45f, 0.5f, 0.04f, -0.28f, 1.8f, GREY)     // hydraulic ram
				.box(-0.09f, -0.42f, 1.8f, 0.01f, -0.31f, 2.4f, STEEL)
				.box(-0.12f, 0.6f, 1.6f, 0.04f, 0.76f, 2.9f, GREY)
				.box(-0.09f, 0.63f, 2.9f, 0.01f, 0.73f, 3.6f, STEEL)
				.box(-0.36f, -0.14f, -0.14f, 0.26f, 0.14f, 0.14f, BLACK);
	}

	public static Mesh arm() {
		return new Mesh()
				.box(-0.24f, -0.2f, -0.45f, 0.14f, 0.2f, ARM_LENGTH, ORANGE)
				.box(-0.12f, 0.24f, 0.2f, 0.02f, 0.4f, 1.6f, GREY)
				.box(-0.09f, 0.27f, 1.6f, -0.01f, 0.37f, 2.45f, STEEL)
				.box(-0.3f, -0.12f, -0.12f, 0.2f, 0.12f, 0.12f, BLACK);
	}

	public static Mesh bucket() {
		Mesh m = new Mesh()
				.box(-0.75f, -0.15f, -0.1f, 0.65f, 0.0f, 0.55f, DARK_ORANGE)   // top
				.box(-0.75f, -0.9f, -0.2f, 0.65f, -0.15f, -0.08f, DARK_ORANGE) // back
				.box(-0.75f, -1.0f, -0.2f, 0.65f, -0.88f, 0.75f, ORANGE)       // floor
				.box(-0.75f, -0.88f, -0.1f, -0.65f, -0.15f, 0.6f, ORANGE)
				.box(0.55f, -0.88f, -0.1f, 0.65f, -0.15f, 0.6f, ORANGE);
		for (int i = 0; i < 5; i++) {
			float x = -0.68f + i * 0.29f;
			m.box(x, -1.0f, 0.75f, x + 0.12f, -0.9f, 1.0f, STEEL);             // teeth
		}
		return m;
	}

	private ExcavatorModel() {}
}
