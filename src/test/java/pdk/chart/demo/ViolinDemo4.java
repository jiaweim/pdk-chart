package pdk.chart.demo;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import pdk.chart.CategoryViolinChart;
import pdk.chart.axis.NumberTickUnit;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinCalculator;
import pdk.chart.data.statistics.ViolinItem;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinPoints;

import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.StringJoiner;

/**
 * Tip distributions by smoking status and sex, with one tooltip per bill.
 */
public final class ViolinDemo4 {

    private static List<CSVRecord> readTips() throws IOException {
        InputStream input = ViolinDemo4.class.getResourceAsStream("tips.csv");
        CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
        try (InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
             CSVParser csv = format.parse(reader)) {
            return csv.getRecords();
        }
    }

    private static double tip(CSVRecord row) {
        return Double.parseDouble(row.get("tip"));
    }

    private static String tooltip(CSVRecord row) {
        var text = new StringJoiner("<br>", "<html>", "</html>");
        row.toMap().forEach((name, value) -> text.add(name + "=" + value));
        return text.toString();
    }

    /**
     * Creates four grouped violins using the bundled tips dataset.
     *
     * @return the themed chart with box plots and individual observations
     * @throws IOException if the CSV cannot be loaded
     */
    public static CategoryViolinChart createChart() throws IOException {
        List<CSVRecord> rows = readTips();
        DefaultViolinCategoryDataset<String, String> data = new DefaultViolinCategoryDataset<>(ViolinCalculator.plotly());
        IdentityHashMap<ViolinItem, List<String>> labels = new IdentityHashMap<>();
        for (String sex : List.of("Female", "Male")) {
            for (String smoker : List.of("No", "Yes")) {
                // Stable sorting preserves source order among equal tips.
                var group = rows.stream()
                        .filter(r -> sex.equals(r.get("sex")) && smoker.equals(r.get("smoker")))
                        .sorted(Comparator.comparingDouble(ViolinDemo4::tip))
                        .toList();
                data.add(group.stream().mapToDouble(ViolinDemo4::tip).toArray(), sex, smoker);
                labels.put(data.getItem(sex, smoker), group.stream().map(ViolinDemo4::tooltip).toList());
            }
        }

        CategoryViolinChart chart = new CategoryViolinChart(data, "smoker", "tip", true)
                .withPointToolTipGenerator((dataset, row, column, index) -> {
                    var texts = labels.get(dataset.getItem(row, column));
                    return texts == null ? null : texts.get(index);
                })
                .withInner(ViolinInner.BOX)
                .withPoints(ViolinPoints.ALL)
                .withPointSize(6)
                .withFillAlpha(0.5f)
                .withViolinWidth(0.94)
                .withItemMargin(0.08);
        PlotlyChartTheme.INSTANCE.apply(chart);

        chart.getRangeAxisAsNumber().setTickUnit(new NumberTickUnit(2));
        var colors = List.of(new Color(0x636EFA), new Color(0xEF553B));
        for (int i = 0; i < colors.size(); i++) {
            chart.setSeriesPaint(i, colors.get(i));
            chart.getRenderer().setSeriesOutlinePaint(i, colors.get(i));
            chart.getRenderer().setSeriesOutlineStroke(i, new BasicStroke(2f));
        }
        return chart;
    }

    static void main() throws IOException {
        var chart = createChart();
        chart.show(1000, 600);
    }
}