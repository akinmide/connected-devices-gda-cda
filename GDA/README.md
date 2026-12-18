# Programming the IoT - GDA Java Components
This is the source repository for the Java components related to my Programming the Internet of Things book and Connected Devices IoT course. These are shell wrappers ONLY and are not a solution set (which is a separate repository, not yet released). For convenience to the reader, some basic functionality has already been implemented (such as configuration logic, consts, interfaces, a simple certificate file load utility, and test cases).

The code in this repository is largely comprised of shell classes that are designed to be implemented by the reader and are NOT solutions. These shell classes and their relationships respresent a notional design that aligns with the requirements listed in [Programming the IoT Requirements](https://github.com/orgs/programming-the-iot/projects/1). These requirements encapsulate the programming exercises presented in my book [Programming the Internet of Things: An Introduction to Building Integrated, Device to Cloud IoT Solutions](https://learning.oreilly.com/library/view/programming-the-internet/9781492081401).

## Links, Exercises, Updates, Errata, and Clarifications

Please see the following links to access exercises, errata / clarifications, and the e-book:
 - [Programming the IoT Kanban Board](https://github.com/orgs/programming-the-iot/projects/1)
 - [Errata and Clarifications](https://labbenchstudios.com/programming-the-iot-book/programming-the-iot-1st-edition/)
 - [Programming the Internet of Things Book](https://learning.oreilly.com/library/view/programming-the-internet/9781492081401/)

## How to use this repository
If you're reading [Programming the Internet of Things: An Introduction to Building Integrated, Device to Cloud IoT Solutions](https://learning.oreilly.com/library/view/programming-the-internet/9781492081401), you'll see a tie-in with the exercises described in each chapter and this repository. Most of the code in the main src tree is NOT implemented by design. It's intended for you - as the reader of my book (and possibly a student in one of my IoT courses) - to implement by filling in the implementation details as you work through each exercise.

A solution set is available, although I haven't yet released it. Stay tuned for updates on this topic.

## This repository aligns to exercises in Programming the Internet of Things
These components are all written in Java 11 (or higher), and correlate to the exercises designed for the Gateway Device Application (GDA) specified in my book [Programming the Internet of Things: An Introduction to Building Integrated, Device to Cloud IoT Solutions](https://learning.oreilly.com/library/view/programming-the-internet/9781492081401).

## How to navigate the directory structure for this repository
This repository is comprised of the following top level paths:
- [config](https://github.com/programming-the-iot/gda-java-components/tree/default/config): Contains basic configuration file(s).
- [src](https://github.com/programming-the-iot/gda-java-components/tree/default/src): Contains the following source trees:
  - [src/main/java](https://github.com/programming-the-iot/gda-java-components/tree/default/src/main/java): The main source tree for gda-java-components. Keep in mind that most of these classes are shell representations ONLY and must be implemented as part of the exercises referenced above.
  - [src/test/java](https://github.com/programming-the-iot/gda-java-components/tree/default/src/test/java): The test source tree for gda-java-components. These are designed to perform very basic unit and integration testing of the implementation of the exercises referenced above. This tree is sectioned by part - part01, part02, part03, and part04 - which correspond to the structure of Programming the Internet of Things.

Here are some other files at the top level that are important to review:
- [pom.xml](https://github.com/programming-the-iot/gda-java-components/blob/default/pom.xml): The Maven project configuration file, with relevant depedencies, etc.
- [README.md](https://github.com/programming-the-iot/gda-java-components/blob/default/README.md): This README.me file.
- [LICENSE](https://github.com/programming-the-iot/gda-java-components/blob/default/LICENSE): The repository's LICENSE file.

Lastly, here are some 'dot' ('.{filename}') files pertaining to dev environment setup that you may find useful (or not - if so, just delete them after cloning the repo):
- [.classpath](https://github.com/programming-the-iot/gda-java-components/blob/default/.classpath): The Eclipse IDE CLASSPATH configuration file for your Java environment that may / may not be useful for your own cloned instance.
- [.gitignore](https://github.com/programming-the-iot/gda-java-components/blob/default/.gitignore): The obligatory .gitignore that you should probably keep in place, with any additions that are relevant for your own cloned instance.
- [.project](https://github.com/programming-the-iot/gda-java-components/blob/default/.project): The Eclipse IDE project configuration file that may / may not be useful for your own cloned instance. Note that using this file to help create your Eclipse IDE project will result in the project name 'piot-gda-java-components' (which can be changed, of course).
- [.settings/org.eclipse.jdt.core.prefs](https://github.com/programming-the-iot/gda-java-components/blob/default/.settings/org.eclipse.jdt.core.prefs): The Eclipse IDE settings file, which is only included to assist with setting up an Eclipse dev environment related to my IoT courses and book exercises, which may / may not be useful for your own cloned instance.

NOTE: The directory structure and all files are subject to change based on feedback I receive from readers of my book and students in my IoT class, as well as improvements I find to be helpful for overall repo betterment.

# Other things to know

## Pull requests
PR's are disabled while the codebase is being developed.

## Updates
Much of this repository, and in particular unit and integration tests, will continue to evolve, so please check back regularly for potential updates. Please note that API changes can - and likely will - occur at any time.

# REFERENCES
This repository has external dependencies on other open source projects. I'm grateful to the open source community and authors / maintainers of the following libraries:

Lab Module Library References (not all are required for each lab module):

- [aws-iot-device-sdk-java](https://github.com/aws/aws-iot-device-sdk-java)
  - Reference: AWS. AWS IoT Device SDK (Java). (2023) [Online]. Available: https://github.com/aws/aws-iot-device-sdk-java.
- [aws-iot-device-sdk-java-samples](https://github.com/aws/aws-iot-device-sdk-java)
  - Reference: AWS. AWS IoT Device SDK Samples (Java). (2023) [Online]. Available: https://github.com/aws/aws-iot-device-sdk-java.
- [azure-iot-device-client](https://github.com/Azure/azure-iot-sdk-java)
  - Reference: Microsoft. Azure IoT Device Client (Java). (2023) [Online]. Available: https://github.com/Azure/azure-iot-sdk-java.
- [californium-core](https://github.com/eclipse/californium)
  - Reference: Eclipse Foundation, Inc. Californium (Cf) - CoAP for Java. (2020) [Online]. Available. https://github.com/eclipse/californium.
- [californium/scandium-core](https://github.com/eclipse/californium/tree/master/scandium-core)
  - Reference: Eclipse Foundation, Inc. Scandium (Sc) - Security for Californium. (2021) [Online]. Available. https://github.com/eclipse/californium/tree/master/scandium-core.
- [commons-cli](https://commons.apache.org/proper/commons-cli/)
  - Reference: The Apache Software Foundation. Commons CLI. (2019) [Online]. Available. https://commons.apache.org/proper/commons-cli/.
- [commons-configuration2](commons.apache.org/proper/commons-configuration/)
  - Reference: The Apache Software Foundation. Commons Configuration 2. (2023) [Online]. Available: https://commons.apache.org/proper/commons-configuration/.
- [org.eclipse.paho.client.mqttv3](https://www.eclipse.org/paho/)
  - Reference: Eclipse Foundation, Inc. Eclipse Paho Java Client. (2020) [Online]. Available: https://github.com/eclipse/paho.mqtt.java.
- [org.eclipse.paho.mqttv5.client](https://www.eclipse.org/paho/)
  - Reference: Eclipse Foundation, Inc. Eclipse Paho Java Client. (2023) [Online]. Available: https://github.com/eclipse/paho.mqtt.java.
- [gson](https://github.com/google/gson)
  - Reference: Google. Gson. (2008) [Online]. Available: https://github.com/google/gson.
- [influxdb-client-java](https://github.com/influxdata/influxdb-client-java)
  - Reference: Influx Data, Inc. Influx DB. (2023) [Online]. Available: https://github.com/influxdata/influxdb-client-java.
- [jakarta.mail-api](https://jakartaee.github.io/mail-api/)
  - Reference: Eclipse Foundation, Inc. Jakarta Mail. (2023) [Online]. Available: https://github.com/jakartaee/mail-api.
- [jedis](https://github.com/redis/jedis)
  - Reference: J. Leibiusky. Jedis. (2020) [Online]. Available: https://github.com/redis/jedis.
- [junit](https://github.com/junit-team/junit4/)
  - Reference: JUnit. JUnit 4. (2020) [Online]. Available: https://junit.org/junit4/.

NOTE: This list will be updated as other libraries / dependencies are incorporated.

## Lab Module 09 - CoAP Client(s)

Lab Module 09 adds a Java GDA CoAP client that connects to the Lab Module 08
server. `CoapClientConnector` supports resource discovery, GET, PUT, POST,
DELETE, and OBSERVE, including Confirmable (CON) and Non-Confirmable (NON)
requests. `DeviceDataManager` creates the client when `enableCoapClient=True`
and receives decoded observation updates through `IDataMessageListener`.

### Class diagram

```mermaid
classDiagram
    class IDataMessageListener {
        <<interface>>
        +handleIncomingMessage(resource, message) boolean
        +handleSensorMessage(resource, data) boolean
        +handleSystemPerformanceMessage(resource, data) boolean
    }
    class IRequestResponseClient {
        <<interface>>
        +sendDiscoveryRequest(timeout) boolean
        +sendGetRequest(resource, name, enableCON, timeout) boolean
        +sendPutRequest(resource, name, enableCON, payload, timeout) boolean
        +sendPostRequest(resource, name, enableCON, payload, timeout) boolean
        +sendDeleteRequest(resource, name, enableCON, timeout) boolean
        +startObserver(resource, name, ttl) boolean
        +stopObserver(resource, name, timeout) boolean
    }
    class DeviceDataManager
    class CoapClientConnector
    class GenericCoapResponseHandler
    class SensorDataObserverHandler
    class SystemPerformanceDataObserverHandler
    class CoapClient
    class CoapObserveRelation

    IDataMessageListener <|.. DeviceDataManager
    IRequestResponseClient <|.. CoapClientConnector
    DeviceDataManager --> IRequestResponseClient : configures and listens to
    CoapClientConnector --> CoapClient : sends requests
    CoapClientConnector --> CoapObserveRelation : manages observations
    CoapClientConnector --> GenericCoapResponseHandler
    CoapClientConnector --> SensorDataObserverHandler
    CoapClientConnector --> SystemPerformanceDataObserverHandler
    GenericCoapResponseHandler --> IDataMessageListener
    SensorDataObserverHandler --> IDataMessageListener
    SystemPerformanceDataObserverHandler --> IDataMessageListener
```

### Configuration and verification

The local integration setup uses `127.0.0.1` and UDP port `5683`. Enable both
the Lab 08 server and Lab 09 client in `config/PiotConfig.props`:

```properties
[GatewayDevice]
enableCoapClient = True
enableCoapServer = True

[Coap.GatewayService]
host = 127.0.0.1
port = 5683
```

Run the integration test from the repository root:

```powershell
& 'C:\ESP32\oled_test\tools\apache-maven-3.10.2\bin\mvn.cmd' '-Dtest=CoapClientConnectorTest' test
```

The verified run completed six tests with zero failures, errors, or skips. A
Wireshark loopback capture using `coap && udp.port == 5683` confirmed GET, PUT,
POST, and DELETE in both CON and NON forms. GET returned `2.05 Content`, PUT
returned `2.04 Changed`, and the unsupported POST and DELETE server methods
returned the expected `4.05 Method Not Allowed` responses.

### Lab 09 evidence

The complete packet capture is available at
[`docs/lab09/Lab9_connected_devices.pcapng`](docs/lab09/Lab9_connected_devices.pcapng).

![CoAP request overview](docs/lab09/01_request_overview.png)

![DELETE CON and NON evidence](docs/lab09/02_delete.png)

![GET CON and NON evidence](docs/lab09/03_get.png)

![POST CON and NON evidence](docs/lab09/04_post.png)

![PUT CON and NON evidence](docs/lab09/05_put.png)

![Maven build success](docs/lab09/06_build_success.png)

# FAQ
For typical questions (and answers) to the repositories of the Programming the IoT project, please see the [FAQ](https://github.com/programming-the-iot/book-exercise-tasks/blob/default/FAQ.md).

# IMPORTANT NOTES
This code base is under active development.

If  any  code  samples  or  other  technology  this  work  contains, describes, and / or is  subject  to  open  source licenses  or  the  intellectual  property  rights  of  others,  it  is  your  responsibility  to  ensure  that  your  use thereof complies with such licenses and/or rights.

# LICENSE
Please see [LICENSE](https://github.com/programming-the-iot/gda-java-components/blob/default/LICENSE) if you plan to use this code.

Please refer to the referenced libraries for their respective licenses.

## Lab Module 05 – Data Integration and Management

This implementation adds JSON serialization and deserialization for the GDA data containers using Gson. It also integrates structured system-performance data with the system and device data managers so the GDA can consistently process data shared with the CDA.

### UML Class Diagram

```mermaid
classDiagram
    BaseIotData <|-- SensorData
    BaseIotData <|-- ActuatorData
    BaseIotData <|-- SystemPerformanceData
    BaseIotData <|-- SystemStateData
    DataUtil ..> SensorData : serializes
    DataUtil ..> ActuatorData : serializes
    DataUtil ..> SystemPerformanceData : serializes
    DataUtil ..> SystemStateData : serializes
    GatewayDeviceApp --> DeviceDataManager
    GatewayDeviceApp --> SystemPerformanceManager
    SystemPerformanceManager --> SystemPerformanceData
    DeviceDataManager --> DataUtil
```

## Lab Module 07 - MQTT Client (GDA)

The Java GDA uses a synchronous Eclipse Paho MQTT client to receive and decode JSON sensor readings, performance telemetry, and actuator responses from the Python CDA through Mosquitto. DeviceDataManager publishes actuator commands, caches received data, and notifies named actuator listeners; GatewayDeviceApp starts and stops the MQTT manager with the application.

### Configuration

- Run Mosquitto at `localhost:1883`; both CDA and GDA must use the same broker.
- In GDA `[GatewayDevice]`, set `enableMqttClient = True`.
- In `[Mqtt.GatewayService]`, set `host = localhost`, `port = 1883`, `enableAuth = False`, and `enableCrypt = False`.
- The connector targets the local, unauthenticated TCP configuration. Authentication and TLS are not implemented, and enabling either is rejected explicitly.
- For the Python interoperation test, use the Lab 6 CDA virtual environment with MQTT enabled and `enableEmulator = False` for headless simulation. The default CDA path is `~/programmingtheiot/cda-python-components`; override it with Maven `-Dcda.project.dir=/absolute/path` if necessary.

### Verification

```bash
mvn -Dtest=Lab07MqttIntegrationTest,Lab07CdaInteropTest test
mvn -Dtest=MqttClientConnectorTest,DeviceDataManagerWithCommsTest,GatewayDeviceAppTest test
```

The added tests assert actual QoS 0/1/2 UTF-8 delivery, lifecycle behavior, unsubscribe, invalid arguments, JSON cache updates, outbound commands, disabled MQTT, malformed JSON handling, and Python CDA interoperability. The Python test starts a separate CDA process and verifies telemetry and an HVAC command/response through the broker. Original tests with commented-out `@Test` annotations remain excluded and are not counted as verified functionality.

Connections use unique client IDs, memory persistence, and clean sessions. Paho automatic reconnection restores remembered subscriptions; messages are not durably buffered across application restarts. Optional CoAP/cloud/email/persistence transport flags are reserved for later labs. The existing GDA system-performance task still logs its local utilization; this lab's tested performance message flow is Python CDA to Java GDA.

### UML class diagram

```mermaid
classDiagram
    IPubSubClient <|.. MqttClientConnector
    MqttCallbackExtended <|.. MqttClientConnector
    IDataMessageListener <|.. DeviceDataManager
    GatewayDeviceApp --> DeviceDataManager
    GatewayDeviceApp --> SystemPerformanceManager
    DeviceDataManager --> MqttClientConnector
    MqttClientConnector --> IDataMessageListener : incoming payloads
    MqttClientConnector --> IConnectionListener : connection events
    MqttClientConnector --> PahoMqttClient
    PahoMqttClient --> MosquittoBroker
    PythonCDA --> MosquittoBroker
    DeviceDataManager --> DataUtil : JSON conversion
    DeviceDataManager --> IActuatorDataListener : response callbacks
    DataUtil ..> SensorData
    DataUtil ..> ActuatorData
    DataUtil ..> SystemPerformanceData
```

## Lab Module 08 - CoAP Server (GDA)

The Java GDA hosts a discoverable Californium CoAP server that accepts sensor and system-performance JSON updates from the CDA using PUT. An observable actuator-command resource returns the latest command as JSON and notifies registered OBSERVE clients when DeviceDataManager receives a new command, alongside the existing MQTT functionality.

### Configuration and lifecycle

- In `[GatewayDevice]`, set `enableCoapServer = True`. MQTT can remain enabled with `enableMqttClient = True`; `enableCoapClient` remains `False`.
- In `[Coap.GatewayService]`, use `host = localhost` and `port = 5683` for local UDP testing. This lab implements plain CoAP; DTLS is not implemented.
- GatewayDeviceApp starts DeviceDataManager, which starts the configured MQTT and CoAP connections. Shutdown releases CoAP sockets/executors and MQTT resources.
- The CoAP server supports restart by creating a fresh endpoint and default resource tree. Stored handler data and custom resource additions are in memory and reset on restart.

### Resources and responses

Every ResourceNameEnum entry is registered under its complete path, reusing shared parent nodes. Generic resources support GET and retain the inherited 4.05 response for unsupported write methods.

| Resource | Behavior |
| --- | --- |
| `/PIOT/ConstrainedDevice/SensorMsg` | PUT decodes SensorData and forwards it to the manager; GET returns the last accepted JSON. |
| `/PIOT/ConstrainedDevice/SystemPerfMsg` | PUT decodes SystemPerformanceData and forwards it to the manager; GET returns the last accepted JSON. |
| `/PIOT/ConstrainedDevice/ActuatorCmd` | GET returns ActuatorData as application/json; OBSERVE delivers later command updates. |

Typed update handlers return 2.04 Changed on success, 4.00 Bad Request for invalid JSON/data, 4.06 Not Acceptable when the listener rejects an update, and 5.03 Service Unavailable when no listener is set. Identical consecutive accepted PUT payloads preserve the stored state rather than generating a new timestamp. Actuator GET/OBSERVE returns 2.05 Content. Unsupported POST/DELETE operations and actuator-resource writes return 4.05 Method Not Allowed. Responses are sent directly without context.accept().

The default actuator-command listener is registered with a null name, as required by the exercise; named actuator-response observers from Lab 7 remain supported. Command requests notify the CoAP resource and publish over MQTT when enabled. Response messages do not trigger command OBSERVE notifications.

### Verification

```bash
mvn -Dtest=Lab08CoapServerTest,Lab07MqttIntegrationTest test
mvn -Dtest=CoapServerGatewayTest,GatewayDeviceAppTest test
```

Lab08CoapServerTest contains 13 assertion-based UDP tests covering discovery of every enum resource, hierarchy GET, sensor/performance PUT, UTF-8 and numeric preservation, malformed payloads, absent/rejecting listeners, unsupported methods, actual OBSERVE delivery, idempotent PUT, restart, named leaves, and manager-owned server startup. Lab07MqttIntegrationTest adds seven MQTT regression tests and requires local Mosquitto. The original CoapServerGatewayTest includes a two-minute observation window; assertion-based tests provide the response-code and payload evidence beyond that starter test.

### UML class diagram

```mermaid
classDiagram
    GatewayDeviceApp --> DeviceDataManager
    IDataMessageListener <|.. DeviceDataManager
    DeviceDataManager --> CoapServerGateway
    DeviceDataManager --> MqttClientConnector
    CoapServerGateway --> CoapServer
    CoapServerGateway --> GenericCoapResourceHandler
    CoapServerGateway --> UpdateTelemetryResourceHandler
    CoapServerGateway --> UpdateSystemPerformanceResourceHandler
    CoapServerGateway --> GetActuatorCommandResourceHandler
    CoapResource <|-- GenericCoapResourceHandler
    CoapResource <|-- UpdateTelemetryResourceHandler
    CoapResource <|-- UpdateSystemPerformanceResourceHandler
    CoapResource <|-- GetActuatorCommandResourceHandler
    IActuatorDataListener <|.. GetActuatorCommandResourceHandler
    UpdateTelemetryResourceHandler --> IDataMessageListener : sensor updates
    UpdateSystemPerformanceResourceHandler --> IDataMessageListener : performance updates
    DeviceDataManager --> IActuatorDataListener : command updates
    GetActuatorCommandResourceHandler --> DataUtil : actuator JSON
    UpdateTelemetryResourceHandler --> DataUtil : sensor JSON
    UpdateSystemPerformanceResourceHandler --> DataUtil : performance JSON
```


## Lab Module 11 - Cloud Integration

This implementation adds an MQTT-backed cloud client to the GDA. When cloud support is enabled, DeviceDataManager forwards sensor and system-performance telemetry through CloudClientConnector and receives cloud actuator commands through the registered data-message listener.

### UML Class Diagram

~~~mermaid
classDiagram
    ICloudClient <|.. CloudClientConnector
    IConnectionListener <|.. CloudClientConnector
    CloudClientConnector --> MqttClientConnector
    CloudClientConnector --> IDataMessageListener
    DeviceDataManager --> ICloudClient
    DeviceDataManager --> MqttClientConnector
    CloudClientConnector ..> SensorData : publishes
    CloudClientConnector ..> SystemPerformanceData : publishes
~~~
