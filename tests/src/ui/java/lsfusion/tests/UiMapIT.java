package lsfusion.tests;

import com.microsoft.playwright.Locator;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.Assert.assertTrue;

// a map (MAP) as the browser shows it (UiMap.lsf): a zone is drawn as a polygon while it has one, and as a point by its
// latitude and longitude otherwise, the zones of one line joined by it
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

    // a line joins a zone drawn as a polygon at its centre, where the zone's name stands too, and a zone drawn as a point
    // at its point: it took every zone's point (getLatLng), which a polygon has not - a TypeError, the line left undrawn
    @Test
    public void aLineJoinsAZoneDrawnAsAPolygonAtItsCentre() throws Exception {
        page.route(Pattern.compile("^https?://(?!localhost)"), route -> route.abort()); // no map tiles from the internet
        exec("UiMap.uiMapSeedLine", "Zone " + System.nanoTime());
        Locator form = open("UiMap.uiMap", "UiMap.uiMapZones");
        // the line, with its two ends once the map has fit the zones into its view: a polygon, the line's arrow too, is filled
        assertThat(form.locator("path.leaflet-interactive[fill='none']")).hasAttribute("d", Pattern.compile("^M\\S+ \\S+L\\S+ \\S+$"));

        // read at once, as the map draws anew when it moves: the line, the zone's polygon - described by the tooltip of
        // its name, as the line and its arrow are not -, and the point's icon, put by a transform
        @SuppressWarnings("unchecked")
        Map<String, String> drawn = (Map<String, String>) form.evaluate("form => ({" +
                "line: form.querySelector(\"path.leaflet-interactive[fill='none']\").getAttribute('d'), " +
                "polygon: form.querySelector('path.leaflet-interactive[aria-describedby]').getAttribute('d'), " +
                "icon: form.querySelector('.leaflet-marker-icon').style.transform})");
        List<double[]> line = points(PATH_POINT, drawn.get("line")), polygon = points(PATH_POINT, drawn.get("polygon"));
        // a triangle's centre is the mean of its vertices
        double[] centre = {polygon.stream().mapToDouble(vertex -> vertex[0]).average().getAsDouble(), polygon.stream().mapToDouble(vertex -> vertex[1]).average().getAsDouble()};
        double[] point = points(ICON_POINT, drawn.get("icon")).get(0);
        assertTrue("the line joins the polygon's centre and the point: " + drawn,
                near(line.get(0), centre) && near(line.get(1), point) || near(line.get(0), point) && near(line.get(1), centre));
    }

    // a path leaflet draws, "M<x> <y>L<x> <y>...", a polygon's closed by "z"; a marker's icon put at "translate3d(<x>px, <y>px, 0px)"
    private static final Pattern PATH_POINT = Pattern.compile("(-?[\\d.]+) (-?[\\d.]+)"), ICON_POINT = Pattern.compile("(-?[\\d.]+)px, (-?[\\d.]+)px");

    private static List<double[]> points(Pattern pattern, String text) {
        List<double[]> points = new ArrayList<>();
        for (Matcher point = pattern.matcher(text); point.find(); )
            points.add(new double[]{Double.parseDouble(point.group(1)), Double.parseDouble(point.group(2))});
        return points;
    }

    private static boolean near(double[] a, double[] b) { // leaflet rounds its points to pixels
        return Math.abs(a[0] - b[0]) <= 2 && Math.abs(a[1] - b[1]) <= 2;
    }
}
