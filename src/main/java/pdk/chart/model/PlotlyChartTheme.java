package pdk.chart.model;

import pdk.chart.Chart;
import pdk.chart.ScatterChart;
import pdk.chart.api.RectangleEdge;
import pdk.chart.api.RectangleInsets;
import pdk.chart.api.VerticalAlignment;
import pdk.chart.axis.Axis;
import pdk.chart.axis.NumberAxis;
import pdk.chart.block.BlockBorder;
import pdk.chart.data.xy.ScatterDataset;
import pdk.chart.legend.LegendTitle;
import pdk.chart.legend.PaintScaleLegend;
import pdk.chart.plot.*;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinRenderer;
import pdk.chart.title.TextTitle;
import pdk.chart.title.Title;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.Objects;

/**
 * A reusable light theme inspired by Plotly. Applies a white canvas,
 * blue-gray plot background, white gridlines and dark blue typography.
 * Size-mapped markers get white outlines. Explicit per-series outline
 * paints, size bounds, size modes and opacity are retained.
 * Continuous color bars use a borderless strip and matching axis fonts.
 * Numeric axes receive gridlines while category axes do not.
 *
 * <p>Apply before the first render. A fresh drawing supplier provides
 * the categorical palette for automatically assigned series paints.
 * Explicit or previously cached renderer paints are left intact.
 * Fixed ranges, tick intervals, markers and datasets are preserved.</p>
 *
 * <p>For {@link ScatterChart} and its subclasses, automatically assigned
 * series shapes are centered circles of diameter 6. Explicit and cached
 * series shapes take precedence. Numeric scatter axes allow their existing
 * auto-range margins to extend past zero, so a point at the origin is not
 * clipped by a sticky zero boundary. Other chart types retain their usual
 * shape sequence and zero-boundary behavior.</p>
 *
 * <p>Violin plots use matching series outlines, two-unit strokes and
 * an optional rectangular inner box. The default interior is hidden.
 * Explicit interior, point, width and series settings are retained.
 * A single redundant category label is suppressed. Apply after installing
 * the dataset so that the category layout can be determined.</p>
 *
 * <p>Use {@code PlotlyChartTheme.INSTANCE.apply(chart)} for a single chart
 * or register the instance with {@link pdk.chart.JChart#setChartTheme(ChartTheme)}
 * before constructing charts that use the current theme.</p>
 */
public final class PlotlyChartTheme implements ChartTheme {

    /**
     * Stateless instance shared by charts.
     */
    public static final PlotlyChartTheme INSTANCE = new PlotlyChartTheme();

    private static final Color TEXT = new Color(0x2A3F5F);
    private static final Color PAPER = new Color(0xE5ECF6);
    private static final Color LEGEND = new Color(0xEBF1FA);
    private static final BasicStroke GRID = new BasicStroke(1f);
    private static final Font TITLE = font(20);
    private static final Font LABEL = font(15);
    private static final Font TICK = font(12);
    private static final Font KEY = font(13);
    private static final Paint[] COLORS = {
            new Color(0x636EFA), new Color(0xEF553B), new Color(0x00CC96),
            new Color(0xAB63FA), new Color(0xFFA15A), new Color(0x19D3F3),
            new Color(0xFF6692), new Color(0xB6E880), new Color(0xFF97FF),
            new Color(0xFECB52)
    };

    /**
     * Creates a light Plotly-style theme.
     */
    public PlotlyChartTheme() {}

    private static Font font(int size) {
        return new Font(Font.SANS_SERIF, Font.PLAIN, size);
    }

    /**
     * Styles the supplied chart, restoring its previous notification flag.
     * XY and category plots also receive axis and grid styling.
     *
     * @param chart the chart to update
     * @throws NullPointerException if chart is null
     */
    @Override
    public void apply(Chart chart) {
        Objects.requireNonNull(chart, "chart");
        boolean notify = chart.isNotify();
        chart.setNotify(false);
        try {
            chart.setBackgroundPaint(Color.WHITE);
            chart.setPadding(new RectangleInsets(20, 20, 18, 18));
            TextTitle title = chart.getTitle();
            if (title != null) {
                title.setFont(TITLE);
                title.setPaint(TEXT);
                title.setPadding(new RectangleInsets(0, 0, 20, 0));
            }
            for (int i = 0; i < chart.getSubtitleCount(); i++) {
                Title subtitle = chart.getSubtitle(i);
                if (subtitle instanceof LegendTitle legend) {
                    legend.setPosition(RectangleEdge.RIGHT);
                    legend.setVerticalAlignment(VerticalAlignment.TOP);
                    legend.setBackgroundPaint(LEGEND);
                    legend.setFrame(BlockBorder.NONE);
                    legend.setPadding(new RectangleInsets(6, 6, 6, 8));
                    legend.setItemFont(KEY);
                    legend.setItemPaint(TEXT);
                } else if (subtitle instanceof PaintScaleLegend bar) {
                    styleColorBar(bar);
                } else if (subtitle instanceof TextTitle text) {
                    text.setFont(LABEL);
                    text.setPaint(TEXT);
                }
            }
            if (chart instanceof ScatterChart scatter
                    && scatter.getDataset() instanceof ScatterDataset<?> data
                    && data.hasSizeValues()) {
                scatter.setUseOutlinePaint(true);
                scatter.setDrawOutlines(true);
                scatter.getRenderer().setDefaultOutlinePaint(Color.WHITE);
            }
            if (chart.getPlot() != null) {
                stylePlot(chart.getPlot(), chart instanceof ScatterChart);
            }
        } finally {
            chart.setNotify(notify);
        }
    }

    /**
     * Styles a continuous color bar while preserving its scale, label,
     * visibility, position and numeric range.
     *
     * @param bar the color bar
     */
    private static void styleColorBar(PaintScaleLegend bar) {
        boolean vertical = bar.getPosition() == RectangleEdge.RIGHT
                || bar.getPosition() == RectangleEdge.LEFT;
        bar.setPadding(vertical ? new RectangleInsets(10, 6, 50, 0)
                : new RectangleInsets(6, 10, 6, 10));
        bar.setFrame(BlockBorder.NONE);
        bar.setBackgroundPaint(Color.WHITE);
        bar.setStripWidth(24);
        bar.setStripOutlineVisible(false);
        styleAxis(bar.getAxis());
        bar.getAxis().setLabelFont(KEY);
    }

    private static void stylePlot(Plot plot) {
        stylePlot(plot, false);
    }

    private static void stylePlot(Plot plot, boolean scatter) {
        Shape[] shapes = scatter
                ? new Shape[]{new Ellipse2D.Double(-3, -3, 6, 6)}
                : DefaultDrawingSupplier.DEFAULT_SHAPE_SEQUENCE;
        plot.setBackgroundPaint(PAPER);
        plot.setOutlineVisible(false);
        plot.setDrawingSupplier(new DefaultDrawingSupplier(
                COLORS.clone(), COLORS.clone(),
                DefaultDrawingSupplier.DEFAULT_OUTLINE_PAINT_SEQUENCE,
                DefaultDrawingSupplier.DEFAULT_STROKE_SEQUENCE,
                DefaultDrawingSupplier.DEFAULT_OUTLINE_STROKE_SEQUENCE,
                shapes));
        if (plot instanceof XYPlot<?> xy) {
            if (scatter) {
                xy.getDomainAxes().values().forEach(PlotlyChartTheme::allowMarginPastZero);
                xy.getRangeAxes().values().forEach(PlotlyChartTheme::allowMarginPastZero);
            }
            xy.setAxisOffset(new RectangleInsets(0, 0, 0, 0));
            xy.setDomainGridlinesVisible(true);
            xy.setRangeGridlinesVisible(true);
            xy.setDomainGridlinePaint(Color.WHITE);
            xy.setRangeGridlinePaint(Color.WHITE);
            xy.setDomainGridlineStroke(GRID);
            xy.setRangeGridlineStroke(GRID);
            xy.setDomainZeroBaselineVisible(false);
            xy.setRangeZeroBaselineVisible(false);
            xy.getDomainAxes().values().forEach(PlotlyChartTheme::styleAxis);
            xy.getRangeAxes().values().forEach(PlotlyChartTheme::styleAxis);
        } else if (plot instanceof CategoryPlot<?, ?> category) {
            category.setAxisOffset(new RectangleInsets(0, 0, 0, 0));
            category.setDomainGridlinesVisible(false);
            category.setRangeGridlinesVisible(true);
            category.setRangeGridlinePaint(Color.WHITE);
            category.setRangeGridlineStroke(GRID);
            category.setRangeZeroBaselineVisible(false);
            category.getDomainAxes().values().forEach(PlotlyChartTheme::styleAxis);
            category.getRangeAxes().values().forEach(PlotlyChartTheme::styleAxis);
            if (category.getRenderer() instanceof ViolinRenderer violin) {
                styleViolin(category, violin);
            }
        }
        if (plot instanceof CombinedDomainXYPlot<?> combined) {
            combined.getSubplots().forEach(PlotlyChartTheme::stylePlot);
        } else if (plot instanceof CombinedRangeXYPlot<?> combined) {
            combined.getSubplots().forEach(PlotlyChartTheme::stylePlot);
        } else if (plot instanceof CombinedDomainCategoryPlot combined) {
            combined.getSubplots().forEach(PlotlyChartTheme::stylePlot);
        } else if (plot instanceof CombinedRangeCategoryPlot combined) {
            combined.getSubplots().forEach(PlotlyChartTheme::stylePlot);
        }
    }

    private static void styleViolin(CategoryPlot<?, ?> plot, ViolinRenderer renderer) {
        var data = plot.getDataset();
        var domain = plot.getDomainAxis();
        var range = plot.getRangeAxis();
        boolean single = data != null && data.getColumnCount() == 1 && data.getRowCount() == 1;
        renderer.applyViolinDefaults(ViolinInner.NONE, single ? 0.49 : 0.7);
        renderer.setMatchOutlineToSeries(true);
        renderer.setAutoPopulateSeriesOutlineStroke(false);
        renderer.setDefaultOutlineStroke(new BasicStroke(2f));
        renderer.setBoxWidth(0.25);
        if (single && domain != null && range != null
                && (domain.getLabel() == null || domain.getLabel().isBlank())) {
            String key = Objects.toString(data.getColumnKey(0), "");
            if (key.isBlank() || key.equals(range.getLabel())) {
                domain.setVisible(false);
                domain.setLowerMargin(0);
                domain.setUpperMargin(0);
            }
        }
    }

    private static void allowMarginPastZero(Axis axis) {
        if (axis instanceof NumberAxis numberAxis) {
            numberAxis.setAutoRangeStickyZero(false);
        }
    }

    private static void styleAxis(Axis axis) {
        if (axis == null)
            return;
        axis.setTickMarksVisible(false);
        axis.setAxisLineVisible(false);
        axis.setLabelFont(LABEL);
        axis.setTickLabelFont(TICK);
        axis.setLabelPaint(TEXT);
        axis.setTickLabelPaint(TEXT);
    }
}
