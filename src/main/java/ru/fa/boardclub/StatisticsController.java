package ru.fa.boardclub;

import java.time.*;
import java.util.EnumMap;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class StatisticsController {
    private final Statistics statistics;
    private final ClubUsers users;
    private final Clock clock;

    public StatisticsController(Statistics statistics, ClubUsers users, Clock clock) {
        this.statistics = statistics;
        this.users = users;
        this.clock = clock;
    }

    @GetMapping("/manage/statistics")
    String index(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                 Authentication auth, Model model) {
        LocalDate today = LocalDate.now(clock);
        if (from == null) from = today.withDayOfMonth(1);
        if (to == null) to = today.withDayOfMonth(today.lengthOfMonth());
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("stats", statistics.forPeriod(from, to));
        if (auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"))) {
            var counts = new EnumMap<Role, Long>(Role.class);
            for (Role role : Role.values()) counts.put(role, users.countByRole(role));
            model.addAttribute("totalUsers", counts.values().stream().mapToLong(Long::longValue).sum());
            model.addAttribute("roleCounts", counts);
        }
        return "statistics";
    }
}
