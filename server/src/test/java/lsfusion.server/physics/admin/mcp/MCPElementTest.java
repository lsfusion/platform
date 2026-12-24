package lsfusion.server.physics.admin.mcp;

import lsfusion.server.language.LsfLogicsParser;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.Assert.assertTrue;

public class MCPElementTest {

    // a rule by a name the grammar does not have cuts nothing, and nothing else tells of it
    @Test
    public void theShortCodeIsCutByTheRulesOfTheGrammar() {
        Method[] rules = LsfLogicsParser.class.getDeclaredMethods();
        for (MCPElement.Type type : MCPElement.Type.values())
            for (String rule : type.shortCodeRules.keyIt())
                assertTrue(type + " : " + rule, Arrays.stream(rules).anyMatch(method -> method.getName().equals(rule)));
    }
}
