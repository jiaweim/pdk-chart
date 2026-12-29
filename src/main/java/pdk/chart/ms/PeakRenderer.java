package pdk.chart.ms;

import pdk.chart.api.PublicCloneable;
import pdk.chart.api.RectangleEdge;
import pdk.chart.axis.ValueAxis;
import pdk.chart.data.Range;
import pdk.chart.data.xy.XYDataset;
import pdk.chart.entity.EntityCollection;
import pdk.chart.event.RendererChangeEvent;
import pdk.chart.labels.ItemLabelPosition;
import pdk.chart.labels.XYItemLabelGenerator;
import pdk.chart.ms.label.PeakLabel;
import pdk.chart.ms.label.PeakLabelLayout;
import pdk.chart.ms.label.PeakRendererState;
import pdk.chart.plot.CrosshairState;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.plot.PlotRenderingInfo;
import pdk.chart.plot.XYPlot;
import pdk.chart.renderer.xy.AbstractXYItemRenderer;
import pdk.chart.renderer.xy.XYItemRenderer;
import pdk.chart.renderer.xy.XYItemRendererState;
import pdk.chart.text.TextAnchor;
import pdk.chart.text.TextUtils;
import pdk.chart.util.ShapeUtils;

import java.awt.*;
import java.awt.font.LineMetrics;
import java.awt.font.TextLayout;
import java.awt.geom.*;
import java.io.Serializable;
import java.util.Objects;

/**
 * Restricts label generation to the visible domain. For ordered data the
 * renderer obtains the live interval by binary search. Off-scale tips still
 * contribute the visible part of their stick to placement. Text outlines
 * are generated only for labels accepted by the shared layout.
 * <p>
 * Draws spectrum sticks from zero to the peak intensity. All series in a
 * dataset share a label layout. A nonblank item label replaces the automatic
 * m/z label for that peak. Additional baseline labels remain independent.
 * Displaced labels can be linked to the source peak or baseline with a
 * dashed shaft and a filled arrowhead. Both use the label paint. The tip
 * points at the original anchor. Other label boxes are excluded from the
 * leader clip. Layout changes trigger a renderer change event.
 */
public class PeakRenderer extends AbstractXYItemRenderer
        implements XYItemRenderer, Cloneable, PublicCloneable, Serializable {

    /**
     * For serialization.
     */
    private static final long serialVersionUID = -2951586537224143260L;

    /**
     * Dashed leader shaft in Java2D units.
     */
    private static final Stroke LEADER_STROKE = new BasicStroke(0.9f,
            BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10.0f,
            new float[]{3.0f, 2.0f}, 0.0f);

    /**
     * Solid stroke for leaders too short to show a dashed pattern.
     */
    private static final Stroke SOLID_LEADER_STROKE = new BasicStroke(0.9f);

    /**
     * One dash cycle of LEADER_STROKE (3.0f on + 2.0f off).
     */
    private static final double DASH_PERIOD = 5.0;

    /**
     * Gap between the anchor (peak tip) and the arrowhead tip in Java2D units.
     */
    private static final double LEADER_GAP = 2.0;

    /**
     * Maximum arrowhead length in Java2D units.
     */
    private static final double ARROW_LENGTH = 5.0;

    /**
     * Shared placement settings for this renderer.
     */
    private PeakLabelLayout labelLayout = new PeakLabelLayout(this::fireChangeEvent);
    /**
     * Font for automatic labels.
     */
    private Font autoLabelFont = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
    /**
     * Paint for automatic labels.
     */
    private Paint autoLabelPaint = Color.BLACK;
    /**
     * Auto-layout labels automatically?
     */
    private boolean showAutoPeakLabels = true;

    /**
     * An additional item label generator.  If this is non-null, the item
     * label generated will be displayed near the lower y-value at the
     * position given by getNegativeItemLabelPosition().
     *
     * @since 1.0.10
     */
    private XYItemLabelGenerator additionalItemLabelGenerator;

    /**
     * The default constructor.
     */
    public PeakRenderer() {
        super();
        this.additionalItemLabelGenerator = null;
    }

    /**
     * Installs the default generator. Synthetic functions such as the
     * spectrum plot's lambda are shared by renderer clones.
     *
     * @param generator default generator, or null to remove it
     */
    @Override
    public void setDefaultItemLabelGenerator(XYItemLabelGenerator generator) {
        super.setDefaultItemLabelGenerator(generator != null
                && generator.getClass().isSynthetic() && !(generator instanceof Cloneable)
                ? new SharedGenerator(generator) : generator);
    }

    private static final class SharedGenerator implements XYItemLabelGenerator,
            PublicCloneable, Serializable {
        private static final long serialVersionUID = 1L;
        private final XYItemLabelGenerator delegate;

        SharedGenerator(XYItemLabelGenerator delegate) {
            this.delegate = delegate;
        }

        @Override
        public String generateLabel(XYDataset dataset, int series, int item) {
            return delegate.generateLabel(dataset, series, item);
        }

        @Override
        public Object clone() {
            return this;
        }
    }

    /**
     * Returns the live layout settings for this renderer.
     *
     * @return the live layout settings for this renderer
     */
    public PeakLabelLayout getLabelLayout() {
        return labelLayout;
    }

    /**
     * Returns the generator for the item labels that appear near the lower
     * y-value.
     *
     * @return The generator (possibly {@code null}).
     * @see #setAdditionalItemLabelGenerator(XYItemLabelGenerator)
     * @since 1.0.10
     */
    public XYItemLabelGenerator getAdditionalItemLabelGenerator() {
        return this.additionalItemLabelGenerator;
    }

    /**
     * Sets the generator for the item labels that appear near the lower
     * y-value and sends a {@link RendererChangeEvent} to all registered
     * listeners.  If this is set to {@code null}, no additional labels will be
     * drawn.
     *
     * @param generator the generator ({@code null} permitted).
     * @see #getAdditionalItemLabelGenerator()
     * @since 1.0.10
     */
    public void setAdditionalItemLabelGenerator(
            XYItemLabelGenerator generator) {
        this.additionalItemLabelGenerator = generator;
        fireChangeEvent();
    }

    /**
     * Returns the automatic m/z font.
     *
     * @return the automatic m/z font
     */
    public Font getAutoLabelFont() {
        return autoLabelFont;
    }

    /**
     * Changes the font for automatic labels.
     *
     * @param autoLabelFont non-null font for automatic labels
     */
    public void setAutoLabelFont(Font autoLabelFont) {
        this.autoLabelFont = Objects.requireNonNull(autoLabelFont);
        fireChangeEvent();
    }

    /**
     * Returns the automatic m/z paint.
     *
     * @return the automatic m/z paint
     */
    public Paint getAutoLabelPaint() {
        return autoLabelPaint;
    }

    /**
     * Changes the paint for automatic labels.
     *
     * @param autoLabelPaint non-null paint for automatic labels
     */
    public void setAutoLabelPaint(Paint autoLabelPaint) {
        this.autoLabelPaint = Objects.requireNonNull(autoLabelPaint);
        fireChangeEvent();
    }

    /**
     * Returns whether unlabeled peaks can receive automatic m/z labels.
     *
     * @return whether unlabeled peaks can receive automatic m/z labels
     */
    public boolean isShowAutoPeakLabels() {
        return showAutoPeakLabels;
    }

    /**
     * Automatically generate labels for spectral peaks?
     *
     * @param showAutoPeakLabels true if generate labels.
     */
    public void setShowAutoPeakLabels(boolean showAutoPeakLabels) {
        this.showAutoPeakLabels = showAutoPeakLabels;
        fireChangeEvent();
    }

    /**
     * Automatically generate labels for spectral peaks?
     *
     * @param showAutoPeakLabels true if generate labels.
     * @return this renderer
     */
    public PeakRenderer withShowAutoPeakLabels(boolean showAutoPeakLabels) {
        this.showAutoPeakLabels = showAutoPeakLabels;
        fireChangeEvent();
        return this;
    }

    /**
     * Returns the range of values the renderer requires to display all the
     * items from the specified dataset.
     *
     * @param dataset the dataset ({@code null} permitted).
     * @return The range ({@code null} if the dataset is {@code null} or empty).
     */
    @Override
    public Range findRangeBounds(XYDataset dataset) {
        return findRangeBounds(dataset, true);
    }

    @Override
    @SuppressWarnings("unchecked")
    public XYItemRendererState initialise(Graphics2D g2, Rectangle2D dataArea,
            XYPlot plot, XYDataset dataset, PlotRenderingInfo info) {
        PeakRendererState state = new PeakRendererState(info);

        if (dataset == null || dataArea.isEmpty()) return state;
        int index = plot.indexOf(dataset);
        ValueAxis domain = index < 0 ? plot.getDomainAxis() : plot.getDomainAxisForDataset(index);
        ValueAxis range = index < 0 ? plot.getRangeAxis() : plot.getRangeAxisForDataset(index);
        if (domain == null || range == null) return state;
        RectangleEdge de = plot.getDomainAxisEdge(Math.max(0, plot.getDomainAxisIndex(domain)));
        RectangleEdge re = plot.getRangeAxisEdge(Math.max(0, plot.getRangeAxisIndex(range)));
        boolean horizontal = plot.getOrientation() == PlotOrientation.HORIZONTAL;
        double zero = range.valueToJava2D(0, dataArea, re);
        double limit = Math.max(Math.abs(range.getLowerBound()), Math.abs(range.getUpperBound()));
        var candidates = new java.util.ArrayList<PeakLabel>();
        PeakLabelLayout.Sticks sticks = labelLayout.isAvoidLabelOverlap() && labelLayout.isAvoidPeaks()
                ? new PeakLabelLayout.Sticks() : null;
        for (int s = 0; s < dataset.getSeriesCount(); s++) {
            Object key = dataset.getSeriesKey(s);
            boolean ion = key instanceof SeriesType && key != SeriesType.mz;
            int[] window = PeakLabelLayout.visibleItems(dataset, s, domain);
            for (int i = window[0]; i <= window[1]; i++) {
                if (!getItemVisible(s, i)) continue;
                double mz = dataset.getXValue(s, i);
                if (!Double.isFinite(mz) || !domain.getRange().contains(mz)) continue;
                double intensity = dataset.getYValue(s, i);
                if (!Double.isFinite(intensity)) continue;
                double u = domain.valueToJava2D(mz, dataArea, de);
                double v = range.valueToJava2D(intensity, dataArea, re);
                if (sticks != null) {
                    Stroke stroke = getItemStroke(s, i);
                    double width = stroke instanceof BasicStroke b ? b.getLineWidth() : 1.0;
                    sticks.add(s, i, ion, u, zero, v, width, horizontal, dataArea);
                }
                double x = horizontal ? v : u;
                double y = horizontal ? u : v;
                double relative = limit == 0 ? 0 : Math.abs(intensity) / limit;
                boolean visible = isItemLabelVisible(s, i);
                if (visible && additionalItemLabelGenerator != null && range.getRange().contains(0)) {
                    String lower = additionalItemLabelGenerator.generateLabel(dataset, s, i);
                    if (lower != null && !lower.isBlank()) {
                        candidates.add(explicit(s, i, mz, intensity, relative, lower,
                                horizontal ? zero : u, horizontal ? u : zero,
                                PeakLabel.Kind.BASELINE, plot.getOrientation(), range.isInverted()));
                    }
                }
                if (!range.getRange().contains(intensity)) continue;
                XYItemLabelGenerator gen = visible ? getItemLabelGenerator(s, i) : null;
                String text = gen == null ? null : gen.generateLabel(dataset, s, i);
                if (text != null && !text.isBlank()) {
                    candidates.add(explicit(s, i, mz, intensity, relative, text, x, y,
                            ion ? PeakLabel.Kind.ION : PeakLabel.Kind.ITEM,
                            plot.getOrientation(), range.isInverted()));
                } else if (showAutoPeakLabels && relative >= labelLayout.getMinimumRelativeIntensity()
                        && labelLayout.getMaximumLabels() > 0) {
                    candidates.add(labelLayout.automatic(s, i, mz, intensity, relative,
                            x, y, horizontal, range.isInverted(), autoLabelFont, autoLabelPaint));
                }
            }
        }
        state.setLabels(labelLayout.layout(g2, candidates, dataArea, horizontal, range.isInverted(), sticks));
        return state;
    }

    private PeakLabel explicit(int series, int item, double mz, double intensity,
            double relative, String text, double x, double y, PeakLabel.Kind kind,
            PlotOrientation orientation, boolean inverted) {
        boolean base = kind == PeakLabel.Kind.BASELINE;
        ItemLabelPosition position = base ? getNegativeItemLabelPosition(series, item)
                : getPositiveItemLabelPosition(series, item);
        Point2D anchor = calculateLabelAnchorPoint(position.getItemLabelAnchor(), x, y, orientation);
        TextAnchor alignment = position.getTextAnchor();
        boolean standard = !base && position.getItemLabelAnchor() == pdk.chart.labels.ItemLabelAnchor.OUTSIDE12
                && alignment == TextAnchor.BOTTOM_CENTER && position.getAngle() == 0;
        if (standard) {
            boolean positive = (intensity >= 0) != inverted;
            double delta = positive ? labelLayout.getLabelOffset() : -labelLayout.getLabelOffset();
            if (orientation == PlotOrientation.HORIZONTAL) {
                anchor.setLocation(x + delta, y);
                alignment = positive ? TextAnchor.CENTER_LEFT : TextAnchor.CENTER_RIGHT;
            } else {
                anchor.setLocation(x, y - delta);
                alignment = positive ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
            }
        }
        return new PeakLabel(series, item, mz, intensity, relative, text, x, y,
                anchor.getX(), anchor.getY(), kind, getItemLabelFont(series, item),
                getItemLabelPaint(series, item), alignment, position.getAngle(),
                position.getRotationAnchor(), null, false);
    }

    /**
     * Returns two passes, first sticks and entities, then labels.
     *
     * @return two passes, first sticks and entities, then labels
     */
    @Override
    public int getPassCount() {
        return 2;
    }

    /**
     * Draws the visual representation of a single data item.
     *
     * @param g2             the graphics device.
     * @param state          the renderer state.
     * @param dataArea       the area within which the plot is being drawn.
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
     * @param pass           zero for sticks, one for labels.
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

        if (pass == 1 && state instanceof PeakRendererState labels) {
            for (PeakLabel label : labels.getLabels(series, item)) drawPeakLabel(g2, label, labels, dataArea);
            return;
        }
        if (pass != 0) return;

        // setup for collecting optional entity info...
        EntityCollection entities = null;
        if (info != null && info.getOwner() != null) {
            entities = info.getOwner().getEntityCollection();
        }

        double x = dataset.getXValue(series, item);
        double y = dataset.getYValue(series, item);
        if (!Double.isFinite(x) || !Double.isFinite(y))
            return;

        RectangleEdge xAxisLocation = plot.getDomainAxisEdge(Math.max(0, plot.getDomainAxisIndex(domainAxis)));
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge(Math.max(0, plot.getRangeAxisIndex(rangeAxis)));

        double xx = domainAxis.valueToJava2D(x, dataArea, xAxisLocation);
        double yyLow = rangeAxis.valueToJava2D(0, dataArea, yAxisLocation);
        double yyHigh = rangeAxis.valueToJava2D(y, dataArea, yAxisLocation);

        Line2D line = state.workingLine;
        PlotOrientation orientation = plot.getOrientation();
        if (orientation == PlotOrientation.HORIZONTAL) {
            line.setLine(yyLow, xx, yyHigh, xx);
        } else if (orientation == PlotOrientation.VERTICAL) {
            line.setLine(xx, yyLow, xx, yyHigh);
        } else {
            throw new IllegalStateException();
        }

        Paint p = getItemPaint(series, item);
        Stroke s = getItemStroke(series, item);
        g2.setPaint(p);
        g2.setStroke(s);
        g2.draw(line);

        // add an entity for the item...
        if (entities != null && getItemCreateEntity(series, item)) {
            Shape hotspot = ShapeUtils.createLineRegion(line, 4.0f);
            if (hotspot.intersects(dataArea)) {
                addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
            }
        }
    }

    /**
     * Draws from the nearest point of the label box to the original anchor.
     * The arrowhead tip is kept a short distance away from the peak tip so it
     * never overlaps the stick drawn in pass zero. Leaders shorter than the
     * configured minimum are dropped; short but usable shafts are drawn solid
     * instead of dashed, since a single dash looks like a broken stub. Both
     * shapes are clipped to the data area with other labels excluded.
     */
    private void drawLeader(Graphics2D graphics, PeakLabel label,
            PeakRendererState state, Rectangle2D area) {
        Rectangle2D box = label.getBounds();
        if (box == null) return;
        double anchorX = label.getAnchorX();
        double anchorY = label.getAnchorY();
        double x = Math.max(box.getMinX(), Math.min(anchorX, box.getMaxX()));
        double y = Math.max(box.getMinY(), Math.min(anchorY, box.getMaxY()));
        double length = Math.hypot(x - anchorX, y - anchorY);
        double minLength = Math.max(labelLayout.getMinimumLeaderLength(),
                LEADER_GAP + ARROW_LENGTH + 1.0);
        if (!(length >= minLength) || !Double.isFinite(length)) return;

        double ux = (x - anchorX) / length;
        double uy = (y - anchorY) / length;
        double tipX = anchorX + LEADER_GAP * ux;
        double tipY = anchorY + LEADER_GAP * uy;
        double head = Math.min(ARROW_LENGTH, 0.4 * (length - LEADER_GAP));
        double halfWidth = 0.45 * head;
        double baseX = tipX + head * ux;
        double baseY = tipY + head * uy;
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(tipX, tipY);
        arrow.lineTo(baseX - uy * halfWidth, baseY + ux * halfWidth);
        arrow.lineTo(baseX + uy * halfWidth, baseY - ux * halfWidth);
        arrow.closePath();

        Line2D shaft = new Line2D.Double(baseX, baseY, x, y);
        double shaftLength = length - LEADER_GAP - head;
        Rectangle2D envelope = shaft.getBounds2D();
        envelope.add(arrow.getBounds2D());
        envelope.setRect(envelope.getX() - 0.5, envelope.getY() - 0.5,
                envelope.getWidth() + 1.0, envelope.getHeight() + 1.0);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.clip(state.leaderClip(label, envelope, area));
            g.setStroke(shaftLength >= 2 * DASH_PERIOD
                    ? LEADER_STROKE : SOLID_LEADER_STROKE);
            g.draw(shaft);
            g.fill(arrow);
        } finally {
            g.dispose();
        }
    }


    /**
     * Returns the anchor relative to the baseline origin using the text
     * alignment conventions of TextUtils, including half-ascent anchors.
     */
    private static Point2D anchorOffset(TextAnchor anchor, Rectangle2D bounds, LineMetrics metrics) {
        double x = anchor.isRight() ? bounds.getWidth()
                : anchor.isHorizontalCenter() ? bounds.getWidth() / 2 : 0;
        double bottom = metrics.getDescent() + metrics.getLeading();
        double y = 0;
        if (anchor.isTop()) y = bottom - bounds.getHeight();
        else if (anchor.isHalfAscent()) y = -metrics.getAscent() / 2;
        else if (anchor.isVerticalCenter()) y = bottom - bounds.getHeight() / 2;
        else if (anchor.isBottom()) y = bottom;
        return new Point2D.Double(x, y);
    }

    /**
     * Outlines the glyphs in label coordinates before the normal text draw.
     */
    private void drawHalo(Graphics2D g, PeakLabel label) {
        String text = label.getText();
        var context = g.getFontRenderContext();
        LineMetrics metrics = label.getFont().getLineMetrics(text, context);
        Rectangle2D bounds = TextUtils.getTextBounds(text, g, g.getFontMetrics());
        Point2D anchor = anchorOffset(label.getTextAnchor(), bounds, metrics);
        AffineTransform transform = AffineTransform.getTranslateInstance(
                (float) label.getLabelX() - anchor.getX(), (float) label.getLabelY() - anchor.getY());
        if (label.getAngle() != 0) {
            Point2D pivot = anchorOffset(label.getRotationAnchor(), bounds, metrics);
            transform.rotate(label.getAngle(), pivot.getX(), pivot.getY());
        }
        TextLayout layout = new TextLayout(text, label.getFont(), context);
        g.setPaint(labelLayout.getHaloColor());
        g.setStroke(new BasicStroke((float) labelLayout.getHaloWidth(),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(layout.getOutline(transform));
        g.setPaint(label.getPaint());
    }

    private void drawPeakLabel(Graphics2D g2, PeakLabel label, PeakRendererState state,
            Rectangle2D area) {
        Graphics2D g = (Graphics2D) g2.create();
        try {
            g.setPaint(label.getPaint());
            if (label.hasLeader()) drawLeader(g, label, state, area);
            g.setFont(label.getFont());
            if (labelLayout.isHaloVisible() && labelLayout.getHaloWidth() > 0) {
                drawHalo(g, label);
            }
            TextUtils.drawRotatedString(label.getText(), g, (float) label.getLabelX(),
                    (float) label.getLabelY(), label.getTextAnchor(), label.getAngle(),
                    label.getRotationAnchor());
        } finally {
            g.dispose();
        }
    }

    /**
     * Restores the listener after deserialization.
     *
     * @param in input stream
     * @throws java.io.IOException    if reading fails
     * @throws ClassNotFoundException if a serialized type is unavailable
     */
    private void readObject(java.io.ObjectInputStream in)
            throws java.io.IOException, ClassNotFoundException {
        in.defaultReadObject();
        labelLayout = labelLayout == null ? new PeakLabelLayout(this::fireChangeEvent)
                : labelLayout.copy(this::fireChangeEvent);
    }

    /**
     * Tests this renderer for equality with an arbitrary object.
     *
     * @param obj the object ({@code null} permitted).
     * @return A boolean.
     */
    @Override
    public boolean equals(Object obj) {
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof PeakRenderer that)) {
            return false;
        }
        if (!Objects.equals(this.additionalItemLabelGenerator, that.additionalItemLabelGenerator)) {
            return false;
        }
        return super.equals(obj);
    }

    /**
     * Returns a clone of the renderer.
     *
     * @return A clone.
     * @throws CloneNotSupportedException if the renderer cannot be cloned.
     */
    @Override
    public Object clone() throws CloneNotSupportedException {
        PeakRenderer copy = (PeakRenderer) super.clone();
        copy.labelLayout = labelLayout.copy(copy::fireChangeEvent);
        return copy;
    }

    /**
     * Sets the paint used for a series fill and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series the series index (zero-based).
     * @param paint  the paint ({@code null} permitted).
     * @return this renderer
     */
    public PeakRenderer withSeriesFillPaint(int series, Paint paint) {
        setSeriesFillPaint(series, paint);
        return this;
    }

    /**
     * Sets the stroke for a series and, if requested, sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param series the series index (zero-based).
     * @param stroke the stroke ({@code null} permitted).
     * @return this renderer
     */
    public PeakRenderer withSeriesStroke(int series, Stroke stroke) {
        setSeriesStroke(series, stroke);
        return this;
    }

    /**
     * Sets the base flag that controls whether item labels are visible,
     * and sends a {@link RendererChangeEvent} to all registered listeners.
     *
     * @param visible the flag.
     * @return this renderer
     */
    public PeakRenderer withDefaultItemLabelsVisible(boolean visible) {
        setDefaultItemLabelsVisible(visible);
        return this;
    }

    /**
     * Sets the default item label generator and sends a
     * {@link RendererChangeEvent} to all registered listeners.
     *
     * @param generator the generator ({@code null} permitted).
     * @return this renderer
     */
    public PeakRenderer withDefaultItemLabelGenerator(XYItemLabelGenerator generator) {
        setDefaultItemLabelGenerator(generator);
        return this;
    }
}