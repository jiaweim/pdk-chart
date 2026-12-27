package pdk.chart.data.xy;

/**
 * Scatter observations with independent optional color and size channels.
 * Series indices and item indices are zero-based. A missing channel returns
 * NaN. The XYZ view exposes color when present, otherwise size. Consumers
 * needing both channels should use their explicit accessors.
 *
 * @param <S> series key type
 * @see DefaultScatterDataset
 */
public interface ScatterDataset<S extends Comparable<S>> extends XYZDataset<S> {
    /**
     * Tests for a numeric color column.
     *
     * @return true even if the supplied column contains only missing values
     */
    boolean hasColorValues();

    /**
     * Tests for a numeric size column.
     *
     * @return true if sizes were supplied
     */
    boolean hasSizeValues();

    /**
     * Looks up an observation in the original input.
     *
     * @param series series index
     * @param item   index within that series
     * @return the raw color value, or NaN if absent
     */
    double getColorValue(int series, int item);

    /**
     * Looks up an observation in the original input.
     *
     * @param series series index
     * @param item   index within that series
     * @return the raw size, or NaN if absent
     */
    double getSizeValue(int series, int item);

    /**
     * Looks up an observation in the original input.
     *
     * @param series series index
     * @param item   index within that series
     * @return the zero-based row index before grouping
     */
    int getSourceIndex(int series, int item);
}
