package programmingtheiot.gda.connection.handlers;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.californium.core.CoapHandler;
import org.eclipse.californium.core.CoapResponse;

import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.DataUtil;
import programmingtheiot.data.SystemPerformanceData;

/** Decodes system-performance notifications received through CoAP OBSERVE. */
public class SystemPerformanceDataObserverHandler implements CoapHandler
{
	private static final Logger _Logger =
		Logger.getLogger(SystemPerformanceDataObserverHandler.class.getName());
	private final ResourceNameEnum resource;
	private IDataMessageListener dataMsgListener;

	/**
	 * Creates a handler for the observed system-performance resource.
	 *
	 * @param resource system-performance resource associated with notifications
	 */
	public SystemPerformanceDataObserverHandler(ResourceNameEnum resource)
	{
		this.resource = resource;
	}

	/**
	 * Sets the application listener that receives decoded performance data.
	 *
	 * @param listener destination listener; may be null to disable forwarding
	 */
	public void setDataMessageListener(IDataMessageListener listener)
	{
		this.dataMsgListener = listener;
	}

	@Override
	/**
	 * Decodes a successful CoAP notification and forwards its performance data.
	 *
	 * @param response CoAP observation response
	 */
	public void onLoad(CoapResponse response)
	{
		if (response == null || !response.isSuccess()) {
			_Logger.warning("Invalid SystemPerformanceData observation response.");
			return;
		}
		try {
			SystemPerformanceData data = DataUtil.getInstance()
				.jsonToSystemPerformanceData(response.getResponseText());
			_Logger.info("Received observed SystemPerformanceData: " + response.getResponseText());
			if (this.dataMsgListener != null) {
				this.dataMsgListener.handleSystemPerformanceMessage(this.resource, data);
			}
		} catch (RuntimeException e) {
			_Logger.log(Level.WARNING, "Could not decode observed SystemPerformanceData.", e);
		}
	}

	@Override
	/** Reports an asynchronous observation error. */
	public void onError()
	{
		_Logger.warning("Error while observing SystemPerformanceData.");
	}
}
