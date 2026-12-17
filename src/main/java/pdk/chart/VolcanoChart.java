package pdk.chart;

import org.jspecify.annotations.Nullable;
import pdk.chart.data.bio.VolcanoDataset;
import pdk.chart.data.bio.VolcanoItem;
import pdk.chart.data.xy.XYDataset;
import pdk.chart.labels.XYItemLabelGenerator;
import pdk.chart.labels.XYToolTipGenerator;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.plot.SeriesRenderingOrder;
import pdk.chart.plot.ValueMarker;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * A scatter chart of signed effect sizes against {@code -log10(p)}.
 * Supply raw probabilities in (0, 1], including adjusted probabilities
 * if appropriate. The chart performs no statistical test or correction.
 * <p>
 * A point is highlighted when its raw probability is strictly below the
 * threshold and its effect is strictly outside the closed effect interval.
 * The defaults are 5e-8 and [-1, 1]. Hiding a line never changes this rule.
 * Changing a threshold recomputes the groups and resets the axis ranges.
 * <p>
 * Series 0 contains highlighted points, series 1 the remaining observations.
 * In directional mode series 0 contains positive hits and series 2 negative
 * hits. Use {@link #withObservations(List)} to replace the primary data.
 * <pre>{@code
 * var chart = new VolcanoChart(effects, probabilities)
 *         .withThresholds(1.0, 0.05)
 *         .withDirectionalColors(Color.BLUE, Color.RED)
 *         .withHighlightSize(7);
 * }</pre>
 *
 * @see ScatterChart
 */
public class VolcanoChart extends ScatterChart {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Default cutoff for raw probabilities.
     */
    public static final double DEFAULT_P_THRESHOLD = 5e-8;
    /**
     * Default absolute effect cutoff.
     */
    public static final double DEFAULT_EFFECT_THRESHOLD = 1.0;

    /**
     * The lower effect cutoff.
     */
    private double lowerEffectCutoff = -DEFAULT_EFFECT_THRESHOLD;
    /**
     * The upper effect cutoff.
     */
    private double upperEffectCutoff = DEFAULT_EFFECT_THRESHOLD;
    /**
     * Raw probability cutoff.
     */
    private double pThreshold = DEFAULT_P_THRESHOLD;
    /**
     * Whether qualifying points are visually separated.
     */
    private boolean highlighting = true;
    /**
     * Whether the two directions are displayed as distinct series.
     */
    private boolean directional;
    /**
     * Marker for the negative effect threshold.
     */
    private final ValueMarker left = marker(-DEFAULT_EFFECT_THRESHOLD, 0.5f);
    /**
     * Marker for the positive effect threshold.
     */
    private final ValueMarker right = marker(DEFAULT_EFFECT_THRESHOLD, 0.5f);
    /**
     * Marker for the transformed probability threshold.
     */
    private final ValueMarker horizontal = marker(-Math.log10(DEFAULT_P_THRESHOLD), 1f);

    /**
     * Creates a chart from parallel arrays. Duplicate effects are retained.
     *
     * @param effects       signed effect sizes
     * @param probabilities raw probabilities in (0, 1]
     * @throws IllegalArgumentException if lengths differ or a value is invalid
     */
    public VolcanoChart(double[] effects, double[] probabilities) {
        this(pair(effects, probabilities));
    }

    /**
     * Creates a chart with a title and legend.
     *
     * @param observations the observations, copied in input order
     */
    public VolcanoChart(List<VolcanoItem> observations) {
        this(observations, "Volcano Plot", true);
    }

    /**
     * Creates a vertical volcano chart with the current pdk-chart theme.
     *
     * @param observations input observations, possibly empty
     * @param title        optional chart title
     * @param legend       whether to include the series legend
     */
    public VolcanoChart(List<VolcanoItem> observations, @Nullable String title, boolean legend) {
        super(new VolcanoDataset(), "Effect Size", "-log10(p)", title,
                PlotOrientation.VERTICAL, legend, true, false);
        var plot = getXYPlot();
        plot.setSeriesRenderingOrder(SeriesRenderingOrder.REVERSE);
        plot.addDomainMarker(left);
        plot.addDomainMarker(right);
        plot.addRangeMarker(horizontal);
        var renderer = getRenderer();
        renderer.setDrawOutlines(false);
        renderer.setDefaultToolTipGenerator(Labels.INSTANCE);
        for (int i = 0; i < 3; i++) {
            renderer.setSeriesShapesFilled(i, true);
            if (i != 1) renderer.setSeriesItemLabelGenerator(i, Labels.INSTANCE);
        }
        withPointColor(new Color(0x2186F4));
        withHighlightColor(Color.RED);
        withPointSize(5);
        withHighlightSize(5);
        withObservations(observations);
    }

    private static List<VolcanoItem> pair(double[] effects, double[] probabilities) {
        if (effects.length != probabilities.length) {
            throw new IllegalArgumentException("Effect and probability arrays must have equal lengths.");
        }
        var result = new ArrayList<VolcanoItem>(effects.length);
        for (int i = 0; i < effects.length; i++) {
            result.add(new VolcanoItem(effects[i], probabilities[i]));
        }
        return result;
    }

    private static ValueMarker marker(double value, float width) {
        return new ValueMarker(value, Color.GRAY, new BasicStroke(width, BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_MITER, 10, new float[]{9, 9}, 0));
    }

    private static void checkProbability(double p) {
        if (!(p > 0 && p <= 1)) throw new IllegalArgumentException("Expected 0 < p <= 1.");
    }

    /**
     * Returns the live dataset used by the primary plot. Use
     * {@link #withObservations(List)} to replace observations so that the
     * chart also updates its axis ranges and applies the current thresholds.
     *
     * @return the primary volcano dataset
     * @throws IllegalStateException if the primary dataset is no longer a volcano dataset
     */
    public VolcanoDataset getVolcanoDataset() {
        if (getDataset() instanceof VolcanoDataset d)
            return d;
        throw new IllegalStateException("The primary volcano dataset was replaced. Use withObservations().");
    }

    private void regroup() {
        regroup(getVolcanoDataset().getObservations());
    }

    private void regroup(List<VolcanoItem> observations) {
        getVolcanoDataset().setObservations(observations,
                point -> highlighting && isSignificant(point), directional);
        getRenderer().setSeriesVisibleInLegend(0, highlighting);
        getRenderer().setSeriesVisibleInLegend(2, highlighting && directional);
    }

    private void fitRanges() {
        double x = Math.max(-lowerEffectCutoff, upperEffectCutoff);
        double y = horizontal.getValue();
        for (VolcanoItem point : getVolcanoDataset().getObservations()) {
            x = Math.max(x, Math.abs(point.getEffectSize()));
            y = Math.max(y, point.getNegativeLog10PValue());
        }
        double limit = x == 0 ? 1 : Math.min(Double.MAX_VALUE / 2, 1.05 * x);
        getDomainAxis().setRange(-limit, limit);
        if (y == 0) y = 1;
        getRangeAxis().setRange(-0.06 * y, 1.06 * y);
    }

    /**
     * Replaces all observations and fits the axes to the new data and thresholds.
     *
     * @param observations new observations in input order
     * @return this chart
     */
    public VolcanoChart withObservations(List<VolcanoItem> observations) {
        var copy = List.copyOf(observations);
        boolean notify = isNotify();
        setNotify(false);
        try {
            regroup(copy);
            fitRanges();
        } finally {
            setNotify(notify);
        }
        return this;
    }

    /**
     * Tests the numeric cutoffs independently of the highlighting switch.
     *
     * @param point the observation
     * @return true if both strict tests pass
     */
    public boolean isSignificant(VolcanoItem point) {
        return point.getPValue() < pThreshold
                && (point.getEffectSize() < lowerEffectCutoff || point.getEffectSize() > upperEffectCutoff);
    }

    /**
     * Counts observations passing both thresholds even if highlighting is hidden.
     *
     * @return number of qualifying observations
     */
    public long getSignificantCount() {
        return getVolcanoDataset().getObservations().stream().filter(this::isSignificant).count();
    }

    /**
     * Returns the lower effect threshold.
     *
     * @return the nonpositive cutoff
     */
    public double getLowerEffectThreshold() {return lowerEffectCutoff;}

    /**
     * Returns the upper effect threshold.
     *
     * @return the nonnegative cutoff
     */
    public double getUpperEffectThreshold() {return upperEffectCutoff;}

    /**
     * Returns the probability threshold.
     *
     * @return the raw probability cutoff
     */
    public double getPValueThreshold() {return pThreshold;}

    /**
     * Sets the symmetric effect threshold and raw probability threshold together.
     *
     * @param effect nonnegative absolute effect cutoff
     * @param p      raw probability cutoff in (0, 1]
     * @return this chart
     */
    public VolcanoChart withThresholds(double effect, double p) {
        return withThresholds(-effect, effect, p);
    }

    /**
     * Changes both effect boundaries and the probability cutoff in one update.
     *
     * @param min finite lower boundary at or below zero
     * @param max finite upper boundary at or above zero
     * @param p   raw probability cutoff in (0, 1]
     * @return this chart
     * @throws IllegalArgumentException if a cutoff is invalid
     */
    public VolcanoChart withThresholds(double min, double max, double p) {
        checkProbability(p);
        if (!Double.isFinite(min) || !Double.isFinite(max) || min > 0 || max < 0) {
            throw new IllegalArgumentException("Finite thresholds must satisfy lower <= 0 <= upper.");
        }
        getVolcanoDataset();
        boolean notify = isNotify();
        setNotify(false);
        try {
            lowerEffectCutoff = min;
            upperEffectCutoff = max;
            pThreshold = p;
            left.setValue(min);
            right.setValue(max);
            horizontal.setValue(-Math.log10(p));
            regroup();
            fitRanges();
        } finally {
            setNotify(notify);
        }
        return this;
    }

    /**
     * Sets symmetric effect cutoffs.
     *
     * @param value nonnegative absolute effect cutoff
     * @return this chart
     */
    public VolcanoChart withEffectSizeThreshold(double value) {
        return withThresholds(value, pThreshold);
    }

    /**
     * Sets separate negative and positive cutoffs.
     *
     * @param min nonpositive lower cutoff
     * @param max nonnegative upper cutoff
     * @return this chart
     */
    public VolcanoChart withEffectSizeThresholds(double min, double max) {
        return withThresholds(min, max, pThreshold);
    }

    /**
     * Sets the raw probability cutoff and moves the horizontal line.
     *
     * @param p probability in (0, 1]
     * @return this chart
     */
    public VolcanoChart withPValueThreshold(double p) {
        return withThresholds(lowerEffectCutoff, upperEffectCutoff, p);
    }

    /**
     * Enables or disables highlighting without moving the reference lines.
     *
     * @param enabled true to highlight qualifying observations
     * @return this chart
     */
    public VolcanoChart withHighlightEnabled(boolean enabled) {
        boolean notify = isNotify();
        setNotify(false);
        try {
            highlighting = enabled;
            regroup();
        } finally {
            setNotify(notify);
        }
        return this;
    }

    /**
     * Sets the color of the background group.
     *
     * @param color ordinary marker color
     * @return this chart
     */
    public VolcanoChart withPointColor(Color color) {
        setSeriesColor(1, Objects.requireNonNull(color));
        return this;
    }

    /**
     * Combines both directions into a single highlight series.
     *
     * @param color marker color for qualifying observations
     * @return this chart
     */
    public VolcanoChart withHighlightColor(Color color) {
        Objects.requireNonNull(color);
        boolean notify = isNotify();
        setNotify(false);
        try {
            setSeriesColor(0, color);
            setSeriesColor(2, color);
            if (directional) {
                directional = false;
                regroup();
            }
        } finally {
            setNotify(notify);
        }
        return this;
    }

    /**
     * Separates qualifying observations into negative and positive series.
     *
     * @param negative color for effects below the lower boundary
     * @param positive color for effects above the upper boundary
     * @return this chart
     */
    public VolcanoChart withDirectionalColors(Color negative, Color positive) {
        Objects.requireNonNull(negative);
        Objects.requireNonNull(positive);
        boolean notify = isNotify();
        setNotify(false);
        try {
            setSeriesColor(0, positive);
            setSeriesColor(2, negative);
            if (!directional) {
                directional = true;
                regroup();
            }
        } finally {
            setNotify(notify);
        }
        return this;
    }

    private static Ellipse2D circle(double size) {
        if (!(size > 0 && Double.isFinite(size))) throw new IllegalArgumentException("Invalid diameter.");
        return new Ellipse2D.Double(-size / 2, -size / 2, size, size);
    }

    /**
     * Sets the diameter of ordinary points.
     *
     * @param size positive finite diameter in Java2D units
     * @return this chart
     */
    public VolcanoChart withPointSize(double size) {
        setSeriesShape(1, circle(size));
        return this;
    }

    /**
     * Sets the diameter of highlighted points in both directions.
     *
     * @param size positive finite diameter in Java2D units
     * @return this chart
     */
    public VolcanoChart withHighlightSize(double size) {
        boolean notify = isNotify();
        setNotify(false);
        try {
            setSeriesShape(0, circle(size));
            setSeriesShape(2, circle(size));
        } finally {
            setNotify(notify);
        }
        return this;
    }

    /**
     * Labels highlighted points with their label or identifier.
     * Labels may overlap in dense regions.
     *
     * @param visible whether to show labels
     * @return this chart
     */
    public VolcanoChart withHighlightLabelsVisible(boolean visible) {
        boolean notify = isNotify();
        setNotify(false);
        try {
            getRenderer().setSeriesItemLabelsVisible(0, visible);
            getRenderer().setSeriesItemLabelsVisible(2, visible);
        } finally {
            setNotify(notify);
        }
        return this;
    }

    /**
     * Sets visibility of both vertical reference lines.
     *
     * @param visible whether to show the lines
     * @return this chart
     */
    public VolcanoChart withEffectSizeLinesVisible(boolean visible) {
        boolean notify = isNotify();
        setNotify(false);
        try {
            left.setAlpha(visible ? 1f : 0f);
            right.setAlpha(visible ? 1f : 0f);
        } finally {
            setNotify(notify);
        }
        return this;
    }

    /**
     * Sets visibility of the horizontal reference line.
     *
     * @param visible whether to show the line
     * @return this chart
     */
    public VolcanoChart withPValueLineVisible(boolean visible) {
        horizontal.setAlpha(visible ? 1f : 0f);
        return this;
    }

    /**
     * Styles both effect boundaries.
     *
     * @param color  line color
     * @param stroke line stroke
     * @return this chart
     */
    public VolcanoChart withEffectSizeLineStyle(Color color, Stroke stroke) {
        Objects.requireNonNull(color);
        Objects.requireNonNull(stroke);
        boolean notify = isNotify();
        setNotify(false);
        try {
            left.setPaint(color);
            right.setPaint(color);
            left.setStroke(stroke);
            right.setStroke(stroke);
        } finally {
            setNotify(notify);
        }
        return this;
    }

    /**
     * Styles the probability threshold line.
     *
     * @param color  line color
     * @param stroke line stroke
     * @return this chart
     */
    public VolcanoChart withPValueLineStyle(Color color, Stroke stroke) {
        Objects.requireNonNull(color);
        Objects.requireNonNull(stroke);
        boolean notify = isNotify();
        setNotify(false);
        try {
            horizontal.setPaint(color);
            horizontal.setStroke(stroke);
        } finally {
            setNotify(notify);
        }
        return this;
    }

    private enum Labels implements XYItemLabelGenerator, XYToolTipGenerator {
        INSTANCE;

        @Override
        public String generateLabel(XYDataset dataset, int series, int item) {
            return dataset instanceof VolcanoDataset d ? d.getItem(series, item).getDisplayLabel() : null;
        }

        @Override
        public String generateToolTip(XYDataset dataset, int series, int item) {
            if (!(dataset instanceof VolcanoDataset d)) return null;
            VolcanoItem point = d.getItem(series, item);
            return String.format(Locale.ROOT,
                    "ID: %s   Label: %s   Effect Size: %.6g   P: %.6g   -log10(p): %.5f",
                    Objects.toString(point.getId(), ""), Objects.toString(point.getLabel(), ""),
                    point.getEffectSize(), point.getPValue(), point.getNegativeLog10PValue());
        }
    }
}