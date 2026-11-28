package lsfusion.server.physics.admin.interpreter.action;

import com.google.common.base.Throwables;
import lsfusion.server.base.ResourceUtils;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.logics.BusinessLogicsBootstrap;
import lsfusion.server.logics.LogicsInstance;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.admin.log.ServerLoggers;
import lsfusion.server.physics.admin.monitor.SystemEventsLogicsModule;
import lsfusion.server.physics.dev.i18n.LocalizedString;
import org.apache.commons.io.FileUtils;
import org.apache.log4j.BasicConfigurator;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static lsfusion.base.BaseUtils.nullEmpty;
import static lsfusion.base.BaseUtils.nvl;

// the code of the module LogicsExtendCode (BusinessLogics.createLogicsExtendCodeModule), compiled as the next start
// compiles it : with the whole logics, built anew for that in a dry run, which stops before the database, by a JVM of its
// own started as the server was (main). So what the build of the start finds is found, not what only the database
// refuses - a table of the previous code that db.denyDropTables keeps - nor what the start runs (onStarted). One check at
// a time, as each takes the memory of a logics
public final class CompileLogicsExtendCodeAction extends CompileExtendCodeAction {
    public CompileLogicsExtendCodeAction(SystemEventsLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    protected String compile(ExecutionContext<ClassPropertyInterface> context, String code) {
        try {
            return check(code);
        } catch (IOException | InterruptedException e) {
            throw Throwables.propagate(e);
        }
    }

    private static final ReentrantLock checking = new ReentrantLock();
    private static final long CHECK_MINUTES = 10;

    // the logics built with the code by the JVM of the check : what the build stopped on, NULL if the logics is built. A
    // check has CHECK_MINUTES, the wait for the check before it included
    private static String check(String code) throws IOException, InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.MINUTES.toNanos(CHECK_MINUTES);
        String outOfTime = ThreadLocalContext.localize(LocalizedString.createFormatted("{logics.customize.not.checked.time}", String.valueOf(CHECK_MINUTES)));
        Path folder = Files.createTempDirectory("lsfusion-logics-check");
        try {
            Path codeFile = folder.resolve("code.lsf");
            Path resultFile = folder.resolve("result.txt");
            Path outputFile = folder.resolve("output.log");
            Files.write(codeFile, code.getBytes(StandardCharsets.UTF_8));

            List<String> command = new ArrayList<>();
            command.add(Paths.get(System.getProperty("java.home"), "bin", "java").toString());
            for (String option : ManagementFactory.getRuntimeMXBean().getInputArguments())
                if (BUILD_OPTION.matcher(option).matches())
                    command.add(option);
            // the server's log files are not opened : main logs to the output
            Collections.addAll(command, "-Dlog4j.defaultInitOverride=true", "-cp", ResourceUtils.getClassPath(),
                    CompileLogicsExtendCodeAction.class.getName(), codeFile.toString(), resultFile.toString(), String.valueOf(ProcessHandle.current().pid()));

            ProcessBuilder builder = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(outputFile.toFile());
            // the options the variables of the environment give the JVM are among the server's options already
            builder.environment().keySet().removeAll(Arrays.asList("JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS"));

            if (!checking.tryLock(deadline - System.nanoTime(), TimeUnit.NANOSECONDS))
                return outOfTime;
            try {
                Process process = builder.start();
                boolean finished;
                try {
                    finished = process.waitFor(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
                } finally {
                    process.destroyForcibly().waitFor(); // a check given up, out of time or interrupted, is over before the next one
                }
                if (finished && process.exitValue() == 0)
                    return nullEmpty(new String(Files.readAllBytes(resultFile), StandardCharsets.UTF_8));
                logOutputEnd(outputFile, finished ? "stopped with the exit code " + process.exitValue() : "gave no result in " + CHECK_MINUTES + " minutes");
                return finished ? ThreadLocalContext.localize("{logics.customize.not.checked.stopped}") : outOfTime;
            } finally {
                checking.unlock();
            }
        } finally {
            FileUtils.deleteQuietly(folder.toFile());
        }
    }

    // the options of the server's JVM a build of the logics depends on : the system properties - the settings among them -,
    // the module system's, the assertions, the limits of the heap and of the stacks. Not those of the tools attached to the
    // server (agents, a debugger, JMX), of its logs and its hooks, nor what sizes its memory up front : that JVM would take
    // their ports, write their files, run their commands, take the server's memory. Nor what a launcher that creates the JVM
    // itself gives it that is no option (the hooks vfprintf, exit, abort of procrun, a Windows service)
    private static final Pattern BUILD_OPTION = Pattern.compile("-D(?!com\\.sun\\.management\\.).*|--.+" +
            "|-(ea|da|esa|dsa|enableassertions|disableassertions|enablesystemassertions|disablesystemassertions)(:.*)?" +
            "|-Xmx.+|-Xss.+|-XX:(MaxHeapSize|MaxRAM|MaxRAMPercentage|ThreadStackSize)=.+");

    // the save of a check that did not finish is refused all the same, and the end of the output of its JVM, which may say
    // why it stopped, goes to the server's log
    private static void logOutputEnd(Path outputFile, String reason) throws IOException {
        try (RandomAccessFile output = new RandomAccessFile(outputFile.toFile(), "r")) {
            byte[] end = new byte[(int) Math.min(output.length(), 16384)];
            output.seek(output.length() - end.length);
            output.readFully(end);
            ServerLoggers.systemLogger.error("The check of a code of the logics " + reason + ". The end of its output :\n" + new String(end, StandardCharsets.UTF_8));
        }
    }

    // the JVM of the check : the logics built in a dry run with the code of the file args[0], and what the build stopped on
    // written to the file args[1] - nothing if the logics is built -, the exit code 0 only once it is written. Its log goes
    // to its output. It ends with the server, the process args[2], which stops it out of time
    public static void main(String[] args) {
        BasicConfigurator.configure();
        Logger.getRootLogger().setLevel(Level.INFO);
        ProcessHandle.of(Long.parseLong(args[2])).ifPresentOrElse(server -> server.onExit().thenRun(() -> System.exit(1)), () -> System.exit(1));
        try {
            Files.write(Paths.get(args[1]), build(Paths.get(args[0])).getBytes(StandardCharsets.UTF_8));
            System.exit(0);
        } catch (Throwable t) {
            ServerLoggers.startLogError("The result of the check is not written", t);
            System.exit(1);
        }
    }

    // a dry run whatever the settings say : they name the server's database
    private static String build(Path codeFile) {
        try {
            LogicsInstance logicsInstance = BusinessLogicsBootstrap.createLogicsInstance();
            logicsInstance.getSettings().setDryRun(true);
            logicsInstance.getDbManager().setDryRunLogicsExtendCode(new String(Files.readAllBytes(codeFile), StandardCharsets.UTF_8));
            logicsInstance.start();
            return "";
        } catch (Throwable t) {
            return Arrays.stream(LogicsInstance.getStartThrowables(t)).map(nested -> message(nested.getThrowable())).collect(Collectors.joining("\n"));
        }
    }

    // never empty, which would read as a logics built
    private static String message(Throwable throwable) {
        return nvl(nullEmpty(throwable.getMessage()), throwable.toString());
    }
}
