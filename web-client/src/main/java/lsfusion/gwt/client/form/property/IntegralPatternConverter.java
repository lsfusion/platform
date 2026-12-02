package lsfusion.gwt.client.form.property;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.i18n.client.LocaleInfo;
import lsfusion.gwt.client.base.GwtClientUtils;

public class IntegralPatternConverter {
    public static JavaScriptObject convert(String pattern) {
        if(pattern == null)
            return null;

        JavaScriptObject options = GwtClientUtils.newObject();
        DecimalPatternOptions pOptions = getDecimalPatternOptions(pattern);
        
        if (pOptions.maxFractionalLength > 0) // a mask without decimals, of #,##0 or #,##0., takes no decimal separator
            substituteDecimalSeparator(options, LocaleInfo.getCurrentLocale().getNumberConstants().decimalSeparator(),
                    LocaleInfo.getCurrentLocale().getNumberConstants().groupingSeparator());

        if (pOptions.isIntegerPattern) {
            GwtClientUtils.setAttribute(options, "alias", "integer");
        } else {
            GwtClientUtils.setAttribute(options, "alias", "decimal");
//            if (pOptions.minFractionalLength == 0 || pOptions.minFractionalLength == pOptions.maxFractionalLength) { // .### or .000
            GwtClientUtils.setAttribute(options, "digits", String.valueOf(pOptions.maxFractionalLength));
//            temporary disabled due to several issues
//            if (pOptions.minFractionalLength == pOptions.maxFractionalLength) { // .000
//                GwtClientUtils.setAttribute(options, "digitsOptional", false);
//            }
//            } else { // .00#
//                GwtClientUtils.setAttribute(options, "digits", pOptions.minFractionalLength + "," + pOptions.maxFractionalLength);
//            }
        }
        
        if (pOptions.groupSize > 0) {
            GwtClientUtils.setAttribute(options, "groupSeparator", LocaleInfo.getCurrentLocale().getNumberConstants().groupingSeparator());
        }
        GwtClientUtils.setAttribute(options, "radixPoint", LocaleInfo.getCurrentLocale().getNumberConstants().decimalSeparator());
        return options;
    }
    
    // a typed '.' is taken for a ',' decimal separator (and vice versa) by the mask itself, but a text put in at once -
    // pasted, filled in by the browser - goes through onBeforeMask, which drops the other separator and keeps the
    // digits after it in the integer part; so unless the other separator is the grouping one, it is taken for the
    // decimal separator there too, and of the two separators in one text the last one is the decimal one. A separator
    // after the last digit separates nothing - a full stop after the number, say - so it takes no part in that
    private static native void substituteDecimalSeparator(JavaScriptObject options, String decimalSeparator, String groupingSeparator)/*-{
        var other = decimalSeparator === "," ? "." : ",";
        if (other === groupingSeparator)
            return;

        var numericBeforeMask = $wnd.Inputmask.prototype.aliases.numeric.onBeforeMask;
        options.onBeforeMask = function (value, opts) {
            value = value.toString();
            var number = value.replace(/([0-9])[^0-9]+$/, "$1");
            var lastOther = number.lastIndexOf(other);
            if (lastOther >= 0) {
                if (number.lastIndexOf(decimalSeparator) > lastOther || number.indexOf(other) < lastOther) // 1.234,5 or 1.234.567
                    value = value.split(other).join("");
                else // 33.93 or 1,234.5
                    value = value.split(decimalSeparator).join("").replace(other, decimalSeparator);
            }
            return numericBeforeMask.call(this, value, opts);
        };
    }-*/;
    
    private static class DecimalPatternOptions {
        public boolean isIntegerPattern;
        
        public int groupSize;
        public int minIntegerLength;
        
        public int minFractionalLength;
        public int maxFractionalLength;
        
        public DecimalPatternOptions(boolean isIP, int groupSize, int minIL, int minFL, int maxFL) {
            this.isIntegerPattern = isIP;
            this.groupSize = groupSize;
            this.minIntegerLength = minIL;
            this.minFractionalLength = minFL;
            this.maxFractionalLength = maxFL;
        }
    }
    
    private static DecimalPatternOptions getDecimalPatternOptions(String pattern) {
        int pointPos = pattern.indexOf('.');
        if (pointPos == -1) {
            return getIntegerPatternOptions(pattern);
        }
        
        DecimalPatternOptions options = getIntegerPatternOptions(pattern.substring(0, pointPos));
        String fractionPart = pattern.substring(pointPos + 1);
        options.isIntegerPattern = false;
        options.maxFractionalLength = fractionPart.length();
        for (int i = 0; i < fractionPart.length(); ++i) {
            if (fractionPart.charAt(i) != '0') break;
            ++options.minFractionalLength;
        }
        
        return options;
    }
    
    private static DecimalPatternOptions getIntegerPatternOptions(String pattern) {
        int groupSize = 0;
        int commaPos = pattern.lastIndexOf(',');
        if (commaPos != -1) {
            groupSize = pattern.length() - commaPos - 1;
        }
        
        int minLength = 0;
        for (int i = pattern.length() - 1; i >= 0; --i) {
            char ch = pattern.charAt(i);
            if (ch == ',') continue;
            if (ch != '0') break;
            ++minLength;
        }
        
        return new DecimalPatternOptions(true, groupSize, minLength, 0, 0);
    }
}
