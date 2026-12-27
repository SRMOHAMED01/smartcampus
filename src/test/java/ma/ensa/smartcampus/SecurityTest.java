package ma.ensa.smartcampus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityTest {
    @Autowired MockMvc mvc;

    @Test void anonymousSessionContainsNoProfile() throws Exception {
        mvc.perform(get("/api/v1/session")).andExpect(status().isOk())
                .andExpect(content().json("{\"authenticated\":false}", true));
    }

    @Test void revokedPrincipalCannotExposeStaleProfile() throws Exception {
        var removed = new ma.ensa.smartcampus.model.User();
        removed.setId(99999);
        removed.setEmail("removed@example.org");
        removed.setPassword("unused");
        removed.setRole(ma.ensa.smartcampus.model.RoleEnum.ETUDIANT);
        var principal = new ma.ensa.smartcampus.security.CampusPrincipal(removed);
        mvc.perform(get("/api/v1/session").with(user(principal)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.id").doesNotExist());
        mvc.perform(get("/api/v1/rooms").with(user(principal))).andExpect(status().isUnauthorized());
    }

    @Test void loginRequiresCsrfAndRejectsUnknownAccounts() throws Exception {
        mvc.perform(post("/login")).andExpect(status().isForbidden());
        mvc.perform(post("/login").with(csrf()).param("email","unknown@usms.ac.ma").param("password","invalid"))
                .andExpect(status().isUnauthorized());
    }

    @Test void studentCannotEditOwnProfileThroughAdminApi() throws Exception {
        mvc.perform(put("/api/v1/admin/users/1").with(csrf()).with(user("student").roles("ETUDIANT"))
                .contentType("application/json").content("{}")).andExpect(status().isForbidden());
    }

    @Test void validatesSessionWritesAndRoles() throws Exception {
        mvc.perform(get("/api/v1/csrf")).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(post("/logout").with(user("student"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/attendance").with(csrf()).with(user("student").roles("ETUDIANT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/grades").with(user("admin").roles("ADMINISTRATEUR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void bootstrapIsOptionalButPrivateRoutesRemainScoped() throws Exception {
        mvc.perform(get("/api/v1/session/bootstrap")).andExpect(status().isNoContent());
        for (String path : java.util.List.of("/materials", "/bookings/mine", "/absences")) {
            mvc.perform(get("/api/v1" + path).with(user("admin").roles("ADMINISTRATEUR")))
                    .andExpect(status().isForbidden());
        }
        for (String path : java.util.List.of("/users", "/catalog/meetings", "/room-bookings")) {
            mvc.perform(get("/api/v1/admin" + path).with(user("student").roles("ETUDIANT")))
                    .andExpect(status().isForbidden());
        }
    }
}
