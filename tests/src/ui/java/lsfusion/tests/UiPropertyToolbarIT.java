package lsfusion.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.BoundingBox;
import org.junit.Test;

import java.util.Arrays;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// the toolbar of a property's value in a panel (UiPropertyToolbar.lsf): the buttons a hovered value shows at its edge
// take the mouse, the rest of the toolbar is the value under it
public class UiPropertyToolbarIT extends UiTest {

    // a click at the edge of an empty date, where its toolbar lies but not on the reset button - in the space the
    // button is still sliding into as the mouse comes onto the date, or on the separator once it is out - opens the
    // picker, as a click on the rest of the date does, rather than writing today's date, which the picker fills in
    // (#2032); the reset button still empties the date
    @Test
    public void theToolbarOutsideItsButtons() {
        Locator form = open("UiPropertyToolbar.uiPtb", "UiPropertyToolbar.uiPtbDates");
        Locator date = form.locator("[lsfusion-container='PROPERTY(uiPtbDate())']");
        Locator input = date.locator("input");
        Locator picker = page.locator(".daterangepicker");
        BoundingBox value = input.boundingBox();

        // where the separator is once the button is out, the mouse on the date away from the toolbar
        page.mouse().move(value.x + value.width - 5, value.y + value.height / 2);
        buttonsOut(date, true);
        BoundingBox separator = date.locator(".property-toolbar .vertical-stretch-separator").boundingBox();
        BoundingBox reset = date.locator(".property-toolbar-item").boundingBox();
        page.mouse().move(640, 400);
        buttonsOut(date, false);

        page.mouse().click(separator.x + separator.width / 2, separator.y + separator.height / 2);
        assertThat(picker).isVisible();
        press("Escape");
        assertThat(picker).hasCount(0);
        assertThat(input).hasValue("");

        input.click();
        page.locator(".daterangepicker .ranges li >> visible=true").first().click(); // today
        assertThat(input).not().hasValue("");
        page.mouse().move(value.x + value.width - 5, value.y + value.height / 2);
        buttonsOut(date, true);
        page.mouse().click(reset.x + reset.width / 2, reset.y + reset.height / 2);
        assertThat(input).hasValue("");
        close(form);
    }

    // the hover buttons slide out of the edge of a hovered value, and back; found anew each time, as the value's answer
    // from the server draws its toolbar anew
    private void buttonsOut(Locator value, boolean out) {
        page.waitForFunction("([value, out]) => { const group = value.querySelector('.property-toolbar-item-hover');"
                + " const width = group ? group.getBoundingClientRect().width : -1;"
                + " return out ? width > 0 && group.getAnimations().length === 0 : width === 0; }",
                Arrays.asList(value.elementHandle(), out));
    }
}
