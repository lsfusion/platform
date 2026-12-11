package lsfusion.tests;

import com.microsoft.playwright.Route;
import org.junit.Test;

import java.util.regex.Pattern;

import static org.junit.Assert.assertFalse;

// the box the client shows a message or an error in (UiErrorBox.lsf)
public class UiErrorBoxIT extends UiTest {

    // #2053: with jQuery UI not loaded a box failed as it was made - a message's, and then the box of that failure, which
    // went back to the handler that shows it, endlessly. The box now shows, only neither draggable nor resizable, and
    // nothing is reported
    @Test
    public void aBoxShowsWithoutJQueryUI() {
        page.route(Pattern.compile("/jquery-ui\\.min\\.js"), Route::abort);
        page.reload();
        page.locator("[lsfusion-container='System.root']").waitFor();
        assertFalse((Boolean) page.evaluate("() => !!$.fn.draggable")); // the route took jQuery UI away: the test is not of a page that has it

        open("UiErrorBox.uiErrorBox", page.locator("[lsfusion-container='System.toolbar'] [lsfusion-container='UiErrorBox.uiErrorBoxTell']"));
        closeDialog("uiErrorBox: told");
    }
}
