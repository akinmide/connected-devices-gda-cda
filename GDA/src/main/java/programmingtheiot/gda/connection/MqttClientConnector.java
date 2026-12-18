/* Part of the Programming the Internet of Things project; see repository LICENSE. */
package programmingtheiot.gda.connection;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.ConfigUtil;
import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;

/** Exchanges UTF-8 MQTT messages with the configured local gateway broker. */
public class MqttClientConnector implements IPubSubClient, MqttCallbackExtended
{
    private static final Logger LOGGER =
        Logger.getLogger(MqttClientConnector.class.getName());

    private final Map<ResourceNameEnum, Integer> subscriptions = new ConcurrentHashMap<>();
    private final String clientId = MqttClient.generateClientId();
    private final String serverUri;
    private final MqttConnectOptions options;
    private volatile MqttClient client;
    private volatile IDataMessageListener dataListener;
    private volatile IConnectionListener connectionListener;

    /** Create a connector using the default local MQTT configuration section. */
    public MqttClientConnector()
    {
        this(ConfigConst.MQTT_GATEWAY_SERVICE);
    }

    /**
     * Create a connector using the supplied MQTT configuration section.
     *
     * @param configSection The PiotConfig section containing the broker settings.
     */
    public MqttClientConnector(String configSection)
    {
        ConfigUtil cfg = ConfigUtil.getInstance();
        String section = (configSection == null || configSection.isBlank())
                ? ConfigConst.MQTT_GATEWAY_SERVICE : configSection;
        String host = cfg.getProperty(section, "host", ConfigConst.DEFAULT_HOST);
        int port = cfg.getInteger(section, "port", ConfigConst.DEFAULT_MQTT_PORT);
        this.serverUri = "tcp://" + host + ":" + port;
        this.options = new MqttConnectOptions();
        this.options.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1_1);
        this.options.setCleanSession(true);
        this.options.setAutomaticReconnect(true);
        this.options.setConnectionTimeout(5);
        this.options.setKeepAliveInterval(cfg.getInteger(section, "keepAlive", 60));
    }

    /** Connect to the broker; return false when already connected or on failure. */
    @Override
    public boolean connectClient()
    {
        if (isConnected()) {
            return false;
        }
        try {
            if (this.client == null) {
                this.client = new MqttClient(this.serverUri, this.clientId, new MemoryPersistence());
                this.client.setCallback(this);
                this.client.setTimeToWait(5000);
            }
            this.client.connect(this.options);
            restoreSubscriptions();
            return isConnected();
        } catch (MqttException e) {
            LOGGER.log(Level.WARNING, "MQTT connection failed", e);
            releaseClient();
            return false;
        }
    }

    /** Disconnect and close client resources; return false when not connected. */
    @Override
    public boolean disconnectClient()
    {
        boolean connected = isConnected();
        try {
            if (connected) {
                this.client.disconnect(1000);
            }
            releaseClient();
            if (connected && this.connectionListener != null) {
                this.connectionListener.onDisconnect();
            }
            return connected;
        } catch (MqttException e) {
            LOGGER.log(Level.WARNING, "MQTT disconnection failed", e);
            return false;
        }
    }

    /** Return the broker connection state reported by Paho. */
    public boolean isConnected()
    {
        MqttClient current = this.client;
        return current != null && current.isConnected();
    }

    /** Publish a UTF-8 payload at QoS 0, 1, or 2; do not retain the message. */
    @Override
    public boolean publishMessage(ResourceNameEnum topicName, String msg, int qos)
    {
        if (topicName == null || msg == null || !validQos(qos) || !isConnected()) {
            return false;
        }
        try {
            this.client.publish(topicName.getResourceName(),
                msg.getBytes(StandardCharsets.UTF_8), qos, false);
            return true;
        } catch (MqttException e) {
            LOGGER.log(Level.WARNING, "MQTT publication failed", e);
            return false;
        }
    }

    /** Subscribe to a known resource and remember it for reconnection. */
    @Override
    public boolean subscribeToTopic(ResourceNameEnum topicName, int qos)
    {
        if (topicName == null || !validQos(qos) || !isConnected()) {
            return false;
        }
        try {
            this.client.subscribe(topicName.getResourceName(), qos);
            this.subscriptions.put(topicName, qos);
            return true;
        } catch (MqttException e) {
            LOGGER.log(Level.WARNING, "MQTT subscription failed", e);
            return false;
        }
    }

    /** Unsubscribe from a resource and remove its reconnection subscription. */
    @Override
    public boolean unsubscribeFromTopic(ResourceNameEnum topicName)
    {
        if (topicName == null || !isConnected()) {
            return false;
        }
        try {
            this.client.unsubscribe(topicName.getResourceName());
            this.subscriptions.remove(topicName);
            return true;
        } catch (MqttException e) {
            LOGGER.log(Level.WARNING, "MQTT unsubscribe failed", e);
            return false;
        }
    }

    /** Register a non-null connection-state listener. */
    @Override
    public boolean setConnectionListener(IConnectionListener listener)
    {
        if (listener == null) {
            return false;
        }
        this.connectionListener = listener;
        return true;
    }

    /** Register a non-null listener for incoming resource messages. */
    @Override
    public boolean setDataMessageListener(IDataMessageListener listener)
    {
        if (listener == null) {
            return false;
        }
        this.dataListener = listener;
        return true;
    }

    /** Restore subscriptions after automatic reconnection and notify the listener. */
    @Override
    public void connectComplete(boolean reconnect, String serverURI)
    {
        LOGGER.info("MQTT connected: " + serverURI + "; reconnect=" + reconnect);
        if (reconnect) {
            try {
                restoreSubscriptions();
            } catch (MqttException e) {
                LOGGER.log(Level.WARNING, "Could not restore MQTT subscriptions", e);
            }
        }
        if (this.connectionListener != null) {
            this.connectionListener.onConnect();
        }
    }

    /** Report unexpected connection loss; Paho performs automatic reconnection. */
    @Override
    public void connectionLost(Throwable cause)
    {
        LOGGER.log(Level.WARNING, "MQTT connection lost", cause);
        if (this.connectionListener != null) {
            this.connectionListener.onDisconnect();
        }
    }

    /** Log completion of a published message at its requested QoS. */
    @Override
    public void deliveryComplete(IMqttDeliveryToken token)
    {
        LOGGER.fine("MQTT delivery completed: " + token.getMessageId());
    }

    /** Map the received topic to a resource and forward its UTF-8 payload. */
    @Override
    public void messageArrived(String topic, MqttMessage msg)
    {
        ResourceNameEnum resource = ResourceNameEnum.getEnumFromValue(topic);
        if (resource == null || msg == null) {
            LOGGER.warning("Ignoring unknown or empty MQTT message on " + topic);
            return;
        }
        String payload = new String(msg.getPayload(), StandardCharsets.UTF_8);
        LOGGER.fine("MQTT received: " + topic);
        if (this.dataListener != null) {
            try {
                this.dataListener.handleIncomingMessage(resource, payload);
            } catch (RuntimeException e) {
                LOGGER.log(Level.WARNING, "MQTT listener rejected message on " + topic, e);
            }
        }
    }

    /** Re-establish subscriptions after a clean-session connection. */
    private void restoreSubscriptions() throws MqttException
    {
        for (Map.Entry<ResourceNameEnum, Integer> entry : this.subscriptions.entrySet()) {
            this.client.subscribe(entry.getKey().getResourceName(), entry.getValue());
        }
    }

    /** Release Paho resources after disconnection or connection failure. */
    private void releaseClient()
    {
        MqttClient current = this.client;
        if (current != null) {
            try {
                current.close();
                this.client = null;
            } catch (MqttException e) {
                LOGGER.log(Level.WARNING, "Could not close MQTT client", e);
            }
        }
    }

    /** Return whether the value is an MQTT QoS level. */
    private boolean validQos(int qos)
    {
        return qos >= 0 && qos <= 2;
    }
}
