package model;

import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class OneToManyEntity extends ManagedEntity {
    // not owning
    @OneToMany(mappedBy = "manyToOne")
    public List<ExampleEntity> oneToMany;

    public interface Repo extends ManagedRepository<OneToManyEntity> {
    }
}
