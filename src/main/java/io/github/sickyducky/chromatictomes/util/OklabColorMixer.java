package io.github.sickyducky.chromatictomes.util;

/**
 * Utility methods for mixing RGB colors in Oklab color space.
 */
public final class OklabColorMixer {
    private OklabColorMixer() {
        throw new AssertionError("OklabColorMixer is a static utility class");
    }

    public static int mixColors(int... rgbColors) {
        if (rgbColors == null || rgbColors.length == 0) {
            throw new IllegalArgumentException("At least one RGB color is required");
        }
        if (rgbColors.length == 1) {
            int rgb = rgbColors[0];
            validateRgb(rgb);
            return rgb;
        }

        double sumL = 0.0;
        double sumA = 0.0;
        double sumB = 0.0;
        double sumChroma = 0.0;

        for (int rgb : rgbColors) {
            validateRgb(rgb);
            double r = ((rgb >> 16) & 0xFF) / 255.0;
            double g = ((rgb >> 8) & 0xFF) / 255.0;
            double b = (rgb & 0xFF) / 255.0;

            double linearR = toLinear(r);
            double linearG = toLinear(g);
            double linearB = toLinear(b);

            double l = 0.4122214708 * linearR + 0.5363325363 * linearG + 0.0514459929 * linearB;
            double m = 0.2119034982 * linearR + 0.6806995451 * linearG + 0.1073969566 * linearB;
            double s = 0.0883024619 * linearR + 0.2817188376 * linearG + 0.6299787005 * linearB;

            double l_ = Math.cbrt(l);
            double m_ = Math.cbrt(m);
            double s_ = Math.cbrt(s);

            double okL = 0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_;
            double okA = 1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_;
            double okB = 0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_;
            sumL += okL;
            sumA += okA;
            sumB += okB;
            sumChroma += Math.hypot(okA, okB);
        }

        double count = rgbColors.length;
        double mixedL = sumL / count;
        double mixedA = sumA / count;
        double mixedB = sumB / count;

        // Keep the vividness: averaging a/b pulls distant hues toward gray, so
        // restore the average chroma of the inputs while keeping the averaged
        // hue and lightness. Perfectly opposite colors (no hue left) stay as is.
        double mixedChroma = Math.hypot(mixedA, mixedB);
        if (mixedChroma > 1.0e-4) {
            double scale = (sumChroma / count) / mixedChroma;
            mixedA *= scale;
            mixedB *= scale;
        }

        double l_ = mixedL + 0.3963377774 * mixedA + 0.2158037573 * mixedB;
        double m_ = mixedL - 0.1055613458 * mixedA - 0.0638541728 * mixedB;
        double s_ = mixedL - 0.0894841775 * mixedA - 1.2914855480 * mixedB;

        double linearL = l_ * l_ * l_;
        double linearM = m_ * m_ * m_;
        double linearS = s_ * s_ * s_;

        double linearR = 4.0767416621 * linearL - 3.3077115913 * linearM + 0.2309699292 * linearS;
        double linearG = -1.2684380046 * linearL + 2.6097574011 * linearM - 0.3413193965 * linearS;
        double linearB = -0.0041960863 * linearL - 0.7034186147 * linearM + 1.7076147010 * linearS;

        int red = toRgbChannel(linearR);
        int green = toRgbChannel(linearG);
        int blue = toRgbChannel(linearB);

        return (red << 16) | (green << 8) | blue;
    }

    private static void validateRgb(int rgb) {
        if (rgb < 0x000000 || rgb > 0xFFFFFF) {
            throw new IllegalArgumentException("RGB color must be between 0x000000 and 0xFFFFFF");
        }
    }

    private static double toLinear(double channel) {
        if (channel <= 0.04045) {
            return channel / 12.92;
        }
        return Math.pow((channel + 0.055) / 1.055, 2.4);
    }

    private static int toRgbChannel(double linear) {
        double srgb = toSrgb(linear);
        double clamped = clamp(srgb, 0.0, 1.0);
        return (int) Math.round(clamped * 255.0);
    }

    private static double toSrgb(double linear) {
        if (linear <= 0.0031308) {
            return linear * 12.92;
        }
        return 1.055 * Math.pow(linear, 1.0 / 2.4) - 0.055;
    }

    private static double clamp(double value, double min, double max) {
        return value < min ? min : value > max ? max : value;
    }
}
