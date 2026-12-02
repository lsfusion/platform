package lsfusion.interop.form.object.table.grid.user.toolbar;

import java.io.Serializable;

// the statistics of a column over the rows its sum is calculated over, null where its class has no such statistic
public class ColumnStatistics implements Serializable {
    public final long rows;
    public final long filled;
    public final Long checked; // the rows of TRUE
    public final Long distinct;
    public final Object mostFrequent; // the least of several
    public final Long mostFrequentCount;
    public final Object min;
    public final Object max;
    public final Number range; // of a date or a time in milliseconds
    public final Number sum; // 0 where there are no values, as the toolbar's sum
    public final Number average;
    public final Number median;
    public final Long negative;
    public final Integer minLength;
    public final Integer maxLength;

    public ColumnStatistics(long rows, long filled, Long checked,
                            Long distinct, Object mostFrequent, Long mostFrequentCount, Object min, Object max, Number range,
                            Number sum, Number average, Number median, Long negative,
                            Integer minLength, Integer maxLength) {
        this.rows = rows;
        this.filled = filled;
        this.checked = checked;
        this.distinct = distinct;
        this.mostFrequent = mostFrequent;
        this.mostFrequentCount = mostFrequentCount;
        this.min = min;
        this.max = max;
        this.range = range;
        this.sum = sum;
        this.average = average;
        this.median = median;
        this.negative = negative;
        this.minLength = minLength;
        this.maxLength = maxLength;
    }
}
