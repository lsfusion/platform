package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertEquals;

// markup that comes from data is drawn in the rich text editor's formats only - a rich text, a chat message and the
// input of the next one -, and a plain field as text - a chat message's author, time and status. The value is bold
// text, an image of data with an event attribute, and an image of the web client's own host: the bold text and the
// image of data are drawn, the image with no event attribute, the image of the web client's host is not
public class UiMarkupIT extends UiTest {

    private static final String IMAGE = "<img src=\"data:image/png,x\" onerror=\"window.uiMarkupRan=1\">";
    private static final String VALUE = "<b>bold</b>" + IMAGE + "<img src=\"/uiMarkupImage.png\">";

    @Test
    public void markupFromDataIsDrawnSanitized() throws Exception {
        exec("UiMarkup.uiMarkupSet", VALUE);
        List<String> images = new ArrayList<>();
        page.onRequest(request -> {
            if (request.url().contains("uiMarkupImage"))
                images.add(request.url());
        });

        Locator form = open("UiMarkup.uiMarkup", "UiMarkup.uiMarkupForm");
        Locator message = form.locator("[lsfusion-container='PROPERTY(uiMarkupMessage())']");
        Locator input = form.locator("[lsfusion-container='PROPERTY(uiMarkupInputMessage())']");

        // markup: in each place the bold text and the image of data, with no event attribute
        Locator[] places = {form.locator("[lsfusion-container='PROPERTY(uiMarkupRich())'] .ql-editor"), message.locator(".chat-text"),
                message.locator(".chat-reply-text"), input.locator(".chat-reply-text"), input.locator(".ql-editor")};
        for (Locator place : places) {
            assertThat(place.locator("b")).hasText("bold");
            assertThat(place.locator("img[src='data:image/png,x']")).hasCount(1);
            assertThat(place.locator("img[onerror]")).hasCount(0);
        }

        // an image of data is done loading a moment after it is drawn
        page.waitForFunction("() => [...document.querySelectorAll(\"img[src='data:image/png,x']\")].every(image => image.complete)");
        page.waitForTimeout(200);
        assertEquals("the markup's event attribute took effect", null, page.evaluate("() => window.uiMarkupRan ?? null"));
        assertEquals("the images of the web client's host asked for", List.of(), images);

        // text
        for (String field : new String[] {".chat-author", ".chat-reply-author", ".chat-time", ".chat-status"})
            assertEquals(field, VALUE, message.locator(field).textContent());
        assertEquals(VALUE, input.locator(".chat-reply-author").textContent());
    }
}
