package dev.babycompanion.render;

import com.mojang.blaze3d.platform.NativeImage;
import dev.babycompanion.BabyCompanionClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Closed eyes for sleeping. Instead of hard coding eye positions, the eyes are found in the animal's actual texture:
 * on the front face of the head, pixels that stand out from the fur and come in mirrored pairs (left/right) are eyes.
 * They are covered with "eyelids" in the fur colour plus a darker line. This works for all variants and for
 * resource packs that keep the eyes on the front of the head.
 */
public final class EyeLids {
	/** Lid geometry and colours for one texture + head cube. */
	public record Lids(ModelPart lids, int lidColor, ModelPart lashes, int lashColor) {
	}

	private static final Map<String, Optional<Lids>> CACHE = new HashMap<>();

	private EyeLids() {
	}

	private static String lastDescription = "";

	/** Only for the in-game tests. */
	public static String debugDescribe() {
		return lastDescription;
	}

	public static void clearCache() {
		CACHE.clear();
	}

	public static @Nullable Lids get(Identifier texture, ModelPart.Cube head, boolean vanilla) {
		String key = (vanilla ? "vanilla:" : "") + texture + "|" + head.minX + "," + head.minY + "," + head.minZ + "," + head.maxX + "," + head.maxY;
		return CACHE.computeIfAbsent(key, k -> Optional.ofNullable(compute(texture, head, vanilla))).orElse(null);
	}

	private static @Nullable Lids compute(Identifier texture, ModelPart.Cube head, boolean vanilla) {
		// the face is the polygon furthest to the front (cubes can be slightly inflated, so compare loosely)
		ModelPart.Polygon front = null;
		for (ModelPart.Polygon polygon : head.polygons) {
			boolean allFront = true;
			for (ModelPart.Vertex v : polygon.vertices()) {
				if (Math.abs(v.z() - head.minZ) > 0.3F) {
					allFront = false;
				}
			}
			if (allFront) {
				front = polygon;
			}
		}
		if (front == null) {
			lastDescription = "no front face";
			return null;
		}
		if (vanilla) {
			NativeImage vanillaImage = VanillaTextures.readVanilla(texture);
			if (vanillaImage != null) {
				try (vanillaImage) {
					return detect(vanillaImage, front, head);
				}
			}
		}
		Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
		if (resource.isEmpty()) {
			lastDescription = "texture not found: " + texture;
			return null;
		}
		try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
			return detect(image, front, head);
		} catch (Exception e) {
			BabyCompanionClient.LOGGER.debug("Could not read {} for closed eyes", texture, e);
			return null;
		}
	}

	private static @Nullable Lids detect(NativeImage image, ModelPart.Polygon front, ModelPart.Cube head) {
		// texture area of the face, and which texture corner belongs to which model corner
		float uMin = Float.MAX_VALUE, uMax = -Float.MAX_VALUE, vMin = Float.MAX_VALUE, vMax = -Float.MAX_VALUE;
		ModelPart.Vertex atUMin = null;
		for (ModelPart.Vertex v : front.vertices()) {
			float u = v.u() * image.getWidth();
			float t = v.v() * image.getHeight();
			if (u < uMin) {
				uMin = u;
				atUMin = v;
			}
			uMax = Math.max(uMax, u);
			vMin = Math.min(vMin, t);
			vMax = Math.max(vMax, t);
		}
		int u0 = Math.round(uMin), v0 = Math.round(vMin);
		int w = Math.round(uMax - uMin), h = Math.round(vMax - vMin);
		if (w < 3 || h < 2 || u0 < 0 || v0 < 0 || u0 + w > image.getWidth() || v0 + h > image.getHeight()) {
			return null;
		}
		boolean uGoesWithX = atUMin != null && Math.abs(atUMin.x() - head.minX) < 1.0E-3;

		int[][] px = new int[w][h];
		List<Integer> fur = new ArrayList<>();
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				px[x][y] = image.getPixel(u0 + x, v0 + y);
				if ((px[x][y] >>> 24) > 128) {
					fur.add(px[x][y]);
				}
			}
		}
		if (fur.isEmpty()) {
			return null;
		}
		int base = median(fur);

		// mirrored pixels that stand out from the fur, in the upper part, not in the middle (nose)
		boolean[][] candidate = new boolean[w][h];
		int maxRow = Math.max(1, Math.round(h * 0.8F));
		for (int y = 0; y < maxRow; y++) {
			for (int x = 0; x < w / 2; x++) {
				int mx = w - 1 - x;
				if (Math.abs(x - (w - 1) / 2.0F) < 1.0F) {
					continue;
				}
				if (distinct(px[x][y], base) && distinct(px[mx][y], base)) {
					candidate[x][y] = true;
				}
			}
		}
		// on one side, the group of candidate pixels that stands out most is the eye
		List<int[]> best = null;
		double bestScore = 0.0;
		boolean[][] seen = new boolean[w][h];
		for (int x = 0; x < w / 2; x++) {
			for (int y = 0; y < maxRow; y++) {
				if (!candidate[x][y] || seen[x][y]) {
					continue;
				}
				List<int[]> group = new ArrayList<>();
				java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
				queue.add(new int[]{x, y});
				seen[x][y] = true;
				double score = 0.0;
				while (!queue.isEmpty()) {
					int[] p = queue.poll();
					group.add(p);
					score += distance(px[p[0]][p[1]], base);
					int[][] next = {{p[0] + 1, p[1]}, {p[0] - 1, p[1]}, {p[0], p[1] + 1}, {p[0], p[1] - 1}};
					for (int[] n : next) {
						if (n[0] >= 0 && n[0] < w / 2 && n[1] >= 0 && n[1] < maxRow && candidate[n[0]][n[1]] && !seen[n[0]][n[1]]) {
							seen[n[0]][n[1]] = true;
							queue.add(n);
						}
					}
				}
				// eyes sit above the snout / nose: prefer groups higher up on the face
				int top = h;
				for (int[] p : group) {
					top = Math.min(top, p[1]);
				}
				double avg = score / group.size() * (1.35 - (double) top / h);
				if (group.size() <= 6 && avg > bestScore) {
					bestScore = avg;
					best = group;
				}
			}
		}
		if (best == null) {
			lastDescription = "face " + w + "x" + h + " at " + u0 + "," + v0 + ": no eyes found, base " + Integer.toHexString(base);
			return null;
		}
		boolean[][] eye = new boolean[w][h];
		StringBuilder found = new StringBuilder();
		for (int[] p : best) {
			eye[p[0]][p[1]] = true;
			eye[w - 1 - p[0]][p[1]] = true;
			found.append(" (").append(p[0]).append(',').append(p[1]).append(')');
		}
		lastDescription = "face " + w + "x" + h + " at " + u0 + "," + v0 + " eyes" + found;

		int lid = lidColor(px, eye, w, h, base);
		int lash = darker(lid, 0.45F);
		CubeListBuilder lids = CubeListBuilder.create().texOffs(0, 0);
		CubeListBuilder lashes = CubeListBuilder.create().texOffs(0, 0);
		float z = head.minZ - 0.1F;
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) {
				if (!eye[x][y]) {
					continue;
				}
				float mx = uGoesWithX ? head.minX + x : head.maxX - x - 1;
				float my = head.minY + y;
				boolean bottom = y + 1 >= h || !eye[x][y + 1];
				if (bottom) {
					// the closed eye: lid on top, a dark line at the bottom
					lids.addBox(mx, my, z, 1.0F, 0.55F, 0.05F);
					lashes.addBox(mx, my + 0.55F, z, 1.0F, 0.45F, 0.05F);
				} else {
					lids.addBox(mx, my, z, 1.0F, 1.0F, 0.05F);
				}
			}
		}
		return new Lids(bake(lids), lid, bake(lashes), lash);
	}

	private static ModelPart bake(CubeListBuilder builder) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("part", builder, PartPose.ZERO);
		return LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("part");
	}

	/** Colour of the fur right above the eyes, or the most common face colour. */
	private static int lidColor(int[][] px, boolean[][] eye, int w, int h, int base) {
		List<Integer> above = new ArrayList<>();
		for (int x = 0; x < w; x++) {
			for (int y = 1; y < h; y++) {
				if (eye[x][y] && !eye[x][y - 1] && (px[x][y - 1] >>> 24) > 128 && !distinct(px[x][y - 1], base)) {
					above.add(px[x][y - 1]);
				}
			}
		}
		return 0xFF000000 | (above.isEmpty() ? base : median(above)) & 0xFFFFFF;
	}

	private static boolean distinct(int a, int b) {
		return (a >>> 24) >= 128 && distance(a, b) > 70.0;
	}

	private static double distance(int a, int b) {
		int dr = ((a >> 16) & 0xFF) - ((b >> 16) & 0xFF);
		int dg = ((a >> 8) & 0xFF) - ((b >> 8) & 0xFF);
		int db = (a & 0xFF) - (b & 0xFF);
		return Math.sqrt(dr * dr + dg * dg + db * db);
	}

	private static int median(List<Integer> colors) {
		Integer[] sorted = colors.toArray(new Integer[0]);
		Arrays.sort(sorted, (a, b) -> Integer.compare(luma(a), luma(b)));
		return sorted[sorted.length / 2];
	}

	private static int luma(int c) {
		return ((c >> 16) & 0xFF) * 3 + ((c >> 8) & 0xFF) * 6 + (c & 0xFF);
	}

	private static int darker(int c, float f) {
		int r = (int) (((c >> 16) & 0xFF) * f);
		int g = (int) (((c >> 8) & 0xFF) * f);
		int b = (int) ((c & 0xFF) * f);
		return 0xFF000000 | r << 16 | g << 8 | b;
	}
}
