package lsfusion.gwt.client.classes;

import java.io.Serializable;

public class GInputType implements Serializable {

    private String name;

    public GInputType() {
    }

    public GInputType(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public boolean isStretch() {
        return !isLogical() && !name.equals("range");
    }
// !name.equals("color")
    public boolean isStretchText() {
        return isStretch();
    }

    public boolean isMultilineText() {
        return name.equals("textarea");
    }

    public boolean isLogical() {
        return name.equals("checkbox");
    }

    // whether a value is typed in it, as most types' are, and not picked, as in a checkbox or a color's palette
    public boolean isTyped() {
        return !isLogical() && !name.equals("color");
    }

    // whether what is edited in an input of this type can be in one of the other: a line of text wherever a value is typed,
    // a checkbox's, a palette's and a text area's only in one of their own
    public boolean canEditIn(GInputType inputType) {
        return name.equals(inputType.name) || isTyped() && inputType.isTyped() && !isMultilineText();
    }

    public boolean isYear() {
        return name.equals("year");
    }

    public boolean hasNativePopup() {
        switch (name) {
            case "date":
            case "datetime-local":
            case "time":
            case "week":
            case "month":
                return true;
        }

        return false;
    }

    public boolean isSelectAll() { // important not to be logical, because in that case we will cancel the CHANGE event
        return isStretchText() && !hasNativePopup();
    }

    public boolean isRemoveAllPMB() {
        return isStretchText();
    }

    public boolean isNumber() {
        return name.equals("number");
    }
}
