package model;

{#if input.selected-extensions-ga.contains('io.quarkus:quarkus-data-hibernate')}
import java.util.Date;

import jakarta.persistence.Entity;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class Todo extends ManagedEntity {
{#else}
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Todo /* extends PanacheEntity */ {
{/if}

    public String task;
    public Date completed;
    
{#if input.selected-extensions-ga.contains('io.quarkus:quarkus-data-hibernate')}
    // Quarkus Data generates the persistence operations on the injectable Todo.Repo repository, and
    // the entity itself can be persisted via todo.persist()
    public interface Repo extends ManagedRepository<Todo> {
    }
}
{#else}
    // Mocking of existing data, this would normally be in your DB and go via Hibernate/Panache
    private static final List<Todo> all = new ArrayList<>();
    
    public static List<Todo> listAll(){
        return all;
    }

    public void persist() {
        all.add(this);
    }
}{/if}