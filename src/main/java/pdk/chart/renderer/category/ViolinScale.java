package pdk.chart.renderer.category;

/**
 * Specifies how the widths of violins are scaled relative to one
 * another in a violin plot.
 * <p>
 * The width of a violin at a given value is proportional to the
 * estimated probability density at that value. The scaling method
 * determines how the density is normalized across distributions.
 * <p>
 * Scaling is applied at rendering time and does not modify the
 * underlying kernel density estimates or the sample statistics.
 * Where a common normalization factor is required, it is calculated
 * from all visible items across all series and categories in the
 * dataset.
 *
 * @see ViolinRenderer
 * @see ViolinRenderer#setScale(ViolinScale)
 * @see ViolinRenderer#setViolinWidth(double)
 */
public enum ViolinScale {
    /**
     * Scales each violin independently to have the same maximum width,
     * regardless of its sample size or maximum probability density.
     * <p>
     * The density at each evaluation point is divided by the maximum
     * density of the corresponding distribution.
     * <p>
     * This mode is useful for comparing the shapes of distributions,
     * particularly when their spreads or sample sizes differ
     * substantially.
     * <p>
     * This is the default scaling method.
     */
    WIDTH,

    /**
     * Scales the violins to have equal areas, regardless of their
     * sample sizes.
     * <p>
     * Each density curve is first normalized by its numerical integral
     * over the evaluation interval. A common scaling factor is then
     * applied so that the largest normalized density among all visible
     * distributions occupies the maximum available width.
     * <p>
     * Consequently, distributions with a greater spread generally
     * appear narrower, while more concentrated distributions appear
     * wider.
     * <p>
     * This mode is useful for comparing the relative concentration
     * and spread of distributions.
     * <p>
     * Equal rendered areas assume a linear value axis, equal available
     * widths, and no clipping. Constant samples are excluded from the
     * area normalization.
     */
    AREA,

    /**
     * Scales the maximum width of each violin in proportion to the
     * number of observations in the corresponding sample.
     * <p>
     * Each density curve is first normalized by its own maximum
     * density. Its width is then multiplied by the ratio of its
     * sample size to the largest sample size among all visible
     * distributions.
     * <p>
     * The violin with the largest sample size occupies the maximum
     * available width. A violin with half as many observations has
     * half that maximum width.
     * <p>
     * This mode is useful for comparing distribution shapes while
     * simultaneously conveying differences in sample size.
     */
    COUNT
}
