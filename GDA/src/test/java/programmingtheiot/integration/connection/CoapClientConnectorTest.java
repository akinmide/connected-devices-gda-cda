package programmingtheiot.integration.connection;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import programmingtheiot.common.DefaultDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.DataUtil;
import programmingtheiot.data.SensorData;
import programmingtheiot.gda.app.DeviceDataManager;
import programmingtheiot.gda.connection.CoapClientConnector;

/** Self-contained Lab 9 client/server tests and Wireshark traffic generator. */
public class CoapClientConnectorTest
{
	private static final int DEFAULT_TIMEOUT = 5;
	private static DeviceDataManager manager;
	private CoapClientConnector client;

	@BeforeClass
	public static void startServer()
	{
		manager = new DeviceDataManager(false, true, false, false, false);
		manager.startManager();
	}

	@AfterClass
	public static void stopServer()
	{
		if (manager != null) manager.stopManager();
	}

	@Before
	public void createClient()
	{
		this.client = new CoapClientConnector("127.0.0.1", false, true);
		this.client.setDataMessageListener(new DefaultDataMessageListener());
	}

	@After
	public void resetEndpoint()
	{
		this.client.clearEndpointPath();
	}

	private String sensorJson(float value)
	{
		SensorData data = new SensorData();
		data.setName("Lab09Sensor");
		data.setValue(value);
		return DataUtil.getInstance().sensorDataToJson(data);
	}

	@Test
	public void testDiscovery()
	{
		assertTrue(this.client.sendDiscoveryRequest(DEFAULT_TIMEOUT));
	}

	@Test
	public void testGetConAndNon()
	{
		assertTrue(this.client.sendGetRequest(
			ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, null, true, DEFAULT_TIMEOUT));
		assertTrue(this.client.sendGetRequest(
			ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, null, false, DEFAULT_TIMEOUT));
	}

	@Test
	public void testPutConAndNon()
	{
		assertTrue(this.client.sendPutRequest(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
			null, true, sensorJson(25.5f), DEFAULT_TIMEOUT));
		assertTrue(this.client.sendPutRequest(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
			null, false, sensorJson(26.5f), DEFAULT_TIMEOUT));
	}

	@Test
	public void testPostConAndNonAreRejectedByReadOnlyServerResource()
	{
		assertFalse(this.client.sendPostRequest(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
			null, true, sensorJson(27.5f), DEFAULT_TIMEOUT));
		assertFalse(this.client.sendPostRequest(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
			null, false, sensorJson(28.5f), DEFAULT_TIMEOUT));
	}

	@Test
	public void testDeleteConAndNonAreRejectedByServerResource()
	{
		assertFalse(this.client.sendDeleteRequest(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
			null, true, DEFAULT_TIMEOUT));
		assertFalse(this.client.sendDeleteRequest(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
			null, false, DEFAULT_TIMEOUT));
	}

	@Test
	public void testObserveSensorData() throws Exception
	{
		assertTrue(this.client.startObserver(
			ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, null, 10));
		assertTrue(this.client.sendPutRequest(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
			null, true, sensorJson(29.5f), DEFAULT_TIMEOUT));
		Thread.sleep(300L);
		assertTrue(this.client.stopObserver(
			ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, null, DEFAULT_TIMEOUT));
	}
}
