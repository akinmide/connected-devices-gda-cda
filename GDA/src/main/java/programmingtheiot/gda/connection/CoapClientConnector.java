package programmingtheiot.gda.connection;

import java.io.IOException;
import java.util.Set;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.californium.core.CoapClient;
import org.eclipse.californium.core.CoapHandler;
import org.eclipse.californium.core.CoapObserveRelation;
import org.eclipse.californium.core.CoapResponse;
import org.eclipse.californium.core.WebLink;
import org.eclipse.californium.core.coap.MediaTypeRegistry;
import org.eclipse.californium.core.config.CoapConfig;
import org.eclipse.californium.elements.config.Configuration;
import org.eclipse.californium.elements.config.UdpConfig;
import org.eclipse.californium.elements.exception.ConnectorException;

import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.ConfigUtil;
import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.gda.connection.handlers.GenericCoapResponseHandler;
import programmingtheiot.gda.connection.handlers.SensorDataObserverHandler;
import programmingtheiot.gda.connection.handlers.SystemPerformanceDataObserverHandler;

/**
 * Sends CoAP request/response and observation traffic for the GDA.
 * The connector supports discovery and the GET, PUT, POST, and DELETE
 * methods using either confirmable or non-confirmable messages.
 */
public class CoapClientConnector implements IRequestResponseClient
{
	private static final Logger _Logger = Logger.getLogger(CoapClientConnector.class.getName());

	private String protocol;
	private String host;
	private int port;
	private String serverAddr;
	private CoapClient clientConn;
	private IDataMessageListener dataMsgListener;
	private final Map<String, CoapObserveRelation> observeRelations = new ConcurrentHashMap<>();
	private final ScheduledExecutorService observeScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "coap-observe-ttl");
		t.setDaemon(true);
		return t;
	});

	/** Creates a client using the CoAP gateway settings in PiotConfig.props. */
	public CoapClientConnector()
	{
		ConfigUtil config = ConfigUtil.getInstance();
		this.host = config.getProperty(ConfigConst.COAP_GATEWAY_SERVICE,
			ConfigConst.HOST_KEY, ConfigConst.DEFAULT_HOST);
		boolean secure = config.getBoolean(ConfigConst.COAP_GATEWAY_SERVICE,
			ConfigConst.ENABLE_CRYPT_KEY);
		this.protocol = secure ? ConfigConst.DEFAULT_COAP_SECURE_PROTOCOL
			: ConfigConst.DEFAULT_COAP_PROTOCOL;
		this.port = secure
			? config.getInteger(ConfigConst.COAP_GATEWAY_SERVICE,
				ConfigConst.SECURE_PORT_KEY, ConfigConst.DEFAULT_COAP_SECURE_PORT)
			: config.getInteger(ConfigConst.COAP_GATEWAY_SERVICE,
				ConfigConst.PORT_KEY, ConfigConst.DEFAULT_COAP_PORT);
		initializeAddressAndClient();
	}

	/**
	 * Creates a client for an explicitly selected host.
	 *
	 * @param host target CoAP host name or address
	 * @param isSecure true to select CoAPS and its configured secure port
	 * @param enableConfirmedMsgs true to use confirmable messages by default
	 */
	public CoapClientConnector(String host, boolean isSecure, boolean enableConfirmedMsgs)
	{
		this.host = (host == null || host.isBlank()) ? ConfigConst.DEFAULT_HOST : host;
		this.protocol = isSecure ? ConfigConst.DEFAULT_COAP_SECURE_PROTOCOL
			: ConfigConst.DEFAULT_COAP_PROTOCOL;
		this.port = isSecure ? ConfigConst.DEFAULT_COAP_SECURE_PORT
			: ConfigConst.DEFAULT_COAP_PORT;
		initializeAddressAndClient();
		if (enableConfirmedMsgs) this.clientConn.useCONs();
		else this.clientConn.useNONs();
	}

	@Override
	/**
	 * Discovers the resources registered by the configured CoAP server.
	 *
	 * @param timeout request timeout in milliseconds
	 * @return true when at least one resource is discovered; otherwise false
	 */
	public boolean sendDiscoveryRequest(int timeout)
	{
		if (this.clientConn == null) return false;
		setTimeout(timeout);
		try {
			Set<WebLink> links = this.clientConn.discover();
			if (links == null || links.isEmpty()) {
				_Logger.warning("Discovery returned no resources.");
				return false;
			}
			for (WebLink link : links) {
				_Logger.info(" --> URI: " + link.getURI() + " | Attributes: " + link.getAttributes());
			}
			return true;
		} catch (ConnectorException | IOException e) {
			_Logger.log(Level.WARNING, "Discovery failed.", e);
			return false;
		}
	}

	@Override
	/**
	 * Sends a DELETE request to a named CoAP resource.
	 *
	 * @param resource base resource identifier
	 * @param name optional child-resource name
	 * @param enableCON true for CON or false for NON
	 * @param timeout request timeout in milliseconds
	 * @return true when the server returns a successful response
	 */
	public boolean sendDeleteRequest(ResourceNameEnum resource, String name,
		boolean enableCON, int timeout)
	{
		if (!prepareRequest(resource, name, enableCON, timeout)) return false;
		try {
			return processResponse("DELETE", resource, this.clientConn.delete());
		} catch (ConnectorException | IOException e) {
			_Logger.log(Level.WARNING, "DELETE request failed.", e);
			return false;
		}
	}

	@Override
	/**
	 * Sends a GET request to a named CoAP resource.
	 *
	 * @param resource base resource identifier
	 * @param name optional child-resource name
	 * @param enableCON true for CON or false for NON
	 * @param timeout request timeout in milliseconds
	 * @return true when the server returns a successful response
	 */
	public boolean sendGetRequest(ResourceNameEnum resource, String name,
		boolean enableCON, int timeout)
	{
		if (!prepareRequest(resource, name, enableCON, timeout)) return false;
		try {
			return processResponse("GET", resource, this.clientConn.get());
		} catch (ConnectorException | IOException e) {
			_Logger.log(Level.WARNING, "GET request failed.", e);
			return false;
		}
	}

	@Override
	/**
	 * Sends a JSON POST request to a named CoAP resource.
	 *
	 * @param resource base resource identifier
	 * @param name optional child-resource name
	 * @param enableCON true for CON or false for NON
	 * @param payload JSON request body
	 * @param timeout request timeout in milliseconds
	 * @return true when the server returns a successful response
	 */
	public boolean sendPostRequest(ResourceNameEnum resource, String name,
		boolean enableCON, String payload, int timeout)
	{
		if (payload == null || !prepareRequest(resource, name, enableCON, timeout)) return false;
		try {
			return processResponse("POST", resource,
				this.clientConn.post(payload, MediaTypeRegistry.APPLICATION_JSON));
		} catch (ConnectorException | IOException e) {
			_Logger.log(Level.WARNING, "POST request failed.", e);
			return false;
		}
	}

	@Override
	/**
	 * Sends a JSON PUT request to a named CoAP resource.
	 *
	 * @param resource base resource identifier
	 * @param name optional child-resource name
	 * @param enableCON true for CON or false for NON
	 * @param payload JSON request body
	 * @param timeout request timeout in milliseconds
	 * @return true when the server returns a successful response
	 */
	public boolean sendPutRequest(ResourceNameEnum resource, String name,
		boolean enableCON, String payload, int timeout)
	{
		if (payload == null || !prepareRequest(resource, name, enableCON, timeout)) return false;
		try {
			return processResponse("PUT", resource,
				this.clientConn.put(payload, MediaTypeRegistry.APPLICATION_JSON));
		} catch (ConnectorException | IOException e) {
			_Logger.log(Level.WARNING, "PUT request failed.", e);
			return false;
		}
	}

	@Override
	/**
	 * Registers the listener that receives decoded CoAP messages.
	 *
	 * @param listener application data-message listener
	 * @return true when the non-null listener is accepted
	 */
	public boolean setDataMessageListener(IDataMessageListener listener)
	{
		if (listener == null) return false;
		this.dataMsgListener = listener;
		return true;
	}

	@Override
	/** Resets the client URI to the configured server root. */
	public void clearEndpointPath()
	{
		if (this.clientConn != null) this.clientConn.setURI(this.serverAddr);
	}

	@Override
	/**
	 * Selects a base resource as the current client endpoint.
	 *
	 * @param resource resource to append to the server root
	 */
	public void setEndpointPath(ResourceNameEnum resource)
	{
		if (this.clientConn != null && resource != null) this.clientConn.setURI(buildUri(resource, null));
	}

	@Override
	/**
	 * Starts an asynchronous CoAP observation.
	 *
	 * @param resource resource to observe
	 * @param name optional child-resource name
	 * @param ttl observation lifetime in seconds; non-positive means no automatic stop
	 * @return true when the observation relation is established
	 */
	public boolean startObserver(ResourceNameEnum resource, String name, int ttl)
	{
		if (resource == null || this.clientConn == null) return false;
		String uri = buildUri(resource, name);
		CoapObserveRelation prior = this.observeRelations.remove(uri);
		if (prior != null && !prior.isCanceled()) prior.proactiveCancel();

		CoapHandler handler;
		if (resource == ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE) {
			SensorDataObserverHandler sensorHandler = new SensorDataObserverHandler(resource);
			sensorHandler.setDataMessageListener(this.dataMsgListener);
			handler = sensorHandler;
		} else if (resource == ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE
				|| resource == ResourceNameEnum.GDA_SYSTEM_PERF_MSG_RESOURCE) {
			SystemPerformanceDataObserverHandler perfHandler =
				new SystemPerformanceDataObserverHandler(resource);
			perfHandler.setDataMessageListener(this.dataMsgListener);
			handler = perfHandler;
		} else {
			handler = new GenericCoapResponseHandler(this.dataMsgListener);
		}

		_Logger.info("Observing resource [START]: " + uri);
		this.clientConn.setURI(uri);
		CoapObserveRelation relation = this.clientConn.observe(handler);
		if (relation == null || relation.isCanceled()) return false;
		this.observeRelations.put(uri, relation);

		if (ttl > 0) {
			this.observeScheduler.schedule(
				() -> stopObserver(resource, name, 0), ttl, TimeUnit.SECONDS);
		}
		return true;
	}

	@Override
	/**
	 * Stops a previously established CoAP observation.
	 *
	 * @param resourceType observed resource
	 * @param name optional child-resource name
	 * @param timeout reserved timeout value for interface compatibility
	 * @return true when an active observation is cancelled
	 */
	public boolean stopObserver(ResourceNameEnum resourceType, String name, int timeout)
	{
		if (resourceType == null) return false;
		String uri = buildUri(resourceType, name);
		CoapObserveRelation relation = this.observeRelations.remove(uri);
		if (relation == null) {
			_Logger.warning("No active observation for: " + uri);
			return false;
		}
		_Logger.info("Observing resource [STOP]: " + uri);
		relation.proactiveCancel();
		return relation.isCanceled();
	}

	private void initializeAddressAndClient()
	{
		this.serverAddr = this.protocol + "://" + this.host + ":" + this.port;
		initClient();
		_Logger.info("Using URL for server connection: " + this.serverAddr);
	}

	private void initClient()
	{
		CoapConfig.register();
		UdpConfig.register();
		try {
			Configuration.getStandard();
		} catch (IllegalStateException e) {
			Configuration.setStandard(new Configuration(CoapConfig.DEFINITIONS, UdpConfig.DEFINITIONS));
		}
		this.clientConn = new CoapClient(this.serverAddr);
	}

	private boolean prepareRequest(ResourceNameEnum resource, String name,
		boolean enableCON, int timeout)
	{
		if (resource == null || this.clientConn == null) return false;
		if (enableCON) this.clientConn.useCONs();
		else this.clientConn.useNONs();
		this.clientConn.setURI(buildUri(resource, name));
		setTimeout(timeout);
		return true;
	}

	private String buildUri(ResourceNameEnum resource, String name)
	{
		String uri = this.serverAddr + "/" + resource.getResourceName();
		if (name != null && !name.isBlank()) uri += "/" + name.trim();
		return uri;
	}

	private void setTimeout(int timeout)
	{
		if (timeout > 0) this.clientConn.setTimeout(TimeUnit.SECONDS.toMillis(timeout));
	}

	private boolean processResponse(String operation, ResourceNameEnum resource, CoapResponse response)
	{
		if (response == null) {
			_Logger.warning("Handling " + operation + ". No response received.");
			return false;
		}
		_Logger.info("Handling " + operation + ". Success: " + response.isSuccess()
			+ " | Options: " + response.getOptions() + " | Code: " + response.getCode()
			+ " | Payload: " + response.getResponseText());
		if (response.isSuccess() && this.dataMsgListener != null
			&& response.getResponseText() != null && !response.getResponseText().isBlank()) {
			this.dataMsgListener.handleIncomingMessage(resource, response.getResponseText());
		}
		return response.isSuccess();
	}
}
