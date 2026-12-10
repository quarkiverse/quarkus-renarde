package io.quarkiverse.renarde.oidc.test;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.apache.http.Header;
import org.apache.http.client.CookieStore;
import org.apache.http.cookie.Cookie;
import org.apache.http.cookie.CookieOrigin;
import org.apache.http.cookie.CookieSpec;
import org.apache.http.cookie.MalformedCookieException;
import org.apache.http.impl.client.BasicCookieStore;
import org.apache.http.impl.cookie.RFC6265StrictSpec;
import org.apache.http.message.BasicHeader;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

/**
 * A RestAssured filter that keeps the cookies of responses and sends them back on the next requests.
 * This was a fix for <a href="https://github.com/rest-assured/rest-assured/issues/1430">RestAssured issue 1430</a>.
 *
 * @deprecated RestAssured's own {@link io.restassured.filter.cookie.CookieFilter} now does the same
 *             (including {@link io.restassured.filter.cookie.CookieFilter#getCookieStore()}), so replace
 *             <code>new RenardeCookieFilter()</code> with <code>new CookieFilter()</code>.
 *             Like this filter, it only sees the requests you make yourself: to also keep the cookies set by
 *             redirects that RestAssured follows for you, either use <code>.redirects().follow(false)</code> and
 *             follow them yourself, or configure
 *             <code>RestAssuredConfig.config().httpClient(HttpClientConfig.httpClientConfig().keepResponseCookies(true))</code>.
 */
@Deprecated(since = "4.0.1", forRemoval = true)
public class RenardeCookieFilter implements Filter {
    private final boolean allowMultipleCookiesWithTheSameName;
    private final CookieSpec cookieSpec;
    private final BasicCookieStore cookieStore;

    /**
     * Create an instance of {@link RenardeCookieFilter} that will prevent cookies with the same name to be sent twice.
     *
     * @see RenardeCookieFilter#RenardeCookieFilter(boolean)
     */
    public RenardeCookieFilter() {
        this(false);
    }

    /**
     * Create an instance of {@link RenardeCookieFilter} that allows specifying whether or not it should accept (and thus send)
     * multiple cookies with the same name.
     * Default is <code>false</code>.
     *
     * @param allowMultipleCookiesWithTheSameName Specify whether or not to allow found two cookies with same name eg.
     *        JSESSIONID with different paths.
     */
    public RenardeCookieFilter(boolean allowMultipleCookiesWithTheSameName) {
        this.allowMultipleCookiesWithTheSameName = allowMultipleCookiesWithTheSameName;
        this.cookieSpec = new RFC6265StrictSpec();
        this.cookieStore = new BasicCookieStore();
    }

    public Response filter(FilterableRequestSpecification requestSpec, FilterableResponseSpecification responseSpec,
            FilterContext ctx) {

        final CookieOrigin cookieOrigin = cookieOriginFromUri(requestSpec.getURI());
        for (Cookie cookie : cookieStore.getCookies()) {
            if (cookieSpec.match(cookie, cookieOrigin)
                    && allowMultipleCookiesWithTheSameNameOrCookieNotPreviouslyDefined(requestSpec, cookie)) {
                requestSpec.cookie(cookie.getName(), cookie.getValue());
            }
        }

        final Response response = ctx.next(requestSpec, responseSpec);

        List<Cookie> responseCookies = extractResponseCookies(response, cookieOrigin);
        cookieStore.addCookies(responseCookies.toArray(new Cookie[0]));
        return response;
    }

    private boolean allowMultipleCookiesWithTheSameNameOrCookieNotPreviouslyDefined(FilterableRequestSpecification requestSpec,
            Cookie cookie) {
        return allowMultipleCookiesWithTheSameName || !requestSpec.getCookies().hasCookieWithName(cookie.getName());
    }

    private List<Cookie> extractResponseCookies(Response response, CookieOrigin cookieOrigin) {

        List<Cookie> cookies = new ArrayList<Cookie>();
        for (String cookieValue : response.getHeaders().getValues("Set-Cookie")) {
            Header setCookieHeader = new BasicHeader("Set-Cookie", cookieValue);
            try {
                cookies.addAll(cookieSpec.parse(setCookieHeader, cookieOrigin));
            } catch (MalformedCookieException ignored) {
            }
        }
        return cookies;
    }

    private CookieOrigin cookieOriginFromUri(String uri) {

        URI parsedUri = URI.create(uri);
        int port = parsedUri.getPort() != -1 ? parsedUri.getPort() : 80;
        return new CookieOrigin(
                parsedUri.getHost(), port, parsedUri.getPath(), "https".equals(parsedUri.getScheme()));
    }

    public CookieStore getCookieStore() {
        return cookieStore;
    }
}
