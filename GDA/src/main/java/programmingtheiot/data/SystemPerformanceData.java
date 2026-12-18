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

package programmingtheiot.data;

import java.io.Serializable;

import programmingtheiot.common.ConfigConst;

/**
 * Represents CPU, disk, and memory utilization reported by the GDA.
 *
 */
public class SystemPerformanceData extends BaseIotData implements Serializable
{
	// static
	
	
	// private var's

	private float cpuUtil;
	private float diskUtil;
	private float memUtil;
	
    
	// constructors
	
	/**
	 * Executes the SystemPerformanceData operation for this data component.
	 */
	public SystemPerformanceData()
	{
		super();
		this.setName(ConfigConst.SYS_PERF_DATA);
	}
	
	
	// public methods
	
	/**
	 * Executes the getCpuUtilization operation for this data component.
	 */
	public float getCpuUtilization()
	{
		return this.cpuUtil;
	}
	
	/**
	 * Executes the getDiskUtilization operation for this data component.
	 */
	public float getDiskUtilization()
	{
		return this.diskUtil;
	}
	
	/**
	 * Executes the getMemoryUtilization operation for this data component.
	 */
	public float getMemoryUtilization()
	{
		return this.memUtil;
	}
	
	/**
	 * Executes the setCpuUtilization operation for this data component.
	 */
	public void setCpuUtilization(float val)
	{
		this.cpuUtil = val;
	}
	
	/**
	 * Executes the setDiskUtilization operation for this data component.
	 */
	public void setDiskUtilization(float val)
	{
		this.diskUtil = val;
	}
	
	/**
	 * Executes the setMemoryUtilization operation for this data component.
	 */
	public void setMemoryUtilization(float val)
	{
		this.memUtil = val;
	}
	
	/**
	 * Returns a string representation of this instance. This will invoke the base class
	 * {@link #toString()} method, then append the output from this call.
	 * 
	 * @return String The string representing this instance, returned in CSV 'key=value' format.
	 */
	public String toString()
	{
		StringBuilder sb = new StringBuilder(super.toString());
		
		sb.append(',');
		sb.append(ConfigConst.CPU_UTIL_PROP).append('=').append(this.getCpuUtilization()).append(',');
		sb.append(ConfigConst.DISK_UTIL_PROP).append('=').append(this.getDiskUtilization()).append(',');
		sb.append(ConfigConst.MEM_UTIL_PROP).append('=').append(this.getMemoryUtilization());
		
		return sb.toString();
	}
	
	
	// protected methods
	
	/* (non-Javadoc)
	 * @see programmingtheiot.data.BaseIotData#handleUpdateData(programmingtheiot.data.BaseIotData)
	 */
	protected void handleUpdateData(BaseIotData data)
	{
		if (data instanceof SystemPerformanceData)
		{
			SystemPerformanceData sysPerfData =
				(SystemPerformanceData) data;

			this.setCpuUtilization(
				sysPerfData.getCpuUtilization());
			this.setDiskUtilization(
				sysPerfData.getDiskUtilization());
			this.setMemoryUtilization(
				sysPerfData.getMemoryUtilization());
		}
	}
	
}
