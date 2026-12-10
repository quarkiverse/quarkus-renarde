package io.quarkiverse.renarde.test;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.EmptyAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.renarde.security.RenardeTenantProvider;
import io.quarkiverse.renarde.security.RenardeUser;
import io.quarkiverse.renarde.security.RenardeUserProvider;
import io.quarkus.arc.Arc;
import io.quarkus.test.QuarkusExtensionTest;

/**
 * The providers declared by the application take precedence over Renarde's defaults, without any ambiguity.
 */
public class CustomProvidersOverrideDefaultsTest {

    @RegisterExtension
    static final QuarkusExtensionTest config = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addClasses(MyUserProvider.class, MyTenantProvider.class)
                    .addAsManifestResource(EmptyAsset.INSTANCE, "beans.xml"));

    @Inject
    RenardeUserProvider userProvider;

    @Inject
    RenardeTenantProvider tenantProvider;

    @Test
    public void testCustomUserProviderIsUsed() {
        assertEquals(MyUserProvider.class, Arc.container().instance(RenardeUserProvider.class).getBean().getBeanClass());
        assertEquals("custom", userProvider.findUser("tenant", "auth").userId());
    }

    @Test
    public void testCustomTenantProviderIsUsed() {
        assertEquals(MyTenantProvider.class,
                Arc.container().instance(RenardeTenantProvider.class).getBean().getBeanClass());
        assertEquals("my-tenant", tenantProvider.getTenantId());
        assertEquals(Set.of("my-tenant"), tenantProvider.getTenants());
    }

    @ApplicationScoped
    public static class MyUserProvider implements RenardeUserProvider {
        @Override
        public RenardeUser findUser(String tenantId, String authId) {
            return new RenardeUser() {
                @Override
                public Set<String> roles() {
                    return Set.of();
                }

                @Override
                public String userId() {
                    return "custom";
                }

                @Override
                public boolean registered() {
                    return true;
                }
            };
        }
    }

    @ApplicationScoped
    public static class MyTenantProvider implements RenardeTenantProvider {
        @Override
        public String getTenantId() {
            return "my-tenant";
        }

        @Override
        public Set<String> getTenants() {
            return Set.of("my-tenant");
        }
    }
}
