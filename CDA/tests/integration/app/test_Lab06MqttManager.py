"""Assert scheduled telemetry and command responses through local Mosquitto."""

import json
from threading import Event
import unittest
from unittest.mock import patch

import programmingtheiot.cda.app.DeviceDataManager as module

from programmingtheiot.cda.connection.MqttClientConnector import MqttClientConnector
from programmingtheiot.common.ConfigUtil import ConfigUtil
import programmingtheiot.common.ConfigConst as C
from programmingtheiot.common.ResourceNameEnum import ResourceNameEnum as R
from programmingtheiot.data.ActuatorData import ActuatorData
from programmingtheiot.data.DataUtil import DataUtil

class ManagerTest(unittest.TestCase):
    """Verify actual message delivery rather than just absence of exceptions."""

    def test_scheduled_telemetry_and_actuator_response(self):
        observer = MqttClientConnector()
        self.addCleanup(observer.disconnectClient)
        self.assertTrue(observer.connectClient())
        events = {r: Event() for r in (
            R.CDA_SENSOR_MSG_RESOURCE, R.CDA_SYSTEM_PERF_MSG_RESOURCE,
            R.CDA_ACTUATOR_RESPONSE_RESOURCE)}
        messages = {}

        def receive(client, userdata, message):
            resource = R(message.topic)
            messages[resource] = json.loads(message.payload)
            events[resource].set()

        for resource in events:
            ack = Event()
            observer.client.on_subscribe = lambda *args: ack.set()
            self.assertTrue(observer.subscribeToTopic(resource, receive, 1))
            self.assertTrue(ack.wait(5))

        manager = module.DeviceDataManager()
        self.addCleanup(manager.stopManager)
        self.assertTrue(manager.startManager())
        self.assertTrue(events[R.CDA_SENSOR_MSG_RESOURCE].wait(12),
                        "Scheduled sensor JSON did not reach broker observer")
        self.assertTrue(events[R.CDA_SYSTEM_PERF_MSG_RESOURCE].wait(12),
                        "Scheduled performance JSON did not reach observer")
        self.assertIn("value", messages[R.CDA_SENSOR_MSG_RESOURCE])
        self.assertIn("cpuUtil", messages[R.CDA_SYSTEM_PERF_MSG_RESOURCE])

        command = ActuatorData()
        command.setName("Lab6-HVAC")
        command.setTypeID(C.HVAC_ACTUATOR_TYPE)
        command.setCommand(C.COMMAND_ON)
        command.setValue(22.5)
        self.assertTrue(observer.publishMessage(
            R.CDA_ACTUATOR_CMD_RESOURCE,
            DataUtil().actuatorDataToJson(command), 1))
        self.assertTrue(events[R.CDA_ACTUATOR_RESPONSE_RESOURCE].wait(5),
                        "Actuator command did not produce MQTT response")
        response = messages[R.CDA_ACTUATOR_RESPONSE_RESOURCE]
        self.assertEqual(response["name"], "Lab6-HVAC")
        self.assertEqual(response["value"], 22.5)
        self.assertTrue(response["isResponse"])

    def test_mqtt_disabled_does_not_create_connector(self):
        original = ConfigUtil.getBoolean

        def settings(cfg, section, key, *args, **kwargs):
            if section == C.CONSTRAINED_DEVICE and key == "enableMqttClient":
                return False
            return original(cfg, section, key, *args, **kwargs)

        with patch.object(ConfigUtil, "getBoolean", settings):
            with patch.object(module, "MqttClientConnector") as constructor:
                manager = module.DeviceDataManager()
                self.assertIsNone(manager.mqttClient)
                constructor.assert_not_called()


if __name__ == "__main__":
    unittest.main(verbosity=2)
