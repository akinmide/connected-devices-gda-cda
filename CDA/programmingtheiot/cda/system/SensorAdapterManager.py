#####
#
# This class is part of the Programming the Internet of Things
# project, and is available via the MIT License, which can be
# found in the LICENSE file at the top level of this repository.
#
# You may find it more helpful to your design to adjust the
# functionality, constants and interfaces (if there are any)
# provided within in order to meet the needs of your specific
# Programming the Internet of Things project.
#

import logging

from importlib import import_module

from apscheduler.schedulers.background import BackgroundScheduler

import programmingtheiot.common.ConfigConst as ConfigConst

from programmingtheiot.common.ConfigUtil import ConfigUtil
from programmingtheiot.common.IDataMessageListener import IDataMessageListener

from programmingtheiot.cda.sim.SensorDataGenerator import SensorDataGenerator
from programmingtheiot.cda.sim.HumiditySensorSimTask import HumiditySensorSimTask
from programmingtheiot.cda.sim.TemperatureSensorSimTask import TemperatureSensorSimTask
from programmingtheiot.cda.sim.PressureSensorSimTask import PressureSensorSimTask

from programmingtheiot.cda.emulated.HumiditySensorEmulatorTask import HumiditySensorEmulatorTask
from programmingtheiot.cda.emulated.PressureSensorEmulatorTask import PressureSensorEmulatorTask
from programmingtheiot.cda.emulated.TemperatureSensorEmulatorTask import TemperatureSensorEmulatorTask

class SensorAdapterManager(object):
    """
    Coordinates configured device tasks and their data-message callbacks.

    """

    def __init__(self):
        """Initialize configuration, sensor tasks, and the telemetry scheduler."""
        configUtil = ConfigUtil()
        self.pollRate = configUtil.getInteger(
            section=ConfigConst.CONSTRAINED_DEVICE,
            key=ConfigConst.POLL_CYCLES_KEY,
            defaultVal=ConfigConst.DEFAULT_POLL_CYCLES
        )
        if self.pollRate <= 0:
            self.pollRate = ConfigConst.DEFAULT_POLL_CYCLES

        self.dataMsgListener = None
        self.scheduler = BackgroundScheduler()
        self.scheduler.add_job(
            self.handleTelemetry,
            "interval",
            seconds=self.pollRate,
            max_instances=2,
            coalesce=True,
            misfire_grace_time=15
        )

        self.useEmulator = configUtil.getBoolean(
            ConfigConst.CONSTRAINED_DEVICE,
            ConfigConst.ENABLE_EMULATOR_KEY)

        if self.useEmulator:
            self.humiditySimTask = HumiditySensorEmulatorTask()
            self.pressureSimTask = PressureSensorEmulatorTask()
            self.temperatureSimTask = TemperatureSensorEmulatorTask()
        else:
            self.humiditySimTask = HumiditySensorSimTask()
            self.pressureSimTask = PressureSensorSimTask()
            self.temperatureSimTask = TemperatureSensorSimTask()

    def handleTelemetry(self):
        """Generate telemetry and forward it to the registered listener."""
        sensorTasks = (self.humiditySimTask, self.pressureSimTask, self.temperatureSimTask)
        for task in sensorTasks:
            sensorData = task.generateTelemetry()
            logging.debug("Generated sensor data: %s", sensorData)
            if self.dataMsgListener:
                self.dataMsgListener.handleSensorMessage(sensorData)

    def setDataMessageListener(self, listener: IDataMessageListener) -> bool:
        """Register the listener that receives sensor messages."""
        if listener:
            self.dataMsgListener = listener
            return True
        return False

    def startManager(self):
        """Start scheduled sensor telemetry collection."""
        logging.info("Starting SensorAdapterManager...")
        if not self.scheduler.running:
            self.scheduler.start()
            logging.info("Started SensorAdapterManager.")
        else:
            logging.warning("SensorAdapterManager scheduler already started. Ignoring.")

    def stopManager(self):
        """Stop scheduled sensor telemetry collection."""
        logging.info("Stopping SensorAdapterManager...")
        if self.scheduler.running:
            self.scheduler.shutdown()
            logging.info("Stopped SensorAdapterManager.")
        else:
            logging.warning("SensorAdapterManager scheduler already stopped. Ignoring.")
