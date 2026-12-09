package io.quarkiverse.renarde.transporter;

import java.util.HashMap;
import java.util.Map;

import io.quarkus.arc.Arc;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;

public class InstanceResolver {

    Map<String, Map<Object, Object>> instances = new HashMap<>();

    public <T> T resolve(String type, Object id) {
        //    	Log.infof("resolve type: %s, id: %s", type, id);
        Map<Object, Object> map = instances.get(type);
        if (map == null) {
            map = new HashMap<>();
            instances.put(type, map);
        }
        // ids can be numbers (normalised to Long) or strings
        if (id instanceof Number number) {
            id = number.longValue();
        }
        Object instance = map.get(id);
        if (instance == null) {
            EntityTransporter entityTransporter = Arc.container().instance(EntityTransporter.class).get();
            instance = entityTransporter.instantiate(type);
            map.put(id, instance);
        }
        return (T) instance;
    }

    public <T> T resolveReference(JsonParser p) {
        return resolveReference(p, false);
    }

    public <T> T resolveReference(JsonParser p, boolean alreadyReadStartToken) {
        if (!alreadyReadStartToken) {
            p.nextToken();
        }
        if (p.currentToken() == JsonToken.VALUE_NULL)
            return null;
        DatabaseTransporter.assertt(p.currentToken() == JsonToken.START_OBJECT);
        Object id = null;
        String type = null;

        String fieldName;
        while ((fieldName = p.nextName()) != null) {
            switch (fieldName) {
                case "id":
                    id = p.nextToken() == JsonToken.VALUE_STRING ? p.getString() : (Object) p.getLongValue();
                    break;
                case "_type":
                    type = p.nextStringValue();
                    break;
            }
        }
        T ret = resolve(type, id);
        DatabaseTransporter.assertt(p.currentToken() == JsonToken.END_OBJECT);
        return ret;
    }
}
