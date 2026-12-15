package pdk.chart.demo;

import pdk.chart.CategoryLineChart;
import pdk.chart.data.category.DefaultCategoryDataset;
import pdk.chart.data.general.DatasetUtils;

/**
 *
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 25 Nov 2026, 10:58 AM
 */
public class LineChartDemo10 {

    public static CategoryLineChart createChart() {
        DefaultCategoryDataset<String, String> dataset = DatasetUtils.createCategoryDataset(
                new String[]{"a", "b", "c"},
                new double[]{1, 3, 2}
        );
        CategoryLineChart chart = new CategoryLineChart(dataset);
        chart.getRangeAxisAsNumber().setAutoRangeIncludesZero(false);
        return chart;
    }

    static void main() {
        createChart().show();
    }
}
