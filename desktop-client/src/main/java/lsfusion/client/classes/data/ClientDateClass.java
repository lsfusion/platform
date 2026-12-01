package lsfusion.client.classes.data;

import lsfusion.base.BaseUtils;
import lsfusion.base.DateConverter;
import lsfusion.client.ClientResourceBundle;
import lsfusion.client.classes.ClientTypeClass;
import lsfusion.client.form.property.ClientPropertyDraw;
import lsfusion.client.form.property.cell.classes.controller.DatePropertyEditor;
import lsfusion.client.form.property.cell.classes.controller.PropertyEditor;
import lsfusion.client.form.property.cell.classes.view.DatePropertyRenderer;
import lsfusion.client.form.property.cell.view.PropertyRenderer;
import lsfusion.client.form.property.table.view.AsyncChangeInterface;
import lsfusion.client.view.MainFrame;
import lsfusion.interop.classes.DataType;

import java.awt.*;
import java.text.DateFormat;
import java.text.Format;
import java.text.ParseException;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import static lsfusion.base.DateConverter.*;
import static lsfusion.client.form.property.cell.EditBindingMap.EditEventFilter;

public class ClientDateClass extends ClientFormatClass<SimpleDateFormat> implements ClientTypeClass {

    public final static ClientDateClass instance = new ClientDateClass();

    public byte getTypeId() {
        return DataType.DATE;
    }

    @Override
    protected Object getDefaultWidthValue() {
        return MainFrame.wideFormattableDate;
    }

    @Override
    public int getFullWidthString(String widthString, FontMetrics fontMetrics, ClientPropertyDraw propertyDraw) {
        int result = super.getFullWidthString(widthString, fontMetrics, propertyDraw);
        if(propertyDraw.isEditableChangeAction()) // добавляем кнопку если не readonly
            result += MainFrame.getIntUISize(18);
        return result;
    }

    public SimpleDateFormat getDefaultFormat() {
        return MainFrame.tFormats.date;
    }

    @Override
    public SimpleDateFormat createUserFormat(String pattern) {
        return new SimpleDateFormat(pattern);
    }

    public PropertyRenderer getRendererComponent(ClientPropertyDraw property) {
        return new DatePropertyRenderer(property);
    }

    @Override
    protected SimpleDateFormat getEditFormat(Format format, boolean width) {
        SimpleDateFormat result;
        if (!(format instanceof SimpleDateFormat)) {
            //use default pattern
            result = new SimpleDateFormat("dd.MM.yy");
        } else {
            if (!width) {
                String pattern = BaseUtils.getValidEditDateFormat(((SimpleDateFormat) format).toPattern(), false);
                format = pattern != null ? new SimpleDateFormat(pattern) : DateFormat.getDateInstance(DateFormat.SHORT);
            }
            result = createDateEditFormat((SimpleDateFormat) format);
        }
        result.set2DigitYearStart(MainFrame.tFormats.date.get2DigitYearStart());

        return result;
    }

    //converts the given format into a new one where every numeric field gets its maximum width
    //this is needed to build a correct mask for the editor
    public static SimpleDateFormat createDateEditFormat(SimpleDateFormat simpleFormat) {
        String doubleSymbols = "GMwdaHhKkms";

        String pattern = simpleFormat.toPattern();
        int patternLength = pattern.length();
        StringBuilder resultPattern = new StringBuilder(patternLength);
        for (int i = 0; i < patternLength;) {
            char ch = pattern.charAt(i);

            int chCnt = 1;
            while (i + chCnt < patternLength && pattern.charAt(i + chCnt) == ch) ++chCnt;
            i += chCnt;

            if (ch == 'Y' || ch == 'y') {
                if (chCnt > 2) {
                    chCnt = 4;
                } else {
                    chCnt = 2;
                }
            } else if (ch == 'S') {
                chCnt = 3;
            } else if (doubleSymbols.indexOf(ch) != -1) {
                //round up to the nearest even number
                chCnt = ((chCnt + 1) >> 1) << 1;
            }
            for (int j = 0; j < chCnt; ++j) {
                resultPattern.append(ch);
            }
        }

        return new SimpleDateFormat(resultPattern.toString());
    }

    @Override
    public PropertyEditor getDataClassEditorComponent(Object value, ClientPropertyDraw property, AsyncChangeInterface asyncChange) {
        return new DatePropertyEditor(value, getEditFormat(property), property);
    }

    public LocalDate parseString(String s) throws ParseException {
        try {
            try {
                return sqlDateToLocalDate(safeDateToSql(parseStrict(MainFrame.tFormats.date, s)));
            } catch (ParseException ignored) {
            }
            LocalDateTime result = DateConverter.smartParse(s);
            return result != null ? result.toLocalDate() : null;
        } catch (Exception e) {
            throw new ParseException(s +  ClientResourceBundle.getString("logics.classes.can.not.be.converted.to.date"), 0);
        }
    }

    static Date parseStrict(SimpleDateFormat format, String s) throws ParseException {
        SimpleDateFormat strictFormat = (SimpleDateFormat) format.clone();
        strictFormat.setLenient(false);
        ParsePosition position = new ParsePosition(0);
        Date date = strictFormat.parse(s, position);
        if (date == null || position.getIndex() != s.length())
            throw new ParseException(s, Math.max(position.getErrorIndex(), position.getIndex()));
        return date;
    }

    @Override
    public String formatString(Object obj) {
        return obj != null ? ((LocalDate) obj).format(MainFrame.tFormats.dateFormatter) : "";
    }

    @Override
    public String toString() {
        return ClientResourceBundle.getString("logics.classes.date");
    }

    @Override
    public EditEventFilter getEditEventFilter() {
        return ClientIntegralClass.numberEditEventFilter;
    }
}
