package pdk.chart.data.statistics;


/**
 * A utility class for univariate kernel density estimation (KDE) using
 * a Gaussian kernel.
 * <p>
 * Kernel density estimation is a non-parametric method for estimating
 * the probability density function of a continuous random variable
 * from a finite set of observations.
 * <p>
 * Given a sample of {@code n} observations and a positive bandwidth
 * {@code h}, the kernel density estimate at a point {@code x} is
 * defined as:
 * <pre>
 * f(x) = (1 / (n * h)) * sum(K((x - x_i) / h))
 * </pre>
 * where {@code K} is the standard Gaussian kernel:
 * <pre>
 * K(u) = exp(-u² / 2) / sqrt(2 * pi)
 * </pre>
 * The bandwidth controls the degree of smoothing. Smaller bandwidths
 * preserve more local features of the sample distribution, while larger
 * bandwidths produce smoother density estimates.
 * <p>
 * This class provides automatic bandwidth estimation using Silverman's
 * rule of thumb and density evaluation at arbitrary points.
 *
 * @see Statistics
 * @see BoxAndWhiskerCalculator
 * @see BoxAndWhiskerItem
 */
public final class KernelDensityEstimator {

    private static final double INV_SQRT_2PI = 1.0 / Math.sqrt(2.0 * Math.PI);

    private KernelDensityEstimator() {}

    /**
     * Estimates the bandwidth for Gaussian kernel density estimation
     * using Silverman's rule of thumb.
     * <p>
     * The bandwidth is calculated as:
     * <pre>
     * h = 0.9 * min(s, IQR / 1.34) * n^(-1/5)
     * </pre>
     * where:
     * <ul>
     *     <li>{@code s} is the sample standard deviation;</li>
     *     <li>{@code IQR} is the interquartile range
     *         ({@code Q3 - Q1});</li>
     *     <li>{@code n} is the number of observations.</li>
     * </ul>
     * The factor {@code 1.34} approximates the interquartile range of
     * the standard normal distribution. Dividing the interquartile range
     * by this factor provides a robust estimate of the standard deviation,
     * reducing the influence of outliers on bandwidth selection.
     * <p>
     * If the supplied interquartile range is not positive, the sample
     * standard deviation alone is used as the scale estimate.
     * <p>
     * The supplied interquartile range should be calculated from the same
     * observations as {@code samples}. The samples need not be sorted.
     * <p>
     * If all observations are identical, the estimated bandwidth is zero.
     * The caller should handle this degenerate case before performing
     * kernel density estimation.
     * <p>
     * Reference: Silverman, B. W. (1986).
     * <em>Density Estimation for Statistics and Data Analysis</em>.
     * Chapman and Hall, p. 48, equation (3.31).
     *
     * @param samples the sample observations, containing at least two
     *                finite values
     * @param iqr     the interquartile range of the sample, calculated
     *                as the third quartile minus the first quartile
     * @return the estimated bandwidth, expressed in the same units
     * as the sample observations
     * @throws NullPointerException     if {@code samples} is {@code null}
     * @throws IllegalArgumentException if {@code samples} contains
     *                                  fewer than two observations
     * @see Statistics#standardDeviation(double[])
     * @see #evaluate(double[], double[], double)
     */
    public static double estimateBandwidth(double[] samples, double iqr) {
        if (!Double.isFinite(iqr) || iqr < 0) {
            throw new IllegalArgumentException(
                    "The interquartile range must be finite and non-negative.");
        }

        int n = samples.length;
        double sd = Statistics.standardDeviation(samples);

        double scale = iqr > 0
                ? Math.min(sd, iqr / 1.349)
                : sd;

        // Silverman's rule of thumb
        return 0.9 * scale * Math.pow(n, -0.2);
    }

    /**
     * Evaluates the Gaussian kernel density estimate of the supplied
     * sample at the specified points using a fixed bandwidth.
     * <p>
     * For each evaluation point {@code x}, the estimated probability
     * density is calculated as:
     * <pre>
     * f(x) = sum(exp(-0.5 * ((x - x_i) / h)²))
     *        / (n * h * sqrt(2 * pi))
     * </pre>
     * where {@code x_i} denotes an individual observation, {@code n}
     * is the sample size, and {@code h} is the kernel bandwidth.
     * <p>
     * Each observation contributes a Gaussian density centered at the
     * observation with a standard deviation of {@code h}. All
     * observations are assigned equal weights.
     * <p>
     * The evaluation points may be specified in any order and need not
     * be evenly spaced. They may also lie outside the range of the
     * sample observations. The order of the evaluation points is
     * preserved in the returned array.
     * <p>
     * The returned values represent probability densities and may
     * exceed {@code 1.0}. The estimated density integrates to one over
     * the entire real line, but is not renormalized over the supplied
     * evaluation interval.
     * <p>
     * Neither input array is modified. If {@code points} is empty,
     * an empty array is returned.
     * <p>
     * This method requires O(n * m) time and O(m) space for the
     * returned array, where {@code n} is the number of observations
     * and {@code m} is the number of evaluation points.
     *
     * @param samples the non-empty array of finite sample observations
     * @param points  the finite points at which to evaluate the density
     * @param h       the kernel bandwidth, which must be finite and
     *                strictly positive
     * @return a new array of estimated probability densities, where
     * the value at index {@code i} corresponds to
     * {@code points[i]}
     * @throws NullPointerException     if {@code samples} or {@code points}
     *                                  is {@code null}
     * @throws IllegalArgumentException if {@code samples} is empty,
     *                                  either array contains a non-finite
     *                                  value, or {@code h} is non-finite
     *                                  or non-positive
     */
    public static double[] evaluate(double[] samples, double[] points, double h) {
        if (samples.length == 0 || !(h > 0 && Double.isFinite(h)))
            throw new IllegalArgumentException("Invalid samples or bandwidth");

        for (double x : samples)
            if (!Double.isFinite(x)) throw new IllegalArgumentException("Nonfinite sample");

        double factor = INV_SQRT_2PI / samples.length / h;

        double[] result = new double[points.length];
        for (int i = 0; i < points.length; i++) {
            if (!Double.isFinite(points[i])) {
                throw new IllegalArgumentException("Invalid grid");
            }
            double sum = 0;
            for (double x : samples) {
                double u = (points[i] - x) / h;
                sum += Math.exp(-0.5 * u * u);
            }
            result[i] = sum * factor;
        }
        return result;
    }
}
