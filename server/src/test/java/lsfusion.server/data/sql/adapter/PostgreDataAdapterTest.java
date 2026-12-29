package lsfusion.server.data.sql.adapter;

import lsfusion.base.SystemUtils;
import org.apache.commons.io.FileUtils;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeFalse;

public class PostgreDataAdapterTest {

    private static final String PASSWORD = "the test's password";

    @Rule
    public TemporaryFolder bin = new TemporaryFolder();

    // #2096: dropdb was the only utility that connects without the password : the temporary database of a partial restore stayed on a server
    // that asks for one. A script stands in for the utility and fails, as dropdb does, when it doesn't get the password
    @Test
    public void testDropDBGivesPassword() throws Exception {
        assumeFalse("Windows runs no script by the name of the utility", SystemUtils.IS_OS_WINDOWS);

        File dropdb = bin.newFile("dropdb");
        FileUtils.writeStringToFile(dropdb, "#!/bin/sh\n[ \"$PGPASSWORD\" = \"" + PASSWORD + "\" ]\n", StandardCharsets.UTF_8);
        assertTrue(dropdb.setExecutable(true));

        new PostgreDataAdapter("test", "localhost", "postgres", PASSWORD, null, bin.getRoot().getPath(), null).dropDB("db-temp"); // throws if the utility fails
    }
}
