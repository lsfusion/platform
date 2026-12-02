package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// a form that handles its local events once its changes are shown (LOCALASYNC) as the browser shows it
// (UiLocalAsync.lsf). Its first reading, made as the form is opened, put off the local events and asked the client for
// the changes again, but the open dropped that ask: what its ON INIT changed was handled only with the form's next
// request
public class UiLocalAsyncIT extends UiTest {

    private static final String FOLDER = "UiLocalAsync.uiLocalAsyncFolder";

    // the request the form sends as it gets the focus is held: its answer asks for the changes again as well, which
    // handled the local events all the same
    @Test
    public void aLocalEventOfWhatOnInitChangesIsHandledOnceTheFormIsShown() {
        hold("GainedFocus");
        try {
            Locator form = open(FOLDER, "UiLocalAsync.uiLocalAsyncForm");
            assertThat(form.locator("[lsfusion-container='PROPERTY(uiLocalAsyncShown())'] .panel-renderer-value")).hasText("Target: Handled on init");
        } finally {
            release();
        }
    }
}
