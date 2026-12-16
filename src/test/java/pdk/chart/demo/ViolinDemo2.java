package pdk.chart.demo;

import pdk.chart.CategoryViolinChart;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinCalculator;
import pdk.chart.renderer.category.ViolinInner;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * https://plotly.com/python/violin/ 的复现
 */
public final class ViolinDemo2 {

    private static double[] readBills() throws IOException {
        var input = ViolinDemo2.class.getResourceAsStream("tips.csv");
        try (var reader = new BufferedReader(new InputStreamReader(input,
                StandardCharsets.UTF_8))) {
            // skip header
            reader.readLine();
            return reader.lines()
                    .filter(line -> !line.isBlank())
                    .mapToDouble(line ->
                            Double.parseDouble(line.substring(0, line.indexOf(','))))
                    .sorted().toArray();
        }
    }

    public static CategoryViolinChart createChart() throws IOException {
        double[] bills = readBills();

        DefaultViolinCategoryDataset<String, String> dataset
                = new DefaultViolinCategoryDataset<>(ViolinCalculator.plotly());
        dataset.add(bills, "total_bill", "total_bill");

        CategoryViolinChart chart = new CategoryViolinChart(dataset,
                null, "total_bill", false)
                .withInner(ViolinInner.NONE)
                .withViolinWidth(0.49)
                .withOutliersVisible(true);
        chart.getDomainAxis().setVisible(false);

        return chart;
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(800, 560);
    }
}