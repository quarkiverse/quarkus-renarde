package io.quarkiverse.renarde.test;

import java.net.URL;

import jakarta.ws.rs.Path;

import org.hamcrest.Matchers;
import org.jboss.resteasy.reactive.RestPath;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.EmptyAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.renarde.Controller;
import io.quarkus.test.QuarkusExtensionTest;
import io.quarkus.test.common.http.TestHTTPResource;
import io.restassured.RestAssured;

/**
 * Redirecting to an endpoint which returns a long or a double: those return values take two stack slots, which the
 * rewriting of {@code this.method(…)} calls must take into account when discarding the target.
 */
public class ControllerWideReturnRedirectTest {

    @RegisterExtension
    static final QuarkusExtensionTest config = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addClasses(MyController.class)
                    .addAsManifestResource(EmptyAsset.INSTANCE, "beans.xml"));

    @TestHTTPResource
    URL url;

    @Test
    public void testRedirectLong() {
        redirect("/redirect/long", "MyController/longResult/5");
        redirect("/redirect/class-long", "MyController/longResult/5");
    }

    @Test
    public void testRedirectDouble() {
        redirect("/redirect/double", "MyController/doubleResult/1.5");
        redirect("/redirect/class-double", "MyController/doubleResult/1.5");
    }

    private void redirect(String endpoint, String expectedLocationSuffix) {
        RestAssured.given().redirects().follow(false)
                .when().get(endpoint).then()
                .statusCode(303)
                .header("Location", Matchers.is(url + expectedLocationSuffix));
    }

    public static class MyController extends Controller {

        public long longResult(@RestPath long id) {
            return id;
        }

        public double doubleResult(@RestPath double id) {
            return id;
        }

        @Path("/redirect/long")
        public void redirectLong() {
            longResult(5L);
        }

        @Path("/redirect/double")
        public void redirectDouble() {
            doubleResult(1.5);
        }

        @Path("/redirect/class-long")
        public void redirectClassLong() {
            redirect(MyController.class).longResult(5L);
        }

        @Path("/redirect/class-double")
        public void redirectClassDouble() {
            redirect(MyController.class).doubleResult(1.5);
        }
    }
}
