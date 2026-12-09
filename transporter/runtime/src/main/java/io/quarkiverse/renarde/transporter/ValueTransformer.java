package io.quarkiverse.renarde.transporter;

@FunctionalInterface
public interface ValueTransformer {

    ValueTransformer IDENTITY_TRANSFORMER = new ValueTransformer() {
        @Override
        public Object transform(Class<?> entityType, String attributeName, Object value) {
            return value;
        }
    };

    Object transform(Class<?> entityType, String attributeName, Object value);
}
