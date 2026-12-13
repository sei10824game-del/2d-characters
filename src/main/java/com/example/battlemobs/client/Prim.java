package com.example.battlemobs.client;

import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Tiny flat-colour primitive drawer (boxes, prisms, spheres) on a white texture. */
final class Prim {
    final PoseStack ps; final VertexConsumer vc; final int light;
    Prim(PoseStack ps, VertexConsumer vc, int light) { this.ps = ps; this.vc = vc; this.light = light; }

    private void v(Matrix4f m, Matrix3f n, float r, float g, float b, float x, float y, float z, float nx, float ny, float nz) {
        vc.vertex(m, x, y, z).color(r, g, b, 1f).uv(.5f, .5f).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
    void quad(int rgb, float... p) {
        Matrix4f m = ps.last().pose(); Matrix3f n = ps.last().normal();
        float ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2], bx = p[9] - p[0], by = p[10] - p[1], bz = p[11] - p[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-8f) { nx = 0; ny = 1; nz = 0; l = 1; }
        nx /= l; ny /= l; nz /= l;
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        for (int i = 0; i < 4; i++) v(m, n, r, g, b, p[i * 3], p[i * 3 + 1], p[i * 3 + 2], nx, ny, nz);
    }
    void box(int c, float x0, float y0, float z0, float x1, float y1, float z1) {
        quad(c, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1); quad(c, x0, y0, z0, x0, y0, z1, x1, y0, z1, x1, y0, z0);
        quad(c, x0, y0, z1, x0, y1, z1, x1, y1, z1, x1, y0, z1); quad(c, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
        quad(c, x0, y0, z0, x0, y1, z0, x0, y1, z1, x0, y0, z1); quad(c, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
    }
    /** Prism over an xz polygon. */
    void poly(int c, float[][] pts, float y0, float y1) {
        int n = pts.length; float cx = 0, cz = 0; for (float[] p : pts) { cx += p[0] / n; cz += p[1] / n; }
        for (int i = 0; i < n; i++) {
            float[] a = pts[i], b = pts[(i + 1) % n];
            quad(c, a[0], y0, a[1], b[0], y0, b[1], b[0], y1, b[1], a[0], y1, a[1]);
            quad(c, cx, y1, cz, a[0], y1, a[1], b[0], y1, b[1], b[0], y1, b[1]);
            quad(c, cx, y0, cz, b[0], y0, b[1], a[0], y0, a[1], a[0], y0, a[1]);
        }
    }
    void ngon(int c, int n, float r, float y0, float y1, float rotDeg) {
        float[][] pts = new float[n][2];
        for (int i = 0; i < n; i++) { double a = Math.toRadians(rotDeg) + Math.PI * 2 * i / n; pts[i][0] = (float) (Math.sin(a) * r); pts[i][1] = (float) (Math.cos(a) * r); }
        poly(c, pts, y0, y1);
    }
    void sphere(int c, float cx, float cy, float cz, float r, int lat, int lon) {
        Matrix4f m = ps.last().pose(); Matrix3f n = ps.last().normal();
        float cr = (c >> 16 & 255) / 255f, cg = (c >> 8 & 255) / 255f, cb = (c & 255) / 255f;
        for (int i = 0; i < lat; i++) for (int j = 0; j < lon; j++) {
            int[][] k = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
            for (int[] q : k) {
                double th = Math.PI * q[0] / lat, ph = Math.PI * 2 * q[1] / lon;
                float x = (float) (Math.sin(th) * Math.cos(ph)), y = (float) Math.cos(th), z = (float) (Math.sin(th) * Math.sin(ph));
                v(m, n, cr, cg, cb, cx + x * r, cy + y * r, cz + z * r, x, y, z);
            }
        }
    }
}
