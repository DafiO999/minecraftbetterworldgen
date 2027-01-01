package com.dafifi.betterworldgen.client;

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
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
//#endif

/**
 * An ARGB image kept on the CPU and drawn as one textured quad.
 *
 * <p>The preview maps and icons would otherwise be thousands of small fills a frame, which cost tens of milliseconds on
 * every version: each fill is its own draw call before 1.21.6 and its own GUI render-state element after it.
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

    //#if MC >= 26.4
    //$$ private static GpuSampler nearest;
    //$$ // Minecraft 26.4 removed DynamicTexture: the image stays on the CPU and is copied into a GPU texture, like vanilla's map textures.
    //$$ private NativeImage image;
    //$$ private GpuTexture texture;
    //$$ private GpuTextureView view;
    //$$
    //$$ /** Draws texels u0..u1 × v0..v1 stretched over x0..x1 × y0..y1, without smoothing. */
    //$$ void draw(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int u0, int v0, int u1, int v1) {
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
    //$$ void draw(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int u0, int v0, int u1, int v1) {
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
    //$$ }
    //$$
    //$$ @Override
    //$$ public void close() {
    //$$     if (this.texture != null) this.texture.close();
    //$$     this.texture = null;
    //$$     this.dirty = true;
    //$$ }
    //#else
    private DynamicTexture texture;
    private ResourceLocation id;

    /** Draws texels u0..u1 × v0..v1 stretched over x0..x1 × y0..y1, without smoothing. */
    void draw(GuiGraphics graphics, int x0, int y0, int x1, int y1, int u0, int v0, int u1, int v1) {
        if (this.texture == null) {
            this.texture = new DynamicTexture(this.width, this.height, false);
            this.id = Minecraft.getInstance().getTextureManager().register("betterworldgen_" + this.name, this.texture);
            this.dirty = true;
        }
        if (this.dirty) {
            NativeImage image = this.texture.getPixels();
            for (int y = 0; y < this.height; y++) {
                for (int x = 0; x < this.width; x++) {
                    int argb = this.pixels[y * this.width + x];
                    // NativeImage stores ABGR here.
                    image.setPixelRGBA(x, y, argb & 0xFF00FF00 | (argb & 0xFF) << 16 | argb >> 16 & 0xFF);
                }
            }
            this.texture.upload();
            this.dirty = false;
        }
        graphics.blit(this.id, x0, y0, x1 - x0, y1 - y0, u0, v0, u1 - u0, v1 - v0, this.width, this.height);
    }

    @Override
    public void close() {
        if (this.id != null) Minecraft.getInstance().getTextureManager().release(this.id);
        this.id = null;
        this.texture = null;
        this.dirty = true;
    }
    //#endif
}
