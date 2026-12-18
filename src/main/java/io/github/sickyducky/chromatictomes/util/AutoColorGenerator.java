package io.github.sickyducky.chromatictomes.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Picks a color for an enchantment that has none (typically one added by
 * another mod), as far as possible from the colors already in use.
 *
 * <p>Candidates are bright Oklch colors (similar to the default palette),
 * ordered by a permutation seeded from the enchantment id. The first candidate
 * whose Oklab distance to every used color reaches {@link #MIN_DISTANCE} wins;
 * if none does, the candidate with the largest minimum distance is used.
 * The same id and the same set of used colors always give the same result.</p>
 *
 * <p>Pure Java: no Minecraft classes, so it can be unit tested on its own.</p>
 */
public final class AutoColorGenerator {
    /** Minimum Oklab distance for a candidate to count as clearly distinct. */
    public static final double MIN_DISTANCE = 0.08;

    private static final double[] LIGHTNESS = {0.78, 0.72, 0.85};
    private static final double[] CHROMA = {0.15, 0.12, 0.17};
    private static final int HUE_STEP_DEGREES = 5;

    private AutoColorGenerator() {
    }

    /**
     * Returns an RGB color (0xRRGGBB) for {@code id}, distinct from {@code usedColors}.
     */
    public static int generate(String id, Collection<Integer> usedColors) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(usedColors, "usedColors");

        List<double[]> used = new ArrayList<>(usedColors.size());
        for (int rgb : usedColors) {
            used.add(rgbToOklab(rgb));
        }

        List<Integer> candidates = candidates(id);
        int best = candidates.get(0);
        double bestDistance = -1.0;
        for (int candidate : candidates) {
            double distance = minDistance(rgbToOklab(candidate), used);
            if (distance >= MIN_DISTANCE) {
                return candidate;
            }
            if (distance > bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    /** Candidate colors for an id, in the order they are tried (in sRGB gamut only). */
    static List<Integer> candidates(String id) {
        List<Integer> candidates = new ArrayList<>();
        for (double lightness : LIGHTNESS) {
            for (double chroma : CHROMA) {
                List<Integer> ring = new ArrayList<>();
                for (int hue = 0; hue < 360; hue += HUE_STEP_DEGREES) {
                    int rgb = oklchToRgb(lightness, chroma, hue);
                    if (rgb >= 0) {
                        ring.add(rgb);
                    }
                }
                Collections.shuffle(ring, new Random(id.hashCode() * 31L + candidates.size()));
                candidates.addAll(ring);
            }
        }
        if (candidates.isEmpty()) {
            candidates.add(0x9E9E9E);
        }
        return candidates;
    }

    private static double minDistance(double[] lab, List<double[]> used) {
        double min = Double.MAX_VALUE;
        for (double[] other : used) {
            double dl = lab[0] - other[0];
            double da = lab[1] - other[1];
            double db = lab[2] - other[2];
            min = Math.min(min, Math.sqrt(dl * dl + da * da + db * db));
        }
        return min;
    }

    /** Converts Oklch to 0xRRGGBB, or returns -1 when the color is outside sRGB. */
    static int oklchToRgb(double lightness, double chroma, double hueDegrees) {
        double h = Math.toRadians(hueDegrees);
        double a = chroma * Math.cos(h);
        double b = chroma * Math.sin(h);

        double l_ = lightness + 0.3963377774 * a + 0.2158037573 * b;
        double m_ = lightness - 0.1055613458 * a - 0.0638541728 * b;
        double s_ = lightness - 0.0894841775 * a - 1.2914855480 * b;
        double l = l_ * l_ * l_;
        double m = m_ * m_ * m_;
        double s = s_ * s_ * s_;

        double r = 4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s;
        double g = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s;
        double bl = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s;
        if (!inGamut(r) || !inGamut(g) || !inGamut(bl)) {
            return -1;
        }
        return (toChannel(r) << 16) | (toChannel(g) << 8) | toChannel(bl);
    }

    /** Converts 0xRRGGBB to Oklab {L, a, b}. */
    static double[] rgbToOklab(int rgb) {
        double r = toLinear(((rgb >> 16) & 0xFF) / 255.0);
        double g = toLinear(((rgb >> 8) & 0xFF) / 255.0);
        double b = toLinear((rgb & 0xFF) / 255.0);

        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);

        return new double[] {
            0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
            1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
            0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        };
    }

    private static boolean inGamut(double linear) {
        return linear >= -1.0e-4 && linear <= 1.0 + 1.0e-4;
    }

    private static double toLinear(double channel) {
        return channel <= 0.04045 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4);
    }

    private static int toChannel(double linear) {
        double clamped = Math.max(0.0, Math.min(1.0, linear));
        double srgb = clamped <= 0.0031308 ? clamped * 12.92 : 1.055 * Math.pow(clamped, 1.0 / 2.4) - 0.055;
        return (int) Math.round(srgb * 255.0);
    }
}
