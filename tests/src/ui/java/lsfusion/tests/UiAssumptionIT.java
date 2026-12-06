package lsfusion.tests;

import org.junit.AssumptionViolatedException;
import org.junit.Test;
import org.junit.runner.Description;
import org.junit.runners.model.Statement;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

// a browser test whose assumption does not hold is skipped, as JUnit has it: the rule every browser test runs in
// reported it as a failure, so a class that needs what a development war has not (UiLocaleIT) failed against one
public class UiAssumptionIT extends UiTest {

    @Test
    public void failedAssumptionSkipsTheTest() {
        AssumptionViolatedException assumption = new AssumptionViolatedException("an assumption that does not hold");
        UiTest assuming = new UiTest() { }; // a test of its own for the rule to run: its page, the errors it collects
        Statement test = assuming.browserContext.apply(new Statement() {
            @Override
            public void evaluate() {
                throw assumption;
            }
        }, Description.createTestDescription(UiAssumptionIT.class, "assumes"));

        assertSame(assumption, assertThrows(AssumptionViolatedException.class, test::evaluate)); // what JUnit skips a test by
    }
}
