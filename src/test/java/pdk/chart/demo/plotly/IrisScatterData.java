package pdk.chart.demo.plotly;

import pdk.chart.data.general.DatasetUtils;
import pdk.chart.data.xy.ScatterDatasetBuilder;

import java.util.Arrays;
import java.util.Map;

/**
 * Typed access to the Iris columns shared by the scatter examples.
 */
final class IrisScatterData {
    private final Map<String, Object[]> columns = Datasets.iris();

    /**
     * Starts a single series with sepal width on X and length on Y.
     */
    ScatterDatasetBuilder<String> sepals() {
        return DatasetUtils.scatter("")
                .x((Double[]) columns.get("Sepal Width"))
                .y((Double[]) columns.get("Sepal Length"));
    }

    /**
     * Returns the species labels without the Iris prefix.
     */
    String[] species() {
        return Arrays.stream((String[]) columns.get("Class"))
                .map(name -> name.startsWith("Iris-") ? name.substring(5) : name)
                .toArray(String[]::new);
    }

    /**
     * Returns petal lengths in source order.
     */
    Double[] petalLength() {
        return (Double[]) columns.get("Petal Length");
    }

    /**
     * Returns petal widths in source order.
     */
    Double[] petalWidth() {
        return (Double[]) columns.get("Petal Width");
    }
}
