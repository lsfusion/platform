package lsfusion.tests;

import com.microsoft.playwright.FileChooser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.FilePayload;
import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// An INPUT asked by a navigator action or the navigator controller's exec() opens a modal dialog hosting the editor
// of the input's type: OK / Enter runs DO with the value, Cancel / Escape runs ELSE, invalid input keeps it open.
public class UiNavigatorInputIT extends UiTest {

    private static final String FOLDER = "UiNavigatorInput.uiNavigatorInput";

    @Test
    public void aNavigatorActionAsksStringInDialog() throws Exception {
        String attempt = "str-ok " + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", attempt);
        open(FOLDER, "UiNavigatorInput.uiNavigatorInputAsk");
        Locator dialog = inputDialog();
        dialog.locator("input").fill("hello navigator");
        dialogButton(dialog, "OK").click();
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", attempt, "hello navigator");
    }

    @Test
    public void aNavigatorActionCancelAndEscapeRunElse() throws Exception {
        String cancelAttempt = "str-cancel " + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", cancelAttempt);
        open(FOLDER, "UiNavigatorInput.uiNavigatorInputAsk");
        Locator dialog = inputDialog();
        dialogButton(dialog, "Cancel").click();
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", cancelAttempt, "cancelled");

        String escapeAttempt = "str-escape " + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", escapeAttempt);
        open(FOLDER, "UiNavigatorInput.uiNavigatorInputAsk");
        dialog = inputDialog();
        assertThat(dialog.locator("input")).isVisible();
        press("Escape");
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", escapeAttempt, "cancelled");
    }

    @Test
    public void aNavigatorControllerExecAsksStringInDialog() throws Exception {
        String attempt = "controller " + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", attempt);
        open(FOLDER, "UiNavigatorInput.uiNavigatorInputThroughController");
        Locator dialog = inputDialog();
        dialog.locator("input").fill("via controller");
        dialogButton(dialog, "OK").click();
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", attempt, "via controller");
    }

    // a client function the navigator's action waits for waits itself for the request it makes: the request's answer was
    // held till the action went on, and neither ended
    @Test
    public void aFunctionTheNavigatorWaitsForWaitsForItsRequest() throws Exception {
        String attempt = "awaited " + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", attempt);
        open(FOLDER, "UiNavigatorInput.uiNavigatorInputAwaitController");
        Locator dialog = inputDialog();
        dialog.locator("input").fill("via controller");
        dialogButton(dialog, "OK").click();
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", attempt, "awaited: via controller");
    }

    @Test
    public void aNavigatorIntegerInputKeepsDialogOpenOnInvalidValue() throws Exception {
        String attempt = "int " + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", attempt);
        open(FOLDER, "UiNavigatorInput.uiNavigatorInputAskInt");
        Locator dialog = inputDialog();
        Locator input = dialog.locator("input");
        input.fill("not-a-number");
        dialogButton(dialog, "OK").click();
        assertThat(dialog).hasCount(1);

        input.fill("12345");
        dialogButton(dialog, "OK").click();
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", attempt, "12345");
    }

    @Test
    public void aNavigatorDateInputCommitsFromDatePicker() throws Exception {
        String attempt = "date " + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", attempt);
        open(FOLDER, "UiNavigatorInput.uiNavigatorInputAskDate");
        Locator dialog = inputDialog();
        assertThat(dialog).hasCount(1);
        page.locator(".daterangepicker .ranges li >> visible=true").first().click(); // Today
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheckToday", attempt);
    }

    @Test
    public void aNavigatorBooleanInputTogglesAndCommits() throws Exception {
        String attempt = "bool " + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", attempt);
        open(FOLDER, "UiNavigatorInput.uiNavigatorInputAskBoolean");
        Locator dialog = inputDialog();
        Locator checkbox = dialog.locator("input[type=checkbox]");
        assertThat(checkbox).not().isChecked();
        checkbox.click();
        assertThat(checkbox).isChecked();
        dialogButton(dialog, "OK").click();
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", attempt, "true");
    }

    @Test
    public void aNavigatorFileInputUploadsViaChooserAndDrop() throws Exception {
        // with fresh user activation from the navigator click, the file chooser opens at once without clicking the dialog's button
        String chooseAttempt = "file-choose " + System.nanoTime();
        String chosenText = "chosen-" + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", chooseAttempt);
        FileChooser chooser = page.waitForFileChooser(() -> open(FOLDER, "UiNavigatorInput.uiNavigatorInputAskFile"));
        Locator dialog = inputDialog();
        assertThat(dialog).hasCount(1);
        chooser.setFiles(new FilePayload("note.txt", "text/plain", chosenText.getBytes(StandardCharsets.UTF_8)));
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", chooseAttempt, chosenText);

        // when transient activation has expired before the answer arrives, the dialog stays open for a drop (or button click)
        String dropAttempt = "file-drop " + System.nanoTime();
        String droppedText = "dropped-" + System.nanoTime();
        exec("UiNavigatorInput.uiNavigatorInputSeed", dropAttempt);
        hold("ExecuteNavigatorAction");
        open(FOLDER, "UiNavigatorInput.uiNavigatorInputAskFile");
        page.waitForFunction("() => !navigator.userActivation.isActive");
        // wait for the resumed response to finish before any locator/evaluate call: Playwright runs evaluations via
        // CDP Runtime.callFunctionOn with userGesture: true, which would re-activate navigator.userActivation while the RPC is in flight
        page.waitForResponse(response -> carries(response.request().postData(), "ExecuteNavigatorAction"), this::release).finished();
        page.locator(".dialog-input-file-drop").evaluate("(el, text) => {"
                + " const dt = new DataTransfer();"
                + " dt.items.add(new File([text], 'dropped.txt', { type: 'text/plain' }));"
                + " el.dispatchEvent(new DragEvent('drop', { dataTransfer: dt, bubbles: true, cancelable: true }));"
                + "}", droppedText);
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", dropAttempt, droppedText);
    }

    @Test
    public void aNavigatorListAndObjectInputSuggestAndCommitPickedValue() throws Exception {
        String tag = "opt" + System.nanoTime();
        String apple = tag + " apple";
        String apricot = tag + " apricot";
        String banana = tag + " banana";
        exec("UiNavigatorInput.uiNavigatorInputSeedOption", apple);
        exec("UiNavigatorInput.uiNavigatorInputSeedOption", apricot);
        exec("UiNavigatorInput.uiNavigatorInputSeedOption", banana);

        pickSuggestion("UiNavigatorInput.uiNavigatorInputAskList", "list-" + tag, tag + " apr", apricot);
        pickSuggestion("UiNavigatorInput.uiNavigatorInputAskObject", "obj-" + tag, tag + " ban", banana);
    }

    // the navigator's action asks for a value, the one suggested for the text is picked and answers it
    private void pickSuggestion(String action, String attempt, String text, String value) throws Exception {
        exec("UiNavigatorInput.uiNavigatorInputSeed", attempt);
        open(FOLDER, action);
        Locator dialog = inputDialog();
        dialog.locator("input").pressSequentially(text);
        Locator suggestion = page.locator(".lsf-dropdown:visible .dropdown-item");
        assertThat(suggestion).hasCount(1);
        assertThat(suggestion).hasText(value);
        suggestion.click();
        assertThat(dialog).hasCount(0);
        check("UiNavigatorInput.uiNavigatorInputCheck", attempt, value);
    }

    private Locator inputDialog() {
        return page.locator(".modal-content");
    }

    private static Locator dialogButton(Locator dialog, String name) {
        return dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }
}
