package pdk.chart.demo;

import java.util.List;

import pdk.chart.*;
import pdk.chart.model.ChartRenderingInfo;
import pdk.chart.data.statistics.*;
import pdk.chart.plot.PlotOrientation;
import pdk.chart.renderer.category.*;
import pdk.chart.entity.CategoryItemEntity;

public final class ViolinChecks {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) throws Exception {
        double[] y = KernelDensityEstimator.evaluate(new double[]{0}, new double[]{-1, 0, 1}, 1);
        check(y[0] == y[2] && Math.abs(y[1] - 0.3989422804014327) < 1e-12);
        var calc = new ViolinCalculator(257, 1.0, 1, 2);
        var v = calc.calculate(new double[]{1, Double.NaN, 3, 2, Double.POSITIVE_INFINITY});
        check(v.getCount() == 3 && v.getValue(0) == -1 && v.getValue(256) == 5);
        check(v.getArea() > 0.98 && v.getArea() < 1);
        check(calc.calculate(new double[0]) == null);
        check(calc.calculate(new double[]{3}).getPointCount() == 1);
        check(new ViolinCalculator().calculate(new double[]{0, 0, 0, 0, 0, 0, 1}).getBandwidth() > 0);
        var d = new DefaultViolinCategoryDataset<String, String>(calc);
        d.add(v, "a", "one");
        d.add(List.of(20, 20), "b", "one");
        d.add(new double[0], "b", "two");
        check(d.getValue("a", "one").doubleValue() == 2 && d.getValue(1, 1) == null);
        check(d.getRangeLowerBound(true) == -1 && d.getRangeUpperBound(true) == 20);
        var chart = new CategoryViolinChart(d, null, null, false);
        chart.createBufferedImage(500, 300);
        chart.getRenderer().setSeriesVisible(1, false);
        check(chart.getRenderer().findRangeBounds(d).getUpperBound() == 5);
        d.remove("b", "one");
        d.clear();
        check(d.getRowCount() == 0);
        var demo = ViolinDemo.example();
        int renders = 0;
        for (var o : new PlotOrientation[]{PlotOrientation.VERTICAL, PlotOrientation.HORIZONTAL})
            for (var scale : ViolinScale.values())
                for (var side : ViolinSide.values())
                    for (var inner : ViolinInner.values()) {
                        demo.withScale(scale).withInner(inner).withSide(side).withOrientation(o);
                        var info = new ChartRenderingInfo();
                        demo.createBufferedImage(600, 400, info);
                        int count = 0;
                        for (Object entity : info.getEntityCollection().getEntities()) {
                            if (entity instanceof CategoryItemEntity e) {
                                check(e.getToolTipText().contains("median="));
                                check(!e.getArea().getBounds2D().isEmpty());
                                count++;
                            }
                        }
                        check(count == 6);
                        renders++;
                    }
        System.out.println("PASS: statistics, ranges, data changes and " + renders + " render combinations");
    }
}
