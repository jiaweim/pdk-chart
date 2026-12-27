import pdk.chart.ScatterChart;
import pdk.chart.data.general.DatasetUtils;
import pdk.chart.model.PlotlyChartTheme;

public final class GroupedScatter {
    static ScatterChart createChart() {
        var data = DatasetUtils.<String>scatter()
                .x(new double[]{1, 1, 2, 2, 3, 3, 4, 4})
                .y(new double[]{4, 3, 5, 4, 7, 5, 8, 6})
                .seriesNames(new String[]{"B", "A", "B", "A", "B", "A", "B", "A"})
                .build();

        var chart = new ScatterChart(data, "Week", "Yield")
                .withSeriesLabel("Group")
                .withHoverData("Sample", new String[]{
                        "B1", "A1", "B2", "A2", "B3", "A3", "B4", "A4"});
        PlotlyChartTheme.INSTANCE.apply(chart);
        chart.withPointSize(10);
        chart.setSeriesLinesVisible(0, true);
        chart.setSeriesLinesVisible(1, true);
        return chart;
    }

    static void main() {
        createChart().show(760, 440);
    }
}

