package pdk.chart.axis;

/**
 * Selects the major tick label format for a {@link NumberAxis}.
 * A non-null {@link NumberAxis#getNumberFormatOverride()} takes precedence
 * over every mode. The mode changes neither tick positions nor data values.
 * Scientific labels carry their own exponents. No shared multiplier is drawn.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 29 Dec 2026, 11:45 AM
 */
public enum NumberFormatMode {

    /**
     * Delegates to the current tick unit, including its locale and any
     * custom formatting. This is the default for a new number axis.
     */
    STANDARD,

    /**
     * Uses one format for the visible range. Scientific notation applies
     * when the decimal exponent of the largest absolute endpoint reaches
     * either inclusive limit. Otherwise labels use ordinary decimal notation.
     * Both limits can be changed with {@link NumberAxis#setExponentLimits(int, int)}.
     */
    AUTO,

    /**
     * Uses scientific notation for every nonzero major tick, regardless
     * of the range. Zero is rendered without an exponent.
     */
    SCIENTIFIC
}
