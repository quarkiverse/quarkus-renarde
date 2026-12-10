package io.quarkiverse.renarde.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.ws.rs.Path;

import org.hamcrest.Matchers;
import org.jboss.resteasy.reactive.RestPath;
import org.jboss.resteasy.reactive.RestQuery;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.EmptyAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.renarde.Controller;
import io.quarkiverse.renarde.router.Router;
import io.quarkus.test.QuarkusExtensionTest;
import io.quarkus.test.common.http.TestHTTPResource;
import io.restassured.RestAssured;

/**
 * Tests the synthetic static methods that the {@code ControllerVisitor} adds to every controller method:
 * <ul>
 * <li>{@code __uri$name(boolean absolute, params…)}: builds the URI of the endpoint</li>
 * <li>{@code __urivarargs$name$hash(boolean absolute, Object… params)}: the lenient variant used by
 * {@code Router.getURI} and by Qute, which converts the values and defaults the missing ones</li>
 * <li>{@code __redirect$name(params…)}: redirects to the endpoint, used for {@code this.name(…)} and
 * {@code redirect(Controller.class).name(…)} calls</li>
 * </ul>
 * Whatever generates them must keep their shape (names, access flags, signatures) and behaviour.
 */
public class ControllerSyntheticMethodsTest {

    @RegisterExtension
    static final QuarkusExtensionTest config = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addClasses(MyController.class, OtherController.class)
                    .addAsManifestResource(EmptyAsset.INSTANCE, "beans.xml"));

    @TestHTTPResource
    URL url;

    // Structure of the generated methods

    @Test
    public void testGeneratedMethodsShape() throws Exception {
        // two public params, one query and one path
        Method uri = findOne("__uri$undeclared");
        assertSynthetic(uri);
        assertEquals(URI.class, uri.getReturnType());
        assertEquals(List.of(boolean.class, String.class, String.class), Arrays.asList(uri.getParameterTypes()));

        Method varargs = findOne("__urivarargs$undeclared$");
        assertSynthetic(varargs);
        assertTrue(varargs.isVarArgs(), "varargs method must be varargs");
        assertEquals(URI.class, varargs.getReturnType());
        assertEquals(List.of(boolean.class, Object[].class), Arrays.asList(varargs.getParameterTypes()));

        Method redirect = findOne("__redirect$undeclared");
        assertSynthetic(redirect);
        // same signature as the target, so callers can be rewritten in place
        assertEquals(String.class, redirect.getReturnType());
        assertEquals(List.of(String.class, String.class), Arrays.asList(redirect.getParameterTypes()));

        // wide primitives, optional and boxed parameters keep their types
        uri = findOne("__uri$wide");
        assertSynthetic(uri);
        assertEquals(List.of(boolean.class, long.class, double.class, Optional.class, String.class),
                Arrays.asList(uri.getParameterTypes()));
        redirect = findOne("__redirect$wide");
        assertEquals(List.of(long.class, double.class, Optional.class, String.class),
                Arrays.asList(redirect.getParameterTypes()));
        assertEquals(void.class, redirect.getReturnType());

        // the redirect method returns the same type as the endpoint
        assertEquals(boolean.class, findOne("__redirect$booleanResult").getReturnType());
        assertEquals(byte.class, findOne("__redirect$byteResult").getReturnType());
        assertEquals(short.class, findOne("__redirect$shortResult").getReturnType());
        assertEquals(char.class, findOne("__redirect$charResult").getReturnType());
        assertEquals(int.class, findOne("__redirect$intResult").getReturnType());
        assertEquals(float.class, findOne("__redirect$floatResult").getReturnType());
        assertEquals(void.class, findOne("__redirect$voidResult").getReturnType());

        // non-public methods are not endpoints: no synthetic methods
        assertEquals(0, countMethods(MyController.class, "__uri$notAnEndpoint"));
        assertEquals(0, countMethods(MyController.class, "__redirect$notAnEndpoint"));
        // each controller gets the methods for its own public methods only
        assertEquals(1, countMethods(OtherController.class, "__uri$other"));
        assertEquals(0, countMethods(MyController.class, "__uri$other"));
    }

    private static void assertSynthetic(Method method) {
        assertTrue(method.isSynthetic(), method + " should be synthetic");
        assertTrue(Modifier.isPublic(method.getModifiers()), method + " should be public");
        assertTrue(Modifier.isStatic(method.getModifiers()), method + " should be static");
    }

    private static Method findOne(String prefix) {
        List<Method> methods = Arrays.stream(MyController.class.getDeclaredMethods())
                .filter(m -> m.getName().equals(prefix) || (prefix.endsWith("$") && m.getName().startsWith(prefix)))
                .toList();
        assertEquals(1, methods.size(), "Methods for " + prefix + ": " + methods);
        return methods.get(0);
    }

    private static int countMethods(Class<?> controller, String name) {
        return (int) Arrays.stream(controller.getDeclaredMethods())
                .filter(m -> m.getName().equals(name))
                .count();
    }

    // __uri$ and __urivarargs$ via Router.getURI

    @Test
    public void testUndeclaredPathParam() {
        // the path param is appended to the path when it is not declared in @Path
        get("/uri/undeclared", "/MyController/undeclared/a%20b?q=c%26d");
    }

    @Test
    public void testDeclaredPathParam() {
        // the path param is already in the @Path, in the middle
        get("/uri/declared", "/declared/a%20b/sub?q=c");
    }

    @Test
    public void testMissingVarargsAreDefaulted() {
        // path param given, the query param is missing: null, so it is omitted
        get("/uri/missing-query", "/MyController/undeclared/a");
    }

    @Test
    public void testNullQueryIsOmitted() {
        get("/uri/null-query", "/MyController/undeclared/a");
    }

    @Test
    public void testPrimitiveDefaults() {
        // every missing primitive is defaulted, Optional is empty so omitted, and Strings are null so omitted
        get("/uri/defaults",
                "/MyController/defaults?b=false&by=0&s=0&c=%00&i=0&l=0&f=0.0&d=0.0");
    }

    @Test
    public void testWideParameters() {
        // long and double take two slots each, so the following parameters must be read from the right slots
        get("/uri/wide", "/MyController/wide/1?b=2.5&c=3&d=x");
        // Optional is also accepted as-is, and absent when empty
        get("/uri/wide-optional", "/MyController/wide/1?b=2.5&c=3&d=x");
        get("/uri/wide-empty-optional", "/MyController/wide/1?b=2.5&d=x");
    }

    @Test
    public void testAbsolute() {
        RestAssured.when().get("/uri/absolute").then().statusCode(200)
                .body(Matchers.is(url + "MyController/undeclared/a?q=b"));
    }

    @Test
    public void testOtherController() {
        get("/uri/other", "/OtherController/other/1?q=2");
    }

    // __redirect$

    @Test
    public void testRedirectVoid() {
        redirect("/redirect/void", "MyController/voidResult/a?q=b");
    }

    @Test
    public void testRedirectObject() {
        redirect("/redirect/object", "MyController/undeclared/a%20b?q=c");
    }

    @Test
    public void testRedirectWideParameters() {
        redirect("/redirect/wide", "MyController/wide/1?b=2.5&c=3&d=x");
    }

    @Test
    public void testRedirectDeclaredPathParam() {
        redirect("/redirect/declared", "declared/a/sub?q=b");
    }

    @Test
    public void testRedirectWithNonVoidReturnTypes() {
        // calling an endpoint which returns something: the discarded return value must not unbalance the stack
        redirect("/redirect/boolean", "MyController/booleanResult/true");
        redirect("/redirect/byte", "MyController/byteResult/5");
        redirect("/redirect/short", "MyController/shortResult/6");
        redirect("/redirect/char", "MyController/charResult/c");
        redirect("/redirect/int", "MyController/intResult/7");
        redirect("/redirect/float", "MyController/floatResult/1.5");
    }

    @Test
    public void testRedirectViaClass() {
        // redirect(MyController.class).method(…) goes the same way
        redirect("/redirect/class-void", "MyController/voidResult/a?q=b");
        redirect("/redirect/class-object", "MyController/undeclared/a%20b?q=c");
        redirect("/redirect/class-int", "MyController/intResult/7");
    }

    @Test
    public void testBeforeRedirectHookIsCalled() {
        int before = Integer.parseInt(RestAssured.when().get("/hook-count").then().statusCode(200).extract().body().asString());
        redirect("/redirect/void", "MyController/voidResult/a?q=b");
        redirect("/redirect/class-void", "MyController/voidResult/a?q=b");
        // calling via an endpoint-less method does not redirect, so does not call the hook
        RestAssured.when().get("/no-redirect").then().statusCode(200);
        int after = Integer.parseInt(RestAssured.when().get("/hook-count").then().statusCode(200).extract().body().asString());
        assertEquals(before + 2, after);
    }

    private void get(String endpoint, String expected) {
        RestAssured.when().get(endpoint).then().statusCode(200).body(Matchers.is(expected));
    }

    private void redirect(String endpoint, String expectedLocationSuffix) {
        RestAssured.given().redirects().follow(false)
                .when().get(endpoint).then()
                .statusCode(303)
                .header("Location", Matchers.is(url + expectedLocationSuffix));
    }

    public static class OtherController extends Controller {
        public String other(@RestPath int id, @RestQuery int q) {
            return "other";
        }
    }

    public static class MyController extends Controller {

        static final AtomicInteger hookCount = new AtomicInteger();

        @Override
        protected void beforeRedirect() {
            hookCount.incrementAndGet();
        }

        @Path("/hook-count")
        public String hookCount() {
            return String.valueOf(hookCount.get());
        }

        // Targets: methods we get the URIs of, and redirect to

        public String undeclared(@RestPath String id, @RestQuery String q) {
            return "undeclared";
        }

        @Path("/declared/{id}/sub")
        public String declared(@RestPath String id, @RestQuery String q) {
            return "declared";
        }

        public void wide(@RestPath long a, @RestQuery double b, @RestQuery Optional<Long> c, @RestQuery String d) {
        }

        public void defaults(@RestQuery boolean b, @RestQuery byte by, @RestQuery short s, @RestQuery char c,
                @RestQuery int i, @RestQuery long l, @RestQuery float f, @RestQuery double d, @RestQuery Optional<String> o,
                @RestQuery String str) {
        }

        public void voidResult(@RestPath String id, @RestQuery String q) {
        }

        public boolean booleanResult(@RestPath boolean id) {
            return id;
        }

        public byte byteResult(@RestPath byte id) {
            return id;
        }

        public short shortResult(@RestPath short id) {
            return id;
        }

        public char charResult(@RestPath char id) {
            return id;
        }

        public int intResult(@RestPath int id) {
            return id;
        }

        public float floatResult(@RestPath float id) {
            return id;
        }

        // not a public method: no endpoint, so no synthetic methods
        protected String notAnEndpoint() {
            return "no";
        }

        // Router.getURI callers (each a different URI building scenario)

        @Path("/uri/undeclared")
        public String uriUndeclared() {
            return Router.getURI(MyController::undeclared, "a b", "c&d").toString();
        }

        @Path("/uri/declared")
        public String uriDeclared() {
            return Router.getURI(MyController::declared, "a b", "c").toString();
        }

        @Path("/uri/missing-query")
        public String uriMissingQuery() {
            return Router.getURI(MyController::undeclared, "a").toString();
        }

        @Path("/uri/null-query")
        public String uriNullQuery() {
            return Router.getURI(MyController::undeclared, "a", null).toString();
        }

        @Path("/uri/defaults")
        public String uriDefaults() {
            return Router.getURI(MyController::defaults).toString();
        }

        @Path("/uri/wide")
        public String uriWide() {
            return Router.getURI(MyController::wide, 1L, 2.5, 3L, "x").toString();
        }

        @Path("/uri/wide-optional")
        public String uriWideOptional() {
            return Router.getURI(MyController::wide, 1L, 2.5, Optional.of(3L), "x").toString();
        }

        @Path("/uri/wide-empty-optional")
        public String uriWideEmptyOptional() {
            return Router.getURI(MyController::wide, 1L, 2.5, Optional.empty(), "x").toString();
        }

        @Path("/uri/absolute")
        public String uriAbsolute() {
            return Router.getAbsoluteURI(MyController::undeclared, "a", "b").toString();
        }

        @Path("/uri/other")
        public String uriOther() {
            return Router.getURI(OtherController::other, 1, 2).toString();
        }

        // this.method(…) redirects

        @Path("/redirect/void")
        public void redirectVoid() {
            voidResult("a", "b");
        }

        @Path("/redirect/object")
        public void redirectObject() {
            undeclared("a b", "c");
        }

        @Path("/redirect/wide")
        public void redirectWide() {
            wide(1L, 2.5, Optional.of(3L), "x");
        }

        @Path("/redirect/declared")
        public void redirectDeclared() {
            declared("a", "b");
        }

        @Path("/redirect/boolean")
        public void redirectBoolean() {
            booleanResult(true);
        }

        @Path("/redirect/byte")
        public void redirectByte() {
            byteResult((byte) 5);
        }

        @Path("/redirect/short")
        public void redirectShort() {
            shortResult((short) 6);
        }

        @Path("/redirect/char")
        public void redirectChar() {
            charResult('c');
        }

        @Path("/redirect/int")
        public void redirectInt() {
            intResult(7);
        }

        @Path("/redirect/float")
        public void redirectFloat() {
            floatResult(1.5f);
        }

        // redirect(Class).method(…) redirects

        @Path("/redirect/class-void")
        public void redirectClassVoid() {
            redirect(MyController.class).voidResult("a", "b");
        }

        @Path("/redirect/class-object")
        public void redirectClassObject() {
            redirect(MyController.class).undeclared("a b", "c");
        }

        @Path("/redirect/class-int")
        public void redirectClassInt() {
            redirect(MyController.class).intResult(7);
        }

        // not a redirect: only calls a non-public method
        @Path("/no-redirect")
        public String noRedirect() {
            return notAnEndpoint();
        }
    }
}
