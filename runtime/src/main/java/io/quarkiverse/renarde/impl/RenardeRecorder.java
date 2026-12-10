package io.quarkiverse.renarde.impl;

import java.util.Map;

import io.quarkus.arc.runtime.BeanContainer;

/**
 * Static helpers called by the services registered in the deployment module. This is not a recorder any more,
 * but it has to live in the runtime module, and be public, because services run from generated code.
 */
public class RenardeRecorder {

    private RenardeRecorder() {
    }

    public static void configureLoginPage(BeanContainer beanContainer, String uri) {
        RenardeConfigBean config = beanContainer.beanInstance(RenardeConfigBean.class);
        config.setLoginPage(uri);
    }

    public static void addLanguageBundles(BeanContainer beanContainer, Map<String, String> languageToBundlePath) {
        RenardeConfigBean config = beanContainer.beanInstance(RenardeConfigBean.class);
        languageToBundlePath.forEach(config::addLanguageBundle);
    }
}
