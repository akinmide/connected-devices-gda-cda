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

import programmingtheiot.common.ConfigConst as ConfigConst
from programmingtheiot.common.ConfigUtil import ConfigUtil
from programmingtheiot.common.IDataMessageListener import IDataMessageListener

from programmingtheiot.data.ActuatorData import ActuatorData

from programmingtheiot.cda.sim.HvacActuatorSimTask import HvacActuatorSimTask
from programmingtheiot.cda.sim.HumidifierActuatorSimTask import HumidifierActuatorSimTask

from programmingtheiot.cda.emulated.HumidifierEmulatorTask import HumidifierEmulatorTask
from programmingtheiot.cda.emulated.HvacEmulatorTask import HvacEmulatorTask
from programmingtheiot.cda.emulated.LedDisplayEmulatorTask import LedDisplayEmulatorTask

class ActuatorAdapterManager(object):
    """
    Coordinates configured device tasks and their data-message callbacks.

    """

    def __init__(self):
        """Initialize configured simulation or emulator actuator tasks."""
        self.dataMsgListener = None
        configUtil = ConfigUtil()
        self.useEmulator = configUtil.getBoolean(
            ConfigConst.CONSTRAINED_DEVICE,
            ConfigConst.ENABLE_EMULATOR_KEY)

        if self.useEmulator:
            self.humidifierSimTask = HumidifierEmulatorTask()
            self.hvacSimTask = HvacEmulatorTask()
            self.ledDisplaySimTask = LedDisplayEmulatorTask()
        else:
            self.humidifierSimTask = HumidifierActuatorSimTask()
            self.hvacSimTask = HvacActuatorSimTask()
            self.ledDisplaySimTask = None

    def sendActuatorCommand(self, data: ActuatorData) -> bool:
        """Route an actuator command to the matching actuator task."""
        if data is None:
            return False

        response = None
        if data.getTypeID() == ConfigConst.HUMIDIFIER_ACTUATOR_TYPE:
            response = self.humidifierSimTask.updateActuator(data)
        elif data.getTypeID() == ConfigConst.HVAC_ACTUATOR_TYPE:
            response = self.hvacSimTask.updateActuator(data)
        elif (data.getTypeID() == ConfigConst.LED_DISPLAY_ACTUATOR_TYPE
              and self.ledDisplaySimTask):
            response = self.ledDisplaySimTask.updateActuator(data)
        else:
            logging.warning("Unsupported actuator type: %s", data.getTypeID())
            return False

        if response and self.dataMsgListener:
            self.dataMsgListener.handleActuatorCommandResponse(response)

        return response is not None

    def setDataMessageListener(self, listener: IDataMessageListener) -> bool:
        """Register the listener that receives actuator responses."""
        if listener:
            self.dataMsgListener = listener
            return True
        return False
