package pdk.chart.renderer.category;

import pdk.chart.api.PublicCloneable;
import pdk.chart.axis.CategoryAxis;
import pdk.chart.axis.ValueAxis;
import pdk.chart.data.Range;
import pdk.chart.data.category.CategoryDataset;
import pdk.chart.data.statistics.BoxAndWhiskerItem;
import pdk.chart.data.statistics.ViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinItem;
import pdk.chart.entity.CategoryItemEntity;
import pdk.chart.entity.EntityCollection;
import pdk.chart.labels.ViolinPointToolTipGenerator;
import pdk.chart.plot.CategoryPlot;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.plot.PlotRenderingInfo;

import java.awt.*;
import java.awt.geom.*;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.DoubleUnaryOperator;

import static java.util.Objects.requireNonNull;

/**
 * Draws the sampled density curves of a {@link ViolinCategoryDataset}.
 * Each column is a category and each row is a series. Missing cells are
 * skipped. A constant sample is drawn as a line at the observed value.
 * <p>
 * By default, visible series occupy separate slots. In split mode, row 0
 * occupies the left half and row 1 the right half of one slot. Hiding a
 * series preserves the side of the remaining row. In horizontal plots,
 * left and right correspond to top and bottom, respectively.
 * <p>
 * Width scaling gives each curve the same peak width. Count scaling
 * makes peak width proportional to sample size. Area scaling divides
 * each curve by its trapezoidal integral before applying a common scale.
 * Equal displayed areas assume a linear value axis, equal slot widths
 * and no clipping. Normalization uses visible items across all categories.
 * <p>
 * The default appearance combines an inner box with outlier markers,
 * a two-sided outline, equal peak widths and 50% fill opacity.
 * Density padding and domain bounds are applied by
 * {@link pdk.chart.data.statistics.ViolinCalculator} before rendering.
 * <p>
 * The fill uses the item paint. Outline paint and stroke are inherited
 * from the renderer. Interior marks and outlines are independent of the
 * fill opacity. Use {@link #setPoints(ViolinPoints)} independently of
 * {@link #setInner(ViolinInner)} to combine sample markers and statistics.
 * For example, the following settings show a box and a separate point strip.
 * <pre>{@code
 * renderer.setInner(ViolinInner.BOX);
 * renderer.setPoints(ViolinPoints.ALL);
 * renderer.setPointPosition(-1.5);
 * renderer.setJitter(0.3);
 * }</pre>
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 15 Dec 2026, 5:13 PM
 */
public class ViolinRenderer extends AbstractCategoryItemRenderer implements PublicCloneable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Optional per-marker tooltip generator, shared when cloning.
     */
    private ViolinPointToolTipGenerator pointToolTipGenerator_;

    /**
     * Returns the generator used for individual sample markers.
     *
     * @return the generator, or null when markers share the item tooltip
     */
    public ViolinPointToolTipGenerator getPointToolTipGenerator() {
        return pointToolTipGenerator_;
    }

    /**
     * Enables individual hit testing for markers selected by {@link #setPoints}.
     * Within a violin the closest center wins when markers overlap. Identical
     * centers are resolved in reverse drawing order. A null result from the
     * generator leaves the regular category tooltip in effect.
     * No per-point entities are built when the generator is null.
     *
     * @param generator the generator, or null to restore item-level tooltips
     */
    public void setPointToolTipGenerator(ViolinPointToolTipGenerator generator) {
        if (!Objects.equals(pointToolTipGenerator_, generator)) {
            pointToolTipGenerator_ = generator;
            fireChangeEvent();
        }
    }

    /**
     * The interior display mode.
     */
    private ViolinInner inner = ViolinInner.BOX;

    /**
     * Whether the application explicitly chose the interior.
     */
    private boolean innerSpecified;
    /**
     * Whether the application explicitly chose the width.
     */
    private boolean widthSpecified;
    /**
     * Use the series paint for outlines without a series-specific override.
     */
    private boolean matchOutlineToSeries;
    /**
     * Relative box width, or zero for the compact box glyph.
     */
    private double boxWidth;

    /**
     * Applies theme defaults without replacing explicit choices, including
     * a call to setInner(BOX) made before applying a theme.
     *
     * @param mode  fallback interior
     * @param width fallback fraction of the available slot in (0, 1]
     * @throws IllegalArgumentException if width is out of range
     * @throws NullPointerException     if mode is null
     */
    public void applyViolinDefaults(ViolinInner mode, double width) {
        requireNonNull(mode);
        if (!(width > 0 && width <= 1)) throw new IllegalArgumentException("width");
        if (!innerSpecified) inner = mode;
        if (!widthSpecified) violinWidth = width;
        fireChangeEvent();
    }

    /**
     * Selects the series color for outlines with no explicit series outline.
     *
     * @param enabled true to follow changes to the series paint
     */
    public void setMatchOutlineToSeries(boolean enabled) {
        matchOutlineToSeries = enabled;
        fireChangeEvent();
    }

    /**
     * Returns the outline paint, respecting the series override first.
     *
     * @param row    series index
     * @param column category index
     * @return the effective outline paint
     */
    @Override
    public Paint getItemOutlinePaint(int row, int column) {
        if (matchOutlineToSeries && getSeriesOutlinePaint(row) == null)
            return getItemPaint(row, column);
        return super.getItemOutlinePaint(row, column);
    }

    /**
     * Chooses the inner box glyph. Zero restores the compact median dot
     * and thick quartile line. Positive values draw a rectangular box.
     *
     * @param fraction box width relative to the violin, from zero to one
     * @throws IllegalArgumentException if the fraction is out of range
     */
    public void setBoxWidth(double fraction) {
        if (!(fraction >= 0 && fraction <= 1)) throw new IllegalArgumentException("boxWidth");
        boxWidth = fraction;
        fireChangeEvent();
    }

    /**
     * Returns the relative box width.
     *
     * @return the width fraction, or zero for the compact glyph
     */
    public double getBoxWidth() {
        return boxWidth;
    }

    /**
     * The density scaling mode.
     */
    private ViolinScale scale = ViolinScale.WIDTH;

    /**
     * The side selection.
     */
    private ViolinSide side = ViolinSide.BOTH;

    /**
     * The fraction of each available slot used by a full violin.
     */
    private double violinWidth = 0.9;

    /**
     * The fraction of category width reserved for all series gaps.
     */
    private double itemMargin = 0.2;

    /**
     * The fill opacity multiplier.
     */
    private float fillAlpha = 0.5f;

    /**
     * Whether to draw the density outline.
     */
    private boolean drawOutline = true;

    /**
     * Whether to mark the outliers supplied by the statistical summary.
     */
    private boolean outliersVisible = true;

    /**
     * Marker diameter in Java2D units. Zero denotes the default in older streams.
     */
    private double outlierSize = 6.0;

    /**
     * Explicit selection. Null preserves the flag in legacy serialized renderers.
     */
    private ViolinPoints points = ViolinPoints.OUTLIERS;

    /**
     * Optional override in units of the nominal violin half-width.
     */
    private Double pointPosition;

    /**
     * Optional maximum displacement in units of the nominal half-width.
     */
    private Double jitter;

    /**
     * Returns the marker selection, initially {@link ViolinPoints#OUTLIERS}.
     *
     * @return the effective marker selection
     */
    public ViolinPoints getPoints() {
        if (points != null) {
            return points;
        }
        return outliersVisible ? ViolinPoints.OUTLIERS : ViolinPoints.NONE;
    }

    /**
     * Selects observation markers independently of interior statistics.
     * ALL supersedes legacy POINT marks to avoid drawing observations twice.
     * The other modes preserve legacy interior points and replace any marked
     * outliers with separate markers. Changes notify registered listeners.
     *
     * @param mode the marker selection
     * @throws NullPointerException if mode is null
     */
    public void setPoints(ViolinPoints mode) {
        requireNonNull(mode, "mode");
        if (mode != getPoints()) {
            this.points = mode;
            outliersVisible = mode == ViolinPoints.OUTLIERS
                    || mode == ViolinPoints.SUSPECTED_OUTLIERS;
            fireChangeEvent();
        }
    }

    /**
     * Returns whether a dedicated outlier mode is active. ALL includes
     * outliers as ordinary samples and returns false here.
     *
     * @return true for either of the two outlier modes
     */
    public boolean isOutliersVisible() {
        return getPoints() == ViolinPoints.OUTLIERS
                || getPoints() == ViolinPoints.SUSPECTED_OUTLIERS;
    }

    /**
     * Legacy shortcut that replaces the current point selection.
     *
     * @param visible true for OUTLIERS, false for NONE
     * @see #setPoints(ViolinPoints)
     */
    public void setOutliersVisible(boolean visible) {
        setPoints(visible ? ViolinPoints.OUTLIERS : ViolinPoints.NONE);
    }

    /**
     * Returns the nominal offset, initially -1.5 for ALL and zero otherwise.
     *
     * @return the offset in nominal half-widths
     */
    public double getPointPosition() {
        if (pointPosition != null) return pointPosition;
        return getPoints() == ViolinPoints.ALL ? -1.5 : 0.0;
    }

    /**
     * Sets the offset from the violin center in nominal half-widths.
     * Negative offsets are left (above for horizontal plots). Positive
     * offsets are right (below). In split mode the offset magnitude is
     * mirrored outward for the two series. Positions and jitter are fitted
     * inside the series slot. An explicit value persists across mode changes.
     *
     * @param position the offset in [-2, 2]
     * @throws IllegalArgumentException for a nonfinite or out-of-range value
     */
    public void setPointPosition(double position) {
        if (!(position >= -2 && position <= 2)) throw new IllegalArgumentException("pointPosition");
        if (!Objects.equals(pointPosition, position)) {
            pointPosition = position;
            fireChangeEvent();
        }
    }

    /**
     * Returns the relative jitter, initially 0.3 for ALL and zero otherwise.
     *
     * @return the maximum relative displacement
     */
    public double getJitter() {
        if (jitter != null) return jitter;
        return getPoints() == ViolinPoints.ALL ? 0.3 : 0.0;
    }

    /**
     * Sets the maximum random displacement along the category axis in
     * nominal half-widths. Sparse neighborhoods receive smaller offsets.
     * The sequence is deterministic across repaints.
     * Zero disables jitter. Sample values are never perturbed.
     *
     * @param amount the displacement in [0, 1]
     * @throws IllegalArgumentException for a nonfinite or out-of-range value
     */
    public void setJitter(double amount) {
        if (!(amount >= 0 && amount <= 1)) throw new IllegalArgumentException("jitter");
        if (!Objects.equals(jitter, amount)) {
            jitter = amount;
            fireChangeEvent();
        }
    }

    /**
     * Returns the preferred diameter of the sample markers.
     *
     * @return the diameter in Java2D units, initially 6
     */
    public double getPointSize() {
        return outlierSize > 0 ? outlierSize : 6.0;
    }

    /**
     * Sets the preferred diameter for all separate markers.
     *
     * @param size a positive finite diameter in Java2D units
     * @throws IllegalArgumentException if size is nonpositive or nonfinite
     */
    public void setPointSize(double size) {
        if (!(size > 0 && Double.isFinite(size))) throw new IllegalArgumentException("pointSize");
        if (size != getPointSize()) {
            outlierSize = size;
            fireChangeEvent();
        }
    }

    /**
     * Returns the shared marker diameter.
     *
     * @return the value of {@link #getPointSize()}
     */
    public double getOutlierSize() {return getPointSize();}

    /**
     * Sets the shared marker diameter using the legacy accessor.
     *
     * @param size the positive finite diameter
     * @throws IllegalArgumentException if size is nonpositive or nonfinite
     * @see #setPointSize(double)
     */
    public void setOutlierSize(double size) {setPointSize(size);}

    /**
     * Creates a renderer with full, equal-width violins and internal boxes.
     */
    public ViolinRenderer() {}

    /**
     * Returns the interior display mode. The default is {@code BOX}.
     *
     * @return the interior display mode
     * @see #setInner(ViolinInner)
     */
    public ViolinInner getInner() {return inner;}

    /**
     * Selects a box, quartile lines, sample points, sample sticks or no marks.
     * Notifies registered renderer listeners.
     *
     * @param v the interior display mode
     * @throws NullPointerException if the mode is null
     * @see #getInner()
     */
    public void setInner(ViolinInner v) {
        inner = requireNonNull(v);
        innerSpecified = true;
        fireChangeEvent();
    }

    /**
     * Returns the density scaling mode. The default is {@code WIDTH}.
     *
     * @return the density scaling mode
     * @see #setScale(ViolinScale)
     */
    public ViolinScale getScale() {return scale;}

    /**
     * Sets how peak widths are compared across visible distributions.
     * Notifies registered renderer listeners.
     *
     * @param v the density scaling mode
     * @throws NullPointerException if the mode is null
     * @see #getScale()
     */
    public void setScale(ViolinScale v) {
        scale = requireNonNull(v);
        fireChangeEvent();
    }

    /**
     * Returns the side selection. The default is {@code BOTH}.
     *
     * @return the side selection
     * @see #setSide(ViolinSide)
     */
    public ViolinSide getSide() {return side;}

    /**
     * Selects full, half or split violins. SPLIT accepts at most two dataset rows, including hidden rows.
     * Notifies registered renderer listeners.
     *
     * @param v the side selection
     * @throws NullPointerException if the mode is null
     * @see #getSide()
     */
    public void setSide(ViolinSide v) {
        side = requireNonNull(v);
        fireChangeEvent();
    }

    /**
     * Returns the fraction of each available slot used by a full violin. The default is {@code 0.9}.
     *
     * @return the fraction of each available slot used by a full violin
     * @see #setViolinWidth(double)
     */
    public double getViolinWidth() {return violinWidth;}

    /**
     * Sets the maximum full width after inter-series spacing is deducted.
     * Notifies registered renderer listeners.
     *
     * @param v the fraction of each available slot used by a full violin, in {@code (0, 1]}
     * @throws IllegalArgumentException if the value is outside the interval or NaN
     * @see #getViolinWidth()
     */
    public void setViolinWidth(double v) {
        if (!(v > 0 && v <= 1)) throw new IllegalArgumentException("violinWidth");
        violinWidth = v;
        widthSpecified = true;
        fireChangeEvent();
    }

    /**
     * Returns the fraction of category width reserved for all series gaps. The default is {@code 0.2}.
     *
     * @return the fraction of category width reserved for all series gaps
     * @see #setItemMargin(double)
     */
    public double getItemMargin() {return itemMargin;}

    /**
     * Divides the reserved space equally among gaps. A single slot has no gaps.
     * Notifies registered renderer listeners.
     *
     * @param v the fraction of category width reserved for all series gaps, in {@code [0, 1)}
     * @throws IllegalArgumentException if the value is outside the interval or NaN
     * @see #getItemMargin()
     */
    public void setItemMargin(double v) {
        if (!(v >= 0 && v < 1)) throw new IllegalArgumentException("itemMargin");
        itemMargin = v;
        fireChangeEvent();
    }

    /**
     * Returns the fill opacity multiplier. The default is {@code 0.5}.
     *
     * @return the fill opacity multiplier
     * @see #setFillAlpha(float)
     */
    public float getFillAlpha() {return fillAlpha;}

    /**
     * Multiplies the current alpha for the body fill only. Zero suppresses the fill.
     * Notifies registered renderer listeners.
     *
     * @param v the fill opacity multiplier, in {@code [0, 1]}
     * @throws IllegalArgumentException if the value is outside the interval or NaN
     * @see #getFillAlpha()
     */
    public void setFillAlpha(float v) {
        if (!(v >= 0 && v <= 1)) throw new IllegalArgumentException("fillAlpha");
        fillAlpha = v;
        fireChangeEvent();
    }

    /**
     * Returns whether to draw the density outline. The default is {@code true}.
     *
     * @return whether to draw the density outline
     * @see #setDrawOutline(boolean)
     */
    public boolean isDrawOutline() {return drawOutline;}

    /**
     * Controls the outline of nonconstant violins. Constant samples remain visible.
     * Notifies registered renderer listeners.
     *
     * @param v whether to draw the density outline
     * @see #isDrawOutline()
     */
    public void setDrawOutline(boolean v) {
        drawOutline = v;
        fireChangeEvent();
    }

    /**
     * Creates the state for one rendering operation.
     *
     * @param info optional rendering information, possibly null
     * @return a new state with no accumulated normalization data
     */
    @Override
    protected ViolinRendererState createState(PlotRenderingInfo info) {
        return new ViolinRendererState(info);
    }

    /**
     * Determines the visible series and computes the maximum sample count
     * and maximum unit-area peak. Constant samples contribute to the count
     * but have no density peak.
     *
     * @param g     the graphics context
     * @param area  the plot data area
     * @param plot  the owning plot
     * @param index the dataset index
     * @param info  optional rendering information, possibly null
     * @return the state used by subsequent item draws
     * @throws IllegalArgumentException if split mode has more than two rows
     */
    @Override
    public ViolinRendererState initialise(Graphics2D g, Rectangle2D area,
            CategoryPlot plot, int index, PlotRenderingInfo info) {
        var state = (ViolinRendererState) super.initialise(g, area, plot, index, info);
        if (!(plot.getDataset(index) instanceof ViolinCategoryDataset<?, ?> data)) return state;
        if (side == ViolinSide.SPLIT && data.getRowCount() > 2)
            throw new IllegalArgumentException("SPLIT supports at most two series");
        for (int r = 0; r < data.getRowCount(); r++) {
            for (int c = 0; c < data.getColumnCount(); c++) {
                ViolinItem v = data.getItem(r, c);
                if (v == null || !getItemVisible(r, c)) continue;
                state.maxCount = Math.max(state.maxCount, v.getCount());
                if (v.getArea() > 0)
                    state.peak = Math.max(state.peak, v.getMaxDensity() / v.getArea());
            }
        }
        return state;
    }

    /**
     * Finds the union of the density grids, including any extension beyond
     * the observations. Hidden items are excluded when
     * {@link #getDataBoundsIncludesVisibleSeriesOnly()} is true.
     *
     * @param dataset the dataset, possibly null
     * @return the grid range, or null for an incompatible dataset or no items
     */
    @Override
    public Range findRangeBounds(CategoryDataset dataset) {
        if (!(dataset instanceof ViolinCategoryDataset<?, ?> data)) return null;
        Range bounds = null;
        for (int r = 0; r < data.getRowCount(); r++) {
            for (int c = 0; c < data.getColumnCount(); c++) {
                ViolinItem v = data.getItem(r, c);
                if (v != null && getItemVisible(r, c))
                    bounds = Range.combine(bounds, new Range(v.getValue(0),
                            v.getValue(v.getPointCount() - 1)));
            }
        }
        return bounds;
    }

    @Override
    public void drawItem(Graphics2D graphics, CategoryItemRendererState raw,
            Rectangle2D area, CategoryPlot plot, CategoryAxis domain, ValueAxis range,
            CategoryDataset dataset, int row, int col, int pass) {
        if (!getItemVisible(row, col)) return;
        if (!(dataset instanceof ViolinCategoryDataset<?, ?> data))
            throw new IllegalArgumentException("ViolinCategoryDataset required");
        ViolinItem v = data.getItem(row, col);
        if (v == null) return;
        var state = (ViolinRendererState) raw;
        boolean split = side == ViolinSide.SPLIT;
        int n = split ? 1 : state.getVisibleSeriesCount();
        int i = split ? 0 : state.getVisibleSeriesIndex(row);
        if (i < 0 || n <= 0) return;
        int cols = data.getColumnCount();
        var edge = plot.getDomainAxisEdge();
        double center = domain.getCategorySeriesMiddle(col, cols, i, n, itemMargin, area, edge);
        double width = domain.getCategoryEnd(col, cols, area, edge)
                - domain.getCategoryStart(col, cols, area, edge);
        double half = width * (n == 1 ? 1 : 1 - itemMargin) * violinWidth / (2 * n);
        double left = split ? (row == 0 ? -1 : 0) : (side == ViolinSide.RIGHT ? 0 : -1);
        double right = split ? (row == 1 ? 1 : 0) : (side == ViolinSide.LEFT ? 0 : 1);
        double position = getPointPosition();
        double spread = getJitter();
        if (getPoints() != ViolinPoints.NONE) {
            // Fit the combined body and marker strip into the original slot.
            double low = Math.min(-1, position - spread);
            double high = Math.max(1, position + spread);
            if (split) {
                position = Math.abs(position) * (left + right);
                half /= Math.max(1, Math.abs(position) + spread);
            } else {
                half *= 2 / (high - low);
                center -= (low + high) * half / 2;
            }
        }
        boolean vertical = plot.getOrientation() == PlotOrientation.VERTICAL;
        DoubleUnaryOperator axis = x -> range.valueToJava2D(x, area, plot.getRangeAxisEdge());
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.clip(area);
            // Work in (category, value) pixel coordinates for both orientations.
            AffineTransform swap = new AffineTransform(0, 1, 1, 0, 0, 0);
            if (!vertical) g.transform(swap);
            g.setPaint(getItemPaint(row, col));
            Shape hit;
            if (v.getPointCount() == 1) {
                double y = axis.applyAsDouble(v.getValue(0));
                Shape line = new Line2D.Double(center + left * half, y, center + right * half, y);
                g.setStroke(new BasicStroke(2));
                g.draw(line);
                hit = new BasicStroke(6).createStrokedShape(line);
            } else {
                double peakWidth = half * switch (scale) {
                    case WIDTH -> 1.0;
                    case COUNT -> (double) v.getCount() / state.maxCount;
                    case AREA -> (v.getMaxDensity() / v.getArea()) / state.peak;
                };
                DoubleUnaryOperator radius = x -> peakWidth * (v.densityAt(x) / v.getMaxDensity());
                Path2D.Double path = new Path2D.Double();
                for (int k = 0; k < v.getPointCount(); k++) {
                    double x = center + left * peakWidth * (v.getDensity(k) / v.getMaxDensity());
                    double y = axis.applyAsDouble(v.getValue(k));
                    if (k == 0) path.moveTo(x, y);
                    else path.lineTo(x, y);
                }
                for (int k = v.getPointCount() - 1; k >= 0; k--)
                    path.lineTo(center + right * peakWidth * (v.getDensity(k) / v.getMaxDensity()),
                            axis.applyAsDouble(v.getValue(k)));
                path.closePath();
                Composite original = g.getComposite();
                float alpha = original instanceof AlphaComposite a ? a.getAlpha() : 1f;
                g.setComposite(AlphaComposite.SrcOver.derive(fillAlpha * alpha));
                g.fill(path);
                g.setComposite(original);
                if (drawOutline) {
                    g.setPaint(getItemOutlinePaint(row, col));
                    g.setStroke(getItemOutlineStroke(row, col));
                    g.draw(path);
                }
                drawInner(g, v, axis, radius, center, left, right, peakWidth, getItemOutlinePaint(row, col));
                hit = path;
            }
            var entities = state.getEntityCollection();
            boolean collect = entities != null && getItemCreateEntity(row, col);
            List<PointTarget> targets = collect && pointToolTipGenerator_ != null
                    && getPoints() != ViolinPoints.NONE ? new ArrayList<>() : null;
            if (getPoints() != ViolinPoints.NONE) {
                g.setPaint(getItemPaint(row, col));
                BiConsumer<Integer, Ellipse2D> capture = null;
                if (targets != null) {
                    var clip = area.getBounds2D();
                    capture = (sample, dot) -> {
                        var target = new PointTarget(targets, sample, dot, vertical, clip);
                        if (target.intersects(clip)) targets.add(target);
                    };
                }
                hit = drawPoints(g, v, axis, center, half, left, right, position, spread,
                        hit, collect, capture);
            }
            if (collect) {
                Shape target = vertical ? hit : swap.createTransformedShape(hit);
                if (!area.contains(target.getBounds2D())) {
                    Area clipped = new Area(target);
                    clipped.intersect(new Area(area));
                    if (clipped.isEmpty()) return;
                    target = clipped;
                }
                addItemEntity(entities, dataset, row, col, target);
                // The entity collection tests the most recently added shape first.
                if (targets != null && !targets.isEmpty()) {
                    addPointEntities(entities, data, row, col, targets);
                }
            }
        } finally {
            g.dispose();
        }
    }

    /**
     * Hit testing uses the actual marker positions. Samples are drawn in
     * value order, so both searches stop once the value-axis distance alone
     * exceeds the distance to this marker. No pairwise neighbor table is needed.
     */
    private static final class PointTarget extends Ellipse2D.Double {
        @Serial
        private static final long serialVersionUID = 1L;
        private final List<PointTarget> strip;
        private final int index;
        private final int sample;
        private final boolean vertical;
        private final Rectangle2D clip;

        PointTarget(List<PointTarget> strip, int sample, Ellipse2D dot,
                boolean vertical, Rectangle2D clip) {
            super(vertical ? dot.getX() : dot.getY(), vertical ? dot.getY() : dot.getX(),
                    dot.getWidth(), dot.getHeight());
            this.strip = strip;
            this.index = strip.size();
            this.sample = sample;
            this.vertical = vertical;
            this.clip = clip;
        }

        @Override
        public boolean contains(double x, double y) {
            if (!clip.contains(x, y) || !super.contains(x, y)) return false;
            double d = Point2D.distanceSq(x, y, getCenterX(), getCenterY());
            return !closer(x, y, d, -1) && !closer(x, y, d, 1);
        }

        private boolean closer(double x, double y, double distance, int step) {
            for (int i = index + step; i >= 0 && i < strip.size(); i += step) {
                PointTarget other = strip.get(i);
                double delta = vertical ? other.getCenterY() - y : other.getCenterX() - x;
                if (delta * delta >= distance) break;
                if (Point2D.distanceSq(x, y, other.getCenterX(), other.getCenterY()) < distance)
                    return true;
            }
            return false;
        }
    }

    private <R extends Comparable<R>, C extends Comparable<C>> void addPointEntities(
            EntityCollection entities, ViolinCategoryDataset<R, C> data,
            int row, int col, List<PointTarget> targets) {
        var urls = getItemURLGenerator(row, col);
        String url = urls == null ? null : urls.generateURL(data, row, col);
        for (PointTarget target : targets) {
            String text = pointToolTipGenerator_.generateToolTip(data, row, col, target.sample);
            if (text != null) {
                entities.add(new CategoryItemEntity<>(target, text, url, data,
                        data.getRowKey(row), data.getColumnKey(col)));
            }
        }
    }

    // Category/value coordinates are swapped by the caller for horizontal plots.
    private Shape drawPoints(Graphics2D g, ViolinItem item, DoubleUnaryOperator axis,
            double center, double half, double left, double right, double position,
            double spread, Shape body, boolean collect, BiConsumer<Integer, Ellipse2D> capture) {
        ViolinPoints mode = getPoints();
        boolean all = mode == ViolinPoints.ALL;
        BoxAndWhiskerItem stats = item.getStatistics();
        var outliers = all ? null : stats.getOutliers();
        int count = all ? item.getCount() : outliers == null ? 0 : outliers.size();
        if (count == 0 || !(half > 0)) return body;
        double size = Math.min(getPointSize(), half * (right - left));
        double r = size / 2;
        double low = center + Math.min(left, position - spread) * half + r;
        double high = center + Math.max(right, position + spread) * half - r;
        if (side == ViolinSide.SPLIT) {
            if (left == 0) low = center + r;
            if (right == 0) high = center - r;
        }
        double lowerFence = Double.NEGATIVE_INFINITY;
        double upperFence = Double.POSITIVE_INFINITY;
        if (mode == ViolinPoints.SUSPECTED_OUTLIERS) {
            double q1 = stats.getQ1().doubleValue();
            double q3 = stats.getQ3().doubleValue();
            lowerFence = q1 - 3 * (q3 - q1);
            upperFence = q3 + 3 * (q3 - q1);
        }
        double[] offsets = spread == 0 ? null : pointOffsets(item, all, spread);
        Path2D.Double markers = collect ? new Path2D.Double() : null;
        Paint paint = g.getPaint();
        int nextSample = 0;
        for (int k = 0; k < count; k++) {
            double value = all ? item.getSample(k) : outliers.get(k).doubleValue();
            double y = axis.applyAsDouble(value);
            if (!Double.isFinite(y)) continue;
            double delta = offsets == null ? 0 : offsets[k];
            double x = center + (position + delta) * half;
            if (position == 0 && spread == 0) x += (left + right) * (r + 1);
            if (side != ViolinSide.BOTH || position == 0) x = Math.max(low, Math.min(high, x));
            var dot = new Ellipse2D.Double(x - r, y - r, size, size);
            g.fill(dot);
            if (value < lowerFence || value > upperFence) {
                g.setPaint(Color.BLACK);
                g.setStroke(new BasicStroke(1.25f));
                g.draw(dot);
                g.setPaint(paint);
            }
            if (markers != null) markers.append(dot, false);
            if (capture != null) {
                if (all) {
                    capture.accept(k, dot);
                } else {
                    // Outliers form a sorted subsequence. Consume equal values separately.
                    while (nextSample < item.getCount() && item.getSample(nextSample) < value)
                        nextSample++;
                    if (nextSample < item.getCount() && item.getSample(nextSample) == value)
                        capture.accept(nextSample++, dot);
                }
            }
        }
        if (markers == null || markers.getCurrentPoint() == null) return body;
        Area hit = new Area(body);
        hit.add(new Area(markers));
        return hit;
    }

    // Plotly.js, src/traces/box/plot.js (also used by violin traces).
    // Offsets are fractions of the nominal half-width. Work in sorted
    // sample order so screen size and axis zoom never change the sequence.
    static double[] pointOffsets(ViolinItem item, boolean all, double jitter) {
        var stats = item.getStatistics();
        var outliers = all ? null : stats.getOutliers();
        int count = all ? item.getCount() : outliers == null ? 0 : outliers.size();
        double[] offsets = new double[count];
        if (count == 0 || jitter == 0) return offsets;

        int n = item.getCount();
        double span = item.getSample(n - 1) - item.getSample(0);
        double iqr = plotlyQuartile(item, 0.75) - plotlyQuartile(item, 0.25);
        double typical = Math.max(span / 10, iqr);
        double maxFactor = 0;
        for (int i = 0; i < count; i++) {
            int first = Math.max(0, i - 5);
            int last = Math.min(count - 1, i + 5);
            double lo = all ? item.getSample(first) : outliers.get(first).doubleValue();
            double hi = all ? item.getSample(last) : outliers.get(last).doubleValue();
            if (!all) {
                // Do not measure across the gap between the two tails.
                double lower = stats.getMinRegularValue().doubleValue();
                if (outliers.get(i).doubleValue() < lower) hi = Math.min(hi, lower);
                else lo = Math.max(lo, stats.getMaxRegularValue().doubleValue());
            }
            double factor = typical == 0 ? 1 : Math.min(1, Math.sqrt(
                    typical * 0.01 * (last - first) / (hi - lo + typical * 1e-9)));
            offsets[i] = factor;
            maxFactor = Math.max(maxFactor, factor);
        }

        // Plotly.js src/lib/index.js uses an unsigned 32-bit sequence
        // and skips successive states that are too close together.
        long seed = 2_000_000_000L;
        double amplitude = jitter * 2 / (maxFactor > 0 ? maxFactor : 1);
        for (int i = 0; i < count; i++) {
            long previous;
            do {
                previous = seed;
                seed = (69069L * seed + 1) & 0xffff_ffffL;
            } while (Math.abs(seed - previous) < 429_496_729L);
            offsets[i] = amplitude * offsets[i] * (seed / 4294967296.0 - 0.5);
        }
        return offsets;
    }

    private static double plotlyQuartile(ViolinItem item, double fraction) {
        double rank = Math.clamp(item.getCount() * fraction - 0.5, 0, item.getCount() - 1);
        int i = (int) rank;
        double a = item.getSample(i);
        if (rank == i)
            return a;
        return a + (rank - i) * (item.getSample(i + 1) - a);
    }

    private void drawInner(Graphics2D g, ViolinItem v, DoubleUnaryOperator axis,
            DoubleUnaryOperator radius, double center, double left, double right, double width,
            Paint outline) {
        if (inner == ViolinInner.NONE
                || (inner == ViolinInner.POINT && getPoints() == ViolinPoints.ALL)) return;
        var s = v.getStatistics();
        g.setColor(new Color(30, 38, 48));
        double x = center + (left + right) * Math.min(4, width * 0.25);
        double median = s.getMedian().doubleValue();
        switch (inner) {
            case NONE -> {
            }
            case BOX -> {
                if (boxWidth > 0) {
                    double half = width * (right - left) * boxWidth / 2;
                    double cx = center + (left + right) * half;
                    double a = axis.applyAsDouble(s.getQ1().doubleValue());
                    double b = axis.applyAsDouble(s.getQ3().doubleValue());
                    double mid = axis.applyAsDouble(median);
                    g.setPaint(outline);
                    g.setStroke(new BasicStroke(2f));
                    g.draw(new Line2D.Double(cx, axis.applyAsDouble(s.getMinRegularValue().doubleValue()), cx, a));
                    g.draw(new Line2D.Double(cx, b, cx, axis.applyAsDouble(s.getMaxRegularValue().doubleValue())));
                    g.draw(new Rectangle2D.Double(cx - half, Math.min(a, b), 2 * half, Math.abs(a - b)));
                    g.draw(new Line2D.Double(cx - half, mid, cx + half, mid));
                    break;
                }
                g.setStroke(new BasicStroke(1.2f));
                g.draw(new Line2D.Double(x, axis.applyAsDouble(s.getMinRegularValue().doubleValue()),
                        x, axis.applyAsDouble(s.getMaxRegularValue().doubleValue())));
                g.setStroke(new BasicStroke((float) Math.min(6, width * 0.4), BasicStroke.CAP_BUTT,
                        BasicStroke.JOIN_MITER));
                g.draw(new Line2D.Double(x, axis.applyAsDouble(s.getQ1().doubleValue()),
                        x, axis.applyAsDouble(s.getQ3().doubleValue())));
                double r = Math.min(2.3, width * 0.15);
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(x - r, axis.applyAsDouble(median) - r, 2 * r, 2 * r));
            }
            case QUARTILE -> {
                for (double q : new double[]{s.getQ1().doubleValue(), s.getQ3().doubleValue(), median}) {
                    double w = radius.applyAsDouble(q), y = axis.applyAsDouble(q);
                    g.setStroke(q == median ? new BasicStroke(2) : new BasicStroke(1,
                            BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{3, 2}, 0));
                    g.draw(new Line2D.Double(center + left * w, y, center + right * w, y));
                }
            }
            case POINT, STICK -> {
                g.setColor(new Color(20, 30, 40, 105));
                g.setStroke(new BasicStroke(0.7f));
                java.util.Set<Double> marked = java.util.Collections.emptySet();
                if (isOutliersVisible() && inner == ViolinInner.POINT) {
                    var outliers = s.getOutliers();
                    if (outliers != null && !outliers.isEmpty()) {
                        marked = new java.util.HashSet<>();
                        for (Number value : outliers) {
                            if (value != null) marked.add(value.doubleValue());
                        }
                    }
                }
                for (int i = 0; i < v.getCount(); i++) {
                    double sample = v.getSample(i), y = axis.applyAsDouble(sample);
                    if (!marked.isEmpty() && marked.contains(sample)) continue;
                    double w = radius.applyAsDouble(sample);
                    if (inner == ViolinInner.STICK)
                        g.draw(new Line2D.Double(center + left * w, y, center + right * w, y));
                    else {
                        double t = (i * 0.61803398875) % 1;
                        double px = center + (left + t * (right - left)) * w * 0.85;
                        g.fill(new Ellipse2D.Double(px - 1.5, y - 1.5, 3, 3));
                    }
                }
            }
        }
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ViolinRenderer other && super.equals(obj)
                && Objects.equals(pointToolTipGenerator_, other.pointToolTipGenerator_)
                && innerSpecified == other.innerSpecified && widthSpecified == other.widthSpecified
                && matchOutlineToSeries == other.matchOutlineToSeries && boxWidth == other.boxWidth
                && inner == other.inner && scale == other.scale && side == other.side
                && violinWidth == other.violinWidth && itemMargin == other.itemMargin
                && fillAlpha == other.fillAlpha && drawOutline == other.drawOutline
                && getPoints() == other.getPoints()
                && Objects.equals(pointPosition, other.pointPosition)
                && Objects.equals(jitter, other.jitter)
                && getOutlierSize() == other.getOutlierSize();
    }
}