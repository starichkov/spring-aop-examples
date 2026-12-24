package dev.starichkov.java.spring.aop;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class ContainerIT {

    private static final Path WAR_FILE = Path.of("target", "spring-aop-examples.war").toAbsolutePath();
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    @Container
    static final GenericContainer<?> TOMCAT = new GenericContainer<>(
            DockerImageName.parse(System.getProperty("tomcat.image", "tomcat:11.0.29-jdk25-temurin")))
            .withExposedPorts(8080)
            .withCopyFileToContainer(
                    MountableFile.forHostPath(WAR_FILE),
                    "/usr/local/tomcat/webapps/spring-aop-examples.war")
            .waitingFor(Wait.forHttp("/spring-aop-examples/")
                    .forPort(8080)
                    .forStatusCode(200))
            .withStartupTimeout(Duration.ofMinutes(3));

    @Container
    static final GenericContainer<?> WILDFLY = new GenericContainer<>(
            DockerImageName.parse(System.getProperty(
                    "wildfly.image", "openeuler/wildfly:41.0.1-oe2403sp4")))
            .withExposedPorts(8080)
            .withCopyFileToContainer(
                    MountableFile.forHostPath(WAR_FILE),
                    "/opt/wildfly/standalone/deployments/spring-aop-examples.war")
            .waitingFor(Wait.forHttp("/spring-aop-examples/")
                    .forPort(8080)
                    .forStatusCode(200))
            .withStartupTimeout(Duration.ofMinutes(3));

    private static final List<GenericContainer<?>> SERVERS = List.of(TOMCAT, WILDFLY);

    @Test
    void warFileIsAvailable() {
        assertTrue(Files.isRegularFile(WAR_FILE), "The integration test requires the packaged WAR");
    }

    @Test
    void indexEndpointReturnsWelcomePage() throws IOException, InterruptedException {
        for (GenericContainer<?> server : SERVERS) {
            HttpResponse<String> response = get(server, "/");

            assertEquals(200, response.statusCode(), server.getDockerImageName());
            assertTrue(response.body().contains("Hello, Spring!"), server.getDockerImageName());
        }
    }

    @Test
    void afterReturningEndpointPropagatesRequestParameter() throws IOException, InterruptedException {
        for (GenericContainer<?> server : SERVERS) {
            HttpResponse<String> response = get(server, "/afterReturning?id=100500");

            assertEquals(200, response.statusCode(), server.getDockerImageName());
            assertTrue(response.body().contains("Hello, After Returning Aspect!"), server.getDockerImageName());
            assertTrue(response.body().contains("ID: 100500"), server.getDockerImageName());
        }
    }

    @Test
    void afterThrowingEndpointReturnsServerError() throws IOException, InterruptedException {
        for (GenericContainer<?> server : SERVERS) {
            assertEquals(500, get(server, "/afterThrowing").statusCode(), server.getDockerImageName());
        }
    }

    @Test
    void afterThrowingNoneEndpointReturnsView() throws IOException, InterruptedException {
        for (GenericContainer<?> server : SERVERS) {
            HttpResponse<String> response = get(server, "/afterThrowingNone");

            assertEquals(200, response.statusCode(), server.getDockerImageName());
            assertTrue(response.body().contains("Hello, After Throwing (None) Aspect!"),
                    server.getDockerImageName());
        }
    }

    @Test
    void aroundEndpointReturnsView() throws IOException, InterruptedException {
        for (GenericContainer<?> server : SERVERS) {
            HttpResponse<String> response = get(server, "/around");

            assertEquals(200, response.statusCode(), server.getDockerImageName());
            assertTrue(response.body().contains("<html>"), server.getDockerImageName());
        }
    }

    @Test
    void aroundEndpointPropagatesPathAndQueryParameters() throws IOException, InterruptedException {
        for (GenericContainer<?> server : SERVERS) {
            HttpResponse<String> response = get(server, "/around/777?id=100500");

            assertEquals(200, response.statusCode(), server.getDockerImageName());
            assertTrue(response.body().contains("Hello, Around Aspect!"), server.getDockerImageName());
            assertTrue(response.body().contains("777"), server.getDockerImageName());
            assertTrue(response.body().contains("ID: 100500"), server.getDockerImageName());
        }
    }

    private static HttpResponse<String> get(GenericContainer<?> server, String path)
            throws IOException, InterruptedException {
        URI uri = URI.create("http://" + server.getHost() + ":" + server.getMappedPort(8080)
                + "/spring-aop-examples" + path);
        HttpRequest request = HttpRequest.newBuilder(uri).GET().build();
        return HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }
}