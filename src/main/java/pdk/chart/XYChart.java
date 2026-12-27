package pdk.chart;

import org.jspecify.annotations.NonNull;
import pdk.chart.annotations.XYAnnotation;
import pdk.chart.api.Layer;
import pdk.chart.api.RectangleEdge;
import pdk.chart.api.RectangleInsets;
import pdk.chart.axis.DateAxis;
import pdk.chart.axis.NumberAxis;
import pdk.chart.axis.ValueAxis;
import pdk.chart.data.xy.XYDataset;
import pdk.chart.event.ChartChangeEvent;
import pdk.chart.event.PlotChangeEvent;
import pdk.chart.event.RendererChangeEvent;
import pdk.chart.labels.ItemLabelPosition;
import pdk.chart.labels.StandardXYToolTipGenerator;
import pdk.chart.labels.XYItemLabelGenerator;
import pdk.chart.labels.XYToolTipGenerator;
import pdk.chart.ms.PeakRenderer;
import pdk.chart.plot.*;
import pdk.chart.renderer.xy.*;

import java.awt.*;
import java.util.Collection;

import static java.util.Objects.requireNonNull;

/**
 * Base class for charts that use an {@link XYPlot}.
 * <p>
 * Provides common methods for configuring the plot, axes, gridlines,
 * renderer, tooltips, and crosshairs. Subclasses are expected to
 * initialise the default renderer via {@link #initRenderer()}.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 31 Jul 2026, 8:19 AM
 */
public class XYChart extends Chart {

    /**
     * Enumeration of supported chart types for which a default
     * {@link XYItemRenderer} can be created automatically.
     */
    public enum Type {
        /**
         * Line chart with straight segments.
         */
        LINE,
        /**
         * Line chart with spline interpolation.
         */
        SMOOTH_LINE,
        /**
         * Area chart with solid fill.
         */
        AREA,
        /**
         * Stacked area chart.
         */
        STACKED_AREA,
        /**
         * Step area chart.
         */
        STEP_AREA,
        /**
         * Scatter chart (points only, no lines).
         */
        SCATTER,
        /**
         * Bubble chart (points with size proportional to Z value).
         */
        BUBBLE,
        /**
         * Box-and-whisker chart.
         */
        BOX,
        /**
         * Bar chart with a single series.
         */
        BAR,
        /**
         * Clustered bar chart (multiple series side by side).
         */
        CLUSTERED_BAR,
        /**
         * Stacked bar chart.
         */
        STACKED_BAR,
        /**
         * Candlestick chart (financial data).
         */
        CANDLE_STICK,
        /**
         * High‑low chart (range data).
         */
        HIGH_LOW,
        /**
         * Peak chart (spectrum data).
         */
        PEAK,
        /**
         * Step chart (horizontal and vertical lines).
         */
        STEP,
        /**
         * Wind chart (vector data).
         */
        WIND;

        /**
         * Returns a renderer instance for the chart type.
         *
         * @return a new {@link XYItemRenderer} for this type
         * @throws UnsupportedOperationException if the type does not yet have
         *                                       a default renderer implementation
         */
        XYItemRenderer getRenderer() {
            switch (this) {
                case LINE -> {
                    return new XYLineAndShapeRenderer(true, false);
                }
                case SMOOTH_LINE -> {
                    return new XYSplineRenderer();
                }
                case AREA -> {
                    return new XYAreaRenderer();
                }
                case STACKED_AREA -> {
                    StackedXYAreaRenderer2 renderer2 = new StackedXYAreaRenderer2();
                    renderer2.setDrawOutline(true);
                    return renderer2;
                }
                case STEP_AREA -> {
                    return new XYStepAreaRenderer(XYStepAreaRenderer.AREA_AND_SHAPES);
                }
                case SCATTER -> {
                    return new XYLineAndShapeRenderer(false, true);
                }
                case BUBBLE -> {
                    return XYLineAndShapeRenderer.forBubbles(PointSizeUnit.RANGE_AXIS);
                }
                case BAR -> {
                    XYBarRenderer renderer = new XYBarRenderer();
                    renderer.setShadowVisible(false);
                    return renderer;
                }
                case STACKED_BAR -> {
                    StackedXYBarRenderer renderer = new StackedXYBarRenderer();
                    renderer.setShadowVisible(false);
                    return renderer;
                }
                case CLUSTERED_BAR -> {
                    ClusteredXYBarRenderer renderer = new ClusteredXYBarRenderer();
                    renderer.setShadowVisible(false);
                    return renderer;
                }
                case BOX -> {
                    return new XYBoxAndWhiskerRenderer();
                }
                case CANDLE_STICK -> {
                    return new CandlestickRenderer();
                }
                case HIGH_LOW -> {
                    return new HighLowRenderer();
                }
                case PEAK -> {
                    return new PeakRenderer();
                }
                case STEP -> {
                    return new XYStepRenderer();
                }
                case WIND -> {
                    return new WindItemRenderer();
                }
                default -> throw new UnsupportedOperationException("Not supported yet " + this);
            }
        }
    }

    /**
     * The underlying XYPlot.
     */
    protected XYPlot plot_;

    /**
     * Rebinds the cached plot and primary renderer to the copies created
     * by the base chart. The datasets remain shared, as in XYPlot.
     *
     * @return a chart with its own plot
     * @throws CloneNotSupportedException if a component cannot be cloned
     */
    @Override
    public Object clone() throws CloneNotSupportedException {
        XYChart copy = (XYChart) super.clone();
        copy.plot_ = copy.getXYPlot();
        copy.renderer0_ = copy.plot_.getRenderer();
        return copy;
    }

    /**
     * The primary renderer (often shared by subclasses).
     */
    protected XYItemRenderer renderer0_;

    /**
     * Creates a new XY chart that uses an externally supplied plot.
     *
     * @param title        the chart title ({@code null} permitted)
     * @param plot         the plot (must be an {@link XYPlot})
     * @param createLegend whether to create a legend
     */
    public XYChart(String title, Plot plot, boolean createLegend) {
        super(title, DEFAULT_TITLE_FONT, plot, createLegend);
        plot_ = getXYPlot();
        initRenderer();
    }

    /**
     * Creates a new XY chart with the default title font and legend flag.
     * The plot is a new empty {@link XYPlot}.
     *
     * @param title        the chart title ({@code null} permitted)
     * @param createLegend whether to create a legend
     */
    public XYChart(String title, boolean createLegend) {
        this(title, new XYPlot<>(), createLegend);
    }


    /**
     * Sets the paint used to fill the chart background and sends a
     * {@link ChartChangeEvent} to all registered listeners.
     *
     * @param paint the paint ({@code null} permitted).
     * @return this chart
     * @see #getBackgroundPaint()
     */
    public XYChart withBackgroundPaint(Paint paint) {
        setBackgroundPaint(paint);
        return this;
    }

    /**
     * Sets the background color of the plot area and sends a
     * {@link PlotChangeEvent} to all registered listeners.
     *
     * @param paint the paint ({@code null} permitted).
     * @return this chart
     */
    public XYChart withPlotBackgroundPaint(Paint paint) {
        plot_.setBackgroundPaint(paint);
        return this;
    }

    /**
     * Sets the alpha-transparency for the plot and sends a
     * {@link PlotChangeEvent} to all registered listeners.
     *
     * @param alpha the new alpha transparency.
     * @return this chart
     */
    public XYChart withPlotForegroundAlpha(float alpha) {
        setPlotForegroundAlpha(alpha);
        return this;
    }

    /**
     * Sets the insets for the plot and sends a {@link PlotChangeEvent} to
     * all registered listeners.
     *
     * @param insets the new insets ({@code null} not permitted).
     * @return this chart
     */
    public XYChart withPlotInsets(RectangleInsets insets) {
        plot_.setInsets(insets, true);
        return this;
    }

    /**
     * Adds a marker for the domain axis in the specified layer and sends a
     * {@link PlotChangeEvent} to all registered listeners.
     * <p>
     * Typically a marker will be drawn by the renderer as a line perpendicular
     * to the domain axis, however this is entirely up to the renderer.
     *
     * @param marker the marker ({@code null} not permitted).
     * @param layer  the layer (foreground or background).
     */
    public void addDomainMarker(Marker marker, Layer layer) {
        plot_.addDomainMarker(marker, layer);
    }

    /**
     * Adds a marker for a specific dataset/renderer and sends a
     * {@link PlotChangeEvent} to all registered listeners.
     * <p>
     * Typically a marker will be drawn by the renderer as a line perpendicular
     * to the domain axis (that the renderer is mapped to), however this is
     * entirely up to the renderer.
     *
     * @param index  the dataset/renderer index.
     * @param marker the marker.
     * @param layer  the layer (foreground or background).
     */
    public void addDomainMarker(int index, Marker marker, Layer layer) {
        plot_.addDomainMarker(index, marker, layer);
    }

    /**
     * Adds a marker for the domain axis and sends a {@link PlotChangeEvent}
     * to all registered listeners.
     * <p>
     * Typically a marker will be drawn by the renderer as a line perpendicular
     * to the domain axis, however this is entirely up to the renderer.
     *
     * @param marker the marker ({@code null} not permitted).
     * @see #addDomainMarker(Marker, Layer)
     */
    public void addDomainMarker(Marker marker) {
        plot_.addDomainMarker(marker, Layer.FOREGROUND);
    }


    /**
     * Returns the list of domain markers (read only) for the specified layer.
     *
     * @param layer the layer (foreground or background).
     * @return The list of domain markers.
     */
    public Collection<Marker> getDomainMarkers(Layer layer) {
        return plot_.getDomainMarkers(layer);
    }

    /**
     * Clears all the (foreground and background) domain markers.
     */
    public void clearDomainMarkers() {
        plot_.clearDomainMarkers();
    }


    /**
     * Initializes the default renderer.
     * <p>
     * Subclasses must override this to set up {@link #renderer0_}
     * (and any other renderer references) appropriately.
     */
    protected void initRenderer() {
        renderer0_ = new XYLineAndShapeRenderer();
    }

    /**
     * Sets the default tool tip generator.
     *
     * @param generator the generator ({@code null} permitted).
     */
    public void setDefaultToolTipGenerator(XYToolTipGenerator generator) {
        renderer0_.setDefaultToolTipGenerator(generator);
    }

    /**
     * Configures whether the chart displays tool tips.
     * <p>
     * When enabled and no generator is set, a default
     * {@link StandardXYToolTipGenerator} is installed.
     * When disabled, the current generator is removed.
     *
     * @param showToolTips {@code true} to show tool tips
     */
    public void setShowToolTips(boolean showToolTips) {
        XYToolTipGenerator generator = renderer0_.getDefaultToolTipGenerator();
        if (showToolTips && generator == null) {
            generator = new StandardXYToolTipGenerator();
            renderer0_.setDefaultToolTipGenerator(generator);
        } else if (generator != null) {
            renderer0_.setDefaultToolTipGenerator(null);
        }
    }

    /**
     * Sets the flag that controls whether a series is visible.
     *
     * @param series  the series index (zero-based).
     * @param visible the flag ({@code null} permitted).
     */
    public void setSeriesVisible(int series, Boolean visible) {
        renderer0_.setSeriesVisible(series, visible);
    }

    /**
     * Returns a boolean that indicates whether the specified series
     * should be drawn (this is typically used to hide an entire series).
     *
     * @param series the series index.
     * @return A boolean.
     */
    public boolean isSeriesVisible(int series) {
        return renderer0_.isSeriesVisible(series);
    }

    /**
     * Appends a dataset to the plot using a renderer created from the
     * given {@link Type}.
     *
     * @param dataset the dataset to add
     * @param type    the chart type specifying which renderer to use
     */
    public void addDataset(XYDataset dataset, Type type) {
        int datasetCount = plot_.getDatasetCount();
        plot_.setDataset(datasetCount, dataset);
        plot_.setRenderer(datasetCount, type.getRenderer());
    }

    /**
     * Replaces the dataset and renderer at the given index with those
     * determined by the specified {@link Type}.
     *
     * @param index   the dataset index (zero‑based)
     * @param dataset the dataset ({@code null} permitted)
     * @param type    the chart type (must not be {@code null})
     * @throws NullPointerException if {@code chartType} is {@code null}
     */
    public void setDataset(int index, XYDataset dataset, Type type) {
        requireNonNull(type);
        plot_.setDataset(index, dataset);
        plot_.setRenderer(index, type.getRenderer());
    }

    /**
     * Assigns a dataset and renderer to the same plot slot.
     *
     * @param index    the zero-based slot
     * @param dataset  the dataset to install
     * @param renderer the renderer for the dataset
     */
    public void setDataset(int index, XYDataset dataset, XYItemRenderer renderer) {
        requireNonNull(dataset);
        plot_.setDataset(index, dataset);
        plot_.setRenderer(index, renderer);
    }

    /**
     * Sets a dataset for the plot.
     *
     * @param index   the dataset index (must be &gt;= 0).
     * @param dataset the dataset ({@code null} permitted).
     */
    public void setDataset(int index, XYDataset dataset) {
        plot_.setDataset(index, dataset);
    }

    /**
     * Sets the primary dataset for the plot, replacing the existing dataset if
     * there is one.
     *
     * @param dataset the dataset ({@code null} permitted).
     * @see #setDataset(int, XYDataset)
     */
    public void setDataset(XYDataset dataset) {
        plot_.setDataset(dataset);
    }

    /**
     * Returns the primary dataset for the plot.
     *
     * @return The primary dataset (possibly {@code null}).
     * @see #setDataset(XYDataset)
     */
    public XYDataset getDataset() {
        return plot_.getDataset();
    }

    /**
     * Returns the number of datasets.
     *
     * @return The number of datasets.
     */
    public int getDatasetCount() {
        return plot_.getDatasetCount();
    }

    /**
     * Clears the datasets without replacing the axes or renderers.
     */
    public void clearDatasets() {
        for (int i = 0; i < plot_.getDatasetCount(); i++) {
            plot_.setDataset(i, null);
        }
    }

    /**
     * Returns the edge for the primary domain axis (taking into account the
     * plot's orientation).
     *
     * @return The edge.
     */
    public RectangleEdge getDomainAxisEdge() {
        return plot_.getDomainAxisEdge();
    }

    /**
     * Sets the rendering order and sends a {@link PlotChangeEvent} to all
     * registered listeners.  By default, the plot renders the primary dataset
     * last (so that the primary dataset overlays the secondary datasets).
     * You can reverse this if you want to.
     *
     * @param order the rendering order ({@code null} not permitted).
     */
    public void setDatasetRenderingOrder(DatasetRenderingOrder order) {
        plot_.setDatasetRenderingOrder(order);
    }

    /**
     * Sets the rendering order and sends a {@link PlotChangeEvent} to all
     * registered listeners.  By default, the plot renders the primary dataset
     * last (so that the primary dataset overlays the secondary datasets).
     * You can reverse this if you want to.
     *
     * @param order the rendering order ({@code null} not permitted).
     * @return this chart
     */
    public XYChart withDatasetRenderingOrder(DatasetRenderingOrder order) {
        plot_.setDatasetRenderingOrder(order);
        return this;
    }

    /**
     * Maps a dataset to a particular range axis.  All data will be plotted
     * against axis zero by default, no mapping is required for this case.
     *
     * @param index     the dataset index (zero-based).
     * @param axisIndex the axis index.
     */
    public void mapDatasetToRangeAxis(int index, int axisIndex) {
        plot_.mapDatasetToRangeAxis(index, axisIndex);
    }

    /**
     * Sets the orientation for the plot.
     *
     * @param orientation the orientation ({@code null} not allowed).
     */
    public void setOrientation(PlotOrientation orientation) {
        plot_.setOrientation(orientation);
    }

    /**
     * Enables or disables panning of the plot along the domain axes.
     *
     * @param pannable the new flag value.
     */
    public void setDomainPannable(boolean pannable) {
        plot_.setDomainPannable(pannable);
    }

    /**
     * Enables or disables panning of the plot along the range axis/axes.
     *
     * @param pannable the new flag value.
     */
    public void setRangePannable(boolean pannable) {
        plot_.setRangePannable(pannable);
    }

    /**
     * Simultaneously sets the domain and range pannable flags.
     *
     * @param domainPannable the new flag for domain panning
     * @param rangePannable  the new flag for range panning
     */
    public void setPannable(boolean domainPannable, boolean rangePannable) {
        plot_.setDomainPannable(domainPannable);
        plot_.setRangePannable(rangePannable);
    }

    /**
     * Simultaneously sets the domain and range pannable flags.
     *
     * @param domainPannable the new flag for domain panning
     * @param rangePannable  the new flag for range panning
     * @return this chart
     */
    public XYChart withPannable(boolean domainPannable, boolean rangePannable) {
        plot_.setDomainPannable(domainPannable);
        plot_.setRangePannable(rangePannable);
        return this;
    }

    /**
     * Sets the lower and upper margin for the domain axis.
     * <p>
     * Axis margin represents the percentage blank space reserved at both ends of the axis data range.
     * <p>
     * Margins are expressed as a fraction of the axis range and
     * are applied only when the axis range is auto‑calculated.
     *
     * @param lowerMargin the lower margin (e.g. 0.05 = 5%)
     * @param upperMargin the upper margin (e.g. 0.05 = 5%)
     */
    public void setDomainAxisMargin(double lowerMargin, double upperMargin) {
        ValueAxis domainAxis = plot_.getDomainAxis();
        if (domainAxis != null) {
            domainAxis.setLowerMargin(lowerMargin);
            domainAxis.setUpperMargin(upperMargin);
        }
    }

    /**
     * Sets the lower and upper margin for the domain axis.
     * <p>
     * Axis margin represents the percentage blank space reserved at both ends of the axis data range.
     * <p>
     * Margins are expressed as a fraction of the axis range and
     * are applied only when the axis range is auto‑calculated.
     *
     * @param lowerMargin the lower margin (e.g. 0.05 = 5%)
     * @param upperMargin the upper margin (e.g. 0.05 = 5%)
     * @return this chart
     */
    public XYChart withDomainAxisMargin(double lowerMargin, double upperMargin) {
        ValueAxis domainAxis = plot_.getDomainAxis();
        if (domainAxis != null) {
            domainAxis.setLowerMargin(lowerMargin);
            domainAxis.setUpperMargin(upperMargin);
        }
        return this;
    }

    /**
     * Sets the lower and upper margin for the range axis.
     * <p>
     * Axis margin represents the percentage blank space reserved at both ends of the axis data range.
     * <p>
     * Margins are expressed as a fraction of the axis range and
     * are applied only when the axis range is auto‑calculated.
     *
     * @param lowerMargin the lower margin (e.g. 0.05 = 5%)
     * @param upperMargin the upper margin (e.g. 0.05 = 5%)
     */
    public void setRangeAxisMargin(double lowerMargin, double upperMargin) {
        ValueAxis rangeAxis = plot_.getRangeAxis();
        if (rangeAxis != null) {
            rangeAxis.setLowerMargin(lowerMargin);
            rangeAxis.setUpperMargin(upperMargin);
        }
    }

    /**
     * Sets the lower and upper margin for the range axis.
     * <p>
     * Axis margin represents the percentage blank space reserved at both ends of the axis data range.
     * <p>
     * Margins are expressed as a fraction of the axis range and
     * are applied only when the axis range is auto‑calculated.
     *
     * @param lowerMargin the lower margin (e.g. 0.05 = 5%)
     * @param upperMargin the upper margin (e.g. 0.05 = 5%)
     * @return this chart
     */
    public XYChart withRangeAxisMargin(double lowerMargin, double upperMargin) {
        ValueAxis rangeAxis = plot_.getRangeAxis();
        if (rangeAxis != null) {
            rangeAxis.setLowerMargin(lowerMargin);
            rangeAxis.setUpperMargin(upperMargin);
        }
        return this;
    }

    /**
     * Sets the label for the domain (X) axis.
     *
     * @param label the label text ({@code null} permitted)
     */
    public void setDomainAxisLabel(String label) {
        ValueAxis xAxis = plot_.getDomainAxis();
        if (xAxis != null) {
            xAxis.setLabel(label);
        }
    }

    /**
     * Sets the label for the range (Y) axis.
     *
     * @param label the label text ({@code null} permitted)
     */
    public void setRangeAxisLabel(String label) {
        ValueAxis yAxis = plot_.getRangeAxis();
        if (yAxis != null) {
            yAxis.setLabel(label);
        }
    }

    /**
     * Sets the lower and upper bounds of the domain (X) axis (displayed data value range).
     *
     * @param lower the lower bound
     * @param upper the upper bound
     */
    public void setDomainAxisRange(double lower, double upper) {
        ValueAxis xAxis = plot_.getDomainAxis();
        if (xAxis != null) {
            xAxis.setRange(lower, upper);
        }
    }

    /**
     * Sets the lower and upper bounds of the range (Y) axis (displayed data value range).
     *
     * @param lower the lower bound
     * @param upper the upper bound
     */
    public void setRangeAxisRange(double lower, double upper) {
        ValueAxis rangeAxis = plot_.getRangeAxis();
        if (rangeAxis != null) {
            rangeAxis.setRange(lower, upper);
        }
    }

    /**
     * Sets the paint for the grid lines plotted against the domain axis.
     *
     * @param paint the paint ({@code null} not permitted).
     */
    public void setDomainGridlinePaint(Paint paint) {
        plot_.setDomainGridlinePaint(paint);
    }

    /**
     * Sets the paint for the grid lines plotted against the domain axis.
     *
     * @param paint the paint ({@code null} not permitted).
     * @return this chart
     */
    public XYChart withDomainGridlinePaint(Paint paint) {
        plot_.setDomainGridlinePaint(paint);
        return this;
    }

    /**
     * Sets the paint for the grid lines plotted against the range axis.
     *
     * @param paint the paint ({@code null} not permitted).
     */
    public void setRangeGridlinePaint(Paint paint) {
        plot_.setRangeGridlinePaint(paint);
    }

    /**
     * Sets the paint for the grid lines plotted against the range axis.
     *
     * @param paint the paint ({@code null} not permitted).
     * @return this chart
     */
    public XYChart withRangeGridlinePaint(Paint paint) {
        plot_.setRangeGridlinePaint(paint);
        return this;
    }

    /**
     * Controls whether the domain grid-lines are visible.
     *
     * @param visible the new value of the flag.
     */
    public void setDomainGridlinesVisible(boolean visible) {
        plot_.setDomainGridlinesVisible(visible);
    }

    /**
     * Controls whether the domain grid-lines are visible.
     *
     * @param visible the new value of the flag.
     * @return this chart
     */
    public XYChart withDomainGridlinesVisible(boolean visible) {
        plot_.setDomainGridlinesVisible(visible);
        return this;
    }

    /**
     * Sets whether the range axis grid lines are visible.
     *
     * @param visible the new value of the flag.
     */
    public void setRangeGridlinesVisible(boolean visible) {
        plot_.setRangeGridlinesVisible(visible);
    }

    /**
     * Sets whether the range axis grid lines are visible.
     *
     * @param visible the new value of the flag.
     * @return this chart
     */
    public XYChart withRangeGridlinesVisible(boolean visible) {
        plot_.setRangeGridlinesVisible(visible);
        return this;
    }


    /**
     * Sets whether the domain minor grid-lines are visible.
     *
     * @param visible the new value of the flag.
     */
    public void setDomainMinorGridlinesVisible(boolean visible) {
        plot_.setDomainMinorGridlinesVisible(visible);
    }

    /**
     * Sets whether the range axis minor grid lines are visible.
     *
     * @param visible the new value of the flag.
     */
    public void setRangeMinorGridlinesVisible(boolean visible) {
        plot_.setRangeMinorGridlinesVisible(visible);
    }

    /**
     * Returns the domain (X) axis.
     *
     * @return the domain axis, or {@code null} if none is set
     */
    public ValueAxis getDomainAxis() {
        return plot_.getDomainAxis();
    }

    /**
     * Returns the range (Y) axis.
     *
     * @return the range axis, or {@code null} if none is set
     */
    public ValueAxis getRangeAxis() {
        return plot_.getRangeAxis();
    }

    /**
     * Returns the domain axis as a {@link NumberAxis}, if applicable.
     *
     * @return the domain axis cast to {@link NumberAxis}, or {@code null}
     * if the axis is not a number axis
     */
    public NumberAxis getDomainAxisAsNumber() {
        ValueAxis domainAxis = plot_.getDomainAxis();
        if (domainAxis instanceof NumberAxis nAxis) {
            return nAxis;
        }
        return null;
    }

    /**
     * Returns the domain axis as a {@link DateAxis}, if applicable.
     *
     * @return the domain axis cast to {@link DateAxis}, or {@code null}
     * if the axis is not a date axis
     */
    public DateAxis getDomainAxisAsDate() {
        ValueAxis domainAxis = plot_.getDomainAxis();
        if (domainAxis instanceof DateAxis dateAxis) {
            return dateAxis;
        }
        return null;
    }

    /**
     * Returns the range axis as a {@link NumberAxis}, if applicable.
     *
     * @return the range axis cast to {@link NumberAxis}, or {@code null}
     * if the axis is not a number axis
     */
    public NumberAxis getRangeAxisAsNumber() {
        ValueAxis rangeAxis = plot_.getRangeAxis();
        if (rangeAxis instanceof NumberAxis nAxis) {
            return nAxis;
        }
        return null;
    }

    /**
     * Returns the range axis as a {@link DateAxis}, if applicable.
     *
     * @return the range axis cast to {@link DateAxis}, or {@code null}
     * if the axis is not a date axis
     */
    public DateAxis getRangeAxisAsDate() {
        ValueAxis rangeAxis = plot_.getRangeAxis();
        if (rangeAxis instanceof DateAxis dateAxis) {
            return dateAxis;
        }
        return null;
    }

    /**
     * Sets the labels for both axes in one call.
     *
     * @param xLabel the label for the domain (X) axis
     * @param yLabel the label for the range (Y) axis
     */
    public void setAxisLabels(String xLabel, String yLabel) {
        ValueAxis xAxis = getDomainAxis();
        if (xAxis != null) {
            xAxis.setLabel(xLabel);
        }
        ValueAxis yAxis = getRangeAxis();
        if (yAxis != null) {
            yAxis.setLabel(yLabel);
        }
    }

    /**
     * Adds an annotation to the plot.
     *
     * @param annotation the annotation ({@code null} not permitted).
     */
    public void addAnnotation(XYAnnotation annotation) {
        plot_.addAnnotation(annotation);
    }

    /**
     * Controls whether the zero baseline is drawn for the domain axis.
     *
     * @param visible {@code true} to make the baseline visible
     */
    public void setDomainZeroBaselineVisible(boolean visible) {
        plot_.setDomainZeroBaselineVisible(visible);
    }

    /**
     * Controls whether the zero baseline is drawn for the range axis.
     *
     * @param visible {@code true} to make the baseline visible
     */
    public void setRangeZeroBaselineVisible(boolean visible) {
        plot_.setRangeZeroBaselineVisible(visible);
    }


    /**
     * Controls whether the zero baseline is drawn for the range axis.
     *
     * @param visible {@code true} to make the baseline visible
     * @return this chart
     */
    public XYChart withRangeZeroBaselineVisible(boolean visible) {
        plot_.setRangeZeroBaselineVisible(visible);
        return this;
    }

    /**
     * Sets the stroke for the domain gridlines.
     *
     * @param stroke the stroke ({@code null} not permitted)
     */
    public void setDomainGridlineStroke(Stroke stroke) {
        plot_.setDomainGridlineStroke(stroke);
    }

    /**
     * Sets the stroke for the range gridlines.
     *
     * @param stroke the stroke ({@code null} not permitted)
     */
    public void setRangeGridlineStroke(Stroke stroke) {
        plot_.setRangeGridlineStroke(stroke);
    }

    /**
     * Sets the stroke for the domain minor gridlines.
     *
     * @param stroke the stroke ({@code null} not permitted)
     */
    public void setDomainMinorGridlineStroke(Stroke stroke) {
        plot_.setDomainMinorGridlineStroke(stroke);
    }

    /**
     * Sets the stroke for the range minor gridlines.
     *
     * @param stroke the stroke ({@code null} not permitted)
     */
    public void setRangeMinorGridlineStroke(Stroke stroke) {
        plot_.setRangeMinorGridlineStroke(stroke);
    }

    /**
     * Sets the visibility of the domain crosshair.
     *
     * @param flag the new visibility flag
     */
    public void setDomainCrosshairVisible(boolean flag) {
        plot_.setDomainCrosshairVisible(flag);
    }

    /**
     * Sets the visibility of the range crosshair.
     *
     * @param flag the new visibility flag
     */
    public void setRangeCrosshairVisible(boolean flag) {
        plot_.setRangeCrosshairVisible(flag);
    }

    /**
     * Sets the axis offsets (gap between the data area and the axes) and sends
     * a {@link PlotChangeEvent} to all registered listeners.
     *
     * @param offset the offset ({@code null} not permitted).
     */
    public void setAxisOffset(RectangleInsets offset) {
        plot_.setAxisOffset(offset);
    }

    /**
     * Sets the axis offsets (gap between the data area and the axes).
     *
     * @param offset the offset ({@code null} not permitted).
     * @return this chart
     */
    public XYChart withAxisOffset(RectangleInsets offset) {
        plot_.setAxisOffset(offset);
        return this;
    }

    /**
     * Enables auto‑range on both the domain and range axes, causing
     * them to recalculate their bounds to fit the data.
     */
    public void autoAdjustRange() {
        ValueAxis xAxis = getDomainAxis();
        if (xAxis != null) {
            xAxis.setAutoRange(true);
        }
        ValueAxis yAxis = getRangeAxis();
        if (yAxis != null) {
            yAxis.setAutoRange(true);
        }
    }

    /**
     * Sets the stroke used for a series.
     *
     * @param series the series index (zero-based).
     * @param stroke the stroke ({@code null} permitted).
     */
    public void setSeriesStroke(int series, Stroke stroke) {
        renderer0_.setSeriesStroke(series, stroke);
    }

    /**
     * Set the stroke width for a series.
     *
     * @param series the series index (zero-based).
     * @param width  stroke width.
     */
    public void setSeriesStrokeWidth(int series, float width) {
        BasicStroke stroke = (BasicStroke) renderer0_.getSeriesStroke(series);
        if (stroke == null) {
            renderer0_.setSeriesStroke(series, new BasicStroke(width));
        } else {
            renderer0_.setSeriesStroke(series, new BasicStroke(width, stroke.getEndCap(),
                    stroke.getLineJoin(), stroke.getMiterLimit(), stroke.getDashArray(), stroke.getDashPhase()));
        }
    }

    /**
     * Sets the outline paint for a series.
     *
     * @param series the series index (zero-based)
     * @param paint  the paint ({@code null} permitted)
     */
    public void setSeriesOutlinePaint(int series, Paint paint) {
        renderer0_.setSeriesOutlinePaint(series, paint);
    }

    /**
     * Sets the default visibility for item labels.
     *
     * @param visible {@code true} to show item labels by default
     */
    public void setDefaultItemLabelsVisible(boolean visible) {
        renderer0_.setDefaultItemLabelsVisible(visible);
    }

    /**
     * Sets the default item label generator.
     *
     * @param generator the generator ({@code null} permitted)
     */
    public void setDefaultItemLabelGenerator(XYItemLabelGenerator generator) {
        renderer0_.setDefaultItemLabelGenerator(generator);
    }

    /**
     * Sets the default positive item label position.
     *
     * @param position the position ({@code null} not permitted).
     */
    public void setDefaultPositiveItemLabelPosition(ItemLabelPosition position) {
        renderer0_.setDefaultPositiveItemLabelPosition(position);
    }

    /**
     * Sets the paint used for a series.
     *
     * @param series the series index.
     * @param paint  the paint ({@code null} permitted).
     */
    public void setSeriesPaint(int series, Paint paint) {
        renderer0_.setSeriesPaint(series, paint);
    }

    /**
     * Set the paint used to color data items as they are drawn.
     *
     * @param row    the row (or series) index (zero-based).
     * @param column the column (or category) index (zero-based).
     * @param paint  the paint.
     */
    public void setItemPaint(int row, int column, Paint paint) {
        renderer0_.setItemPaint(row, column, paint);
    }

    /**
     * Sets the paint used for a series fill and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series the series index (zero-based).
     * @param paint  the paint ({@code null} permitted).
     */
    public void setSeriesFillPaint(int series, Paint paint) {
        renderer0_.setSeriesFillPaint(series, paint);
    }

    /**
     * Sets the renderer for the primary dataset.
     * <p>
     * If the renderer is set to {@code null}, no data will be displayed.
     *
     * @param renderer the renderer ({@code null} permitted).
     */
    public void setRenderer(XYItemRenderer renderer) {
        plot_.setRenderer(renderer);
    }

    /**
     * Sets the renderer for the dataset with the specified index and sends a
     * change event to all registered listeners.  Note that each dataset should
     * have its own renderer, you should not use one renderer for multiple
     * datasets.
     *
     * @param index    the index (must be &gt;= 0).
     * @param renderer the renderer.
     */
    public void setRenderer(int index, XYItemRenderer renderer) {
        plot_.setRenderer(index, renderer);
    }

    /**
     * Returns the renderer with the specified index, or {@code null}.
     *
     * @param index the renderer index (must be &gt;= 0).
     * @return The renderer (possibly {@code null}).
     * @see #setRenderer(int, XYItemRenderer)
     */
    public XYItemRenderer getRenderer(int index) {
        return plot_.getRenderer(index);
    }

    /**
     * Returns the renderer for the primary dataset.
     *
     * @return The item renderer.
     * @see #setRenderer(XYItemRenderer)
     */
    public XYItemRenderer getRenderer() {
        return plot_.getRenderer();
    }

    /**
     * Sets a range axis and sends a {@link PlotChangeEvent} to all registered
     * listeners.
     *
     * @param axis the axis ({@code null} permitted).
     */
    public void addRangeAxis(ValueAxis axis) {
        plot_.addRangeAxis(axis);
    }

    /**
     * Adds an annotation and sends a {@link RendererChangeEvent} to all
     * registered listeners.  The annotation is added to the foreground
     * layer.
     *
     * <p>Annotations added directly to an {@link XYPlot} are drawn once for the entire plot,
     * while annotations added to an {@link XYItemRenderer} are drawn only when that renderer
     * is painted, and support {@link Layer} (background / foreground) placement.
     *
     * @param annotation the annotation.
     */
    public void addRendererAnnotation(@NonNull XYAnnotation annotation) {
        renderer0_.addAnnotation(annotation);
    }
}
