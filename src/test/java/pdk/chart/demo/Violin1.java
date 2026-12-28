package pdk.chart.demo;

import pdk.chart.CategoryViolinChart;
import pdk.chart.data.statistics.DefaultViolinCategoryDataset;
import pdk.chart.renderer.category.ViolinInner;
import pdk.chart.renderer.category.ViolinPoints;
import pdk.chart.renderer.category.ViolinScale;

/**
 *
 *
 * @author Jiawei Mao
 * @version 1.0.0
 * @since 28 Dec 2026, 10:23 AM
 */
public class Violin1 {

    static void main() {
        var data = new DefaultViolinCategoryDataset<String, String>();
        data.add(new double[]{2, 3, 3, 4, 5, 8}, "Control", "Day 1");
        data.add(new double[]{4, 5, 6, 7, 8, 12}, "Treated", "Day 1");
        data.add(new double[]{3, 4, 4, 6, 7, 9}, "Control", "Day 2");

        var chart = new CategoryViolinChart(data, "Day", "Response", true)
                .withScale(ViolinScale.COUNT)       // width proportional to sample size
                .withInner(ViolinInner.BOX)         // box inside each violin
                .withPoints(ViolinPoints.ALL)       // overlay all observations
                .withPointPosition(-1.5)
                .withJitter(0.3)
                .withViolinWidth(0.9)
                .withItemMargin(0.2)
                .withFillAlpha(0.65f);

        chart.show();
    }
}
