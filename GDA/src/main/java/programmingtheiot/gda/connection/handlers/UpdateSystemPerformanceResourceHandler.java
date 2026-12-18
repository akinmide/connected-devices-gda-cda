/* Part of Programming the Internet of Things; see repository LICENSE. */
package programmingtheiot.gda.connection.handlers;

import java.nio.charset.StandardCharsets;
import com.google.gson.JsonParser;
import org.eclipse.californium.core.CoapResource;
import org.eclipse.californium.core.coap.CoAP.ResponseCode;
import org.eclipse.californium.core.coap.MediaTypeRegistry;
import org.eclipse.californium.core.server.resources.CoapExchange;
import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.data.DataUtil;
import programmingtheiot.data.SystemPerformanceData;

/** Accepts idempotent system-performance JSON updates using CoAP PUT. */
public class UpdateSystemPerformanceResourceHandler extends CoapResource
{
    private volatile IDataMessageListener dataMsgListener;
    private volatile String latestJson = "{}";
    private String lastAcceptedPayload;

    /** Create a performance resource with the provided leaf name. */
    public UpdateSystemPerformanceResourceHandler(String resourceName)
    {
        super(resourceName);
    }

    /** Store the callback; null clears it and makes subsequent PUTs unavailable. */
    public synchronized void setDataMessageListener(IDataMessageListener listener)
    {
        this.dataMsgListener = listener;
        this.lastAcceptedPayload = null;
    }

    /** Return the last successfully accepted update as JSON. */
    @Override
    public void handleGET(CoapExchange context)
    {
        context.respond(ResponseCode.CONTENT, this.latestJson, MediaTypeRegistry.APPLICATION_JSON);
    }

    /** Decode JSON and return 2.04, 4.00, 4.06, or 5.03 as appropriate. */
    @Override
    public synchronized void handlePUT(CoapExchange context)
    {
        IDataMessageListener listener = this.dataMsgListener;
        if (listener == null) {
            context.respond(ResponseCode.SERVICE_UNAVAILABLE, "No data listener registered");
            return;
        }
        try {
            String json = new String(context.getRequestPayload(), StandardCharsets.UTF_8);
            if (json.equals(this.lastAcceptedPayload)) {
                context.respond(ResponseCode.CHANGED, "Performance update already applied");
                return;
            }
            if (!JsonParser.parseString(json).isJsonObject()) {
                context.respond(ResponseCode.BAD_REQUEST, "Expected a performance JSON object");
                return;
            }
            SystemPerformanceData data = DataUtil.getInstance().jsonToSystemPerformanceData(json);
            if (data == null) {
                context.respond(ResponseCode.BAD_REQUEST, "Missing performance data");
            } else if (listener.handleSystemPerformanceMessage(ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE, data)) {
                this.latestJson = DataUtil.getInstance().systemPerformanceDataToJson(data);
                this.lastAcceptedPayload = json;
                context.respond(ResponseCode.CHANGED, "Performance update accepted");
            } else {
                context.respond(ResponseCode.NOT_ACCEPTABLE, "Performance update rejected by listener");
            }
        } catch (RuntimeException e) {
            context.respond(ResponseCode.BAD_REQUEST, "Invalid performance data");
        }
    }
}

