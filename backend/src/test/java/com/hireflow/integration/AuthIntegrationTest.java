package com.hireflow.integration;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import org.junit.jupiter.api.Test;

class AuthIntegrationTest extends IntegrationTestBase {

    private String register(String email, String role) {
        return "{\"fullName\":\"Jane Doe\",\"email\":\"" + email + "\",\"password\":\"Password1\",\"role\":\"" + role + "\"}";
    }

    @Test
    void registeredAccountsWaitForAdminApprovalBeforeTheyCanLogIn() throws Exception {
        mvc.perform(post("/api/auth/register", null, register("jane@example.com", "RECRUITER")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.approved").value(false))
                .andExpect(jsonPath("$.user.enabled").value(false))
                .andExpect(jsonPath("$.user.status").value("PENDING"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());

        mvc.perform(post("/api/auth/login", null, "{\"email\":\"jane@example.com\",\"password\":\"Password1\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsStringIgnoringCase("pending")));

        // the password must be stored hashed
        String stored = jdbc.queryForObject("SELECT password_hash FROM users WHERE email = 'jane@example.com'", String.class);
        org.junit.jupiter.api.Assertions.assertTrue(stored.startsWith("$2"));

        createUser("admin@example.com", RoleName.ADMIN);
        String admin = login("admin@example.com");
        long id = jdbc.queryForObject("SELECT id FROM users WHERE email = 'jane@example.com'", Long.class);
        mvc.perform(post("/api/users/" + id + "/approve", admin, ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.enabled").value(true));

        mvc.perform(post("/api/auth/login", null, "{\"email\":\"jane@example.com\",\"password\":\"Password1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyString())))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.status").value("APPROVED"))
                .andExpect(jsonPath("$.user.role").value("RECRUITER"));
    }

    @Test
    void registrationValidatesInputAndBlocksAdminSelfRegistration() throws Exception {
        mvc.perform(post("/api/auth/register", null, "{\"fullName\":\"\",\"email\":\"not-an-email\",\"password\":\"short\",\"role\":\"RECRUITER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());

        mvc.perform(post("/api/auth/register", null, register("evil@example.com", "ADMIN")))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/auth/register", null, register("dup@example.com", "INTERVIEWER"))).andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register", null, register("DUP@example.com", "INTERVIEWER"))).andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordAndUnknownUserBothReturn401WithTheSameMessage() throws Exception {
        createUser("a@example.com", RoleName.RECRUITER);
        mvc.perform(post("/api/auth/login", null, "{\"email\":\"a@example.com\",\"password\":\"Wrong1234\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid email or password"));
        mvc.perform(post("/api/auth/login", null, "{\"email\":\"ghost@example.com\",\"password\":\"Password1\"}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void protectedEndpointsRequireAValidToken() throws Exception {
        createUser("a@example.com", RoleName.RECRUITER);
        mvc.perform(get("/api/auth/me", null)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me", "garbage.token.value")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me", login("a@example.com")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("a@example.com"));
    }

    @Test
    void logoutInvalidatesTheToken() throws Exception {
        createUser("a@example.com", RoleName.RECRUITER);
        String token = login("a@example.com");
        mvc.perform(post("/api/auth/logout", token, "")).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me", token)).andExpect(status().isUnauthorized());
    }

    @Test
    void changingPasswordRequiresTheCurrentOneAndEndsOldSessions() throws Exception {
        createUser("a@example.com", RoleName.INTERVIEWER);
        String token = login("a@example.com");

        mvc.perform(post("/api/auth/change-password", token, "{\"currentPassword\":\"Nope12345\",\"newPassword\":\"NewPassword2\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/change-password", token, "{\"currentPassword\":\"Password1\",\"newPassword\":\"NewPassword2\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/auth/me", token)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login", null, "{\"email\":\"a@example.com\",\"password\":\"NewPassword2\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void disabledUsersLoseAccessImmediately() throws Exception {
        User user = createUser("a@example.com", RoleName.RECRUITER);
        createUser("admin@example.com", RoleName.ADMIN);
        String token = login("a@example.com");
        String admin = login("admin@example.com");

        mvc.perform(put("/api/users/" + user.getId(), admin, "{\"fullName\":\"A\",\"role\":\"RECRUITER\",\"enabled\":false}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/auth/me", token)).andExpect(status().isUnauthorized());
    }
}
