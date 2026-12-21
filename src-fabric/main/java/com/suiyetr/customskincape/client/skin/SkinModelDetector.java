package com.suiyetr.customskincape.client.skin;

import com.mojang.blaze3d.platform.NativeImage;

/**
 * Local PNG files carry no "model" metadata, so the arm thickness is measured from
 * the texture itself: a classic arm is 4 px wide, a slim arm is 3 px wide.
 *
 * The right arm's front face lives at x 40..43 in a classic 64 x 64 skin and at x
 * 44..46 in a slim one. Counting opaque pixels in those two blocks tells the two
 * apart far more reliably than probing a single pixel, and it survives textures
 * whose sleeves are partly transparent. HD skins are measured on the same 64 x 64
 * grid by stepping through the scale factor.
 */
public final class SkinModelDetector {

    /** Rows inside the arm's front face, in 64 x 64 space. */
    private static final int ROW_FROM = 20;
    private static final int ROW_TO = 28;
    private static final int COL_FROM = 40;
    private static final int COL_MID = 44;
    private static final int COL_TO = 48;

    private SkinModelDetector() {
    }

    public static boolean isSlim(NativeImage image) {
        int width = image.getWidth();
        int height = image.getHeight();
        if (width < 64 || width % 64 != 0 || height < 32) {
            return false;
        }
        int scale = width / 64;
        int classic = opaqueColumns(image, COL_FROM, COL_MID, scale);
        int slim = opaqueColumns(image, COL_MID, COL_TO, scale);
        // A slim skin leaves the classic columns empty and paints 3 columns on the
        // right; a classic skin does the opposite. Ties fall back to classic.
        return slim > classic;
    }

    private static int opaqueColumns(NativeImage image, int from, int to, int scale) {
        int opaque = 0;
        for (int x = from; x < to; x++) {
            if (columnHasOpaquePixel(image, x, scale)) {
                opaque++;
            }
        }
        return opaque;
    }

    private static boolean columnHasOpaquePixel(NativeImage image, int x, int scale) {
        int sampleX = Math.min(image.getWidth() - 1, x * scale + scale / 2);
        for (int y = ROW_FROM; y < ROW_TO; y++) {
            int sampleY = Math.min(image.getHeight() - 1, y * scale + scale / 2);
            if ((image.getLuminanceOrAlpha(sampleX, sampleY) & 0xFF) != 0) {
                return true;
            }
        }
        return false;
    }
}
