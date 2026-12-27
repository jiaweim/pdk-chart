import pdk.chart.ScatterChart;
import pdk.chart.data.general.DatasetUtils;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.renderer.xy.PointSizeUnit;

public final class AxisBubbles {
    static ScatterChart createChart() {
        var data = DatasetUtils.createXYZ("Samples",
                new double[]{2, 4, 6, 8},
                new double[]{3, 7, 4, 6},
                new double[]{1, 2, 1.5, 2.5});

        var chart = ScatterChart.bubble(data, "X", "Y", "Axis units",
                PointSizeUnit.BOTH_AXES);
        PlotlyChartTheme.INSTANCE.apply(chart);
        chart.setDomainAxisRange(0, 10);
        chart.setRangeAxisRange(0, 10);
        chart.setPannable(true, true);
        chart.withOpacity(0.75f);
        return chart;
    }

    static void main() {
        createChart().show(760, 440);
    }
}

