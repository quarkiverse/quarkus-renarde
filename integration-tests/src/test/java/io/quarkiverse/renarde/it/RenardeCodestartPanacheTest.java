package io.quarkiverse.renarde.it;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.devtools.codestarts.quarkus.QuarkusCodestartCatalog.Language;
import io.quarkus.devtools.testing.codestarts.QuarkusCodestartTest;
import io.quarkus.maven.dependency.ArtifactKey;

/**
 * Tests the Renarde codestart when Hibernate ORM with Panache (<code>quarkus-hibernate-orm-panache</code>) is also selected.
 */
public class RenardeCodestartPanacheTest {

    @RegisterExtension
    public static QuarkusCodestartTest codestartTest = QuarkusCodestartTest.builder()
            .languages(Language.JAVA)
            .setupStandaloneExtensionTest("io.quarkiverse.renarde:quarkus-renarde")
            .extension(ArtifactKey.fromString("io.quarkus:quarkus-hibernate-orm-panache"))
            .extension(ArtifactKey.fromString("io.quarkus:quarkus-jdbc-h2"))
            .build();

    @Test
    void testContent() throws Throwable {
        // same as without Panache: we only mock the database
        codestartTest.assertThatGeneratedFileMatchSnapshot(Language.JAVA, "src/main/java/rest/Todos.java");
        codestartTest.assertThatGeneratedFileMatchSnapshot(Language.JAVA, "src/main/java/model/Todo.java");
        codestartTest.assertThatGeneratedFileMatchSnapshot(Language.JAVA, "src/main/java/util/Startup.java");
    }

    @Test
    void buildAllProjects() throws Throwable {
        codestartTest.buildAllProjects();
    }
}
