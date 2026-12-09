package io.quarkiverse.renarde.jpa;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Blob;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * NamedBlob must be constructible without a session, transaction or running application.
 */
public class NamedBlobTest {

    private static byte[] read(Blob blob) throws Exception {
        return blob.getBytes(1, (int) blob.length());
    }

    @Test
    public void testByteArrayConstructor() throws Exception {
        byte[] bytes = { 1, 2, 3, 4 };
        NamedBlob blob = new NamedBlob("file.bin", "application/octet-stream", bytes);
        Assertions.assertEquals("file.bin", blob.name);
        Assertions.assertEquals("application/octet-stream", blob.mimeType);
        Assertions.assertArrayEquals(bytes, read(blob.contents));
        Assertions.assertEquals(4, blob.length());
    }

    @Test
    public void testStringConstructorIsUtf8() throws Exception {
        String text = "héllo wörld €";
        NamedBlob blob = new NamedBlob("file.txt", "text/plain", text);
        byte[] expected = text.getBytes(StandardCharsets.UTF_8);
        Assertions.assertArrayEquals(expected, read(blob.contents));
        Assertions.assertEquals(expected.length, blob.length());
    }

    @Test
    public void testInputStreamConstructor() throws Exception {
        byte[] bytes = "from a stream".getBytes(StandardCharsets.UTF_8);
        NamedBlob blob = new NamedBlob("stream.txt", "text/plain", new ByteArrayInputStream(bytes), bytes.length);
        Assertions.assertEquals("stream.txt", blob.name);
        Assertions.assertArrayEquals(bytes, read(blob.contents));
        Assertions.assertEquals(bytes.length, blob.length());
    }

    @Test
    public void testBlobConstructor() throws Exception {
        NamedBlob original = new NamedBlob("a", "text/plain", "abc");
        NamedBlob blob = new NamedBlob("b", "text/html", original.contents);
        Assertions.assertSame(original.contents, blob.contents);
        Assertions.assertEquals("b", blob.name);
        Assertions.assertEquals("text/html", blob.mimeType);
    }

    @Test
    public void testEmptyBlob() throws Exception {
        NamedBlob blob = new NamedBlob("empty", "text/plain", new byte[0]);
        Assertions.assertEquals(0, blob.length());
    }

    @Test
    public void testNoArgConstructorHasNoContents() {
        NamedBlob blob = new NamedBlob();
        Assertions.assertNull(blob.contents);
        Assertions.assertEquals(0, blob.length());
    }
}
