// Backend source file for ImageContentValidator.
package org.example.bookmanage.util;

public final class ImageContentValidator {

    private ImageContentValidator() {
    }

    

    public static boolean isAllowedRasterImage(byte[] header, int len) {
        if (header == null || len <= 0) {
            return false;
        }
        int n = Math.min(len, header.length);
        return isJpeg(header, n)
                || isPng(header, n)
                || isGif(header, n)
                || isWebP(header, n);
    }

    private static boolean isJpeg(byte[] b, int len) {
        return len >= 3
                && (b[0] & 0xFF) == 0xFF
                && (b[1] & 0xFF) == 0xD8
                && (b[2] & 0xFF) == 0xFF;
    }

    private static boolean isPng(byte[] b, int len) {
        return len >= 8
                && (b[0] & 0xFF) == 0x89
                && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
    }

    private static boolean isGif(byte[] b, int len) {
        return len >= 6
                && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[4] == '9')
                && b[5] == 'a';
    }

    
    private static boolean isWebP(byte[] b, int len) {
        return len >= 12
                && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
    }
}
