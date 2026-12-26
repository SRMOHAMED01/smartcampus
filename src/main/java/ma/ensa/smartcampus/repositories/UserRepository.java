package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.User;
import ma.ensa.smartcampus.model.RoleEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByEmailIgnoreCase(String email);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findLockedById(int id);
    boolean existsByIdAndActiveTrueAndSessionVersionAndRole(int id, long sessionVersion, RoleEnum role);
    List<User> findByRole(RoleEnum role);

    @Query("select u.password from User u where u.id = :id")
    Optional<String> findPasswordById(@Param("id") Integer id);

    @Modifying
    @Query("""
            update User u
            set u.password = :password,
                u.sessionVersion = u.sessionVersion + 1,
                u.failedAttempts = 0,
                u.lockedUntil = null
            where u.id = :id
            """)
    int updatePasswordAndResetFailures(@Param("id") Integer id, @Param("password") String password);
}
