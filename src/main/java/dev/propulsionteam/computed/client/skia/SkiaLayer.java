package dev.propulsionteam.computed.client.skia;

import java.nio.ByteBuffer;
import java.util.function.Consumer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import dev.propulsionteam.computed.Computed;
import io.github.humbleui.skija.BackendRenderTarget;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.ColorSpace;
import io.github.humbleui.skija.ColorType;
import io.github.humbleui.skija.DirectContext;
import io.github.humbleui.skija.FramebufferFormat;
import io.github.humbleui.skija.Surface;
import io.github.humbleui.skija.SurfaceOrigin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public final class SkiaLayer implements AutoCloseable {
    private static int counter;

    private final ResourceLocation textureId =
            ResourceLocation.fromNamespaceAndPath(Computed.MODID, "skia_layer/" + counter++);
    private DirectContext context;
    private BackendRenderTarget target;
    private Surface surface;
    private int fbo;
    private int texture;
    private int width;
    private int height;
    private boolean dirty = true;

    public void markDirty() {
        dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public void resize(int w, int h) {
        if (w <= 0 || h <= 0 || (w == width && h == height && surface != null)) {
            return;
        }
        try (GlStateGuard ignored = GlStateGuard.capture()) {
            if (context == null) {
                context = DirectContext.makeGL();
            }
            releaseTarget();
            width = w;
            height = h;
            texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                    (ByteBuffer) null);
            fbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
            target = BackendRenderTarget.makeGL(w, h, 0, 0, fbo, FramebufferFormat.GR_GL_RGBA8);
            surface = Surface.makeFromBackendRenderTarget(context, target, SurfaceOrigin.BOTTOM_LEFT,
                    ColorType.RGBA_8888, ColorSpace.getSRGB());
            Minecraft.getInstance().getTextureManager().register(textureId, new WrappedTexture(texture));
            dirty = true;
        }
    }

    public void paint(Consumer<Canvas> painter) {
        if (surface == null) {
            return;
        }
        try (GlStateGuard ignored = GlStateGuard.capture()) {
            context.resetGLAll();
            Canvas canvas = surface.getCanvas();
            canvas.clear(0x00000000);
            canvas.save();
            painter.accept(canvas);
            canvas.restore();
            context.flushAndSubmit(surface);
        }
        dirty = false;
    }

    public void blit(GuiGraphics graphics, int guiWidth, int guiHeight) {
        if (surface == null) {
            return;
        }
        graphics.blit(textureId, 0, 0, guiWidth, guiHeight, 0, height, width, -height, width, height);
    }

    private void releaseTarget() {
        if (surface != null) {
            surface.close();
            surface = null;
        }
        if (target != null) {
            target.close();
            target = null;
        }
        if (fbo != 0) {
            GL30.glDeleteFramebuffers(fbo);
            fbo = 0;
        }
        if (texture != 0) {
            GL11.glDeleteTextures(texture);
            texture = 0;
        }
    }

    @Override
    public void close() {
        try (GlStateGuard ignored = GlStateGuard.capture()) {
            releaseTarget();
            if (context != null) {
                context.abandon();
                context.close();
                context = null;
            }
        }
        Minecraft.getInstance().getTextureManager().release(textureId);
    }

    private static final class WrappedTexture extends AbstractTexture {
        WrappedTexture(int glId) {
            this.id = glId;
        }

        @Override
        public void load(ResourceManager manager) {
        }

        @Override
        public void releaseId() {
        }

        @Override
        public void close() {
        }
    }
}
