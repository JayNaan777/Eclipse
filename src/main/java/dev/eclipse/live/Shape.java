package dev.eclipse.live;

import java.util.ArrayList;
import java.util.List;
import org.joml.Vector3f;

/**
 * A weapon out of boxes, rods and blades, in pixels of 16 to a block. It is drawn from its side, with the hand at 0: guns point
 * to the right, everything else points up. Z is how thick it is, the same to both sides.
 */
final class Shape {
    /** What a part is made of. A skin paints the body, and has a colour for each of the others. */
    enum Part { BODY, METAL, GRIP, GLOW }

    /** Four corners, which way they look and where they are on the quarter of the texture that belongs to their part, from 0 to 1. */
    record Quad(Vector3f[] at, Vector3f normal, float[] u, float[] v, Part part, float shade) {}

    private static final int SIDES = 8;

    private final List<Quad> quads = new ArrayList<>();
    private int parts;
    private float shade = 1;
    Vector3f least = new Vector3f(Float.MAX_VALUE);
    Vector3f most = new Vector3f(-Float.MAX_VALUE);

    /** A little lighter or darker than the one before, so that they can be told apart. */
    private void next() {
        shade = 0.9f + 0.14f * Stage.hash(parts++, 3, 17);
    }

    private static Vector3f at(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    /** It looks away from the middle of what it belongs to. */
    private void quad(Part part, Vector3f middle, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        // The diagonals, because one side can have no length.
        Vector3f normal = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
        if (normal.lengthSquared() < 1e-9f) return;
        normal.normalize();
        Vector3f own = new Vector3f(a).add(b).add(c).add(d).div(4);
        boolean inside = normal.dot(new Vector3f(own).sub(middle)) < 0;
        if (inside) normal.negate();
        // The game lights a side by the order of its corners, too.
        quads.add(new Quad(inside ? new Vector3f[] {a, d, c, b} : new Vector3f[] {a, b, c, d}, normal, null, null, part, shade));
        for (Vector3f corner : new Vector3f[] {a, b, c, d}) {
            least.min(corner);
            most.max(corner);
        }
    }

    private void hull(Part part, Vector3f[] one, Vector3f[] other) {
        Vector3f middle = new Vector3f();
        for (Vector3f corner : one) middle.add(corner);
        for (Vector3f corner : other) middle.add(corner);
        middle.div(one.length + other.length);
        for (int i = 0; i < one.length; i++) {
            int next = (i + 1) % one.length;
            quad(part, middle, one[i], one[next], other[next], other[i]);
        }
        for (Vector3f[] end : new Vector3f[][] {one, other}) for (int i = 1; i < end.length - 1; i += 2) quad(part, middle, end[0], end[i], end[i + 1], end[Math.min(i + 2, end.length - 1)]);
    }

    Shape box(Part part, double x1, double y1, double x2, double y2, double half) {
        return box(part, x1, y1, -half, x2, y2, half);
    }

    Shape box(Part part, double x1, double y1, double z1, double x2, double y2, double z2) {
        next();
        hull(part, new Vector3f[] {at(x1, y1, z1), at(x2, y1, z1), at(x2, y2, z1), at(x1, y2, z1)}, new Vector3f[] {at(x1, y1, z2), at(x2, y1, z2), at(x2, y2, z2), at(x1, y2, z2)});
        return this;
    }

    /** A box from one place to another. */
    Shape bar(Part part, double x1, double y1, double x2, double y2, double wide, double half) {
        next();
        double far = Math.hypot(x2 - x1, y2 - y1);
        double ax = -(y2 - y1) / far * wide / 2;
        double ay = (x2 - x1) / far * wide / 2;
        hull(part, new Vector3f[] {at(x1 + ax, y1 + ay, -half), at(x2 + ax, y2 + ay, -half), at(x2 - ax, y2 - ay, -half), at(x1 - ax, y1 - ay, -half)},
            new Vector3f[] {at(x1 + ax, y1 + ay, half), at(x2 + ax, y2 + ay, half), at(x2 - ax, y2 - ay, half), at(x1 - ax, y1 - ay, half)});
        return this;
    }

    Shape rod(Part part, double x1, double y1, double x2, double y2, double from, double to) {
        return rod(part, x1, y1, x2, y2, from, to, 0);
    }

    /** Round, and with two sizes a cone. */
    Shape rod(Part part, double x1, double y1, double x2, double y2, double from, double to, double z) {
        next();
        double far = Math.hypot(x2 - x1, y2 - y1);
        double ax = -(y2 - y1) / far;
        double ay = (x2 - x1) / far;
        Vector3f[] one = new Vector3f[SIDES];
        Vector3f[] other = new Vector3f[SIDES];
        for (int i = 0; i < SIDES; i++) {
            double turn = (i + 0.5) * 2 * Math.PI / SIDES;
            double side = Math.cos(turn);
            double deep = Math.sin(turn);
            one[i] = at(x1 + ax * side * from, y1 + ay * side * from, z + deep * from);
            other[i] = at(x2 + ax * side * to, y2 + ay * side * to, z + deep * to);
        }
        hull(part, one, other);
        return this;
    }

    Shape ball(Part part, double x, double y, double size) {
        double[] up = {-1, -0.7, 0, 0.7, 1};
        for (int i = 0; i < 4; i++) rod(part, x, y + up[i] * size, x, y + up[i + 1] * size, Math.sqrt(1 - up[i] * up[i]) * size + 0.01, Math.sqrt(1 - up[i + 1] * up[i + 1]) * size + 0.01);
        return this;
    }

    Shape ring(Part part, double x, double y, double inner, double outer, double half) {
        double[] line = new double[(SIDES * 2 + 1) * 4];
        for (int i = 0; i <= SIDES * 2; i++) {
            double turn = i * Math.PI / SIDES;
            line[i * 4] = x + Math.cos(turn) * inner;
            line[i * 4 + 1] = y + Math.sin(turn) * inner;
            line[i * 4 + 2] = x + Math.cos(turn) * outer;
            line[i * 4 + 3] = y + Math.sin(turn) * outer;
        }
        return strip(part, half, half, line);
    }

    /** Sharp on one side: pairs of a place on its back and one on its edge, all the way along. */
    Shape blade(Part part, double half, double... line) {
        return strip(part, half, 0.06, line);
    }

    /** The same with two edges: pairs of both edges. */
    Shape sword(Part part, double half, double... line) {
        double[] left = line.clone();
        double[] right = line.clone();
        for (int i = 0; i < line.length; i += 4) for (int k = 0; k < 2; k++) left[i + k] = right[i + k] = (line[i + k] + line[i + k + 2]) / 2;
        for (int i = 0; i < line.length; i += 4) for (int k = 0; k < 2; k++) left[i + 2 + k] = line[i + k];
        strip(part, half, 0.06, left);
        return strip(part, half, 0.06, right);
    }

    /** As thick everywhere. */
    Shape plate(Part part, double half, double... line) {
        return strip(part, half, half, line);
    }

    private Shape strip(Part part, double back, double edge, double... line) {
        next();
        for (int i = 0; i + 7 < line.length; i += 4) {
            Vector3f[] one = {at(line[i], line[i + 1], -back), at(line[i + 2], line[i + 3], -edge), at(line[i + 2], line[i + 3], edge), at(line[i], line[i + 1], back)};
            Vector3f[] other = {at(line[i + 4], line[i + 5], -back), at(line[i + 6], line[i + 7], -edge), at(line[i + 6], line[i + 7], edge), at(line[i + 4], line[i + 5], back)};
            hull(part, one, other);
        }
        return this;
    }

    /** All of it, with each place on the texture where it is seen from the side. */
    List<Quad> quads() {
        float size = Math.max(36, Math.max(most.x - least.x, Math.max(most.y - least.y, most.z - least.z)) + 1);
        return quads.stream().map(quad -> {
            float[] u = new float[4];
            float[] v = new float[4];
            Vector3f way = new Vector3f(quad.normal).absolute();
            for (int i = 0; i < 4; i++) {
                float x = quad.at[i].x - least.x;
                float y = most.y - quad.at[i].y;
                float z = quad.at[i].z - least.z;
                u[i] = (way.x > way.y && way.x > way.z ? z : x) / size;
                v[i] = (way.y > way.x && way.y > way.z ? z : y) / size;
            }
            return new Quad(quad.at, quad.normal, u, v, quad.part, quad.shade);
        }).toList();
    }
}
