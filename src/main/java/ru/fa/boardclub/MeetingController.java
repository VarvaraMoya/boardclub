package ru.fa.boardclub;

import jakarta.validation.Valid;
import java.security.Principal;
import java.time.*;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class MeetingController {
    private final MeetingService service;
    private final Bookings bookings;
    private final Games games;
    private final Clock clock;

    public MeetingController(MeetingService service, Bookings bookings, Games games, Clock clock) {
        this.service = service;
        this.bookings = bookings;
        this.games = games;
        this.clock = clock;
    }

    @GetMapping("/meetings")
    String list(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "false") boolean all,
                @RequestParam(defaultValue = "early") String sort, Principal viewer, Model model) {
        Set<Long> own = bookings.forUser(viewer.getName()).stream()
                .map(b -> b.getMeeting().getId()).collect(Collectors.toSet());
        model.addAttribute("meetings", service.schedule(q, all, sort));
        model.addAttribute("own", own);
        model.addAttribute("now", LocalDateTime.now(clock));
        model.addAttribute("all", all);
        model.addAttribute("sort", sort);
        return "meetings";
    }

    @GetMapping("/my")
    String mine(Principal viewer, Model model) {
        model.addAttribute("bookings", bookings.forUser(viewer.getName()));
        model.addAttribute("now", LocalDateTime.now(clock));
        return "my";
    }

    @PostMapping("/meetings/{id}/join")
    String join(@PathVariable long id, Principal viewer, RedirectAttributes flash) {
        try {
            service.join(id, viewer.getName());
            flash.addFlashAttribute("notice", "Место за вами. Запись появилась в разделе «Мои записи».");
        } catch (RuleViolation e) {
            flash.addFlashAttribute("problem", e.getMessage());
        }
        return "redirect:/meetings";
    }

    @PostMapping("/my/{id}/cancel")
    String cancel(@PathVariable long id, Principal viewer, RedirectAttributes flash) {
        try {
            service.cancel(id, viewer.getName());
            flash.addFlashAttribute("notice", "Запись отменена. Место снова доступно.");
        } catch (RuleViolation e) {
            flash.addFlashAttribute("problem", e.getMessage());
        }
        return "redirect:/my";
    }

    @GetMapping({"/manage/meetings/new", "/manage/meetings/{id}/edit"})
    String edit(@PathVariable(required = false) Long id, Model model) {
        model.addAttribute("form", id == null ? new MeetingForm(null, null, "", null) :
                MeetingForm.from(service.get(id)));
        return formPage(id, model);
    }

    @PostMapping({"/manage/meetings", "/manage/meetings/{id}"})
    String save(@PathVariable(required = false) Long id, @Valid @ModelAttribute("form") MeetingForm form,
                BindingResult errors, Model model, RedirectAttributes flash) {
        if (!errors.hasErrors()) {
            try {
                service.save(id, form);
                flash.addFlashAttribute("notice", "Встреча сохранена.");
                return "redirect:/meetings";
            } catch (RuleViolation e) {
                errors.reject("input", e.getMessage());
            }
        }
        return formPage(id, model);
    }

    private String formPage(Long id, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("games", games.findAllByOrderByTitle());
        return "meeting-form";
    }

    @GetMapping("/manage/meetings/{id}/delete")
    String confirm(@PathVariable long id, Model model) {
        model.addAttribute("meeting", service.get(id));
        model.addAttribute("count", bookings.countByMeetingId(id));
        return "meeting-delete";
    }

    @PostMapping("/manage/meetings/{id}/delete")
    String delete(@PathVariable long id, @RequestParam(defaultValue = "false") boolean confirmed,
                  RedirectAttributes flash) {
        try {
            service.remove(id, confirmed);
            flash.addFlashAttribute("notice", "Встреча и связанные записи удалены.");
        } catch (RuleViolation e) {
            flash.addFlashAttribute("problem", e.getMessage());
        }
        return "redirect:/meetings";
    }

    @GetMapping("/manage/bookings")
    String directory(@RequestParam(defaultValue = "") String q,
                     @RequestParam(defaultValue = "early") String sort, Model model) {
        Sort order = Sort.by("meeting.startsAt");
        if (sort.equals("late")) order = order.descending();
        model.addAttribute("bookings", bookings.directory(q.strip(), order.and(Sort.by("id"))));
        model.addAttribute("sort", sort);
        return "bookings";
    }
}
