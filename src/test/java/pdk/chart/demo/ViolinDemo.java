package pdk.chart.demo;

import pdk.chart.CategoryViolinChart;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.data.statistics.ViolinCalculator;

import java.awt.*;
import java.util.Random;

public final class ViolinDemo {

    public static CategoryViolinChart example() {
        var data = new DefaultViolinCategoryDataset<String, String>(
                new ViolinCalculator(192, null, 0.95, 2));

        Random rng = new Random(42);
        for (String group : new String[]{"Baseline", "Week 4", "Week 8"}) {
            int k = data.getColumnCount();
            for (int s = 0; s < 2; s++) {
                double[] a = new double[180 + 50 * s];
                for (int i = 0; i < a.length; i++) {
                    double shift = s == 0 ? 0 : k * (i % 3 == 0 ? 0.4 : 2.5);
                    a[i] = 10 + k * 0.5 + shift + rng.nextGaussian() * (s == 0 ? 1.5 : 0.95);
                }
                data.add(a, s == 0 ? "Control" : "Treatment", group);
            }
        }
        CategoryViolinChart chart = new CategoryViolinChart(data, null, "Response", true);
        var renderer = chart.getRenderer();
        renderer.setSeriesPaint(0, new Color(29, 108, 157));
        renderer.setSeriesPaint(1, new Color(223, 97, 56));
        renderer.setSeriesOutlinePaint(0, new Color(22, 78, 115));
        renderer.setSeriesOutlinePaint(1, new Color(162, 61, 31));
        chart.withPlotBackgroundPaint(Color.WHITE);
        chart.withRangeGridlinePaint(new Color(222, 228, 235));
        chart.withPlotOutlinePaint(new Color(208, 216, 225));
        return chart;
    }

    static void main() throws Exception {
        CategoryViolinChart chart = example();
        chart.show();

//        ImageIO.write(chart.createBufferedImage(960, 540), "png", new File("grouped.png"));
//        chart.withSide(ViolinSide.SPLIT).withInner(ViolinInner.QUARTILE).withViolinWidth(0.65);
//        ImageIO.write(chart.createBufferedImage(960, 540), "png", new File("split.png"));
//        chart.withOrientation(PlotOrientation.HORIZONTAL);
//        ImageIO.write(chart.createBufferedImage(960, 540), "png", new File("horizontal.png"));
    }
}
