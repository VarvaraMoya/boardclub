package ru.fa.boardclub;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.mock.web.MockHttpSession;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AccountWebTest extends ClubIntegrationTest {
    @ParameterizedTest
    @ValueSource(strings = {"/", "/games", "/meetings", "/my", "/about", "/manage/bookings", "/manage/statistics", "/admin/users"})
    void guestMustLogIn(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void registrationUsesMemberRoleAndStoresOnlyHash() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/signup")).andExpect(status().isOk());
        mvc.perform(post("/signup").with(csrf()).param("login","NewUser")
            .param("displayName","Варя").param("password",PASSWORD).param("role","ADMIN"))
            .andExpect(redirectedUrl("/login?created"));
        ClubUser saved = users.findByLogin("newuser").orElseThrow();
        assertThat(saved.getDisplayName()).isEqualTo("Варя");
        assertThat(saved.getRole()).isEqualTo(Role.MEMBER);
        assertThat(saved.getPasswordHash()).isNotEqualTo(PASSWORD);
        assertThat(encoder.matches(PASSWORD, saved.getPasswordHash())).isTrue();
        mvc.perform(formLogin().user("NewUser").password(PASSWORD)).andExpect(authenticated().withUsername("newuser"));
    }

    @ParameterizedTest
    @CsvSource({"PLAYER,Goodpass123", "admin,Goodpass123", "newperson,tiny", "!,Goodpass123"})
    void invalidRegistrationDoesNotCreateAccount(String login, String password) throws Exception {
        mvc.perform(post("/signup").with(csrf()).param("login",login).param("displayName","Имя").param("password",password))
            .andExpect(model().attributeHasErrors("form"));
        assertThat(users.count()).isEqualTo(4);
    }

    @Test
    void multibytePasswordIsValidatedBeforeEncoding() throws Exception {
        mvc.perform(post("/signup").with(csrf()).param("login","newperson").param("displayName","Имя")
            .param("password","я".repeat(37))).andExpect(model().attributeHasErrors("form"))
            .andExpect(content().string(containsString("72 байт")));
    }

    @Test
    void wrongPasswordAndUnknownUserDoNotCreateSessionAccess() throws Exception {
        mvc.perform(formLogin().user("player").password("wrong")).andExpect(unauthenticated());
        mvc.perform(formLogin().user("unknown").password(PASSWORD)).andExpect(unauthenticated());
    }

    @Test
    void loginAuthorPageAndLogout() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(formLogin().user("player").password(PASSWORD))
            .andExpect(redirectedUrl("/games")).andReturn().getRequest().getSession(false);
        mvc.perform(get("/").session(session)).andExpect(redirectedUrl("/games"));
        mvc.perform(get("/about").session(session)).andExpect(status().isOk())
            .andExpect(content().string(containsString("Маслова Варвара Ивановна")))
            .andExpect(content().string(containsString("ТРПО24-3")))
            .andExpect(content().string(containsString("245217@edu.fa.ru")));
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/login?logout"));
        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void onlyAdministratorSeesAndChangesRoles() throws Exception {
        mvc.perform(get("/admin/users").with(as(player))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/" + guest.getId() + "/role").with(as(staff)).with(csrf()).param("role","ADMIN"))
            .andExpect(status().isForbidden());
        mvc.perform(get("/admin/users").with(as(admin))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Назначение роли")));
        mvc.perform(post("/admin/users/" + guest.getId() + "/role").with(as(admin)).with(csrf()).param("role","STAFF"))
            .andExpect(redirectedUrl("/admin/users")).andExpect(flash().attributeExists("notice"));
        assertThat(users.findById(guest.getId()).orElseThrow().getRole()).isEqualTo(Role.STAFF);
        mvc.perform(post("/admin/users/" + admin.getId() + "/role").with(as(admin)).with(csrf()).param("role","MEMBER"))
            .andExpect(flash().attributeExists("problem"));
        assertThat(users.findById(admin.getId()).orElseThrow().getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void changedRoleEndsExistingLoginOnNextRequest() throws Exception {
        MockHttpSession session = (MockHttpSession) mvc.perform(formLogin().user("staff").password(PASSWORD))
            .andExpect(authenticated()).andReturn().getRequest().getSession(false);
        accounts.changeRole(staff.getId(), Role.MEMBER, "admin");
        mvc.perform(get("/manage/bookings").session(session)).andExpect(redirectedUrl("/login?role"));
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(formLogin().user("staff").password(PASSWORD)).andExpect(authenticated().withRoles("MEMBER"));
    }

    @Test
    void rejectsMissingCsrfTokenWithoutChangingData() throws Exception {
        mvc.perform(post("/manage/games/" + game.getId() + "/delete").with(as(admin))).andExpect(status().isForbidden());
        mvc.perform(post("/meetings/" + meeting.getId() + "/join").with(as(player))).andExpect(status().isForbidden());
        assertThat(games.count()).isOne();
        assertThat(bookings.count()).isZero();
    }
}
