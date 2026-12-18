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

from apscheduler.schedulers.background import BackgroundScheduler

import programmingtheiot.common.ConfigConst as ConfigConst

from programmingtheiot.common.ConfigUtil import ConfigUtil
from programmingtheiot.common.IDataMessageListener import IDataMessageListener

from programmingtheiot.cda.system.SystemCpuUtilTask import SystemCpuUtilTask
from programmingtheiot.cda.system.SystemMemUtilTask import SystemMemUtilTask

from programmingtheiot.data.SystemPerformanceData import SystemPerformanceData

class SystemPerformanceManager(object):
	"""
	Collects and publishes structured system-performance telemetry.

	"""

	def __init__(self):
		"""Initialize the polling configuration, scheduler, and utility tasks."""
		configUtil = ConfigUtil()

		self.pollRate = configUtil.getInteger(
			section=ConfigConst.CONSTRAINED_DEVICE,
			key=ConfigConst.POLL_CYCLES_KEY,
			defaultVal=ConfigConst.DEFAULT_POLL_CYCLES)

		self.locationID = configUtil.getProperty(
			section=ConfigConst.CONSTRAINED_DEVICE,
			key=ConfigConst.DEVICE_LOCATION_ID_KEY,
			defaultVal=ConfigConst.NOT_SET)

		if self.pollRate <= 0:
			self.pollRate = ConfigConst.DEFAULT_POLL_CYCLES

		self.dataMsgListener = None
		self.scheduler = BackgroundScheduler()
		self.scheduler.add_job(
			self.handleTelemetry,
			'interval',
			seconds=self.pollRate,
			max_instances=2,
			coalesce=True,
			misfire_grace_time=15)

		self.cpuUtilTask = SystemCpuUtilTask()
		self.memUtilTask = SystemMemUtilTask()

	def handleTelemetry(self):
		"""Collect system utilization and forward it as structured data."""
		cpuUtilPct = self.cpuUtilTask.getTelemetryValue()
		memUtilPct = self.memUtilTask.getTelemetryValue()

		logging.debug(
			"CPU utilization is %s percent, and memory utilization is %s percent.",
			str(cpuUtilPct),
			str(memUtilPct)
		)

		sysPerfData = SystemPerformanceData()
		sysPerfData.setLocationID(self.locationID)
		sysPerfData.setCpuUtilization(cpuUtilPct)
		sysPerfData.setMemoryUtilization(memUtilPct)

		if self.dataMsgListener:
			self.dataMsgListener.handleSystemPerformanceMessage(sysPerfData)

	def setDataMessageListener(self, listener: IDataMessageListener) -> bool:
		"""Set the listener used by later modules for performance data."""
		if listener:
			self.dataMsgListener = listener
			return True

		return False

	def startManager(self):
		"""Start scheduled system-performance collection."""
		logging.info("Starting SystemPerformanceManager...")

		if not self.scheduler.running:
			self.scheduler.start()
			logging.info("Started SystemPerformanceManager.")
		else:
			logging.warning(
				"SystemPerformanceManager scheduler already started. Ignoring.")

	def stopManager(self):
		"""Stop scheduled system-performance collection."""
		logging.info("Stopping SystemPerformanceManager...")

		if self.scheduler.running:
			self.scheduler.shutdown()
			logging.info("Stopped SystemPerformanceManager.")
		else:
			logging.warning(
				"SystemPerformanceManager scheduler already stopped. Ignoring.")
