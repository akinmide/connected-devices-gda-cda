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

from programmingtheiot.data.SensorData import SensorData

class BaseSensorSimTask():
    """
    Shell representation of class for student implementation.
    
    """

    DEFAULT_MIN_VAL = 0.0
    DEFAULT_MAX_VAL = 1000.0
    
    def __init__(self, name = ConfigConst.NOT_SET, typeID: int = ConfigConst.DEFAULT_SENSOR_TYPE, dataSet = None, minVal: float = DEFAULT_MIN_VAL, maxVal: float = DEFAULT_MAX_VAL):
        self.name = name
        self.typeID = typeID
        self.dataSet = dataSet
        self.dataSetIndex = 0
        self.minVal = minVal
        self.maxVal = maxVal
        self.latestSensorData = None
    
    def generateTelemetry(self) -> SensorData:
        """
        Implement basic logging and SensorData creation. Sensor-specific functionality
        should be implemented by sub-class.
        
        A local reference to SensorData can be contained in this base class.
        """
        if self.dataSet is not None and self.dataSet.getDataEntryCount() > 0:
            count = self.dataSet.getDataEntryCount()
            value = self.dataSet.getDataEntry(self.dataSetIndex)
            self.dataSetIndex = (self.dataSetIndex + 1) % count
        else:
            value = random.uniform(self.minVal, self.maxVal)

        self.latestSensorData = SensorData(name=self.name, typeID=self.typeID)
        self.latestSensorData.setValue(value)
        logging.debug("Generated sensor data: %s", self.latestSensorData)
        return self.latestSensorData
    
    def getTelemetryValue(self) -> float:
        """
        If a local reference to SensorData is not None, simply return its current value.
        If SensorData hasn't yet been created, call self.generateTelemetry(), then return
        its current value.
        """
        if self.latestSensorData is None:
            self.generateTelemetry()
        return self.latestSensorData.getValue()
    
    def getLatestTelemetry(self) -> SensorData:
        """
        This can return the current SensorData instance or a copy.
        """
        return self.latestSensorData
    
    def getName(self) -> str:
        return self.name
    
    def getTypeID(self) -> int:
        return self.typeID
    