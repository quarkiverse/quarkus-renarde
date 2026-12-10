package io.quarkiverse.renarde.it;

import java.sql.Blob;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import jakarta.inject.Inject;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import io.quarkiverse.renarde.jpa.NamedBlob;
import io.quarkiverse.renarde.transporter.DatabaseTransporter;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import model.CustomIdEntity;
import model.CustomIdOneToManyEntity;
import model.ExampleEntity;
import model.ExampleEntity.JsonRecord;
import model.ExampleEnum;
import model.ManyToManyNotOwningEntity;
import model.ManyToManyOwningEntity;
import model.ManyToOneEntity;
import model.OneToManyEntity;
import model.OneToOneNotOwningEntity;
import model.OneToOneOwningEntity;

/**
 * Database Transporter tests for all the field and relation types supported by the backoffice, running on
 * Quarkus Data.
 * <p>
 * Keep in sync with {@code RenardeTransporterTest} in the {@code integration-tests} module, which is the
 * same test running on Hibernate ORM with Panache (a project cannot use both at once). Any change here must be mirrored there.
 */
@QuarkusTest
public class RenardeTransporterDataTest {

    @Inject
    ExampleEntity.Repo exampleEntityRepo;

    private static final byte[] ARRAY_BLOB = { 1, 2, 3, 4, 5 };
    private static final byte[] SQL_BLOB = "sql blob".getBytes();
    private static final byte[] NAMED_BLOB = "<b>named blob</b>".getBytes();

    @Test
    public void testAllFieldTypesRoundTrip() throws SQLException {
        QuarkusTransaction.begin();
        try {
            OneToManyEntity oneToMany = new OneToManyEntity();
            oneToMany.persist();
            OneToOneNotOwningEntity oneToOneNotOwning = new OneToOneNotOwningEntity();
            oneToOneNotOwning.persist();
            ManyToManyNotOwningEntity manyToManyNotOwning = new ManyToManyNotOwningEntity();
            manyToManyNotOwning.persist();

            ExampleEntity example = new ExampleEntity();
            example.string = "a string with \"quotes\" and unicode: é€";
            example.primitiveBoolean = true;
            example.wrapperBoolean = Boolean.TRUE;
            example.primitiveByte = (byte) -12;
            example.wrapperByte = (byte) 7;
            example.primitiveShort = (short) 1234;
            example.wrapperShort = (short) 4321;
            example.primitiveInt = 123456;
            example.wrapperInt = 654321;
            example.primitiveLong = 12345678901L;
            example.wrapperLong = 98765432109L;
            example.primitiveFloat = 1.5f;
            example.wrapperFloat = 2.5f;
            example.primitiveDouble = 3.25;
            example.wrapperDouble = 4.75;
            example.primitiveChar = 'x';
            example.wrapperChar = 'y';
            example.enumeration = ExampleEnum.B;
            example.date = new Date(1700000000123L);
            example.localDate = LocalDate.of(2023, 11, 14);
            example.localTime = LocalTime.of(22, 13, 20);
            example.localDateTime = LocalDateTime.of(2023, 11, 14, 22, 13, 20, 123_000_000);
            example.timestamp = Timestamp.from(Instant.parse("2023-11-14T22:13:20.123Z"));
            example.commentedString = "commented";
            example.commentedNotNull1String = "commented not null 1";
            example.commentedNotNull2String = "commented not null 2";
            example.arrayBlob = ARRAY_BLOB;
            example.sqlBlob = Hibernate.getLobHelper().createBlob(SQL_BLOB);
            example.namedBlob = new NamedBlob("named.html", "text/html", NAMED_BLOB);
            example.lobString = "lob string";
            example.longString1 = "long string 1";
            example.longString2 = "long string 2";
            example.longString3 = "long string 3";
            example.longString4 = "long string 4";
            example.requiredString = "required";
            example.jsonRecords = new ArrayList<>(List.of(new JsonRecord(ExampleEnum.A, 1), new JsonRecord(ExampleEnum.B, 2)));
            example.manyToOne = oneToMany;
            example.oneToOneOwning = oneToOneNotOwning;
            example.manyToManyOwning = new ArrayList<>(List.of(manyToManyNotOwning));
            example.persist();

            ManyToOneEntity manyToOne = new ManyToOneEntity();
            manyToOne.manyToOne = example;
            manyToOne.persist();
            OneToOneOwningEntity oneToOneOwning = new OneToOneOwningEntity();
            oneToOneOwning.exampleEntity = example;
            oneToOneOwning.persist();
            ManyToManyOwningEntity manyToManyOwning = new ManyToManyOwningEntity();
            manyToManyOwning.manyToMany = new ArrayList<>(List.of(example));
            manyToManyOwning.persist();

            // entities with custom (String) ids, and relations between them
            CustomIdOneToManyEntity customParent = new CustomIdOneToManyEntity();
            customParent.myid = "parent";
            customParent.persist();
            CustomIdEntity customChild = new CustomIdEntity();
            customChild.identifiant = "child";
            customChild.manyToOne = customParent;
            customChild.arrayBlob = ARRAY_BLOB;
            customChild.sqlBlob = Hibernate.getLobHelper().createBlob(SQL_BLOB);
            customChild.namedBlob = new NamedBlob("named.html", "text/html", NAMED_BLOB);
            customChild.persist();
            exampleEntityRepo.getSession().flush();

            String json = DatabaseTransporter.export(
                    List.of(example), List.of(oneToMany), List.of(oneToOneNotOwning), List.of(manyToManyNotOwning),
                    List.of(manyToOne), List.of(oneToOneOwning), List.of(manyToManyOwning),
                    List.of(customParent), List.of(customChild));
            Map<Class<?>, List<?>> imported = DatabaseTransporter.importEntities(json);

            ExampleEntity importedExample = (ExampleEntity) imported.get(ExampleEntity.class).get(0);
            Assertions.assertNotSame(example, importedExample);
            Assertions.assertEquals(example.id, importedExample.id);
            Assertions.assertEquals(example.string, importedExample.string);
            Assertions.assertEquals(example.primitiveBoolean, importedExample.primitiveBoolean);
            Assertions.assertEquals(example.wrapperBoolean, importedExample.wrapperBoolean);
            Assertions.assertEquals(example.primitiveByte, importedExample.primitiveByte);
            Assertions.assertEquals(example.wrapperByte, importedExample.wrapperByte);
            Assertions.assertEquals(example.primitiveShort, importedExample.primitiveShort);
            Assertions.assertEquals(example.wrapperShort, importedExample.wrapperShort);
            Assertions.assertEquals(example.primitiveInt, importedExample.primitiveInt);
            Assertions.assertEquals(example.wrapperInt, importedExample.wrapperInt);
            Assertions.assertEquals(example.primitiveLong, importedExample.primitiveLong);
            Assertions.assertEquals(example.wrapperLong, importedExample.wrapperLong);
            Assertions.assertEquals(example.primitiveFloat, importedExample.primitiveFloat);
            Assertions.assertEquals(example.wrapperFloat, importedExample.wrapperFloat);
            Assertions.assertEquals(example.primitiveDouble, importedExample.primitiveDouble);
            Assertions.assertEquals(example.wrapperDouble, importedExample.wrapperDouble);
            Assertions.assertEquals(example.primitiveChar, importedExample.primitiveChar);
            Assertions.assertEquals(example.wrapperChar, importedExample.wrapperChar);
            Assertions.assertEquals(example.enumeration, importedExample.enumeration);
            Assertions.assertEquals(example.date, importedExample.date);
            Assertions.assertEquals(example.localDate, importedExample.localDate);
            Assertions.assertEquals(example.localTime, importedExample.localTime);
            Assertions.assertEquals(example.localDateTime, importedExample.localDateTime);
            Assertions.assertEquals(example.timestamp, importedExample.timestamp);
            Assertions.assertEquals(example.commentedString, importedExample.commentedString);
            Assertions.assertEquals(example.commentedNotNull1String, importedExample.commentedNotNull1String);
            Assertions.assertEquals(example.commentedNotNull2String, importedExample.commentedNotNull2String);
            Assertions.assertArrayEquals(ARRAY_BLOB, importedExample.arrayBlob);
            assertBlob(SQL_BLOB, importedExample.sqlBlob);
            assertNamedBlob(importedExample.namedBlob);
            Assertions.assertEquals(example.lobString, importedExample.lobString);
            Assertions.assertEquals(example.longString1, importedExample.longString1);
            Assertions.assertEquals(example.longString2, importedExample.longString2);
            Assertions.assertEquals(example.longString3, importedExample.longString3);
            Assertions.assertEquals(example.longString4, importedExample.longString4);
            Assertions.assertEquals(example.requiredString, importedExample.requiredString);
            Assertions.assertEquals(2, importedExample.jsonRecords.size());
            Assertions.assertEquals(ExampleEnum.A, importedExample.jsonRecords.get(0).getExampleEnum());
            Assertions.assertEquals(1, importedExample.jsonRecords.get(0).getSomething());
            Assertions.assertEquals(ExampleEnum.B, importedExample.jsonRecords.get(1).getExampleEnum());
            Assertions.assertEquals(2, importedExample.jsonRecords.get(1).getSomething());

            // relations we own
            Assertions.assertSame(imported.get(OneToManyEntity.class).get(0), importedExample.manyToOne);
            Assertions.assertSame(imported.get(OneToOneNotOwningEntity.class).get(0), importedExample.oneToOneOwning);
            Assertions.assertEquals(1, importedExample.manyToManyOwning.size());
            Assertions.assertSame(imported.get(ManyToManyNotOwningEntity.class).get(0),
                    importedExample.manyToManyOwning.get(0));
            Assertions.assertSame(importedExample, ((ManyToOneEntity) imported.get(ManyToOneEntity.class).get(0)).manyToOne);
            Assertions.assertSame(importedExample,
                    ((OneToOneOwningEntity) imported.get(OneToOneOwningEntity.class).get(0)).exampleEntity);
            Assertions.assertSame(importedExample,
                    ((ManyToManyOwningEntity) imported.get(ManyToManyOwningEntity.class).get(0)).manyToMany.get(0));

            // custom ids
            CustomIdOneToManyEntity importedParent = (CustomIdOneToManyEntity) imported.get(CustomIdOneToManyEntity.class)
                    .get(0);
            Assertions.assertEquals("parent", importedParent.myid);
            CustomIdEntity importedChild = (CustomIdEntity) imported.get(CustomIdEntity.class).get(0);
            Assertions.assertEquals("child", importedChild.identifiant);
            Assertions.assertSame(importedParent, importedChild.manyToOne);
            Assertions.assertArrayEquals(ARRAY_BLOB, importedChild.arrayBlob);
            assertBlob(SQL_BLOB, importedChild.sqlBlob);
            assertNamedBlob(importedChild.namedBlob);
        } finally {
            QuarkusTransaction.rollback();
        }
    }

    @Test
    public void testNullFieldsRoundTrip() {
        ExampleEntity example = new ExampleEntity();
        example.id = 42L;
        String json = DatabaseTransporter.export(List.of(example));
        Map<Class<?>, List<?>> imported = DatabaseTransporter.importEntities(json);
        ExampleEntity importedExample = (ExampleEntity) imported.get(ExampleEntity.class).get(0);
        Assertions.assertEquals(42L, importedExample.id);
        Assertions.assertNull(importedExample.string);
        Assertions.assertNull(importedExample.wrapperByte);
        Assertions.assertNull(importedExample.wrapperShort);
        Assertions.assertNull(importedExample.wrapperChar);
        Assertions.assertNull(importedExample.wrapperInt);
        Assertions.assertNull(importedExample.wrapperFloat);
        Assertions.assertNull(importedExample.date);
        Assertions.assertNull(importedExample.localDate);
        Assertions.assertNull(importedExample.arrayBlob);
        Assertions.assertNull(importedExample.sqlBlob);
        Assertions.assertNull(importedExample.namedBlob);
        Assertions.assertNull(importedExample.jsonRecords);
        Assertions.assertNull(importedExample.manyToOne);
    }

    private void assertNamedBlob(NamedBlob namedBlob) throws SQLException {
        Assertions.assertNotNull(namedBlob);
        Assertions.assertEquals("named.html", namedBlob.name);
        Assertions.assertEquals("text/html", namedBlob.mimeType);
        assertBlob(NAMED_BLOB, namedBlob.contents);
    }

    private void assertBlob(byte[] expected, Blob blob) throws SQLException {
        Assertions.assertNotNull(blob);
        Assertions.assertArrayEquals(expected, blob.getBytes(1, (int) blob.length()));
    }
}
