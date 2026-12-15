package pdk.chart.demo;

import pdk.chart.CategoryBarChart;
import pdk.chart.Chart;
import pdk.chart.api.RectangleInsets;
import pdk.chart.axis.NumberAxis;
import pdk.chart.data.category.CategoryDataset;
import pdk.chart.data.general.DatasetUtils;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.renderer.category.BarRenderer;
import pdk.chart.renderer.category.StandardBarPainter;
import pdk.chart.swing.ApplicationFrame;
import pdk.chart.swing.ChartPanel;
import pdk.chart.swing.UIUtils;
import pdk.chart.title.TextTitle;
import pdk.chart.util.GradientPaintTransformType;
import pdk.chart.util.StandardGradientPaintTransformer;

import javax.swing.*;
import java.awt.*;

public class BarChartDemo9 extends ApplicationFrame {

    public BarChartDemo9(String title) {
        super(title);
        JPanel chartPanel = createDemoPanel();
        chartPanel.setPreferredSize(new Dimension(500, 270));
        this.setContentPane(chartPanel);
    }

    private static Paint[] createPaint() {
        Paint[] colors = new Paint[5];
        colors[0] = new GradientPaint(0.0F, 0.0F, Color.RED, 0.0F, 0.0F, Color.WHITE);
        colors[1] = new GradientPaint(0.0F, 0.0F, Color.GREEN, 0.0F, 0.0F, Color.WHITE);
        colors[2] = new GradientPaint(0.0F, 0.0F, Color.BLUE, 0.0F, 0.0F, Color.WHITE);
        colors[3] = new GradientPaint(0.0F, 0.0F, Color.orange, 0.0F, 0.0F, Color.WHITE);
        colors[4] = new GradientPaint(0.0F, 0.0F, Color.magenta, 0.0F, 0.0F, Color.WHITE);
        return colors;
    }

    private static CategoryDataset<String, String> createDataset() {
        return DatasetUtils.createCategoryDataset("Network Traffic",
                new String[]{"Monday", "Tuesday", "Wednesday", "Thursday", "Friday"},
                new double[]{410.0, 680.0, 530.0, 570.0, 330.0}
        );
    }

    private static Chart createChart(CategoryDataset<String, String> dataset) {
        CategoryBarChart chart = new CategoryBarChart(dataset, null, "Value", "Bar Chart Demo 9",
                PlotOrientation.VERTICAL, false, true);

        TextTitle title = chart.getTitle();
        title.setBorder(0.0, 0.0, 1.0, 0.0);
        title.setBackgroundPaint(new GradientPaint(0.0F, 0.0F, Color.RED, 350.0F, 0.0F, Color.WHITE, true));
        title.setExpandToFitSpace(true);

        chart.setBackgroundPaint(new GradientPaint(0.0F, 0.0F, Color.YELLOW, 350.0F, 0.0F, Color.WHITE, true));
        chart.withNoDataMessage("NO DATA!")
                .withPlotBackgroundPaint(null)
                .withPlotInsets(new RectangleInsets(10.0, 5.0, 5.0, 5.0))
                .withPlotOutlinePaint(Color.BLACK)
                .withRangeGridlinePaint(Color.GRAY)
                .withRangeGridlineStroke(new BasicStroke(1f));

        Paint[] colors = createPaint();
        BarRenderer renderer = chart.getRenderer();
        for (int i = 0; i < dataset.getColumnCount(); i++) {
            renderer.setItemPaint(0, i, colors[i % colors.length]);
        }

        renderer.withBarPainter(new StandardBarPainter())
                .withDrawBarOutline(true)
                .withGradientPaintTransformer(new StandardGradientPaintTransformer(GradientPaintTransformType.CENTER_HORIZONTAL));

        chart.getRangeAxisAsNumber()
                .withStandardTickUnits(NumberAxis.createIntegerTickUnits())
                .withRange(0, 800)
                .withTickMarkPaint(Color.BLACK);

        return chart;
    }


    public static JPanel createDemoPanel() {
        Chart chart = createChart(createDataset());
        return new ChartPanel(chart);
    }

    static void main() {
        BarChartDemo9 demo = new BarChartDemo9("BarChartDemo9.java");
        demo.pack();
        UIUtils.centerFrameOnScreen(demo);
        demo.setVisible(true);
    }

}
