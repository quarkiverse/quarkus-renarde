package model;

import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class ManyToManyOwningEntity extends ManagedEntity {
    @ManyToMany
    public List<ExampleEntity> manyToMany;

    public interface Repo extends ManagedRepository<ManyToManyOwningEntity> {
    }
}
