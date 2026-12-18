"""MQTT publish/subscribe adapter for the CDA (Paho MQTT 1.6.x)."""

import logging
import ssl
from threading import Event
from uuid import uuid4

import paho.mqtt.client as mqttClient

import programmingtheiot.common.ConfigConst as ConfigConst
from programmingtheiot.common.ConfigUtil import ConfigUtil
from programmingtheiot.common.IDataMessageListener import IDataMessageListener
from programmingtheiot.common.ResourceNameEnum import ResourceNameEnum
from programmingtheiot.cda.connection.IPubSubClient import IPubSubClient
from programmingtheiot.data.DataUtil import DataUtil


class MqttClientConnector(IPubSubClient):
    """Exchange messages with the configured MQTT broker and CDA listener."""

    def __init__(self, clientID: str = None):
        """Load broker settings and create a uniquely identified MQTT client."""
        cfg = ConfigUtil()
        section = ConfigConst.MQTT_GATEWAY_SERVICE
        self.host = cfg.getProperty(section, ConfigConst.HOST_KEY,
                                    ConfigConst.DEFAULT_HOST)
        self.port = cfg.getInteger(section, ConfigConst.PORT_KEY,
                                   ConfigConst.DEFAULT_MQTT_PORT)
        self.keepAlive = cfg.getInteger(section, ConfigConst.KEEP_ALIVE_KEY,
                                        ConfigConst.DEFAULT_KEEP_ALIVE)
        self.defaultQos = cfg.getInteger(section, ConfigConst.DEFAULT_QOS_KEY,
                                         ConfigConst.DEFAULT_QOS)
        self.enableEncryption = cfg.getBoolean(
            section, ConfigConst.ENABLE_CRYPT_KEY)
        self.enableInsecureTLS = cfg.getBoolean(
            section, ConfigConst.ENABLE_INSECURE_TLS_KEY)
        self.pemFileName = cfg.getProperty(section, ConfigConst.CERT_FILE_KEY)
        self.dataMsgListener = None
        self._connectionResult = Event()
        self._subscriptions = {}
        self._topicCallbacks = {}
        self._loopStarted = False
        self.clientID = clientID or "cda-" + uuid4().hex
        self.client = mqttClient.Client(
            client_id=self.clientID,
            clean_session=True,
            protocol=mqttClient.MQTTv311,
        )
        self._configureCallbacks()

    def _configureCallbacks(self):
        """Restore callbacks and retry settings after Paho reinitialization."""
        self.client.on_connect = self.onConnect
        self.client.on_disconnect = self.onDisconnect
        self.client.on_message = self.onMessage
        self.client.on_publish = self.onPublish
        self.client.on_subscribe = self.onSubscribe
        self.client.reconnect_delay_set(min_delay=1, max_delay=30)
        for topic, callback in self._topicCallbacks.items():
            self.client.message_callback_add(topic, callback)

    def connectClient(self) -> bool:
        """Connect and wait up to five seconds for broker acknowledgement."""
        if self.client.is_connected():
            return True
        if self._loopStarted:
            return False
        if self.enableEncryption:
            securePort = ConfigUtil().getInteger(
                ConfigConst.MQTT_GATEWAY_SERVICE,
                ConfigConst.SECURE_PORT_KEY,
                ConfigConst.DEFAULT_MQTT_SECURE_PORT)
            try:
                logging.info("Enabling TLS encryption...")
                if self.enableInsecureTLS:
                    logging.warning(
                        "Insecure TLS enabled; server certificate verification is disabled.")
                    self.client.tls_set(
                        ca_certs=self.pemFileName,
                        tls_version=ssl.PROTOCOL_TLS,
                        cert_reqs=ssl.CERT_NONE)
                    self.client.tls_insecure_set(True)
                else:
                    logging.info(
                        "TLS enabled with CA certificate verification: %s",
                        self.pemFileName)
                    self.client.tls_set(
                        ca_certs=self.pemFileName,
                        tls_version=ssl.PROTOCOL_TLS)
                self.port = securePort
            except Exception:
                logging.exception(
                    "TLS setup failed; using unencrypted MQTT on port %s.",
                    self.port)
        self._connectionResult.clear()
        try:
            result = self.client.connect(self.host, self.port, self.keepAlive)
            if result != mqttClient.MQTT_ERR_SUCCESS:
                return False
            self.client.loop_start()
            self._loopStarted = True
            if (self._connectionResult.wait(5)
                    and self.client.is_connected()):
                return True
        except (OSError, ValueError):
            logging.exception("Could not connect to MQTT broker")
        self.disconnectClient()
        return False

    def disconnectClient(self) -> bool:
        """Disconnect and stop the background network loop."""
        result = self.client.disconnect()
        if self._loopStarted:
            self.client.loop_stop()
            self._loopStarted = False
            # Paho 1.6 loop_start replaces its internal socket pair. Its public
            # reinitialise method closes the old pair before the next start.
            self.client.reinitialise(client_id=self.clientID, clean_session=True)
            self._configureCallbacks()
        self._connectionResult.clear()
        return result in (mqttClient.MQTT_ERR_SUCCESS,
                          mqttClient.MQTT_ERR_NO_CONN)

    def onConnect(self, client, userdata, flags, rc):
        """Subscribe to commands and restore requested topics after connection."""
        if rc == 0:
            actuatorTopic = ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE.value
            client.subscribe(actuatorTopic, self.defaultQos)
            client.message_callback_add(actuatorTopic, self.onActuatorCommandMessage)
            self._subscriptions[actuatorTopic] = self.defaultQos
            self._topicCallbacks[actuatorTopic] = self.onActuatorCommandMessage

            for topic, qos in list(self._subscriptions.items()):
                if topic != actuatorTopic:
                    client.subscribe(topic, qos)
            logging.info("MQTT connected to %s:%s", self.host, self.port)
        else:
            logging.error("MQTT connection rejected: %s", rc)
        self._connectionResult.set()

    def onDisconnect(self, client, userdata, rc):
        """Record disconnection; Paho retries unexpected connection loss."""
        logging.info("MQTT disconnected: %s", rc)

    def onMessage(self, client, userdata, msg):
        """Decode UTF-8 messages and dispatch known resources to the listener."""
        if self.dataMsgListener is None:
            return
        try:
            resource = ResourceNameEnum(msg.topic)
            if resource == ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE:
                self.onActuatorCommandMessage(client, userdata, msg)
            else:
                self.dataMsgListener.handleIncomingMessage(
                    resource, msg.payload.decode("utf-8"))
        except (ValueError, TypeError, AttributeError):
            logging.exception("Could not process MQTT topic %s", msg.topic)

    def onPublish(self, client, userdata, mid):
        """Log completion of a publish operation."""
        logging.debug("MQTT published message %s", mid)

    def onSubscribe(self, client, userdata, mid, granted_qos):
        """Log a subscription acknowledgement or broker rejection."""
        if 128 in granted_qos:
            logging.error("MQTT subscription rejected: %s", mid)
        else:
            logging.debug("MQTT subscription acknowledged: %s", mid)

    def onActuatorCommandMessage(self, client, userdata, msg):
        """Decode actuator JSON and forward the command to the CDA listener."""
        if self.dataMsgListener is None:
            return
        try:
            data = DataUtil().jsonToActuatorData(msg.payload.decode("utf-8"))
            if data is not None:
                self.dataMsgListener.handleActuatorCommandMessage(data)
        except (ValueError, TypeError, AttributeError):
            logging.exception("Invalid MQTT actuator command")

    def publishMessage(self, resource: ResourceNameEnum = None,
                       msg: str = None, qos: int = ConfigConst.DEFAULT_QOS,
                       *, payload: str = None) -> bool:
        """Queue a publication; accept either starter msg or interface payload."""
        if payload is not None:
            if msg is not None:
                return False
            msg = payload
        if (not isinstance(resource, ResourceNameEnum) or msg is None
                or qos not in (0, 1, 2) or not self.client.is_connected()):
            return False
        result = self.client.publish(resource.value, msg, qos=qos)
        return result.rc == mqttClient.MQTT_ERR_SUCCESS

    def subscribeToTopic(self, resource: ResourceNameEnum = None,
                         callback=None,
                         qos: int = ConfigConst.DEFAULT_QOS) -> bool:
        """Request a subscription, optionally with a topic-specific callback."""
        if (not isinstance(resource, ResourceNameEnum)
                or qos not in (0, 1, 2) or not self.client.is_connected()
                or (callback is not None and not callable(callback))):
            return False
        result, _ = self.client.subscribe(resource.value, qos=qos)
        if result != mqttClient.MQTT_ERR_SUCCESS:
            return False
        if callback is not None:
            self.client.message_callback_add(resource.value, callback)
            self._topicCallbacks[resource.value] = callback
        else:
            self.client.message_callback_remove(resource.value)
            self._topicCallbacks.pop(resource.value, None)
        self._subscriptions[resource.value] = qos
        return True

    def unsubscribeFromTopic(self, resource: ResourceNameEnum = None) -> bool:
        """Request removal of a subscription and its custom callback."""
        if (not isinstance(resource, ResourceNameEnum)
                or not self.client.is_connected()):
            return False
        result, _ = self.client.unsubscribe(resource.value)
        if result != mqttClient.MQTT_ERR_SUCCESS:
            return False
        self._subscriptions.pop(resource.value, None)
        self._topicCallbacks.pop(resource.value, None)
        self.client.message_callback_remove(resource.value)
        return True

    def setDataMessageListener(
            self, listener: IDataMessageListener = None) -> bool:
        """Register a non-null listener for received messages."""
        if listener is None:
            return False
        self.dataMsgListener = listener
        return True
