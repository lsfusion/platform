package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

// a map (MAP) as the browser shows it (UiMap.lsf): a zone is drawn as a polygon while it has one, and as a point by its
// latitude and longitude otherwise
public class UiMapIT extends UiTest {

    // a zone whose polygon goes and comes back is drawn as a point, then as a polygon again: the map kept the marker it
    // had made first and moved a polygon as a point, a point as a polygon - a TypeError, the form's changes half drawn
    @Test
    public void aZoneWhosePolygonGoesAndComesBackIsDrawnAsAPointThenAsAPolygon() throws Exception {
        page.route(Pattern.compile("^https?://(?!localhost)"), route -> route.abort()); // no map tiles from the internet
        exec("UiMap.uiMapSeed", "Zone " + System.nanoTime());
        Locator form = open("UiMap.uiMap", "UiMap.uiMapZones");
        Locator polygon = form.locator("path.leaflet-interactive"), point = form.locator(".leaflet-marker-icon");
        assertThat(polygon).hasCount(1);
        assertThat(point).hasCount(0);

        action(form, "uiMapDropPolygon").click();
        assertThat(point).hasCount(1);
        assertThat(polygon).hasCount(0);

        action(form, "uiMapGivePolygon").click();
        assertThat(polygon).hasCount(1);
        assertThat(point).hasCount(0);
    }
}
