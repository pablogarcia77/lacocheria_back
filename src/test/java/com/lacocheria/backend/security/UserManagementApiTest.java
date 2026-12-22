package com.lacocheria.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user-management-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "APP_ADMIN_USERNAME=admin-security",
        "APP_ADMIN_PASSWORD=admin-password",
        "app.jwt.secret=0123456789abcdef0123456789abcdef0123456789abcdef"
})
@Transactional
class UserManagementApiTest {
    @Autowired
    private WebApplicationContext context;
    @Autowired
    private UserAccountRepository users;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService tokens;
    @Autowired
    private JsonMapper jsonMapper;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void neverSuspendsDeletesOrDemotesTheLastActiveAdministrator() throws Exception {
        UserAccount admin = admin();
        String authorization = bearer(admin);

        mvc.perform(put("/api/users/{id}/status", admin.getId()).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/users/{id}", admin.getId()).header("Authorization", authorization))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/users/{id}", admin.getId()).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin-security\",\"role\":\"VENDEDOR\"}"))
                .andExpect(status().isConflict());

        assertThat(users.lockActiveAdministrators(UserRole.ADMINISTRADOR))
                .extracting(UserAccount::getId).containsExactly(admin.getId());
    }

    @Test
    void refusesSelfDestructionAndUsernameChangeEvenWhenAnotherAdminExists() throws Exception {
        UserAccount admin = admin();
        users.saveAndFlush(new UserAccount("backup-admin", passwordEncoder.encode("backup"), UserRole.ADMINISTRADOR));
        String authorization = bearer(admin);

        mvc.perform(put("/api/users/{id}/status", admin.getId()).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/users/{id}", admin.getId()).header("Authorization", authorization))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/users/{id}", admin.getId()).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin-security\",\"role\":\"VENDEDOR\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/users/{id}", admin.getId()).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"renamed-admin\",\"role\":\"ADMINISTRADOR\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/users/{id}", admin.getId()).header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin-security\",\"password\":\"new-admin-password\",\"role\":\"ADMINISTRADOR\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true));
        mvc.perform(get("/api/users").header("Authorization",
                        "Bearer " + loginToken("admin-security", "new-admin-password")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].active").value(true));
        assertThat(users.findById(admin.getId()).orElseThrow().getUsername()).isEqualTo("admin-security");
        assertThat(users.lockActiveAdministrators(UserRole.ADMINISTRADOR)).hasSize(2);
    }

    @Test
    void suspensionRejectsLoginAndExistingTokenUntilReactivationAndEditsRetainStatus() throws Exception {
        String adminAuthorization = bearer(admin());
        mvc.perform(post("/api/users").header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"seller-security\",\"password\":\"seller-password\",\"role\":\"VENDEDOR\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.active").value(true));
        UserAccount seller = users.findByUsername("seller-security").orElseThrow();
        String sellerAuthorization = "Bearer " + loginToken("seller-security", "seller-password");

        mvc.perform(put("/api/users/{id}/status", seller.getId()).header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":null}"))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/users/{id}/status", seller.getId()).header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(seller.getId()))
                .andExpect(jsonPath("$.role").value("VENDEDOR"))
                .andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/users").header("Authorization", adminAuthorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$[1].active").value(false));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"seller-security\",\"password\":\"seller-password\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/plans").header("Authorization", sellerAuthorization))
                .andExpect(status().isUnauthorized());

        mvc.perform(put("/api/users/{id}", seller.getId()).header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"seller-renamed\",\"password\":\"new-password\",\"role\":\"VENDEDOR\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
        assertThat(users.findById(seller.getId()).orElseThrow().isActive()).isFalse();
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"seller-renamed\",\"password\":\"new-password\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(put("/api/users/{id}/status", seller.getId()).header("Authorization", adminAuthorization)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true));
        mvc.perform(get("/api/plans").header("Authorization",
                        "Bearer " + loginToken("seller-renamed", "new-password")))
                .andExpect(status().isOk());
    }

    private UserAccount admin() {
        return users.findByUsername("admin-security").orElseThrow();
    }

    private String bearer(UserAccount account) {
        return "Bearer " + tokens.issueToken(account);
    }

    private String loginToken(String username, String password) throws Exception {
        String response = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return jsonMapper.readTree(response).get("token").asText();
    }
}
