package ru.fa.boardclub;

import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {
    private final Accounts accounts;
    private final ClubUsers users;

    public AccountController(Accounts accounts, ClubUsers users) {
        this.accounts = accounts;
        this.users = users;
    }

    @GetMapping("/")
    String home() { return "redirect:/games"; }

    @GetMapping("/login")
    String login() { return "login"; }

    @GetMapping("/signup")
    String signup(Model model) {
        model.addAttribute("form", new SignupForm("", "", ""));
        return "signup";
    }

    @PostMapping("/signup")
    String register(@Valid @ModelAttribute("form") SignupForm form, BindingResult errors) {
        if (!errors.hasErrors()) {
            try {
                accounts.register(form);
                return "redirect:/login?created";
            } catch (RuleViolation e) {
                errors.reject("input", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                errors.reject("conflict", "Этот логин уже занят.");
            }
        }
        return "signup";
    }

    @GetMapping("/admin/users")
    String users(Model model) {
        model.addAttribute("users", users.findAllByOrderByLogin());
        model.addAttribute("roles", Role.values());
        return "users";
    }

    @PostMapping("/admin/users/{id}/role")
    String change(@PathVariable long id, @RequestParam Role role, Principal principal, RedirectAttributes flash) {
        try {
            accounts.changeRole(id, role, principal.getName());
            flash.addFlashAttribute("notice", "Роль сохранена.");
        } catch (RuleViolation e) {
            flash.addFlashAttribute("problem", e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/about")
    String about(Model model, @Value("${club.author-contact}") String contact,
                 @Value("${club.author-start}") String start, @Value("${club.author-finish}") String finish) {
        model.addAttribute("contact", contact);
        model.addAttribute("start", start);
        model.addAttribute("finish", finish);
        return "about";
    }
}
