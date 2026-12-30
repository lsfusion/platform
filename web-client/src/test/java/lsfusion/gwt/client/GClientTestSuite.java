package lsfusion.gwt.client;

import com.google.gwt.junit.tools.GWTTestSuite;
import junit.framework.Test;
import lsfusion.gwt.client.base.GwtClientUtilsTest;
import lsfusion.gwt.client.base.jsni.NativeHashMapTest;
import lsfusion.gwt.client.base.jsni.NativeLinkedSIDMapTest;
import lsfusion.gwt.client.base.view.DialogModalWindowTest;
import lsfusion.gwt.client.base.view.ReactRootTest;
import lsfusion.gwt.client.classes.data.link.GLinkTypeTest;
import lsfusion.gwt.client.form.controller.FormsControllerTest;
import lsfusion.gwt.client.form.controller.GFormControllerTest;
import lsfusion.gwt.client.form.design.view.GReactFormDataTest;
import lsfusion.gwt.client.form.object.GGroupObjectValueTest;
import lsfusion.gwt.client.form.object.table.tree.view.GTreeTableTreeTest;
import lsfusion.gwt.client.form.order.user.GGridSortableHeaderManagerTest;
import lsfusion.gwt.client.form.property.GPropertyDrawTest;
import lsfusion.gwt.client.form.property.JSValueConverterTest;
import lsfusion.gwt.client.form.property.cell.controller.InputDialogTest;
import lsfusion.gwt.client.form.view.ReactFormsViewTest;
import lsfusion.gwt.client.navigator.controller.dispatch.GNavigatorActionDispatcherTest;
import lsfusion.gwt.client.navigator.controller.dispatch.NavigatorDispatchAsyncTest;
import lsfusion.gwt.client.navigator.view.NavigatorButtonsTest;
import lsfusion.gwt.client.navigator.window.view.ReactWindowLayoutTest;

// the client's GWT tests, run as one suite: GWT compiles a module once per JVM, with the test classes it knows of at
// that moment, so test classes of one module run one by one would leave all but the first out of it. Surefire runs
// this suite instead of its classes, so a new GWT test class of the client goes here AND into the excludes of
// web-client/pom.xml's surefire; never into a .gwt.xml of its own, which the GWT tooling would take for the client's
public class GClientTestSuite {
    public static Test suite() {
        GWTTestSuite suite = new GWTTestSuite("the client's GWT tests");
        suite.addTestSuite(GReactFormDataTest.class);
        suite.addTestSuite(GTreeTableTreeTest.class);
        suite.addTestSuite(GGridSortableHeaderManagerTest.class);
        suite.addTestSuite(GFormChangesTest.class);
        suite.addTestSuite(ReactRootTest.class);
        suite.addTestSuite(GNavigatorActionDispatcherTest.class);
        suite.addTestSuite(GFormControllerTest.class);
        suite.addTestSuite(NativeHashMapTest.class);
        suite.addTestSuite(NativeLinkedSIDMapTest.class);
        suite.addTestSuite(ReactWindowLayoutTest.class);
        suite.addTestSuite(ReactFormsViewTest.class);
        suite.addTestSuite(NavigatorButtonsTest.class);
        suite.addTestSuite(FormsControllerTest.class);
        suite.addTestSuite(NavigatorDispatchAsyncTest.class);
        suite.addTestSuite(GPropertyDrawTest.class);
        suite.addTestSuite(DialogModalWindowTest.class);
        suite.addTestSuite(InputDialogTest.class);
        suite.addTestSuite(GLinkTypeTest.class);
        suite.addTestSuite(GGroupObjectValueTest.class);
        suite.addTestSuite(JSValueConverterTest.class);
        suite.addTestSuite(GwtClientUtilsTest.class);
        return suite;
    }
}
