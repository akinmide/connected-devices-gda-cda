/**
 * This class is part of the Programming the Internet of Things
 * project, and is available via the MIT License, which can be
 * found in the LICENSE file at the top level of this repository.
 * 
 * You may find it more helpful to your design to adjust the
 * functionality, constants and interfaces (if there are any)
 * provided within in order to meet the needs of your specific
 * Programming the Internet of Things project.
 */

package programmingtheiot.gda.system;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.ConfigUtil;
import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.SystemPerformanceData;

/**
 * Shell representation of class for student implementation.
 * 
 */
public class SystemPerformanceManager
{
	// private var's
		private static final Logger _Logger = Logger.getLogger(SystemPerformanceManager.class.getName());
	
	
		private int pollRate;
		private String locationID;
		private IDataMessageListener dataMsgListener;
		private ScheduledExecutorService scheduler;
		private ScheduledFuture<?> schedulerHandle;
		private SystemCpuUtilTask sysCpuUtilTask;
		private SystemMemUtilTask sysMemUtilTask;

	// constructors
	
	/**
	 * Default.
	 * 
	 */
	public SystemPerformanceManager()
	{
		ConfigUtil configUtil = ConfigUtil.getInstance();
		this.pollRate = configUtil.getInteger(ConfigConst.GATEWAY_DEVICE, ConfigConst.POLL_CYCLES_KEY, ConfigConst.DEFAULT_POLL_CYCLES);
		this.locationID = configUtil.getProperty(ConfigConst.GATEWAY_DEVICE, ConfigConst.DEVICE_LOCATION_ID_KEY, ConfigConst.NOT_SET);
		if (this.pollRate <= 0) {
			this.pollRate = ConfigConst.DEFAULT_POLL_CYCLES;
		}
		this.dataMsgListener = null;
		this.scheduler = Executors.newScheduledThreadPool(1);
		this.schedulerHandle = null;
		this.sysCpuUtilTask = new SystemCpuUtilTask();
		this.sysMemUtilTask = new SystemMemUtilTask();
	
	
	}
	// public methods
	
	public void handleTelemetry()
	{
		float cpuUtil = this.sysCpuUtilTask.getTelemetryValue();
		float memUtil = this.sysMemUtilTask.getTelemetryValue();
		_Logger.info("Handle telemetry results: cpuUtil=" + cpuUtil + ", memUtil=" + memUtil);
	
	}
	public void setDataMessageListener(IDataMessageListener listener)
	{
		this.dataMsgListener = listener;
	
	}
	public void startManager()
	{
		_Logger.info("Starting SystemPerformanceManager...");
		if (this.schedulerHandle == null || this.schedulerHandle.isCancelled()) {
			this.schedulerHandle = this.scheduler.scheduleAtFixedRate(this::handleTelemetry, 0, this.pollRate, TimeUnit.SECONDS);
			_Logger.info("Started SystemPerformanceManager.");
		} else {
			_Logger.warning("SystemPerformanceManager already started. Ignoring.");
		}
	
	}
	public void stopManager()
	{
		_Logger.info("Stopping SystemPerformanceManager...");
		if (this.schedulerHandle != null) {
			this.schedulerHandle.cancel(true);
		}
		this.scheduler.shutdown();
		_Logger.info("Stopped SystemPerformanceManager.");
	
	}
}
