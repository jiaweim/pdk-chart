package pdk.chart.renderer.xy;

import pdk.chart.api.PublicCloneable;
import pdk.chart.api.RectangleEdge;
import pdk.chart.axis.ValueAxis;
import pdk.chart.data.xy.ScatterDataset;
import pdk.chart.data.xy.XYDataset;
import pdk.chart.data.xy.XYZDataset;
import pdk.chart.entity.EntityCollection;
import pdk.chart.event.RendererChangeEvent;
import pdk.chart.legend.LegendItem;
import pdk.chart.plot.CrosshairState;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.plot.PlotRenderingInfo;
import pdk.chart.plot.XYPlot;
import pdk.chart.renderer.PaintScale;
import pdk.chart.util.CloneUtils;
import pdk.chart.util.LineUtils;
import pdk.chart.util.SerialUtils;
import pdk.chart.util.ShapeUtils;

import java.awt.*;
import java.awt.geom.*;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A renderer that connects data points with lines and/or draws shapes at each
 * data point.  This renderer is designed for use with the {@link XYPlot}
 * class. A {@link ScatterDataset} can provide independent numeric colors
 * and sizes. In screen units a positive size scales the longer dimension of the original
 * marker, preserving its aspect ratio. The reference maximum includes
 * hidden series to keep sizes stable when visibility changes. It is
 * recomputed for each rendering. Axis units bypass normalization and
 * screen limits. BOTH_AXES may change the aspect ratio. Axis diameter
 * mapping measures the absolute distance from zero, including negative
 * values. Area and screen mappings require positive values. Opacity applies to markers only.
 */
public class XYLineAndShapeRenderer extends AbstractXYItemRenderer
        implements XYItemRenderer, Cloneable, PublicCloneable, Serializable {

    /**
     * For serialization.
     */
    private static final long serialVersionUID = -7435246895986425885L;

    /**
     * Optional Z mapping for filled point symbols.
     */
    private PaintScale paintScale;

    /**
     * Optional display settings; null retains defaults for older streams.
     */
    private PointSizeMode sizeMode;
    /**
     * Unit for mapped extents.
     */
    private PointSizeUnit sizeUnit = PointSizeUnit.SCREEN;
    /**
     * Whether Z supplies missing size columns.
     */
    private boolean useZForSize;

    /**
     * Creates a marker-only renderer with circular markers and Z sizing.
     * Screen sizing defaults to area, axis sizing to diameter.
     *
     * @param unit the initial unit
     * @return a new renderer
     */
    public static XYLineAndShapeRenderer forBubbles(PointSizeUnit unit) {
        var renderer = new XYLineAndShapeRenderer(false, true);
        renderer.setSizeUnit(unit);
        renderer.setUseZForSize(true);
        renderer.setSizeMode(unit == PointSizeUnit.SCREEN
                ? PointSizeMode.AREA : PointSizeMode.DIAMETER);
        renderer.setUseOutlinePaint(true);
        renderer.setAutoPopulateSeriesShape(false);
        renderer.setDefaultShape(new Ellipse2D.Double(-3, -3, 6, 6));
        renderer.setDefaultLegendShape(new Ellipse2D.Double(-4, -4, 8, 8));
        return renderer;
    }

    /**
     * Returns the mapped size unit.
     *
     * @return the unit, initially SCREEN
     */
    public PointSizeUnit getSizeUnit() {
        return sizeUnit;
    }

    /**
     * Changes the unit without changing the size mode or fixed override.
     *
     * @param unit the new unit
     * @throws NullPointerException if the unit is null
     */
    public void setSizeUnit(PointSizeUnit unit) {
        if (sizeUnit != Objects.requireNonNull(unit, "unit")) {
            sizeUnit = unit;
            fireChangeEvent();
        }
    }

    /**
     * Reports the Z fallback setting.
     *
     * @return whether Z supplies sizes when no size column exists
     */
    public boolean getUseZForSize() {
        return useZForSize;
    }

    /**
     * Enables Z sizing for XYZ datasets. An explicit size column takes precedence.
     *
     * @param enabled whether to use Z as a fallback
     */
    public void setUseZForSize(boolean enabled) {
        if (useZForSize != enabled) {
            useZForSize = enabled;
            fireChangeEvent();
        }
    }

    /**
     * Optional normalized maximum.
     */
    private Double maximumPointSize;
    /**
     * Minimum extent for positive sizes.
     */
    private double minimumPointSize;
    /**
     * Optional override of all size mappings.
     */
    private Double fixedPointSize;
    /**
     * Opacity factor for marker fills and outlines.
     */
    private Float pointOpacity;

    /**
     * Returns how a positive size maps to a marker extent.
     *
     * @return the size mode, AREA by default
     */
    public PointSizeMode getSizeMode() {
        return sizeMode == null ? PointSizeMode.AREA : sizeMode;
    }

    /**
     * Sets the mapping without changing any dataset values.
     *
     * @param mode the encoding for positive sizes
     * @throws NullPointerException if mode is null
     */
    public void setSizeMode(PointSizeMode mode) {
        if (Objects.requireNonNull(mode, "mode") != getSizeMode()) {
            sizeMode = mode;
            fireChangeEvent();
        }
    }

    /**
     * Returns the upper bound for screen-based size mapping.
     *
     * @return the largest extent in Java2D units, initially 20
     */
    public double getMaxPointSize() {
        return maximumPointSize == null ? 20 : maximumPointSize;
    }

    /**
     * Sets the maximum screen extent across all series. Axis units ignore it.
     *
     * @param size a positive finite value at least as large as the minimum
     * @throws IllegalArgumentException if size is invalid
     */
    public void setMaxPointSize(double size) {
        if (!Double.isFinite(size) || size <= 0 || size < minimumPointSize)
            throw new IllegalArgumentException("Invalid maximum point size.");
        if (size != getMaxPointSize()) {
            maximumPointSize = size;
            fireChangeEvent();
        }
    }

    /**
     * Returns the minimum size for positive observations.
     *
     * @return the size floor, initially zero
     */
    public double getMinPointSize() {return minimumPointSize;}

    /**
     * Applies a floor after mapping. Nonpositive values remain hidden.
     * A positive floor breaks proportionality for values below the floor.
     *
     * @param size a finite value from zero through the maximum
     * @throws IllegalArgumentException if size is invalid
     */
    public void setMinPointSize(double size) {
        if (!(size >= 0 && size <= getMaxPointSize()))
            throw new IllegalArgumentException("Invalid minimum point size.");
        if (minimumPointSize != size) {
            minimumPointSize = size;
            fireChangeEvent();
        }
    }

    /**
     * Returns the optional fixed marker extent.
     *
     * @return the size in Java2D units, or null for automatic sizing
     */
    public Double getPointSize() {return fixedPointSize;}

    /**
     * Overrides size mapping without removing the data column.
     *
     * @param size a positive finite extent, or null to resume automatic sizing
     * @throws IllegalArgumentException if size is invalid
     */
    public void setPointSize(Double size) {
        if (size != null && (!(size > 0) || !Double.isFinite(size)))
            throw new IllegalArgumentException("Invalid fixed point size.");
        if (!Objects.equals(size, fixedPointSize)) {
            fixedPointSize = size;
            fireChangeEvent();
        }
    }

    /**
     * Returns the opacity applied to markers only.
     *
     * @return the factor, initially 1
     */
    public float getPointOpacity() {return pointOpacity == null ? 1f : pointOpacity;}

    /**
     * Sets the opacity of marker fills and outlines, independent of lines
     * and labels. Existing alpha compositing is multiplied by this factor.
     *
     * @param opacity the opacity from 0 through 1
     * @throws IllegalArgumentException if opacity is invalid
     */
    public void setPointOpacity(float opacity) {
        if (!(opacity >= 0 && opacity <= 1))
            throw new IllegalArgumentException("Expected opacity in [0, 1].");
        if (opacity != getPointOpacity()) {
            pointOpacity = opacity;
            fireChangeEvent();
        }
    }

    /**
     * Tests whether a dataset supplies sizes to this renderer.
     *
     * @param data the current dataset
     * @return true if a size column is available
     */
    protected boolean hasSizes(XYDataset<?> data) {
        return data instanceof ScatterDataset<?> scatter && scatter.hasSizeValues()
                || useZForSize && data instanceof XYZDataset<?>;
    }

    /**
     * Reads an unscaled size for a dataset accepted by {@link #hasSizes}.
     *
     * @param data   the dataset
     * @param series the series index
     * @param item   the item index
     * @return the raw size
     */
    protected double sizeValue(XYDataset<?> data, int series, int item) {
        if (data instanceof ScatterDataset<?> scatter && scatter.hasSizeValues())
            return scatter.getSizeValue(series, item);
        return ((XYZDataset<?>) data).getZValue(series, item);
    }

    private double maximumSize(XYDataset<?> data) {
        double max = 0;
        for (int s = 0; s < data.getSeriesCount(); s++) {
            for (int i = 0; i < data.getItemCount(s); i++) {
                double v = sizeValue(data, s, i);
                if (v > max && Double.isFinite(v) && Double.isFinite(data.getXValue(s, i))
                        && Double.isFinite(data.getYValue(s, i))) max = v;
            }
        }
        return max;
    }

    /**
     * Converts a positive size to the long side of the marker bounds.
     *
     * @param value   raw value
     * @param maximum largest finite size across all series
     * @return the marker extent, or zero for a missing or nonpositive size
     */
    protected double calculatePointSize(double value, double maximum) {
        if (!(value > 0 && maximum > 0) || !Double.isFinite(value) || !Double.isFinite(maximum))
            return 0;
        double ratio = getSizeMode() == PointSizeMode.AREA
                ? Math.sqrt(value) / Math.sqrt(maximum) : value / maximum;
        return Math.max(minimumPointSize, getMaxPointSize() * Math.min(1, ratio));
    }

    /**
     * Creates an origin-centered marker before translation to the data point.
     *
     * @param data   the dataset
     * @param series the series index
     * @param item   the item index
     * @param state  rendering state with the per-dataset maximum
     * @return the marker, or null if suppressed
     */
    protected Shape getItemShape(XYDataset<?> data, int series, int item,
            XYItemRendererState state) {
        Shape base = getItemShape(series, item);
        double extent;
        if (fixedPointSize != null) {
            extent = fixedPointSize;
        } else if (hasSizes(data) && sizeUnit == PointSizeUnit.SCREEN) {
            double max = state instanceof State s && !Double.isNaN(s.maximum)
                    ? s.maximum : maximumSize(data);
            extent = calculatePointSize(sizeValue(data, series, item), max);
            if (!(extent > 0)) return null;
        } else {
            return base;
        }
        return scaleMarker(base, extent, extent);
    }

    private static Shape scaleMarker(Shape base, double w, double h) {
        Rectangle2D bounds = base.getBounds2D();
        double length = Math.max(bounds.getWidth(), bounds.getHeight());
        if (!(length > 0)) return null;
        double width = w * (bounds.getWidth() / length);
        double height = h * (bounds.getHeight() / length);
        if (base instanceof Ellipse2D)
            return new Ellipse2D.Double(-width / 2, -height / 2, width, height);
        if (base instanceof Rectangle2D)
            return new Rectangle2D.Double(-width / 2, -height / 2, width, height);
        AffineTransform transform = AffineTransform.getScaleInstance(w / length, h / length);
        transform.translate(-bounds.getCenterX(), -bounds.getCenterY());
        return transform.createTransformedShape(base);
    }

    // Preserve exact extents in hit areas instead of converting ellipses to paths.
    private static Shape translateMarker(Shape shape, double x, double y) {
        if (shape instanceof Ellipse2D e)
            return new Ellipse2D.Double(x + e.getX(), y + e.getY(), e.getWidth(), e.getHeight());
        if (shape instanceof Rectangle2D r)
            return new Rectangle2D.Double(x + r.getX(), y + r.getY(), r.getWidth(), r.getHeight());
        return ShapeUtils.createTranslatedShape(shape, x, y);
    }

    private void paintMarker(Graphics2D g, Shape shape, XYDataset<?> dataset, int series, int item) {
        float opacity = getPointOpacity();
        if (opacity == 0) return;
        Composite saved = g.getComposite();
        try {
            if (opacity < 1) {
                g.setComposite(saved instanceof AlphaComposite a
                        ? a.derive(a.getAlpha() * opacity) : AlphaComposite.SrcOver.derive(opacity));
            }
            if (getItemShapeFilled(series, item)) {
                g.setPaint(getShapePaint(dataset, series, item));
                g.fill(shape);
            }
            if (drawOutlines) {
                g.setPaint(getUseOutlinePaint() ? getItemOutlinePaint(series, item)
                        : getItemPaint(series, item));
                g.setStroke(getItemOutlineStroke(series, item));
                g.draw(shape);
            }
        } finally {
            if (opacity < 1) g.setComposite(saved);
        }
    }


    /**
     * Returns the optional scale for finite Z values.
     *
     * @return the scale, or null for ordinary series coloring
     */
    public PaintScale getPaintScale() {
        return paintScale;
    }

    /**
     * Sets the color mapping for filled shapes in XYZ datasets. Lines,
     * outlines and ordinary XY datasets retain their existing paints.
     * Nonfinite Z values use the usual fill or item paint. The scale should
     * be serializable for persistence and implement {@link PublicCloneable}
     * for independent copies if mutable. For a scatter chart with a color
     * bar use {@link pdk.chart.ScatterChart#setPaintScale(PaintScale)}.
     *
     * @param scale the mapping, or null to disable Z coloring
     */
    public void setPaintScale(PaintScale scale) {
        if (paintScale != scale) {
            paintScale = scale;
            fireChangeEvent();
        }
    }

    /**
     * Resolves the fill of an individual marker without changing series paint.
     *
     * @param dataset the dataset being drawn
     * @param series  the zero-based series index
     * @param item    the zero-based item index
     * @return the marker fill
     */
    protected Paint getShapePaint(XYDataset<?> dataset, int series, int item) {
        if (paintScale != null && dataset instanceof XYZDataset<?> xyz) {
            double z = xyz instanceof ScatterDataset<?> scatter
                    ? scatter.getColorValue(series, item) : xyz.getZValue(series, item);
            if (Double.isFinite(z)) return paintScale.getPaint(z);
        }
        return useFillPaint ? getItemFillPaint(series, item) : getItemPaint(series, item);
    }

    /**
     * A table of flags that control (per series) whether lines are
     * visible.
     */
    private Map<Integer, Boolean> seriesLinesVisibleMap;

    /**
     * The default value returned by the getLinesVisible() method.
     */
    private boolean defaultLinesVisible;

    /**
     * The shape that is used to represent a line in the legend.
     */
    private transient Shape legendLine;

    /**
     * A table of flags that control (per series) whether shapes are
     * visible.
     */
    private Map<Integer, Boolean> seriesShapesVisibleMap;

    /**
     * The default value returned by the getShapeVisible() method.
     */
    private boolean defaultShapesVisible;

    /**
     * A table of flags that control (per series) whether shapes are
     * filled.
     */
    private Map<Integer, Boolean> seriesShapesFilledMap;

    /**
     * The default value returned by the getShapeFilled() method.
     */
    private boolean defaultShapesFilled;

    /**
     * A flag that controls whether outlines are drawn for shapes.
     */
    private boolean drawOutlines;

    /**
     * A flag that controls whether the fill paint is used for filling
     * shapes.
     */
    private boolean useFillPaint;

    /**
     * A flag that controls whether the outline paint is used for drawing shape
     * outlines.
     */
    private boolean useOutlinePaint;

    /**
     * A flag that controls whether each series is drawn as a single
     * path.
     */
    private boolean drawSeriesLineAsPath;

    /**
     * Creates a new renderer with both lines and shapes visible.
     */
    public XYLineAndShapeRenderer() {
        this(true, true);
    }

    /**
     * Creates a new renderer.
     *
     * @param lines  lines visible?
     * @param shapes shapes visible?
     */
    public XYLineAndShapeRenderer(boolean lines, boolean shapes) {
        this.seriesLinesVisibleMap = new HashMap<>();
        this.defaultLinesVisible = lines;
        this.legendLine = new Line2D.Double(-7.0, 0.0, 7.0, 0.0);

        this.seriesShapesVisibleMap = new HashMap<>();
        this.defaultShapesVisible = shapes;

        this.useFillPaint = false;     // use item paint for fills by default
        this.seriesShapesFilledMap = new HashMap<>();
        this.defaultShapesFilled = true;

        this.drawOutlines = true;
        this.useOutlinePaint = false;  // use item paint for outlines by
        // default, not outline paint

        this.drawSeriesLineAsPath = false;
    }

    /**
     * Returns a flag that controls whether each series is drawn as a
     * single path.  The default value is {@code false}.
     *
     * @return A boolean.
     * @see #setDrawSeriesLineAsPath(boolean)
     */
    public boolean getDrawSeriesLineAsPath() {
        return this.drawSeriesLineAsPath;
    }

    /**
     * Sets the flag that controls whether each series is drawn as a
     * single path and sends a {@link RendererChangeEvent} to all registered
     * listeners.
     *
     * @param flag the flag.
     * @see #getDrawSeriesLineAsPath()
     */
    public void setDrawSeriesLineAsPath(boolean flag) {
        if (this.drawSeriesLineAsPath != flag) {
            this.drawSeriesLineAsPath = flag;
            fireChangeEvent();
        }
    }

    /**
     * Sets the flag that controls whether each series is drawn as a
     * single path and sends a {@link RendererChangeEvent} to all registered
     * listeners.
     *
     * @param flag the flag.
     * @return this renderer
     * @see #getDrawSeriesLineAsPath()
     */
    public XYLineAndShapeRenderer withDrawSeriesLineAsPath(boolean flag) {
        if (this.drawSeriesLineAsPath != flag) {
            this.drawSeriesLineAsPath = flag;
            fireChangeEvent();
        }
        return this;
    }


    /**
     * Returns the number of passes through the data that the renderer requires
     * in order to draw the chart.  Most charts will require a single pass, but
     * some require two passes.
     *
     * @return The pass count.
     */
    @Override
    public int getPassCount() {
        return 2;
    }

    // LINES VISIBLE

    /**
     * Returns the flag used to control whether the shape for an item is
     * visible.
     *
     * @param series the series index (zero-based).
     * @param item   the item index (zero-based).
     * @return A boolean.
     */
    public boolean getItemLineVisible(int series, int item) {
        Boolean flag = getSeriesLinesVisible(series);
        if (flag != null) {
            return flag;
        }
        return this.defaultLinesVisible;
    }

    /**
     * Returns the flag used to control whether the lines for a series
     * are visible.
     *
     * @param series the series index (zero-based).
     * @return The flag (possibly {@code null}).
     * @see #setSeriesLinesVisible(int, Boolean)
     */
    public Boolean getSeriesLinesVisible(int series) {
        return this.seriesLinesVisibleMap.get(series);
    }

    /**
     * Sets the 'lines visible' flag for a series and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series the series index (zero-based).
     * @param flag   the flag ({@code null} permitted).
     * @see #getSeriesLinesVisible(int)
     */
    public void setSeriesLinesVisible(int series, Boolean flag) {
        this.seriesLinesVisibleMap.put(series, flag);
        fireChangeEvent();
    }

    /**
     * Sets the 'lines visible' flag for a series and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series  the series index (zero-based).
     * @param visible the flag.
     * @see #getSeriesLinesVisible(int)
     */
    public void setSeriesLinesVisible(int series, boolean visible) {
        setSeriesLinesVisible(series, Boolean.valueOf(visible));
    }

    /**
     * Returns the default 'lines visible' attribute.
     *
     * @return The default flag.
     * @see #setDefaultLinesVisible(boolean)
     */
    public boolean getDefaultLinesVisible() {
        return this.defaultLinesVisible;
    }

    /**
     * Sets the default 'lines visible' flag and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param flag the flag.
     * @see #getDefaultLinesVisible()
     */
    public void setDefaultLinesVisible(boolean flag) {
        this.defaultLinesVisible = flag;
        fireChangeEvent();
    }

    /**
     * Sets the default 'lines visible' flag and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param flag the flag.
     * @return this renderer
     * @see #getDefaultLinesVisible()
     */
    public XYLineAndShapeRenderer withDefaultLinesVisible(boolean flag) {
        this.defaultLinesVisible = flag;
        fireChangeEvent();
        return this;
    }

    /**
     * Returns the shape used to represent a line in the legend.
     *
     * @return The legend line (never {@code null}).
     * @see #setLegendLine(Shape)
     */
    public Shape getLegendLine() {
        return this.legendLine;
    }

    /**
     * Sets the shape used as a line in each legend item and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param line the line ({@code null} not permitted).
     * @see #getLegendLine()
     */
    public void setLegendLine(Shape line) {
        Objects.requireNonNull(line, "line");
        this.legendLine = line;
        fireChangeEvent();
    }

    // SHAPES VISIBLE

    /**
     * Returns the flag used to control whether the shape for an item is
     * visible.
     * <p>
     * The default implementation passes control to the
     * {@code getSeriesShapesVisible()} method. You can override this method
     * if you require different behaviour.
     *
     * @param series the series index (zero-based).
     * @param item   the item index (zero-based).
     * @return A boolean.
     */
    public boolean getItemShapeVisible(int series, int item) {
        Boolean flag = getSeriesShapesVisible(series);
        if (flag != null) {
            return flag;
        }
        return this.defaultShapesVisible;
    }

    /**
     * Returns the flag used to control whether the shapes for a series
     * are visible.
     *
     * @param series the series index (zero-based).
     * @return A boolean.
     * @see #setSeriesShapesVisible(int, Boolean)
     */
    public Boolean getSeriesShapesVisible(int series) {
        return this.seriesShapesVisibleMap.get(series);
    }

    /**
     * Sets the 'shapes visible' flag for a series and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series  the series index (zero-based).
     * @param visible the flag.
     * @see #getSeriesShapesVisible(int)
     */
    public void setSeriesShapesVisible(int series, boolean visible) {
        setSeriesShapesVisible(series, Boolean.valueOf(visible));
    }

    /**
     * Sets the 'shapes visible' flag for a series and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series  the series index (zero-based).
     * @param visible the flag.
     * @return this renderer
     * @see #getSeriesShapesVisible(int)
     */
    public XYLineAndShapeRenderer withSeriesShapesVisible(int series, boolean visible) {
        setSeriesShapesVisible(series, Boolean.valueOf(visible));
        return this;
    }

    /**
     * Sets the 'shapes visible' flag for a series and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series the series index (zero-based).
     * @param flag   the flag.
     * @see #getSeriesShapesVisible(int)
     */
    public void setSeriesShapesVisible(int series, Boolean flag) {
        this.seriesShapesVisibleMap.put(series, flag);
        fireChangeEvent();
    }

    /**
     * Returns the default 'shape visible' attribute.
     *
     * @return The default flag.
     * @see #setDefaultShapesVisible(boolean)
     */
    public boolean getDefaultShapesVisible() {
        return this.defaultShapesVisible;
    }

    /**
     * Sets the default 'shapes visible' flag and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param flag the flag.
     * @see #getDefaultShapesVisible()
     */
    public void setDefaultShapesVisible(boolean flag) {
        this.defaultShapesVisible = flag;
        fireChangeEvent();
    }

    /**
     * Sets the default 'shapes visible' flag and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param flag the flag.
     * @return this renderer
     * @see #getDefaultShapesVisible()
     */
    public XYLineAndShapeRenderer withDefaultShapesVisible(boolean flag) {
        this.defaultShapesVisible = flag;
        fireChangeEvent();
        return this;
    }

    // SHAPES FILLED

    /**
     * Returns the flag used to control whether the shape for an item
     * is filled.
     * <p>
     * The default implementation passes control to the
     * {@code getSeriesShapesFilled} method. You can override this method
     * if you require different behaviour.
     *
     * @param series the series index (zero-based).
     * @param item   the item index (zero-based).
     * @return A boolean.
     */
    public boolean getItemShapeFilled(int series, int item) {
        Boolean flag = getSeriesShapesFilled(series);
        if (flag != null) {
            return flag;
        }
        return this.defaultShapesFilled;
    }

    /**
     * Returns the flag used to control whether the shapes for a series
     * are filled.
     *
     * @param series the series index (zero-based).
     * @return A boolean.
     * @see #setSeriesShapesFilled(int, Boolean)
     */
    public Boolean getSeriesShapesFilled(int series) {
        return this.seriesShapesFilledMap.get(series);
    }

    /**
     * Sets the 'shapes filled' flag for a series and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series the series index (zero-based).
     * @param flag   the flag.
     * @see #getSeriesShapesFilled(int)
     */
    public void setSeriesShapesFilled(int series, boolean flag) {
        setSeriesShapesFilled(series, Boolean.valueOf(flag));
    }

    /**
     * Sets the 'shapes filled' flag for a series and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series the series index (zero-based).
     * @param flag   the flag.
     * @return this renderer
     * @see #getSeriesShapesFilled(int)
     */
    public XYLineAndShapeRenderer withSeriesShapesFilled(int series, boolean flag) {
        setSeriesShapesFilled(series, Boolean.valueOf(flag));
        return this;
    }

    /**
     * Sets the 'shapes filled' flag for a series and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series the series index (zero-based).
     * @param flag   the flag.
     * @see #getSeriesShapesFilled(int)
     */
    public void setSeriesShapesFilled(int series, Boolean flag) {
        this.seriesShapesFilledMap.put(series, flag);
        fireChangeEvent();
    }

    /**
     * Returns the default 'shape filled' attribute.
     *
     * @return The default flag.
     * @see #setDefaultShapesFilled(boolean)
     */
    public boolean getDefaultShapesFilled() {
        return this.defaultShapesFilled;
    }

    /**
     * Sets the default 'shapes filled' flag and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param flag the flag.
     * @see #getDefaultShapesFilled()
     */
    public void setDefaultShapesFilled(boolean flag) {
        this.defaultShapesFilled = flag;
        fireChangeEvent();
    }

    /**
     * Sets the default 'shapes filled' flag and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param flag the flag.
     * @return this renderer
     * @see #getDefaultShapesFilled()
     */
    public XYLineAndShapeRenderer withDefaultShapesFilled(boolean flag) {
        this.defaultShapesFilled = flag;
        fireChangeEvent();
        return this;
    }

    /**
     * Returns {@code true} if outlines should be drawn for shapes, and
     * {@code false} otherwise.
     *
     * @return A boolean.
     * @see #setDrawOutlines(boolean)
     */
    public boolean getDrawOutlines() {
        return this.drawOutlines;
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
     * @see #getDrawOutlines()
     */
    public void setDrawOutlines(boolean flag) {
        this.drawOutlines = flag;
        fireChangeEvent();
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
     * @return this renderer
     * @see #getDrawOutlines()
     */
    public XYLineAndShapeRenderer withDrawOutlines(boolean flag) {
        this.drawOutlines = flag;
        fireChangeEvent();
        return this;
    }

    /**
     * Returns {@code true} if the renderer should use the fill paint
     * setting to fill shapes, and {@code false} if it should just
     * use the regular paint.
     * <p>
     * Refer to {@code XYLineAndShapeRendererDemo2.java} to see the
     * effect of this flag.
     *
     * @return A boolean.
     * @see #setUseFillPaint(boolean)
     * @see #getUseOutlinePaint()
     */
    public boolean getUseFillPaint() {
        return this.useFillPaint;
    }

    /**
     * Sets the flag that controls whether the fill paint is used to fill
     * shapes, and sends a {@link RendererChangeEvent} to all
     * registered listeners.
     *
     * @param flag the flag.
     * @see #getUseFillPaint()
     */
    public void setUseFillPaint(boolean flag) {
        this.useFillPaint = flag;
        fireChangeEvent();
    }

    /**
     * Sets the flag that controls whether the fill paint is used to fill
     * shapes, and sends a {@link RendererChangeEvent} to all
     * registered listeners.
     *
     * @param flag the flag.
     * @return this renderer
     * @see #getUseFillPaint()
     */
    public XYLineAndShapeRenderer withUseFillPaint(boolean flag) {
        this.useFillPaint = flag;
        fireChangeEvent();
        return this;
    }

    /**
     * Returns {@code true} if the renderer should use the outline paint
     * setting to draw shape outlines, and {@code false} if it should just
     * use the regular paint.
     *
     * @return A boolean.
     * @see #setUseOutlinePaint(boolean)
     * @see #getUseFillPaint()
     */
    public boolean getUseOutlinePaint() {
        return this.useOutlinePaint;
    }

    /**
     * Sets the flag that controls whether the outline paint is used to draw
     * shape outlines, and sends a {@link RendererChangeEvent} to all
     * registered listeners.
     * <p>
     * Refer to {@code XYLineAndShapeRendererDemo2.java} to see the
     * effect of this flag.
     *
     * @param flag the flag.
     * @see #getUseOutlinePaint()
     */
    public void setUseOutlinePaint(boolean flag) {
        this.useOutlinePaint = flag;
        fireChangeEvent();
    }

    /**
     * Sets the flag that controls whether the outline paint is used to draw
     * shape outlines, and sends a {@link RendererChangeEvent} to all
     * registered listeners.
     *
     * @param flag the flag.
     * @return this renderer
     * @see #getUseOutlinePaint()
     */
    public XYLineAndShapeRenderer withUseOutlinePaint(boolean flag) {
        this.useOutlinePaint = flag;
        fireChangeEvent();
        return this;
    }

    /**
     * Records the state for the renderer.  This is used to preserve state
     * information between calls to the drawItem() method for a single chart
     * drawing.
     */
    public static class State extends XYItemRendererState {

        /**
         * The path for the current series.
         */
        public GeneralPath seriesPath;
        private double maximum = Double.NaN;

        /**
         * A flag that indicates if the last (x, y) point was 'good'
         * (non-null).
         */
        private boolean lastPointGood;

        /**
         * Creates a new state instance.
         *
         * @param info the plot rendering info.
         */
        public State(PlotRenderingInfo info) {
            super(info);
            this.seriesPath = new GeneralPath();
        }

        /**
         * Returns a flag that indicates if the last point drawn (in the
         * current series) was 'good' (non-null).
         *
         * @return A boolean.
         */
        public boolean isLastPointGood() {
            return this.lastPointGood;
        }

        /**
         * Sets a flag that indicates if the last point drawn (in the current
         * series) was 'good' (non-null).
         *
         * @param good the flag.
         */
        public void setLastPointGood(boolean good) {
            this.lastPointGood = good;
        }

        /**
         * This method is called by the {@link XYPlot} at the start of each
         * series pass.  We reset the state for the current series.
         *
         * @param dataset   the dataset.
         * @param series    the series index.
         * @param firstItem the first item index for this pass.
         * @param lastItem  the last item index for this pass.
         * @param pass      the current pass index.
         * @param passCount the number of passes.
         */
        @Override
        public void startSeriesPass(XYDataset dataset, int series,
                int firstItem, int lastItem, int pass, int passCount) {
            this.seriesPath.reset();
            this.lastPointGood = false;
            super.startSeriesPass(dataset, series, firstItem, lastItem, pass,
                    passCount);
        }

    }

    /**
     * Initialises the renderer.
     * <p>
     * This method will be called before the first item is rendered, giving the
     * renderer an opportunity to initialise any state information it wants to
     * maintain.  The renderer can do nothing if it chooses.
     *
     * @param g2       the graphics device.
     * @param dataArea the area inside the axes.
     * @param plot     the plot.
     * @param data     the data.
     * @param info     an optional info collection object to return data back to
     *                 the caller.
     * @return The renderer state.
     */
    @Override
    public XYItemRendererState initialise(Graphics2D g2, Rectangle2D dataArea,
            XYPlot plot, XYDataset data, PlotRenderingInfo info) {
        State state = new State(info);
        if (hasSizes(data) && sizeUnit == PointSizeUnit.SCREEN && fixedPointSize == null)
            state.maximum = maximumSize(data);
        return state;
    }

    /**
     * Draws the visual representation of a single data item.
     *
     * @param g2             the graphics device.
     * @param state          the renderer state.
     * @param dataArea       the area within which the data is being drawn.
     * @param info           collects information about the drawing.
     * @param plot           the plot (can be used to obtain standard color
     *                       information etc).
     * @param domainAxis     the domain axis.
     * @param rangeAxis      the range axis.
     * @param dataset        the dataset.
     * @param series         the series index (zero-based).
     * @param item           the item index (zero-based).
     * @param crosshairState crosshair information for the plot
     *                       ({@code null} permitted).
     * @param pass           the pass index.
     */
    @Override
    public void drawItem(Graphics2D g2, XYItemRendererState state,
            Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
            ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
            int series, int item, CrosshairState crosshairState, int pass) {

        // do nothing if item is not visible
        if (!getItemVisible(series, item)) {
            return;
        }

        // first pass draws the background (lines, for instance)
        if (isLinePass(pass)) {
            if (getItemLineVisible(series, item)) {
                if (this.drawSeriesLineAsPath) {
                    drawPrimaryLineAsPath(state, g2, plot, dataset, pass,
                            series, item, domainAxis, rangeAxis, dataArea);
                } else {
                    drawPrimaryLine(state, g2, plot, dataset, pass, series,
                            item, domainAxis, rangeAxis, dataArea);
                }
            }
        }
        // second pass adds shapes where the items are ..
        else if (isItemPass(pass)) {

            // setup for collecting optional entity info...
            EntityCollection entities = null;
            if (info != null && info.getOwner() != null) {
                entities = info.getOwner().getEntityCollection();
            }

            if (hasSizes(dataset) || fixedPointSize != null) {
                drawMarkers(g2, plot, dataset, pass, series, item, domainAxis, dataArea,
                        rangeAxis, crosshairState, entities, state);
            } else {
                drawSecondaryPass(g2, plot, dataset, pass, series, item,
                        domainAxis, dataArea, rangeAxis, crosshairState, entities);
            }
        }
    }

    /**
     * Returns {@code true} if the specified pass is the one for drawing
     * lines.
     *
     * @param pass the pass.
     * @return A boolean.
     */
    protected boolean isLinePass(int pass) {
        return pass == 0;
    }

    /**
     * Returns {@code true} if the specified pass is the one for drawing
     * items.
     *
     * @param pass the pass.
     * @return A boolean.
     */
    protected boolean isItemPass(int pass) {
        return pass == 1;
    }

    /**
     * Draws the item (first pass). This method draws the lines
     * connecting the items.
     *
     * @param g2         the graphics device.
     * @param state      the renderer state.
     * @param dataArea   the area within which the data is being drawn.
     * @param plot       the plot (can be used to obtain standard color
     *                   information etc).
     * @param domainAxis the domain axis.
     * @param rangeAxis  the range axis.
     * @param dataset    the dataset.
     * @param pass       the pass.
     * @param series     the series index (zero-based).
     * @param item       the item index (zero-based).
     */
    protected void drawPrimaryLine(XYItemRendererState state,
            Graphics2D g2,
            XYPlot plot,
            XYDataset dataset,
            int pass,
            int series,
            int item,
            ValueAxis domainAxis,
            ValueAxis rangeAxis,
            Rectangle2D dataArea) {
        if (item == 0) {
            return;
        }

        // get the data point...
        double x1 = dataset.getXValue(series, item);
        double y1 = dataset.getYValue(series, item);
        if (!Double.isFinite(y1) || !Double.isFinite(x1)) {
            return;
        }

        double x0 = dataset.getXValue(series, item - 1);
        double y0 = dataset.getYValue(series, item - 1);
        if (Double.isNaN(y0) || Double.isNaN(x0)) {
            return;
        }

        RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();

        double transX0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);
        double transY0 = rangeAxis.valueToJava2D(y0, dataArea, yAxisLocation);

        double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
        double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);

        // only draw if we have good values
        if (Double.isNaN(transX0) || Double.isNaN(transY0)
                || Double.isNaN(transX1) || Double.isNaN(transY1)) {
            return;
        }

        PlotOrientation orientation = plot.getOrientation();
        boolean visible;
        if (orientation == PlotOrientation.HORIZONTAL) {
            state.workingLine.setLine(transY0, transX0, transY1, transX1);
        } else if (orientation == PlotOrientation.VERTICAL) {
            state.workingLine.setLine(transX0, transY0, transX1, transY1);
        }
        visible = LineUtils.clipLine(state.workingLine, dataArea);
        if (visible) {
            drawFirstPassShape(g2, pass, series, item, state.workingLine);
        }
    }

    /**
     * Draws the first pass shape.
     *
     * @param g2     the graphics device.
     * @param pass   the pass.
     * @param series the series index.
     * @param item   the item index.
     * @param shape  the shape.
     */
    protected void drawFirstPassShape(Graphics2D g2, int pass, int series,
            int item, Shape shape) {
        g2.setStroke(getItemStroke(series, item));
        g2.setPaint(getItemPaint(series, item));
        g2.draw(shape);
    }

    /**
     * Draws the item (first pass). This method draws the lines
     * connecting the items. Instead of drawing separate lines,
     * a {@code GeneralPath} is constructed and drawn at the end of
     * the series painting.
     *
     * @param g2         the graphics device.
     * @param state      the renderer state.
     * @param plot       the plot (can be used to obtain standard color information
     *                   etc).
     * @param dataset    the dataset.
     * @param pass       the pass.
     * @param series     the series index (zero-based).
     * @param item       the item index (zero-based).
     * @param domainAxis the domain axis.
     * @param rangeAxis  the range axis.
     * @param dataArea   the area within which the data is being drawn.
     */
    protected void drawPrimaryLineAsPath(XYItemRendererState state,
            Graphics2D g2, XYPlot plot, XYDataset dataset, int pass,
            int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis,
            Rectangle2D dataArea) {

        RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();

        // get the data point...
        double x1 = dataset.getXValue(series, item);
        double y1 = dataset.getYValue(series, item);
        double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
        double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);

        State s = (State) state;
        // update path to reflect latest point
        if (!Double.isNaN(transX1) && !Double.isNaN(transY1)) {
            float x = (float) transX1;
            float y = (float) transY1;
            PlotOrientation orientation = plot.getOrientation();
            if (orientation == PlotOrientation.HORIZONTAL) {
                x = (float) transY1;
                y = (float) transX1;
            }
            if (s.isLastPointGood()) {
                s.seriesPath.lineTo(x, y);
            } else {
                s.seriesPath.moveTo(x, y);
            }
            s.setLastPointGood(true);
        } else {
            s.setLastPointGood(false);
        }
        // if this is the last item, draw the path ...
        if (item == s.getLastItemIndex()) {
            // draw path
            drawFirstPassShape(g2, pass, series, item, s.seriesPath);
        }
    }

    /**
     * Draws the item shapes and adds chart entities (second pass). This method
     * draws the shapes which mark the item positions. If {@code entities}
     * is not {@code null} it will be populated with entity information
     * for points that fall within the data area.
     *
     * @param g2             the graphics device.
     * @param plot           the plot (can be used to obtain standard color
     *                       information etc).
     * @param domainAxis     the domain axis.
     * @param dataArea       the area within which the data is being drawn.
     * @param rangeAxis      the range axis.
     * @param dataset        the dataset.
     * @param pass           the pass.
     * @param series         the series index (zero-based).
     * @param item           the item index (zero-based).
     * @param crosshairState the crosshair state.
     * @param entities       the entity collection.
     */
    protected void drawSecondaryPass(Graphics2D g2, XYPlot plot,
            XYDataset dataset, int pass, int series, int item,
            ValueAxis domainAxis, Rectangle2D dataArea, ValueAxis rangeAxis,
            CrosshairState crosshairState, EntityCollection entities) {
        drawMarkers(g2, plot, dataset, pass, series, item, domainAxis, dataArea,
                rangeAxis, crosshairState, entities, null);
    }

    /**
     * Resolves the marker using the current axes for axis-based sizes.
     *
     * @param dataset source observations
     * @param series  series index
     * @param item    item index
     * @param state   renderer state, possibly null for a legacy pass
     * @param plot    owning plot
     * @param domain  domain axis
     * @param range   range axis
     * @param area    plotting area
     * @return the untranslated marker or null to skip the observation
     */
    protected Shape createMarker(XYDataset<?> dataset, int series, int item,
            XYItemRendererState state, XYPlot<?> plot, ValueAxis domain, ValueAxis range,
            Rectangle2D area) {
        if (getPointSize() != null || sizeUnit == PointSizeUnit.SCREEN || !hasSizes(dataset))
            return getItemShape(dataset, series, item, state);

        double value = sizeValue(dataset, series, item);
        if (value == 0 || !Double.isFinite(value)) return null;
        if (getSizeMode() == PointSizeMode.AREA) {
            if (value <= 0) return null;
            value = Math.sqrt(value);
        }
        double w = sizeUnit == PointSizeUnit.RANGE_AXIS ? 0
                : extent(domain, area, plot.getDomainAxisEdge(), value);
        double h = sizeUnit == PointSizeUnit.DOMAIN_AXIS ? 0
                : extent(range, area, plot.getRangeAxisEdge(), value);
        if (sizeUnit == PointSizeUnit.DOMAIN_AXIS) h = w;
        if (sizeUnit == PointSizeUnit.RANGE_AXIS) w = h;
        if (!Double.isFinite(w) || !Double.isFinite(h)) return null;
        if (plot.getOrientation() == PlotOrientation.HORIZONTAL)
            return scaleMarker(getItemShape(series, item), h, w);
        return scaleMarker(getItemShape(series, item), w, h);
    }

    private static double extent(ValueAxis axis, Rectangle2D area, RectangleEdge edge, double z) {
        return Math.abs(axis.valueToJava2D(z, area, edge) - axis.valueToJava2D(0, area, edge));
    }

    private void drawMarkers(Graphics2D g2, XYPlot plot, XYDataset dataset, int pass,
            int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, ValueAxis rangeAxis,
            CrosshairState crosshairState, EntityCollection entities, XYItemRendererState state) {

        Shape entityArea = null;

        // get the data point...
        double x1 = dataset.getXValue(series, item);
        double y1 = dataset.getYValue(series, item);
        if (Double.isNaN(y1) || Double.isNaN(x1)) {
            return;
        }

        PlotOrientation orientation = plot.getOrientation();
        RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
        double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
        double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);

        if (getItemShapeVisible(series, item)) {
            Shape shape = createMarker(dataset, series, item, state, plot, domainAxis, rangeAxis, dataArea);
            if (shape == null) return;
            if (orientation == PlotOrientation.HORIZONTAL) {
                shape = translateMarker(shape, transY1,
                        transX1);
            } else if (orientation == PlotOrientation.VERTICAL) {
                shape = translateMarker(shape, transX1,
                        transY1);
            }
            entityArea = shape;
            if (shape.intersects(dataArea)) paintMarker(g2, shape, dataset, series, item);
        }

        double xx = transX1;
        double yy = transY1;
        if (orientation == PlotOrientation.HORIZONTAL) {
            xx = transY1;
            yy = transX1;
        }

        // draw the item label if there is one...
        if (isItemLabelVisible(series, item)) {
            drawItemLabel(g2, orientation, dataset, series, item, xx, yy,
                    (y1 < 0.0));
        }

        int datasetIndex = plot.indexOf(dataset);
        updateCrosshairValues(crosshairState, x1, y1, datasetIndex,
                transX1, transY1, orientation);

        // add an entity for the item, but only if it falls within the data
        // area...
        if (entities != null && (ShapeUtils.isPointInRect(dataArea, xx, yy)
                || (hasSizes(dataset) && entityArea != null && entityArea.intersects(dataArea)))) {
            addEntity(entities, entityArea, dataset, series, item, xx, yy);
        }
    }


    /**
     * Returns a legend item for the specified series.
     *
     * @param datasetIndex the dataset index (zero-based).
     * @param series       the series index (zero-based).
     * @return A legend item for the series (possibly {@code null}).
     */
    @Override
    public LegendItem getLegendItem(int datasetIndex, int series) {
        XYPlot plot = getPlot();
        if (plot == null) {
            return null;
        }

        XYDataset dataset = plot.getDataset(datasetIndex);
        if (dataset == null) {
            return null;
        }

        if (!getItemVisible(series, 0)) {
            return null;
        }
        String label = getLegendItemLabelGenerator().generateLabel(dataset,
                series);
        String description = label;
        String toolTipText = null;
        if (getLegendItemToolTipGenerator() != null) {
            toolTipText = getLegendItemToolTipGenerator().generateLabel(
                    dataset, series);
        }
        String urlText = null;
        if (getLegendItemURLGenerator() != null) {
            urlText = getLegendItemURLGenerator().generateLabel(dataset,
                    series);
        }
        boolean shapeIsVisible = getItemShapeVisible(series, 0);
        Shape shape = lookupLegendShape(series);
        boolean shapeIsFilled = getItemShapeFilled(series, 0);
        Paint fillPaint = (this.useFillPaint ? lookupSeriesFillPaint(series)
                : lookupSeriesPaint(series));
        boolean shapeOutlineVisible = this.drawOutlines;
        Paint outlinePaint = (this.useOutlinePaint ? lookupSeriesOutlinePaint(
                series) : lookupSeriesPaint(series));
        Stroke outlineStroke = lookupSeriesOutlineStroke(series);
        boolean lineVisible = getItemLineVisible(series, 0);
        Stroke lineStroke = lookupSeriesStroke(series);
        Paint linePaint = lookupSeriesPaint(series);
        LegendItem result = new LegendItem(label, description, toolTipText,
                urlText, shapeIsVisible, shape, shapeIsFilled, fillPaint,
                shapeOutlineVisible, outlinePaint, outlineStroke, lineVisible,
                this.legendLine, lineStroke, linePaint);
        result.setLabelFont(lookupLegendTextFont(series));
        Paint labelPaint = lookupLegendTextPaint(series);
        if (labelPaint != null) {
            result.setLabelPaint(labelPaint);
        }
        result.setSeriesKey(dataset.getSeriesKey(series));
        result.setSeriesIndex(series);
        result.setDataset(dataset);
        result.setDatasetIndex(datasetIndex);

        return result;
    }

    /**
     * Returns a clone of the renderer.
     *
     * @return A clone.
     * @throws CloneNotSupportedException if the clone cannot be created.
     */
    @Override
    public Object clone() throws CloneNotSupportedException {
        XYLineAndShapeRenderer clone = (XYLineAndShapeRenderer) super.clone();
        if (paintScale instanceof PublicCloneable copyable) {
            clone.paintScale = (PaintScale) copyable.clone();
        }
        clone.seriesLinesVisibleMap = new HashMap<>(this.seriesLinesVisibleMap);
        clone.legendLine = CloneUtils.clone(this.legendLine);
        clone.seriesShapesVisibleMap = new HashMap<>(this.seriesShapesVisibleMap);
        clone.seriesShapesFilledMap = new HashMap<>(this.seriesShapesFilledMap);
        return clone;
    }

    /**
     * Tests this renderer for equality with an arbitrary object.
     *
     * @param obj the object ({@code null} permitted).
     * @return {@code true} or {@code false}.
     */
    @Override
    public boolean equals(Object obj) {
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof XYLineAndShapeRenderer)) {
            return false;
        }
        if (!super.equals(obj)) {
            return false;
        }
        XYLineAndShapeRenderer that = (XYLineAndShapeRenderer) obj;
        if (sizeUnit != that.sizeUnit || useZForSize != that.useZForSize
                || getSizeMode() != that.getSizeMode()
                || getMaxPointSize() != that.getMaxPointSize()
                || minimumPointSize != that.minimumPointSize
                || !Objects.equals(fixedPointSize, that.fixedPointSize)
                || getPointOpacity() != that.getPointOpacity()) return false;
        if (!Objects.equals(this.seriesLinesVisibleMap, that.seriesLinesVisibleMap)) {
            return false;
        }
        if (this.defaultLinesVisible != that.defaultLinesVisible) {
            return false;
        }
        if (!ShapeUtils.equal(this.legendLine, that.legendLine)) {
            return false;
        }
        if (!Objects.equals(this.seriesShapesVisibleMap, that.seriesShapesVisibleMap)) {
            return false;
        }
        if (this.defaultShapesVisible != that.defaultShapesVisible) {
            return false;
        }
        if (!Objects.equals(this.seriesShapesFilledMap, that.seriesShapesFilledMap)) {
            return false;
        }
        if (this.defaultShapesFilled != that.defaultShapesFilled) {
            return false;
        }
        if (this.drawOutlines != that.drawOutlines) {
            return false;
        }
        if (this.useOutlinePaint != that.useOutlinePaint) {
            return false;
        }
        if (!Objects.equals(paintScale, that.paintScale)) return false;
        if (this.useFillPaint != that.useFillPaint) {
            return false;
        }
        if (this.drawSeriesLineAsPath != that.drawSeriesLineAsPath) {
            return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(super.hashCode(), sizeUnit, useZForSize, getSizeMode());
        result = 31 * result + seriesLinesVisibleMap.hashCode();
        result = 31 * result + (defaultLinesVisible ? 1 : 0);
        result = 31 * result + seriesShapesVisibleMap.hashCode();
        result = 31 * result + (defaultShapesVisible ? 1 : 0);
        result = 31 * result + seriesShapesFilledMap.hashCode();
        result = 31 * result + (defaultShapesFilled ? 1 : 0);
        result = 31 * result + (drawOutlines ? 1 : 0);
        result = 31 * result + (useFillPaint ? 1 : 0);
        result = 31 * result + (useOutlinePaint ? 1 : 0);
        result = 31 * result + (drawSeriesLineAsPath ? 1 : 0);
        return result;
    }

    /**
     * Provides serialization support.
     *
     * @param stream the input stream.
     * @throws IOException            if there is an I/O error.
     * @throws ClassNotFoundException if there is a classpath problem.
     */
    private void readObject(ObjectInputStream stream)
            throws IOException, ClassNotFoundException {
        stream.defaultReadObject();
        this.legendLine = SerialUtils.readShape(stream);
    }

    /**
     * Provides serialization support.
     *
     * @param stream the output stream.
     * @throws IOException if there is an I/O error.
     */
    private void writeObject(ObjectOutputStream stream) throws IOException {
        stream.defaultWriteObject();
        SerialUtils.writeShape(this.legendLine, stream);
    }

    /**
     * Sets the paint used for a series and sends a {@link RendererChangeEvent}
     * to all registered listeners.
     *
     * @param series the series index (zero-based).
     * @param paint  the paint ({@code null} permitted).
     * @return this renderer
     * @see #getSeriesPaint(int)
     */
    public XYLineAndShapeRenderer withSeriesPaint(int series, Paint paint) {
        setSeriesPaint(series, paint, true);
        return this;
    }

    /**
     * Sets the stroke used for a series.
     *
     * @param series the series index (zero-based).
     * @param stroke the stroke ({@code null} permitted).
     * @return this renderer
     */
    public XYLineAndShapeRenderer withSeriesStroke(int series, Stroke stroke) {
        setSeriesStroke(series, stroke);
        return this;
    }

    /**
     * Set the stroke width for a series.
     *
     * @param series the series index (zero-based).
     * @param width  stroke width.
     * @return this renderer
     */
    public XYLineAndShapeRenderer withSeriesStrokeWidth(int series, float width) {
        setSeriesStrokeWidth(series, width);
        return this;
    }

    /**
     * Sets the flag that controls whether the series stroke list is
     * automatically populated when {@link #lookupSeriesStroke(int)} is called.
     *
     * @param auto the new flag value.
     * @return this renderer
     * @see #getAutoPopulateSeriesStroke()
     */
    public XYLineAndShapeRenderer withAutoPopulateSeriesStroke(boolean auto) {
        setAutoPopulateSeriesStroke(auto);
        return this;
    }

    /**
     * Sets the base stroke and, if requested, sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param stroke the stroke ({@code null} not permitted).
     * @return this renderer
     * @see #getDefaultStroke()
     */
    public XYLineAndShapeRenderer withDefaultStroke(Stroke stroke) {
        setDefaultStroke(stroke);
        return this;
    }
}