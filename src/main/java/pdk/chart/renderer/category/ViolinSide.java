package pdk.chart.renderer.category;

/**
 * Specifies which side of the center line is used to draw a violin
 * in a category plot.
 * <p>
 * For vertical plots, the two sides correspond to the left and right
 * of the center line. For horizontal plots, they correspond to the
 * upper and lower sides, respectively.
 * <p>
 * By default, each series occupies a separate position within a
 * category. In {@link #SPLIT} mode, two series share the same center
 * line, allowing their distributions to be compared directly.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @see ViolinRenderer
 * @see ViolinRenderer#setSide(ViolinSide)
 * @since 16 Dec 2026, 9:39 AM
 */
public enum ViolinSide {
    /**
     * Draws a full violin by mirroring the density curve on both
     * sides of the center line.
     */
    BOTH,

    /**
     * Draws only the left half of the violin in a vertical plot,
     * or the upper half in a horizontal plot.
     */
    LEFT,

    /**
     * Draws only the right half of the violin in a vertical plot,
     * or the lower half in a horizontal plot.
     */
    RIGHT,

    /**
     * Draws the distributions of two series on opposite sides of
     * a shared center line within each category.
     * <p>
     * The first series (row index 0) is drawn on the left or upper
     * side, and the second series (row index 1) is drawn on the
     * right or lower side, depending on the plot orientation.
     * <p>
     * This mode supports at most two series, including hidden series.
     * Hiding a series does not change the side assigned to the
     * remaining series.
     */
    SPLIT
}
