package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

// a file of the folder web of the resources is shown by its address, file/<its path there>, with nothing said of it in the
// code (UiWebFile.lsf, its view in UiWebFile.js, the picture of 7 x 5 pixels and the stylesheet in resources/web/ui). The
// page is a logged-in user's, on whose login the web server runs only what is opened to the API
public class UiWebFileIT extends UiTest {

    @Before
    public void login() {
        page.navigate(webClient() + "/login");
        page.locator("#username").fill("admin");
        page.locator("#login-form [type=submit]").click();
        page.locator("[lsfusion-container='System.root']").waitFor();
    }

    @Test
    public void aReactComponentShowsAPicture() {
        assertShown("[lsfusion-container='uiWfBoard'] img");
    }

    @Test
    public void theHtmlOfAValueShowsAPicture() {
        assertShown("[lsfusion-container='PROPERTY(uiWfHtml())'] img");
    }

    // the address of the picture in the stylesheet is relative to the stylesheet's own
    @Test
    public void aStylesheetFindsThePictureBesideIt() {
        Locator form = open("UiWebFile.uiWebFile", "UiWebFile.uiWfForm");
        assertEquals(7, form.locator(".ui-wf-star").evaluate("async element => { const image = new Image(); " +
                "image.src = getComputedStyle(element).backgroundImage.slice('url(\"'.length, -'\")'.length); await image.decode(); return image.naturalWidth; }"));
        close(form);
    }

    @Test
    public void anAddressWithoutAFileIsNotFound() {
        for (String path : new String[]{"ui/missing.png", "ui", ""}) // ui is a folder
            assertEquals(path, 404, page.evaluate("path => fetch('file/' + path).then(response => response.status)", path));
        assertEquals(200, page.evaluate("fetch('file/ui/star.png').then(response => response.status)"));
    }

    private void assertShown(String picture) {
        Locator form = open("UiWebFile.uiWebFile", "UiWebFile.uiWfForm");
        assertEquals(7, form.locator(picture).evaluate("async image => { await image.decode(); return image.naturalWidth; }"));
        close(form);
    }
}
