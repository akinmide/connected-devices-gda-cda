/* Part of the Programming the Internet of Things project; see repository LICENSE. */
package programmingtheiot.gda.app;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.DefaultParser;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;

import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.ConfigUtil;
import programmingtheiot.gda.system.SystemPerformanceManager;

/** Runs local system monitoring and the configured GDA communication manager. */
public class GatewayDeviceApp
{
    private static final Logger LOGGER = Logger.getLogger(GatewayDeviceApp.class.getName());
    public static final long DEFAULT_TEST_RUNTIME = 60000L;
    private final SystemPerformanceManager sysPerfManager;
    private final DeviceDataManager deviceDataManager;

    /** Create the device manager and connect the performance message listener. */
    public GatewayDeviceApp()
    {
        this.deviceDataManager = new DeviceDataManager();
        this.sysPerfManager = new SystemPerformanceManager();
        this.sysPerfManager.setDataMessageListener(this.deviceDataManager);
    }

    /** Load the optional configuration file and run the application. */
    public static void main(String[] args)
    {
        Map<String, String> arguments = parseArgs(args);
        if (arguments.containsKey(ConfigConst.CONFIG_FILE_KEY)) {
            System.setProperty(ConfigConst.CONFIG_FILE_KEY,
                arguments.get(ConfigConst.CONFIG_FILE_KEY));
        }
        GatewayDeviceApp app = new GatewayDeviceApp();
        app.startApp();
        try {
            boolean runForever = ConfigUtil.getInstance().getBoolean(
                ConfigConst.GATEWAY_DEVICE, ConfigConst.ENABLE_RUN_FOREVER_KEY);
            if (runForever) {
                while (!Thread.currentThread().isInterrupted()) {
                    Thread.sleep(2000L);
                }
            } else {
                Thread.sleep(DEFAULT_TEST_RUNTIME);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            app.stopApp(0);
        }
    }

    /** Start MQTT communication before starting scheduled performance collection. */
    public void startApp()
    {
        LOGGER.info("Starting GDA...");
        try {
            this.deviceDataManager.startManager();
            this.sysPerfManager.startManager();
            LOGGER.info("GDA started successfully.");
        } catch (RuntimeException e) {
            stopApp(-1);
            throw e;
        }
    }

    /** Stop collection, then release MQTT resources without terminating the JVM. */
    public void stopApp(int code)
    {
        LOGGER.info("Stopping GDA...");
        try {
            this.sysPerfManager.stopManager();
        } finally {
            this.deviceDataManager.stopManager();
        }
        LOGGER.info("GDA stopped with exit code " + code);
    }

    /** Parse the existing -c option for an alternate configuration file. */
    private static Map<String, String> parseArgs(String[] args)
    {
        Map<String, String> arguments = new HashMap<>();
        if (args == null || args.length == 0) {
            return arguments;
        }
        Options options = new Options();
        options.addOption("c", true, "The relative or absolute path of the configuration file.");
        CommandLineParser parser = new DefaultParser();
        try {
            CommandLine command = parser.parse(options, args);
            if (command.hasOption("c")) {
                arguments.put(ConfigConst.CONFIG_FILE_KEY, command.getOptionValue("c"));
            }
        } catch (ParseException e) {
            LOGGER.log(Level.WARNING, "Invalid arguments; using default configuration", e);
        }
        return arguments;
    }
}
