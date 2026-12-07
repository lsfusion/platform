package lsfusion.gwt.client.form.object.table.grid.user.toolbar;

import net.customware.gwt.dispatch.shared.Result;

import java.io.Serializable;

// ColumnStatistics, the values of the column as the form's values come to the client
public class GColumnStatistics implements Result {
    public Long rows;
    public Long filled;
    public Long checked;
    public Long distinct;
    public Serializable mostFrequent;
    public Long mostFrequentCount;
    public Serializable min;
    public Serializable max;
    public Number range;
    public Number sum;
    public Number average;
    public Number median;
    public Long negative;
    public Integer minLength;
    public Integer maxLength;
}
