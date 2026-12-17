package pdk.chart;

import pdk.chart.axis.CategoryAxis;
import pdk.chart.axis.NumberAxis;
import pdk.chart.data.statistics.ViolinCategoryDataset;
import pdk.chart.labels.ViolinPointToolTipGenerator;
import pdk.chart.labels.ViolinToolTipGenerator;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.renderer.category.*;

import java.io.Serial;

/**
 * Displays a distribution for each series and category in a
 * {@link ViolinCategoryDataset}. Rows represent series and columns represent
 * categories. Missing cells are skipped. A constant sample appears as a line.
 * <p>
 * The dataset supplies the sampled kernel density estimate (KDE) and summary
 * statistics. The renderer controls the shape, interior marks and sample
 * markers. Changing these display settings does not recompute the KDE.
 * The fluent methods update this chart and return the same instance.
 * <p>
 * For example, to combine an internal box with all observations:
 * <pre>
 * {@code
 *  var data = new DefaultViolinCategoryDataset<String, String>();
 *  data.add(new double[]{2, 3, 3, 4, 5, 8}, "Control", "Day 1");
 *  var chart = new CategoryViolinChart(data, "Day", "Response", false)
 *          .withInner(ViolinInner.BOX)
 *          .withPoints(ViolinPoints.ALL);
 *  }
 * </pre>
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 15 Dec 2026, 5:13 PM
 */
public class CategoryViolinChart extends CategoryChart {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Creates the primary violin renderer with a {@link ViolinToolTipGenerator}.
     * Called by the superclass constructor before the axes are installed.
     */
    @Override
    protected void initRenderer() {
        renderer0_ = new ViolinRenderer();
        renderer0_.setDefaultToolTipGenerator(new ViolinToolTipGenerator<>());
    }

    /**
     * Creates a vertical violin chart and applies the current chart theme.
     * The category axis displays column keys. The numeric axis uses the
     * density grid bounds and does not force zero into its automatic range.
     *
     * @param dataset     the distributions to display, or null for an empty plot
     * @param domainLabel the category axis label, or null for no label
     * @param rangeLabel  the numeric axis label, or null for no label
     * @param legend      true to include a series legend
     */
    public CategoryViolinChart(ViolinCategoryDataset<?, ?> dataset,
            String domainLabel, String rangeLabel, boolean legend) {
        super(null, legend);

        NumberAxis range = new NumberAxis(rangeLabel);
        range.setAutoRangeIncludesZero(false);
        plot_.setDomainAxis(new CategoryAxis(domainLabel));
        plot_.setRangeAxis(range);
        plot_.setRenderer(renderer0_);
        plot_.setDataset(dataset);
        JChart.applyCurrentTheme(this);
    }

    /**
     * Returns the renderer used by the violin-specific configuration methods.
     *
     * @return the violin renderer created during chart initialization
     */
    @Override
    public ViolinRenderer getRenderer() {return (ViolinRenderer) renderer0_;}

    /**
     * Sets the plot orientation while preserving the fluent chart type.
     *
     * @param orientation the plot orientation
     * @return this chart
     * @throws NullPointerException if the orientation is null
     */
    @Override
    public CategoryViolinChart withOrientation(PlotOrientation orientation) {
        super.withOrientation(orientation);
        return this;
    }

    /**
     * Selects the interior marks. The default is {@link ViolinInner#BOX}.
     *
     * @param inner the interior style
     * @return this chart
     * @throws NullPointerException if {@code inner} is null
     * @see ViolinRenderer#setInner(ViolinInner)
     */
    public CategoryViolinChart withInner(ViolinInner inner) {
        getRenderer().setInner(inner);
        return this;
    }

    /**
     * Sets how density curves are scaled across visible items. The default
     * is {@link ViolinScale#WIDTH}. This setting leaves KDE bandwidths unchanged.
     *
     * @param scale the scaling mode
     * @return this chart
     * @throws NullPointerException if {@code scale} is null
     * @see ViolinRenderer#setScale(ViolinScale)
     */
    public CategoryViolinChart withScale(ViolinScale scale) {
        getRenderer().setScale(scale);
        return this;
    }

    /**
     * Selects full, half or split violins. The default is {@link ViolinSide#BOTH}.
     * Split mode requires at most two dataset rows, including hidden rows.
     * The renderer checks this constraint when rendering starts.
     *
     * @param side the side selection
     * @return this chart
     * @throws NullPointerException if {@code side} is null
     * @see ViolinRenderer#setSide(ViolinSide)
     */
    public CategoryViolinChart withSide(ViolinSide side) {
        getRenderer().setSide(side);
        return this;
    }

    /**
     * Sets the fraction of each series slot reserved for the violin and
     * its point strip. The default is 0.9.
     *
     * @param width the width fraction in {@code (0, 1]}
     * @return this chart
     * @throws IllegalArgumentException if {@code width} is nonfinite or outside its valid range
     * @see ViolinRenderer#setViolinWidth(double)
     */
    public CategoryViolinChart withViolinWidth(double width) {
        getRenderer().setViolinWidth(width);
        return this;
    }

    /**
     * Sets the fraction of category width reserved for gaps between series.
     * The default is 0.2. A single slot, including split mode, has no gaps.
     *
     * @param margin the gap fraction in {@code [0, 1)}
     * @return this chart
     * @throws IllegalArgumentException if {@code margin} is nonfinite or outside its valid range
     * @see ViolinRenderer#setItemMargin(double)
     */
    public CategoryViolinChart withItemMargin(double margin) {
        getRenderer().setItemMargin(margin);
        return this;
    }

    /**
     * Sets the opacity multiplier of the violin fill. Outlines, interior marks
     * and sample markers retain their own opacity. The default is 0.65.
     *
     * @param alpha the opacity multiplier in {@code [0, 1]}
     * @return this chart
     * @throws IllegalArgumentException if {@code alpha} is nonfinite or outside its valid range
     * @see ViolinRenderer#setFillAlpha(float)
     */
    public CategoryViolinChart withFillAlpha(float alpha) {
        getRenderer().setFillAlpha(alpha);
        return this;
    }

    /**
     * Controls the outline of the density curve. Outlines are enabled by
     * default. The line representing a constant sample remains visible.
     *
     * @param visible true to draw the outline
     * @return this chart
     * @see ViolinRenderer#setDrawOutline(boolean)
     */
    public CategoryViolinChart withDrawOutline(boolean visible) {
        getRenderer().setDrawOutline(visible);
        return this;
    }

    /**
     * Selects the sample markers independently of the interior style.
     * The default is {@link ViolinPoints#NONE}. With {@link ViolinPoints#ALL},
     * the renderer suppresses duplicate {@link ViolinInner#POINT} marks.
     * Calling this method replaces any earlier outlier selection.
     *
     * @param points the marker mode
     * @return this chart
     * @throws NullPointerException if {@code points} is null
     * @see ViolinRenderer#setPoints(ViolinPoints)
     */
    public CategoryViolinChart withPoints(ViolinPoints points) {
        getRenderer().setPoints(points);
        return this;
    }

    /**
     * Configures tooltips for individual sample markers.
     * The normal category tooltip remains available on the violin body.
     *
     * @param generator the point tooltip generator, or null to disable it
     * @return this chart
     * @see ViolinRenderer#setPointToolTipGenerator(ViolinPointToolTipGenerator)
     */
    public CategoryViolinChart withPointToolTipGenerator(ViolinPointToolTipGenerator generator) {
        getRenderer().setPointToolTipGenerator(generator);
        return this;
    }

    /**
     * Positions the point strip in units of the nominal violin half-width.
     * Negative values move it left or above, positive values right or below.
     * Split violins mirror the magnitude on opposite sides. The default is
     * -1.5 for ALL and zero otherwise. Explicit values persist across modes.
     *
     * @param position the offset in {@code [-2, 2]}
     * @return this chart
     * @throws IllegalArgumentException if {@code position} is nonfinite or outside its valid range
     * @see ViolinRenderer#setPointPosition(double)
     */
    public CategoryViolinChart withPointPosition(double position) {
        getRenderer().setPointPosition(position);
        return this;
    }

    /**
     * Sets the maximum displacement along the category axis as a fraction
     * of the nominal half-width. Zero disables jitter. Values on the numeric
     * axis are preserved. The default is 0.3 for ALL and zero otherwise.
     *
     * @param amount the jitter amount in {@code [0, 1]}
     * @return this chart
     * @throws IllegalArgumentException if {@code amount} is nonfinite or outside its valid range
     * @see ViolinRenderer#setJitter(double)
     */
    public CategoryViolinChart withJitter(double amount) {
        getRenderer().setJitter(amount);
        return this;
    }

    /**
     * Sets the preferred diameter of sample and outlier markers. The default
     * is 6 Java2D units. The renderer may shrink markers to fit narrow slots.
     *
     * @param size the positive finite marker diameter in Java2D units
     * @return this chart
     * @throws IllegalArgumentException if {@code size} is nonfinite or outside its valid range
     * @see ViolinRenderer#setPointSize(double)
     */
    public CategoryViolinChart withPointSize(double size) {
        getRenderer().setPointSize(size);
        return this;
    }

    /**
     * Selects {@link ViolinPoints#OUTLIERS} when enabled and
     * {@link ViolinPoints#NONE} when disabled. This shortcut replaces the
     * current selection, including {@link ViolinPoints#ALL}.
     *
     * @param visible true to display only outliers in the separate marker layer
     * @return this chart
     * @see ViolinRenderer#setOutliersVisible(boolean)
     */
    public CategoryViolinChart withOutliersVisible(boolean visible) {
        getRenderer().setOutliersVisible(visible);
        return this;
    }

    /**
     * Sets the shared marker diameter. Equivalent to {@link #withPointSize(double)}.
     * This method does not enable outlier markers.
     *
     * @param size the positive finite marker diameter in Java2D units
     * @return this chart
     * @throws IllegalArgumentException if {@code size} is nonfinite or outside its valid range
     * @see ViolinRenderer#setOutlierSize(double)
     */
    public CategoryViolinChart withOutlierSize(double size) {
        getRenderer().setOutlierSize(size);
        return this;
    }
}