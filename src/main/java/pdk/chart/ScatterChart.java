package pdk.chart;

import pdk.chart.api.PublicCloneable;
import pdk.chart.api.RectangleEdge;
import pdk.chart.axis.AxisLocation;
import pdk.chart.axis.DateAxis;
import pdk.chart.axis.NumberAxis;
import pdk.chart.axis.ValueAxis;
import pdk.chart.color.JColorSequential;
import pdk.chart.data.time.TimeSeriesCollection;
import pdk.chart.data.xy.DefaultScatterDataset;
import pdk.chart.data.xy.ScatterDataset;
import pdk.chart.data.xy.XYDataset;
import pdk.chart.data.xy.XYZDataset;
import pdk.chart.event.RendererChangeEvent;
import pdk.chart.labels.StandardXYToolTipGenerator;
import pdk.chart.labels.StandardXYZToolTipGenerator;
import pdk.chart.labels.XYToolTipGenerator;
import pdk.chart.legend.LegendTitle;
import pdk.chart.legend.PaintScaleLegend;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.renderer.GradientPaintScale;
import pdk.chart.renderer.PaintScale;
import pdk.chart.renderer.xy.PointSizeMode;
import pdk.chart.renderer.xy.PointSizeUnit;
import pdk.chart.renderer.xy.XYLineAndShapeRenderer;
import pdk.chart.urls.StandardXYURLGenerator;
import pdk.chart.urls.StandardXYZURLGenerator;
import pdk.chart.urls.XYURLGenerator;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.io.Serializable;
import java.util.Objects;

import static java.util.Objects.requireNonNull;

/**
 * A specialized chart for scatter plots, built on top of {@link Chart}.
 * Provides convenient methods to configure common scatter chart properties
 * such as point shape, color, transparency, and axis ranges.
 * <p>Use an overload with a Z label to color points continuously. The
 * existing XY constructors retain series coloring even for XYZ datasets.
 * Nonfinite Z values use the ordinary series fill. Changing the palette
 * leaves the underlying values and tooltip data untouched.</p>
 *
 * <p>Array constructors preserve source order. Column methods replace
 * the chart's {@link DefaultScatterDataset} with a new snapshot, so all
 * added columns must follow the original order. Grouping never sorts X.
 * Use a {@link ScatterDataset} to supply separate numeric colors and sizes.
 * Mapped sizes use area encoding and a maximum extent of 20 by default.</p>
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 30 Jul 2026, 9:41 AM
 */
public class ScatterChart extends XYChart {

    /**
     * Creates a vertical bubble chart with a legend and tooltips.
     * Screen units default to area mapping and axis units to diameter mapping.
     *
     * @param dataset    source observations
     * @param xAxisLabel domain axis label, possibly null
     * @param yAxisLabel range axis label, possibly null
     * @param title      optional title
     * @param unit       screen or axis sizing
     * @return a new chart
     */
    public static ScatterChart bubble(XYZDataset<?> dataset, String xAxisLabel,
            String yAxisLabel, String title, PointSizeUnit unit) {
        return bubble(dataset, xAxisLabel, yAxisLabel, title, unit,
                PlotOrientation.VERTICAL, true, true, false);
    }

    /**
     * Creates a bubble chart using the size column when present, otherwise Z.
     * A separate color column enables continuous coloring.
     *
     * @param dataset     source observations
     * @param xAxisLabel  domain axis label, possibly null
     * @param yAxisLabel  range axis label, possibly null
     * @param title       optional title
     * @param unit        screen or axis sizing
     * @param orientation plot orientation
     * @param legend      whether to show a legend
     * @param tooltips    whether to generate tooltips
     * @param urls        whether to generate item URLs
     * @return a new chart
     */
    public static ScatterChart bubble(XYZDataset<?> dataset, String xAxisLabel,
            String yAxisLabel, String title, PointSizeUnit unit, PlotOrientation orientation,
            boolean legend, boolean tooltips, boolean urls) {
        ScatterChart chart = new ScatterChart(dataset, xAxisLabel, yAxisLabel, title,
                orientation, legend, tooltips, urls, false, XYLineAndShapeRenderer.forBubbles(unit));
        if (tooltips && !(dataset instanceof ScatterDataset<?>)) {
            chart.setDefaultToolTipGenerator(new StandardXYZToolTipGenerator());
        }
        if (urls) {
            chart.getRenderer().setURLGenerator(new StandardXYZURLGenerator());
        }
        if (dataset instanceof ScatterDataset<?> scatter && scatter.hasColorValues()) {
            chart.autoColorRange();
            chart.withColorBarLabel("color");
        }
        JChart.applyCurrentTheme(chart);
        return chart;
    }

    /**
     * Sets the unit for mapped sizes. The size mode is preserved.
     *
     * @param unit the new unit
     * @return this chart
     */
    public ScatterChart withSizeUnit(PointSizeUnit unit) {
        renderer1_.setSizeUnit(unit);
        return this;
    }

    /**
     * Controls Z sizing when no explicit size column is available.
     *
     * @param enabled whether to use Z
     * @return this chart
     */
    public ScatterChart withZAsSize(boolean enabled) {
        renderer1_.setUseZForSize(enabled);
        return this;
    }

    /**
     * Reference to the renderer for direct manipulation.
     */
    private XYLineAndShapeRenderer renderer1_;

    @Override
    protected void initRenderer() {
        super.initRenderer();
        renderer1_ = new XYLineAndShapeRenderer(false, true);
        renderer0_ = renderer1_;
    }

    /**
     * Returns the internal {@link XYLineAndShapeRenderer} for advanced customization.
     *
     * @return the renderer
     */
    @Override
    public XYLineAndShapeRenderer getRenderer() {
        return renderer1_;
    }

    /**
     * Constructs a new scatter chart with the specified dataset, axis labels, title,
     * orientation, and optional legend, tooltips, and URLs.
     * <p>
     * The X-axis is automatically adapted to the dataset type: if a
     * {@link TimeSeriesCollection} is supplied, a
     * {@link DateAxis} is used; otherwise a
     * {@link NumberAxis} is created with
     * <code>setAutoRangeIncludesZero(false)</code>.
     * The Y-axis is always a {@link NumberAxis} with
     * auto-range-includes-zero disabled.
     * <p>
     * The default renderer draws data point shapes but does not draw connecting
     * lines. Tooltip and URL generators are installed according to the
     * {@code tooltips} and {@code urls} flags.
     *
     * @param dataset     the dataset containing the data points (must not be {@code null})
     * @param xAxisName   the label for the X (domain) axis
     * @param yAxisName   the label for the Y (range) axis
     * @param title       the chart title ({@code null} permitted)
     * @param orientation the plot orientation (horizontal or vertical)
     * @param legend      if {@code true}, a legend will be included
     * @param tooltips    if {@code true}, standard tooltips will be generated for data points
     * @param urls        if {@code true}, URLs will be generated for data points
     */
    public ScatterChart(XYDataset dataset, String xAxisName, String yAxisName,
            String title, PlotOrientation orientation,
            boolean legend, boolean tooltips, boolean urls) {
        this(dataset, xAxisName, yAxisName, title, orientation, legend, tooltips, urls, true);
    }

    private ScatterChart(XYDataset dataset, String xAxisName, String yAxisName,
            String title, PlotOrientation orientation, boolean legend, boolean tooltips,
            boolean urls, boolean applyTheme) {
        this(dataset, xAxisName, yAxisName, title, orientation, legend, tooltips,
                urls, applyTheme, null);
    }

    /**
     * Builds the chart with an optional specialized renderer.
     *
     * @param dataset     the observations
     * @param xAxisName   horizontal axis label
     * @param yAxisName   vertical axis label
     * @param title       optional title
     * @param orientation plot orientation
     * @param legend      whether to add a series legend
     * @param tooltips    whether to enable tooltips
     * @param urls        whether to enable URLs
     * @param applyTheme  whether to apply the current theme immediately
     * @param renderer    optional renderer supplied by a subclass
     */
    protected ScatterChart(XYDataset dataset, String xAxisName, String yAxisName,
            String title, PlotOrientation orientation, boolean legend, boolean tooltips,
            boolean urls, boolean applyTheme, XYLineAndShapeRenderer renderer) {
        super(title, legend);
        if (renderer != null) {
            renderer1_ = renderer;
            renderer0_ = renderer;
        }

        ValueAxis xAxis;
        if (dataset instanceof TimeSeriesCollection<?>) {
            xAxis = new DateAxis(xAxisName);
        } else {
            xAxis = new NumberAxis(xAxisName);
            ((NumberAxis) xAxis).setAutoRangeIncludesZero(false);
        }
        NumberAxis yAxis = new NumberAxis(yAxisName);
        yAxis.setAutoRangeIncludesZero(false);

        XYURLGenerator urlGenerator = null;
        if (urls) {
            urlGenerator = new StandardXYURLGenerator();
        }

        XYToolTipGenerator toolTipGenerator = null;
        if (tooltips) {
            if (xAxis instanceof DateAxis) {
                toolTipGenerator = StandardXYToolTipGenerator.getTimeSeriesInstance();
            } else {
                toolTipGenerator = new StandardXYToolTipGenerator();
            }
        }

        renderer1_.setDefaultToolTipGenerator(toolTipGenerator);
        renderer1_.setURLGenerator(urlGenerator);

        plot_.setDataset(dataset);
        plot_.setDomainAxis(xAxis);
        plot_.setRangeAxis(yAxis);
        plot_.setOrientation(orientation);
        plot_.setRenderer(renderer1_);

        if (dataset instanceof ScatterDataset<?> scatter) {
            if (scatter.hasSizeValues() && renderer == null) setCircleShape(6);
            if (scatter.hasColorValues() && applyTheme) {
                double[] bounds = colorBounds(scatter);
                setPaintScale(gradient(bounds[0], bounds[1], null));
                withColorBarLabel("color");
                setDrawOutlines(false);
            }
            if (tooltips && (scatter.hasSizeValues() || scatter.hasColorValues()
                    || scatter.getSeriesCount() > 1)) mappedTips();
        }
        if (applyTheme) JChart.applyCurrentTheme(this);
    }

    /**
     * Convenience constructor that creates a minimal scatter chart from two arrays
     * of equal length, representing the x and y coordinates of data points.
     * <p>
     * The chart is built with no title, no axis labels, vertical orientation,
     * no legend, standard tooltips enabled, and no URLs.
     *
     * @param x the array of x-coordinates (must not be {@code null})
     * @param y the array of y-coordinates (must not be {@code null} and must have
     *          the same length as {@code x})
     * @throws IllegalArgumentException if {@code x} and {@code y} have different lengths
     */
    public ScatterChart(double[] x, double[] y) {
        this(new DefaultScatterDataset<>("", x, y), null, null, null,
                PlotOrientation.VERTICAL, false, true, false);
    }

    /**
     * Constructs a scatter chart from two {@code double} arrays of equal length.
     * <p>
     * The chart is created with vertical orientation, no legend, tooltips
     * enabled, no title, and no URLs. Axis labels are taken from the
     * supplied parameters.
     *
     * @param x         the array of x-coordinates (must not be {@code null})
     * @param y         the array of y-coordinates (must not be {@code null}
     *                  and must have the same length as {@code x})
     * @param xAxisName the label for the X axis ({@code null} permitted)
     * @param yAxisName the label for the Y axis ({@code null} permitted)
     * @throws IllegalArgumentException if {@code x} and {@code y} have
     *                                  different lengths
     */
    public ScatterChart(double[] x, double[] y, String xAxisName, String yAxisName) {
        this(new DefaultScatterDataset<>("", x, y), xAxisName, yAxisName, null,
                PlotOrientation.VERTICAL, false, true, false);
    }

    /**
     * Constructs a scatter chart from two arrays of {@code Double} values
     * representing the x and y coordinates.
     * <p>
     * The chart is created with vertical orientation, no legend, tooltips
     * enabled, no title, and no URLs. The x‑axis and y‑axis labels are
     * taken from the provided parameters.
     *
     * @param x         the array of x-coordinates (must not be {@code null})
     * @param y         the array of y-coordinates (must not be {@code null}
     *                  and must have the same length as {@code x})
     * @param xAxisName the label for the X axis ({@code null} permitted)
     * @param yAxisName the label for the Y axis ({@code null} permitted)
     * @throws IllegalArgumentException if {@code x} and {@code y} have
     *                                  different lengths
     */
    public ScatterChart(Double[] x, Double[] y, String xAxisName, String yAxisName) {
        this(new DefaultScatterDataset<>("", x, y), xAxisName, yAxisName,
                PlotOrientation.VERTICAL, false, true);
    }

    /**
     * Constructs a new scatter chart with the specified dataset, axis labels, title,
     * orientation, and optional legend, tooltips, and URLs.
     * <p>
     * The X-axis is automatically adapted to the dataset type: if a
     * {@link TimeSeriesCollection} is supplied, a
     * {@link DateAxis} is used; otherwise a
     * {@link NumberAxis} is created with
     * <code>setAutoRangeIncludesZero(false)</code>.
     * The Y-axis is always a {@link NumberAxis} with
     * auto-range-includes-zero disabled.
     * <p>
     * The default renderer draws data point shapes but does not draw connecting
     * lines. Tooltips are installed according to the {@code tooltips} flag.
     *
     * @param dataset   the dataset containing the data points (must not be {@code null})
     * @param xAxisName the label for the X (domain) axis
     * @param yAxisName the label for the Y (range) axis
     */
    public ScatterChart(XYDataset dataset, String xAxisName, String yAxisName) {
        this(dataset, xAxisName, yAxisName, PlotOrientation.VERTICAL,
                dataset.getSeriesCount() > 1, true);
    }

    /**
     * Constructs a new scatter chart with the specified dataset.
     *
     * @param dataset the dataset containing the data points (must not be {@code null})
     */
    public ScatterChart(XYDataset dataset) {
        this(dataset, null, null);
    }

    /**
     * Constructs a new scatter chart with the specified dataset, axis labels, title,
     * orientation, and optional legend, tooltips, and URLs.
     * <p>
     * The X-axis is automatically adapted to the dataset type: if a
     * {@link TimeSeriesCollection} is supplied, a
     * {@link DateAxis} is used; otherwise a
     * {@link NumberAxis} is created with
     * <code>setAutoRangeIncludesZero(false)</code>.
     * The Y-axis is always a {@link NumberAxis} with
     * auto-range-includes-zero disabled.
     * <p>
     * The default renderer draws data point shapes but does not draw connecting
     * lines. Tooltips are installed according to the {@code tooltips} flag.
     *
     * @param dataset   the dataset containing the data points (must not be {@code null})
     * @param xAxisName the label for the X (domain) axis
     * @param yAxisName the label for the Y (range) axis
     * @param title     the chart title, or null
     */
    public ScatterChart(XYDataset dataset, String xAxisName, String yAxisName,
            String title) {
        this(dataset, xAxisName, yAxisName, title, PlotOrientation.VERTICAL,
                dataset.getSeriesCount() > 1, true);
    }

    /**
     * Constructs a new scatter chart with the specified dataset, axis labels, title,
     * orientation, and optional legend, tooltips, and URLs.
     * <p>
     * The X-axis is automatically adapted to the dataset type: if a
     * {@link TimeSeriesCollection} is supplied, a
     * {@link DateAxis} is used; otherwise a
     * {@link NumberAxis} is created with
     * <code>setAutoRangeIncludesZero(false)</code>.
     * The Y-axis is always a {@link NumberAxis} with
     * auto-range-includes-zero disabled.
     * <p>
     * The default renderer draws data point shapes but does not draw connecting
     * lines. Tooltips are installed according to the {@code tooltips} flag.
     *
     * @param dataset     the dataset containing the data points (must not be {@code null})
     * @param xAxisName   the label for the X (domain) axis
     * @param yAxisName   the label for the Y (range) axis
     * @param orientation the plot orientation (horizontal or vertical)
     * @param legend      if {@code true}, a legend will be included
     * @param tooltips    if {@code true}, standard tooltips will be generated for data points
     */
    public ScatterChart(XYDataset dataset, String xAxisName, String yAxisName,
            PlotOrientation orientation, boolean legend, boolean tooltips) {
        this(dataset, xAxisName, yAxisName, null, orientation, legend, tooltips, false);
    }

    /**
     * Constructs a new scatter chart with the specified dataset, axis labels, title,
     * orientation, and optional legend, tooltips, and URLs.
     * <p>
     * The X-axis is automatically adapted to the dataset type: if a
     * {@link TimeSeriesCollection} is supplied, a
     * {@link DateAxis} is used; otherwise a
     * {@link NumberAxis} is created with
     * <code>setAutoRangeIncludesZero(false)</code>.
     * The Y-axis is always a {@link NumberAxis} with
     * auto-range-includes-zero disabled.
     * <p>
     * The default renderer draws data point shapes but does not draw connecting
     * lines. Tooltips are installed according to the {@code tooltips} flag.
     *
     * @param dataset     the dataset containing the data points (must not be {@code null})
     * @param xAxisName   the label for the X (domain) axis
     * @param yAxisName   the label for the Y (range) axis
     * @param title       the chart title ({@code null} permitted)
     * @param orientation the plot orientation (horizontal or vertical)
     * @param legend      if {@code true}, a legend will be included
     * @param tooltips    if {@code true}, standard tooltips will be generated for data points
     */
    public ScatterChart(XYDataset dataset, String xAxisName, String yAxisName,
            String title, PlotOrientation orientation,
            boolean legend, boolean tooltips) {
        this(dataset, xAxisName, yAxisName, title, orientation, legend, tooltips, false);
    }


    /**
     * Sets the default shape for all data points.
     *
     * @param shape the {@link Shape} to use (centered on (0,0))
     */
    public void setShape(Shape shape) {
        renderer1_.setDefaultShape(shape);
        renderer1_.setAutoPopulateSeriesShape(false);
    }

    /**
     * Sets the shape for a specific series.
     *
     * @param seriesIndex the series index (0-based)
     * @param shape       the shape to use for that series
     */
    public void setSeriesShape(int seriesIndex, Shape shape) {
        renderer1_.setSeriesShape(seriesIndex, shape);
    }

    /**
     * Conveniently sets the default shape to a circle with the given diameter.
     *
     * @param diameter the circle diameter in pixels
     */
    public void setCircleShape(double diameter) {
        double r = diameter / 2.0;
        setShape(new Ellipse2D.Double(-r, -r, diameter, diameter));
    }

    /**
     * Sets the default fill color for all data points.
     *
     * @param color the color to apply
     */
    public void setColor(Color color) {
        renderer1_.setDefaultPaint(color);
        renderer1_.setAutoPopulateSeriesPaint(false);
    }

    /**
     * Sets the fill color for a specific series.
     *
     * @param seriesIndex the series index (0-based)
     * @param color       the color for that series
     */
    public void setSeriesColor(int seriesIndex, Color color) {
        renderer1_.setSeriesPaint(seriesIndex, color);
    }

    /**
     * Sets the transparency of a given series.
     *
     * @param seriesIndex the zero-based series index
     * @param alpha       transparency value between 0.0 (fully transparent) and 1.0 (opaque)
     */
    public void setSeriesAlpha(int seriesIndex, float alpha) {
        Color color = (Color) renderer1_.getSeriesPaint(seriesIndex);
        if (color != null) {
            int a = Math.round(alpha * 255);
            renderer1_.setSeriesPaint(seriesIndex,
                    new Color(color.getRed(), color.getGreen(), color.getBlue(), a));
        }
    }

    /**
     * Sets the transparency of the default point color.
     *
     * @param alpha transparency value between 0.0 (fully transparent) and 1.0 (opaque)
     */
    public void setTransparency(float alpha) {
        Color base = (Color) renderer1_.getDefaultPaint();
        if (base != null) {
            int a = Math.round(alpha * 255);
            renderer1_.setDefaultPaint(new Color(base.getRed(), base.getGreen(), base.getBlue(), a));
        }
    }

    /**
     * Controls whether connecting lines are drawn between data points.
     *
     * @param visible {@code true} to show lines, {@code false} to hide them
     */
    public void setLinesVisible(boolean visible) {
        renderer1_.setDefaultLinesVisible(visible);
    }

    /**
     * Controls connecting lines for a specific series.
     *
     * @param seriesIndex the series index
     * @param visible     {@code true} to show lines for that series
     */
    public void setSeriesLinesVisible(int seriesIndex, boolean visible) {
        renderer1_.setSeriesLinesVisible(seriesIndex, visible);
    }

    /**
     * Controls whether data point shapes are visible.
     *
     * @param visible {@code true} to show shapes, {@code false} to hide them
     */
    public void setShapesVisible(boolean visible) {
        renderer1_.setDefaultShapesVisible(visible);
    }

    /**
     * Controls shape visibility for a specific series.
     *
     * @param seriesIndex the series index
     * @param visible     {@code true} to show shapes for that series
     */
    public void setSeriesShapesVisible(int seriesIndex, boolean visible) {
        renderer1_.setSeriesShapesVisible(seriesIndex, visible);
    }

    /**
     * Sets the flag that controls whether the outline paint is used to draw
     * shape outlines, and sends a {@link RendererChangeEvent} to all
     * registered listeners.
     *
     * @param flag the flag.
     */
    public void setUseOutlinePaint(boolean flag) {
        renderer1_.setUseOutlinePaint(flag);
    }

    /**
     * Sets the flag that controls whether outlines are drawn for
     * shapes, and sends a {@link RendererChangeEvent} to all registered
     * listeners.
     * <p>
     * In some cases, shapes look better if they do NOT have an outline, but
     * this flag allows you to set your own preference.
     *
     * @param flag the flag.
     */
    public void setDrawOutlines(boolean flag) {
        renderer1_.setDrawOutlines(flag);
    }

    /**
     * Creates a vertical scatter chart with a continuous Z color bar.
     * Uses the Plasma palette.
     *
     * @param x         the horizontal coordinates
     * @param y         the vertical coordinates
     * @param z         the original color values in matching order
     * @param xAxisName the X label, or null
     * @param yAxisName the Y label, or null
     * @param zAxisName the color bar label, or null
     * @throws IllegalArgumentException if lengths differ
     */
    public ScatterChart(Double[] x, Double[] y, Double[] z, String xAxisName,
            String yAxisName, String zAxisName) {
        this(new DefaultScatterDataset<>("", x, y).withColorValues(z), xAxisName, yAxisName,
                zAxisName, null, null);
    }

    /**
     * Creates a vertical scatter chart with a continuous Z color bar.
     * The palette is evenly spaced over the finite Z range.
     *
     * @param x         the horizontal coordinates
     * @param y         the vertical coordinates
     * @param z         the original color values in matching order
     * @param xAxisName the X label, or null
     * @param yAxisName the Y label, or null
     * @param zAxisName the color bar label, or null
     * @param colors    at least two colors, or null for Plasma
     * @throws IllegalArgumentException if lengths differ or the palette is invalid
     */
    public ScatterChart(Double[] x, Double[] y, Double[] z, String xAxisName,
            String yAxisName, String zAxisName, Color[] colors) {
        this(new DefaultScatterDataset<>("", x, y).withColorValues(z), xAxisName, yAxisName,
                zAxisName, colors, null);
    }

    /**
     * Creates a vertical scatter chart with a continuous Z color bar.
     * The palette is evenly spaced over the finite Z range.
     *
     * @param x         the horizontal coordinates
     * @param y         the vertical coordinates
     * @param z         the original color values in matching order
     * @param xAxisName the X label, or null
     * @param yAxisName the Y label, or null
     * @param zAxisName the color bar label, or null
     * @param colors    at least two colors, or null for Plasma
     * @param title     the title, or null
     * @throws IllegalArgumentException if lengths differ or the palette is invalid
     */
    public ScatterChart(Double[] x, Double[] y, Double[] z, String xAxisName,
            String yAxisName, String zAxisName, Color[] colors, String title) {
        this(new DefaultScatterDataset<>("", x, y).withColorValues(z), xAxisName, yAxisName,
                zAxisName, colors, title);
    }

    /**
     * Creates a vertical scatter chart with a continuous Z color bar.
     * Uses the Plasma palette.
     *
     * @param x         the horizontal coordinates
     * @param y         the vertical coordinates
     * @param z         the original color values in matching order
     * @param xAxisName the X label, or null
     * @param yAxisName the Y label, or null
     * @param zAxisName the color bar label, or null
     * @throws IllegalArgumentException if lengths differ
     */
    public ScatterChart(double[] x, double[] y, double[] z, String xAxisName,
            String yAxisName, String zAxisName) {
        this(new DefaultScatterDataset<>("", x, y).withColorValues(z), xAxisName, yAxisName,
                zAxisName, null, null);
    }

    /**
     * Creates a vertical scatter chart with a continuous Z color bar.
     * The palette is evenly spaced over the finite Z range.
     *
     * @param x         the horizontal coordinates
     * @param y         the vertical coordinates
     * @param z         the original color values in matching order
     * @param xAxisName the X label, or null
     * @param yAxisName the Y label, or null
     * @param zAxisName the color bar label, or null
     * @param colors    at least two colors, or null for Plasma
     * @throws IllegalArgumentException if lengths differ or the palette is invalid
     */
    public ScatterChart(double[] x, double[] y, double[] z, String xAxisName,
            String yAxisName, String zAxisName, Color[] colors) {
        this(new DefaultScatterDataset<>("", x, y).withColorValues(z), xAxisName, yAxisName,
                zAxisName, colors, null);
    }

    /**
     * Creates a vertical scatter chart with a continuous Z color bar.
     * The palette is evenly spaced over the finite Z range.
     *
     * @param x         the horizontal coordinates
     * @param y         the vertical coordinates
     * @param z         the original color values in matching order
     * @param xAxisName the X label, or null
     * @param yAxisName the Y label, or null
     * @param zAxisName the color bar label, or null
     * @param colors    at least two colors, or null for Plasma
     * @param title     the title, or null
     * @throws IllegalArgumentException if lengths differ or the palette is invalid
     */
    public ScatterChart(double[] x, double[] y, double[] z, String xAxisName,
            String yAxisName, String zAxisName, Color[] colors, String title) {
        this(new DefaultScatterDataset<>("", x, y).withColorValues(z), xAxisName, yAxisName,
                zAxisName, colors, title);
    }

    /**
     * The color bar is retained when hidden to preserve its custom styling.
     */
    private PaintScaleLegend colorBar;

    private DefaultScatterDataset<?> columns() {
        if (getDataset() instanceof DefaultScatterDataset<?> data) return data;
        throw new IllegalStateException("Column replacement requires a DefaultScatterDataset.");
    }

    /**
     * Resolves an item to the input row before grouping.
     *
     * @param series series index
     * @param item   index within that series
     * @return zero-based source row
     * @throws IllegalStateException if the dataset has no source mapping
     */
    public int getSourceIndex(int series, int item) {
        if (getDataset() instanceof ScatterDataset<?> data) return data.getSourceIndex(series, item);
        throw new IllegalStateException("No source row mapping.");
    }

    /**
     * Groups array observations by first occurrence and creates a legend
     * for multiple groups. Set series styles after grouping.
     *
     * @param names one group key per original row
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withSeriesNames(String[] names) {
        return withSeriesNames(names, "series");
    }

    /**
     * Groups observations and names the series field in the default tooltip.
     *
     * @param names group keys in source order
     * @param label tooltip field name
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withSeriesNames(String[] names, String label) {
        var data = columns().withSeriesNames(names);
        setDataset(data);
        if (data.getSeriesCount() > 1 && getLegend() == null)
            addLegend(new LegendTitle(getXYPlot()));
        return withSeriesLabel(label);
    }

    /**
     * Sets the series field name in the built-in scatter tooltip without
     * replacing the dataset. Custom generators remain unchanged.
     *
     * @param label field name, or null for {@code series}
     * @return this chart
     */
    public ScatterChart withSeriesLabel(String label) {
        var tips = mappedTips();
        if (tips != null) tips.seriesName = Objects.toString(label, "series");
        return this;
    }

    /**
     * Maps positive values to marker size in original row order.
     *
     * @param values size column
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withSizeValues(double[] values) {
        return withSizeValues(values, "size");
    }

    /**
     * Maps positive values to marker size in original row order.
     *
     * @param values size column
     * @param label  tooltip field name
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withSizeValues(double[] values, String label) {
        return installSize(columns().withSizeValues(values), label);
    }

    /**
     * Maps positive values to marker size in original row order.
     *
     * @param values size column, with null entries treated as missing
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withSizeValues(Double[] values) {
        return withSizeValues(values, "size");
    }

    /**
     * Maps positive values to marker size in original row order.
     *
     * @param values size column, with null entries treated as missing
     * @param label  tooltip field name
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withSizeValues(Double[] values, String label) {
        return installSize(columns().withSizeValues(values), label);
    }

    /**
     * Maps finite values to continuous color in original row order.
     *
     * @param values color column
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withColorValues(double[] values) {
        return withColorValues(values, "color");
    }

    /**
     * Maps finite values to continuous color in original row order.
     *
     * @param values color column
     * @param label  color bar and tooltip field name
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withColorValues(double[] values, String label) {
        return installColor(columns().withColorValues(values), label);
    }

    /**
     * Maps finite values to continuous color in original row order.
     *
     * @param values color column, with null entries treated as missing
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withColorValues(Double[] values) {
        return withColorValues(values, "color");
    }

    /**
     * Maps finite values to continuous color in original row order.
     *
     * @param values color column, with null entries treated as missing
     * @param label  color bar and tooltip field name
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if column replacement is unavailable
     */
    public ScatterChart withColorValues(Double[] values, String label) {
        return installColor(columns().withColorValues(values), label);
    }

    private ScatterChart installSize(DefaultScatterDataset<?> data, String label) {
        setDataset(data);
        // Retain custom default shapes, and use circles for automatic bubble markers.
        if (renderer1_.getAutoPopulateSeriesShape()) {
            setCircleShape(6);
        }
        renderer1_.setPointSize(null);
        return withSizeLabel(label);
    }

    /**
     * Sets the size field name in the built-in scatter tooltip without
     * replacing the dataset. Custom generators remain unchanged.
     *
     * @param label field name, or null for {@code size}
     * @return this chart
     */
    public ScatterChart withSizeLabel(String label) {
        var tips = mappedTips();
        if (tips != null) tips.sizeName = Objects.toString(label, "size");
        return this;
    }

    private ScatterChart installColor(DefaultScatterDataset<?> data, String label) {
        double[] bounds = colorBounds(data);
        validateRange(bounds[0], bounds[1]);
        setDataset(data);
        withColorRange(bounds[0], bounds[1]);
        withColorBarLabel(label);
        setDrawOutlines(false);
        return this;
    }

    /**
     * Adds a named tooltip column, snapshotting its text in source order.
     * Repeating a label replaces that field. A custom tooltip generator
     * may be installed after configuring these fields.
     *
     * @param label  field name
     * @param values one value per input row
     * @return this chart
     * @throws IllegalArgumentException if the column length differs
     * @throws IllegalStateException    if the data or tooltip generator is incompatible
     */
    public ScatterChart withHoverData(String label, Object[] values) {
        requireNonNull(label, "label");

        if (values.length != columns().getRowCount()) {
            throw new IllegalArgumentException("Hover column length must match X.");
        }
        var tips = mappedTips();
        if (tips == null) {
            throw new IllegalStateException("A custom tooltip generator is installed.");
        }
        tips.extra.put(label, java.util.Arrays.stream(values).map(String::valueOf).toList());
        return this;
    }

    private ColorTooltips mappedTips() {
        XYToolTipGenerator current = renderer1_.getDefaultToolTipGenerator();
        if (current instanceof ColorTooltips t)
            return t;
        if (!(current instanceof StandardXYToolTipGenerator))
            return null;
        var tips = new ColorTooltips(getDomainAxis().getLabel(), getRangeAxis().getLabel(), "color");
        setDefaultToolTipGenerator(tips);
        return tips;
    }

    /**
     * Sets the mapping from raw sizes to marker extents.
     *
     * @param mode AREA or DIAMETER
     * @return this chart
     * @throws NullPointerException if mode is null
     */
    public ScatterChart withSizeMode(PointSizeMode mode) {
        renderer1_.setSizeMode(mode);
        return this;
    }

    /**
     * Sets the largest mapped marker extent.
     *
     * @param size positive maximum in Java2D units for screen sizing
     * @return this chart
     * @throws IllegalArgumentException if the value is invalid
     */
    public ScatterChart withMaxPointSize(double size) {
        renderer1_.setMaxPointSize(size);
        return this;
    }

    /**
     * Sets the minimum extent for positive sizes.
     *
     * @param size finite floor between zero and the maximum
     * @return this chart
     * @throws IllegalArgumentException if the value is invalid
     */
    public ScatterChart withMinPointSize(double size) {
        renderer1_.setMinPointSize(size);
        return this;
    }

    /**
     * Sets a fixed extent overriding the size column.
     *
     * @param size positive finite extent in Java2D units
     * @return this chart
     * @throws IllegalArgumentException if the value is invalid
     */
    public ScatterChart withPointSize(double size) {
        renderer1_.setPointSize(size);
        return this;
    }

    /**
     * Sets the opacity of marker fills and outlines.
     *
     * @param opacity opacity between 0 and 1
     * @return this chart
     * @throws IllegalArgumentException if the value is invalid
     */
    public ScatterChart withOpacity(float opacity) {
        renderer1_.setPointOpacity(opacity);
        return this;
    }

    /**
     * Resumes data-driven sizing, or intrinsic shape sizes without a size column.
     *
     * @return this chart
     */
    public ScatterChart withAutomaticPointSize() {
        renderer1_.setPointSize(null);
        return this;
    }

    /**
     * Selects the default shape. Mapped sizes scale both dimensions equally.
     * Explicit per-series shapes still take precedence.
     *
     * @param shape the marker shape
     * @return this chart
     */
    public ScatterChart withPointShape(Shape shape) {
        setShape(requireNonNull(shape, "shape"));
        return this;
    }


    /**
     * Creates a scatter chart with a continuous Z scale and a right-hand
     * color bar. The original dataset is retained. Range discovery ignores
     * nonfinite Z values and uses [0, 1] if there are no finite samples.
     * A constant value is given a nonzero range. Call
     * {@link #autoColorRange()} after changing data to recompute the range.
     *
     * @param dataset   the XYZ dataset
     * @param xAxisName horizontal axis label, or null
     * @param yAxisName vertical axis label, or null
     * @param zAxisName color bar label, or null
     * @param colors    at least two non-null colors, or null for Plasma
     * @param title     the title, or null
     * @throws IllegalArgumentException if the palette is invalid
     * @throws NullPointerException     if dataset is null
     */
    public ScatterChart(XYZDataset<?> dataset, String xAxisName, String yAxisName,
            String zAxisName, Color[] colors, String title) {
        this(requireNonNull(dataset, "dataset"), xAxisName, yAxisName, title,
                PlotOrientation.VERTICAL, false, true, false, false);
        double[] bounds = colorBounds(dataset);
        setPaintScale(gradient(bounds[0], bounds[1], colors));
        withColorBarLabel(zAxisName);
        setDrawOutlines(false);
        setDefaultToolTipGenerator(new ColorTooltips(xAxisName, yAxisName, zAxisName));
        JChart.applyCurrentTheme(this);
    }

    private static double[] colorBounds(XYZDataset<?> data) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (int s = 0; s < data.getSeriesCount(); s++) {
            for (int i = 0; i < data.getItemCount(s); i++) {
                double z = data.getZValue(s, i);
                if (Double.isFinite(z)) {
                    min = Math.min(min, z);
                    max = Math.max(max, z);
                }
            }
        }
        if (min > max) return new double[]{0, 1};
        if (min == max) {
            double pad = Math.max(0.5, Math.abs(min) * 0.05);
            min = Math.max(-Double.MAX_VALUE, min - pad);
            max = Math.min(Double.MAX_VALUE, max + pad);
        }
        return new double[]{min, max};
    }

    private static void validateRange(double lower, double upper) {
        if (!(lower < upper) || !Double.isFinite(upper - lower))
            throw new IllegalArgumentException("A finite, positive color span is required.");
    }

    private static GradientPaintScale gradient(double low, double high, Color[] colors) {
        validateRange(low, high);
        if (colors == null) colors = JColorSequential.Plasma();
        if (colors.length < 2) throw new IllegalArgumentException("At least two colors required.");
        var scale = new GradientPaintScale(low, high, Color.GRAY);
        for (int i = 0; i < colors.length; i++) {
            if (colors[i] == null) throw new IllegalArgumentException("Null color at " + i);
            double t = (double) i / (colors.length - 1);
            scale.add(i == colors.length - 1 ? high : low + t * (high - low), colors[i]);
        }
        return scale;
    }

    /**
     * Returns the mapping used for marker fills.
     *
     * @return the current numeric color mapping, or null for ordinary series colors
     */
    public PaintScale getPaintScale() {
        return renderer1_.getPaintScale();
    }

    /**
     * Returns the color bar associated with this chart.
     *
     * @return the managed color bar, including when hidden, or null if absent
     */
    public PaintScaleLegend getPaintScaleLegend() {
        return colorBar;
    }

    /**
     * Installs the same scale in the renderer and the color bar. A new bar
     * is created on first use. A null scale removes the bar and restores
     * ordinary point colors. Set the scale through this method to keep the
     * renderer and the legend synchronized.
     *
     * @param scale a scale with finite increasing bounds, or null
     * @throws IllegalStateException    if enabling a scale without XYZ data
     * @throws IllegalArgumentException if the scale has an invalid span
     */
    public void setPaintScale(PaintScale scale) {
        if (scale != null) {
            requireXYZ();
            validateRange(scale.getLowerBound(), scale.getUpperBound());
        }
        boolean notify = isNotify();
        setNotify(false);
        try {
            renderer1_.setPaintScale(scale);
            if (scale == null) {
                if (colorBar != null) {
                    colorBar.removeChangeListener(this);
                    removeSubtitle(colorBar);
                    colorBar = null;
                }
            } else if (colorBar == null) {
                colorBar = new PaintScaleLegend(scale, new NumberAxis("z"));
                colorBar.setPosition(RectangleEdge.RIGHT);
                colorBar.setAxisLocation(AxisLocation.BOTTOM_OR_RIGHT);
                addSubtitle(colorBar);
            } else {
                colorBar.setScale(scale);
                colorBar.getAxis().setRange(scale.getLowerBound(), scale.getUpperBound());
            }
        } finally {
            setNotify(notify);
        }
    }

    private XYZDataset<?> requireXYZ() {
        if (getDataset() instanceof XYZDataset<?> xyz) {
            return xyz;
        }
        throw new IllegalStateException("A color scale requires an XYZ dataset.");
    }

    private PaintScaleLegend requireBar() {
        if (colorBar == null) {
            throw new IllegalStateException("Configure a paint scale first.");
        }
        return colorBar;
    }

    /**
     * Fluent form of {@link #setPaintScale(PaintScale)}.
     *
     * @param scale a Z scale, or null to disable it
     * @return this chart
     */
    public ScatterChart withPaintScale(PaintScale scale) {
        setPaintScale(scale);
        return this;
    }

    /**
     * Changes the palette while preserving the current range. The first
     * palette uses the finite Z range of the primary dataset.
     *
     * @param colors at least two non-null colors, or null for Plasma
     * @return this chart
     * @throws IllegalArgumentException if the palette is invalid
     * @throws IllegalStateException    if the dataset does not supply Z values
     */
    public ScatterChart withColorScale(Color... colors) {
        PaintScale current = getPaintScale();
        double[] bounds = current == null ? colorBounds(requireXYZ())
                : new double[]{current.getLowerBound(), current.getUpperBound()};
        return withPaintScale(gradient(bounds[0], bounds[1], colors));
    }

    /**
     * Recomputes the color range across all series, retaining the palette.
     *
     * @return this chart
     * @throws IllegalStateException if the primary dataset does not supply Z
     */
    public ScatterChart autoColorRange() {
        double[] bounds = colorBounds(requireXYZ());
        return withColorRange(bounds[0], bounds[1]);
    }

    /**
     * Maps the current palette to a new range, using Plasma if no scale
     * exists. Values outside the range use the nearest endpoint color.
     *
     * @param lower minimum color value
     * @param upper maximum color value
     * @return this chart
     * @throws IllegalArgumentException if the span is not positive and finite
     * @throws IllegalStateException    if the primary dataset does not supply Z
     */
    public ScatterChart withColorRange(double lower, double upper) {
        validateRange(lower, upper);
        PaintScale scale = getPaintScale();
        if (scale == null) {
            return withPaintScale(gradient(lower, upper, null));
        }
        if (scale instanceof RemappedScale mapped) scale = mapped.original;
        return withPaintScale(new RemappedScale(scale, lower, upper));
    }

    /**
     * Shows or hides the color bar without changing point colors.
     *
     * @param visible whether to show the bar
     * @return this chart
     * @throws IllegalStateException if no color scale is configured
     */
    public ScatterChart withColorBarVisible(boolean visible) {
        requireBar().setVisible(visible);
        return this;
    }

    /**
     * Sets the color bar axis label.
     *
     * @param label the label, or null to clear it
     * @return this chart
     * @throws IllegalStateException if no color scale is configured
     */
    public ScatterChart withColorBarLabel(String label) {
        requireBar().getAxis().setLabel(label);
        var tips = mappedTips();
        if (tips != null) tips.z = Objects.toString(label, "color");
        return this;
    }

    /**
     * Sets the width of the color strip.
     *
     * @param width positive finite width in Java2D units
     * @return this chart
     * @throws IllegalArgumentException if the width is invalid
     * @throws IllegalStateException    if no color scale is configured
     */
    public ScatterChart withColorBarWidth(double width) {
        if (!(width > 0 && Double.isFinite(width)))
            throw new IllegalArgumentException("A positive finite width is required.");
        requireBar().setStripWidth(width);
        return this;
    }

    /**
     * Linear adapter that retains arbitrary, possibly nonlinear color maps.
     */
    private static final class RemappedScale implements PaintScale, PublicCloneable, Serializable {
        private static final long serialVersionUID = 1L;
        private final PaintScale original;
        private final double low, high;

        RemappedScale(PaintScale original, double low, double high) {
            this.original = original;
            this.low = low;
            this.high = high;
        }

        @Override
        public double getLowerBound() {return low;}

        @Override
        public double getUpperBound() {return high;}

        @Override
        public Paint getPaint(double value) {
            double t = Math.clamp((value - low) / (high - low), 0, 1);
            double a = original.getLowerBound(), b = original.getUpperBound();
            return original.getPaint(t == 1 ? b : a + t * (b - a));
        }

        @Override
        public Object clone() throws CloneNotSupportedException {
            PaintScale scale = original instanceof PublicCloneable c
                    ? (PaintScale) c.clone() : original;
            return new RemappedScale(scale, low, high);
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof RemappedScale s && Double.compare(low, s.low) == 0
                    && Double.compare(high, s.high) == 0 && original.equals(s.original);
        }

        @Override
        public int hashCode() {return Objects.hash(original, low, high);}
    }

    /**
     * Uses unscaled data values, including when the color range is clipped.
     */
    private static final class ColorTooltips implements XYToolTipGenerator, PublicCloneable, Serializable {

        private static final long serialVersionUID = 1L;

        private final String x, y;
        private String z;
        private String seriesName = "series";
        private String sizeName = "size";
        private final java.util.Map<String, java.util.List<String>> extra = new java.util.LinkedHashMap<>();

        ColorTooltips(String x, String y, String z) {
            this.x = Objects.toString(x, "x");
            this.y = Objects.toString(y, "y");
            this.z = Objects.toString(z, "z");
        }

        @Override
        public Object clone() {
            var copy = new ColorTooltips(x, y, z);
            copy.seriesName = seriesName;
            copy.sizeName = sizeName;
            copy.extra.putAll(extra);
            return copy;
        }

        @Override
        public String generateToolTip(XYDataset dataset, int series, int item) {
            String xy = x + "=" + dataset.getXValue(series, item)
                    + ", " + y + "=" + dataset.getYValue(series, item);
            if (dataset instanceof ScatterDataset<?> data) {
                var fields = new java.util.StringJoiner(", ");
                if (!data.getSeriesKey(series).toString().isEmpty())
                    fields.add(seriesName + "=" + data.getSeriesKey(series));
                fields.add(xy);
                if (data.hasColorValues()) fields.add(z + "=" + data.getColorValue(series, item));
                if (data.hasSizeValues()) fields.add(sizeName + "=" + data.getSizeValue(series, item));
                int row = data.getSourceIndex(series, item);
                extra.forEach((key, values) -> {
                    if (row >= 0 && row < values.size()) fields.add(key + "=" + values.get(row));
                });
                return fields.toString();
            }
            return dataset instanceof XYZDataset<?> xyz
                    ? xy + ", " + z + "=" + xyz.getZValue(series, item) : xy;
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof ColorTooltips t && x.equals(t.x) && y.equals(t.y) && z.equals(t.z)
                    && seriesName.equals(t.seriesName) && sizeName.equals(t.sizeName)
                    && extra.equals(t.extra);
        }

        @Override
        public int hashCode() {return Objects.hash(x, y, z, seriesName, sizeName, extra);}
    }

    /**
     * Copies the plot, renderer and managed color axis. The dataset is shared.
     *
     * @return the chart copy
     * @throws CloneNotSupportedException if a component cannot be cloned
     */
    @Override
    public Object clone() throws CloneNotSupportedException {
        ScatterChart copy = (ScatterChart) super.clone();
        copy.renderer1_ = (XYLineAndShapeRenderer) copy.renderer0_;
        if (colorBar != null) {
            copy.colorBar = null;
            for (int i = 0; i < getSubtitleCount(); i++) {
                if (getSubtitle(i) == colorBar) {
                    copy.colorBar = (PaintScaleLegend) copy.getSubtitle(i);
                    copy.colorBar.setAxis((ValueAxis) colorBar.getAxis().clone());
                    copy.colorBar.setScale(copy.getPaintScale());
                    break;
                }
            }
        }
        return copy;
    }

    /**
     * Restores the listener for the color axis.
     *
     * @param stream input stream
     * @throws java.io.IOException    if reading fails
     * @throws ClassNotFoundException if a stored type is unavailable
     */
    private void readObject(java.io.ObjectInputStream stream)
            throws java.io.IOException, ClassNotFoundException {
        stream.defaultReadObject();
        if (colorBar != null) {
            colorBar.getAxis().removeChangeListener(colorBar);
            colorBar.getAxis().addChangeListener(colorBar);
        }
    }
}