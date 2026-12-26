package ma.ensa.smartcampus.security;

import lombok.Getter;
import ma.ensa.smartcampus.model.RoleEnum;
import ma.ensa.smartcampus.model.User;
import org.springframework.security.core.authority.AuthorityUtils;

@Getter
public final class CampusPrincipal extends org.springframework.security.core.userdetails.User {
    private static final long serialVersionUID = 1L;
    private final int id;
    private final long sessionVersion;
    private final String name;
    private final RoleEnum role;
    private final String program;
    private final String group;

    public CampusPrincipal(User user) {
        super(user.getEmail(), user.getPassword(), AuthorityUtils.createAuthorityList("ROLE_" + user.getRole()));
        id = user.getId();
        sessionVersion = user.getSessionVersion();
        name = user.fullName();
        role = user.getRole();
        program = user.getFiliere();
        group = user.getGroupe();
    }
}
