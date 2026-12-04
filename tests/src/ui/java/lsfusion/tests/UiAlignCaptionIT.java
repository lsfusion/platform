package lsfusion.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.BoundingBox;
import org.junit.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertTrue;

// a property with no caption and no image but with a comment, whose caption the design aligns (UiAlignCaption.lsf), as the
// browser shows it: its value and its comment, with no caption - as a property with no comment either is. The web client
// gave such a property an aligned caption with nothing in it, and the form failed to open
public class UiAlignCaptionIT extends UiTest {

    // the property is a tab with an empty title, as a child with no caption is, and shows its value and its comment once
    // the tab is selected
    @Test
    public void aPropertyWithOnlyACommentIsATabWithAnEmptyTitle() {
        Locator form = open("UiAlignCaption.uiAlignCaptionFolder", "UiAlignCaption.uiAlignCaptionTab");
        Locator tabs = form.locator("[lsfusion-container='uiAlignCaptionTabPages'] .nav-link");
        assertThat(tabs).hasText(new String[] {"First", ""});
        Locator hint = hint(form);
        assertThat(hint).isHidden();

        tabs.nth(1).click();
        showsValueAndComment(hint);
        close(form);
    }

    // in a container that aligns its children's captions the property takes the caption's column too
    @Test
    public void aPropertyWithOnlyACommentTakesTheCaptionColumnToo() {
        Locator form = open("UiAlignCaption.uiAlignCaptionFolder", "UiAlignCaption.uiAlignCaptionLines");
        takesTheCaptionColumnToo(form);
        close(form);
    }

    // the same with the caption after the value, and inline
    @Test
    public void aPropertyWithOnlyACommentInlineWithItsCaptionLastTakesTheCaptionColumnToo() {
        Locator form = open("UiAlignCaption.uiAlignCaptionFolder", "UiAlignCaption.uiAlignCaptionLast");
        takesTheCaptionColumnToo(form);
        close(form);
    }

    // the property starts in the caption's column, before the caption of the property with one ends, and reaches into the
    // value's column, past where that property's value starts
    private static void takesTheCaptionColumnToo(Locator form) {
        Locator hint = hint(form);
        showsValueAndComment(hint);

        Locator noteCaption = form.locator(".panel-property-label").filter(new Locator.FilterOptions().setHasText("Note"));
        // an aligned caption leaves the property its value alone, so the note's view is its value
        Locator noteValue = form.locator(".panel-renderer-value[lsfusion-container='PROPERTY(uiAlignCaptionNote())']");
        assertThat(noteCaption).isVisible();
        assertThat(noteValue).isVisible();
        BoundingBox hintBox = hint.boundingBox(), captionBox = noteCaption.boundingBox(), valueBox = noteValue.boundingBox();
        assertTrue("the hint from " + hintBox.x + " to " + (hintBox.x + hintBox.width) + ", the note's caption ends at "
                        + (captionBox.x + captionBox.width) + ", its value starts at " + valueBox.x,
                hintBox.x < captionBox.x + captionBox.width && hintBox.x + hintBox.width > valueBox.x);
    }

    private static Locator hint(Locator form) {
        return form.locator("[lsfusion-container='PROPERTY(uiAlignCaptionHint())']");
    }

    private static void showsValueAndComment(Locator hint) {
        assertThat(hint.locator(".panel-renderer-value")).isVisible();
        Locator comment = hint.locator(".panel-comment");
        assertThat(comment).isVisible();
        assertThat(comment).hasText("Hint");
    }
}
