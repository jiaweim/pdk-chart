package pdk.chart.ms;

import pdk.chart.api.PublicCloneable;
import pdk.chart.data.general.AbstractDataset;
import pdk.chart.data.general.DatasetChangeEvent;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A dataset that stores a character sequence.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 09 Jun 2026, 10:52 AM
 */
public class PeptideDataset extends AbstractDataset
        implements Cloneable, PublicCloneable, Serializable {

    @Serial
    private static final long serialVersionUID = 3123738141774294224L;

    private char[] value;
    private boolean[] marked;
    private List<PeptideAnnotation> annotations = new ArrayList<>();

    /**
     * Create a new dataset, initially empty.
     */
    public PeptideDataset() {
        this(null);
    }

    /**
     * Create a new dataset with the specified value.
     *
     * @param value the initial value.
     */
    public PeptideDataset(char[] value) {
        super();
        this.value = value;
        if (value != null) {
            this.marked = new boolean[value.length];
            Arrays.fill(this.marked, false);
        }
    }

    /**
     * Create a new dataset with the specified value.
     *
     * @param value the initial value.
     */
    public PeptideDataset(char[] value, boolean[] marked) {
        super();
        this.value = value;
        this.marked = marked;
    }

    /**
     * Add a new {@link PeptideAnnotation}.
     *
     * @param annotation {@link PeptideAnnotation}.
     */
    public void addAnnotation(PeptideAnnotation annotation) {
        this.annotations.add(annotation);
        notifyListeners(new DatasetChangeEvent(this, this));
    }

    /**
     * Add a new {@link PeptideAnnotation}.
     *
     * @param annotations {@link PeptideAnnotation}.
     */
    public void addAnnotations(PeptideAnnotation... annotations) {
        this.annotations.addAll(Arrays.asList(annotations));
        notifyListeners(new DatasetChangeEvent(this, this));
    }

    /**
     * Return annotations.
     *
     * @return an unmodifiable view of the annotation list.
     */
    public List<PeptideAnnotation> getAnnotations() {
        return Collections.unmodifiableList(annotations);
    }

    /**
     * Return the value.
     *
     * @return a defensive copy of the value (never {@code null}).
     */
    public char[] getValue() {
        return value == null ? null : value.clone();
    }

    /**
     * Return the mark array.
     *
     * @return a defensive copy of the mark array (never {@code null}).
     */
    public boolean[] getMarked() {
        return marked == null ? null : marked.clone();
    }

    /**
     * Set the value and sends a {@link DatasetChangeEvent} to all registered listeners.
     *
     * @param value the new value ({@code null} permitted).
     */
    public void setValue(char[] value) {
        this.value = value;
        if (value != null) {
            this.marked = new boolean[value.length];
            Arrays.fill(this.marked, false);
        }
        notifyListeners(new DatasetChangeEvent(this, this));
    }

    /**
     * Set the value and sends a {@link DatasetChangeEvent} to all registered listeners.
     *
     * @param value  values
     * @param marked Whether to perform marking
     */
    public void setValue(char[] value, boolean[] marked) {
        this.value = value;
        this.marked = marked;
        notifyListeners(new DatasetChangeEvent(this, this));
    }

    /**
     * Return the dataset size.
     *
     * @return dataset size.
     */
    public int size() {
        if (value == null)
            return 0;
        return value.length;
    }

    /**
     * Whether the dataset is empty
     *
     * @return true if this dataset is empty.
     */
    public boolean isEmpty() {
        return value == null || value.length == 0;
    }

    @Override
    public final boolean equals(Object o) {
        if (!(o instanceof PeptideDataset that)) return false;

        return Arrays.equals(value, that.value)
                && Arrays.equals(marked, that.marked)
                && annotations.equals(that.annotations);
    }

    @Override
    public int hashCode() {
        int result = Arrays.hashCode(value);
        result = 31 * result + Arrays.hashCode(marked);
        result = 31 * result + annotations.hashCode();
        return result;
    }

    @Override
    public PeptideDataset clone() {
        try {
            PeptideDataset copy = (PeptideDataset) super.clone();
            copy.value = value == null ? null : value.clone();
            copy.marked = marked == null ? null : marked.clone();
            copy.annotations = new ArrayList<>(annotations);
            return copy;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
    }
}
