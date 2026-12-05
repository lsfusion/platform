package lsfusion.tests;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.BoundingBox;
import org.junit.Test;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertTrue;

// a property laid out inline (inline = TRUE) in a container that gives each child a cell of its own (UiInline.lsf), as the
// browser shows it: one component, its caption and its value together, as a property that is not inline is. The web
// client put the caption and the value into the container as children of their own: among aligned captions, and in a
// grid where the property spans two cells, the form failed to open; in a container of two lines the next child of the
// property's line came between its value and its caption. A container of a single line still lays the property out inline
public class UiInlineIT extends UiTest {

    // among aligned captions the property takes the caption's column too, as a property whose caption is not aligned does
    @Test
    public void anInlinePropertyAmongAlignedCaptionsIsOneComponent() {
        Locator form = open("UiInline.uiInlineFolder", "UiInline.uiInlineAligned");
        BoundingBox active = isOneComponent(form);
        // an aligned caption leaves the property its value alone, so the name's view is its value
        BoundingBox nameValue = form.locator(".panel-renderer-value[lsfusion-container='PROPERTY(uiInlineName())']").boundingBox();
        assertTrue("the check box's component starts at " + active.x + ", the name's value at " + nameValue.x,
                active.x < nameValue.x);
        close(form);
    }

    // in a grid the property spans its two cells: the next two children go into the next row, side by side
    @Test
    public void anInlinePropertySpanningTwoGridCellsIsOneComponent() {
        Locator form = open("UiInline.uiInlineFolder", "UiInline.uiInlineGrid");
        BoundingBox active = isOneComponent(form);
        BoundingBox name = property(form, "uiInlineName").boundingBox(), note = property(form, "uiInlineNote").boundingBox();
        assertTrue("the check box's component ends at " + (active.y + active.height) + ", the name starts at " + name.y
                        + " (x " + name.x + "), the note at " + note.y + " (x " + note.x + ")",
                name.y >= active.y + active.height && note.y >= active.y + active.height && name.x < note.x);
        close(form);
    }

    // in a container of two lines the next child of the property's line goes after the property, below both its value and
    // its caption
    @Test
    public void anInlinePropertyInTwoLinesIsOneComponent() {
        Locator form = open("UiInline.uiInlineFolder", "UiInline.uiInlineLines");
        Locator note = property(form, "uiInlineNote");
        assertThat(note).isVisible();
        BoundingBox noteBox = note.boundingBox(), caption = activeCaption(form).boundingBox(), value = activeValue(form).boundingBox();
        assertTrue("the note starts at " + noteBox.y + ", the check box ends at " + (value.y + value.height)
                        + ", its caption at " + (caption.y + caption.height),
                noteBox.y >= value.y + value.height && noteBox.y >= caption.y + caption.height);
        isOneComponent(form);
        close(form);
    }

    // in a container of a single line the property stays inline: its caption is a child of the container's own, below the
    // check box, and the next child goes below the caption
    @Test
    public void anInlinePropertyInASingleLineStaysInline() {
        Locator form = open("UiInline.uiInlineFolder", "UiInline.uiInlineLine");
        Locator caption = form.locator("[lsfusion-container='uiInlineLineBox'] > [lsfusion-container='PROPERTY(uiInlineActive()).caption']");
        assertThat(caption).hasText("Active");
        BoundingBox captionBox = caption.boundingBox(), value = activeValue(form).boundingBox(), note = property(form, "uiInlineNote").boundingBox();
        assertTrue("the check box ends at " + (value.y + value.height) + ", its caption from " + captionBox.y + " to "
                        + (captionBox.y + captionBox.height) + ", the note starts at " + note.y,
                captionBox.y >= value.y + value.height && note.y >= captionBox.y + captionBox.height);
        close(form);
    }

    // its class - given in the design, or computed and changed after the form opens - goes to its value, the part in the
    // property's own place, as the class of a property whose caption is aligned does; its caption has a class of its own.
    // The web client gave it to no part
    @Test
    public void anInlinePropertysClassGoesToItsValue() {
        Locator form = open("UiInline.uiInlineFolder", "UiInline.uiInlineClass");
        assertThat(property(form, "uiInlineActive")).hasClass(classed("ui-inline-static"));
        assertThat(form.locator("[lsfusion-container='PROPERTY(uiInlineActive()).caption']")).not().hasClass(classed("ui-inline-static"));
        Locator name = property(form, "uiInlineName");
        assertThat(name).hasClass(classed("ui-inline-plain"));

        action(form, "uiInlineMark").click();
        assertThat(name).hasClass(classed("ui-inline-marked"));
        assertThat(name).not().hasClass(classed("ui-inline-plain"));
        close(form);
    }

    private static Pattern classed(String className) {
        return Pattern.compile("(^|\\s)" + className + "(\\s|$)");
    }

    // the check box and its caption in the property's component
    private static BoundingBox isOneComponent(Locator form) {
        Locator active = property(form, "uiInlineActive");
        assertThat(activeCaption(active)).isVisible();
        assertThat(activeValue(active)).isVisible();
        return active.boundingBox();
    }

    private static Locator property(Locator form, String property) {
        return form.locator("[lsfusion-container='PROPERTY(" + property + "())']");
    }

    private static Locator activeCaption(Locator scope) {
        return scope.locator(".panel-property-label").filter(new Locator.FilterOptions().setHasText("Active"));
    }

    private static Locator activeValue(Locator scope) {
        return scope.locator("input[type='checkbox']");
    }
}
