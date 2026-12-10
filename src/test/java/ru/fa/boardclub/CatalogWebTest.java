package ru.fa.boardclub;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CatalogWebTest extends ClubIntegrationTest {
    private MockHttpServletRequestBuilder save(String path, String name) {
        return post(path).with(as(staff)).with(csrf()).param("title", name).param("genre", "Семейная")
            .param("minPlayers", "2").param("maxPlayers", "4").param("minutes", "30").param("description", "Партия для семьи.");
    }

    @Test
    void createEditDisplayAndDelete() throws Exception {
        mvc.perform(get("/manage/games/new").with(as(staff))).andExpect(status().isOk());
        mvc.perform(save("/manage/games", "Домино")).andExpect(status().is3xxRedirection());
        Game added = games.findByTitleIgnoreCase("Домино").orElseThrow();
        String url = "/manage/games/" + added.getId();
        mvc.perform(get(url + "/edit").with(as(staff))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Домино")));
        mvc.perform(save(url, "Семейное домино")).andExpect(redirectedUrl("/games/" + added.getId()));
        mvc.perform(get("/games/" + added.getId()).with(as(player)))
            .andExpect(content().string(containsString("Семейное домино")))
            .andExpect(content().string(not(containsString("Редактировать</a>"))));
        mvc.perform(post(url + "/delete").with(as(staff)).with(csrf())).andExpect(redirectedUrl("/games"));
        assertThat(games.existsById(added.getId())).isFalse();
    }

    @Test
    void badFormAndDuplicateTitleLeaveOriginalIntact() throws Exception {
        mvc.perform(post("/manage/games").with(as(staff)).with(csrf()).param("title"," "))
            .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("form", "title", "minutes"));
        mvc.perform(save("/manage/games", "шахматы"))
            .andExpect(model().attributeHasErrors("form")).andExpect(content().string(containsString("уже есть")));
        mvc.perform(post("/manage/games").with(as(staff)).with(csrf()).param("title", "Тест")
            .param("genre", "Логика").param("minPlayers","4").param("maxPlayers","2")
            .param("minutes","30").param("description","Описание"))
            .andExpect(model().attributeHasErrors("form"));
        assertThat(games.count()).isOne();
    }

    @Test
    void referencedGameCannotBeDeleted() throws Exception {
        mvc.perform(post("/manage/games/" + game.getId() + "/delete").with(as(staff)).with(csrf()))
            .andExpect(redirectedUrl("/games/" + game.getId())).andExpect(flash().attributeExists("problem"));
        assertThat(games.count()).isOne();
    }

    @ParameterizedTest
    @CsvSource({"title,Домино", "title-desc,Шахматы", "time,Домино", "time-desc,Шахматы"})
    void requestedSortDefinesTableOrder(String sort, String first) throws Exception {
        catalog.save(null, new GameForm("Домино", "Семейная", 2, 4, 20, "Описание"));
        String html = mvc.perform(get("/games").with(as(player)).param("sort",sort))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        String second = first.equals("Домино") ? "Шахматы" : "Домино";
        assertThat(html.indexOf(">" + first + "<")).isBetween(0,html.indexOf(">" + second + "<") - 1);
    }

    @Test
    void filtersCombineAndAnEmptyResultHasMessage() throws Exception {
        mvc.perform(get("/games").with(as(player)).param("q","АХМ").param("genre","трат")
            .param("players","2").param("minutes","45"))
            .andExpect(content().string(containsString("Шахматы")));
        mvc.perform(get("/games").with(as(player)).param("players","3"))
            .andExpect(content().string(containsString("Игры не найдены")));
    }

    @ParameterizedTest
    @CsvSource({"players,0", "players,101", "minutes,-2", "minutes,1441", "minutes,abc"})
    void rejectsInvalidFilter(String key, String value) throws Exception {
        mvc.perform(get("/games").with(as(player)).param(key,value)).andExpect(status().isBadRequest())
            .andExpect(content().string(containsString("Операция не выполнена")));
        mvc.perform(get("/games").with(as(player))).andExpect(status().isOk());
    }

    @Test
    void modelTextIsShownLiterallyAndSearchTreatsPunctuationAsText() throws Exception {
        Game added = catalog.save(null, new GameForm("Игра O'Brien 100%", "Семейная", 2, 4, 20, "Текст <пример> & детали."));
        mvc.perform(get("/games/" + added.getId()).with(as(player)))
            .andExpect(content().string(containsString("Текст &lt;пример&gt; &amp; детали.")));
        assertThat(catalog.search("O'Brien 100%", "", null, null, "title")).extracting(Game::getId).containsExactly(added.getId());
    }

    @Test
    void missingGameReturns404() throws Exception {
        mvc.perform(get("/games/99999").with(as(player))).andExpect(status().isNotFound());
        mvc.perform(get("/manage/games/99999/edit").with(as(staff))).andExpect(status().isNotFound());
    }
}
