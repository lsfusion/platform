package lsfusion.base.col;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class SetFactTest {

    // an application compiled against 6.x calls exactly this signature, and the one with Collection does not serve it
    @Test
    public void testOrderSetFromListBySignature() throws ReflectiveOperationException {
        assertEquals(SetFact.toOrderExclSet("b", "a"),
                SetFact.class.getMethod("fromJavaOrderSet", List.class).invoke(null, Arrays.asList("b", "a")));
    }
}
