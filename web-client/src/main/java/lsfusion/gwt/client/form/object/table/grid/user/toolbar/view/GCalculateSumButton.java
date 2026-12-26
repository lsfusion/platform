package lsfusion.gwt.client.form.object.table.grid.user.toolbar.view;

import com.google.gwt.i18n.client.NumberFormat;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.base.EscapeUtils;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.StaticImage;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.view.MainFrame;

import java.math.BigDecimal;

public abstract class GCalculateSumButton extends GToolbarButton {
    private static final ClientMessages messages = ClientMessages.Instance.get();

    public GCalculateSumButton() {
        super(MainFrame.useBootstrap ? "Σ" : null, MainFrame.useBootstrap ? null : StaticImage.SUM, messages.formQueriesCalculateSum());
    }

    public void showPopup(Number result, GPropertyDraw property) {
        String caption = property.getNotEmptyCaption();
        String text = result == null
                ? messages.formQueriesUnableToCalculateSum() + " [" + caption + "]"
                : messages.formQueriesSumResult() + " [" + caption + "]: ";

        if (result != null) {
            text = text + formatNumber(result);
        }

        GwtClientUtils.showTippyPopup(this, EscapeUtils.toHTML(text));
    }

    static String formatNumber(Number number) {
        NumberFormat format = NumberFormat.getDecimalFormat();
        if (number instanceof BigDecimal) {
            // a copy: GWT caches the decimal format, and the digits overridden in it would stay for every number it formats
            format = NumberFormat.getFormat(format.getPattern());
            format.overrideFractionDigits(0, ((BigDecimal) number).scale());
        }
        return format.format(number);
    }
}