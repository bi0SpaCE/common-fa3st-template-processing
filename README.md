# Common FA³ST Template Processing Library

A FA³ST Service `SubmodelTemplateProcessor` for [bi0SpaCE](https://bi0space.com) Process/Batch digital twin submodels. It wires live sensor data of processor implementors (DCOF, MQTT + REST), registers service operations (e.g., `CreateBatchDT`, SCES, Digital Tagging, Material Flow Tracing), and instantiates AAS artifacts from a user-defined, [AAS templating language](https://github.com/bi0SpaCE/common-aas-templating-engine)-enhanced template.

## Usage

> [!IMPORTANT]
> This repository is an internal library and should not be used as a direct dependency, except if you want to develop a custom templating processor. To use bi0SpaCE, use [dpp-creator](https://github.com/bi0SpaCE/dpp-creator) or [batch-dt-creator](https://github.com/bi0SpaCE/batch-dt-creator).

Requirements:
- JDK 21 (tested with JDK 21.0.12)
- Maven >= 3.9.9 (tested with maven 3.9.9)
- A GitHub personal access token (PAT, explained below)

The processor is configured centrally; as an end user you work with AAS data only. The exact semantic IDs and idShorts of all recognized elements are defined in [Constants.java](src/main/java/eu/bi0space/dt/faaast/service/smt/process/Constants.java); ready-to-use example templates ship in [src/main/resources](src/main/resources) and matching HTTP requests in [usage/bruno-collection](usage/bruno-collection).

### 1. Author the Process submodel

Create a submodel with semantic ID `https://bi0space.com/aas/smt/Process/` (kind `Instance`) and fill it with:

- **Live process values**: properties (semantic ID `.../smt/Process/Property`) carrying a `SensorProvided` qualifier whose value links the property to a sensor stream as `[sensorId]:[metric]`; the processor subscribes to DCOF and keeps the values updated.
- **Services**: a `Services` collection with operations (e.g. SCES). `ServiceExecution` qualifiers (`UserTriggered`, `Async`, `Singleton`, `BatchLevel`) control how each operation is registered; operation inputs can be computed via `Expression` qualifiers, e.g. `INTEGRAL(${path:Power},h)`.
- **`CreateBatchDT` operation**: inputs `BatchID`, `Start`, `End`, `OutputAmount`, `OutputUnit`; output `BatchEndpoint`.
- **`BatchDTTemplate` blob**: an embedded AASX that defines the batch digital twin (see below).

### 2. Define the Batch DT template

The `BatchDTTemplate` blob contains a submodel (semantic ID `https://bi0space.com/aas/smt/Batch/`) that is instantiated for every batch. Fixed elements (`BatchNo`, `Start`, `End`, `OutputUnit`, `OutputAmount`, `UserProvidedProperties`-list) are filled using the CreateBatch operation from the process; all other properties declare where their value comes from via qualifiers:

Computed per batch — `Expression` qualifier (type = target field, value = template expression), e.g.:

```json
{
	"idShort": "MaxTemperature",
	"modelType": "Property",
	"valueType": "xs:double",
	"qualifiers": [
		{
			"semanticId": {
				"type": "ExternalReference",
				"keys": [
					{ "type": "GlobalReference", "value": "https://bi0space.com/aas/smt/template/qualifier/Expression" }
				]
			},
			"kind": "ValueQualifier",
			"type": "value",
			"valueType": "xs:string",
			"value": "MAX(${process:TemperatureZone1}, ${process:TemperatureZone2}, ${process:TemperatureZone3})"
		}
	]
}
```

Supplied at batch creation — `UserProvided` qualifier; required values are passed in the `UserProvidedProperties` argument of `CreateBatchDT` (if missing, the operation reports them back via its `UserProvidedProperties` output).

### 3. Upload and create batches

Upload the submodel to the FA³ST service (e.g. `POST /submodels`) — the processor activates automatically on upload — then invoke `CreateBatchDT`:

```json
{
	"inputArguments": {
		"BatchID": "42",
		"Start": "2026-11-26T08:00:00Z",
		"End": "2026-11-26T09:30:00Z",
		"OutputAmount": "120",
		"OutputUnit": "m2"
	}
}
```

The processor instantiates a batch DT from the template (evaluating all expressions, fetching sensor data for the batch interval), persists it as a new AAS, and returns its `BatchEndpoint`. The batch DT offers the same live-value mechanism as well as `CreateDPP` and tag generation via the configured Digital Tagging service.

## Template Expressions

Expressions are evaluated by the aas-templating-engine; see its README for the full grammar. A few examples:

| Expression | Description |
| --- | --- |
| `${batch:PowerAggregate}` | Current value of a process property |
| `MAX(${process:TemperatureZone1}, ${process:TemperatureZone2})` | Aggregate over live values |
| `INTEGRAL(${process:Power},h)` | Integration over time, e.g. energy consumption |
| `${service:Sensor(id='6c55c2da...',property='abcde...')}` | Sensor time series from DCOF |
| `${service:SCES():CO2eq}` | Service call, selecting an element of the result |
| `${this:Start}` | Reference to another element of the batch being created |

## Running a Service

The aas-templating-engine is resolved from the bi0SpaCE GitHub Packages registry. Configure your `~/.m2/settings.xml` with a personal access token (`read:packages`) for the server id `github`, following the [GitHub Packages Maven guide](https://docs.github.com/en/packages/working-with-a-github-packages-registry/working-with-the-apache-maven-registry), then build (`mvn clean install`). There is no main class — see `ManualRunnerTest` for wiring the processor into a FA³ST service, and [usage/assets/docker-compose.yml](usage/assets/docker-compose.yml) for the accompanying demo services.

## Test Fixtures

The fixtures are published as a second artifact with classifier `tests` and can be reused by projects building on this library. They cover the `eu.bi0space.template.processing.fixture` package only: `HttpServerFixture` (generic HTTP stub with arbitrary routes and assertions on received requests), `DCOFHttpServerFixture`/`TimeSeriesElement` (sensor data stub), `ServiceContextFixture`/`PersistenceListener` (FA³ST `ServiceContext` mock with an in-memory persistence and a running HTTP endpoint), and `AasFixture` (AAS element builders).

```xml
<dependency>
	<groupId>eu.bi0space</groupId>
	<artifactId>common-fa3st-template-processing</artifactId>
	<version>0.5.0-SNAPSHOT</version>
	<type>test-jar</type>
	<scope>test</scope>
</dependency>
```

Test-scoped dependencies are not transitive: the consuming project must declare `junit:junit` (the HTTP fixtures extend the JUnit 4 `ExternalResource` rule) and `org.mockito:mockito-core` itself.

## Changelog

<!--changelog-anchor-->
<!--start:changelog-header-->
## 0.5.0-SNAPSHOT (current development version)<!--end:changelog-header-->
