package dev.eclipse.live;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A model out of cubes, built from simple shapes. What is put last wins. */
final class Voxels {
    interface Paint {
        int at(int x, int y, int z);
    }

    private final Map<Long, int[]> cubes = new HashMap<>();
    int size;
    int[] x;
    int[] y;
    int[] z;
    int[] colour;
    /** The sides that no other cube covers. */
    int[] faces;

    private static long key(int x, int y, int z) {
        return ((x + 512L) * 1024 + y + 512) * 1024 + z + 512;
    }

    /** One colour, with a little change from cube to cube. */
    static Paint plain(int argb) {
        return (x, y, z) -> Stage.bright(argb, 0.92f + 0.16f * Stage.hash(x, y, z));
    }

    Voxels put(int x, int y, int z, int argb) {
        cubes.put(key(x, y, z), new int[] {x, y, z, argb});
        return this;
    }

    Voxels box(int x0, int y0, int z0, int x1, int y1, int z1, Paint paint) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) put(x, y, z, paint.at(x, y, z));
        return this;
    }

    Voxels ball(float cx, float cy, float cz, float rx, float ry, float rz, Paint paint) {
        for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) {
            for (int y = (int) Math.floor(cy - ry); y <= cy + ry; y++) {
                for (int z = (int) Math.floor(cz - rz); z <= cz + rz; z++) {
                    float dx = (x - cx) / rx;
                    float dy = (y - cy) / ry;
                    float dz = (z - cz) / rz;
                    if (dx * dx + dy * dy + dz * dz <= 1) put(x, y, z, paint.at(x, y, z));
                }
            }
        }
        return this;
    }

    /** A round bar that can get thinner on the way. */
    Voxels bar(float x0, float y0, float z0, float x1, float y1, float z1, float thick0, float thick1, Paint paint) {
        int steps = Math.max(1, (int) Math.ceil(2 * Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0))));
        for (int i = 0; i <= steps; i++) {
            float share = i / (float) steps;
            float thick = Stage.mix(thick0, thick1, share);
            float px = Stage.mix(x0, x1, share);
            float py = Stage.mix(y0, y1, share);
            float pz = Stage.mix(z0, z1, share);
            if (thick < 0.7f) put(Math.round(px), Math.round(py), Math.round(pz), paint.at(Math.round(px), Math.round(py), Math.round(pz)));
            else ball(px, py, pz, thick, thick, thick, paint);
        }
        return this;
    }

    /** A picture made of letters, with a colour for each, as thick as wanted. Row 0 is the top one, and the middle is at 0. */
    Voxels picture(int thick, Map<Character, Integer> colours, String... rows) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                Integer argb = colours.get(rows[row].charAt(column));
                if (argb == null) continue;
                for (int z = 0; z < thick; z++) put(column - rows[row].length() / 2, rows.length / 2 - row, z - thick / 2, Stage.bright(argb, 0.95f + 0.1f * Stage.hash(column, row, z)));
            }
        }
        return this;
    }

    /** Another model that is done, moved. */
    Voxels add(Voxels other, int dx, int dy, int dz) {
        for (int i = 0; i < other.size; i++) put(other.x[i] + dx, other.y[i] + dy, other.z[i] + dz, other.colour[i]);
        return this;
    }

    Voxels take(int x, int y, int z) {
        cubes.remove(key(x, y, z));
        return this;
    }

    boolean has(int x, int y, int z) {
        return cubes.containsKey(key(x, y, z));
    }

    /** Ends the building. The cubes are in the order of their height, the lowest first. */
    Voxels done() {
        List<int[]> all = new ArrayList<>(cubes.values());
        all.sort((a, b) -> a[1] != b[1] ? a[1] - b[1] : a[0] != b[0] ? a[0] - b[0] : a[2] - b[2]);
        size = all.size();
        x = new int[size];
        y = new int[size];
        z = new int[size];
        colour = new int[size];
        faces = new int[size];
        for (int i = 0; i < size; i++) {
            int[] cube = all.get(i);
            x[i] = cube[0];
            y[i] = cube[1];
            z[i] = cube[2];
            colour[i] = cube[3];
            faces[i] = (has(x[i] + 1, y[i], z[i]) ? 0 : 1) | (has(x[i] - 1, y[i], z[i]) ? 0 : 2) | (has(x[i], y[i] + 1, z[i]) ? 0 : 4)
                | (has(x[i], y[i] - 1, z[i]) ? 0 : 8) | (has(x[i], y[i], z[i] + 1) ? 0 : 16) | (has(x[i], y[i], z[i] - 1) ? 0 : 32);
        }
        return this;
    }
}
