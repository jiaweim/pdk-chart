# ScatterChart User Guide

Use `ScatterChart` to plot pairs of values, compare groups, or display several measurements in a single bubble chart. This guide covers the pdk-chart API with `ScatterDatasetBuilder`, `PointSizeMode`, and `PointSizeUnit`. The four complete examples were compiled and rendered with JDK 25. They use inline data and require a Swing project with pdk-chart and its dependencies on the classpath.

**Start with one observation per row.** X and Y place the point. A series key identifies its group. Color and size can each encode another measurement. For example, a chart of stores can show visitors on the horizontal axis, revenue on the vertical axis, order count as bubble area, and customer rating as color. A tooltip can identify the store.

| Task | API | Section |
|---|---|---|
| Plot two arrays | `new ScatterChart(x, y, "X", "Y")` | [Quick start](#quick) |
| Group observations, show a legend, or connect points | `DatasetUtils.<String>scatter().seriesNames(keys)` | [Groups and interaction](#group) |
| Map numeric columns to color and size | `colorValues(...)` and `sizeValues(...)` | [Color and area](#mapped) |
| Interpret Z as a diameter in axis units | `ScatterChart.bubble(...)` | [Axis units](#axis) |
| Construct or update a dataset | `DatasetUtils.scatter(...)` | [Building and updating data](#data) |
| Embed a chart in an application | `ChartPanel` | [Swing integration](#swing) |
| Diagnose unexpected results | `getSourceIndex(...)` and display settings | [Troubleshooting](#trouble) |
| Find demos or migrate older code | `ScatterChart.bubble(...)` | [Project examples](#examples) |

<a id="quick"></a>

## 1. Quick start

Save this class as `QuickScatter.java` and run it in your project. The five points follow the curve y = x².

```java
import pdk.chart.ScatterChart;
import pdk.chart.model.PlotlyChartTheme;

public final class QuickScatter {
    static ScatterChart createChart() {
        double[] x = {0, 1, 2, 3, 4};
        double[] y = {0, 1, 4, 9, 16};
        var chart = new ScatterChart(x, y, "x", "y");
        PlotlyChartTheme.INSTANCE.apply(chart);
        return chart;
    }

    static void main() {
        createChart().show(760, 440);
    }
}
```

![Five points on the curve y = x²](images/QuickScatter.png)

[View QuickScatter.java](examples/QuickScatter.java)

`createChart()` creates and configures the chart. `show(760, 440)` opens a standalone window and schedules the Swing work internally. You can call it directly from `main`. To use your project's default theme, remove the `PlotlyChartTheme` import and the call to `apply`.

### Choose a data source

| Entry point | Use it for | How the chart interprets the third column |
|---|---|---|
| `new ScatterChart(x, y, "X", "Y")` | Two arrays of equal length | No third column |
| `new ScatterChart(x, y, z, "X", "Y", "Score")` | A continuous color scale | Z controls color. The color bar is labeled “Score”. |
| `new ScatterChart(data, "X", "Y")` | An existing XY dataset or a dataset built with the builder | The chart recognizes the optional color and size columns of a `ScatterDataset`. |
| `ScatterChart.bubble(xyz, "X", "Y", title, unit)` | Bubbles from an XYZ dataset | The explicit size column takes precedence. Otherwise Z controls size. |

For a plain `XYZDataset`, the three-argument dataset constructor leaves Z sizing off. To size points by Z, use `bubble(...)` or call `withZAsSize(true)` on the chart.

For a `ScatterDataset`, `getZValue()` returns the color value when a color column exists and falls back to the size value otherwise. When both columns are present, read them separately with `getColorValue()` and `getSizeValue()`.

<a id="group"></a>

## 2. Groups, legends, and source rows

The following example alternates observations from groups B and A. Each line connects points within one group. Series appear in the order their keys first occur, and each series retains the original order of its observations.

```java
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
```

![Weekly yield for groups B and A, with a line for each group](images/GroupedScatter.png)

[View GroupedScatter.java](examples/GroupedScatter.java)

B appears first, so its series index is 0. A has index 1. The constructor used here displays a legend automatically when the dataset contains multiple series. To show points alone, remove the two calls to `setSeriesLinesVisible`. To draw lines in increasing X order, sort whole rows before building the dataset so that all columns stay aligned.

| Series index | Item index within series | Source row | Sample |
|---:|---:|---:|---|
| 0 | 0 | 0 | B1 |
| 0 | 1 | 2 | B2 |
| 1 | 0 | 1 | A1 |
| 1 | 1 | 3 | A2 |

Insert the following snippet before `return chart;` in `GroupedScatter.createChart()`. The shorter snippets throughout this guide assume that the corresponding `chart` variable is in scope.

```java
int row = chart.getSourceIndex(0, 1);  // 2, the source row for B2
chart.setSeriesVisible(1, false);      // Hide A temporarily
chart.setSeriesVisible(1, true);       // Show A again
chart.setSeriesColor(0, new java.awt.Color(0x2563EB));
```

`getSourceIndex` returns the zero-based row number before grouping. Use it to look up the original record when a user selects a point. This also works when multiple observations share the same X and Y coordinates.

### Add tooltip fields

- `withSeriesLabel("Group")` names the series field in the built-in tooltip. The legend still displays the keys B and A.
- `withHoverData("Sample", values)` accepts an `Object[]` such as a `String[]` or `Double[]`. Supply one value per source row in the original X and Y order. Reusing a label replaces that field.
- To supply a primitive `double[]` as a tooltip column, use `java.util.Arrays.stream(values).boxed().toArray(Double[]::new)`.
- `withHoverData` requires a `DefaultScatterDataset` and the built-in tooltip generator. If you install a custom generator, add the extra fields in that generator.

<a id="mapped"></a>

## 3. Map values to color and area

Each circle represents a store. Its position shows visitors and revenue, its area shows order count, and its color shows customer rating. The largest circle at (25, 47) represents store E, which received 144 orders and a rating of 9.

```java
import pdk.chart.ScatterChart;
import pdk.chart.data.general.DatasetUtils;
import pdk.chart.model.PlotlyChartTheme;
import pdk.chart.renderer.xy.PointSizeMode;

import java.awt.Color;

public final class MappedScatter {
    static ScatterChart createChart() {
        var data = DatasetUtils.scatter("Stores")
                .x(new double[]{10, 14, 17, 22, 25, 29, 32, 37})
                .y(new double[]{24, 18, 35, 28, 47, 37, 53, 44})
                .sizeValues(new double[]{25, 100, 36, 81, 144, 49, 64, 121})
                .colorValues(new double[]{2, 8, 3, 7, 9, 4, 6, 1})
                .build();

        var chart = new ScatterChart(data, "Visitors (hundreds)", "Revenue (k)")
                .withSizeLabel("Orders")
                .withColorBarLabel("Rating")
                .withHoverData("Store", new String[]{"A", "B", "C", "D", "E", "F", "G", "H"})
                .withSizeMode(PointSizeMode.AREA)
                .withMaxPointSize(32)
                .withOpacity(0.85f);
        PlotlyChartTheme.INSTANCE.apply(chart);
        chart.withColorScale(new Color(0x4338CA), new Color(0x0284C7),
                        new Color(0x059669))
                .withColorRange(0, 10)
                .withColorBarWidth(14);
        chart.withDomainAxisMargin(0.1, 0.1)
                .withRangeAxisMargin(0.12, 0.12);
        return chart;
    }

    static void main() {
        createChart().show(760, 440);
    }
}
```

![Store revenue and visitors, with area for orders and color for rating](images/MappedScatter.png)

[View MappedScatter.java](examples/MappedScatter.java)

### Set values and labels separately

| Data | Display setting | Result |
|---|---|---|
| `seriesNames(keys)` | `withSeriesLabel("Group")` | Group membership and the series field name in tooltips |
| `sizeValues(orders)` | `withSizeLabel("Orders")` | Marker size and the size field name in tooltips |
| `colorValues(ratings)` | `withColorBarLabel("Rating")` | Continuous color, color bar title, and color field name in tooltips |
| Additional text | `withHoverData("Store", ids)` | A field shown only on hover |

For size alone, remove `colorValues` and the color scale and color bar settings. For color alone, remove `sizeValues` and the size settings. You can then use `withPointSize(8)` to give every point the same diameter.

### Configure a continuous color scale

- `withColorScale(...)` accepts at least two non-null colors, ordered from low to high values. The default continuous palette is Plasma.
- `withColorRange(0, 10)` fixes the range. When comparing monthly charts, use the same palette and range so that the same rating has the same color.
- `autoColorRange()` recalculates the range from finite Z values in the current dataset. Call it after updating the data if you want the scale to follow the new values.
- `withColorBarVisible(false)` hides the bar while retaining the point colors. `withColorBarWidth(14)` sets the width of the color strip. Configure the color mapping before customizing the bar.
- A series legend identifies categories. A color bar explains a continuous scale. When you use both, the continuous scale controls the point fill for mapped values. Use `setSeriesShape` to distinguish groups by shape.

### Calculate marker size

Adding a size column to a regular scatter chart defaults to `SCREEN` units and `AREA` mode. For a circle, let v be the current size value, M the largest valid positive value across all series, and D the maximum diameter set by `withMaxPointSize`. The following formulas assume a minimum diameter of zero.

| Mode | Screen diameter | Example with v = 36, M = 144, D = 32 |
|---|---|---:|
| `PointSizeMode.AREA` | D × √(v / M) | 16 |
| `PointSizeMode.DIAMETER` | D × v / M | 8 |

Use area for counts such as orders. A store with 36 orders has one quarter as many orders as a store with 144. Halving the diameter gives its circle one quarter of the area. If your measurement already represents a diameter, choose `DIAMETER`.

```java
chart.withMaxPointSize(32).withMinPointSize(4);
chart.withPointSize(8);          // Temporarily set all markers to 8 units
chart.withAutomaticPointSize();  // Clear the override and restore size mapping
```

Screen sizes use Java2D user-space units. The default maximum is 20 and the default minimum is 0. The maximum must be finite and positive. The minimum must lie between zero and the maximum. A positive minimum enlarges small positive values and can change their area ratios. Hidden series still contribute to the reference maximum, so toggling a series keeps the remaining points at the same size.

`withOpacity(0.85f)` sets marker opacity. A value of 0 makes markers transparent and 1 makes them opaque.

<a id="axis"></a>

## 4. Scale bubbles in axis units

When a diameter represents a physical distance, such as the width of a coverage area, you may want bubbles to grow and shrink as the viewer zooms. This example uses an XYZ dataset with diameters in Z. Both axes run from 0 to 10.

```java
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
```

![Four bubbles drawn with independent X and Y scales](images/AxisBubbles.png)

[View AxisBubbles.java](examples/AxisBubbles.java)

**Why are the bubbles elliptical?** The plot is wider than it is tall, so one X unit takes up more screen space than one Y unit. `BOTH_AXES` converts width and height independently. The second point is centered at (4, 7) and has Z = 2. Its bubble spans 3 to 5 on X and 6 to 8 on Y.

| `PointSizeUnit` | How the chart calculates the dimensions | When to use it |
|---|---|---|
| `SCREEN` | Normalizes by the dataset maximum. Zooming the axes leaves the screen size unchanged. | Compare quantities such as orders or visitors. |
| `DOMAIN_AXIS` | Uses the domain axis scale for both dimensions. | Express the diameter in domain units and keep circles round. |
| `RANGE_AXIS` | Uses the range axis scale for both dimensions. | Express the diameter in range units and keep circles round. |
| `BOTH_AXES` | Converts each dimension using its own axis. | Read the extent of a bubble against both axes. |

In the default vertical orientation, X is the domain axis and Y is the range axis. The `bubble(...)` factory defaults to area mapping for screen units and diameter mapping for axis units. Changing the unit later with `withSizeUnit` preserves the current mode.

To switch this example to area mapping in screen units, import `pdk.chart.renderer.xy.PointSizeMode` in `AxisBubbles` and add the following calls before returning the chart.

```java
chart.withSizeUnit(PointSizeUnit.SCREEN)
        .withSizeMode(PointSizeMode.AREA)
        .withMaxPointSize(36);
```

Axis units ignore the screen minimum and maximum. The conversion measures the display distance from zero to the mapped value, so use `SCREEN` for logarithmic axes. In axis-based `DIAMETER` mode, the chart takes the absolute distance and may draw negative values. Filter them out if they represent invalid measurements. Area mapping and screen sizing require finite positive size values.

<a id="data"></a>

## 5. Build and update datasets

**To initialize several columns at once**, start with `DatasetUtils.scatter(...)`. The builder accepts a mix of `double[]` and `Double[]` columns in any order.

```java
var builder = DatasetUtils.scatter("Batch 1")
        .x(new double[]{1, 2, 3})
        .y(new Double[]{3.5, 4.0, 5.5});
var first = builder.sizeValues(new double[]{10, 20, 30}).build();
var second = builder.sizeValues(new double[]{30, 20, 10}).build();
```

- `scatter(key)` starts a single series. After calling `DatasetUtils.<String>scatter()`, supply either `seriesKey(key)` or `seriesNames(keys)`. If you call both, the last call determines the grouping.
- X and Y are required. Size and color are optional. All columns must have the same length, and series keys must be non-null. A null element in a boxed numeric array becomes `Double.NaN`.
- The builder takes a snapshot when you supply a column. Changing the original array or reusing the builder leaves earlier datasets intact. In the example above, the first size in `first` remains 10.
- `DefaultScatterDataset.withSizeValues(...)` returns a new dataset. Assign the result to keep the change. `ScatterChart.withSizeValues(...)` updates the current chart and returns it.

**To change individual columns on an existing chart**, use the chart methods. Insert this snippet before `return chart;` in `QuickScatter.createChart()`. The five values in each column correspond to the original five observations.

```java
chart.withSizeValues(new double[]{1, 4, 9, 16, 25}, "Count")
        .withColorValues(new double[]{10, 20, 30, 40, 50}, "Score")
        .withMaxPointSize(24);
```

Column replacement requires a `DefaultScatterDataset`. If you only need to rename a field, call `withSizeLabel`, `withSeriesLabel`, or `withColorBarLabel` without supplying the data again. For a large chart with several columns, build the entire dataset before creating the chart to avoid repeated dataset replacements and update notifications.

<a id="swing"></a>

## 6. Embed a chart in Swing

To display the chart in an existing window, add the following method to `QuickScatter` and put the returned panel in your container. Create the panel and update Swing components on the event dispatch thread. The host window displays the chart, so omit the separate `chart.show()` call.

```java
public static javax.swing.JPanel createDemoPanel() {
    var chart = createChart();
    chart.setPannable(true, true);
    var panel = new pdk.chart.swing.ChartPanel(chart);
    panel.setMouseWheelEnabled(true);
    panel.setDomainZoomable(true);
    panel.setRangeZoomable(true);
    return panel;
}
```

For a grouped chart, bind a checkbox to the visibility of one series. Place this snippet in a Swing panel that has access to the chart created by `GroupedScatter`, then add `box` to the controls.

```java
int series = 0;
var box = new javax.swing.JCheckBox("B", chart.isSeriesVisible(series));
box.addItemListener(e -> chart.setSeriesVisible(series, box.isSelected()));
```

### Common display settings

| Goal | API |
|---|---|
| Give all markers a fixed size | `chart.withPointSize(8)` |
| Use square markers | `chart.withPointShape(new java.awt.geom.Rectangle2D.Double(-3, -3, 6, 6))` |
| Restore circular markers | `chart.setCircleShape(6)`. Explicit per-series shapes still take precedence. |
| Show points only | `chart.setLinesVisible(false)`. Also update any explicit per-series line settings. |
| Set the X and Y ranges | `chart.setDomainAxisRange(0, 10)` and `chart.setRangeAxisRange(0, 20)` |
| Add 10% at each end of the automatic ranges | `chart.withDomainAxisMargin(0.1, 0.1)` and `chart.withRangeAxisMargin(0.1, 0.1)` |
| Hide marker outlines | `chart.setDrawOutlines(false)` |

Apply the theme before setting colors, shapes, or axis styles that should override its defaults. When you set explicit axis bounds, expand the bounds yourself to leave room for large markers.

<a id="trouble"></a>

## 7. Troubleshooting

| Symptom | What to check |
|---|---|
| Adding a third column produces a color bar, but the markers have equal sizes. | The three-array constructor uses Z for color. Use `sizeValues` or `ScatterChart.bubble` to set bubble size. |
| All points look the same size after adding a size column. | Call `withAutomaticPointSize()` to clear a fixed size. Check whether the column is constant or the minimum size is too high. |
| Some points are missing. | Check for non-finite X or Y coordinates, zero or missing sizes, negative sizes in area or screen mode, and points outside the manual axis bounds. |
| Bubbles are clipped at the edges. | Increase the margins for automatic ranges or expand fixed bounds. Allow for the bubble radius when using axis units. |
| Setting the color bar label throws an exception. | Configure a continuous color mapping first. For example, supply `colorValues(...)` to the builder and create a chart from the resulting dataset. |
| Tooltips show the wrong records after grouping. | Supply tooltip columns in source order. Check the row returned by `getSourceIndex(series, item)`. |
| The chart ignores my series colors. | Check for a continuous color mapping. Omit the numeric color column if you want color to identify categories only. |
| Equal values have different marker sizes across charts. | Screen sizing uses each dataset's own maximum. Two charts with the same maximum diameter can still have different value-to-size ratios. |

<a id="examples"></a>

## 8. Examples in the pdk-chart project

| Class | What it demonstrates |
|---|---|
| `Scatter1` and `Scatter2` | Basic arrays and the Iris dataset |
| `Scatter3` | Grouping by species, sizing by petal length, and adding a tooltip column |
| `Scatter4` | Continuous color based on petal length |
| `Scatter5` | Using petal width for color and petal length for size |
| `BubbleChartDemo1` and `BubbleChartDemo2` | Sizing by the range axis or both axes and configuring labels |
| `HideSeriesDemo3` | Toggling series with checkboxes |

Find `Scatter1` through `Scatter5` in `src/test/java/pdk/chart/demo/plotly/`. The other examples are in `src/test/java/pdk/chart/demo/`.

### Migrating from earlier versions

| Earlier API | Current API |
|---|---|
| `BubbleChart` | `ScatterChart.bubble(...)` |
| `BubbleSizeMode` | `PointSizeMode` |
| `SCALE_ON_DOMAIN_AXIS` | `PointSizeUnit.DOMAIN_AXIS` |
| `SCALE_ON_RANGE_AXIS` | `PointSizeUnit.RANGE_AXIS` |
| `SCALE_ON_BOTH_AXES` | `PointSizeUnit.BOTH_AXES` |
