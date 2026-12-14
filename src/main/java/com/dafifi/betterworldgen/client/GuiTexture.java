package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.BetterWorldGeneration;
//#if MC >= 26.1
//$$ import com.mojang.blaze3d.platform.NativeImage;
//$$ import com.mojang.blaze3d.systems.RenderSystem;
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//#if MC >= 26.4
//$$ import com.mojang.renderpearl.api.GpuFormat;
//$$ import com.mojang.renderpearl.api.device.GpuDevice;
//$$ import com.mojang.renderpearl.api.textures.GpuTexture;
//$$ import com.mojang.renderpearl.api.textures.GpuTextureView;
//#else
//$$ import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif
//#if MC >= 26.3
//$$ import com.mojang.renderpearl.api.textures.FilterMode;
//$$ import com.mojang.renderpearl.api.textures.GpuSampler;
//#else
//$$ import com.mojang.blaze3d.textures.FilterMode;
//$$ import com.mojang.blaze3d.textures.GpuSampler;
//#endif
//#else
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
//#endif

/**
 * An ARGB image kept on the CPU and drawn as one textured quad.
 *
 * <p>Since Minecraft 1.21.6 every {@code fill()} becomes a GUI render-state element that is checked against the
 * elements already queued, so thousands of small fills (a preview map drawn cell by cell) cost tens of milliseconds a
 * frame. One texture is one element.
 *
 * <p>26.x calls the texture API directly. The 1.21.x jar must be byte-identical for every 1.21 release, so there the API
 * is looked up by reflection, and only on 1.21.6 – 1.21.11. On older releases, or if the lookup or a call fails, {@link
 * #draw} returns false and callers draw with fills, which those releases batch cheaply.
 */
final class GuiTexture implements AutoCloseable {
    private final String name;
    private final int width;
    private final int height;
    private final int[] pixels;
    private boolean dirty = true;

    GuiTexture(String name, int width, int height) {
        this.name = name;
        this.width = width;
        this.height = height;
        this.pixels = new int[width * height];
    }

    int width() { return this.width; }
    int height() { return this.height; }

    void set(int x, int y, int argb) {
        int index = y * this.width + x;
        if (this.pixels[index] != argb) {
            this.pixels[index] = argb;
            this.dirty = true;
        }
    }

    /** Whether textures can be drawn on this Minecraft version; false means draw with fills instead. */
    static boolean supported() {
        //#if MC >= 26.1
        //$$ return true;
        //#else
        return Reflective.API != null && !Reflective.failed;
        //#endif
    }

    //#if MC >= 26.4
    //$$ private static GpuSampler nearest;
    //$$ // Minecraft 26.4 removed DynamicTexture: the image stays on the CPU and is copied into a GPU texture, like vanilla's map textures.
    //$$ private NativeImage image;
    //$$ private GpuTexture texture;
    //$$ private GpuTextureView view;
    //$$
    //$$ /** Draws texels u0..u1 × v0..v1 stretched over x0..x1 × y0..y1, without smoothing. */
    //$$ boolean draw(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int u0, int v0, int u1, int v1) {
    //$$     GpuDevice device = RenderSystem.getDevice();
    //$$     if (this.texture == null) {
    //$$         this.image = new NativeImage(this.width, this.height, false);
    //$$         this.texture = device.createTexture(() -> "betterworldgen:" + this.name, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
    //$$             GpuFormat.RGBA8_UNORM, this.width, this.height, 1, 1);
    //$$         this.view = device.createTextureView(this.texture);
    //$$         this.dirty = true;
    //$$     }
    //$$     if (this.dirty) {
    //$$         for (int y = 0; y < this.height; y++) {
    //$$             for (int x = 0; x < this.width; x++) this.image.setPixel(x, y, this.pixels[y * this.width + x]);
    //$$         }
    //$$         this.image.writeToGpuTexture(device.createCommandEncoder(), this.texture);
    //$$         this.dirty = false;
    //$$     }
    //$$     if (nearest == null) nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
    //$$     graphics.blit(this.view, nearest, x0, y0, x1, y1, (float) u0 / this.width, (float) u1 / this.width,
    //$$         (float) v0 / this.height, (float) v1 / this.height);
    //$$     return true;
    //$$ }
    //$$
    //$$ @Override
    //$$ public void close() {
    //$$     if (this.view != null) this.view.close();
    //$$     if (this.texture != null) this.texture.close();
    //$$     if (this.image != null) this.image.close();
    //$$     this.view = null;
    //$$     this.texture = null;
    //$$     this.image = null;
    //$$     this.dirty = true;
    //$$ }
    //#elif MC >= 26.1
    //$$ private static GpuSampler nearest;
    //$$ private DynamicTexture texture;
    //$$
    //$$ /** Draws texels u0..u1 × v0..v1 stretched over x0..x1 × y0..y1, without smoothing. */
    //$$ boolean draw(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int u0, int v0, int u1, int v1) {
    //$$     if (this.texture == null) this.texture = new DynamicTexture(() -> "betterworldgen:" + this.name, this.width, this.height, false);
    //$$     if (this.dirty) {
    //$$         NativeImage image = this.texture.getPixels();
    //$$         for (int y = 0; y < this.height; y++) {
    //$$             for (int x = 0; x < this.width; x++) image.setPixel(x, y, this.pixels[y * this.width + x]);
    //$$         }
    //$$         this.texture.upload();
    //$$         this.dirty = false;
    //$$     }
    //$$     if (nearest == null) nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
    //$$     graphics.blit(this.texture.getTextureView(), nearest, x0, y0, x1, y1, (float) u0 / this.width, (float) u1 / this.width,
    //$$         (float) v0 / this.height, (float) v1 / this.height);
    //$$     return true;
    //$$ }
    //$$
    //$$ @Override
    //$$ public void close() {
    //$$     if (this.texture != null) this.texture.close();
    //$$     this.texture = null;
    //$$     this.dirty = true;
    //$$ }
    //#else
    private Object id;
    private Object texture;
    /** What the GPU copy holds, so an upload only rewrites the pixels that changed. */
    private int[] uploaded;

    /** Draws texels u0..u1 × v0..v1 stretched over x0..x1 × y0..y1, without smoothing; false when unsupported. */
    boolean draw(GuiGraphics graphics, int x0, int y0, int x1, int y1, int u0, int v0, int u1, int v1) {
        Reflective api = Reflective.API;
        if (api == null || Reflective.failed) return false;
        try {
            if (this.texture == null) {
                this.texture = api.newTexture.newInstance("betterworldgen:" + this.name, this.width, this.height, false);
                this.id = api.makeId.invoke(null, "betterworldgen", "dynamic/" + this.name + "_" + Integer.toHexString(System.identityHashCode(this)));
                api.register.invoke(Minecraft.getInstance().getTextureManager(), this.id, this.texture);
                api.makeNearest(this.texture);
                this.uploaded = null;
                this.dirty = true;
            }
            if (this.dirty) {
                Object image = api.getPixels.invoke(this.texture);
                for (int i = 0; i < this.pixels.length; i++) {
                    if (this.uploaded == null || this.uploaded[i] != this.pixels[i]) {
                        api.setPixel.invoke(image, i % this.width, i / this.width, this.pixels[i]);
                    }
                }
                api.upload.invoke(this.texture);
                this.uploaded = this.pixels.clone();
                this.dirty = false;
            }
            api.blit.invoke(graphics, this.id, x0, y0, x1, y1, (float) u0 / this.width, (float) u1 / this.width,
                (float) v0 / this.height, (float) v1 / this.height);
            return true;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            Throwable cause = exception instanceof InvocationTargetException target ? target.getCause() : exception;
            BetterWorldGeneration.LOGGER.warn("Drawing textures failed; the world generation screen falls back to plain fills", cause);
            Reflective.failed = true;
            this.close();
            return false;
        }
    }

    @Override
    public void close() {
        Reflective api = Reflective.API;
        if (api != null && this.id != null) {
            try {
                api.release.invoke(Minecraft.getInstance().getTextureManager(), this.id);
            } catch (ReflectiveOperationException | RuntimeException exception) {
                BetterWorldGeneration.LOGGER.debug("Could not release a preview texture", exception);
            }
        }
        this.id = null;
        this.texture = null;
        this.uploaded = null;
        this.dirty = true;
    }

    /** The 1.21.6 – 1.21.11 texture API, or {@code null} on releases that batch fills themselves. */
    private static final class Reflective {
        static final Reflective API = find();
        static volatile boolean failed;

        final Constructor<?> newTexture;
        final Method getPixels;
        final Method setPixel;
        final Method upload;
        final Method makeId;
        final Method register;
        final Method release;
        final Method blit;
        /** {@code setFilter(boolean, boolean)} up to 1.21.10. */
        final Method setFilter;
        /** The {@code sampler} field and a nearest-filtering sampler from 1.21.11 on. */
        final Field sampler;
        final Object nearestSampler;

        private Reflective() throws ReflectiveOperationException {
            Class<?> dynamicTexture = Class.forName("net.minecraft.client.renderer.texture.DynamicTexture");
            Class<?> nativeImage = Class.forName("com.mojang.blaze3d.platform.NativeImage");
            this.newTexture = dynamicTexture.getConstructor(String.class, int.class, int.class, boolean.class);
            this.getPixels = dynamicTexture.getMethod("getPixels");
            this.upload = dynamicTexture.getMethod("upload");
            this.setPixel = nativeImage.getMethod("setPixel", int.class, int.class, int.class);
            // blit(id, x0, y0, x1, y1, u0, u1, v0, v1); the id class is ResourceLocation, renamed Identifier in 1.21.11.
            Method blit = null;
            for (Method method : GuiGraphics.class.getMethods()) {
                Class<?>[] p = method.getParameterTypes();
                if (!method.getName().equals("blit") || p.length != 9 || p[0].isPrimitive()) continue;
                boolean shape = true;
                for (int i = 1; i < 5; i++) shape &= p[i] == int.class;
                for (int i = 5; i < 9; i++) shape &= p[i] == float.class;
                if (shape) blit = method;
            }
            if (blit == null) throw new NoSuchMethodException("GuiGraphics.blit(id, 4 ints, 4 floats)");
            this.blit = blit;
            Class<?> idClass = blit.getParameterTypes()[0];
            this.makeId = idClass.getMethod("fromNamespaceAndPath", String.class, String.class);
            if (!Modifier.isStatic(this.makeId.getModifiers())) throw new NoSuchMethodException("static fromNamespaceAndPath");
            this.register = TextureManager.class.getMethod("register", idClass, AbstractTexture.class);
            this.release = TextureManager.class.getMethod("release", idClass);
            Method setFilter = null;
            try {
                setFilter = AbstractTexture.class.getMethod("setFilter", boolean.class, boolean.class);
            } catch (NoSuchMethodException ignored) {
                // 1.21.11 replaced it with the sampler below.
            }
            this.setFilter = setFilter;
            Field sampler = null;
            Object nearest = null;
            if (setFilter == null) {
                sampler = AbstractTexture.class.getDeclaredField("sampler");
                sampler.setAccessible(true);
                Class<?> filterMode = Class.forName("com.mojang.blaze3d.textures.FilterMode");
                Object cache = Class.forName("com.mojang.blaze3d.systems.RenderSystem").getMethod("getSamplerCache").invoke(null);
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object nearestMode = Enum.valueOf((Class) filterMode, "NEAREST");
                nearest = cache.getClass().getMethod("getClampToEdge", filterMode).invoke(cache, nearestMode);
            }
            this.sampler = sampler;
            this.nearestSampler = nearest;
        }

        /** Pixel-sharp scaling instead of the default smoothing. */
        void makeNearest(Object texture) throws ReflectiveOperationException {
            if (this.setFilter != null) this.setFilter.invoke(texture, false, false);
            else this.sampler.set(texture, this.nearestSampler);
        }

        private static Reflective find() {
            try {
                // The render-state GUI that makes many fills slow arrived in 1.21.6 together with this API.
                Class.forName("net.minecraft.client.gui.render.state.GuiRenderState");
            } catch (ClassNotFoundException olderRelease) {
                return null;
            }
            try {
                return new Reflective();
            } catch (ReflectiveOperationException | RuntimeException exception) {
                BetterWorldGeneration.LOGGER.warn("Texture API not found; the world generation screen draws with plain fills", exception);
                return null;
            }
        }
    }
    //#endif
}
