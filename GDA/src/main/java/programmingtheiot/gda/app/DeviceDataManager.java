/* Part of the Programming the Internet of Things project; see repository LICENSE. */
package programmingtheiot.gda.app;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.ConfigUtil;
import programmingtheiot.common.IActuatorDataListener;
import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.ActuatorData;
import programmingtheiot.data.DataUtil;
import programmingtheiot.data.SensorData;
import programmingtheiot.data.SystemPerformanceData;
import programmingtheiot.gda.connection.MqttClientConnector;
import programmingtheiot.gda.connection.CloudClientConnector;
import programmingtheiot.gda.connection.ICloudClient;
import programmingtheiot.gda.connection.CoapServerGateway;
import programmingtheiot.gda.connection.CoapClientConnector;
import programmingtheiot.gda.connection.IRequestResponseClient;

/**
 * Receives CDA telemetry, caches the latest values, and coordinates the
 * configured MQTT and CoAP client/server connections.
 */
public class DeviceDataManager implements IDataMessageListener
{
    private static final Logger LOGGER = Logger.getLogger(DeviceDataManager.class.getName());
    private final Map<String, SensorData> sensors = new ConcurrentHashMap<>();
    private final Map<String, SystemPerformanceData> performance = new ConcurrentHashMap<>();
    private final Map<String, ActuatorData> responses = new ConcurrentHashMap<>();
    private final Map<String, IActuatorDataListener> actuatorListeners = new ConcurrentHashMap<>();
    private final DataUtil dataUtil = DataUtil.getInstance();
    private final MqttClientConnector mqttClient;
    private final ICloudClient cloudClient;
    private final CoapServerGateway coapServer;
    private final IRequestResponseClient coapClient;
    private volatile IActuatorDataListener defaultActuatorListener;
    private final int qos;
    private volatile boolean started;

    /** Creates connections using the GatewayDevice configuration flags. */
    public DeviceDataManager()
    {
        this(ConfigUtil.getInstance().getBoolean(ConfigConst.GATEWAY_DEVICE, "enableMqttClient"),
            ConfigUtil.getInstance().getBoolean(ConfigConst.GATEWAY_DEVICE, "enableCoapServer"),
            ConfigUtil.getInstance().getBoolean(
                ConfigConst.GATEWAY_DEVICE, ConfigConst.ENABLE_CLOUD_CLIENT_KEY),
            false, false);
    }

    /**
     * Create requested MQTT and CoAP connections without starting them.
     * The second flag selects the CoAP server; remaining transports are reserved.
     *
     * @param enableMqttClient true to configure the MQTT client
     * @param enableCoapServer true to configure the CoAP server
     * @param enableCloudClient true to configure the cloud MQTT client
     * @param enableSmtpClient reserved SMTP-client flag
     * @param enablePersistenceClient reserved persistence-client flag
     */
    public DeviceDataManager(boolean enableMqttClient, boolean enableCoapServer,
            boolean enableCloudClient, boolean enableSmtpClient,
            boolean enablePersistenceClient)
    {
        this.qos = ConfigUtil.getInstance().getInteger(
            ConfigConst.MQTT_GATEWAY_SERVICE, "defaultQos", 0);
        if (this.qos < 0 || this.qos > 2) {
            throw new IllegalArgumentException("MQTT defaultQos must be 0, 1, or 2");
        }
        this.mqttClient = enableMqttClient ? new MqttClientConnector() : null;
        if (this.mqttClient != null) {
            this.mqttClient.setDataMessageListener(this);
        }
        this.cloudClient = enableCloudClient ? new CloudClientConnector() : null;
        if (this.cloudClient != null) {
            this.cloudClient.setDataMessageListener(this);
        }
        this.coapServer = enableCoapServer ? new CoapServerGateway(this) : null;
        boolean enableCoapClient = ConfigUtil.getInstance().getBoolean(
            ConfigConst.GATEWAY_DEVICE, ConfigConst.ENABLE_COAP_CLIENT_KEY);
        this.coapClient = enableCoapClient ? new CoapClientConnector() : null;
        if (this.coapClient != null) {
            this.coapClient.setDataMessageListener(this);
        }
    }

    /**
     * Caches an actuator response and notifies its registered listener.
     *
     * @param resourceName source resource identifier
     * @param data actuator response data
     * @return true when the response is accepted by the listener or no listener is registered
     */
    @Override
    public boolean handleActuatorCommandResponse(ResourceNameEnum resourceName, ActuatorData data)
    {
        if (data == null || data.getName() == null) {
            return false;
        }
        this.responses.put(data.getName(), data);
        LOGGER.info("Received actuator response: " + data);
        IActuatorDataListener listener = this.actuatorListeners.get(data.getName());
        return listener == null || listener.onActuatorDataUpdate(data);
    }

    /**
     * Notifies the actuator command listener and publishes through MQTT when enabled.
     *
     * @param resourceName destination command resource
     * @param data actuator command data
     * @return true when at least one enabled destination accepts the command
     */
    @Override
    public boolean handleActuatorCommandRequest(ResourceNameEnum resourceName, ActuatorData data)
    {
        if (resourceName != ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE
                || data == null || data.isResponseFlagEnabled()) {
            return false;
        }
        boolean accepted = false;
        IActuatorDataListener listener = this.defaultActuatorListener;
        if (listener != null) accepted = listener.onActuatorDataUpdate(data);
        if (this.mqttClient != null) {
            accepted = this.mqttClient.publishMessage(resourceName,
                this.dataUtil.actuatorDataToJson(data), this.qos) || accepted;
        }
        return accepted;
    }

    /**
     * Decodes and dispatches a serialized message for a known CDA resource.
     *
     * @param resourceName resource that identifies the payload type
     * @param msg serialized JSON message
     * @return true when the message is valid and handled
     */
    @Override
    public boolean handleIncomingMessage(ResourceNameEnum resourceName, String msg)
    {
        if (resourceName == null || msg == null || msg.trim().isEmpty()) {
            return false;
        }
        try {
            switch (resourceName) {
                case CDA_SENSOR_MSG_RESOURCE:
                    return handleSensorMessage(resourceName, this.dataUtil.jsonToSensorData(msg));
                case CDA_SYSTEM_PERF_MSG_RESOURCE:
                    return handleSystemPerformanceMessage(resourceName,
                        this.dataUtil.jsonToSystemPerformanceData(msg));
                case CDA_ACTUATOR_RESPONSE_RESOURCE:
                    return handleActuatorCommandResponse(resourceName,
                        this.dataUtil.jsonToActuatorData(msg));
                case CDA_MGMT_STATUS_MSG_RESOURCE:
                case GDA_MGMT_STATUS_CMD_RESOURCE:
                    LOGGER.info("MQTT management message: " + msg);
                    return true;
                default:
                    return false;
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Invalid incoming JSON on " + resourceName, e);
            return false;
        }
    }

    /**
     * Caches a decoded sensor reading.
     *
     * @param resourceName source sensor resource
     * @param data decoded sensor data
     * @return true when the data contains a usable name and is cached
     */
    @Override
    public boolean handleSensorMessage(ResourceNameEnum resourceName, SensorData data)
    {
        if (data == null || data.getName() == null) {
            return false;
        }
        this.sensors.put(data.getName(), data);
        LOGGER.info("Received sensor message: " + data);
        if (this.cloudClient != null) {
            this.cloudClient.sendEdgeDataToCloud(
                ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, data);
        }
        return true;
    }

    /**
     * Caches a decoded system-performance message.
     *
     * @param resourceName source system-performance resource
     * @param data decoded system-performance data
     * @return true when the data contains a usable name and is cached
     */
    @Override
    public boolean handleSystemPerformanceMessage(ResourceNameEnum resourceName,
            SystemPerformanceData data)
    {
        if (data == null || data.getName() == null) {
            return false;
        }
        this.performance.put(data.getName(), data);
        LOGGER.info("Received performance message: " + data);
        if (this.cloudClient != null) {
            this.cloudClient.sendEdgeDataToCloud(
                ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE, data);
        }
        return true;
    }

    /**
     * Registers a named response listener or the default command listener.
     *
     * @param name actuator name, or null to register the default listener
     * @param listener non-null actuator listener
     */
    @Override
    public void setActuatorDataListener(String name, IActuatorDataListener listener)
    {
        if (listener == null) {
            throw new IllegalArgumentException("Actuator listener must be non-null");
        }
        if (name == null) this.defaultActuatorListener = listener;
        else this.actuatorListeners.put(name, listener);
    }

    /**
     * Returns the most recent sensor reading with the supplied name.
     *
     * @param name sensor name
     * @return latest matching reading, or null when unavailable
     */
    public SensorData getLatestSensorData(String name)
    {
        return name == null ? null : this.sensors.get(name);
    }

    /**
     * Returns the most recent performance message with the supplied name.
     *
     * @param name system-performance source name
     * @return latest matching message, or null when unavailable
     */
    public SystemPerformanceData getLatestSystemPerformanceData(String name)
    {
        return name == null ? null : this.performance.get(name);
    }

    /**
     * Returns the most recent actuator response with the supplied name.
     *
     * @param name actuator name
     * @return latest matching response, or null when unavailable
     */
    public ActuatorData getLatestActuatorResponse(String name)
    {
        return name == null ? null : this.responses.get(name);
    }

    /**
     * Returns the configured CoAP client.
     *
     * @return CoAP client, or null when disabled
     */
    public IRequestResponseClient getCoapClient()
    {
        return this.coapClient;
    }

    /** Starts configured MQTT subscriptions and the CoAP server with rollback on failure. */
    public void startManager()
    {
        if (this.started) {
            return;
        }
        if (this.mqttClient != null) {
            if (!this.mqttClient.connectClient()) {
                throw new IllegalStateException("Could not connect GDA to the MQTT broker");
            }
            ResourceNameEnum[] resources = {
                ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
                ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE,
                ResourceNameEnum.CDA_ACTUATOR_RESPONSE_RESOURCE,
                ResourceNameEnum.CDA_MGMT_STATUS_MSG_RESOURCE,
                ResourceNameEnum.GDA_MGMT_STATUS_CMD_RESOURCE
            };
            for (ResourceNameEnum resource : resources) {
                if (!this.mqttClient.subscribeToTopic(resource, this.qos)) {
                    this.mqttClient.disconnectClient();
                    throw new IllegalStateException("Could not subscribe to " + resource);
                }
            }
        }
        if (this.coapServer != null && !this.coapServer.startServer()) {
            if (this.mqttClient != null) this.mqttClient.disconnectClient();
            throw new IllegalStateException("Could not start the GDA CoAP server");
        }
        if (this.cloudClient != null) {
            if (!this.cloudClient.connectClient()
                    || !this.cloudClient.subscribeToCloudEvents(
                        ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE)) {
                this.cloudClient.disconnectClient();
                if (this.coapServer != null) this.coapServer.stopServer();
                if (this.mqttClient != null) this.mqttClient.disconnectClient();
                throw new IllegalStateException(
                    "Could not connect GDA to the cloud MQTT broker");
            }
        }
        this.started = true;
        LOGGER.info("DeviceDataManager started");
    }

    /** Stops CoAP, disconnects MQTT, and releases network resources. */
    public void stopManager()
    {
        try {
            if (this.coapServer != null) this.coapServer.stopServer();
        } finally {
            if (this.cloudClient != null) this.cloudClient.disconnectClient();
            if (this.mqttClient != null) this.mqttClient.disconnectClient();
            this.started = false;
        }
        LOGGER.info("DeviceDataManager stopped");
    }
}
