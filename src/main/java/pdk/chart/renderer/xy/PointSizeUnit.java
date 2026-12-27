package pdk.chart.renderer.xy;

/**
 * Specifies how a mapped point extent is converted to Java2D coordinates.
 * Fixed point sizes always use Java2D units. Axis modes use the absolute
 * distance between zero and the mapped extent and require axes defined at
 * zero. Use SCREEN for logarithmic axes.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @see PointSizeMode
 * @since 27 Dec 2026, 6:11 PM
 */
public enum PointSizeUnit {

    /**
     * Normalize across all series and apply the configured screen limits.
     */
    SCREEN,
    /**
     * Use the domain axis scale for both dimensions.
     */
    DOMAIN_AXIS,
    /**
     * Use the range axis scale for both dimensions.
     */
    RANGE_AXIS,
    /**
     * Scale each dimension independently. A circle may become an ellipse.
     */
    BOTH_AXES
}
