package io.quarkiverse.renarde.transporter;

import tools.jackson.databind.module.SimpleModule;

public interface EntityTransporter {
    Class<?>[] sortedEntityTypes();

    void addDeserializers(SimpleModule module, InstanceResolver resolver);

    void addSerializers(SimpleModule module, ValueTransformer transformer);

    Class<?> getEntityClass(String type);

    Object instantiate(String type);
}
