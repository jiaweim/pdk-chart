package pdk.chart.renderer.category;

/**
 * Selects the observation markers drawn in addition to the violin interior.
 * The selection affects only rendering, leaving the sample and KDE unchanged.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @see ViolinRenderer#setPoints(ViolinPoints)
 * @see ViolinInner
 * @since 28 Dec 2026, 9:52 AM
 */
public enum ViolinPoints {

    /**
     * Do not show scatter points.
     */
    NONE,

    /**
     * Draws the outliers supplied by the item's box-and-whisker
     * statistics.
     */
    OUTLIERS,

    /**
     * Draws all outliers and adds a contrasting ring to observations
     * below {@code Q1 - 3 * IQR} or above {@code Q3 + 3 * IQR}.
     */
    SUSPECTED_OUTLIERS,

    /**
     * Draws every finite observation once, including repeated values
     * and outliers.
     */
    ALL
}