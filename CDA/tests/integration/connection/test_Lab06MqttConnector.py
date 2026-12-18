"""Exercise the prepared connector against the configured local MQTT broker."""

from threading import Event
import unittest

import programmingtheiot.cda.connection.MqttClientConnector as module

from programmingtheiot.common.ResourceNameEnum import ResourceNameEnum as R
from programmingtheiot.data.ActuatorData import ActuatorData
from programmingtheiot.data.DataUtil import DataUtil

class ConnectorTest(unittest.TestCase):
    """Verify real broker round trips with bounded callback waits."""

    def setUp(self):
        self.connector = module.MqttClientConnector()
        self.addCleanup(self.connector.disconnectClient)
        self.assertTrue(self.connector.connectClient())

    def subscribe(self, resource, callback=None, qos=1):
        ack = Event()
        self.connector.client.on_subscribe = lambda *args: ack.set()
        self.assertTrue(self.connector.subscribeToTopic(resource, callback, qos))
        self.assertTrue(ack.wait(5), "Broker did not acknowledge subscription")

    def test_connection_and_reconnection(self):
        self.assertTrue(self.connector.connectClient())
        self.assertTrue(self.connector.disconnectClient())
        self.assertTrue(self.connector.connectClient())

    def test_all_qos_and_payload_keywords(self):
        for qos in (0, 1, 2):
            with self.subTest(qos=qos):
                received = Event()
                messages = []

                def callback(client, userdata, msg):
                    messages.append(msg.payload.decode())
                    received.set()

                self.subscribe(R.CDA_SENSOR_MSG_RESOURCE, callback, qos)
                message = "lab6-qos-" + str(qos)
                keyword = {"payload": message} if qos == 2 else {"msg": message}
                self.assertTrue(self.connector.publishMessage(
                    R.CDA_SENSOR_MSG_RESOURCE, qos=qos, **keyword))
                self.assertTrue(received.wait(5))
                self.assertEqual(messages, [message])

    def test_generic_listener(self):
        received = Event()
        messages = []

        class Listener:
            def handleIncomingMessage(self, resource, msg):
                messages.append((resource, msg))
                received.set()

        self.connector.setDataMessageListener(Listener())
        self.subscribe(R.CDA_MGMT_STATUS_MSG_RESOURCE)
        self.assertTrue(self.connector.publishMessage(
            R.CDA_MGMT_STATUS_MSG_RESOURCE, "status", 1))
        self.assertTrue(received.wait(5))
        self.assertEqual(messages, [(R.CDA_MGMT_STATUS_MSG_RESOURCE, "status")])

    def test_actuator_json_dispatch(self):
        received = Event()
        commands = []

        class Listener:
            def handleActuatorCommandMessage(self, data):
                commands.append(data)
                received.set()

        self.connector.setDataMessageListener(Listener())
        self.subscribe(R.CDA_ACTUATOR_CMD_RESOURCE)
        data = ActuatorData()
        data.setCommand(7)
        self.assertTrue(self.connector.publishMessage(
            R.CDA_ACTUATOR_CMD_RESOURCE, DataUtil().actuatorDataToJson(data), 1))
        self.assertTrue(received.wait(5))
        self.assertEqual(commands[0].getCommand(), 7)

    def test_unsubscribe_stops_delivery(self):
        received = Event()
        self.subscribe(R.CDA_SENSOR_MSG_RESOURCE,
                       lambda *args: received.set())
        ack = Event()
        self.connector.client.on_unsubscribe = lambda *args: ack.set()
        self.assertTrue(self.connector.unsubscribeFromTopic(R.CDA_SENSOR_MSG_RESOURCE))
        self.assertTrue(ack.wait(5))
        self.assertTrue(self.connector.publishMessage(R.CDA_SENSOR_MSG_RESOURCE, "test", 1))
        self.assertFalse(received.wait(0.5))

    def test_invalid_arguments(self):
        self.assertFalse(self.connector.publishMessage(None, "test"))
        self.assertFalse(self.connector.publishMessage(R.CDA_SENSOR_MSG_RESOURCE, "test", 3))
        self.assertFalse(self.connector.subscribeToTopic(R.CDA_SENSOR_MSG_RESOURCE, callback=42))
        self.assertFalse(self.connector.setDataMessageListener(None))


if __name__ == "__main__":
    unittest.main(verbosity=2)
