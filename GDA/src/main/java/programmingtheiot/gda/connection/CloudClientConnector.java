/**
 * This class is part of the Programming the Internet of Things project.
 */
package programmingtheiot.gda.connection;

import java.util.logging.Logger;

import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.ConfigUtil;
import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.DataUtil;
import programmingtheiot.data.SensorData;
import programmingtheiot.data.SystemPerformanceData;

/**
 * Provides cloud-facing publish and subscribe operations through a dedicated
 * MQTT connector configured with the Cloud.GatewayService settings.
 */
public class CloudClientConnector implements ICloudClient, IConnectionListener
{
    private static final Logger LOGGER =
        Logger.getLogger(CloudClientConnector.class.getName());

    private final MqttClientConnector mqttClient;
    private final int defaultQos;
    private IDataMessageListener dataMsgListener;

    /** Construct the cloud connector from the cloud MQTT configuration section. */
    public CloudClientConnector()
    {
        ConfigUtil cfg = ConfigUtil.getInstance();
        this.defaultQos = cfg.getInteger(
            ConfigConst.CLOUD_GATEWAY_SERVICE,
            ConfigConst.DEFAULT_QOS_KEY,
            ConfigConst.DEFAULT_QOS);
        this.mqttClient = new MqttClientConnector(ConfigConst.CLOUD_GATEWAY_SERVICE);
        this.mqttClient.setConnectionListener(this);
    }

    /** Connect the dedicated cloud MQTT client. */
    @Override
    public boolean connectClient()
    {
        return this.mqttClient.connectClient();
    }

    /** Disconnect the dedicated cloud MQTT client. */
    @Override
    public boolean disconnectClient()
    {
        return this.mqttClient.disconnectClient();
    }

    /** Register the recipient for cloud messages. */
    @Override
    public boolean setDataMessageListener(IDataMessageListener listener)
    {
        if (listener == null) {
            return false;
        }

        this.dataMsgListener = listener;
        return this.mqttClient.setDataMessageListener(listener);
    }

    /** Serialize sensor data and publish it to its mapped cloud resource. */
    @Override
    public boolean sendEdgeDataToCloud(ResourceNameEnum resource, SensorData data)
    {
        if (resource == null || data == null) {
            return false;
        }

        String payload = DataUtil.getInstance().sensorDataToJson(data);
        return payload != null
            && this.mqttClient.publishMessage(resource, payload, this.defaultQos);
    }

    /** Serialize performance data and publish it to its mapped cloud resource. */
    @Override
    public boolean sendEdgeDataToCloud(
        ResourceNameEnum resource, SystemPerformanceData data)
    {
        if (resource == null || data == null) {
            return false;
        }

        String payload = DataUtil.getInstance().systemPerformanceDataToJson(data);
        return payload != null
            && this.mqttClient.publishMessage(resource, payload, this.defaultQos);
    }

    /** Subscribe to a cloud event resource using the configured default QoS. */
    @Override
    public boolean subscribeToCloudEvents(ResourceNameEnum resource)
    {
        return resource != null
            && this.mqttClient.subscribeToTopic(resource, this.defaultQos);
    }

    /** Remove the subscription for a cloud event resource. */
    @Override
    public boolean unsubscribeFromCloudEvents(ResourceNameEnum resource)
    {
        return resource != null && this.mqttClient.unsubscribeFromTopic(resource);
    }

    /** Record that the underlying MQTT client is connected. */
    @Override
    public void onConnect()
    {
        LOGGER.info("Cloud MQTT client connected.");
    }

    /** Record that the underlying MQTT client is disconnected. */
    @Override
    public void onDisconnect()
    {
        LOGGER.info("Cloud MQTT client disconnected.");
    }
}
