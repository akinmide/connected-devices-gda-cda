package programmingtheiot.integration.connection;

import static org.junit.Assert.*;

import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.IActuatorDataListener;
import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.ActuatorData;
import programmingtheiot.data.DataUtil;
import programmingtheiot.data.SensorData;
import programmingtheiot.data.SystemPerformanceData;
import programmingtheiot.gda.app.DeviceDataManager;
import programmingtheiot.gda.connection.MqttClientConnector;

/** Tests broker delivery, lifecycle, argument validation, and GDA JSON routing. */
public class Lab07MqttIntegrationTest
{
    private MqttClientConnector publisher;
    private MqttClientConnector observer;
    private final BlockingQueue<String> received = new LinkedBlockingQueue<>();

    /** Connect two independently identified clients to the configured local broker. */
    @Before
    public void setUp()
    {
        this.publisher = new MqttClientConnector();
        this.observer = new MqttClientConnector();
        assertTrue(this.publisher.connectClient());
        assertTrue(this.observer.connectClient());
        this.observer.setDataMessageListener(new MessageListener() {
            @Override
            public boolean handleIncomingMessage(ResourceNameEnum resource, String msg) {
                received.offer(msg);
                return true;
            }
        });
    }

    /** Release both clients after each test, including failed assertions. */
    @After
    public void tearDown()
    {
        if (this.publisher != null) this.publisher.disconnectClient();
        if (this.observer != null) this.observer.disconnectClient();
    }

    /** Verify duplicate lifecycle operations and explicit reconnection semantics. */
    @Test
    public void testConnectionLifecycle()
    {
        assertTrue(this.publisher.isConnected());
        assertFalse(this.publisher.connectClient());
        assertTrue(this.publisher.disconnectClient());
        assertFalse(this.publisher.isConnected());
        assertFalse(this.publisher.disconnectClient());
        assertTrue(this.publisher.connectClient());
    }

    /** Verify UTF-8 payload delivery between separate clients at each MQTT QoS. */
    @Test
    public void testQosRoundTrips() throws Exception
    {
        for (int qos = 0; qos <= 2; qos++) {
            assertTrue(this.observer.subscribeToTopic(
                ResourceNameEnum.GDA_MGMT_STATUS_MSG_RESOURCE, qos));
            String payload = "Lab7 UTF-8 \u00b0C " + qos + " " + UUID.randomUUID();
            assertTrue(this.publisher.publishMessage(
                ResourceNameEnum.GDA_MGMT_STATUS_MSG_RESOURCE, payload, qos));
            assertEquals(payload, this.received.poll(5, TimeUnit.SECONDS));
            assertTrue(this.observer.unsubscribeFromTopic(
                ResourceNameEnum.GDA_MGMT_STATUS_MSG_RESOURCE));
        }
    }

    /** Verify that unsubscribe prevents subsequent delivery. */
    @Test
    public void testUnsubscribeStopsDelivery() throws Exception
    {
        ResourceNameEnum topic = ResourceNameEnum.GDA_MGMT_STATUS_MSG_RESOURCE;
        assertTrue(this.observer.subscribeToTopic(topic, 1));
        assertTrue(this.observer.unsubscribeFromTopic(topic));
        assertTrue(this.publisher.publishMessage(topic, "not subscribed", 1));
        assertNull(this.received.poll(500, TimeUnit.MILLISECONDS));
    }

    /** Reject invalid topics, QoS levels, listeners, and disconnected publication. */
    @Test
    public void testInvalidArguments()
    {
        assertFalse(this.publisher.publishMessage(null, "test", 0));
        assertFalse(this.publisher.publishMessage(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, null, 0));
        assertFalse(this.publisher.publishMessage(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, "x", 3));
        assertFalse(this.publisher.subscribeToTopic(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, -1));
        assertFalse(this.publisher.unsubscribeFromTopic(null));
        assertFalse(this.publisher.setDataMessageListener(null));
        assertFalse(this.publisher.setConnectionListener(null));
        assertTrue(this.publisher.disconnectClient());
        assertFalse(this.publisher.publishMessage(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, "x", 0));
    }

    /** Verify the manager decodes and caches broker-delivered JSON for each data type. */
    @Test
    public void testManagerReceivesTelemetryAndResponse() throws Exception
    {
        DeviceDataManager manager = new DeviceDataManager(true, false, false, false, false);
        String name = "Lab7-" + UUID.randomUUID();
        try {
            manager.startManager();
            SensorData sensor = new SensorData();
            sensor.setName(name);
            sensor.setValue(25.5f);
            assertTrue(this.publisher.publishMessage(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
                DataUtil.getInstance().sensorDataToJson(sensor), 1));
            await(() -> manager.getLatestSensorData(name) != null);
            assertEquals(25.5f, manager.getLatestSensorData(name).getValue(), 0.001f);

            SystemPerformanceData performance = new SystemPerformanceData();
            performance.setName(name);
            performance.setCpuUtilization(12.5f);
            assertTrue(this.publisher.publishMessage(ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE,
                DataUtil.getInstance().systemPerformanceDataToJson(performance), 1));
            await(() -> manager.getLatestSystemPerformanceData(name) != null);
            assertEquals(12.5f, manager.getLatestSystemPerformanceData(name).getCpuUtilization(), 0.001f);

            ActuatorData response = new ActuatorData();
            response.setName(name);
            response.setValue(22.5f);
            response.setAsResponse();
            assertTrue(this.publisher.publishMessage(ResourceNameEnum.CDA_ACTUATOR_RESPONSE_RESOURCE,
                DataUtil.getInstance().actuatorDataToJson(response), 1));
            await(() -> manager.getLatestActuatorResponse(name) != null);
            assertEquals(22.5f, manager.getLatestActuatorResponse(name).getValue(), 0.001f);
            assertTrue(manager.getLatestActuatorResponse(name).isResponseFlagEnabled());
        } finally {
            manager.stopManager();
        }
    }

    /** Verify manager-generated actuator commands arrive at a separate subscriber. */
    @Test
    public void testManagerPublishesCommand() throws Exception
    {
        DeviceDataManager manager = new DeviceDataManager(true, false, false, false, false);
        try {
            manager.startManager();
            assertTrue(this.observer.subscribeToTopic(ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE, 1));
            ActuatorData command = new ActuatorData();
            command.setName("Lab7-command-" + UUID.randomUUID());
            command.setTypeID(ConfigConst.HVAC_ACTUATOR_TYPE);
            command.setCommand(1);
            command.setValue(23.5f);
            assertTrue(manager.handleActuatorCommandRequest(ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE, command));
            String payload = this.received.poll(5, TimeUnit.SECONDS);
            assertNotNull(payload);
            ActuatorData decoded = DataUtil.getInstance().jsonToActuatorData(payload);
            assertEquals(command.getName(), decoded.getName());
            assertEquals(1, decoded.getCommand());
            assertEquals(23.5f, decoded.getValue(), 0.001f);
        } finally {
            manager.stopManager();
        }
    }

    /** Verify disabled MQTT permits local handling and malformed JSON is rejected. */
    @Test
    public void testDisabledMqttAndMalformedJson()
    {
        DeviceDataManager manager = new DeviceDataManager(false, false, false, false, false);
        try {
            manager.startManager();
            assertFalse(manager.handleActuatorCommandRequest(
                ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE, new ActuatorData()));
            assertFalse(manager.handleIncomingMessage(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, "{broken"));
            assertFalse(manager.handleIncomingMessage(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, "null"));
        } finally {
            manager.stopManager();
        }
    }

    /** Wait for a callback result with a bounded deadline. */
    private static void await(BooleanSupplier predicate) throws InterruptedException
    {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!predicate.getAsBoolean() && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        assertTrue("Expected broker-delivered message before timeout", predicate.getAsBoolean());
    }

    /** Default listener implementation for tests that override selected callbacks. */
    private static class MessageListener implements IDataMessageListener
    {
        /** Ignore actuator responses not used by the current test. */
        public boolean handleActuatorCommandResponse(ResourceNameEnum r, ActuatorData d) { return true; }
        /** Ignore actuator requests not used by the current test. */
        public boolean handleActuatorCommandRequest(ResourceNameEnum r, ActuatorData d) { return true; }
        /** Ignore incoming messages unless overridden. */
        public boolean handleIncomingMessage(ResourceNameEnum r, String m) { return true; }
        /** Ignore sensor callbacks not used by the current test. */
        public boolean handleSensorMessage(ResourceNameEnum r, SensorData d) { return true; }
        /** Ignore performance callbacks not used by the current test. */
        public boolean handleSystemPerformanceMessage(ResourceNameEnum r, SystemPerformanceData d) { return true; }
        /** No actuator observer is needed for this test listener. */
        public void setActuatorDataListener(String n, IActuatorDataListener l) { }
    }
}
