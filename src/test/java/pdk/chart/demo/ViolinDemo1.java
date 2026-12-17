package pdk.chart.demo;

import org.apache.commons.csv.CSVFormat;
import pdk.chart.CategoryViolinChart;
import pdk.chart.axis.NumberTickUnit;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinCalculator;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinPoints;

import java.awt.*;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Reproduces px.violin(px.data.tips(), y="total_bill").
 */
public final class ViolinDemo1 {

    private static double[] readBills() throws IOException {
        var input = ViolinDemo1.class.getResourceAsStream("tips.csv");
        var format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8);
             var csv = format.parse(reader)) {
            return csv.stream().mapToDouble(row -> Double.parseDouble(row.get("total_bill")))
                    .toArray();
        }
    }

    /**
     * Creates a single vertical violin with outlier markers.
     *
     * @return the styled chart
     * @throws IOException if the bundled tips data cannot be read
     */
    public static CategoryViolinChart createChart() throws IOException {
        var dataset = new DefaultViolinCategoryDataset<String, String>(ViolinCalculator.plotly());
        dataset.add(readBills(), "total_bill", "total_bill");

        var chart = new CategoryViolinChart(dataset, null, "total_bill", false)
                .withInner(ViolinInner.NONE)
                .withPoints(ViolinPoints.OUTLIERS)
                .withPointSize(6)
                .withViolinWidth(0.49)
                .withFillAlpha(0.5f);
        PlotlyChartTheme.INSTANCE.apply(chart);

        chart.getDomainAxis().withVisible(false).withLowerMargin(0).withUpperMargin(0);
        var y = chart.getRangeAxisAsNumber();
        y.setTickUnit(new NumberTickUnit(10));
        y.setLowerMargin(1.0 / 18);
        y.setUpperMargin(1.0 / 18);

        var blue = new Color(0x636EFA);
        chart.setSeriesPaint(0, blue);
        chart.getRenderer().setSeriesOutlinePaint(0, blue);
        chart.getRenderer().setSeriesOutlineStroke(0, new BasicStroke(2f));
        return chart;
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(800, 560);
    }
}