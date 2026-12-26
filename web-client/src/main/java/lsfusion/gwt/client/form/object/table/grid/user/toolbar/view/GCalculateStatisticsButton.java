package lsfusion.gwt.client.form.object.table.grid.user.toolbar.view;

import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.TableElement;
import com.google.gwt.dom.client.TableRowElement;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.user.client.ui.FlowPanel;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.EscapeUtils;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.StaticImage;
import lsfusion.gwt.client.classes.GType;
import lsfusion.gwt.client.classes.data.GADateType;
import lsfusion.gwt.client.classes.data.GDateType;
import lsfusion.gwt.client.classes.data.GIntegralType;
import lsfusion.gwt.client.classes.data.GLogicalType;
import lsfusion.gwt.client.classes.data.GStringType;
import lsfusion.gwt.client.classes.data.GYearType;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GColumnStatistics;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.PValue;

import java.io.Serializable;

import static lsfusion.gwt.client.form.object.table.grid.user.toolbar.view.GCalculateSumButton.formatNumber;

public abstract class GCalculateStatisticsButton extends GToolbarButton {
    private static final ClientMessages messages = ClientMessages.Instance.get();

    public GCalculateStatisticsButton() {
        super(StaticImage.STATISTICS, messages.formQueriesCalculateStatistics());
    }

    public void showPopup(GColumnStatistics statistics, GPropertyDraw property) {
        GType type = property.getValueType();
        TableElement table = Document.get().createTableElement();
        table.setClassName("column-statistics");
        addRow(table, messages.formQueriesNumberOfEntries(), formatNumber(statistics.rows));
        if (type instanceof GLogicalType && ((GLogicalType) type).threeState) {
            addRow(table, messages.formQueriesStatisticsYes(), formatNumber(statistics.checked));
            addRow(table, messages.formQueriesStatisticsNo(), formatNumber(statistics.filled - statistics.checked));
            addRow(table, messages.formQueriesStatisticsNotSet(), formatNumber(statistics.rows - statistics.filled));
        } else {
            String filled = formatNumber(statistics.filled);
            if (statistics.rows > 0)
                filled += " (" + NumberFormat.getPercentFormat().format((double) statistics.filled / statistics.rows) + ")";
            addRow(table, type instanceof GLogicalType ? messages.formQueriesStatisticsChecked() : messages.formQueriesStatisticsFilled(), filled);
        }
        if (statistics.distinct != null) {
            String distinct = formatNumber(statistics.distinct);
            long duplicates = statistics.filled - statistics.distinct;
            // a repeated number or string may be a mistake - a code, a document's number -, a repeated date or object is usual
            boolean showDuplicates = duplicates > 0 && (type instanceof GIntegralType && !(type instanceof GYearType) || type instanceof GStringType);
            addRow(table, messages.formQueriesStatisticsDistinct(), showDuplicates ? messages.formQueriesStatisticsDistinctDuplicates(distinct, formatNumber(duplicates)) : distinct);
        }
        if (statistics.mostFrequentCount != null && statistics.mostFrequentCount > 1)
            addRow(table, messages.formQueriesStatisticsMostFrequent(), formatValue(statistics.mostFrequent, property) + " (" + formatNumber(statistics.mostFrequentCount) + ")");
        if (statistics.min != null) {
            boolean dateOrYear = type instanceof GADateType || type instanceof GYearType;
            addRow(table, dateOrYear ? messages.formQueriesStatisticsEarliest() : messages.formQueriesStatisticsMin(), formatValue(statistics.min, property));
            addRow(table, dateOrYear ? messages.formQueriesStatisticsLatest() : messages.formQueriesStatisticsMax(), formatValue(statistics.max, property));
        }
        if (statistics.minLength != null)
            addRow(table, messages.formQueriesStatisticsLength(), statistics.minLength.equals(statistics.maxLength)
                    ? formatNumber(statistics.minLength) : formatNumber(statistics.minLength) + "\u2013" + formatNumber(statistics.maxLength));
        if (statistics.range != null)
            addRow(table, messages.formQueriesStatisticsRange(), formatRange(statistics.range, type));
        if (statistics.sum != null)
            addRow(table, messages.formQueriesSumResult(), formatNumber(statistics.sum));
        if (statistics.average != null)
            addRow(table, messages.formQueriesStatisticsAverage(), formatNumber(statistics.average));
        if (statistics.median != null)
            addRow(table, messages.formQueriesStatisticsMedian(), formatNumber(statistics.median));
        if (statistics.negative != null && statistics.negative > 0)
            addRow(table, messages.formQueriesStatisticsNegative(), formatNumber(statistics.negative));

        FlowPanel panel = new FlowPanel();
        panel.add(EscapeUtils.toHTML(messages.formQueriesCalculateStatistics() + " [" + property.getNotEmptyCaption() + "]"));
        panel.getElement().appendChild(table);
        GwtClientUtils.showTippyPopup(this, panel);
    }

    private static void addRow(TableElement table, String caption, String value) {
        TableRowElement row = table.insertRow(-1);
        row.insertCell(-1).setInnerText(caption);
        row.insertCell(-1).setInnerText(value);
    }

    private static String formatValue(Serializable value, GPropertyDraw property) {
        return property.getValueType().formatString(PValue.convertFileValue(value), property.getPattern());
    }

    // the range of a date or a time is in milliseconds: shown as days, and of a time with HH:mm:ss, alone under a day
    private static String formatRange(Number range, GType type) {
        if (!(type instanceof GADateType))
            return formatNumber(range);

        long seconds = range.longValue() / 1000;
        String days = messages.formQueriesStatisticsDays(formatNumber(seconds / 86400));
        if (type instanceof GDateType)
            return days;

        long time = seconds % 86400;
        String hours = pad(time / 3600) + ":" + pad(time / 60 % 60) + ":" + pad(time % 60);
        return seconds >= 86400 ? days + " " + hours : hours;
    }

    private static String pad(long value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }
}
