package pdk.chart.demo;

import org.apache.commons.csv.CSVFormat;
import pdk.chart.VolcanoChart;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.data.bio.VolcanoItem;
import pdk.chart.axis.NumberTickUnit;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/**
 * Dash Bio example using the bundled volcano_data1.csv.
 */
public final class VolcanoPlotDemo1 {

    /**
     * Creates the default plot from the bundled CSV.
     *
     * @return the styled volcano chart
     * @throws IOException if the resource is missing or invalid
     */
    public static VolcanoChart createChart() throws IOException {
        var input = VolcanoPlotDemo1.class.getResourceAsStream("volcano_data1.csv");
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            return createChart(reader);
        }
    }

    /**
     * Reads EFFECTSIZE, P, SNP and GENE columns and closes the reader.
     *
     * @param reader CSV input with a header row
     * @return the styled volcano chart
     * @throws IOException if the input cannot be read or a row is invalid
     */
    public static VolcanoChart createChart(Reader reader) throws IOException {
        var format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        var rows = new ArrayList<VolcanoItem>();
        try (var csv = format.parse(reader)) {
            for (var row : csv) {
                rows.add(new VolcanoItem(Double.parseDouble(row.get("EFFECTSIZE")),
                        Double.parseDouble(row.get("P")), row.get("SNP"), row.get("GENE")));
            }
        }
        VolcanoChart chart = new VolcanoChart(rows);
        PlotlyChartTheme.INSTANCE.apply(chart);
        chart.getDomainAxisAsNumber().setTickUnit(new NumberTickUnit(0.5));
        chart.getRangeAxisAsNumber().setTickUnit(new NumberTickUnit(1));
        return chart;
    }

    /**
     * Displays the default chart or exports it as PNG.
     *
     * @throws IOException if loading or exporting fails
     */
    static void main() throws IOException {
        var chart = createChart();
        System.out.printf("Total: %d, significant: %d%n",
                chart.getVolcanoDataset().getObservations().size(), chart.getSignificantCount());
        chart.show(1100, 640);
    }
}