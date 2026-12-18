/* Part of Programming the Internet of Things; see repository LICENSE. */
package programmingtheiot.gda.connection.handlers;

import org.eclipse.californium.core.CoapResource;
import org.eclipse.californium.core.coap.CoAP.ResponseCode;
import org.eclipse.californium.core.coap.MediaTypeRegistry;
import org.eclipse.californium.core.server.resources.CoapExchange;
import programmingtheiot.common.IActuatorDataListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.ActuatorData;
import programmingtheiot.data.DataUtil;

/** Serves the latest actuator command as JSON and notifies CoAP OBSERVE clients. */
public class GetActuatorCommandResourceHandler extends CoapResource implements IActuatorDataListener
{
    private final ActuatorData actuatorData;

    /** Create an actuator leaf using its resource type and observable setting. */
    public GetActuatorCommandResourceHandler(ResourceNameEnum resource)
    {
        this(resource.getResourceType(), resource.isObservable());
    }

    /** Initialize command storage before any GET or update can arrive. */
    public GetActuatorCommandResourceHandler(String resourceName, boolean isObservable)
    {
        super(resourceName);
        setVisible(true);
        setObservable(isObservable);
        if (isObservable) getAttributes().setObservable();
        this.actuatorData = new ActuatorData();
    }

    /** Copy a command atomically, then notify registered observers. */
    @Override
    public boolean onActuatorDataUpdate(ActuatorData data)
    {
        if (data == null) return false;
        synchronized (this.actuatorData) {
            this.actuatorData.updateData(data);
        }
        changed();
        return true;
    }

    /** Return 2.05 with application/json; inherited write methods return 4.05. */
    @Override
    public void handleGET(CoapExchange context)
    {
        String json;
        synchronized (this.actuatorData) {
            json = DataUtil.getInstance().actuatorDataToJson(this.actuatorData);
        }
        context.respond(ResponseCode.CONTENT, json, MediaTypeRegistry.APPLICATION_JSON);
    }
}

