package lsfusion.tests;

import com.microsoft.playwright.FileChooser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.FilePayload;
import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// what is typed into the input INPUT opens comes back to the action that asked for it
public class UiInputIT extends UiTest {

    @Test
    public void typeAnswer() throws Exception {
        Locator form = open("UiInput.uiInput", "UiInput.uiInputDialog");
        Locator ask = form.locator("[lsfusion-container='PROPERTY(uiInputAsk())']");
        ask.click();
        // the input opens in place of the button with the response to the click. Playwright waits for the glass of a
        // request before a click but not before keys, which the glass drops, so they go into the input, not to the page
        Locator input = ask.locator("input");
        String answer = "answer " + System.nanoTime(); // unique : the answer of a failed attempt stays in the database for its rerun
        input.fill(answer);
        input.press("Enter");
        check("UiInput.uiInputCheckAnswer", answer);
        close(form);
    }

    // a cell action asking for a file after transient user activation has expired (~5 s) opens the input dialog instead
    // of clicking a detached file input that the browser silently ignores (which left the form stuck in editing)
    @Test
    public void aCellFileInputAfterActivationExpiresAsksInDialog() throws Exception {
        Locator form = open("UiInput.uiInput", "UiInput.uiInputDialog");
        // wait for the response over the network while sleep(6000) runs instead of polling a locator: Playwright runs
        // every locator/expect poll via CDP Runtime.callFunctionOn with userGesture: true, which would keep refreshing
        // navigator.userActivation.isActive past Chrome's 5 s expiry
        page.waitForResponse(response -> carries(response.request().postData(), "ExecuteEventAction"),
                () -> action(form, "uiInputAskFileSlow").click()).finished();
        Locator dialog = page.locator(".modal-content").filter(new Locator.FilterOptions().setHas(page.locator(".dialog-input-file-drop")));
        Locator chooseFile = dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Choose file...").setExact(true));
        assertThat(chooseFile).isVisible();
        String content = "slow-file-" + System.nanoTime();
        FileChooser chooser = page.waitForFileChooser(chooseFile::click);
        chooser.setFiles(new FilePayload("slow.txt", "text/plain", content.getBytes(StandardCharsets.UTF_8)));
        assertThat(dialog).hasCount(0);
        check("UiInput.uiInputCheckAnswer", content);
        close(form);
    }
}
