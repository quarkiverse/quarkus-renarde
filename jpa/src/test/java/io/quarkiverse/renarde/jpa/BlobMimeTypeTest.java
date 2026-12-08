package io.quarkiverse.renarde.jpa;

import java.nio.charset.StandardCharsets;
import java.sql.Blob;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import io.quarkiverse.renarde.util.JavaExtensions;

/**
 * Tests {@link JavaExtensions#mimeType(Blob)} with Hibernate's own Blob implementation, which (unlike some JDBC drivers) is
 * strict about {@link Blob#getBytes(long, int)} positions being 1-based. This lives here because only this module has
 * Hibernate on its classpath.
 */
public class BlobMimeTypeTest {

    private static final byte[] PDF = "%PDF-1.4\n%âãÏÓ\n1 0 obj\n<< /Type /Catalog >>\nendobj\n"
            .getBytes(StandardCharsets.ISO_8859_1);

    @Test
    public void testMimeTypeFromHibernateBlob() {
        Blob blob = Hibernate.getLobHelper().createBlob(PDF);
        Assertions.assertEquals("application/pdf", JavaExtensions.mimeType(blob));
    }

    @Test
    public void testMimeTypeFromNamedBlobContents() {
        NamedBlob blob = new NamedBlob("whatever", "application/pdf", PDF);
        Assertions.assertEquals("application/pdf", JavaExtensions.mimeType(blob.contents));
    }

    @Test
    public void testMimeTypeOfNullBlob() {
        Assertions.assertNull(JavaExtensions.mimeType((Blob) null));
    }

    @Test
    public void testMimeTypeOfEmptyBlob() {
        Assertions.assertNull(JavaExtensions.mimeType(Hibernate.getLobHelper().createBlob(new byte[0])));
    }
}
