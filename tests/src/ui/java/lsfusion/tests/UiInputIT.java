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

    // the button an input was open in place of is drawn again after it: with its caption as the input is canceled, with
    // the one the answer has changed as it is given
    @Test
    public void theButtonIsBackAfterItsInput() throws Exception {
        Locator form = open("UiInput.uiInput", "UiInput.uiInputCaption");
        Locator ask = form.locator("[lsfusion-container='PROPERTY(uiInputAskSuffix())']"), input = ask.locator("input");
        assertThat(ask).hasText("Ask none");
        ask.click();
        input.press("Escape");
        assertThat(input).hasCount(0);
        assertThat(ask).hasText("Ask none");
        ask.click();
        input.fill("one");
        input.press("Enter");
        assertThat(ask).hasText("Ask one");
        close(form);
    }

    // the caption of a button changed by an earlier request while a form is open in place of it: the button has it once
    // the form is closed
    @Test
    public void theCaptionChangesWhileAFormIsInPlaceOfTheButton() throws Exception {
        Locator form = open("UiInput.uiInput", "UiInput.uiInputCaption");
        Locator show = form.locator("[lsfusion-container='PROPERTY(uiInputShowEmbedded())']");
        assertThat(show).hasText("Show none");
        hold("ExecuteEventAction"); // the form is in place of the button at once, the answers come after it
        action(form, "uiInputSetSuffix").click();
        show.click();
        assertThat(show).not().hasText("Show none");
        releaseFirst(); // alone: with a request after it on the server, the changes of the form come with that one's answer
        release();
        assertThat(show.locator("[lsfusion-container='PROPERTY(embeddedSuffix)']").first()).isVisible();
        page.keyboard().press("Escape");
        assertThat(show).hasText("Show two");
        close(form);
    }

    // ... and so does the object picked in a dialog whose form, customized by a code, was made again while it was open:
    // it was asked of the new form by an object of the old one, a copy with objects of its own, and the pick failed
    @Test
    public void pickInADialogMadeAgain() throws Exception {
        String item = "item " + System.nanoTime();
        exec("UiInput.uiInputAdd", item);
        exec("UiInput.uiInputCustomize", "uiInputFirst");
        try {
            Locator form = open("UiInput.uiInput", "UiInput.uiInputDialog");
            action(form, "uiInputPick").click();
            Locator dialog = form("UiInput.uiInputPickList");
            assertThat(dialog.locator("[lsfusion-container='PROPERTY(uiInputFirst())']")).containsText("first code");
            action(dialog, "uiInputAgain").click();
            assertThat(dialog.locator("[lsfusion-container='PROPERTY(uiInputChanged())']")).containsText("changed code");
            cell(dialog, "uiInputName(i)", item).dblclick();
            check("UiInput.uiInputCheckAnswer", item);
            close(form);
        } finally {
            exec("UiInput.uiInputDropCode");
        }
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

    // a button asking for a logical has no checkbox to flip, nor a rich text's editor to edit in: the user is asked in the
    // input dialog, whether the client knows of the input ahead or learns of it as the action runs. It took a TRUE unasked
    @Test
    public void aButtonAskingALogicalOrARichTextAsksInDialog() throws Exception {
        Locator form = open("UiInput.uiInput", "UiInput.uiInputDialog");
        Locator dialog = page.locator(".modal-content");
        Locator ok = dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("OK").setExact(true));
        for (String action : new String[] {"uiInputAskBoolean", "uiInputAskBooleanLater"}) {
            Locator ask = form.locator("[lsfusion-container='PROPERTY(" + action + "())']");
            ask.click();
            assertThat(dialog.locator("input[type=checkbox]")).not().isChecked();
            ok.click();
            assertThat(dialog).hasCount(0);
            check("UiInput.uiInputCheckAnswer", "no");
            ask.click();
            dialog.locator("input[type=checkbox]").click();
            ok.click();
            assertThat(dialog).hasCount(0);
            check("UiInput.uiInputCheckAnswer", "yes");
        }
        form.locator("[lsfusion-container='PROPERTY(uiInputAskRich())']").click();
        String text = "rich " + System.nanoTime();
        dialog.locator(".ql-editor").pressSequentially(text);
        ok.click();
        assertThat(dialog).hasCount(0);
        check("UiInput.uiInputCheckAnswer", "<p>" + text + "</p>");
        close(form);
    }

    // a text can not be typed in a checkbox, where editing started all the same, with nothing to type in
    @Test
    public void aCheckboxAskingATextAsksInDialog() throws Exception {
        Locator form = open("UiInput.uiInput", "UiInput.uiInputDialog");
        cell(form, "uiInputChecked").locator("input").click();
        Locator dialog = page.locator(".modal-content");
        String text = "reason " + System.nanoTime();
        dialog.locator("input").fill(text);
        dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("OK").setExact(true)).click();
        assertThat(dialog).hasCount(0);
        check("UiInput.uiInputCheckAnswer", text);
        close(form);
    }

    // ... nor a color or a text of several lines in the one line a button or a number has: their own inputs are in the dialog
    @Test
    public void aColorAndATextOfSeveralLinesAreAskedInDialog() throws Exception {
        Locator form = open("UiInput.uiInput", "UiInput.uiInputDialog");
        Locator dialog = page.locator(".modal-content");
        Locator ok = dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("OK").setExact(true));
        for (String name : new String[] {"uiInputColor", "uiInputNumber"}) {
            action(form, "uiInputForget").click();
            check("UiInput.uiInputCheckAnswer", "none");
            cell(form, name).click();
            dialog.locator("input[type=color]").fill("#ff0000");
            ok.click();
            assertThat(dialog).hasCount(0);
            check("UiInput.uiInputCheckAnswer", "red");
        }
        cell(form, "uiInputText").click();
        String text = "first " + System.nanoTime();
        dialog.locator("textarea").fill(text + "\nsecond");
        ok.click();
        assertThat(dialog).hasCount(0);
        check("UiInput.uiInputCheckAnswer", text + "|second");
        close(form);
    }

    // an integer is typed in the button, which failed on it, having no input type of its own
    @Test
    public void aButtonAskingAnIntegerTakesIt() throws Exception {
        Locator form = open("UiInput.uiInput", "UiInput.uiInputDialog");
        cell(form, "uiInputInteger").click();
        Locator input = cell(form, "uiInputInteger").locator("input");
        String number = String.valueOf(System.nanoTime() % 1_000_000_000);
        input.fill(number);
        input.press("Enter");
        assertThat(input).hasCount(0);
        check("UiInput.uiInputCheckAnswer", number);
        close(form);
    }

    private static Locator cell(Locator form, String name) {
        return form.locator("[lsfusion-container='PROPERTY(" + name + "())']");
    }
}
