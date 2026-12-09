package io.quarkiverse.renarde.transporter.impl;

import java.lang.reflect.Type;
import java.sql.Blob;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.Hibernate;
import org.jboss.resteasy.reactive.common.util.types.TypeSignatureParser;

import io.quarkiverse.renarde.jpa.NamedBlob;
import io.quarkiverse.renarde.jpa.PersistenceUtil;
import io.quarkiverse.renarde.transporter.InstanceResolver;
import io.quarkiverse.renarde.transporter.ValueTransformer;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public class TransporterUtil {

    public static void serialize(JsonGenerator gen, String name, java.util.Date value,
            Class<?> entityType,
            ValueTransformer transformer) {
        java.util.Date transformed = (java.util.Date) transformer.transform(entityType, name, value);
        if (transformed != null) {
            // make sure we serialise to UTC
            String iso = DateTimeFormatter.ISO_LOCAL_DATE_TIME
                    .format(LocalDateTime.ofInstant(transformed.toInstant(), ZoneOffset.UTC));
            gen.writeStringProperty(name, iso);
        }
    }

    public static void serialize(JsonGenerator gen, String name, java.time.Instant value,
            Class<?> entityType,
            ValueTransformer transformer) {
        java.time.Instant transformed = (java.time.Instant) transformer.transform(entityType, name, value);
        if (transformed != null) {
            // make sure we serialise to UTC
            String iso = DateTimeFormatter.ISO_LOCAL_DATE_TIME
                    .format(LocalDateTime.ofInstant(transformed, ZoneOffset.UTC));
            gen.writeStringProperty(name, iso);
        }
    }

    public static void serialize(JsonGenerator gen, String name, java.sql.Timestamp value, Class<?> entityType,
            ValueTransformer transformer) {
        java.sql.Timestamp transformed = (java.sql.Timestamp) transformer.transform(entityType, name, value);
        if (transformed != null) {
            // make sure we serialise to UTC
            String iso = DateTimeFormatter.ISO_LOCAL_DATE_TIME
                    .format(LocalDateTime.ofInstant(transformed.toInstant(), ZoneOffset.UTC));
            gen.writeStringProperty(name, iso);
        }
    }

    public static void serialize(JsonGenerator gen, String name, LocalDateTime value, Class<?> entityType,
            ValueTransformer transformer) {
        LocalDateTime transformed = (LocalDateTime) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeStringProperty(name, DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(transformed));
        }
    }

    public static void serialize(JsonGenerator gen, String name, LocalDate value, Class<?> entityType,
            ValueTransformer transformer) {
        LocalDate transformed = (LocalDate) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeStringProperty(name, DateTimeFormatter.ISO_LOCAL_DATE.format(transformed));
        }
    }

    public static void serialize(JsonGenerator gen, String name, LocalTime value, Class<?> entityType,
            ValueTransformer transformer) {
        LocalTime transformed = (LocalTime) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeStringProperty(name, DateTimeFormatter.ISO_LOCAL_TIME.format(transformed));
        }
    }

    public static void serialize(JsonGenerator gen, String name, byte value, Class<?> entityType,
            ValueTransformer transformer) {
        serialize(gen, name, (Byte) value, entityType, transformer);
    }

    public static void serialize(JsonGenerator gen, String name, Byte value, Class<?> entityType,
            ValueTransformer transformer) {
        Byte transformed = (Byte) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeNumberProperty(name, (int) transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, short value, Class<?> entityType,
            ValueTransformer transformer) {
        serialize(gen, name, (Short) value, entityType, transformer);
    }

    public static void serialize(JsonGenerator gen, String name, Short value, Class<?> entityType,
            ValueTransformer transformer) {
        Short transformed = (Short) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeNumberProperty(name, transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, float value, Class<?> entityType,
            ValueTransformer transformer) {
        serialize(gen, name, (Float) value, entityType, transformer);
    }

    public static void serialize(JsonGenerator gen, String name, Float value, Class<?> entityType,
            ValueTransformer transformer) {
        Float transformed = (Float) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeNumberProperty(name, transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, double value, Class<?> entityType,
            ValueTransformer transformer) {
        serialize(gen, name, (Double) value, entityType, transformer);
    }

    public static void serialize(JsonGenerator gen, String name, Double value, Class<?> entityType,
            ValueTransformer transformer) {
        Double transformed = (Double) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeNumberProperty(name, transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, char value, Class<?> entityType,
            ValueTransformer transformer) {
        serialize(gen, name, (Character) value, entityType, transformer);
    }

    public static void serialize(JsonGenerator gen, String name, Character value, Class<?> entityType,
            ValueTransformer transformer) {
        Character transformed = (Character) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeStringProperty(name, String.valueOf(transformed));
        }
    }

    public static void serialize(JsonGenerator gen, String name, byte[] value, Class<?> entityType,
            ValueTransformer transformer) {
        byte[] transformed = (byte[]) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeBinaryProperty(name, transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, NamedBlob value, Class<?> entityType,
            ValueTransformer transformer) {
        NamedBlob transformed = (NamedBlob) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeObjectPropertyStart(name);
            if (transformed.name != null) {
                gen.writeStringProperty("name", transformed.name);
            }
            if (transformed.mimeType != null) {
                gen.writeStringProperty("mimeType", transformed.mimeType);
            }
            if (transformed.contents != null) {
                try {
                    gen.writeBinaryProperty("contents",
                            transformed.contents.getBytes(1, (int) transformed.contents.length()));
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            }
            gen.writeEndObject();
        }
    }

    public static void serializeJson(JsonGenerator gen, String name, Object value, Class<?> entityType,
            ValueTransformer transformer) {
        Object transformed = transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeName(name);
            gen.writePOJO(transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, String value, Class<?> entityType,
            ValueTransformer transformer) {
        String transformed = (String) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeStringProperty(name, transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, long value, Class<?> entityType,
            ValueTransformer transformer) {
        serialize(gen, name, (Long) value, entityType, transformer);
    }

    public static void serialize(JsonGenerator gen, String name, Long value, Class<?> entityType,
            ValueTransformer transformer) {
        Long transformed = (Long) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeNumberProperty(name, transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, int value, Class<?> entityType,
            ValueTransformer transformer) {
        serialize(gen, name, (Integer) value, entityType, transformer);
    }

    public static void serialize(JsonGenerator gen, String name, Integer value, Class<?> entityType,
            ValueTransformer transformer) {
        Integer transformed = (Integer) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeNumberProperty(name, transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, boolean value, Class<?> entityType,
            ValueTransformer transformer) {
        serialize(gen, name, (Boolean) value, entityType, transformer);
    }

    public static void serialize(JsonGenerator gen, String name, Boolean value, Class<?> entityType,
            ValueTransformer transformer) {
        Boolean transformed = (Boolean) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeBooleanProperty(name, transformed);
        }
    }

    public static void serialize(JsonGenerator gen, String name, Blob value, Class<?> entityType,
            ValueTransformer transformer) {
        Blob transformed = (Blob) transformer.transform(entityType, name, value);
        if (transformed != null) {
            try {
                gen.writeBinaryProperty(name, transformed.getBytes(1, (int) transformed.length()));
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public static void serialize(JsonGenerator gen, String name, Enum<?> value, Class<?> entityType,
            ValueTransformer transformer) {
        Enum<?> transformed = (Enum<?>) transformer.transform(entityType, name, value);
        if (transformed != null) {
            gen.writeStringProperty(name, transformed.name());
        }
    }

    public static void serialize(JsonGenerator gen, String name, List<?> value,
            Class<?> entityType, ValueTransformer transformer) {
        List<?> transformed = (List<?>) transformer.transform(entityType, name,
                value);
        if (transformed != null) {
            gen.writeArrayPropertyStart(name);
            for (Object entity : transformed) {
                writeObjectReference(gen, entity);
            }
            gen.writeEndArray();
        }
    }

    public static void serializeRelation(JsonGenerator gen, String name, Object value, Class<?> entityType,
            ValueTransformer transformer) {
        Object transformed = transformer.transform(entityType, name, value);
        if (transformed != null) {
            writeObjectReference(gen, name, transformed);
        }
    }

    public static java.util.Date deserializeDate(JsonParser p) {
        String iso = deserializeText(p);
        if (iso == null)
            return null;
        LocalDateTime localDateTime = LocalDateTime.parse(iso);
        // we serialise to UTC
        return java.util.Date.from(localDateTime.toInstant(ZoneOffset.UTC));
    }

    public static java.time.Instant deserializeInstant(JsonParser p) {
        String iso = deserializeText(p);
        if (iso == null)
            return null;
        LocalDateTime localDateTime = LocalDateTime.parse(iso);
        // we serialise to UTC
        return localDateTime.toInstant(ZoneOffset.UTC);
    }

    public static java.sql.Timestamp deserializeTimestamp(JsonParser p) {
        String iso = deserializeText(p);
        if (iso == null)
            return null;
        // we serialise to UTC
        return java.sql.Timestamp.from(LocalDateTime.parse(iso).toInstant(ZoneOffset.UTC));
    }

    public static LocalDateTime deserializeLocalDateTime(JsonParser p) {
        String iso = deserializeText(p);
        return iso != null ? LocalDateTime.parse(iso) : null;
    }

    public static LocalDate deserializeLocalDate(JsonParser p) {
        String iso = deserializeText(p);
        return iso != null ? LocalDate.parse(iso) : null;
    }

    public static LocalTime deserializeLocalTime(JsonParser p) {
        String iso = deserializeText(p);
        return iso != null ? LocalTime.parse(iso) : null;
    }

    public static byte deserializeByte(JsonParser p) {
        return (byte) p.nextIntValue(0);
    }

    public static Byte deserializeBoxedByte(JsonParser p) {
        return p.nextToken() == JsonToken.VALUE_NULL ? null : (byte) p.getIntValue();
    }

    public static short deserializeShort(JsonParser p) {
        return (short) p.nextIntValue(0);
    }

    public static Short deserializeBoxedShort(JsonParser p) {
        return p.nextToken() == JsonToken.VALUE_NULL ? null : (short) p.getIntValue();
    }

    public static float deserializeFloat(JsonParser p) {
        p.nextToken();
        return p.getFloatValue();
    }

    public static Float deserializeBoxedFloat(JsonParser p) {
        return p.nextToken() == JsonToken.VALUE_NULL ? null : p.getFloatValue();
    }

    public static double deserializeDouble(JsonParser p) {
        p.nextToken();
        return p.getDoubleValue();
    }

    public static Double deserializeBoxedDouble(JsonParser p) {
        return p.nextToken() == JsonToken.VALUE_NULL ? null : p.getDoubleValue();
    }

    public static char deserializeChar(JsonParser p) {
        String text = deserializeText(p);
        return text != null && !text.isEmpty() ? text.charAt(0) : 0;
    }

    public static Character deserializeBoxedCharacter(JsonParser p) {
        String text = deserializeText(p);
        return text != null && !text.isEmpty() ? text.charAt(0) : null;
    }

    public static byte[] deserializeByteArray(JsonParser p) {
        p.nextToken();
        return p.getBinaryValue();
    }

    public static NamedBlob deserializeNamedBlob(JsonParser p) {
        if (p.nextToken() == JsonToken.VALUE_NULL) {
            return null;
        }
        String name = null;
        String mimeType = null;
        byte[] contents = null;
        String fieldName;
        while ((fieldName = p.nextName()) != null) {
            switch (fieldName) {
                case "name":
                    name = p.nextStringValue();
                    break;
                case "mimeType":
                    mimeType = p.nextStringValue();
                    break;
                case "contents":
                    p.nextToken();
                    contents = p.getBinaryValue();
                    break;
                default:
                    throw new AssertionError("Unknown NamedBlob field: " + fieldName);
            }
        }
        return new NamedBlob(name, mimeType, contents != null ? Hibernate.getLobHelper().createBlob(contents) : null);
    }

    public static Object deserializeJson(JsonParser p, String typeSignature) {
        p.nextToken();
        JsonNode node = p.readValueAsTree();
        ObjectMapper mapper = JsonMapper.builder().findAndAddModules().build();
        Type type = TypeSignatureParser.parse(typeSignature);
        return mapper.treeToValue(node, mapper.constructType(type));
    }

    public static long deserializeLong(JsonParser p) {
        return p.nextLongValue(0);
    }

    public static Long deserializeBoxedLong(JsonParser p) {
        return p.nextLongValue(0);
    }

    public static int deserializeInt(JsonParser p) {
        return p.nextIntValue(0);
    }

    public static Integer deserializeBoxedInteger(JsonParser p) {
        return p.nextIntValue(0);
    }

    public static boolean deserializeBoolean(JsonParser p) {
        return p.nextBooleanValue();
    }

    public static Boolean deserializeBoxedBoolean(JsonParser p) {
        return p.nextBooleanValue();
    }

    public static String deserializeText(JsonParser p) {
        return p.nextStringValue();
    }

    public static <T extends Enum<T>> T deserializeEnum(JsonParser p, Class<T> enumClass) {
        String val = deserializeText(p);
        return val != null ? Enum.valueOf(enumClass, val) : null;
    }

    public static Blob deserializeBlob(JsonParser p) {
        p.nextToken();
        byte[] value = p.getBinaryValue();
        return value != null ? Hibernate.getLobHelper().createBlob(value) : null;
    }

    public static List<?> deserializeMultiRelation(JsonParser p, InstanceResolver resolver) {
        if (p.nextToken() != JsonToken.START_ARRAY) {
            throw new AssertionError("Expected start of array");
        }
        List<Object> ret = new ArrayList<>();
        while (p.nextToken() != JsonToken.END_ARRAY) {
            ret.add(resolver.resolveReference(p, true));
        }
        return ret;
    }

    public static Object deserializeRelation(JsonParser p, InstanceResolver resolver) {
        return resolver.resolveReference(p);
    }

    private static void writeObjectReference(JsonGenerator gen, String name, Object entity) {
        if (entity == null) {
            gen.writeNullProperty(name);
        } else {
            gen.writeObjectPropertyStart(name);
            writeId(gen, PersistenceUtil.getIdentifier(entity));
            gen.writeStringProperty("_type", Hibernate.getClass(entity).getName());
            gen.writeEndObject();
        }
    }

    private static void writeObjectReference(JsonGenerator gen, Object entity) {
        if (entity == null) {
            gen.writeNull();
        } else {
            gen.writeStartObject();
            writeId(gen, PersistenceUtil.getIdentifier(entity));
            gen.writeStringProperty("_type", Hibernate.getClass(entity).getName());
            gen.writeEndObject();
        }
    }

    private static void writeId(JsonGenerator gen, Object id) {
        if (id instanceof Number number) {
            gen.writeNumberProperty("id", number.longValue());
        } else {
            gen.writeStringProperty("id", String.valueOf(id));
        }
    }
}
