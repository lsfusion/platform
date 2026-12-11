package lsfusion.client.form.property.cell.classes.controller;

import com.toedter.calendar.JCalendar;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Date;
import java.util.Locale;

import static org.junit.Assert.assertEquals;

// The calendar of the date editor (JCalendar) prints to the log that it has no bundle for the user's locale: jcalendar
// ships only language_COUNTRY bundles, so the client keeps the base one for every other locale
public class DatePropertyEditorTest {

    @Test
    public void calendarBundle() {
        Locale defaultLocale = Locale.getDefault(), display = Locale.getDefault(Locale.Category.DISPLAY), format = Locale.getDefault(Locale.Category.FORMAT);
        PrintStream out = System.out;
        ByteArrayOutputStream printed = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(printed, true));
            for (Locale locale : new Locale[] {new Locale("en"), new Locale("ru"), new Locale("ru", "BY"), new Locale("uz")}) {
                Locale.setDefault(locale); // as the client sets the user's
                new JCalendar((Date) null).setWeekOfYearVisible(false); // as the editor makes it (the look and feel it needs itself is not set here)
            }
        } finally {
            System.setOut(out);
            Locale.setDefault(defaultLocale); // the default of each category with it, which a machine may have set apart
            Locale.setDefault(Locale.Category.DISPLAY, display);
            Locale.setDefault(Locale.Category.FORMAT, format);
        }
        assertEquals("", printed.toString());
    }
}
