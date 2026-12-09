package model;

import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class ManyToManyNotOwningEntity extends ManagedEntity {
    @ManyToMany(mappedBy = "manyToManyOwning")
    public List<ExampleEntity> manyToMany;

    public interface Repo extends ManagedRepository<ManyToManyNotOwningEntity> {
    }
}
