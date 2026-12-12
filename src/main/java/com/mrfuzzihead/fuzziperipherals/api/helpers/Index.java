package com.mrfuzzihead.fuzziperipherals.api.helpers;

/** Architecture-aware collection index with a zero-based value and script offset. */
public final class Index extends Number implements Comparable<Index> {

    private static final long serialVersionUID = 2L;

    public final int value;
    public final int offset;

    private Index(int value, int offset) {
        this.value = value;
        this.offset = offset;
    }

    public static Index fromJava(int zeroBasedValue, int offset) {
        return new Index(zeroBasedValue, offset);
    }

    public static Index toJava(int nonZeroBasedValue, int offset) {
        return new Index(nonZeroBasedValue - offset, offset);
    }

    @Override
    public int intValue() {
        return value + offset;
    }

    @Override
    public long longValue() {
        return (long) value + offset;
    }

    @Override
    public float floatValue() {
        return (float) value + offset;
    }

    @Override
    public double doubleValue() {
        return (double) value + offset;
    }

    @Override
    public int compareTo(Index other) {
        return Integer.compare(value, other.value);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Index && ((Index) other).value == value;
    }

    @Override
    public int hashCode() {
        return value;
    }

    @Override
    public String toString() {
        return Integer.toString(value + offset);
    }

    public void checkElementIndex(String name, int size) {
        if (size < 0) {
            throw new IllegalArgumentException("Negative size: " + size);
        }
        if (value < 0) {
            throw new IndexOutOfBoundsException(name + " must be at least " + offset);
        }
        if (value >= size) {
            throw new IndexOutOfBoundsException(name + " must be less than " + (size + offset));
        }
    }

    public void checkElementIndex(int size) {
        checkElementIndex("index", size);
    }
}
