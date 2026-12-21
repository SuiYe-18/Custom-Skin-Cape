package com.suiyetr.customskincape.client.skin;

import com.mojang.blaze3d.platform.NativeImage;
import com.suiyetr.customskincape.CustomSkinCape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Holds the skin library and the cape library. Both are plain folders of PNG files
 * under config/customskincape, loaded into dynamic textures at runtime.
 */
public final class SkinFileManager {

    public static final Library SKINS = new Library("customskincape/skins", false);
    public static final Library CAPES = new Library("customskincape/capes", true);

    private SkinFileManager() {
    }

    public static ResourceLocation skinTextureFor(UUID playerId, boolean isLocalPlayer) {
        if (!com.suiyetr.customskincape.client.config.ClientConfig.get().enableCustomSkin) {
            return null;
        }
        if (deferToExternalLoader()) {
            return null;
        }
        if (isLocalPlayer) {
            return SKINS.textureForLocalPlayer(true);
        }
        return com.suiyetr.customskincape.client.net.RemoteSkinStore.skin(playerId);
    }

    public static ResourceLocation capeTextureFor(UUID playerId, boolean isLocalPlayer) {
        if (!com.suiyetr.customskincape.client.config.ClientConfig.get().enableCustomCape) {
            return null;
        }
        if (deferToExternalLoader()) {
            return null;
        }
        if (isLocalPlayer) {
            return CAPES.textureForLocalPlayer(true);
        }
        return com.suiyetr.customskincape.client.net.RemoteSkinStore.cape(playerId);
    }

    /**
     * Handed to renderers that assume the vanilla 64 x 64 layout (3D Skin Layers,
     * head previews). Always 64 x 64, so those renderers accept our textures.
     */
    public static ResourceLocation layerTextureFor(UUID playerId, boolean isLocalPlayer) {
        if (!com.suiyetr.customskincape.client.config.ClientConfig.get().enableCustomSkin) {
            return null;
        }
        if (deferToExternalLoader()) {
            return null;
        }
        if (isLocalPlayer) {
            SkinEntry entry = SKINS.appliedEntry();
            return entry == null ? null : entry.layerTexture();
        }
        return com.suiyetr.customskincape.client.net.RemoteSkinStore.skin(playerId);
    }

    /** Custom Skin Loader takes over the whole skin pipeline when the user asks for it. */
    private static boolean deferToExternalLoader() {
        return com.suiyetr.customskincape.client.compat.ModCompat.CUSTOM_SKIN_LOADER
                && com.suiyetr.customskincape.client.config.ClientConfig.get().preferExternalSkinLoader;
    }

    /** One folder of PNG files. */
    public static final class Library {

        private static final Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

        private final String subFolder;
        private final boolean capeMode;
        private final Map<String, SkinEntry> entries = new HashMap<>();
        private final Map<String, Path> sources = new HashMap<>();
        private final List<DynamicTexture> liveTextures = new ArrayList<>();
        private String applied;

        private Library(String subFolder, boolean capeMode) {
            this.subFolder = subFolder;
            this.capeMode = capeMode;
        }

        public String subFolder() {
            return subFolder;
        }

        public boolean isCapeLibrary() {
            return capeMode;
        }

        public Path ensureFolder() {
            Path path = new File(Minecraft.getInstance().gameDirectory, "config/" + subFolder).toPath();
            try {
                Files.createDirectories(path);
            } catch (IOException e) {
                LOGGER.error("Could not create folder {}", path, e);
            }
            return path;
        }

        public List<SkinEntry> scan() {
            entries.clear();
            sources.clear();
            releaseTextures();
            if (applied != null && !entries.containsKey(applied)) {
                applied = null;
            }
            Path dir = ensureFolder();
            List<File> files = new ArrayList<>();
            File[] listing = dir.toFile().listFiles();
            if (listing != null) {
                for (File f : listing) {
                    if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).endsWith(".png")) {
                        files.add(f);
                    }
                }
            }
            files.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
            for (File file : files) {
                SkinEntry entry = load(file);
                if (entry != null) {
                    entries.put(entry.name(), entry);
                    sources.put(entry.name(), file.toPath());
                }
            }
            LOGGER.info("Loaded {} {} file(s)", entries.size(), capeMode ? "cape" : "skin");
            return list();
        }

        public List<SkinEntry> list() {
            List<SkinEntry> out = new ArrayList<>(entries.values());
            out.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
            return out;
        }

        public SkinEntry get(String name) {
            SkinEntry entry = entries.get(name);
            if (entry != null) {
                return entry;
            }
            for (SkinEntry candidate : entries.values()) {
                if (candidate.name().equalsIgnoreCase(name)) {
                    return candidate;
                }
            }
            return null;
        }

        public boolean apply(String name) {
            SkinEntry entry = get(name);
            if (entry == null) {
                return false;
            }
            applied = entry.name();
            LOGGER.info("Applied {} {}", capeMode ? "cape" : "skin", entry.name());
            return true;
        }

        public void clear() {
            applied = null;
        }

        public String appliedName() {
            return applied;
        }

        /** The PNG on disk behind the applied entry, or null for the account skin. */
        public Path appliedPath() {
            return applied == null ? null : sources.get(applied);
        }

        public ResourceLocation textureForLocalPlayer(boolean isLocalPlayer) {
            if (!isLocalPlayer || applied == null) {
                return null;
            }
            SkinEntry entry = entries.get(applied);
            return entry == null ? null : entry.texture();
        }

        /** The applied entry, or null when the account skin is in use. */
        public SkinEntry appliedEntry() {
            return applied == null ? null : entries.get(applied);
        }

        /** Registers a texture that was downloaded instead of read from disk. */
        public SkinEntry register(String name, byte[] bytes) {
            if (bytes == null || bytes.length > 8 * 1024 * 1024) {
                return null;
            }
            try (java.io.ByteArrayInputStream in = new java.io.ByteArrayInputStream(bytes)) {
                NativeImage image = NativeImage.read(in);
                int w = image.getWidth();
                int h = image.getHeight();
                if (textureScale(w, h, capeMode) <= 0) {
                    image.close();
                    return null;
                }
                ResourceLocation id = new ResourceLocation(
                        CustomSkinCape.MODID,
                        (capeMode ? "capes/" : "skins/") + safePath(name) + "_" + shortHash(bytes));
                DynamicTexture texture = new DynamicTexture(image);
                texture.setFilter(false, false);
                Minecraft.getInstance().getTextureManager().register(id, texture);
                liveTextures.add(texture);
                SkinEntry entry = new SkinEntry(name, id, !capeMode && SkinModelDetector.isSlim(image), w, h);
                entries.put(name, entry);
                return entry;
            } catch (Exception e) {
                LOGGER.error("Failed to register {}", name, e);
                return null;
            }
        }

        /**
         * Returns the integer scale factor of a texture over the vanilla layout,
         * or 0 when the image is not an aligned multiple of it.
         */
        static int textureScale(int width, int height, boolean capeMode) {
            if (width < 64 || width % 64 != 0 || width / 64 > 32) {
                return 0;
            }
            int scale = width / 64;
            if (capeMode) {
                return (height == width / 2 && height % 32 == 0) ? scale : 0;
            }
            if (height % 32 != 0) {
                return 0;
            }
            return (height == width || height * 2 == width) ? scale : 0;
        }

        private SkinEntry load(File file) {
            try {
                byte[] bytes = Files.readAllBytes(file.toPath());
                if (bytes.length > 8 * 1024 * 1024) {
                    LOGGER.warn("Skipping {}: file is larger than 8 MB", file.getName());
                    return null;
                }
                NativeImage image;
                try (var in = Files.newInputStream(file.toPath())) {
                    image = NativeImage.read(in);
                }
                int sourceWidth = image.getWidth();
                int sourceHeight = image.getHeight();
                int scale = textureScale(sourceWidth, sourceHeight, capeMode);

                // The player model's UVs are normalised, so a texture that is an exact
                // integer multiple of the 64 × 64 (skin) or 64 × 32 (cape) layout is
                // sampled identically and keeps every extra pixel. Those are loaded at
                // native resolution - no downsampling, real 128 × 128 / 256 × 256 detail.
                // Only genuinely exotic sizes fall back to a 64-based resample.
                NativeImage working;
                if (scale > 0) {
                    working = image;
                    if (scale > 1) {
                        LOGGER.info("Loading {} at native {} x {} ({}x HD)", file.getName(),
                                sourceWidth, sourceHeight, scale);
                    }
                } else {
                    int targetWidth = 64;
                    int targetHeight = capeMode ? 32 : (sourceHeight == sourceWidth ? 64 : 32);
                    working = resample(image, targetWidth, targetHeight);
                    image.close();
                }

                String baseName = stripExtension(file.getName());
                ResourceLocation id = new ResourceLocation(
                        CustomSkinCape.MODID,
                        (capeMode ? "capes/" : "skins/") + safePath(baseName) + "_" + shortHash(bytes));

                DynamicTexture texture = new DynamicTexture(working);
                texture.setFilter(false, false);
                Minecraft.getInstance().getTextureManager().register(id, texture);
                liveTextures.add(texture);

                // 3D Skin Layers and similar renderers only understand the vanilla
                // 64 x 64 layout, so HD skins also get a 64 x 64 twin here. The main
                // renderer keeps the full resolution texture.
                ResourceLocation layerTexture = id;
                if (!capeMode && (sourceWidth != 64 || sourceHeight != 64)) {
                    NativeImage low = to64(working);
                    ResourceLocation layerId = new ResourceLocation(CustomSkinCape.MODID,
                            "skins/" + safePath(baseName) + "_" + shortHash(bytes) + "_low");
                    DynamicTexture layerDynamic = new DynamicTexture(low);
                    layerDynamic.setFilter(false, false);
                    Minecraft.getInstance().getTextureManager().register(layerId, layerDynamic);
                    liveTextures.add(layerDynamic);
                    layerTexture = layerId;
                }

                // Skins also get a pre-composited face+hat thumbnail. Compositing on the
                // CPU guarantees the second layer shows up regardless of GUI draw order.
                ResourceLocation thumbnail = null;
                if (!capeMode) {
                    int pixelsPerFace = Math.max(1, working.getWidth() / 64);
                    NativeImage thumb = composeHead(working, pixelsPerFace);
                    if (thumb != null) {
                        ResourceLocation thumbId = new ResourceLocation(CustomSkinCape.MODID,
                                "skins/" + safePath(baseName) + "_" + shortHash(bytes) + "_face");
                        DynamicTexture thumbTexture = new DynamicTexture(thumb);
                        thumbTexture.setFilter(false, false);
                        Minecraft.getInstance().getTextureManager().register(thumbId, thumbTexture);
                        liveTextures.add(thumbTexture);
                        thumbnail = thumbId;
                        LOGGER.info("Thumbnail {} -> {} x {}", baseName, thumb.getWidth(), thumb.getHeight());
                        dumpThumbnail(baseName, working, thumb, pixelsPerFace);
                    } else {
                        LOGGER.warn("No face thumbnail for {} ({} x {})", baseName, sourceWidth, sourceHeight);
                    }
                }

                boolean slim = !capeMode && SkinModelDetector.isSlim(working);
                return new SkinEntry(baseName, id, layerTexture, thumbnail, slim, sourceWidth, sourceHeight);
            } catch (Exception e) {
                LOGGER.error("Failed to load {}", file.getName(), e);
                return null;
            }
        }

        /**
         * Writes the base face, the hat layer and the composite to
         * config/customskincape/debug so the result can be inspected outside the game.
         */
        private static void dumpThumbnail(String name, NativeImage source, NativeImage composite, int pixels) {
            try {
                Path dir = new File(Minecraft.getInstance().gameDirectory,
                        "config/customskincape/debug").toPath();
                Files.createDirectories(dir);
                String prefix = safePath(name) + "_";
                composite.writeToFile(dir.resolve(prefix + "face.png").toFile());
                for (int layer = 0; layer < 2; layer++) {
                    int size = 8 * pixels;
                    int originX = (layer == 0 ? 8 : 40) * pixels;
                    NativeImage part = new NativeImage(size, size, false);
                    for (int y = 0; y < size; y++) {
                        for (int x = 0; x < size; x++) {
                            part.setPixelRGBA(x, y, source.getPixelRGBA(originX + x, y + 8 * pixels));
                        }
                    }
                    part.writeToFile(dir.resolve(prefix + (layer == 0 ? "base.png" : "hat.png")).toFile());
                    part.close();
                }
            } catch (Exception e) {
                LOGGER.warn("Could not dump debug images for {}", name, e);
            }
        }

        /**
         * Builds the flat 8 × 8 face crop with the hat layer (40, 8) composited on top,
         * sampled at native resolution so HD skins stay sharp.
         */
        private static NativeImage composeHead(NativeImage source, int pixels) {
            if (source.getWidth() < 48 * pixels || source.getHeight() < 16 * pixels) {
                return null;
            }
            int size = 8 * pixels;
            NativeImage out = new NativeImage(size, size, false);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    int base = source.getPixelRGBA(8 * pixels + x, 8 * pixels + y);
                    int hat = source.getPixelRGBA(40 * pixels + x, 8 * pixels + y);
                    out.setPixelRGBA(x, y, blend(base, hat, 1.0F));
                }
            }
            return out;
        }


        /** Blends {@code over} onto {@code base}, dimming it by {@code light} first. */
        private static int blend(int base, int over, float light) {
            int alpha = (over >> 24) & 0xFF;
            if (alpha <= 0) {
                return base;
            }
            if (light < 0.999F) {
                int r = (int) (((over & 0xFF) * light));
                int g = (int) ((((over >> 8) & 0xFF) * light));
                int b = (int) ((((over >> 16) & 0xFF) * light));
                over = (alpha << 24) | (Math.min(255, b) << 16) | (Math.min(255, g) << 8) | Math.min(255, r);
            }
            if (alpha >= 250) {
                return over;
            }
            int baseAlpha = (base >> 24) & 0xFF;
            int outAlpha = alpha + baseAlpha * (255 - alpha) / 255;
            if (outAlpha <= 0) {
                return 0;
            }
            int r = mix(base & 0xFF, over & 0xFF, alpha, baseAlpha, outAlpha);
            int g = mix((base >> 8) & 0xFF, (over >> 8) & 0xFF, alpha, baseAlpha, outAlpha);
            int b = mix((base >> 16) & 0xFF, (over >> 16) & 0xFF, alpha, baseAlpha, outAlpha);
            return (outAlpha << 24) | (b << 16) | (g << 8) | r;
        }


        private static int mix(int base, int over, int alpha, int baseAlpha, int outAlpha) {
            int numerator = (over * alpha * 255) + (base * baseAlpha * (255 - alpha));
            return Math.min(255, numerator / (outAlpha * 255));
        }

        /**
         * Builds the vanilla 64 x 64 version of a skin: HD multiples are nearest
         * downsampled, legacy 64 x 32 skins keep their rows in the upper half.
         */
        private static NativeImage to64(NativeImage source) {
            int width = source.getWidth();
            int height = source.getHeight();
            NativeImage out = new NativeImage(64, 64, false);
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    if (height < 64) {
                        out.setPixelRGBA(x, y, y < height ? source.getPixelRGBA(x * width / 64, y) : 0);
                    } else {
                        out.setPixelRGBA(x, y, source.getPixelRGBA(x * width / 64, y * height / 64));
                    }
                }
            }
            return out;
        }

        /** Nearest-neighbour resample, keeps pixel art crisp and avoids bilinear blur. */
        private static NativeImage resample(NativeImage source, int targetWidth, int targetHeight) {
            NativeImage result = new NativeImage(targetWidth, targetHeight, false);
            int sourceWidth = source.getWidth();
            int sourceHeight = source.getHeight();
            for (int y = 0; y < targetHeight; y++) {
                int sourceY = Math.min(sourceHeight - 1, y * sourceHeight / targetHeight);
                for (int x = 0; x < targetWidth; x++) {
                    int sourceX = Math.min(sourceWidth - 1, x * sourceWidth / targetWidth);
                    result.setPixelRGBA(x, y, source.getPixelRGBA(sourceX, sourceY));
                }
            }
            return result;
        }

        private void releaseTextures() {
            for (DynamicTexture texture : liveTextures) {
                try {
                    texture.close();
                } catch (Exception ignored) {
                }
            }
            liveTextures.clear();
        }

        private static String stripExtension(String name) {
            int dot = name.lastIndexOf('.');
            return dot > 0 ? name.substring(0, dot) : name;
        }

        private static String safePath(String name) {
            return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
        }

        private static String shortHash(byte[] bytes) {
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-1");
                byte[] hash = digest.digest(bytes);
                StringBuilder sb = new StringBuilder(8);
                for (int i = 0; i < 4; i++) {
                    sb.append(String.format("%02x", hash[i]));
                }
                return sb.toString();
            } catch (Exception e) {
                return Integer.toHexString(bytes.length);
            }
        }
    }
}
