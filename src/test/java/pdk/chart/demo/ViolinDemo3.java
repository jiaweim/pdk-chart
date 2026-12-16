package pdk.chart.demo;

import pdk.chart.CategoryViolinChart;
import pdk.chart.api.RectangleInsets;
import pdk.chart.axis.NumberAxis;
import pdk.chart.axis.NumberTickUnit;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinCalculator;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinPoints;

import java.awt.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Recreates px.violin(px.data.tips(), y="total_bill", box=True, points="all").
 */
public final class ViolinDemo3 {

    private static final Color BLUE = new Color(0x636EFA);
    private static final Color TEXT = new Color(0x2A3F5F);

    private static double[] readBills() throws IOException {
        var input = ViolinDemo3.class.getResourceAsStream("tips.csv");
        try (var reader = new BufferedReader(new InputStreamReader(input,
                StandardCharsets.UTF_8))) {
            // skip header
            reader.readLine();
            return reader.lines()
                    .filter(line -> !line.isBlank())
                    .mapToDouble(line ->
                            Double.parseDouble(line.substring(0, line.indexOf(','))))
                    .toArray();
        }
    }

    public static CategoryViolinChart createChart() throws IOException {
        double[] bills = readBills();

        var dataset = new DefaultViolinCategoryDataset<String, String>(ViolinCalculator.plotly());
        dataset.add(bills, "total_bill", "total_bill");

        CategoryViolinChart chart = new CategoryViolinChart(dataset,
                null, "total_bill", false)
                .withInner(ViolinInner.BOX)
                .withViolinWidth(0.75);

        chart.getDomainAxis()
                .withVisible(false)
                .withLowerMargin(0.05)
                .withUpperMargin(0.05);

        chart.withBackgroundPaint(Color.WHITE)
                .withPadding(new RectangleInsets(40, 22, 42, 44))
                .withPlotBackgroundPaint(new Color(0xE5ECF6))
                .withPlotOutlineVisible(false)
                .withDomainGridlinesVisible(false)
                .withRangeGridlinesVisible(true)
                .withRangeGridlinePaint(Color.WHITE)
                .withRangeGridlineStroke(new BasicStroke(1f))
                .withRangeZeroBaselineVisible(false)
                .withAxisOffset(new RectangleInsets(0, 0, 0, 0));


        var y = (NumberAxis) chart.getRangeAxis();
        y.setAxisLineVisible(false);
        y.setTickMarksVisible(false);
        y.setTickUnit(new NumberTickUnit(10));
        y.setLabelFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        y.setTickLabelFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        y.setLabelPaint(TEXT);
        y.setTickLabelPaint(TEXT);
        y.setLowerMargin(1.0 / 18);
        y.setUpperMargin(1.0 / 18);

        var renderer = chart.getRenderer();
        renderer.setSeriesPaint(0, BLUE);
        renderer.setSeriesOutlinePaint(0, BLUE);
        renderer.setSeriesOutlineStroke(0, new BasicStroke(2f));
        renderer.setFillAlpha(0.5f);

        renderer.setPoints(ViolinPoints.ALL);

        return chart;
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(800, 560);
    }
}