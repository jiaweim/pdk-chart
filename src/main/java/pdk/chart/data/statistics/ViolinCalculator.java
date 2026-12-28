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
 * The default calculator use a Plotly-style
 * bandwidth and an adaptive grid. For a nonconstant sample the base
 * bandwidth is the larger of the sample span divided by 100 and
 * {@code 1.059 * min(sd, IQR / 1.349) * n^(-0.2)}. The quartiles for
 * this rule use interpolated ranks. Box statistics retain the library's
 * own quartile convention. Fixed grids retain the Silverman estimator
 * used by the four-argument constructor. A supplied bandwidth overrides
 * either estimator. The effective bandwidth {@code h} includes the
 * configured multiplier.
 * <p>
 * The evaluation interval starts at {@code min - cut * h} and ends at
 * {@code max + cut * h}, clipped to the optional inclusive domain.
 * Bounds restrict only the padding. All finite observations must lie
 * inside the domain. The Gaussian kernels are neither reflected at the
 * boundaries nor renormalized on the clipped interval. A physical limit
 * can therefore produce a flat end with nonzero density.
 * <pre>{@code
 * var calculator = ViolinCalculator.builder()
 *         .lowerBound(0).upperBound(100).build();
 * var item = calculator.calculate(new double[]{0, 5, 20, 95, 100});
 * }</pre>
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 15 Dec 2026, 5:29 PM
 */
public final class ViolinCalculator implements Serializable {

    /**
     * Starts a builder with the same settings as {@link #ViolinCalculator()}.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builds immutable calculators. Mutating this builder does not affect
     * previously built calculators. The grid count is checked immediately. Other settings are validated at build time.
     */
    public static final class Builder {
        private int points = ADAPTIVE;
        private Double bandwidth;
        private double bandwidthAdjust = 1.0;
        private double cut = 2.0;
        private Double lowerBound;
        private Double upperBound;

        private Builder() {}

        /**
         * Selects a fixed grid and, unless overridden, Silverman bandwidth.
         *
         * @param count number of points including both endpoints, at least two
         * @return this builder
         * @throws IllegalArgumentException if count is less than two
         */
        public Builder points(int count) {
            if (count < 2) throw new IllegalArgumentException("At least two grid points required.");
            points = count;
            return this;
        }

        /**
         * Restores adaptive sampling and Plotly-style automatic bandwidth.
         * An explicitly supplied bandwidth still takes precedence.
         *
         * @return this builder
         */
        public Builder adaptive() {
            points = ADAPTIVE;
            return this;
        }

        /**
         * Sets the base bandwidth before adjustment.
         *
         * @param value a finite positive bandwidth in sample units
         * @return this builder
         */
        public Builder bandwidth(double value) {
            bandwidth = value;
            return this;
        }

        /**
         * Scales either the automatic or the supplied bandwidth.
         *
         * @param factor finite positive multiplier, initially 1
         * @return this builder
         */
        public Builder bandwidthAdjust(double factor) {
            bandwidthAdjust = factor;
            return this;
        }

        /**
         * Sets the requested extension before applying domain limits.
         *
         * @param value finite nonnegative padding in bandwidths, initially 2
         * @return this builder
         */
        public Builder cut(double value) {
            cut = value;
            return this;
        }

        /**
         * Sets the inclusive lower limit in sample units.
         *
         * @param value finite minimum, for example zero for nonnegative data
         * @return this builder
         */
        public Builder lowerBound(double value) {
            lowerBound = value;
            return this;
        }

        /**
         * Sets the inclusive upper limit in sample units.
         *
         * @param value finite maximum, for example 100 for percentages
         * @return this builder
         */
        public Builder upperBound(double value) {
            upperBound = value;
            return this;
        }

        /**
         * Creates a reusable calculator. Both bounds are optional.
         *
         * @return a snapshot of the settings
         * @throws IllegalArgumentException for invalid bandwidth, adjustment,
         *                                  padding, nonfinite bounds or a lower bound at or above the upper bound
         */
        public ViolinCalculator build() {
            return new ViolinCalculator(points, bandwidth, bandwidthAdjust, cut,
                    lowerBound, upperBound);
        }
    }

    private static double[] finiteSorted(double[] input) {
        return Arrays.stream(Objects.requireNonNull(input, "input"))
                .filter(Double::isFinite).sorted().toArray();
    }

    /**
     * Estimates the KDE bandwidth using the normal reference rule
     * with a robust scale estimate and a minimum bandwidth of one
     * hundredth of the sample range.
     * <p>
     * This implementation follows the bandwidth selection strategy
     * used by Plotly.
     *
     * @param sorted the finite sample values in ascending order
     * @return the estimated bandwidth
     */
    private static double estimatedBandwidthSorted(double[] sorted) {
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
    public static int calculatePointCount(double start, double end, double h) {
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
     * Inclusive lower limit, or null for no limit.
     */
    private final Double lowerBound;
    /**
     * Inclusive upper limit, or null for no limit.
     */
    private final Double upperBound;

    /**
     * Zero is reserved for automatic Plotly sampling.
     */
    private static final int ADAPTIVE = 0;

    /**
     * Creates an adaptive calculator with automatic Plotly-style bandwidth,
     * a multiplier of 1, two bandwidths of padding per side and no bounds.
     */
    public ViolinCalculator() {
        this(ADAPTIVE, null, 1.0, 2.0, null, null);
    }


    /**
     * Creates a fixed-grid calculator with unbounded padding and automatic
     * Silverman bandwidth when no explicit bandwidth is supplied.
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
        this(points, bandwidth, bandwidthAdjust, cut, null, null);
        if (points == ADAPTIVE) throw new IllegalArgumentException("At least two grid points required.");
    }

    private ViolinCalculator(int points, Double bandwidth, double bandwidthAdjust,
            double cut, Double lowerBound, Double upperBound) {
        if ((points != ADAPTIVE && points < 2) || !(cut >= 0 && Double.isFinite(cut))
                || !(bandwidthAdjust > 0 && Double.isFinite(bandwidthAdjust))
                || (bandwidth != null && !(bandwidth > 0 && Double.isFinite(bandwidth))))
            throw new IllegalArgumentException("Invalid KDE settings");
        if ((lowerBound != null && !Double.isFinite(lowerBound))
                || (upperBound != null && !Double.isFinite(upperBound))
                || (lowerBound != null && upperBound != null && lowerBound >= upperBound)) {
            throw new IllegalArgumentException("Bounds must be finite and lowerBound < upperBound.");
        }
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.points = points;
        this.bandwidth = bandwidth;
        this.bandwidthAdjust = bandwidthAdjust;
        this.cut = cut;
    }

    /**
     * Returns the configured grid size, or zero for an adaptive grid.
     *
     * @return the fixed point count, or zero for adaptive sampling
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

    /**
     * Returns the inclusive lower domain limit.
     *
     * @return the lower limit in sample units, or null if unrestricted
     */
    public Double getLowerBound() {
        return lowerBound;
    }

    /**
     * Returns the inclusive upper domain limit.
     *
     * @return the upper limit in sample units, or null if unrestricted
     */
    public Double getUpperBound() {
        return upperBound;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ViolinCalculator that)) return false;

        return points == that.points
                && Double.compare(bandwidthAdjust, that.bandwidthAdjust) == 0
                && Double.compare(cut, that.cut) == 0
                && Objects.equals(bandwidth, that.bandwidth)
                && Objects.equals(lowerBound, that.lowerBound)
                && Objects.equals(upperBound, that.upperBound);
    }

    @Override
    public int hashCode() {
        int result = points;
        result = 31 * result + Objects.hashCode(bandwidth);
        result = 31 * result + Double.hashCode(bandwidthAdjust);
        result = 31 * result + Double.hashCode(cut);
        result = 31 * result + Objects.hashCode(lowerBound);
        result = 31 * result + Objects.hashCode(upperBound);
        return result;
    }

    @Override
    public String toString() {
        return "ViolinCalculator[points=" + points + ", bandwidth=" + bandwidth
                + ", bandwidthAdjust=" + bandwidthAdjust + ", cut=" + cut
                + ", lowerBound=" + lowerBound + ", upperBound=" + upperBound + "]";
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
     * @throws IllegalArgumentException if any finite sample lies outside the domain,
     *                                  the effective bandwidth is invalid,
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

        double min = samples[0];
        double max = samples[n - 1];
        if (lowerBound != null && min < lowerBound) {
            throw new IllegalArgumentException("Sample minimum " + min + " is below " + lowerBound);
        }
        if (upperBound != null && max > upperBound) {
            throw new IllegalArgumentException("Sample maximum " + max + " is above " + upperBound);
        }
        BoxAndWhiskerItem stats = BoxAndWhiskerCalculator.calculateBoxAndWhiskerStatistics(
                Arrays.stream(samples).boxed().toList());

        if (min == max) {
            return new ViolinItem(samples, new double[]{min}, new double[]{0}, 0, stats);
        }

        // Determine the effective bandwidth.
        double h;
        if (bandwidth != null) {
            h = bandwidth;
        } else if (points == ADAPTIVE) {
            h = estimatedBandwidthSorted(samples);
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
        if (lowerBound != null) start = Math.max(start, lowerBound);
        if (upperBound != null) end = Math.min(end, upperBound);
        if (!Double.isFinite(end - start)) {
            throw new IllegalArgumentException("Nonfinite KDE grid span.");
        }
        int count = points == ADAPTIVE ? calculatePointCount(start, end, h) : points;
        double[] grid = ArrayUtils.linspace(start, end, count);
        // Evaluate the Gaussian KDE
        double[] densities = KernelDensityEstimator.evaluate(samples, grid, h);

        return new ViolinItem(samples, grid, densities, h, stats);
    }
}
