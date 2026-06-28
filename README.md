# learn-jvm-performance-test

A minimal Spring Boot app for learning **Java virtual threads** and load testing with **Apache JMeter**, with optional profiling via **JDK Mission Control (JMC)**.

## What this demonstrates

- [**Virtual threads**](https://openjdk.org/jeps/444) (Project Loom, Java 21+): lightweight threads ideal for I/O-bound work
- [**Spring Boot 3.4**](https://spring.io/projects/spring-boot) with [`spring.threads.virtual.enabled=true`](https://docs.spring.io/spring-boot/reference/features/ephemeral.html#features.ephemeral.virtual-threads) so Tomcat handles each HTTP request on a virtual thread
- [**JMeter**](https://jmeter.apache.org/) load test using local blocking I/O (`/api/sleep`) plus optional [`/api/httpbin-delay`](https://httpbin.org/) for real outbound HTTP
- [**JMC**](https://jdk.java.net/jmc/) to observe JVM behavior (threads, memory, GC) while load tests run

With platform threads, 100 concurrent users each sleeping 50 ms would tie up 100 OS threads. With virtual threads, the JVM parks them cheaply and reuses a small pool of carrier threads.

## Prerequisites

| Tool | Version | Purpose | Download / docs |
|------|---------|---------|-----------------|
| **JDK** | 21+ | Run Spring Boot and JMeter | [Oracle JDK](https://www.oracle.com/java/technologies/downloads/) · [Eclipse Temurin](https://adoptium.net/) |
| **Maven** | 3.9+ | Build and run the app | [Apache Maven](https://maven.apache.org/download.cgi) · [Install guide](https://maven.apache.org/install.html) |
| **Apache JMeter** | 5.6+ | Load testing | [Download](https://jmeter.apache.org/download_jmeter.cgi) · [User manual](https://jmeter.apache.org/usermanual/index.html) |
| **JDK Mission Control (JMC)** | 9.1+ | JVM profiling during load tests | [OpenJDK build](https://jdk.java.net/jmc/9/) · [Oracle build](https://www.oracle.com/java/technologies/javase/products-jmc9-downloads.html) · [User guide](https://docs.oracle.com/en/java/java-components/jdk-mission-control/9/user-guide/) |

Also required:

- **Internet access** (optional) for manual testing of `/api/httpbin-delay`
- **Windows / macOS / Linux** — JMeter and JMC are cross-platform

### Install JMeter (manual zip)

JMeter is not bundled with this project. Download [`apache-jmeter-5.6.3.zip`](https://jmeter.apache.org/download_jmeter.cgi), extract it, and either:

1. Add `<install-dir>/bin` to your `PATH`, or
2. Set the full path in `src/main/resources/application.properties`:

```properties
app.jmeter.command=C:\\path\\to\\apache-jmeter-5.6.3\\bin\\jmeter.bat
```

Verify:

```bash
jmeter -v
```

### Install JMC

JMC is **not** included in the JDK. Download the standalone zip for your OS from [jdk.java.net/jmc](https://jdk.java.net/jmc/9/), extract it, and run:

- **Windows:** `bin\jmc.exe`
- **macOS / Linux:** `bin/jmc`

JMC requires **JDK 21+** on your machine (you already use it to run this app). See the [installation instructions](https://docs.oracle.com/en/java/java-components/jdk-mission-control/9/user-guide/installing-jdk-mission-control-supported-plugins.html).

> **Note:** JMC connects to the **JVM process**, not `http://localhost:8080`. In JMC, open **JVM Browser → Local JVM Processes → JvmPerformanceApplication**.

## Quick start

### 1. Run the app

```bash
mvn spring-boot:run
```

**Hot reload (DevTools):** keep `spring-boot:run` running, then after editing Java or resources run `mvn compile` in another terminal (or use your IDE **Build Project**). DevTools restarts the app automatically when compiled classes change. See [Spring Boot DevTools](https://docs.spring.io/spring-boot/reference/using/devtools.html).

Open **http://localhost:8080** in your browser and click **Run JMeter Load Test**. The page shows live output and links to the HTML report when done.

Verify virtual threads are in use:

```bash
curl http://localhost:8080/api/thread-info
```

Expected response (virtual thread names start with `tomcat-handler-`):

```json
{
  "threadName": "tomcat-handler-0",
  "virtualThread": true,
  "threadClass": "java.lang.VirtualThread"
}
```

### 2. Try the endpoints manually

| Endpoint | Purpose |
|----------|---------|
| `GET /` | Web UI — run JMeter with one click |
| `GET /api/hello` | Simple fast response |
| `GET /api/sleep?ms=100` | Simulates blocking I/O with `Thread.sleep` |
| `GET /api/httpbin-delay?seconds=1` | Real blocking HTTP call to [httpbin.org/delay](https://httpbin.org/delay/1) |
| `GET /api/thread-info` | Shows whether the request runs on a virtual thread |
| `GET /actuator/health` | [Health check](https://docs.spring.io/spring-boot/reference/actuator/endpoints.html#actuator.endpoints.health) |
| `GET /actuator/threaddump` | Thread dump during load (useful while JMeter runs) |
| `GET /actuator/metrics` | [Micrometer metrics](https://docs.spring.io/spring-boot/reference/actuator/metrics.html) |

### 3. Run the JMeter test plan

**From the web UI:** http://localhost:8080 → **Run JMeter Load Test**

**GUI:**

```bash
jmeter -t jmeter/virtual-threads-demo.jmx
```

Click the green **Start** button. Open **Summary Report** for aggregate stats.

**CLI (non-GUI, writes results to `jmeter/results/`):**

```bash
mkdir -p jmeter/results
jmeter -n -t jmeter/virtual-threads-demo.jmx -l jmeter/results/results.jtl -e -o jmeter/results/html-report
```

Open `jmeter/results/html-report/index.html` in a browser (also served at `/jmeter-report/index.html` when the app is running).

The plan runs **100 users**, **10 s ramp-up**, **10 loops** per user, calling:

1. `/api/hello`
2. `/api/sleep?ms=100` (local blocking I/O — no internet required)
3. `/api/thread-info`

### 4. Profile with JMC during a load test

1. Start the app: `mvn spring-boot:run`
2. Open JMC → **JVM Browser** → double-click **JvmPerformanceApplication**
3. Start the JMeter test (web UI or CLI)
4. In JMC, inspect **MBean Browser** (threads, memory) or start a [**Flight Recorder**](https://docs.oracle.com/en/java/java-components/jdk-mission-control/9/user-guide/using-jdk-flight-recorder.html) recording

Optional — record to a file on startup:

```bash
mvn spring-boot:run "-Dspring-boot.run.jvmArguments=-XX:StartFlightRecording=filename=recording.jfr,dumponexit=true"
```

Open `recording.jfr` in JMC via **File → Open File**.

Terminal-only alternative without the GUI:

```bash
jps -l
jcmd <pid> JFR.start name=loadtest settings=profile filename=loadtest.jfr
# run JMeter…
jcmd <pid> JFR.stop name=loadtest
```

## Learning experiment: virtual vs platform threads

To compare behavior, disable virtual threads in `src/main/resources/application.properties`:

```properties
spring.threads.virtual.enabled=false
```

Restart the app and re-run the same JMeter plan. Watch:

- Response times under load (Summary Report / HTML dashboard)
- Error rate if thread pool is exhausted
- `GET /actuator/threaddump` — many `http-nio-8080-exec-*` platform threads vs fewer carrier threads with virtual threads
- JMC thread and CPU views during the run

Re-enable virtual threads when done:

```properties
spring.threads.virtual.enabled=true
```

More reading: [Virtual Threads (JEP 444)](https://openjdk.org/jeps/444) · [Spring Boot virtual threads](https://docs.spring.io/spring-boot/reference/features/ephemeral.html#features.ephemeral.virtual-threads)

## Run tests

```bash
mvn test
```

## Project layout

```
src/main/java/com/learn/jvmperf/
  JvmPerformanceApplication.java   # Spring Boot entry point
  jmeter/
    JmeterController.java            # REST API to trigger JMeter
    JmeterRunService.java            # Runs JMeter as a subprocess
  web/
    DemoController.java              # REST endpoints
    HttpBinClient.java               # Outbound HTTP to httpbin.org
  config/
    HttpClientConfig.java            # RestClient bean for httpbin
    WebConfig.java                   # Serves JMeter HTML report
src/main/resources/static/
  index.html                         # Web UI
jmeter/
  virtual-threads-demo.jmx         # JMeter test plan
```

## Next steps

- Increase JMeter threads (e.g. 500–1000) and observe when platform threads struggle
- Compare `/api/sleep` vs `/api/httpbin-delay` manually (httpbin is optional; not used in the default JMeter plan)
- Profile with JMC or [VisualVM](https://visualvm.github.io/) during a JMeter run
- Try `-XX:+UnlockDiagnosticVMOptions -XX:+PrintVirtualThreadStatistics` on the JVM for virtual thread metrics ([JVM command-line options](https://docs.oracle.com/en/java/javase/21/docs/specs/man/java.html))
