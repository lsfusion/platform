package lsfusion.server.logics;

import com.lowagie.text.FontFactory;
import lsfusion.base.BaseUtils;
import lsfusion.server.base.ResourceUtils;
import lsfusion.base.SystemUtils;
import lsfusion.base.remote.RMIUtils;
import lsfusion.server.base.controller.thread.ThreadUtils;
import lsfusion.server.data.sql.adapter.DataAdapter;
import lsfusion.server.physics.admin.SystemProperties;
import org.springframework.context.support.AbstractXmlApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static lsfusion.server.physics.admin.log.ServerLoggers.startLog;
import static lsfusion.server.physics.admin.log.ServerLoggers.startLogError;

public class BusinessLogicsBootstrap {
    private static AbstractXmlApplicationContext springContext;
    private static LogicsInstance logicsInstance;

    private static volatile boolean stopped = true;

    public static void start() {
        SystemProperties.enableMailEncodeFileName();
        // делаем, чтобы сборщик мусора срабатывал каждую минуту - для удаления ненужных connection'ов
        SystemProperties.setDGCParams();

        // need to allow JRPDFExporter using system fonts
        FontFactory.registerDirectories();

        long startTime = System.currentTimeMillis();
        startLog("Server is starting...");

        String revision = ResourceUtils.getRevision(SystemProperties.inDevMode);
        Integer buildNumber = BaseUtils.getPlatformBuildNumber();
        startLog("Current version: " + BaseUtils.getPlatformVersion() + " (" + (buildNumber != null ? ("build " + BaseUtils.getApiVersion() + "." + buildNumber) : BaseUtils.getApiVersion()) + ")" + (revision != null ? (" " + revision) : ""));

        startLog("Java version: " + SystemUtils.getJavaVersion());
        startLog("Class path: " + ResourceUtils.getClassPath());
        startLog("JVM arguments: " + ManagementFactory.getRuntimeMXBean().getInputArguments());

//        initLRUCaches();

        boolean instanceCreated = false;
        try {
            logicsInstance = createLogicsInstance();
            instanceCreated = true;
        } catch (Throwable t) {
            startLogError("Error creating logics instance: ", t);
            // shortcut: there may be no settings to ask yet, so only a dryRun passed as a JVM parameter is seen;
            // read the properties files and the environment too once a caller that needs the exit status sets it there
            if (Boolean.getBoolean("settings.dryRun")) {
                System.exit(1);
            }
        }

        if (instanceCreated) {
            try {
                stopped = false;

                logicsInstance.start();

                if (logicsInstance.getSettings().isDryRun()) {
                    startLog("Dry run finished successfully in " + (System.currentTimeMillis() - startTime) + " ms, exiting");
                    System.exit(0);
                    return;
                }

                registerShutdownHook();

                String version = BaseUtils.getPlatformVersion();
                if(version != null) {
                    startLog("Desktop Client is available at:");
                    startLog("Java Web Start (with auto update, requires JDK): https://download.lsfusion.org/java/lsfusion-client-" + version + ".jnlp");
                    if(SystemUtils.IS_OS_WINDOWS) {
                        startLog("Installer for Windows (without auto update): https://download.lsfusion.org/exe/lsfusion-desktop-" + version + (SystemUtils.is64Arch() ? "-x64" : "") + ".exe");
                    }
                }

                startLog("Server has successfully started in " + (System.currentTimeMillis() - startTime) + " ms");
            } catch (Throwable e) {
                startLog("Error starting server, server will be stopped");
                stop();
                // stop()'s closer thread exits with 0 after a delay regardless of the failure reason; for a dry run
                // a nonzero status is the only way a caller (CI, an AI agent) can tell validation actually failed
                if (logicsInstance.getSettings().isDryRun()) {
                    System.exit(1);
                }
            }
        }
    }

    // also made by the check of a code of the logics, in a JVM of its own (CompileLogicsExtendCodeAction)
    public static LogicsInstance createLogicsInstance() throws IOException {
        springContext = new ClassPathXmlApplicationContext(getSettingsPath());
        return (LogicsInstance) springContext.getBean("logicsInstance");
    }

    public static Object getSpringContextBean(String name) {
        return springContext != null && springContext.containsBean(name) ? springContext.getBean(name) : null;
    }

    private static String getSettingsPath() throws IOException {
        String settingsPath = null;
        String settings = DataAdapter.readResource("/lsfusion.properties");
        if (settings != null) {
            Scanner scanner = new Scanner(settings);
            while (scanner.hasNextLine()) {
                Pattern p = Pattern.compile("logics\\.lsfusionXMLPath=(.*)");
                Matcher m = p.matcher(scanner.nextLine());
                if (m.matches()) {
                    settingsPath = m.group(1);
                }
            }
        }
        return settingsPath != null ? settingsPath : "lsfusion-bootstrap.xml";
    }

    private static void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (!stopped) {
                startLog("Executing shutdown hook");
                stop();
            }
        }));
    }

/*    private static void initLRUCaches() {
        Settings settings = logicsInstance.getSettings();
        LRUCache.init(new int[]{settings.getLRUOftenCleanPeriod(), settings.getLRURareCleanPeriod()},
                      new int[]{settings.getLRUOftenExpireSecond(), settings.getLRURareExpireSecond()},
                      new int[]{settings.getLRUOftenProceedBucket(), settings.getLRURareProceedBucket()});
    }*/

    public synchronized static void stop() {
        if (!stopped) {
            startLog("Server is stopping...");

            try {
                logicsInstance.stop();
            } catch (Throwable ignored) {
            }

            stopped = true;

            // иногда не удаётся нормально убрать все RMI ссылки,
            // поэтому убиваем RMI поток сами, а то зависает
            RMIUtils.killRmiThread();

            startLog("Server has stopped...");

            // форсируем выход в отдельном потоке
            final Thread closer = new Thread("Closing thread...") {
                @Override
                public void run() {
                    //убиваемся, если через 5 секунд ещё не вышли
                    ThreadUtils.sleep(5000);
                    System.exit(0);
                }
            };
            closer.setDaemon(true);
            closer.start();
        }
   }

    // -------------------------------
    // интерфейс для старта через jsvc
    // -------------------------------

    public static void init(String[] args) {
    }

    public static void destroy() {
    }

    // ----------------------------------
    // интерфейс для старта через procrun
    // ----------------------------------

    public static void start(String[] args) {
        start();
    }

    public static void stop(String[] args) {
        stop();
    }

    // -----------------------------
    // интерфейс для обычного старта
    // -----------------------------

    public static void main(String[] args) {
        start();
    }
}
