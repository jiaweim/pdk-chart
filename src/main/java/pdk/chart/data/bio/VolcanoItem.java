package pdk.chart.data.bio;

import org.jspecify.annotations.Nullable;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * An immutable observation in a volcano plot. The horizontal coordinate
 * is the signed effect size, and the vertical coordinate is the negative
 * base-10 logarithm of the supplied p-value.
 * <p>
 * The effect size may be a log2 fold change, a regression coefficient
 * or another signed measure. The p-value may be raw or adjusted and must
 * be supplied before logarithmic transformation. Significance thresholds
 * belong to the chart and can change independently of this item.
 * <pre>
 * {@code
 * VolcanoItem item = new VolcanoItem(-1.5, 0.001, "ID-1", "TP53");
 * double x = item.getEffectSize();          // -1.5
 * double y = item.getNegativeLog10PValue(); // 3.0
 * }
 * </pre>
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 17 Dec 2026, 9:57 AM
 */
public final class VolcanoItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * Signed effect size in the units of the input data.
     */
    private final double effectSize;

    /**
     * Untransformed probability in (0, 1].
     */
    private final double pValue;

    /**
     * Optional observation identifier.
     */
    private final @Nullable String id;

    /**
     * Optional display label supplied by the caller.
     */
    private final @Nullable String label;

    /**
     * Creates an item without an identifier or label.
     *
     * @param effectSize the finite signed effect size
     * @param pValue     the untransformed p-value in (0, 1]
     * @throws IllegalArgumentException if either numeric argument is invalid
     */
    public VolcanoItem(double effectSize, double pValue) {
        this(effectSize, pValue, null, null);
    }

    /**
     * Creates an item with an identifier that also serves as its display label.
     *
     * @param effectSize the finite signed effect size
     * @param pValue     the untransformed p-value in (0, 1]
     * @param id         the identifier, or null if unavailable
     * @throws IllegalArgumentException if either numeric argument is invalid
     */
    public VolcanoItem(double effectSize, double pValue, @Nullable String id) {
        this(effectSize, pValue, id, null);
    }

    /**
     * Creates an item with optional metadata. A p-value of zero is rejected
     * because its logarithm would produce a nonfinite coordinate.
     *
     * @param effectSize the finite signed effect size
     * @param pValue     the untransformed p-value in (0, 1]
     * @param id         the identifier, such as a variant ID, or null
     * @param label      the display label, such as a gene symbol, or null
     * @throws IllegalArgumentException if the effect size is nonfinite or
     *                                  the p-value is outside (0, 1] or NaN
     */
    public VolcanoItem(double effectSize, double pValue,
            @Nullable String id, @Nullable String label) {
        if (!Double.isFinite(effectSize)) {
            throw new IllegalArgumentException("Effect size must be finite.");
        }
        if (!(pValue > 0.0 && pValue <= 1.0)) {
            throw new IllegalArgumentException("Expected 0 < pValue <= 1.");
        }
        this.effectSize = effectSize;
        this.pValue = pValue;
        this.id = id;
        this.label = label;
    }

    /**
     * Returns the horizontal coordinate.
     *
     * @return the signed effect size
     */
    public double getEffectSize() {
        return effectSize;
    }

    /**
     * Returns the original probability.
     *
     * @return the p-value before logarithmic transformation
     */
    public double getPValue() {
        return pValue;
    }

    /**
     * Returns the vertical coordinate, with zero for a p-value of one.
     *
     * @return the value of {@code -log10(pValue)}
     */
    public double getNegativeLog10PValue() {
        return pValue == 1.0 ? 0.0 : -Math.log10(pValue);
    }

    /**
     * Returns the identifier as supplied.
     *
     * @return the identifier, possibly null
     */
    public @Nullable String getId() {
        return id;
    }

    /**
     * Returns the supplied label without applying a fallback.
     *
     * @return the label, possibly null
     * @see #getDisplayLabel()
     */
    public @Nullable String getLabel() {
        return label;
    }

    /**
     * Selects text for a point annotation. Blank labels and identifiers
     * are treated as missing. The stored metadata remains unchanged.
     *
     * @return the first nonblank label or identifier, or the empty string
     */
    public String getDisplayLabel() {
        if (label != null && !label.isBlank()) {
            return label;
        }
        return id != null && !id.isBlank() ? id : "";
    }

    /**
     * Compares both numeric values and both metadata fields.
     *
     * @param obj the object to compare, possibly null
     * @return true if all four fields are equal
     */
    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof VolcanoItem other)) return false;
        return Double.compare(effectSize, other.effectSize) == 0
                && Double.compare(pValue, other.pValue) == 0
                && Objects.equals(id, other.id)
                && Objects.equals(label, other.label);
    }

    @Override
    public int hashCode() {
        int result = Double.hashCode(effectSize);
        result = 31 * result + Double.hashCode(pValue);
        result = 31 * result + Objects.hashCode(id);
        return 31 * result + Objects.hashCode(label);
    }

    @Override
    public String toString() {
        return "VolcanoItem[effectSize=" + effectSize + ", pValue=" + pValue
                + ", id=" + id + ", label=" + label + "]";
    }
}
