package ru.fa.boardclub;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class GameController {
    private final Catalog catalog;
    public GameController(Catalog catalog) { this.catalog = catalog; }

    @GetMapping("/games")
    String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "") String genre,
                @RequestParam(required = false) Integer players, @RequestParam(required = false) Integer minutes,
                @RequestParam(defaultValue = "title") String sort, Model model) {
        model.addAttribute("games", catalog.search(q, genre, players, minutes, sort));
        model.addAttribute("sort", sort);
        return "games";
    }

    @GetMapping("/games/{id}")
    String detail(@PathVariable long id, Model model) {
        model.addAttribute("game", catalog.get(id));
        return "game";
    }

    @GetMapping({"/manage/games/new", "/manage/games/{id}/edit"})
    String edit(@PathVariable(required = false) Long id, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("form", id == null ? new GameForm("", "", null, null, null, "") :
                GameForm.from(catalog.get(id)));
        return "game-form";
    }

    @PostMapping({"/manage/games", "/manage/games/{id}"})
    String save(@PathVariable(required = false) Long id, @Valid @ModelAttribute("form") GameForm form,
                BindingResult errors, Model model, RedirectAttributes flash) {
        model.addAttribute("id", id);
        if (!errors.hasErrors()) {
            try {
                Game saved = catalog.save(id, form);
                flash.addFlashAttribute("notice", "Игра сохранена.");
                return "redirect:/games/" + saved.getId();
            } catch (RuleViolation e) {
                errors.reject("input", e.getMessage());
            }
        }
        return "game-form";
    }

    @PostMapping("/manage/games/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes flash) {
        try {
            catalog.remove(id);
            flash.addFlashAttribute("notice", "Игра удалена.");
            return "redirect:/games";
        } catch (RuleViolation e) {
            flash.addFlashAttribute("problem", e.getMessage());
            return "redirect:/games/" + id;
        }
    }
}
