package pdk.chart.data.statistics;

import pdk.chart.util.ArrayUtils;

import java.io.Serial;
import java.io.Serializable;
import java.util.Arrays;
import java.util.Objects;

/**
 * Computes box-and-whisker statistics and a Gaussian kernel density
 * estimate (KDE) for one violin. A calculator can be reused across groups.
 * <p>
 * For a nonconstant sample of {@code n} finite observations, the automatic
 * base bandwidth follows Silverman's rule of thumb:
 * {@code 0.9 * min(s, IQR / 1.34) * n^(-1/5)}, where {@code s} is the
 * sample standard deviation and {@code IQR} is the interquartile range.
 * If the IQR is zero, the rule uses {@code s} alone as the scale.
 * The effective bandwidth {@code h} is the base bandwidth multiplied by
 * {@code bandwidthAdjust}. Larger values of {@code h} smooth the curve.
 * <p>
 * The grid spans {@code [min - cut * h, max + cut * h]}. A zero
 * {@code cut} restricts evaluation to the observed range. The density
 * is not renormalized over this interval. Increasing {@code points}
 * improves grid resolution without changing the bandwidth.
 * <p>
 * For example, to evaluate the density two bandwidths beyond each end
 * of the sample:
 * <pre>{@code
 * var calculator = new ViolinCalculator(256, null, 1.0, 2.0);
 * ViolinItem item = calculator.calculate(new double[]{1, 2, 2, 3, 5});
 * }</pre>
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 15 Dec 2026, 5:29 PM
 */
public final class ViolinCalculator implements Serializable {


    /**
     * Creates a reusable calculator with Plotly-style automatic bandwidth,
     * two bandwidths of padding on each side and an adaptive grid.
     * The bandwidth and grid are recomputed for each group. The point count
     * is available from {@link ViolinItem#getPointCount()} after calculation.
     * Box statistics continue to follow the library's quartile convention.
     *
     * @return an immutable calculator
     * @see #estimatePlotlyBandwidth(double[])
     * @see #plotlyPointCount(double, double, double)
     */
    public static ViolinCalculator plotly() {
        return new ViolinCalculator(ADAPTIVE, null, 1.0, 2.0, true);
    }


    /**
     * Estimates the automatic Gaussian bandwidth used by Plotly violin plots.
     * The estimate is the larger of one percent of the observed range and
     * {@code 1.059 * min(s, IQR / 1.349) * n^(-0.2)}, where {@code s} is
     * the sample standard deviation. Quartiles use linear interpolation at
     * zero-based rank {@code p * n - 0.5}. The input is left unchanged.
     *
     * @param input observations in any order, ignoring NaN and infinities
     * @return the bandwidth, or zero for a constant or single-value sample
     * @throws NullPointerException     if input is null
     * @throws IllegalArgumentException if no finite observations remain or
     *                                  the bandwidth cannot be represented
     * @see <a href="https://github.com/plotly/plotly.js/blob/master/src/traces/violin/calc.js">Plotly violin calculation</a>
     */
    public static double estimatePlotlyBandwidth(double[] input) {
        double[] sorted = finiteSorted(input);
        if (sorted.length == 0) throw new IllegalArgumentException("No finite observations.");
        return plotlyBandwidthSorted(sorted);
    }

    private static double[] finiteSorted(double[] input) {
        return Arrays.stream(Objects.requireNonNull(input, "input"))
                .filter(Double::isFinite).sorted().toArray();
    }

    private static double plotlyBandwidthSorted(double[] sorted) {
        int n = sorted.length;
        double span = sorted[n - 1] - sorted[0];
        if (span == 0) return 0;
        double iqr = quantile(sorted, 0.75) - quantile(sorted, 0.25);
        double scale = Math.min(Statistics.standardDeviation(sorted), iqr / 1.349);
        double h = Math.max(1.059 * scale * Math.pow(n, -0.2), span / 100);
        if (!(h > 0) || !Double.isFinite(h)) {
            throw new IllegalArgumentException("Cannot represent Plotly bandwidth.");
        }
        return h;
    }

    private static double quantile(double[] sorted, double p) {
        double rank = p * sorted.length - 0.5;
        int i = (int) rank;
        if (i == sorted.length - 1) return sorted[i];
        return sorted[i] + (rank - i) * (sorted[i + 1] - sorted[i]);
    }


    /**
     * Counts grid points over the final evaluation interval, including
     * both endpoints. The interval count is rounded up so the step is at
     * most one third of the bandwidth. For the default soft span, pass
     * {@code min - 2 * h} and {@code max + 2 * h} as the bounds.
     *
     * @param start finite lower endpoint after padding
     * @param end   finite upper endpoint after padding
     * @param h     positive finite bandwidth, or zero for a single point
     * @return the number of points, one for a zero-length interval
     * @throws IllegalArgumentException for invalid bounds, invalid bandwidth
     *                                  or an interval count that cannot be represented
     */
    public static int plotlyPointCount(double start, double end, double h) {
        if (!Double.isFinite(start) || !Double.isFinite(end) || end < start
                || !Double.isFinite(h) || h < 0 || (end > start && h == 0)) {
            throw new IllegalArgumentException("Invalid grid bounds or bandwidth.");
        }
        if (start == end) return 1;
        double intervals = Math.ceil((end - start) / (h / 3.0));
        if (!Double.isFinite(intervals) || intervals >= Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Grid size exceeds the supported range.");
        }
        return Math.max(1, (int) intervals) + 1;
    }

    @Serial
    private static final long serialVersionUID = 0L;

    /**
     * Grid size for nonconstant samples.
     */
    private final int points;
    /**
     * Base bandwidth, or {@code null} for automatic selection.
     */
    private final Double bandwidth;
    /**
     * Multiplier applied to the base bandwidth.
     */
    private final double bandwidthAdjust;
    /**
     * Grid extension on either side in effective bandwidths.
     */
    private final double cut;

    /**
     * Zero is reserved for automatic Plotly sampling.
     */
    private static final int ADAPTIVE = 0;

    /**
     * Creates a calculator with 128 grid points, automatic bandwidth
     * selection, a multiplier of 1.0 and no extension beyond the sample range.
     */
    public ViolinCalculator() {
        this(128, null, 1, 0);
    }


    /**
     * Creates a calculator with the specified density estimation settings.
     *
     * @param points          the number of equally spaced grid points, including both
     *                        endpoints, at least 2
     * @param bandwidth       the finite, positive base bandwidth in sample units,
     *                        or {@code null} to estimate it separately for each sample
     * @param bandwidthAdjust a finite, positive multiplier applied to either
     *                        the supplied or the estimated bandwidth
     * @param cut             the finite, nonnegative number of effective bandwidths by
     *                        which to extend the grid beyond each sample extreme
     * @throws IllegalArgumentException if any setting is outside its stated range
     */
    public ViolinCalculator(int points, Double bandwidth, double bandwidthAdjust,
            double cut) {
        this(points, bandwidth, bandwidthAdjust, cut, false);
    }

    private ViolinCalculator(int points, Double bandwidth, double bandwidthAdjust,
            double cut, boolean adaptive) {
        if ((adaptive ? points != ADAPTIVE : points < 2) || !(cut >= 0 && Double.isFinite(cut))
                || !(bandwidthAdjust > 0 && Double.isFinite(bandwidthAdjust))
                || (bandwidth != null && !(bandwidth > 0 && Double.isFinite(bandwidth))))
            throw new IllegalArgumentException("Invalid KDE settings");
        this.points = points;
        this.bandwidth = bandwidth;
        this.bandwidthAdjust = bandwidthAdjust;
        this.cut = cut;
    }

    /**
     * Returns the configured grid size, or zero for an adaptive grid.
     *
     * @return the fixed point count, or zero for {@link #plotly()}
     */
    public int getPoints() {
        return points;
    }

    /**
     * Returns the base bandwidth, or {@code null} for automatic selection.
     *
     * @return the base bandwidth, or {@code null} for automatic selection
     */
    public Double getBandwidth() {
        return bandwidth;
    }

    /**
     * Returns the multiplier applied to the base bandwidth.
     *
     * @return the multiplier applied to the base bandwidth
     */
    public double getBandwidthAdjust() {
        return bandwidthAdjust;
    }

    /**
     * Returns the grid extension on either side in effective bandwidths.
     *
     * @return the grid extension on each side in effective bandwidths
     */
    public double getCut() {
        return cut;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ViolinCalculator that)) return false;

        return points == that.points
                && Double.compare(bandwidthAdjust, that.bandwidthAdjust) == 0
                && Double.compare(cut, that.cut) == 0
                && Objects.equals(bandwidth, that.bandwidth);
    }

    @Override
    public int hashCode() {
        int result = points;
        result = 31 * result + Objects.hashCode(bandwidth);
        result = 31 * result + Double.hashCode(bandwidthAdjust);
        result = 31 * result + Double.hashCode(cut);
        return result;
    }

    @Override
    public String toString() {
        return "ViolinCalculator[points=" + points + ", bandwidth=" + bandwidth
                + ", bandwidthAdjust=" + bandwidthAdjust + ", cut=" + cut + "]";
    }

    /**
     * Computes a violin from the finite observations in {@code input}.
     * The method sorts a copy of the retained values, preserving duplicates
     * and leaving the input array unchanged.
     * <p>
     * If all retained values are equal, including the single-observation
     * case, the result contains one grid point at that value, with zero
     * density and zero bandwidth. No KDE is evaluated in this case.
     *
     * @param input the observations, in any order. NaN and both infinities
     *              are ignored.
     * @return the sorted sample, summary statistics and sampled density,
     * or {@code null} if no finite observations remain
     * @throws NullPointerException     if {@code input} is {@code null}
     * @throws IllegalArgumentException if the effective bandwidth is invalid,
     *                                  a grid coordinate is nonfinite or the sampled density cannot
     *                                  be normalized. For a poorly resolved curve, increase the grid
     *                                  resolution or the bandwidth.
     * @see ViolinItem#getBandwidth()
     */
    public ViolinItem calculate(double[] input) {
        double[] samples = finiteSorted(input);

        int n = samples.length;
        if (n == 0) {
            return null;
        }

        BoxAndWhiskerItem stats = BoxAndWhiskerCalculator.calculateBoxAndWhiskerStatistics(
                Arrays.stream(samples).boxed().toList());

        double min = samples[0];
        double max = samples[n - 1];

        if (min == max) { // min=max
            return new ViolinItem(samples, new double[]{min}, new double[]{0}, 0, stats);
        }

        // Determine the effective bandwidth.
        double h;
        if (bandwidth != null) {
            h = bandwidth;
        } else if (points == ADAPTIVE) {
            h = plotlyBandwidthSorted(samples);
        } else {
            double iqr = stats.getQ3().doubleValue()
                    - stats.getQ1().doubleValue();
            h = KernelDensityEstimator.estimateBandwidth(samples, iqr);
        }

        h *= bandwidthAdjust;

        if (!Double.isFinite(h) || h <= 0.0) {
            throw new IllegalArgumentException(
                    "The effective bandwidth must be finite and positive.");
        }

        double start = min - cut * h;
        double end = max + cut * h;
        int count = points == ADAPTIVE ? plotlyPointCount(start, end, h) : points;
        double[] grid = ArrayUtils.linspace(start, end, count);
        // Evaluate the Gaussian KDE
        double[] densities = KernelDensityEstimator.evaluate(samples, grid, h);

        return new ViolinItem(samples, grid, densities, h, stats);
    }
}
