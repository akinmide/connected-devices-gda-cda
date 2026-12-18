/* Part of Programming the Internet of Things; see repository LICENSE. */
package programmingtheiot.gda.connection;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.eclipse.californium.core.CoapServer;
import org.eclipse.californium.core.config.CoapConfig;
import org.eclipse.californium.core.network.CoapEndpoint;
import org.eclipse.californium.core.server.resources.Resource;
import org.eclipse.californium.elements.config.Configuration;
import org.eclipse.californium.elements.config.UdpConfig;
import programmingtheiot.common.ConfigConst;
import programmingtheiot.common.ConfigUtil;
import programmingtheiot.common.IDataMessageListener;
import programmingtheiot.common.ResourceNameEnum;
import programmingtheiot.gda.connection.handlers.GenericCoapResourceHandler;
import programmingtheiot.gda.connection.handlers.GetActuatorCommandResourceHandler;
import programmingtheiot.gda.connection.handlers.UpdateSystemPerformanceResourceHandler;
import programmingtheiot.gda.connection.handlers.UpdateTelemetryResourceHandler;

/** Owns the configured UDP endpoint, discoverable resource tree, and typed handlers. */
public class CoapServerGateway
{
    private static final Logger LOGGER = Logger.getLogger(CoapServerGateway.class.getName());
    static {
        CoapConfig.register();
        UdpConfig.register();
    }
    private CoapServer coapServer;
    private IDataMessageListener dataMsgListener;
    private final String host;
    private final int port;
    private boolean running;
    private UpdateTelemetryResourceHandler telemetryHandler;
    private UpdateSystemPerformanceResourceHandler performanceHandler;
    private GetActuatorCommandResourceHandler actuatorHandler;

    /** Load the configured bind address and initialize resources without starting. */
    public CoapServerGateway(IDataMessageListener listener)
    {
        this(listener,
            ConfigUtil.getInstance().getProperty("Coap.GatewayService", "host", "localhost"),
            ConfigUtil.getInstance().getInteger("Coap.GatewayService", "port", 5683));
    }

    /** Use an explicit address; port zero requests an ephemeral port for tests. */
    public CoapServerGateway(IDataMessageListener listener, String host, int port)
    {
        if (host == null || host.isEmpty() || port < 0 || port > 65535) {
            throw new IllegalArgumentException("Invalid CoAP bind address");
        }
        this.dataMsgListener = listener;
        this.host = host;
        this.port = port;
        initServer();
    }

    /** Add a generic leaf, retaining any already-registered specialized handler. */
    public synchronized void addResource(ResourceNameEnum resource)
    {
        if (resource != null && !hasResource(resource.getResourceName())) {
            addResource(resource, null, new GenericCoapResourceHandler(resource));
        }
    }

    /** Register a handler under its enum hierarchy and optional final named segment. */
    public synchronized void addResource(ResourceNameEnum resourceType, String endName, Resource resource)
    {
        if (resourceType == null || resource == null) {
            throw new IllegalArgumentException("Resource type and handler are required");
        }
        List<String> segments = resourceType.getResourceNameChain();
        Resource parent = this.coapServer.getRoot();
        int parentCount = endName == null ? segments.size() - 1 : segments.size();
        for (int i = 0; i < parentCount; i++) {
            Resource next = parent.getChild(segments.get(i));
            if (next == null) {
                next = new GenericCoapResourceHandler(segments.get(i));
                parent.add(next);
            }
            parent = next;
        }
        String leaf = endName == null ? segments.get(segments.size() - 1) : endName;
        if (leaf.isEmpty() || leaf.contains("/")) {
            throw new IllegalArgumentException("Leaf name must be one path segment");
        }
        resource.setName(leaf);
        Resource previous = parent.getChild(leaf);
        if (previous != null && previous != resource) parent.delete(previous);
        parent.add(resource);
    }

    /** Test whether a relative or absolute path exists in the resource tree. */
    public synchronized boolean hasResource(String name)
    {
        if (name == null || name.isEmpty()) return false;
        Resource current = this.coapServer.getRoot();
        for (String segment : name.split("/")) {
            if (segment.isEmpty()) continue;
            current = current.getChild(segment);
            if (current == null) return false;
        }
        return true;
    }

    /** Replace update callbacks and register the observable command listener. */
    public synchronized void setDataMessageListener(IDataMessageListener listener)
    {
        this.dataMsgListener = listener;
        this.telemetryHandler.setDataMessageListener(listener);
        this.performanceHandler.setDataMessageListener(listener);
        if (listener != null) listener.setActuatorDataListener(null, this.actuatorHandler);
    }

    /** Start UDP serving; return false when already running or binding fails. */
    public synchronized boolean startServer()
    {
        if (this.running) return false;
        try {
            this.coapServer.start();
            this.running = this.coapServer.isRunning();
            LOGGER.info("CoAP server listening at " + getBaseUri());
            return this.running;
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "CoAP server startup failed", e);
            this.coapServer.destroy();
            initServer();
            return false;
        }
    }

    /** Destroy sockets and executors and prepare a fresh tree for a later restart. */
    public synchronized boolean stopServer()
    {
        boolean wasRunning = this.running;
        this.coapServer.destroy();
        this.running = false;
        initServer();
        return wasRunning;
    }

    /** Return the active endpoint URI, including an ephemeral test port after start. */
    public synchronized String getBaseUri()
    {
        return this.coapServer.getEndpoints().get(0).getUri().toString();
    }

    /** Register typed defaults followed by generic resources for remaining enum entries. */
    private void initServer()
    {
        Configuration configuration = Configuration.createStandardWithoutFile();
        this.coapServer = new CoapServer(configuration);
        this.coapServer.addEndpoint(new CoapEndpoint.Builder()
            .setConfiguration(configuration)
            .setInetSocketAddress(new InetSocketAddress(this.host, this.port)).build());
        this.actuatorHandler = new GetActuatorCommandResourceHandler(ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE);
        addResource(ResourceNameEnum.CDA_ACTUATOR_CMD_RESOURCE, null, this.actuatorHandler);
        this.telemetryHandler = new UpdateTelemetryResourceHandler(
            ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE.getResourceType());
        addResource(ResourceNameEnum.CDA_SENSOR_MSG_RESOURCE, null, this.telemetryHandler);
        this.performanceHandler = new UpdateSystemPerformanceResourceHandler(
            ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE.getResourceType());
        addResource(ResourceNameEnum.CDA_SYSTEM_PERF_MSG_RESOURCE, null, this.performanceHandler);
        setDataMessageListener(this.dataMsgListener);
        for (ResourceNameEnum resource : ResourceNameEnum.values()) addResource(resource);
    }
}
