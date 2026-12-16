package pdk.chart.data.statistics;

import java.io.Serial;
import java.io.Serializable;
import java.util.Arrays;

/**
 * Stores the sorted observations, box-and-whisker statistics and sampled
 * kernel density estimate (KDE) for one violin.
 * <p>
 * Sample indices refer to observations, including duplicates. Grid indices
 * refer to evaluation points and their corresponding densities. These two
 * sequences generally have different lengths.
 * <p>
 * A constant sample, including a single observation, is represented by one
 * grid point at the observed value. Its bandwidth, density and area are zero.
 * This is a drawing convention for a degenerate distribution.
 * <p>
 * Instances produced by {@link ViolinCalculator} are immutable. The
 * calculator supplies a stable statistical summary and the arrays are
 * copied on construction.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 15 Dec 2026, 6:47 PM
 */
public final class ViolinItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Finite observations in nondecreasing order.
     */
    private final double[] samples;

    /**
     * Grid coordinates in strictly increasing order.
     */
    private final double[] values;

    /**
     * Density at each grid coordinate.
     */
    private final double[] densities;

    /**
     * Effective kernel bandwidth in observation units.
     */
    private final double bandwidth;

    /**
     * Largest sampled density.
     */
    private final double maxDensity;

    /**
     * Integral of the piecewise linear density over the grid.
     */
    private final double area;

    /**
     * Statistical summary of the observations.
     */
    private final BoxAndWhiskerItem statistics;

    /**
     * Creates a violin from a sorted sample and a sampled density curve.
     * The caller must supply a matching statistical summary whose contents,
     * including its outlier list, will remain unchanged.
     *
     * @param samples    nonempty, sorted finite observations
     * @param values     nonempty, strictly increasing finite grid coordinates
     * @param densities  finite, nonnegative densities, one per coordinate
     * @param bandwidth  positive finite bandwidth, or zero for a constant sample
     * @param statistics the statistical summary, retained by reference
     * @throws NullPointerException     if any reference argument is null
     * @throws IllegalArgumentException if the sample, grid, densities or
     *                                  bandwidth are invalid, or a nonconstant curve cannot be normalized
     */
    ViolinItem(double[] samples, double[] values, double[] densities,
            double bandwidth, BoxAndWhiskerItem statistics) {
        this.samples = samples;
        this.values = values;
        this.densities = densities;
        this.bandwidth = bandwidth;
        this.statistics = statistics;

        if (this.samples.length == 0 || this.values.length == 0
                || this.values.length != this.densities.length) {
            throw new IllegalArgumentException("Expected observations and matching nonempty grid arrays.");
        }
        for (int i = 0; i < this.samples.length; i++) {
            if (!Double.isFinite(this.samples[i])
                    || (i > 0 && this.samples[i] < this.samples[i - 1])) {
                throw new IllegalArgumentException("Samples must be finite and sorted.");
            }
        }

        boolean constant = this.samples[0] == this.samples[this.samples.length - 1];
        if (constant) {
            if (this.values.length != 1 || this.values[0] != this.samples[0]
                    || this.densities[0] != 0.0 || bandwidth != 0.0) {
                throw new IllegalArgumentException("Invalid constant-sample representation.");
            }
            maxDensity = 0.0;
            area = 0.0;
            return;
        }
        if (this.values.length < 2 || !Double.isFinite(bandwidth) || bandwidth <= 0.0) {
            throw new IllegalArgumentException("Expected a positive finite bandwidth and at least two grid points.");
        }
        double peak = 0.0;
        double integral = 0.0;
        for (int i = 0; i < this.values.length; i++) {
            double x = this.values[i];
            double y = this.densities[i];

            if (!Double.isFinite(x) || !Double.isFinite(y) || y < 0.0) {
                throw new IllegalArgumentException("Invalid grid coordinate or density at index " + i);
            }
            peak = Math.max(peak, y);
            if (i > 0) {
                double width = x - this.values[i - 1];
                if (!(width > 0.0) || !Double.isFinite(width)) {
                    throw new IllegalArgumentException("Grid spacing must be positive and finite at index " + i);
                }
                double previous = this.densities[i - 1];
                double average = previous + (y - previous) * 0.5;
                integral += width * average;
            }
        }
        if (!(integral > 0.0) || !Double.isFinite(integral)
                || !Double.isFinite(peak / integral)) {
            throw new IllegalArgumentException("Cannot normalize KDE. Check grid resolution and bandwidth.");
        }
        maxDensity = peak;
        area = integral;
    }

    /**
     * Returns the number of observations, including duplicates.
     *
     * @return the number of observations
     */
    public int getCount() {
        return samples.length;
    }

    /**
     * Returns a defensive copy of the sorted observations.
     *
     * @return a defensive copy of the sorted observations (a new array on each call)
     */
    public double[] getSamples() {
        return samples.clone();
    }

    /**
     * Returns the observation at the specified sample index.
     *
     * @param i zero-based sample index
     * @return the observation at the specified sample index
     * @throws IndexOutOfBoundsException if {@code i < 0} or {@code i >= getCount()}
     */
    public double getSample(int i) {
        return samples[i];
    }

    /**
     * Returns the number of density evaluation points.
     *
     * @return the number of density evaluation points
     */
    public int getPointCount() {
        return values.length;
    }

    /**
     * Returns the coordinate at the specified grid index.
     *
     * @param i zero-based grid index
     * @return the coordinate at the specified grid index
     * @throws IndexOutOfBoundsException if {@code i < 0} or {@code i >= getPointCount()}
     */
    public double getValue(int i) {
        return values[i];
    }

    /**
     * Returns the sampled density at the specified grid index.
     *
     * @param i zero-based grid index
     * @return the sampled density at the specified grid index
     * @throws IndexOutOfBoundsException if {@code i < 0} or {@code i >= getPointCount()}
     */
    public double getDensity(int i) {
        return densities[i];
    }

    /**
     * Returns the largest density on the grid, which may miss a peak between grid points.
     *
     * @return the largest density on the grid
     */
    public double getMaxDensity() {
        return maxDensity;
    }

    /**
     * Returns the effective bandwidth after adjustment, or zero for a constant sample.
     *
     * @return the effective bandwidth after adjustment
     */
    public double getBandwidth() {
        return bandwidth;
    }

    /**
     * Returns the area under the sampled curve computed by the trapezoidal rule.
     * The grid covers a finite interval, so the area need not equal one.
     * A constant sample has zero area.
     *
     * @return the area under the sampled curve computed by the trapezoidal rule
     */
    public double getArea() {
        return area;
    }

    /**
     * Returns the box-and-whisker summary of the observations.
     *
     * @return the box-and-whisker summary of the observations
     */
    public BoxAndWhiskerItem getStatistics() {
        return statistics;
    }

    /**
     * Evaluates the piecewise linear curve through the sampled densities.
     * A grid coordinate returns its stored density. Between coordinates,
     * this method interpolates the adjacent densities in logarithmic lookup
     * time without recomputing the KDE.
     *
     * @param x coordinate in the same units as the observations
     * @return the interpolated density, zero outside the grid or for a
     * constant sample, or {@link Double#NaN} if the argument is NaN
     * @see #getDensity(int)
     */
    public double densityAt(double x) {
        if (Double.isNaN(x)) {
            return Double.NaN;
        }
        if (x < values[0] || x > values[values.length - 1]) {
            return 0.0;
        }

        int i = Arrays.binarySearch(values, x);
        if (i >= 0) {
            return densities[i];
        }
        i = -i - 1;
        if (i == 0 || i == values.length)
            return 0;

        double t = (x - values[i - 1]) / (values[i] - values[i - 1]);
        return densities[i - 1] + t * (densities[i] - densities[i - 1]);
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof ViolinItem v
                && Double.compare(bandwidth, v.bandwidth) == 0
                && Arrays.equals(samples, v.samples)
                && Arrays.equals(values, v.values)
                && Arrays.equals(densities, v.densities)
                && statistics.equals(v.statistics);
    }

    @Override
    public int hashCode() {
        int hash = Arrays.hashCode(samples);
        hash = 31 * hash + Arrays.hashCode(values);
        hash = 31 * hash + Arrays.hashCode(densities);
        hash = 31 * hash + Double.hashCode(bandwidth);
        return 31 * hash + statistics.hashCode();
    }
}
