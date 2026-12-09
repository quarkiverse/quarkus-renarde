package model;

import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;

import io.quarkus.data.hibernate.ManagedEntity;
import io.quarkus.data.hibernate.ManagedRepository;

@Entity
public class CustomIdOneToManyEntity implements ManagedEntity.CustomId {

    @Id
    public String myid;

    @OneToMany(mappedBy = "manyToOne")
    public List<CustomIdEntity> oneToMany;

    @Override
    public String toString() {
        return getClass().getSimpleName() + "<" + myid + ">";
    }

    public interface Repo extends ManagedRepository.CustomId<CustomIdOneToManyEntity, String> {
    }
}
