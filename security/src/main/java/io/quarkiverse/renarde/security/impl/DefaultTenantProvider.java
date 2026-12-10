package io.quarkiverse.renarde.security.impl;

import java.util.Collections;
import java.util.Set;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Reserve;

import io.quarkiverse.renarde.security.RenardeTenantProvider;

@ApplicationScoped
@Reserve
@Priority(0)
public class DefaultTenantProvider implements RenardeTenantProvider {

    @Override
    public String getTenantId() {
        return null;
    }

    @Override
    public Set<String> getTenants() {
        return Collections.emptySet();
    }

}
