package ma.ensa.smartcampus;

import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import ma.ensa.smartcampus.model.User;
import ma.ensa.smartcampus.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RouterTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private HttpServer server;
    private String session;

    @BeforeEach void start() throws IOException {
        var routes = SmartCampusApp.routes();
        routes.get("/offline", x -> { throw new SQLException("private database details", "08001"); });
        routes.get("/unexpected", x -> { throw new IllegalStateException("private application details"); });
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", routes);
        server.start();
    }

    @AfterEach void stop() {
        SessionManager.invalidateSession(session);
        server.stop(0);
    }

    private void signIn(String role) {
        session = SessionManager.createSession(new User(12, "test@usms.ac.ma", role, "Test", "Alex", null, null));
    }

    private HttpRequest.Builder request(String path) {
        var uri = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
        var builder = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(5));
        if (session != null) builder.header("Cookie", "SESSIONID=" + session);
        return builder;
    }

    private HttpResponse<String> send(HttpRequest.Builder request, int status) throws Exception {
        var response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), response.uri().toString());
        if (status >= 400 && !response.request().method().equals("HEAD")) {
            var error = JsonParser.parseString(response.body()).getAsJsonObject();
            assertEquals(status, error.get("status").getAsInt());
            assertFalse(error.get("message").getAsString().isBlank());
        }
        return response;
    }

    @Test void unknownPathsNeverMatchByPrefix() throws Exception {
        for (String path : new String[]{"/health/missing", "/login/missing", "/dashboard/admin/missing",
                "/api/v1/unknown", "/api/v1/grades/x", "/api/v1/week/abc", "/api/v1/bookings/0"}) {
            send(request(path), 404);
        }
    }

    @Test void methodChecksPrecedeAuthenticationAndReportAllowedMethods() throws Exception {
        send(request("/ready").POST(HttpRequest.BodyPublishers.noBody()), 405);
        send(request("/api/v1/rooms").DELETE(), 405);
        send(request("/api/v1/bookings/123"), 405);
        var attendance = send(request("/api/v1/attendance"), 405);
        assertEquals("POST", attendance.headers().firstValue("Allow").orElseThrow());
        var grades = send(request("/api/v1/grades").DELETE(), 405);
        var allow = grades.headers().firstValue("Allow").orElseThrow();
        assertEquals(Set.of("GET", "POST", "HEAD"), Set.of(allow.split(", *")));
    }

    @Test void onlyExactLogoutInvalidatesSession() throws Exception {
        send(request("/api/v1/session"), 401);
        send(request("/api/v1/dashboard"), 401);
        signIn("ETUDIANT");
        send(request("/logout/missing"), 404);
        send(request("/logout").method("HEAD", HttpRequest.BodyPublishers.noBody()), 405);
        var profile = send(request("/api/v1/session"), 200);
        assertEquals("no-store", profile.headers().firstValue("Cache-Control").orElseThrow());
        assertEquals(12, JsonParser.parseString(profile.body()).getAsJsonObject().get("id").getAsInt());
        var denied = send(request("/dashboard/admin"), 302);
        assertEquals("/login", denied.headers().firstValue("Location").orElseThrow());
        send(request("/logout"), 302);
        send(request("/api/v1/session"), 401);
    }

    @Test void invalidInputIsRejectedBeforeDatabaseAccess() throws Exception {
        signIn("PROFESSEUR");
        send(request("/login").POST(HttpRequest.BodyPublishers.ofString("email=%zz")), 400);
        send(request("/api/v1/grades").POST(HttpRequest.BodyPublishers.ofString("{}")), 403);
        for (String path : new String[]{"/api/v1/grades", "/api/v1/attendance", "/api/v1/bookings"}) {
            for (String invalid : new String[]{"null", "{", "{} trailing", "{}"}) {
                send(request(path).header("X-SmartCampus", "1").POST(HttpRequest.BodyPublishers.ofString(invalid)), 400);
            }
            var oversized = HttpRequest.BodyPublishers.ofString("x".repeat(1025));
            send(request(path).header("X-SmartCampus", "1").POST(oversized), 413);
        }
        send(request("/api/v1/bookings/999999999999").header("X-SmartCampus", "1").DELETE(), 400);
    }

    @Test void protectedReadsAndWritesCheckSessionAndRoleFirst() throws Exception {
        var empty = HttpRequest.BodyPublishers.noBody();
        for (String path : new String[]{"/api/v1/week/0", "/api/v1/rooms", "/api/v1/grades"}) {
            send(request(path), 401);
        }
        send(request("/api/v1/bookings").POST(empty), 401);
        send(request("/api/v1/bookings/1").DELETE(), 401);
        signIn("ETUDIANT");
        send(request("/api/v1/bookings").POST(empty), 403);
        send(request("/api/v1/bookings/1").DELETE(), 403);
        for (String path : new String[]{"/api/v1/attendance", "/api/v1/grades"}) {
            send(request(path).header("X-SmartCampus", "1").POST(empty), 403);
        }
    }

    @Test void refusesUnrecognizedRolesAndWrongDashboard() throws Exception {
        signIn("UNKNOWN");
        send(request("/api/v1/session"), 403);
        send(request("/api/v1/dashboard"), 403);
        send(request("/api/v1/rooms"), 403);
        send(request("/dashboard/etudiant"), 302);
    }

    @Test void rejectsInvalidDatesAndGradesBeforePersistence() throws Exception {
        signIn("PROFESSEUR");
        send(request("/api/v1/bookings").header("X-SmartCampus", "1")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"room":1,"hour":9,"day":"2026-02-30"}
                        """)), 400);
        send(request("/api/v1/attendance").header("X-SmartCampus", "1")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"session":1,"student":1,"date":"not-a-date","status":"Présent"}
                        """)), 400);
        for (String value : new String[]{"null", "-1", "21", "0.001"}) {
            String payload = """
                    {"course":1,"student":1,"cc":12,"tp":20,"exam":0,"result":%s}
                    """.formatted(value);
            send(request("/api/v1/grades").header("X-SmartCampus", "1")
                    .POST(HttpRequest.BodyPublishers.ofString(payload)), 400);
        }
    }

    @Test void internalErrorsReturnGenericMessages() throws Exception {
        assertFalse(send(request("/offline"), 503).body().contains("private"));
        assertFalse(send(request("/unexpected"), 500).body().contains("private"));
        assertEquals("", send(request("/health").method("HEAD", HttpRequest.BodyPublishers.noBody()), 200).body());
    }
}
