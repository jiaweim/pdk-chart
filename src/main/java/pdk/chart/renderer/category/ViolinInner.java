package pdk.chart.renderer.category;

/**
 * Selects the statistical or sample-based marks drawn inside each violin.
 * <p>
 * A violin shows the sampled density curve of a category. This enum controls
 * what, if anything, is rendered within the curve as a compact summary of the
 * underlying distribution. The interior marks are independent of the density
 * fill and outline, and of the per-point markers added by
 * {@link ViolinRenderer#setPoints(ViolinPoints)}; the two can be combined
 * freely. For example, {@code BOX} together with a separate point strip is
 * achieved by
 * <pre>{@code
 * renderer.setInner(ViolinInner.BOX);
 * renderer.setPoints(ViolinPoints.ALL);
 * }</pre>
 * <p>
 * The chosen mode is applied through {@link ViolinRenderer#setInner(ViolinInner)}
 * and read back with {@link ViolinRenderer#getInner()}. The renderer default is
 * {@link #BOX}.
 *
 * @author Jiawei Mao
 * @since 15 Dec 2026
 */
public enum ViolinInner {

    /**
     * Draws no interior marks. Only the density curve, its fill and outline
     * are shown.
     */
    NONE,

    /**
     * Draws a compact box-and-whisker summary: a whisker line spanning the
     * regular (non-outlier) range, a thicker interquartile (Q1&#8211;Q3)
     * segment, and a small white circle marking the median.
     */
    BOX,

    /**
     * Draws three horizontal lines inside the violin at the first quartile,
     * median and third quartile. The median line is solid and thicker, while
     * the two quartile lines are thinner and dashed. The lines span the full
     * curve width at their respective value levels.
     */
    QUARTILE,

    /**
     * Draws one dot per sample inside the violin, scattered along the
     * horizontal axis within the curve width. When outliers are visible
     * ({@link ViolinRenderer#setOutliersVisible(boolean)}), the outlier
     * samples are excluded from this strip and rendered separately.
     */
    POINT,

    /**
     * Draws one short horizontal tick per sample inside the violin, spanning
     * the full curve width at the sample's value level, producing a
     * barcode-like strip of all observations.
     */
    STICK
}
