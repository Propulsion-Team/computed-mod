package dev.propulsionteam.computed.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.propulsionteam.computed.content.monitors.widgets.Widget;
import dev.propulsionteam.computed.content.projector.ProjectorBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Draws the projected screen (semi-transparent) and the light cone from the projector's lens. */
public class ProjectorBlockEntityRenderer implements BlockEntityRenderer<ProjectorBlockEntity> {
    private static final int SCREEN_BACKGROUND = 0x55000000;
    private static final float BEAM_NEAR_ALPHA = 0.35f;
    private static final float BEAM_FAR_ALPHA = 0.05f;

    /** Translucent, double-sided and does not write depth, so the screen stays visible through the beam. */
    private static final class BeamType extends RenderType {
        static final RenderType BEAM = RenderType.create("computed_projector_beam",
                com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR,
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        /** Same, but writes depth so water and clouds behind the screen cannot draw over it. */
        static final RenderType SCREEN = RenderType.create("computed_projector_screen",
                com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR,
                com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 1536, false, true,
                RenderType.CompositeState.builder()
                        .setShaderState(POSITION_COLOR_SHADER)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false));

        private BeamType() {
            super("unused", com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR,
                    com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {});
        }
    }

    private final MonitorBlockEntityRenderer widgets;

    public ProjectorBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.widgets = new MonitorBlockEntityRenderer(ctx);
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(ProjectorBlockEntity be) {
        Direction facing = be.facing();
        double reach = be.distance() + 1.0;
        double radius = be.screenWidthBlocks() / 2.0 + 1.0;
        Vec3 c = Vec3.atCenterOf(be.getBlockPos()).add(
                facing.getStepX() * reach, facing.getStepY() * reach, facing.getStepZ() * reach);
        return new net.minecraft.world.phys.AABB(be.getBlockPos())
                .minmax(new net.minecraft.world.phys.AABB(c, c).inflate(radius));
    }

    @Override
    public boolean shouldRenderOffScreen(ProjectorBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void render(ProjectorBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int packedLight, int packedOverlay) {
        float anim = be.animate();
        if (anim <= 0f) {
            return;
        }
        // 0..0.5: the frame and light cone grow out of the lens; 0.5..1: the picture flickers on.
        float grow = smooth(Math.min(1f, anim / 0.5f));
        float flicker = Math.max(0f, (anim - 0.5f) / 0.5f);
        float shown = flicker <= 0f ? 0f : flicker >= 1f ? 1f : flickerAlpha(flicker);
        Direction facing = be.facing();
        double[] topAxis = dev.propulsionteam.computed.content.projector.ProjectorBlock.turn(0, 1, 0, facing);
        Vec3 up = new Vec3(topAxis[0], topAxis[1], topAxis[2]);
        // the lens sits 4/16 below the block centre and on the front face
        double[] lens = dev.propulsionteam.computed.content.projector.ProjectorBlock.turn(0, -4, 0, facing);
        Vec3 f = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        Vec3 right = f.cross(up);

        float distance = be.distance();
        float fullW = (float) be.screenWidthBlocks();
        float fullH = (float) be.screenHeightBlocks();
        float w = fullW * grow;
        float h = fullH * grow;
        int logicalW = be.logicalWidth();
        int logicalH = be.logicalHeight();

        pose.pushPose();
        pose.translate(0.5 + lens[0] / 16 + f.x * (distance + 0.5), 0.5 + lens[1] / 16 + f.y * (distance + 0.5),
                0.5 + lens[2] / 16 + f.z * (distance + 0.5));
        Matrix4f rot = new Matrix4f().set(new float[] {
                (float) right.x, (float) right.y, (float) right.z, 0f,
                (float) -up.x, (float) -up.y, (float) -up.z, 0f,
                (float) f.x, (float) f.y, (float) f.z, 0f,
                0f, 0f, 0f, 1f});
        pose.mulPose(rot);

        Matrix4f origin = new Matrix4f(pose.last().pose());
        drawBeam(buffers, origin, w, h, distance);

        VertexConsumer lines = buffers.getBuffer(BeamType.SCREEN);
        float frameAlpha = 1f - flicker;
        if (frameAlpha > 0f) {
            int argb = ((int) (frameAlpha * 255) << 24) | 0xD9F2FF;
            Matrix4f fm = new Matrix4f(origin).translate(-w / 2f, -h / 2f, -0.003f);
            float t = 0.02f;
            quad(fm, lines, 0, 0, w, t, argb);
            quad(fm, lines, 0, h - t, w, h, argb);
            quad(fm, lines, 0, 0, t, h, argb);
            quad(fm, lines, w - t, 0, w, h, argb);
        }
        if (shown <= 0f) {
            pose.popPose();
            return;
        }
        w = fullW;
        h = fullH;
        Matrix4f screen = new Matrix4f(origin).translate(-w / 2f, -h / 2f, 0f);
        VertexConsumer gui = buffers.getBuffer(BeamType.SCREEN);
        quad(new Matrix4f(screen).translate(0, 0, -0.002f), gui, 0, 0, w, h,
                ((int) (0x55 * shown) << 24));

        Matrix4f widgetMat = new Matrix4f(screen).scale(w / logicalW, h / logicalH, 1f);
        Matrix4f underfill = new Matrix4f(widgetMat).translate(0, 0, -0.0025f);
        Matrix4f fill = new Matrix4f(widgetMat).translate(0, 0, -0.0030f);
        Matrix4f edge = new Matrix4f(widgetMat).translate(0, 0, -0.0040f);
        Matrix4f detail = new Matrix4f(widgetMat).translate(0, 0, -0.0045f);
        Matrix4f text = new Matrix4f(widgetMat).translate(0, 0, -0.0050f);
        Font font = Minecraft.getInstance().font;
        for (Widget widget : be.shownList().widgets()) {
            widgets.renderWidget(widget, underfill, fill, edge, detail, text, buffers, font, BeamType.SCREEN, true);
        }
        pose.popPose();
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }

    /** Deterministic flicker: mostly off early, mostly on late, with hard on/off steps. */
    private static float flickerAlpha(float p) {
        int slot = (int) (p * 14f);
        int hash = slot * 0x9E3779B1;
        hash ^= hash >>> 15;
        float r = (hash & 0xFFFF) / 65535f;
        return r < p ? 1f : 0f;
    }

    /** A pyramid of light from the lens to the screen corners, strongest at the lens and fading out well before the screen. */
    private static void drawBeam(MultiBufferSource buffers, Matrix4f m, float w, float h, float distance) {
        VertexConsumer vc = buffers.getBuffer(BeamType.BEAM);
        long ms = System.currentTimeMillis();
        float[][] corners = {{-w / 2, -h / 2}, {w / 2, -h / 2}, {w / 2, h / 2}, {-w / 2, h / 2}};
        int slices = 6;
        for (int i = 0; i < 4; i++) {
            float[] a = corners[i];
            float[] b = corners[(i + 1) % 4];
            for (int s = 0; s < slices; s++) {
                float t0 = s / (float) slices;
                float t1 = (s + 1) / (float) slices;
                float a0 = alphaAt(t0) * shimmer(ms, t0);
                float a1 = alphaAt(t1) * shimmer(ms, t1);
                float z0 = -distance * (1f - t0);
                float z1 = -distance * (1f - t1);
                for (int side = 0; side < 2; side++) {
                    float[] p = side == 0 ? a : b;
                    float[] q = side == 0 ? b : a;
                    vertex(vc, m, p[0] * t0, p[1] * t0, z0, a0);
                    vertex(vc, m, q[0] * t0, q[1] * t0, z0, a0);
                    vertex(vc, m, q[0] * t1, q[1] * t1, z1, a1);
                    vertex(vc, m, p[0] * t1, p[1] * t1, z1, a1);
                }
            }
        }
    }

    /**
     * Projector-like flicker: a ~50 Hz lamp ripple, a bright band that drifts down the beam, and the odd brief dip.
     */
    private static float shimmer(long ms, float t) {
        long slot = ms / 20;
        int h = (int) slot * 0x9E3779B1;
        h ^= h >>> 15;
        float ripple = 0.82f + 0.18f * ((h & 0xFF) / 255f);
        int dipHash = (int) (ms / 90) * 0x85EBCA6B;
        dipHash ^= dipHash >>> 13;
        float dip = (dipHash & 0x3F) == 0 ? 0.45f : 1f;
        float band = 0.85f + 0.15f * (float) Math.sin(t * 9.0 - ms / 160.0);
        return ripple * dip * band;
    }

    /** Falloff along the beam: bright at the lens, nearly gone close to the screen. */
    private static float alphaAt(float t) {
        float k = 1f - t;
        return BEAM_NEAR_ALPHA * k * k * k;
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, float alpha) {
        vc.addVertex(m, x, y, z).setColor(0.85f, 0.95f, 1.0f, alpha);
    }

    private static void quad(Matrix4f mat, VertexConsumer vc, float x1, float y1, float x2, float y2, int argb) {
        float a = ((argb >> 24) & 0xFF) / 255f;
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        vc.addVertex(mat, x1, y2, 0).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, 0).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y1, 0).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, 0).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y1, 0).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y1, 0).setColor(r, g, b, a);
        vc.addVertex(mat, x2, y2, 0).setColor(r, g, b, a);
        vc.addVertex(mat, x1, y2, 0).setColor(r, g, b, a);
    }
}
