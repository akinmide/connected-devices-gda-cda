# Connected Devices Laboratory Code

This repository places my **Gateway Device Application (GDA)** and
**Constrained Device Application (CDA)** code in one location for straightforward
review. The folders are complete source snapshots from the `default` branches of
my original course repositories.

## Start here

| Application | Language | Main application | Main source | Tests |
|---|---|---|---|---|
| GDA | Java | [`GatewayDeviceApp.java`](GDA/src/main/java/programmingtheiot/gda/app/GatewayDeviceApp.java) | [`GDA/src/main/java`](GDA/src/main/java) | [`GDA/src/test/java`](GDA/src/test/java) |
| CDA | Python | [`ConstrainedDeviceApp.py`](CDA/programmingtheiot/cda/app/ConstrainedDeviceApp.py) | [`CDA/programmingtheiot`](CDA/programmingtheiot) | [`CDA/tests`](CDA/tests) |

## Lab-by-lab code index

| Lab | Topic | CDA code | GDA code |
|---|---|---|---|
| 01 | Application setup | [`CDA application`](CDA/programmingtheiot/cda/app) | [`GDA application`](GDA/src/main/java/programmingtheiot/gda/app) |
| 02 | System performance | [`CDA system`](CDA/programmingtheiot/cda/system) | [`GDA system`](GDA/src/main/java/programmingtheiot/gda/system) |
| 03 | Data simulation | [`CDA simulation`](CDA/programmingtheiot/cda/sim) | — |
| 04 | Hardware emulation | [`CDA emulation`](CDA/programmingtheiot/cda/emulated) | — |
| 05 | Data integration | [`CDA data`](CDA/programmingtheiot/data) | [`GDA data`](GDA/src/main/java/programmingtheiot/data) |
| 06 | CDA MQTT client | [`MqttClientConnector.py`](CDA/programmingtheiot/cda/connection/MqttClientConnector.py) | — |
| 07 | GDA MQTT client | — | [`MqttClientConnector.java`](GDA/src/main/java/programmingtheiot/gda/connection/MqttClientConnector.java) |
| 08 | GDA CoAP server | — | [`CoapServerGateway.java`](GDA/src/main/java/programmingtheiot/gda/connection/CoapServerGateway.java) and [`handlers`](GDA/src/main/java/programmingtheiot/gda/connection/handlers) |
| 09 | GDA CoAP client | — | [`CoapClientConnector.java`](GDA/src/main/java/programmingtheiot/gda/connection/CoapClientConnector.java) and [`Lab 09 evidence`](GDA/docs/lab09) |
| 10 | Edge integration | [`CDA DeviceDataManager.py`](CDA/programmingtheiot/cda/app/DeviceDataManager.py) | [`GDA DeviceDataManager.java`](GDA/src/main/java/programmingtheiot/gda/app/DeviceDataManager.java) |
| 11 | Cloud integration | — | [`CloudClientConnector.java`](GDA/src/main/java/programmingtheiot/gda/connection/CloudClientConnector.java) and [`CloudClientConnectorTest.java`](GDA/src/test/java/programmingtheiot/integration/connection/CloudClientConnectorTest.java) |

## Important communication code

### CDA (Python)

- [`CDA/programmingtheiot/cda/app`](CDA/programmingtheiot/cda/app) — application and data manager
- [`CDA/programmingtheiot/cda/connection`](CDA/programmingtheiot/cda/connection) — MQTT and CoAP clients/server adapter
- [`CDA/programmingtheiot/cda/sim`](CDA/programmingtheiot/cda/sim) — simulated sensors and actuators
- [`CDA/programmingtheiot/cda/emulated`](CDA/programmingtheiot/cda/emulated) — emulated hardware adapters
- [`CDA/programmingtheiot/cda/system`](CDA/programmingtheiot/cda/system) — CPU, memory, and adapter managers

### GDA (Java)

- [`GDA/src/main/java/programmingtheiot/gda/app`](GDA/src/main/java/programmingtheiot/gda/app) — application and data manager
- [`GDA/src/main/java/programmingtheiot/gda/connection`](GDA/src/main/java/programmingtheiot/gda/connection) — MQTT, CoAP, persistence, SMTP, and cloud connectors
- [`GDA/src/main/java/programmingtheiot/gda/connection/handlers`](GDA/src/main/java/programmingtheiot/gda/connection/handlers) — CoAP handlers
- [`GDA/src/main/java/programmingtheiot/gda/system`](GDA/src/main/java/programmingtheiot/gda/system) — CPU and memory monitoring

## Configuration

- [`CDA/config/PiotConfig.props`](CDA/config/PiotConfig.props)
- [`GDA/config/PiotConfig.props`](GDA/config/PiotConfig.props)

Credentials and secrets are not included. Local services and account-specific
values must be configured before running integration tests.

## Original repositories

- [Original GDA repository](https://github.com/akinmide/gda-java-components)
- [Original CDA repository](https://github.com/akinmide/cda-python-components)

This combined repository is intended as a simple review location. The original
repositories retain the individual lab branches and full development history.

