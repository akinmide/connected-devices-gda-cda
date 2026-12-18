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
import random

import programmingtheiot.common.ConfigConst as ConfigConst

from programmingtheiot.data.ActuatorData import ActuatorData

class BaseActuatorSimTask():
    """
    Shell representation of class for student implementation.
    
    """

    def __init__(self, name: str = ConfigConst.NOT_SET, typeID: int = ConfigConst.DEFAULT_ACTUATOR_TYPE, simpleName: str = "Actuator"):
        self.name = name
        self.typeID = typeID
        self.simpleName = simpleName
        self.latestActuatorResponse = None
        
    def getLatestActuatorResponse(self) -> ActuatorData:
        """
        This can return the current ActuatorData response instance or a copy.
        """
        return self.latestActuatorResponse
    
    def getSimpleName(self) -> str:
        return self.simpleName
    
    def updateActuator(self, data: ActuatorData) -> bool:
        """
        NOTE: If 'data' is valid, the actuator-specific work can be delegated
        as follows:
         - if command is ON: call self._activateActuator()
         - if command is OFF: call self._deactivateActuator()
        
        Both of these methods will have a generic implementation (logging only) within
        this base class, although the sub-class may override if preferable.
        """
        if data is None or data.getTypeID() != self.typeID:
            logging.warning("Ignoring invalid actuator data for %s.", self.simpleName)
            return None

        if data.getCommand() == ConfigConst.COMMAND_ON:
            self._activateActuator(data.getValue(), data.getStateData())
        elif data.getCommand() == ConfigConst.COMMAND_OFF:
            self._deactivateActuator(data.getValue(), data.getStateData())
        else:
            logging.warning("Ignoring unsupported actuator command: %s", data.getCommand())
            return None

        data.setAsResponse()
        self.latestActuatorResponse = data
        return self.latestActuatorResponse
        
    def _activateActuator(self, val: float = ConfigConst.DEFAULT_VAL, stateData: str = None) -> int:
        """
        Implement basic logging. Actuator-specific functionality should be implemented by sub-class.
        
        @param val The actuation activation value to process.
        @param stateData The string state data to use in processing the command.
        """
        logging.info("Activating %s with value=%s and state=%s", self.simpleName, val, stateData)
        return ConfigConst.COMMAND_ON
        
    def _deactivateActuator(self, val: float = ConfigConst.DEFAULT_VAL, stateData: str = None) -> int:
        """
        Implement basic logging. Actuator-specific functionality should be implemented by sub-class.
        
        @param val The actuation activation value to process.
        @param stateData The string state data to use in processing the command.
        """
        pass
        logging.info("Deactivating %s with value=%s and state=%s", self.simpleName, val, stateData)
        return ConfigConst.COMMAND_OFF
