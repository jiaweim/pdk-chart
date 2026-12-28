package pdk.chart.demo;

import org.apache.commons.csv.CSVFormat;
import pdk.chart.CategoryViolinChart;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.model.PlotlyChartTheme;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Reproduces px.violin(px.data.tips(), y="total_bill").
 */
public final class ViolinDemo1 {

    private static double[] readBills() throws IOException {
        InputStream input = ViolinDemo1.class.getResourceAsStream("tips.csv");
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader().setSkipHeaderRecord(true).get();
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8);
             var csv = format.parse(reader)) {
            return csv.stream().mapToDouble(
                            row -> Double.parseDouble(row.get("total_bill")))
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
        var dataset = new DefaultViolinCategoryDataset<String, String>();
        dataset.add(readBills(), "total_bill", "total_bill");

        var chart = new CategoryViolinChart(dataset, null, "total_bill", false);
        PlotlyChartTheme.INSTANCE.apply(chart);

        return chart;
    }

    static void main() throws IOException {
        createChart().show(800, 560);
    }
}