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

from time import sleep

import programmingtheiot.common.ConfigConst as ConfigConst

from programmingtheiot.common.ConfigUtil import ConfigUtil
from programmingtheiot.cda.sim.BaseActuatorSimTask import BaseActuatorSimTask

from pisense import SenseHAT

class HumidifierEmulatorTask(BaseActuatorSimTask):
    """
    Sense HAT emulator task for collecting or displaying device data.

    """

    def __init__(self):
        """Initialize the Sense HAT actuator emulator task."""
        super().__init__(
            name=ConfigConst.HUMIDIFIER_ACTUATOR_NAME,
            typeID=ConfigConst.HUMIDIFIER_ACTUATOR_TYPE,
            simpleName=ConfigConst.HUMIDIFIER_ACTUATOR_NAME)
        self.senseHat = SenseHAT(emulate=True)

    def _activateActuator(
            self, val: float = ConfigConst.DEFAULT_VAL,
            stateData: str = None) -> int:
        """Activate the actuator and display its state on the LED matrix."""
        result = super()._activateActuator(val, stateData)
        message = stateData if stateData else f"Humidifier ON: {val}"
        self.senseHat.screen.scroll_text(str(message))
        return result

    def _deactivateActuator(
            self, val: float = ConfigConst.DEFAULT_VAL,
            stateData: str = None) -> int:
        """Deactivate the actuator and clear the LED matrix."""
        self.senseHat.screen.clear()
        return super()._deactivateActuator(val, stateData)
