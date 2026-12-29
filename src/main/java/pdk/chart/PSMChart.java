package pdk.chart;

import org.jspecify.annotations.Nullable;
import pdk.chart.api.RectangleInsets;
import pdk.chart.axis.NumberAxis;
import pdk.chart.axis.NumberFormatMode;
import pdk.chart.data.general.DatasetChangeEvent;
import pdk.chart.data.general.DatasetChangeListener;
import pdk.chart.data.xy.XYDataset;
import pdk.chart.data.xy.XYSeries;
import pdk.chart.data.xy.XYSeriesCollection;
import pdk.chart.ms.*;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.plot.XYPlot;
import pdk.chart.renderer.xy.XYLineAndShapeRenderer;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;


/**
 * Displays a spectrum, optional peptide annotations and an optional mass
 * error panel sharing the m/z axis. The panel is enabled by default and
 * appears only when at least one observation has both a finite m/z and a finite mass error. Zero is a
 * valid error. Series without errors still contribute all their peaks.
 * <p>
 * The spectrum intensity axis defaults to {@link NumberFormatMode#AUTO}.
 * Each scientific label includes its own exponent. The m/z and mass error
 * axes keep their independent formatting. A custom intensity axis formatter
 * takes precedence over the mode.
 * <p>
 * Supply a tolerance to label the error axis and fix its symmetric limits.
 * Values must already use that unit. No ppm/Da conversion is performed.
 * Without a tolerance the chart calculates a symmetric range from the
 * observed errors and uses a unit-neutral label.
 * <pre>{@code
 * var chart = new PSMChart(dataset, ToleranceType.ppm(20));
 * chart.setMassErrorVisible(false); // spectrum only
 * chart.setMassErrorVisible(true);  // restore if errors are available
 * chart.show(1000, 650);
 * }</pre>
 * The root plot is an {@link MSPlot}. Inherited dataset, range and renderer
 * accessors operate on the spectrum. Use {@link #getMassErrorPlot()} for
 * the lower plot. Use the dataset setters to replace the displayed data.
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 31 Jul 2026, 10:04 AM
 */
public class PSMChart extends XYChart implements DatasetChangeListener {

    /**
     * Optional source container observed for component replacement.
     */
    private @Nullable PSMDataset source;

    /**
     * User override. False retains automatic display for older serialized charts.
     */
    private boolean massErrorHidden;

    /**
     * Detached lower plot, retained only while hidden and data are available.
     */
    private XYPlot<SeriesType> hiddenErrorPlot;

    /**
     * Explicit half-range, or NaN for automatic error limits.
     */
    private double limit = Double.NaN;
    /**
     * Label of the error axis.
     */
    private String errorLabel = "Mass error";
    /**
     * Null selects automatic labeling for a single series without mass errors.
     */
    private Boolean autoLabels;

    /**
     * Creates the peak subplot during XYChart construction. No subclass
     * fields are needed until the parent constructor has returned.
     */
    @Override
    protected void initRenderer() {
        PSMPlot peaks = new PSMPlot();
        layout().add(peaks, 1);
        plot_ = peaks;
        renderer0_ = peaks.getRenderer();
    }

    @SuppressWarnings("unchecked")
    private MSPlot<SeriesType> layout() {
        return (MSPlot<SeriesType>) getPlot();
    }

    private static MSPlot<SeriesType> createLayout() {
        NumberAxis mz = new NumberAxis("m/z");
        mz.setAutoRangeIncludesZero(false);
        mz.setNumberFormatOverride(new DecimalFormat("0.######",
                DecimalFormatSymbols.getInstance(Locale.ROOT)));
        MSPlot<SeriesType> plot = new MSPlot<>(mz);
        plot.setGap(10);
        return plot;
    }

    /**
     * Creates an empty chart for later population. Prefer this overload to
     * a bare null literal, which is ambiguous between the two dataset types.
     */
    public PSMChart() {
        this(null, null, null);
    }

    /**
     * Creates a spectrum without a peptide sequence.
     *
     * @param spectrum peak data, optionally including errors
     */
    public PSMChart(@Nullable SpectrumDataset spectrum) {
        this(null, spectrum, null);
    }

    /**
     * Creates a spectrum with an optional error scale and no peptide sequence.
     *
     * @param spectrum  peak data, optionally including mass errors
     * @param tolerance symmetric error half-range and unit, or null for automatic limits
     */
    public PSMChart(@Nullable SpectrumDataset spectrum, @Nullable ToleranceType tolerance) {
        this(null, spectrum, tolerance);
    }

    /**
     * Creates a chart with automatic error limits.
     *
     * @param dataset peptide and spectrum container, or {@code null} for an empty chart
     */
    public PSMChart(@Nullable PSMDataset dataset) {
        this(dataset, null);
    }

    /**
     * Creates a chart using the supplied error units and limits.
     *
     * @param dataset   peptide and spectrum container, or {@code null} for an empty chart
     * @param tolerance optional positive symmetric half-range
     */
    public PSMChart(@Nullable PSMDataset dataset, @Nullable ToleranceType tolerance) {
        this(dataset == null ? null : dataset.getPeptideDataset(),
                dataset == null ? null : dataset.getSpectrumDataset(), tolerance);
        observe(dataset);
    }

    /**
     * Creates a chart with automatic error limits.
     *
     * @param peptide  optional peptide annotations
     * @param spectrum optional spectrum
     */
    public PSMChart(@Nullable PeptideDataset peptide, @Nullable SpectrumDataset spectrum) {
        this(peptide, spectrum, null);
    }

    /**
     * Creates a chart. A tolerance alone never creates an empty error panel.
     *
     * @param peptide   optional peptide annotations
     * @param spectrum  optional spectrum
     * @param tolerance error half-range and unit, or null for automatic limits
     * @throws IllegalArgumentException for a nonpositive or nonfinite limit
     *                                  or a missing unit
     */
    public PSMChart(@Nullable PeptideDataset peptide, @Nullable SpectrumDataset spectrum, @Nullable ToleranceType tolerance) {
        super(null, createLayout(), false);
        setTolerance(tolerance);
        install(peptide, spectrum, true);
    }

    /**
     * Returns the peak subplot in either layout.
     *
     * @return the spectrum plot
     */
    public PSMPlot getSpectrumPlot() {
        return (PSMPlot) plot_;
    }

    /**
     * Returns the renderer responsible for peaks and peak annotations.
     *
     * @return the peak renderer
     */
    @Override
    public PeakRenderer getRenderer() {
        return (PeakRenderer) getSpectrumPlot().getRenderer();
    }

    /**
     * Returns the user's preference for displaying mass errors. This flag
     * remains enabled when no valid observations are available.
     *
     * @return true by default, or the last value passed to the setter
     * @see #hasMassErrorPlot()
     * @see #hasMassErrorData()
     */
    public boolean isMassErrorVisible() {
        return !massErrorHidden;
    }

    /**
     * Enables or suppresses the lower mass error panel. Hiding the panel
     * releases its layout space without modifying the spectrum, peptide,
     * tolerance or peak label settings. Re-enabling it restores the panel
     * if finite m/z and error pairs exist. Otherwise the panel appears
     * automatically when valid data arrive.
     * <p>
     * The preference survives dataset replacement. Repeating the current
     * setting has no effect. A change respects the chart notification flag.
     *
     * @param visible true to allow the error panel, false to show only peaks
     * @see #withMassErrorVisible(boolean)
     * @see #isMassErrorVisible()
     */
    public void setMassErrorVisible(boolean visible) {
        if (visible == isMassErrorVisible())
            return;
        boolean notify = isNotify();
        setNotify(false);
        try {
            massErrorHidden = !visible;
            if (!visible) {
                hiddenErrorPlot = getMassErrorPlot();
                if (hiddenErrorPlot != null) {
                    layout().remove(hiddenErrorPlot);
                }
            } else if (hiddenErrorPlot != null) {
                attachErrorPlot(hiddenErrorPlot);
                hiddenErrorPlot = null;
            }
        } finally {
            setNotify(notify);
        }
    }

    /**
     * Sets the mass error visibility preference and returns this chart.
     * <pre>{@code
     * var chart = new PSMChart(dataset, ToleranceType.ppm(20))
     *         .withMassErrorVisible(false);
     * }</pre>
     *
     * @param visible true for automatic display, false to suppress the panel
     * @return this chart
     * @see #setMassErrorVisible(boolean)
     */
    public PSMChart withMassErrorVisible(boolean visible) {
        setMassErrorVisible(visible);
        return this;
    }

    /**
     * Tests for valid error observations independently of visibility.
     *
     * @return true when at least one finite m/z and mass error pair exists
     */
    public boolean hasMassErrorData() {
        return hiddenErrorPlot != null || hasMassErrorPlot();
    }

    private XYPlot<SeriesType> errorPlot() {
        return hiddenErrorPlot != null ? hiddenErrorPlot : getMassErrorPlot();
    }

    private void attachErrorPlot(XYPlot<SeriesType> lower) {
        lower.setOrientation(layout().getOrientation());
        double height = lower.getPreferredHeight();
        layout().add(lower, height > 0 ? height : 125.0);
    }

    /**
     * Tests whether the chart currently has a lower panel.
     *
     * @return true if finite mass error observations are displayed
     */
    public boolean hasMassErrorPlot() {
        return layout().getSubplots().size() == 2;
    }

    /**
     * Returns the optional error subplot.
     *
     * @return the attached lower plot, or null while hidden or without valid errors
     */
    @SuppressWarnings("unchecked")
    public XYPlot<SeriesType> getMassErrorPlot() {
        return hasMassErrorPlot() ? (XYPlot<SeriesType>) layout().getSubplots().get(1) : null;
    }

    /**
     * Binds the chart to both components and subsequent replacements in
     * the supplied container. Clearing it preserves the visibility preference
     * and tolerance. To clear only the spectrum, use {@link #setDataset(XYDataset)}.
     *
     * @param dataset the new container, or {@code null} to detach the previous container
     *                and clear the peptide, spectrum and mass errors
     */
    public void setPSMDataset(@Nullable PSMDataset dataset) {
        if (dataset == null) {
            setPSMData(null, null);
            return;
        }
        observe(dataset);
        install(dataset.getPeptideDataset(), dataset.getSpectrumDataset(), false);
    }

    private void observe(@Nullable PSMDataset dataset) {
        if (source == dataset)
            return;
        if (source != null) {
            source.removeChangeListener(this);
        }
        source = dataset;
        if (source != null) {
            source.addChangeListener(this);
        }
    }

    /**
     * Refreshes the layout after a spectrum or container notification.
     */
    @Override
    public void datasetChanged(DatasetChangeEvent event) {
        if (source != null && event.getDataset() == source) {
            install(source.getPeptideDataset(), source.getSpectrumDataset(), false);
        } else if (getDataset() instanceof SpectrumDataset spectrum
                && (event.getDataset() == spectrum || event.getDataset() == spectrum.getMZErrorDataset())) {
            install(getSpectrumPlot().getPeptideDataset(), spectrum, false);
        }
    }

    @Override
    public void setDataset(int index, @Nullable XYDataset dataset) {
        if (index == 0) {
            setDataset(dataset);
        } else {
            super.setDataset(index, dataset);
        }
    }

    @Override
    public void clearDatasets() {
        setPSMData(null, null);
        super.clearDatasets();
    }

    /**
     * Replaces the spectrum while retaining the peptide annotations.
     *
     * @param dataset a SpectrumDataset or null to clear the spectrum
     * @throws IllegalArgumentException for other dataset types
     */
    @Override
    public void setDataset(@Nullable XYDataset dataset) {
        if (dataset != null && !(dataset instanceof SpectrumDataset)) {
            throw new IllegalArgumentException("Expected a SpectrumDataset.");
        }
        setPSMData(getSpectrumPlot().getPeptideDataset(), (SpectrumDataset) dataset);
    }

    /**
     * Replaces peptide and spectrum, updating the layout in one chart
     * notification. This detaches any previously bound PSM container.
     * Spectrum change events automatically refresh the lower panel.
     *
     * @param peptide  optional peptide annotations
     * @param spectrum optional spectrum
     */
    public void setPSMData(@Nullable PeptideDataset peptide, @Nullable SpectrumDataset spectrum) {
        observe(null);
        install(peptide, spectrum, false);
    }

    private void install(@Nullable PeptideDataset peptide, @Nullable SpectrumDataset spectrum, boolean initial) {
        var errors = finiteErrors(spectrum);
        boolean notify = isNotify();
        setNotify(false);
        try {
            boolean changed = getDataset() != spectrum;
            if (changed && getDataset() instanceof SpectrumDataset old) {
                old.removeChangeListener(this);
                old.getMZErrorDataset().removeChangeListener(this);
            }
            boolean hasErrors = errors.getSeriesCount() > 0;
            XYPlot<SeriesType> lower = errorPlot();
            if (!hasErrors) {
                if (hasMassErrorPlot()) layout().remove(lower);
                hiddenErrorPlot = null;
            } else if (lower == null) {
                var renderer = new XYLineAndShapeRenderer(false, true);
                lower = new XYPlot<>(errors, null, new NumberAxis(errorLabel), renderer);
                if (massErrorHidden) hiddenErrorPlot = lower;
                else attachErrorPlot(lower);
            } else {
                lower.setDataset(errors);
            }
            // StandardChartTheme clears series paints. Assign ion colors afterwards.
            if (initial) {
                JChart.applyCurrentTheme(this);
                getSpectrumPlot().setAxisOffset(RectangleInsets.ZERO_INSETS);
                getRangeAxis().setLowerMargin(0);
                intensityAxis().setNumberFormatMode(NumberFormatMode.AUTO);
            }
            getSpectrumPlot().setDataset(peptide, spectrum);
            getRenderer().setShowAutoPeakLabels(autoLabels != null ? autoLabels
                    : !hasErrors && (spectrum == null || spectrum.getSeriesCount() <= 1));
            if (hasErrors) {
                styleErrorPlot(lower);
                configureErrorAxis(lower);
            }
            getDomainAxis().configure();
            if (changed && spectrum != null) {
                spectrum.addChangeListener(this);
                spectrum.getMZErrorDataset().addChangeListener(this);
            }
        } finally {
            setNotify(notify);
        }
    }

    private static XYSeriesCollection<SeriesType> finiteErrors(@Nullable SpectrumDataset spectrum) {
        XYSeriesCollection<SeriesType> result = new XYSeriesCollection<>();
        if (spectrum == null)
            return result;
        XYDataset<SeriesType> source = spectrum.getMZErrorDataset();
        for (int s = 0; s < source.getSeriesCount(); s++) {
            SeriesType key = source.getSeriesKey(s);
            if (spectrum.getSeriesIndex(key) < 0)
                continue;
            var valid = new XYSeries<>(key, false, true);
            for (int i = 0; i < source.getItemCount(s); i++) {
                double x = source.getXValue(s, i);
                double y = source.getYValue(s, i);
                if (Double.isFinite(x) && Double.isFinite(y)) {
                    valid.add(x, y, false);
                }
            }
            if (valid.getItemCount() > 0) {
                result.addSeries(valid);
            }
        }
        return result;
    }

    private static void styleErrorPlot(XYPlot<SeriesType> plot) {
        plot.setAxisOffset(RectangleInsets.ZERO_INSETS);
        plot.setRangeZeroBaselineVisible(true);
        plot.setRangeZeroBaselinePaint(Color.GRAY);
        plot.setRangeZeroBaselineStroke(new BasicStroke(1f));
        var renderer = (XYLineAndShapeRenderer) plot.getRenderer();
        renderer.setDrawOutlines(false);
        renderer.setDefaultShapesFilled(true);
        var errors = plot.getDataset();
        for (int i = 0; i < errors.getSeriesCount(); i++) {
            renderer.setSeriesPaint(i, errors.getSeriesKey(i).getColor());
            renderer.setSeriesShape(i, new Rectangle2D.Double(-2, -2, 4, 4));
        }
    }

    /**
     * Changes the error axis without changing the data or converting units.
     * A fixed range may clip points outside the specified tolerance.
     *
     * @param tolerance finite positive half-range and unit, or null for
     *                  a symmetric range with 10 percent padding, defaulting to
     *                  [-1, 1] if every error is zero
     * @throws IllegalArgumentException for an invalid limit or unit
     */
    public void setTolerance(@Nullable ToleranceType tolerance) {
        if (tolerance != null && (!(tolerance.getValue() > 0)
                || !Double.isFinite(tolerance.getValue()) || tolerance.getUnit() == null
                || tolerance.getUnit().isBlank())) {
            throw new IllegalArgumentException("A positive finite tolerance and unit are required.");
        }
        limit = tolerance == null ? Double.NaN : tolerance.getValue();
        errorLabel = tolerance == null ? "Mass error" : tolerance.getUnit();
        var lower = errorPlot();
        if (lower != null) {
            configureErrorAxis(lower);
        }
    }

    private void configureErrorAxis(XYPlot<SeriesType> plot) {
        double bound = limit;
        if (Double.isNaN(bound)) {
            var data = plot.getDataset();
            double max = 0;
            for (int s = 0; s < data.getSeriesCount(); s++) {
                for (int i = 0; i < data.getItemCount(s); i++) {
                    max = Math.max(max, Math.abs(data.getYValue(s, i)));
                }
            }
            bound = max == 0 ? 1 : Math.min(Double.MAX_VALUE, max * 1.1);
        }
        var axis = plot.getRangeAxis();
        axis.setLabel(errorLabel);
        axis.setRange(-bound, bound);
    }

    /**
     * Overrides automatic peak labeling across subsequent dataset changes.
     *
     * @param enabled whether to label peaks automatically
     */
    public void setShowAutoPeakLabels(boolean enabled) {
        autoLabels = enabled;
        getRenderer().setShowAutoPeakLabels(enabled);
        fireChartChanged();
    }

    /**
     * Returns whether automatic m/z labels are currently enabled.
     *
     * @return whether automatic m/z labels are currently enabled
     */
    public boolean isShowAutoPeakLabels() {
        return getRenderer().isShowAutoPeakLabels();
    }

    /**
     * Overrides the automatic m/z labeling policy across dataset changes.
     *
     * @param enabled whether to generate m/z labels for unlabeled peaks
     * @return this chart
     */
    public PSMChart withShowAutoPeakLabels(boolean enabled) {
        setShowAutoPeakLabels(enabled);
        return this;
    }

    /**
     * Returns whether to avoid overlapping labels.
     *
     * @return whether to avoid overlapping labels
     */
    public boolean isAvoidPeakLabelOverlap() {
        return getRenderer().getLabelLayout().isAvoidLabelOverlap();
    }

    /**
     * Sets whether to avoid overlapping labels.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setAvoidLabelOverlap(boolean)
     */
    public void setAvoidPeakLabelOverlap(boolean value) {
        getRenderer().getLabelLayout().setAvoidLabelOverlap(value);
    }

    /**
     * Sets whether to avoid overlapping labels.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withAvoidPeakLabelOverlap(boolean value) {
        setAvoidPeakLabelOverlap(value);
        return this;
    }

    /**
     * Returns whether to consider shifts along the m/z axis.
     *
     * @return whether to consider shifts along the m/z axis
     */
    public boolean isPeakLabelHorizontalShiftAllowed() {
        return getRenderer().getLabelLayout().isAllowHorizontalShift();
    }

    /**
     * Sets whether to consider shifts along the m/z axis.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setAllowHorizontalShift(boolean)
     */
    public void setPeakLabelHorizontalShiftAllowed(boolean value) {
        getRenderer().getLabelLayout().setAllowHorizontalShift(value);
    }

    /**
     * Sets whether to consider shifts along the m/z axis.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelHorizontalShiftAllowed(boolean value) {
        setPeakLabelHorizontalShiftAllowed(value);
        return this;
    }

    /**
     * Returns whether to connect displaced labels to their peaks.
     *
     * @return whether to connect displaced labels to their peaks
     */
    public boolean isPeakLabelLeaderLineVisible() {
        return getRenderer().getLabelLayout().isLeaderLineVisible();
    }

    /**
     * Sets whether to connect displaced labels to their peaks.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setLeaderLineVisible(boolean)
     */
    public void setPeakLabelLeaderLineVisible(boolean value) {
        getRenderer().getLabelLayout().setLeaderLineVisible(value);
    }

    /**
     * Sets whether to connect displaced labels to their peaks.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelLeaderLineVisible(boolean value) {
        setPeakLabelLeaderLineVisible(value);
        return this;
    }

    /**
     * Returns the minimum separation of label boxes in Java2D units.
     *
     * @return minimum separation of label boxes in Java2D units
     */
    public double getPeakLabelGap() {
        return getRenderer().getLabelLayout().getLabelGap();
    }

    /**
     * Sets minimum separation of label boxes in Java2D units.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setLabelGap(double)
     */
    public void setPeakLabelGap(double value) {
        getRenderer().getLabelLayout().setLabelGap(value);
    }

    /**
     * Sets minimum separation of label boxes in Java2D units.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelGap(double value) {
        setPeakLabelGap(value);
        return this;
    }

    /**
     * Returns the initial distance from the peak in Java2D units.
     *
     * @return initial distance from the peak in Java2D units
     */
    public double getPeakLabelOffset() {
        return getRenderer().getLabelLayout().getLabelOffset();
    }

    /**
     * Sets initial distance from the peak in Java2D units.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setLabelOffset(double)
     */
    public void setPeakLabelOffset(double value) {
        getRenderer().getLabelLayout().setLabelOffset(value);
    }

    /**
     * Sets initial distance from the peak in Java2D units.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelOffset(double value) {
        setPeakLabelOffset(value);
        return this;
    }

    /**
     * Returns the positive outward displacement per attempt in Java2D units.
     *
     * @return positive outward displacement per attempt in Java2D units
     */
    public double getPeakLabelShiftStep() {
        return getRenderer().getLabelLayout().getShiftStep();
    }

    /**
     * Sets positive outward displacement per attempt in Java2D units.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setShiftStep(double)
     */
    public void setPeakLabelShiftStep(double value) {
        getRenderer().getLabelLayout().setShiftStep(value);
    }

    /**
     * Sets positive outward displacement per attempt in Java2D units.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelShiftStep(double value) {
        setPeakLabelShiftStep(value);
        return this;
    }

    /**
     * Returns the maximum number of outward steps per direction.
     *
     * @return maximum number of outward steps per direction
     */
    public int getPeakLabelMaxShiftSteps() {
        return getRenderer().getLabelLayout().getMaxShiftSteps();
    }

    /**
     * Sets maximum number of outward steps per direction.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setMaxShiftSteps(int)
     */
    public void setPeakLabelMaxShiftSteps(int value) {
        getRenderer().getLabelLayout().setMaxShiftSteps(value);
    }

    /**
     * Sets maximum number of outward steps per direction.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelMaxShiftSteps(int value) {
        setPeakLabelMaxShiftSteps(value);
        return this;
    }

    /**
     * Returns the minimum relative intensity for automatic labels.
     *
     * @return minimum relative intensity for automatic labels
     */
    public double getMinimumRelativeIntensity() {
        return getRenderer().getLabelLayout().getMinimumRelativeIntensity();
    }

    /**
     * Sets minimum relative intensity for automatic labels.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setMinimumRelativeIntensity(double)
     */
    public void setMinimumRelativeIntensity(double value) {
        getRenderer().getLabelLayout().setMinimumRelativeIntensity(value);
    }

    /**
     * Sets minimum relative intensity for automatic labels.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withMinimumRelativeIntensity(double value) {
        setMinimumRelativeIntensity(value);
        return this;
    }

    /**
     * Returns the maximum number of automatic labels per dataset.
     *
     * @return maximum number of automatic labels per dataset
     */
    public int getMaximumAutoPeakLabels() {
        return getRenderer().getLabelLayout().getMaximumLabels();
    }

    /**
     * Sets maximum number of automatic labels per dataset.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setMaximumLabels(int)
     */
    public void setMaximumAutoPeakLabels(int value) {
        getRenderer().getLabelLayout().setMaximumLabels(value);
    }

    /**
     * Sets maximum number of automatic labels per dataset.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withMaximumAutoPeakLabels(int value) {
        setMaximumAutoPeakLabels(value);
        return this;
    }

    /**
     * Returns whether to penalize labels covering other visible sticks.
     *
     * @return whether to penalize labels covering other visible sticks
     */
    public boolean isPeakLabelStickAvoidance() {
        return getRenderer().getLabelLayout().isAvoidPeaks();
    }

    /**
     * Sets whether to penalize labels covering other visible sticks.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setAvoidPeaks(boolean)
     */
    public void setPeakLabelStickAvoidance(boolean value) {
        getRenderer().getLabelLayout().setAvoidPeaks(value);
    }

    /**
     * Sets whether to penalize labels covering other visible sticks.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelStickAvoidance(boolean value) {
        setPeakLabelStickAvoidance(value);
        return this;
    }

    /**
     * Returns the cost per intersecting unmatched stick in Java2D units.
     *
     * @return cost per intersecting unmatched stick in Java2D units
     */
    public double getUnmatchedPeakPenalty() {
        return getRenderer().getLabelLayout().getPeakPenalty();
    }

    /**
     * Sets the cost per intersecting unmatched stick in Java2D units.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setPeakPenalty(double)
     */
    public void setUnmatchedPeakPenalty(double value) {
        getRenderer().getLabelLayout().setPeakPenalty(value);
    }

    /**
     * Sets the cost per intersecting unmatched stick in Java2D units.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withUnmatchedPeakPenalty(double value) {
        setUnmatchedPeakPenalty(value);
        return this;
    }

    /**
     * Returns the cost per intersecting matched ion stick in Java2D units.
     *
     * @return cost per intersecting matched ion stick in Java2D units
     */
    public double getMatchedPeakPenalty() {
        return getRenderer().getLabelLayout().getMatchedPeakPenalty();
    }

    /**
     * Sets the cost per intersecting matched ion stick in Java2D units.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setMatchedPeakPenalty(double)
     */
    public void setMatchedPeakPenalty(double value) {
        getRenderer().getLabelLayout().setMatchedPeakPenalty(value);
    }

    /**
     * Sets the cost per intersecting matched ion stick in Java2D units.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withMatchedPeakPenalty(double value) {
        setMatchedPeakPenalty(value);
        return this;
    }

    /**
     * Returns whether to outline label glyphs.
     *
     * @return whether to outline label glyphs
     */
    public boolean isPeakLabelHaloVisible() {
        return getRenderer().getLabelLayout().isHaloVisible();
    }

    /**
     * Sets whether to outline label glyphs.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setHaloVisible(boolean)
     */
    public void setPeakLabelHaloVisible(boolean value) {
        getRenderer().getLabelLayout().setHaloVisible(value);
    }

    /**
     * Sets whether to outline label glyphs.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelHaloVisible(boolean value) {
        setPeakLabelHaloVisible(value);
        return this;
    }

    /**
     * Returns the full outline stroke width in Java2D units, zero to disable.
     *
     * @return full outline stroke width in Java2D units, zero to disable
     */
    public double getPeakLabelHaloWidth() {
        return getRenderer().getLabelLayout().getHaloWidth();
    }

    /**
     * Sets the full outline stroke width in Java2D units, zero to disable.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setHaloWidth(double)
     */
    public void setPeakLabelHaloWidth(double value) {
        getRenderer().getLabelLayout().setHaloWidth(value);
    }

    /**
     * Sets the full outline stroke width in Java2D units, zero to disable.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelHaloWidth(double value) {
        setPeakLabelHaloWidth(value);
        return this;
    }

    /**
     * Returns the non-null label outline color.
     *
     * @return non-null label outline color
     */
    public Color getPeakLabelHaloColor() {
        return getRenderer().getLabelLayout().getHaloColor();
    }

    /**
     * Sets the non-null label outline color.
     *
     * @param value new setting
     * @see pdk.chart.ms.label.PeakLabelLayout#setHaloColor(Color)
     */
    public void setPeakLabelHaloColor(Color value) {
        getRenderer().getLabelLayout().setHaloColor(value);
    }

    /**
     * Sets the non-null label outline color.
     *
     * @param value new setting
     * @return this chart
     */
    public PSMChart withPeakLabelHaloColor(Color value) {
        setPeakLabelHaloColor(value);
        return this;
    }

    /**
     * Returns the spacing between adjacent m/z positions in Java2D units.
     *
     * @return the current setting (default {@code 3.0})
     */
    public double getPeakLabelHorizontalShiftStep() {
        return getRenderer().getLabelLayout().getHorizontalShiftStep();
    }

    /**
     * Sets the spacing between adjacent m/z positions in Java2D units.
     * Use a smaller value for finer lateral placement. This follows the m/z axis even in a horizontal plot.
     *
     * @param value new setting
     * @throws IllegalArgumentException for nonpositive or nonfinite values
     * @see pdk.chart.ms.label.PeakLabelLayout#setHorizontalShiftStep(double)
     */
    public void setPeakLabelHorizontalShiftStep(double value) {
        getRenderer().getLabelLayout().setHorizontalShiftStep(value);
    }

    /**
     * Sets the spacing between adjacent m/z positions in Java2D units.
     *
     * @param value new setting
     * @return this chart
     * @throws IllegalArgumentException for nonpositive or nonfinite values
     * @see #setPeakLabelHorizontalShiftStep(double)
     */
    public PSMChart withPeakLabelHorizontalShiftStep(double value) {
        setPeakLabelHorizontalShiftStep(value);
        return this;
    }

    /**
     * Returns the maximum number of m/z steps on each side.
     *
     * @return the current setting (default {@code 8})
     */
    public int getPeakLabelMaxHorizontalShiftSteps() {
        return getRenderer().getLabelLayout().getMaxHorizontalShiftSteps();
    }

    /**
     * Sets the maximum number of m/z steps on each side.
     * Zero restricts candidates to the original m/z coordinate.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative values
     * @see pdk.chart.ms.label.PeakLabelLayout#setMaxHorizontalShiftSteps(int)
     */
    public void setPeakLabelMaxHorizontalShiftSteps(int value) {
        getRenderer().getLabelLayout().setMaxHorizontalShiftSteps(value);
    }

    /**
     * Sets the maximum number of m/z steps on each side.
     *
     * @param value new setting
     * @return this chart
     * @throws IllegalArgumentException for negative values
     * @see #setPeakLabelMaxHorizontalShiftSteps(int)
     */
    public PSMChart withPeakLabelMaxHorizontalShiftSteps(int value) {
        setPeakLabelMaxHorizontalShiftSteps(value);
        return this;
    }

    /**
     * Returns the coefficient of the squared displacement in the base cost.
     *
     * @return the current setting (default {@code 0.03})
     */
    public double getPeakLabelDistancePenalty() {
        return getRenderer().getLabelLayout().getDistancePenalty();
    }

    /**
     * Sets the coefficient of the squared displacement in the base cost.
     * Zero gives a linear displacement cost. Larger values favor shorter moves.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative or nonfinite values
     * @see pdk.chart.ms.label.PeakLabelLayout#setDistancePenalty(double)
     */
    public void setPeakLabelDistancePenalty(double value) {
        getRenderer().getLabelLayout().setDistancePenalty(value);
    }

    /**
     * Sets the coefficient of the squared displacement in the base cost.
     *
     * @param value new setting
     * @return this chart
     * @throws IllegalArgumentException for negative or nonfinite values
     * @see #setPeakLabelDistancePenalty(double)
     */
    public PSMChart withPeakLabelDistancePenalty(double value) {
        setPeakLabelDistancePenalty(value);
        return this;
    }

    /**
     * Returns the minimum displacement for showing a leader in Java2D units.
     *
     * @return the current setting (default {@code 6.0})
     */
    public double getPeakLabelMinimumLeaderShift() {
        return getRenderer().getLabelLayout().getMinimumLeaderShift();
    }

    /**
     * Sets the minimum displacement for showing a leader in Java2D units.
     * Measured from the preferred position, excluding the initial label offset. Zero enables leaders for every nonzero move.
     *
     * @param value new setting
     * @throws IllegalArgumentException for negative or nonfinite values
     * @see pdk.chart.ms.label.PeakLabelLayout#setMinimumLeaderShift(double)
     */
    public void setPeakLabelMinimumLeaderShift(double value) {
        getRenderer().getLabelLayout().setMinimumLeaderShift(value);
    }

    /**
     * Sets the minimum displacement for showing a leader in Java2D units.
     *
     * @param value new setting
     * @return this chart
     * @throws IllegalArgumentException for negative or nonfinite values
     * @see #setPeakLabelMinimumLeaderShift(double)
     */
    public PSMChart withPeakLabelMinimumLeaderShift(double value) {
        setPeakLabelMinimumLeaderShift(value);
        return this;
    }

    /**
     * Returns the minimum drawable leader length in Java2D units (default 8.0).
     */
    public double getPeakLabelMinimumLeaderLength() {
        return getRenderer().getLabelLayout().getMinimumLeaderLength();
    }

    /**
     * Sets the minimum drawable leader length in Java2D units.
     */
    public void setPeakLabelMinimumLeaderLength(double value) {
        getRenderer().getLabelLayout().setMinimumLeaderLength(value);
    }

    /**
     * Fluent variant of {@link #setPeakLabelMinimumLeaderLength(double)}.
     */
    public PSMChart withPeakLabelMinimumLeaderLength(double value) {
        setPeakLabelMinimumLeaderLength(value);
        return this;
    }

    private NumberAxis intensityAxis() {
        if (getSpectrumPlot().getRangeAxis() instanceof NumberAxis axis) return axis;
        throw new IllegalStateException("The spectrum intensity axis must be a NumberAxis");
    }

    /**
     * Returns the spectrum intensity tick policy.
     *
     * @return the mode, initially {@link NumberFormatMode#AUTO}
     * @throws IllegalStateException if the intensity axis is not a number axis
     */
    public NumberFormatMode getIntensityFormatMode() {
        return intensityAxis().getNumberFormatMode();
    }

    /**
     * Changes the spectrum intensity labels only. A non-null number format
     * override still takes precedence. The setting survives dataset changes.
     *
     * @param mode desired notation policy
     * @throws NullPointerException  if mode is null
     * @throws IllegalStateException if the intensity axis is not a number axis
     */
    public void setIntensityFormatMode(NumberFormatMode mode) {
        intensityAxis().setNumberFormatMode(mode);
    }

    /**
     * Sets the intensity tick label format.
     *
     * @param mode desired notation policy
     * @return this chart
     * @throws NullPointerException  if mode is null
     * @throws IllegalStateException if the intensity axis is not a number axis
     * @see #setIntensityFormatMode(NumberFormatMode)
     */
    public PSMChart withIntensityFormatMode(NumberFormatMode mode) {
        setIntensityFormatMode(mode);
        return this;
    }

    /**
     * Returns the lower automatic exponent threshold for the intensity axis.
     *
     * @return the inclusive lower exponent, initially -4
     * @throws IllegalStateException if the intensity axis is not a number axis
     */
    public int getIntensityLowerExponent() {
        return intensityAxis().getLowerExponent();
    }

    /**
     * Returns the upper automatic exponent threshold for the intensity axis.
     *
     * @return the inclusive upper exponent, initially 5
     * @throws IllegalStateException if the intensity axis is not a number axis
     */
    public int getIntensityUpperExponent() {
        return intensityAxis().getUpperExponent();
    }

    /**
     * Configures automatic notation using the decimal exponent of the
     * largest absolute endpoint of the visible intensity range.
     *
     * @param lower inclusive low exponent
     * @param upper inclusive high exponent
     * @throws IllegalArgumentException if lower is not less than upper
     * @throws IllegalStateException    if the intensity axis is not a number axis
     * @see NumberAxis#setExponentLimits(int, int)
     */
    public void setIntensityExponentLimits(int lower, int upper) {
        intensityAxis().setExponentLimits(lower, upper);
    }

    /**
     * Sets the automatic intensity thresholds without changing the mode.
     *
     * @param lower inclusive low exponent
     * @param upper inclusive high exponent
     * @return this chart
     * @throws IllegalArgumentException if lower is not less than upper
     * @throws IllegalStateException    if the intensity axis is not a number axis
     * @see #setIntensityExponentLimits(int, int)
     */
    public PSMChart withIntensityExponentLimits(int lower, int upper) {
        setIntensityExponentLimits(lower, upper);
        return this;
    }

    @Override
    public void setOrientation(PlotOrientation orientation) {
        layout().setOrientation(orientation);
    }

    @Override
    public void setDomainPannable(boolean pannable) {
        layout().setDomainPannable(pannable);
        super.setDomainPannable(pannable);
    }

    @Override
    public void setPannable(boolean domain, boolean range) {
        setDomainPannable(domain);
        setRangePannable(range);
    }

    @Override
    public PSMChart withPannable(boolean domain, boolean range) {
        setPannable(domain, range);
        return this;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object clone() throws CloneNotSupportedException {
        PSMChart copy = (PSMChart) super.clone();
        if (hiddenErrorPlot != null) {
            copy.hiddenErrorPlot = (XYPlot<SeriesType>) hiddenErrorPlot.clone();
        }
        copy.plot_ = copy.layout().getSubplots().get(0);
        copy.renderer0_ = copy.plot_.getRenderer();
        return copy;
    }
}
