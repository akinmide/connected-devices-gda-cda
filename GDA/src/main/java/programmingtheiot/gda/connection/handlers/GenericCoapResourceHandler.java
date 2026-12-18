/* Part of Programming the Internet of Things; see repository LICENSE. */
package programmingtheiot.gda.connection.handlers;

import org.eclipse.californium.core.CoapResource;
import org.eclipse.californium.core.coap.CoAP.ResponseCode;
import org.eclipse.californium.core.server.resources.CoapExchange;
import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;

/** Discoverable read-only node for the resource hierarchy and generic leaves. */
public class GenericCoapResourceHandler extends CoapResource
{
    /** Create a leaf using the enum's resource type, not its complete path. */
    public GenericCoapResourceHandler(ResourceNameEnum resource)
    {
        this(resource.getResourceType());
    }

    /** Create a visible hierarchy node with one path-segment name. */
    public GenericCoapResourceHandler(String resourceName)
    {
        super(resourceName);
        setVisible(true);
    }

    /** Return the resource URI; inherited write methods return 4.05. */
    @Override
    public void handleGET(CoapExchange context)
    {
        context.respond(ResponseCode.CONTENT, getURI());
    }

    /** Preserve the starter API; generic read-only resources have no update callback. */
    public void setDataMessageListener(IDataMessageListener listener)
    {
        // Typed update handlers own the data callbacks.
    }
}
