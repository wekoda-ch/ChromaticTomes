package io.github.sickyducky.chromatictomes.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

/**
 * Mixes enchantment colors by color family, so that several similar colors
 * do not outweigh a different one.
 *
 * <p>A book does not remember how it was combined: green 1 + green 2 + green 3
 * combined with a red book is just four enchantments. Mixing them one by one
 * would give 75% green. Instead, similar colors are first grouped into
 * families (hues closer than {@link #FAMILY_HUE_DEGREES} in Oklch, chained;
 * near-gray colors form their own family), each family is mixed into one
 * color, then the families are mixed with equal weight: about 50% green and
 * 50% red. The same color appearing twice counts once.</p>
 *
 * <p>Mixing itself is done by {@link OklabColorMixer#mixColors(int...)}.</p>
 */
public final class ColorFamilyMixer {
    /** Two colors whose Oklch hues differ by less than this belong to the same family. */
    public static final double FAMILY_HUE_DEGREES = 35.0;
    /** Colors with an Oklch chroma below this are treated as neutral (gray-like). */
    public static final double NEUTRAL_CHROMA = 0.04;

    private ColorFamilyMixer() {
    }

    public static int mix(Collection<Integer> rgbColors) {
        if (rgbColors == null || rgbColors.isEmpty()) {
            throw new IllegalArgumentException("At least one RGB color is required");
        }
        List<List<Integer>> families = families(rgbColors);
        int[] familyColors = new int[families.size()];
        for (int i = 0; i < families.size(); i++) {
            familyColors[i] = OklabColorMixer.mixColors(toArray(families.get(i)));
        }
        return OklabColorMixer.mixColors(familyColors);
    }

    /** Groups the distinct colors into families, in a deterministic order. */
    static List<List<Integer>> families(Collection<Integer> rgbColors) {
        List<Integer> neutral = new ArrayList<>();
        List<double[]> chromatic = new ArrayList<>(); // {hue, rgb}
        for (int rgb : new TreeSet<>(rgbColors)) {
            double[] lab = AutoColorGenerator.rgbToOklab(rgb);
            double chroma = Math.hypot(lab[1], lab[2]);
            if (chroma < NEUTRAL_CHROMA) {
                neutral.add(rgb);
            } else {
                double hue = Math.toDegrees(Math.atan2(lab[2], lab[1]));
                chromatic.add(new double[] {hue < 0 ? hue + 360.0 : hue, rgb});
            }
        }
        chromatic.sort((x, y) -> x[0] != y[0] ? Double.compare(x[0], y[0]) : Double.compare(x[1], y[1]));

        // Single linkage around the hue circle: a gap of at least the threshold starts a new family.
        List<List<Integer>> families = new ArrayList<>();
        List<Integer> current = null;
        double previousHue = 0.0;
        for (double[] color : chromatic) {
            if (current == null || color[0] - previousHue >= FAMILY_HUE_DEGREES) {
                current = new ArrayList<>();
                families.add(current);
            }
            current.add((int) color[1]);
            previousHue = color[0];
        }
        // The circle wraps: join the last family to the first if they are close across 0/360.
        if (families.size() > 1) {
            double firstHue = chromatic.get(0)[0];
            double lastHue = chromatic.get(chromatic.size() - 1)[0];
            if (firstHue + 360.0 - lastHue < FAMILY_HUE_DEGREES) {
                families.get(0).addAll(families.remove(families.size() - 1));
            }
        }
        if (!neutral.isEmpty()) {
            families.add(neutral);
        }
        return families;
    }

    private static int[] toArray(List<Integer> colors) {
        int[] array = new int[colors.size()];
        for (int i = 0; i < array.length; i++) {
            array[i] = colors.get(i);
        }
        return array;
    }
}
