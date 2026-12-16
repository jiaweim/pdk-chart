package pdk.chart.renderer.category;

/**
 * Selects the observation markers drawn in addition to the violin interior.
 * The selection affects only rendering, leaving the sample and KDE unchanged.
 *
 * @see ViolinRenderer#setPoints(ViolinPoints)
 * @see ViolinInner
 */
public enum ViolinPoints {

    /**
     * Omits the separate marker layer.
     * Legacy interior points remain available.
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