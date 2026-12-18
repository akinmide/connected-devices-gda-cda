package programmingtheiot.integration.connection;

import static org.junit.Assert.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.ActuatorData;
import programmingtheiot.data.SensorData;
import programmingtheiot.data.SystemPerformanceData;
import programmingtheiot.gda.app.DeviceDataManager;

/** Requires the Lab 6 Python CDA, its virtual environment, and local Mosquitto. */
public class Lab07CdaInteropTest
{
    /** Verify Python telemetry and a Java command/Python response through the broker. */
    @Test
    public void testPythonTelemetryAndCommandResponse() throws Exception
    {
        CountDownLatch sensor = new CountDownLatch(1);
        CountDownLatch performance = new CountDownLatch(1);
        CountDownLatch response = new CountDownLatch(1);
        String name = "Lab7-HVAC-" + UUID.randomUUID();
        DeviceDataManager manager = new DeviceDataManager(true, false, false, false, false) {
            /** Record broker-delivered Python sensor data. */
            @Override
            public boolean handleSensorMessage(ResourceNameEnum resource, SensorData data) {
                boolean accepted = super.handleSensorMessage(resource, data);
                if (accepted) sensor.countDown();
                return accepted;
            }
            /** Record broker-delivered Python performance data. */
            @Override
            public boolean handleSystemPerformanceMessage(ResourceNameEnum resource, SystemPerformanceData data) {
                boolean accepted = super.handleSystemPerformanceMessage(resource, data);
                if (accepted) performance.countDown();
                return accepted;
            }
        };
        manager.setActuatorDataListener(name, data -> {
            if (data.getCommand() == 1 && data.getValue() == 22.5f) response.countDown();
            return true;
        });
        Path cda = Paths.get(System.getProperty("cda.project.dir",
            System.getProperty("user.home") + "/programmingtheiot/cda-python-components"));
        Path python = cda.resolve(".venv/bin/python");
        assertTrue("CDA Python environment not found at " + python, python.toFile().isFile());
        String peerCode = "from programmingtheiot.cda.app.DeviceDataManager import DeviceDataManager\n"
            + "from threading import Event\n"
            + "manager = DeviceDataManager()\n"
            + "try:\n"
            + "    assert manager.startManager(), 'CDA startup failed'\n"
            + "    Event().wait(30)\n"
            + "finally:\n"
            + "    manager.stopManager()\n";
        Process peer = null;
        try {
            manager.startManager();
            peer = new ProcessBuilder(python.toString(), "-u", "-c", peerCode)
                .directory(cda.toFile()).redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.INHERIT).start();
            assertTrue("Python sensor JSON was not received", sensor.await(15, TimeUnit.SECONDS));
            assertTrue("Python performance JSON was not received", performance.await(5, TimeUnit.SECONDS));
            ActuatorData command = new ActuatorData();
            command.setName(name);
            command.setTypeID(ConfigConst.HVAC_ACTUATOR_TYPE);
            command.setCommand(1);
            command.setValue(22.5f);
            assertTrue(manager.handleActuatorCommandRequest(ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE, command));
            assertTrue("Python HVAC response was not received", response.await(5, TimeUnit.SECONDS));
            assertNotNull(manager.getLatestActuatorResponse(name));
            assertTrue(manager.getLatestActuatorResponse(name).isResponseFlagEnabled());
        } finally {
            if (peer != null) {
                peer.destroy();
                if (!peer.waitFor(5, TimeUnit.SECONDS)) peer.destroyForcibly();
            }
            manager.stopManager();
        }
    }
}
