package programmingtheiot.integration.connection;

import static org.junit.Assert.*;
import java.util.Set;
import java.util.HashSet;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.eclipse.californium.core.CoapClient;
import org.eclipse.californium.core.CoapHandler;
import org.eclipse.californium.core.CoapObserveRelation;
import org.eclipse.californium.core.CoapResponse;
import org.eclipse.californium.core.WebLink;
import org.eclipse.californium.core.coap.CoAP.ResponseCode;
import org.eclipse.californium.core.coap.MediaTypeRegistry;
import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.ConfigUtil;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.ActuatorData;
import programmingtheiot.data.DataUtil;
import programmingtheiot.data.SensorData;
import programmingtheiot.data.SystemPerformanceData;
import programmingtheiot.gda.app.DeviceDataManager;
import programmingtheiot.gda.connection.CoapServerGateway;
import programmingtheiot.gda.connection.handlers.GenericCoapResourceHandler;

/** Real UDP checks for discovery, typed PUT, error codes, lifecycle, and OBSERVE. */
public class Lab08CoapServerTest
{
    private CoapServerGateway server;
    private DeviceDataManager manager;
    private static final int JSON = MediaTypeRegistry.APPLICATION_JSON;

    /** Start an isolated loopback endpoint on an ephemeral port for each test. */
    @Before
    public void setUp()
    {
        this.manager = new DeviceDataManager(false, false, false, false, false);
        this.server = new CoapServerGateway(this.manager, "127.0.0.1", 0);
        assertTrue(this.server.startServer());
    }

    /** Release server sockets and threads even when a test assertion fails. */
    @After
    public void tearDown()
    {
        if (this.server != null) this.server.stopServer();
        if (this.manager != null) this.manager.stopManager();
    }

    /** Assert that every resource enum is registered and discoverable. */
    @Test
    public void testDiscoveryIncludesEveryResource() throws Exception
    {
        CoapClient client = client("");
        try {
            Set<WebLink> links = client.discover();
            assertNotNull(links);
            Set<String> paths = new HashSet<>();
            for (WebLink link : links) paths.add(link.getURI());
            for (ResourceNameEnum resource : ResourceNameEnum.values()) {
                assertTrue(resource.toString(), this.server.hasResource(resource.getResourceName()));
                assertTrue(resource.toString(), paths.contains("/" + resource.getResourceName()));
            }
        } finally { client.shutdown(); }
    }

    /** Verify GET works on shared parent nodes and returns 4.04 for unknown paths. */
    @Test
    public void testParentAndMissingResourceGet() throws Exception
    {
        for (String path : new String[] {"PIOT", "PIOT/ConstrainedDevice", "PIOT/GatewayDevice"}) {
            CoapClient client = client(path);
            try { assertCode(ResponseCode.CONTENT, client.get()); }
            finally { client.shutdown(); }
        }
        CoapClient client = client("PIOT/does-not-exist");
        try { assertCode(ResponseCode.NOT_FOUND, client.get()); }
        finally { client.shutdown(); }
    }

    /** PUT a UTF-8 sensor payload and verify decoded cache and GET values. */
    @Test
    public void testSensorPutPreservesValue() throws Exception
    {
        CoapClient client = client(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE.getResourceName());
        try {
            assertCode(ResponseCode.CHANGED, client.put("{\"name\":\"Temp-\u00b0C\",\"value\":25.5}", JSON));
            assertEquals(25.5f, this.manager.getLatestSensorData("Temp-\u00b0C").getValue(), 0.001f);
            CoapResponse response = client.get();
            assertCode(ResponseCode.CONTENT, response);
            assertEquals(JSON, response.getOptions().getContentFormat());
            SensorData decoded = DataUtil.getInstance().jsonToSensorData(response.getResponseText());
            assertEquals("Temp-\u00b0C", decoded.getName());
            assertEquals(25.5f, decoded.getValue(), 0.001f);
        } finally { client.shutdown(); }
    }

    /** PUT utilization data and assert that all numeric values reach the manager. */
    @Test
    public void testPerformancePutPreservesValues() throws Exception
    {
        CoapClient client = client(ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE.getResourceName());
        try {
            assertCode(ResponseCode.CHANGED, client.put(
                "{\"name\":\"Lab8Perf\",\"cpuUtil\":12.5,\"diskUtil\":30,\"memUtil\":40}", JSON));
            SystemPerformanceData data = this.manager.getLatestSystemPerformanceData("Lab8Perf");
            assertNotNull(data);
            assertEquals(12.5f, data.getCpuUtilization(), 0.001f);
            assertEquals(30f, data.getDiskUtilization(), 0.001f);
            assertEquals(40f, data.getMemoryUtilization(), 0.001f);
        } finally { client.shutdown(); }
    }

    /** Reject broken, null, non-object, and incorrectly typed JSON with 4.00. */
    @Test
    public void testMalformedPayloads() throws Exception
    {
        for (ResourceNameEnum resource : new ResourceNameEnum[] {
                ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE}) {
            CoapClient client = client(resource.getResourceName());
            try {
                for (String payload : new String[] {"{broken", "null", "[]", "42", ""}) {
                    assertCode(ResponseCode.BAD_REQUEST, client.put(payload, JSON));
                }
                String invalid = resource == ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE
                    ? "{\"value\":\"invalid-number\"}" : "{\"cpuUtil\":\"invalid-number\"}";
                assertCode(ResponseCode.BAD_REQUEST, client.put(invalid, JSON));
            } finally { client.shutdown(); }
        }
    }

    /** Return 5.03 when a typed resource has no registered data listener. */
    @Test
    public void testNoListenerReturnsUnavailable() throws Exception
    {
        this.server.setDataMessageListener(null);
        for (ResourceNameEnum resource : new ResourceNameEnum[] {
                ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE}) {
            CoapClient client = client(resource.getResourceName());
            try { assertCode(ResponseCode.SERVICE_UNAVAILABLE, client.put("{}", JSON)); }
            finally { client.shutdown(); }
        }
    }

    /** Do not acknowledge rejected updates as successful writes. */
    @Test
    public void testListenerRejection() throws Exception
    {
        DeviceDataManager rejecting = new DeviceDataManager(false, false, false, false, false) {
            /** Reject a decoded reading to test the handler's failure response. */
            @Override
            public boolean handleSensorMessage(ResourceNameEnum resource, SensorData data) { return false; }
        };
        this.server.setDataMessageListener(rejecting);
        CoapClient client = client(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE.getResourceName());
        try { assertCode(ResponseCode.NOT_ACCEPTABLE, client.put("{}", JSON)); }
        finally { client.shutdown(); rejecting.stopManager(); }
    }

    /** Leave unsupported POST/DELETE and command writes at 4.05. */
    @Test
    public void testUnsupportedMethods() throws Exception
    {
        for (ResourceNameEnum resource : new ResourceNameEnum[] {
                ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE,
                ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE}) {
            CoapClient client = client(resource.getResourceName());
            try {
                assertCode(ResponseCode.METHOD_NOT_ALLOWED, client.post("{}", JSON));
                assertCode(ResponseCode.METHOD_NOT_ALLOWED, client.delete());
                if (resource == ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE) {
                    assertCode(ResponseCode.METHOD_NOT_ALLOWED, client.put("{}", JSON));
                }
            } finally { client.shutdown(); }
        }
    }

    /** Verify initial JSON and a later command delivered over an actual OBSERVE relation. */
    @Test
    public void testObserveNotifiesUpdatedActuatorCommand() throws Exception
    {
        BlockingQueue<CoapResponse> notifications = new LinkedBlockingQueue<>();
        CoapClient client = client(ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE.getResourceName());
        CoapObserveRelation relation = null;
        try {
            relation = client.observe(new CoapHandler() {
                /** Capture the initial response and subsequent notifications. */
                public void onLoad(CoapResponse response) { notifications.offer(response); }
                /** A timeout is reported by the bounded assertion below. */
                public void onError() { }
            });
            CoapResponse initial = notifications.poll(5, TimeUnit.SECONDS);
            assertCode(ResponseCode.CONTENT, initial);
            assertTrue(initial.getOptions().hasObserve());
            assertEquals(JSON, initial.getOptions().getContentFormat());
            ActuatorData command = command();
            assertTrue(this.manager.handleActuatorCommandRequest(ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE, command));
            CoapResponse update = notifications.poll(5, TimeUnit.SECONDS);
            assertCode(ResponseCode.CONTENT, update);
            ActuatorData decoded = DataUtil.getInstance().jsonToActuatorData(update.getResponseText());
            assertEquals("Lab8-HVAC", decoded.getName());
            assertEquals(1, decoded.getCommand());
            assertEquals(22.5f, decoded.getValue(), 0.001f);
            assertFalse(decoded.isResponseFlagEnabled());
        } finally {
            if (relation != null) relation.proactiveCancel();
            client.shutdown();
        }
    }

    /** Repeated PUT updates preserve the same stored state; failed updates do not replace it. */
    @Test
    public void testIdempotentPutAndFailedUpdate() throws Exception
    {
        CoapClient client = client(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE.getResourceName());
        try {
            String json = "{\"name\":\"Repeated\",\"value\":18.5}";
            assertCode(ResponseCode.CHANGED, client.put(json, JSON));
            String first = client.get().getResponseText();
            assertCode(ResponseCode.CHANGED, client.put(json, JSON));
            assertEquals(first, client.get().getResponseText());
            assertCode(ResponseCode.BAD_REQUEST, client.put("null", JSON));
            assertEquals(first, client.get().getResponseText());
        } finally { client.shutdown(); }
    }

    /** Start/stop/restart works without leaving the old endpoint bound. */
    @Test
    public void testServerLifecycle() throws Exception
    {
        assertFalse(this.server.startServer());
        assertTrue(this.server.stopServer());
        assertFalse(this.server.stopServer());
        assertTrue(this.server.startServer());
        CoapClient client = client("PIOT");
        try { assertCode(ResponseCode.CONTENT, client.get()); }
        finally { client.shutdown(); }
    }

    /** An extra named leaf extends existing parents and remains discoverable. */
    @Test
    public void testNamedLeafRegistration() throws Exception
    {
        this.server.addResource(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, "extra",
            new GenericCoapResourceHandler("extra"));
        assertTrue(this.server.hasResource("PIOT/ConstrainedDevice/SensorMsg/extra"));
        CoapClient client = client("PIOT/ConstrainedDevice/SensorMsg/extra");
        try { assertCode(ResponseCode.CONTENT, client.get()); }
        finally { client.shutdown(); }
    }

    /** DeviceDataManager starts its configured CoAP server and routes a command into GET. */
    @Test
    public void testManagerOwnsConfiguredServer() throws Exception
    {
        DeviceDataManager integrated = new DeviceDataManager(false, true, false, false, false);
        ConfigUtil cfg = ConfigUtil.getInstance();
        String uri = "coap://" + cfg.getProperty("Coap.GatewayService", "host", "localhost")
            + ":" + cfg.getInteger("Coap.GatewayService", "port", 5683)
            + "/" + ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE.getResourceName();
        CoapClient client = new CoapClient(uri).setTimeout(3000L);
        try {
            integrated.startManager();
            assertTrue(integrated.handleActuatorCommandRequest(ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE, command()));
            CoapResponse response = client.get();
            assertCode(ResponseCode.CONTENT, response);
            assertEquals(22.5f, DataUtil.getInstance().jsonToActuatorData(response.getResponseText()).getValue(), 0.001f);
        } finally { client.shutdown(); integrated.stopManager(); }
    }

    /** Construct a bounded-time client for the isolated server. */
    private CoapClient client(String path)
    {
        return new CoapClient(this.server.getBaseUri() + "/" + path).setTimeout(3000L);
    }

    /** Assert a response arrived with the exact expected protocol code. */
    private static void assertCode(ResponseCode code, CoapResponse response)
    {
        assertNotNull("CoAP response timed out", response);
        assertEquals(response.getResponseText(), code, response.getCode());
    }

    /** Create a representative actuator request. */
    private static ActuatorData command()
    {
        ActuatorData command = new ActuatorData();
        command.setName("Lab8-HVAC");
        command.setTypeID(ConfigConst.HVAC_ACTUATOR_TYPE);
        command.setCommand(1);
        command.setValue(22.5f);
        return command;
    }
}
