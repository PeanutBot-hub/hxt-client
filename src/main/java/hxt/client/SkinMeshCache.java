package hxt.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.*;

/**
 * Builds the 3D outer layer once per skin and reuses it.
 * Lag limits: at most 2 builds per tick, 128 cached skins, and a cap on players per tick.
 */
public final class SkinMeshCache {
    /** Part order: head, body, right arm, left arm, right leg, left leg. Each quad is 4 x (x,y,z,u,v) + normal. */
    public static final int QUAD = 23;

    public record Mesh(float[][] parts) { }

    private record Key(Identifier texture, boolean slim) { }

    private static final Map<Key, Mesh> CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Mesh> eldest) {
            return size() > 128;
        }
    };
    private static final Set<Integer> SLOTS = new HashSet<>();
    private static final Set<Key> BROKEN = new HashSet<>();
    private static int builds = 0;

    public static void newTick() {
        SLOTS.clear();
        builds = 0;
    }

    public static boolean takeSlot(int entityId, int max) {
        if (SLOTS.contains(entityId)) return true;
        if (SLOTS.size() >= max) return false;
        SLOTS.add(entityId);
        return true;
    }

    public static Mesh get(Identifier id, boolean slim) {
        Key key = new Key(id, slim);
        Mesh mesh = CACHE.get(key);
        if (mesh != null || BROKEN.contains(key) || builds >= 2) return mesh;
        builds++;
        try {
            MinecraftClient client = MinecraftClient.getInstance();
            AbstractTexture texture = client.getTextureManager().getTexture(id);
            if (texture instanceof NativeImageBackedTexture backed) { // downloaded player skins
                NativeImage image = backed.getImage();
                if (image == null) return null;
                mesh = build(image, slim);
            } else { // built-in default skins
                Optional<Resource> resource = client.getResourceManager().getResource(id);
                if (resource.isEmpty()) return null;
                try (InputStream in = resource.get().getInputStream(); NativeImage image = NativeImage.read(in)) {
                    mesh = build(image, slim);
                }
            }
        } catch (Exception e) {
            System.err.println("[HXT] Could not build 3D skin " + id + ": " + e);
        }
        if (mesh == null) BROKEN.add(key);
        else CACHE.put(key, mesh);
        return mesh;
    }

    private static Mesh build(NativeImage img, boolean slim) {
        if (img.getWidth() != 64 || img.getHeight() != 64) return null; // HD skins stay flat
        int arm = slim ? 3 : 4;
        return new Mesh(new float[][]{
                part(img, 32, 0, -4, -8, -4, 8, 8, 8, 0.5f),
                part(img, 16, 32, -4, 0, -2, 8, 12, 4, 0.3f),
                part(img, 40, 32, slim ? -2 : -3, -2, -2, arm, 12, 4, 0.3f),
                part(img, 48, 48, -1, -2, -2, arm, 12, 4, 0.3f),
                part(img, 0, 32, -2, 0, -2, 4, 12, 4, 0.28f),
                part(img, 0, 48, -2, 0, -2, 4, 12, 4, 0.28f),
        });
    }

    /** Faces: 0 top, 1 bottom, 2 right (-x), 3 front (-z), 4 left (+x), 5 back (+z). */
    private static float[] part(NativeImage img, int u, int v, float x0, float y0, float z0,
                                int w, int h, int d, float depth) {
        List<float[]> quads = new ArrayList<>();
        int[][] faces = {
                {u + d, v, w, d}, {u + d + w, v, w, d}, {u, v + d, d, h},
                {u + d, v + d, w, h}, {u + d + w, v + d, d, h}, {u + d + w + d, v + d, w, h}
        };
        float[] min = {x0, y0, z0};
        float[] size = {w, h, d};

        for (int face = 0; face < 6; face++) {
            int[] f = faces[face];
            // axis the face points along, and the axes that texture columns / rows run along
            int n = face < 2 ? 1 : (face == 2 || face == 4) ? 0 : 2;
            int a = (face == 2 || face == 4) ? 2 : 0;
            int b = face < 2 ? 2 : 1;
            boolean flipA = face == 2 || face == 5;
            boolean flipB = face < 2;
            int out = (face == 0 || face == 2 || face == 3) ? -1 : 1;

            for (int j = 0; j < f[3]; j++) {
                for (int i = 0; i < f[2]; i++) {
                    if (!solid(img, f[0] + i, f[1] + j)) continue;
                    int ca = flipA ? f[2] - 1 - i : i;
                    int cb = flipB ? f[3] - 1 - j : j;

                    float[] lo = new float[3];
                    float[] hi = new float[3];
                    // stretch the pixel grid slightly so neighbouring faces meet at the edges
                    float stepA = (size[a] + depth) / size[a];
                    float stepB = (size[b] + depth) / size[b];
                    lo[a] = min[a] - depth / 2 + ca * stepA;
                    hi[a] = lo[a] + stepA;
                    lo[b] = min[b] - depth / 2 + cb * stepB;
                    hi[b] = lo[b] + stepB;
                    float surface = out < 0 ? min[n] : min[n] + size[n];
                    lo[n] = Math.min(surface, surface + out * depth);
                    hi[n] = Math.max(surface, surface + out * depth);

                    float tu = (f[0] + i + 0.5f) / 64f;
                    float tv = (f[1] + j + 0.5f) / 64f;

                    quad(quads, lo, hi, n, out > 0, tu, tv); // outer face
                    // thin side walls only where the neighbouring pixel is empty
                    boolean aLowOpen = !neighbour(img, f, flipA ? i + 1 : i - 1, j);
                    boolean aHighOpen = !neighbour(img, f, flipA ? i - 1 : i + 1, j);
                    boolean bLowOpen = !neighbour(img, f, i, flipB ? j + 1 : j - 1);
                    boolean bHighOpen = !neighbour(img, f, i, flipB ? j - 1 : j + 1);
                    if (aLowOpen) quad(quads, lo, hi, a, false, tu, tv);
                    if (aHighOpen) quad(quads, lo, hi, a, true, tu, tv);
                    if (bLowOpen) quad(quads, lo, hi, b, false, tu, tv);
                    if (bHighOpen) quad(quads, lo, hi, b, true, tu, tv);
                }
            }
        }

        float[] result = new float[quads.size() * QUAD];
        for (int i = 0; i < quads.size(); i++) System.arraycopy(quads.get(i), 0, result, i * QUAD, QUAD);
        return result;
    }

    private static boolean neighbour(NativeImage img, int[] face, int i, int j) {
        return i >= 0 && j >= 0 && i < face[2] && j < face[3] && solid(img, face[0] + i, face[1] + j);
    }

    private static boolean solid(NativeImage img, int x, int y) {
        return (img.getColorArgb(x, y) >>> 24) > 20;
    }

    private static void quad(List<float[]> quads, float[] lo, float[] hi, int axis, boolean high,
                             float u, float v) {
        int p = (axis + 1) % 3;
        int q = (axis + 2) % 3;
        int[][] corners = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
        float[] data = new float[QUAD];
        for (int k = 0; k < 4; k++) {
            float[] pos = new float[3];
            pos[axis] = high ? hi[axis] : lo[axis];
            pos[p] = corners[k][0] == 0 ? lo[p] : hi[p];
            pos[q] = corners[k][1] == 0 ? lo[q] : hi[q];
            data[k * 5] = pos[0] / 16f;
            data[k * 5 + 1] = pos[1] / 16f;
            data[k * 5 + 2] = pos[2] / 16f;
            data[k * 5 + 3] = u;
            data[k * 5 + 4] = v;
        }
        data[20 + axis] = high ? 1 : -1;
        quads.add(data);
    }
}
