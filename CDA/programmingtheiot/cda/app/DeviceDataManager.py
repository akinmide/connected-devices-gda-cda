"""Coordinate local device tasks and JSON message exchange over MQTT."""

import logging

import programmingtheiot.common.ConfigConst as ConfigConst
from programmingtheiot.common.ConfigUtil import ConfigUtil
from programmingtheiot.cda.connection.MqttClientConnector import MqttClientConnector
from programmingtheiot.cda.system.ActuatorAdapterManager import ActuatorAdapterManager
from programmingtheiot.cda.system.SensorAdapterManager import SensorAdapterManager
from programmingtheiot.cda.system.SystemPerformanceManager import SystemPerformanceManager
from programmingtheiot.common.IDataMessageListener import IDataMessageListener
from programmingtheiot.common.ISystemPerformanceDataListener import ISystemPerformanceDataListener
from programmingtheiot.common.ITelemetryDataListener import ITelemetryDataListener
from programmingtheiot.common.ResourceNameEnum import ResourceNameEnum
from programmingtheiot.data.ActuatorData import ActuatorData
from programmingtheiot.data.DataUtil import DataUtil
from programmingtheiot.data.SensorData import SensorData
from programmingtheiot.data.SystemPerformanceData import SystemPerformanceData


class DeviceDataManager(IDataMessageListener):
    """Cache device data, route commands, and publish configured MQTT traffic."""

    def __init__(self):
        """Initialize local managers and the optional MQTT connector."""
        self.actuatorDataCache = {}
        self.sensorDataCache = {}
        self.systemPerformanceDataCache = {}
        self.systemPerformanceDataListener = None
        self.telemetryDataListeners = {}
        self.dataUtil = DataUtil()
        cfg = ConfigUtil()
        self.enableMqttClient = cfg.getBoolean(
            ConfigConst.CONSTRAINED_DEVICE, "enableMqttClient")
        self.defaultQos = cfg.getInteger(
            ConfigConst.MQTT_GATEWAY_SERVICE,
            ConfigConst.DEFAULT_QOS_KEY, ConfigConst.DEFAULT_QOS)
        self.handleTempChangeOnDevice = cfg.getBoolean(
            ConfigConst.CONSTRAINED_DEVICE,
            ConfigConst.HANDLE_TEMP_CHANGE_ON_DEVICE_KEY,
            False)
        self.triggerHvacTempFloor = cfg.getFloat(
            ConfigConst.CONSTRAINED_DEVICE,
            ConfigConst.TRIGGER_HVAC_TEMP_FLOOR_KEY,
            18.0)
        self.triggerHvacTempCeiling = cfg.getFloat(
            ConfigConst.CONSTRAINED_DEVICE,
            ConfigConst.TRIGGER_HVAC_TEMP_CEILING_KEY,
            20.0)
        self.mqttClient = None
        if self.enableMqttClient:
            self.mqttClient = MqttClientConnector()
            self.mqttClient.setDataMessageListener(self)

        self.actuatorAdapterMgr = ActuatorAdapterManager()
        self.sensorAdapterMgr = SensorAdapterManager()
        self.sysPerfMgr = SystemPerformanceManager()
        self.actuatorAdapterMgr.setDataMessageListener(self)
        self.sensorAdapterMgr.setDataMessageListener(self)
        self.sysPerfMgr.setDataMessageListener(self)

    def getLatestActuatorDataResponseFromCache(self, name: str = None) -> ActuatorData:
        """Return the cached actuator response for the given name."""
        return self.actuatorDataCache.get(name)

    def getLatestSensorDataFromCache(self, name: str = None) -> SensorData:
        """Return the cached sensor data for the given name."""
        return self.sensorDataCache.get(name)

    def getLatestSystemPerformanceDataFromCache(
            self, name: str = None) -> SystemPerformanceData:
        """Return the cached system-performance data for the given name."""
        return self.systemPerformanceDataCache.get(name)

    def handleActuatorCommandMessage(self, data: ActuatorData) -> ActuatorData:
        """Process an actuator command and return its actuator response."""
        if data:
            logging.info("Processing actuator command message.")
            return self.actuatorAdapterMgr.sendActuatorCommand(data)

        logging.warning("Received invalid ActuatorData command message. Ignoring.")
        return None

    def handleActuatorCommandResponse(self, data: ActuatorData) -> bool:
        """Cache an actuator response and publish it as JSON when enabled."""
        if data is None:
            return False
        self.actuatorDataCache[data.getName()] = data
        self._handleUpstreamTransmission(
            ResourceNameEnum.CDA_ACTUATOR_RESPONSE_RESOURCE,
            self.dataUtil.actuatorDataToJson(data))
        return True

    def handleIncomingMessage(
            self, resourceEnum: ResourceNameEnum, msg: str) -> bool:
        """Decode actuator commands or analyze other known resource messages."""
        if not msg or not isinstance(resourceEnum, ResourceNameEnum):
            return False
        if resourceEnum == ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE:
            try:
                data = self.dataUtil.jsonToActuatorData(msg)
                return self.handleActuatorCommandMessage(data)
            except (ValueError, TypeError, AttributeError):
                logging.exception("Invalid incoming actuator JSON")
                return False
        self._handleIncomingDataAnalysis(msg)
        return True

    def handleSensorMessage(self, data: SensorData) -> bool:
        """Cache sensor data and publish a JSON sensor message when enabled."""
        if data is None:
            return False
        self.sensorDataCache[data.getName()] = data
        self._handleSensorDataAnalysis(data)
        self._handleUpstreamTransmission(
            ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE,
            self.dataUtil.sensorDataToJson(data))
        return True

    def handleSystemPerformanceMessage(
            self, data: SystemPerformanceData) -> bool:
        """Cache utilization data and publish it as JSON when enabled."""
        if data is None:
            return False
        self.systemPerformanceDataCache[data.getName()] = data
        self._handleUpstreamTransmission(
            ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE,
            self.dataUtil.systemPerformanceDataToJson(data))
        return True

    def setSystemPerformanceDataListener(
            self, listener: ISystemPerformanceDataListener = None):
        """Set the system-performance data listener."""
        self.systemPerformanceDataListener = listener
        return listener is not None

    def setTelemetryDataListener(
            self, name: str = None,
            listener: ITelemetryDataListener = None):
        """Register a telemetry listener under the given name."""
        if name and listener:
            self.telemetryDataListeners[name] = listener
            return True
        return False

    def startManager(self):
        """Connect and subscribe before starting scheduled telemetry tasks."""
        logging.info("Starting DeviceDataManager...")
        if self.mqttClient is not None:
            if not self.mqttClient.connectClient():
                logging.error("MQTT connection failed; telemetry was not started")
                return False
            if not self.mqttClient.subscribeToTopic(
                    resource=ResourceNameEnum.CDA_MGMT_STATUS_CMD_RESOURCE,
                    qos=self.defaultQos):
                self.mqttClient.disconnectClient()
                logging.error(
                    "Could not subscribe to %s",
                    ResourceNameEnum.CDA_MGMT_STATUS_CMD_RESOURCE.value)
                return False
        try:
            self.sensorAdapterMgr.startManager()
            self.sysPerfMgr.startManager()
        except Exception:
            self.stopManager()
            raise
        return True

    def stopManager(self):
        """Stop telemetry production before disconnecting the MQTT client."""
        logging.info("Stopping DeviceDataManager...")
        try:
            self.sensorAdapterMgr.stopManager()
        finally:
            try:
                self.sysPerfMgr.stopManager()
            finally:
                if self.mqttClient is not None:
                    self.mqttClient.disconnectClient()

    def _handleIncomingDataAnalysis(self, msg: str):
        """Log incoming string-based management data for analysis."""
        logging.debug("Analyzing incoming data: %s", msg)

    def _handleSensorDataAnalysis(self, data: SensorData):
        """Analyze temperature telemetry and immediately control the HVAC."""
        if not data:
            return

        logging.debug("Analyzing sensor data: %s", data)

        if (not self.handleTempChangeOnDevice or
                data.getTypeID() != ConfigConst.TEMP_SENSOR_TYPE):
            return

        command = None
        if data.getValue() > self.triggerHvacTempCeiling:
            command = 1
            logging.info(
                "Temperature %.2f is above ceiling %.2f; activating HVAC.",
                data.getValue(), self.triggerHvacTempCeiling)
        elif data.getValue() < self.triggerHvacTempFloor:
            command = 0
            logging.info(
                "Temperature %.2f is below floor %.2f; deactivating HVAC.",
                data.getValue(), self.triggerHvacTempFloor)

        if command is not None:
            actuatorData = ActuatorData()
            actuatorData.setName(ConfigConst.HVAC_ACTUATOR_NAME)
            actuatorData.setTypeID(ConfigConst.HVAC_ACTUATOR_TYPE)
            actuatorData.setCommand(command)
            actuatorData.setValue(data.getValue())
            self.handleActuatorCommandMessage(actuatorData)

    def _handleUpstreamTransmission(
            self, resourceName: ResourceNameEnum, msg: str) -> bool:
        """Publish JSON to MQTT, or process locally when MQTT is disabled."""
        if self.mqttClient is None:
            logging.debug("MQTT disabled; local data on %s", resourceName.value)
            return True
        accepted = self.mqttClient.publishMessage(
            resource=resourceName, msg=msg, qos=self.defaultQos)
        if not accepted:
            logging.warning("MQTT publish was not queued: %s", resourceName.value)
        return accepted
