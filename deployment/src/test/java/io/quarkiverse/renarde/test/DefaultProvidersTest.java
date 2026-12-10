package io.quarkiverse.renarde.test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.inject.Inject;

import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.EmptyAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkiverse.renarde.security.RenardeTenantProvider;
import io.quarkiverse.renarde.security.RenardeUserProvider;
import io.quarkiverse.renarde.security.impl.DefaultTenantProvider;
import io.quarkiverse.renarde.security.impl.DefaultUserProvider;
import io.quarkus.arc.Arc;
import io.quarkus.test.QuarkusExtensionTest;

/**
 * When the application does not declare a {@link RenardeUserProvider} nor a {@link RenardeTenantProvider},
 * Renarde provides defaults.
 */
public class DefaultProvidersTest {

    @RegisterExtension
    static final QuarkusExtensionTest config = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addAsManifestResource(EmptyAsset.INSTANCE, "beans.xml"));

    @Inject
    RenardeUserProvider userProvider;

    @Inject
    RenardeTenantProvider tenantProvider;

    @Test
    public void testDefaultUserProvider() {
        assertEquals(DefaultUserProvider.class, Arc.container().instance(RenardeUserProvider.class).getBean().getBeanClass());
        // it never finds anyone
        assertNull(userProvider.findUser("tenant", "auth"));
    }

    @Test
    public void testDefaultTenantProvider() {
        assertEquals(DefaultTenantProvider.class,
                Arc.container().instance(RenardeTenantProvider.class).getBean().getBeanClass());
        // there is no tenant
        assertNull(tenantProvider.getTenantId());
        assertTrue(tenantProvider.getTenants().isEmpty());
    }
}
