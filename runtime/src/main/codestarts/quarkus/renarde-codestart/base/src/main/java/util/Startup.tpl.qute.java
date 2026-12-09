package util;

import java.util.Date;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
{#if input.selected-extensions-ga.contains('io.quarkus:quarkus-data-hibernate') || input.selected-extensions-ga.contains('io.quarkus:quarkus-hibernate-orm-panache')}
import jakarta.transaction.Transactional;
{/if}

import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.StartupEvent;
import model.Todo;

@ApplicationScoped
public class Startup {
    /**
     * This method is executed at the start of your application
     */
{#if input.selected-extensions-ga.contains('io.quarkus:quarkus-data-hibernate') || input.selected-extensions-ga.contains('io.quarkus:quarkus-hibernate-orm-panache')}
    @Transactional
{/if}
    public void start(@Observes StartupEvent evt) {
        // in DEV mode we seed some data
        if(LaunchMode.current() == LaunchMode.DEVELOPMENT) {
            Todo a = new Todo();
            a.task = "First item";
            a.persist();

            Todo b = new Todo();
            b.task = "Second item";
            b.completed = new Date();
            b.persist();
        }
    }
}
