package pdk.chart.util;

import java.util.Arrays;

/**
 * Utility methods for working with arrays.
 */
public class ArrayUtils {

    /**
     * Private constructor prevents object creation.
     */
    private ArrayUtils() {}

    /**
     * Returns an array of evenly spaced values over the closed interval
     * from {@code start} to {@code end}, including both endpoints.
     * <p>
     * The spacing between consecutive values is calculated as
     * {@code (end - start) / (count - 1)}. The resulting sequence is
     * ascending if {@code start < end}, descending if {@code start > end},
     * and constant if {@code start == end}.
     * <p>
     * The last element is explicitly set to {@code end} to eliminate
     * rounding errors at the upper endpoint.
     * <p>
     * For example:
     * <pre>{@code
     * linspace(0.0, 1.0, 5);  // [0.0, 0.25, 0.5, 0.75, 1.0]
     * linspace(0.0, 10.0, 6); // [0.0, 2.0, 4.0, 6.0, 8.0, 10.0]
     * linspace(5.0, 1.0, 5);  // [5.0, 4.0, 3.0, 2.0, 1.0]
     * linspace(2.0, 2.0, 3);  // [2.0, 2.0, 2.0]
     * }</pre>
     *
     * @param start the first value of the sequence (inclusive)
     * @param end   the last value of the sequence (inclusive)
     * @param count the number of values to generate, at least 2
     * @return a new array containing {@code count} evenly spaced values
     * @throws IllegalArgumentException if {@code count} is less than 2
     */
    public static double[] linspace(double start,
            double end, int count) {
        if (count < 2) {
            throw new IllegalArgumentException("count must be at least 2.");
        }

        double[] result = new double[count];
        double step = (end - start) / (count - 1);

        for (int i = 0; i < count - 1; i++) {
            result[i] = start + i * step;
        }

        result[count - 1] = end;

        return result;
    }

    /**
     * Clones a two-dimensional array of floats.
     *
     * @param array the array.
     * @return A clone of the array.
     */
    public static float[][] clone(float[][] array) {

        if (array == null) {
            return null;
        }
        float[][] result = new float[array.length][];
        System.arraycopy(array, 0, result, 0, array.length);

        for (int i = 0; i < array.length; i++) {
            float[] child = array[i];
            float[] copychild = new float[child.length];
            System.arraycopy(child, 0, copychild, 0, child.length);
            result[i] = copychild;
        }

        return result;
    }

    /**
     * Returns {@code true} if all the references in {@code array1}
     * are equal to all the references in {@code array2} (two
     * {@code null} references are considered equal for this test).
     *
     * @param array1 the first array ({@code null} permitted).
     * @param array2 the second array ({@code null} permitted).
     * @return A boolean.
     */
    public static boolean equalReferencesInArrays(Object[] array1,
            Object[] array2) {
        if (array1 == null) {
            return (array2 == null);
        }
        if (array2 == null) {
            return false;
        }
        if (array1.length != array2.length) {
            return false;
        }
        for (int i = 0; i < array1.length; i++) {
            if (array1[i] == null) {
                if (array2[i] != null) {
                    return false;
                }
            }
            if (array2[i] == null) {
                if (array1[i] != null) {
                    return false;
                }
            }
            if (array1[i] != array2[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * Tests two float arrays for equality.
     *
     * @param array1 the first array ({@code null} permitted).
     * @param array2 the second arrray ({@code null} permitted).
     * @return A boolean.
     */
    public static boolean equal(float[][] array1, float[][] array2) {
        if (array1 == null) {
            return (array2 == null);
        }

        if (array2 == null) {
            return false;
        }

        if (array1.length != array2.length) {
            return false;
        }

        for (int i = 0; i < array1.length; i++) {
            if (!Arrays.equals(array1[i], array2[i])) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns {@code true} if any two items in the array are equal to
     * one another.  Any {@code null} values in the array are ignored.
     *
     * @param array the array to check.
     * @return A boolean.
     */
    public static boolean hasDuplicateItems(Object[] array) {
        for (int i = 0; i < array.length; i++) {
            for (int j = 0; j < i; j++) {
                Object o1 = array[i];
                Object o2 = array[j];
                if (o1 != null && o2 != null) {
                    if (o1.equals(o2)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
