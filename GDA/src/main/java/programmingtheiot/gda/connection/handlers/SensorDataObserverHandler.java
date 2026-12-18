package programmingtheiot.gda.connection.handlers;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.californium.core.CoapHandler;
import org.eclipse.californium.core.CoapResponse;

import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.DataUtil;
import programmingtheiot.data.SensorData;

/** Decodes sensor-data notifications received through CoAP OBSERVE. */
public class SensorDataObserverHandler implements CoapHandler
{
	private static final Logger _Logger =
		Logger.getLogger(SensorDataObserverHandler.class.getName());
	private final ResourceNameEnum resource;
	private IDataMessageListener dataMsgListener;

	/**
	 * Creates a handler for the observed sensor resource.
	 *
	 * @param resource sensor resource associated with each notification
	 */
	public SensorDataObserverHandler(ResourceNameEnum resource)
	{
		this.resource = resource;
	}

	/**
	 * Sets the application listener that receives decoded sensor data.
	 *
	 * @param listener destination listener; may be null to disable forwarding
	 */
	public void setDataMessageListener(IDataMessageListener listener)
	{
		this.dataMsgListener = listener;
	}

	@Override
	/**
	 * Decodes a successful CoAP notification and forwards its sensor data.
	 *
	 * @param response CoAP observation response
	 */
	public void onLoad(CoapResponse response)
	{
		if (response == null || !response.isSuccess()) {
			_Logger.warning("Invalid SensorData observation response.");
			return;
		}
		try {
			SensorData data = DataUtil.getInstance().jsonToSensorData(response.getResponseText());
			_Logger.info("Received observed SensorData: " + response.getResponseText());
			if (this.dataMsgListener != null) {
				this.dataMsgListener.handleSensorMessage(this.resource, data);
			}
		} catch (RuntimeException e) {
			_Logger.log(Level.WARNING, "Could not decode observed SensorData.", e);
		}
	}

	@Override
	/** Reports an asynchronous observation error. */
	public void onError()
	{
		_Logger.warning("Error while observing SensorData.");
	}
}
