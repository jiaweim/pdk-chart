package pdk.chart.data.bio;

import pdk.chart.data.xy.AbstractXYDataset;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * An XY dataset for volcano plots. Each observation supplies its signed
 * effect size as x and the negative base-10 logarithm of its p-value as y.
 * Use {@link #getItem(int, int)} to access the original p-value, ID and label.
 *
 * <p>Series 0 contains highlighted observations and series 1 contains all
 * remaining observations. In directional mode, highlighted observations with
 * negative effects move to series 2. Zero stays in series 0 if selected.
 * Empty series are retained to keep renderer indices stable.</p>
 *
 * <p>Each series preserves input order and duplicates. Item indices are
 * local to a series and may change after regrouping.</p>
 *
 * @see VolcanoItem
 */
public final class VolcanoDataset extends AbstractXYDataset<String> {

    @Serial
    private static final long serialVersionUID = 2L;

    /**
     * Snapshot in input order.
     */
    private List<VolcanoItem> source = List.of();

    /**
     * Series 0: all highlighted items, or only nonnegative ones in directional mode.
     */
    private List<VolcanoItem> highlighted = List.of();

    /**
     * Series 1: observations that do not match the highlight predicate.
     */
    private List<VolcanoItem> unhighlighted = List.of();

    /**
     * Series 2: highlighted negative effects in directional mode.
     */
    private List<VolcanoItem> negativeHighlights = List.of();

    /**
     * Whether series 2 is present, even when it is empty.
     */
    private boolean directional;

    /**
     * Creates an empty dataset with two series.
     */
    public VolcanoDataset() {}

    /**
     * Creates a dataset with all observations in series 1.
     *
     * @param observations the observations in input order
     * @throws NullPointerException if the list or any element is null
     */
    public VolcanoDataset(List<VolcanoItem> observations) {
        source = List.copyOf(observations);
        unhighlighted = source;
    }

    /**
     * Returns an immutable snapshot of all observations in input order.
     * Subsequent updates leave previously returned lists unchanged.
     *
     * @return the observations, possibly empty
     */
    public List<VolcanoItem> getObservations() {
        return source;
    }

    /**
     * Replaces the observations and rebuilds the series. The predicate is
     * evaluated once per input occurrence and is never retained. If it
     * throws, the previous grouping remains in place.
     * A successful update fires one dataset change event when notifications
     * are enabled.
     *
     * <p>For example, to regroup existing observations by effect direction:</p>
     * <pre>{@code
     * dataset.setObservations(dataset.getObservations(),
     *         v -> v.getPValue() < 0.05 && Math.abs(v.getEffectSize()) > 1, true);
     * }</pre>
     *
     * @param observations the observations to copy, in input order
     * @param highlight    selects observations for highlighting
     * @param directional  whether to separate negative highlighted effects
     * @throws NullPointerException if either reference or any observation is null
     */
    public void setObservations(List<VolcanoItem> observations,
            Predicate<? super VolcanoItem> highlight, boolean directional) {
        Objects.requireNonNull(highlight, "highlight");

        List<VolcanoItem> copy = List.copyOf(observations);
        List<VolcanoItem> hits = new ArrayList<>();
        List<VolcanoItem> rest = new ArrayList<>();
        List<VolcanoItem> negative = new ArrayList<>();
        for (VolcanoItem point : copy) {
            if (!highlight.test(point)) {
                rest.add(point);
            } else if (directional && point.getEffectSize() < 0) {
                negative.add(point);
            } else {
                hits.add(point);
            }
        }
        source = copy;
        highlighted = List.copyOf(hits);
        unhighlighted = List.copyOf(rest);
        negativeHighlights = List.copyOf(negative);
        this.directional = directional;
        fireDatasetChanged();
    }

    /**
     * Returns the number of series, including empty ones.
     *
     * @return three in directional mode, otherwise two
     */
    @Override
    public int getSeriesCount() {
        return directional ? 3 : 2;
    }

    /**
     * Returns the legend key for a series.
     *
     * @param series the zero-based series index
     * @return the series name
     * @throws IndexOutOfBoundsException if the index is invalid
     */
    @Override
    public String getSeriesKey(int series) {
        Objects.checkIndex(series, getSeriesCount());
        if (series == 1) return "Dataset";
        if (!directional) return "Point(s) of interest";
        return series == 0 ? "Positive effect" : "Negative effect";
    }

    private List<VolcanoItem> getSeriesItems(int series) {
        Objects.checkIndex(series, getSeriesCount());
        return switch (series) {
            case 0 -> highlighted;
            case 1 -> unhighlighted;
            default -> negativeHighlights;
        };
    }

    /**
     * Returns the number of observations in a series.
     *
     * @param series the zero-based series index
     * @return the number of observations
     * @throws IndexOutOfBoundsException if the index is invalid
     */
    @Override
    public int getItemCount(int series) {
        return getSeriesItems(series).size();
    }

    /**
     * Returns the original observation at the specified position.
     *
     * @param series the zero-based series index
     * @param item   the zero-based index within the series
     * @return the original observation
     * @throws IndexOutOfBoundsException if either index is invalid
     */
    public VolcanoItem getItem(int series, int item) {
        return getSeriesItems(series).get(item);
    }

    /**
     * Returns the signed effect size at the specified position.
     *
     * @param series the zero-based series index
     * @param item   the zero-based index within the series
     * @return the signed effect size
     * @throws IndexOutOfBoundsException if either index is invalid
     */
    @Override
    public Number getX(int series, int item) {
        return getItem(series, item).getEffectSize();
    }

    /**
     * Returns the negative base-10 logarithm of the p-value at the specified position.
     *
     * @param series the zero-based series index
     * @param item   the zero-based index within the series
     * @return the negative base-10 logarithm of the p-value
     * @throws IndexOutOfBoundsException if either index is invalid
     */
    @Override
    public Number getY(int series, int item) {
        return getItem(series, item).getNegativeLog10PValue();
    }
}