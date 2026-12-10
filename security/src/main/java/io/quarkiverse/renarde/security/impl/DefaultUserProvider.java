package io.quarkiverse.renarde.security.impl;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Reserve;

import io.quarkiverse.renarde.security.RenardeUser;
import io.quarkiverse.renarde.security.RenardeUserProvider;
import io.quarkus.logging.Log;

@ApplicationScoped
@Reserve
@Priority(0)
public class DefaultUserProvider implements RenardeUserProvider {

    @Override
    public RenardeUser findUser(String tenantId, String authId) {
        Log.errorf("No bean implementing RenardeUserProvider declared: cannot find user %s/%s", tenantId, authId);
        return null;
    }

}
