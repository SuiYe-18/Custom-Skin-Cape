package com.suiyetr.customskincape.client.skin;

import net.minecraft.resources.ResourceLocation;

/** One loaded skin file. */
public class SkinEntry {

    private final String name;
    private final ResourceLocation texture;
    private final ResourceLocation layerTexture;
    private final ResourceLocation thumbnail;
    private final boolean slim;
    private final int width;
    private final int height;

    public SkinEntry(String name, ResourceLocation texture, boolean slim, int width, int height) {
        this(name, texture, texture, null, slim, width, height);
    }

    public SkinEntry(String name, ResourceLocation texture, ResourceLocation thumbnail, boolean slim,
                     int width, int height) {
        this(name, texture, texture, thumbnail, slim, width, height);
    }

    public SkinEntry(String name, ResourceLocation texture, ResourceLocation layerTexture,
                     ResourceLocation thumbnail, boolean slim, int width, int height) {
        this.name = name;
        this.texture = texture;
        this.layerTexture = layerTexture;
        this.thumbnail = thumbnail;
        this.slim = slim;
        this.width = width;
        this.height = height;
    }

    public String name() {
        return name;
    }

    public ResourceLocation texture() {
        return texture;
    }

    /**
     * Texture handed to other renderers that assume the vanilla 64 x 64 layout
     * (3D Skin Layers builds its meshes from a 64 x 64 image). HD skins get a
     * downsampled twin here while the main renderer keeps the full resolution.
     */
    public ResourceLocation layerTexture() {
        return layerTexture == null ? texture : layerTexture;
    }

    /** Pre-composited face + hat image, or the full texture when there is none. */
    public ResourceLocation thumbnail() {
        return thumbnail == null ? texture : thumbnail;
    }

    public boolean hasThumbnail() {
        return thumbnail != null;
    }

    public boolean slim() {
        return slim;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public String modelLabel() {
        return slim ? "Slim" : "Classic";
    }
}
