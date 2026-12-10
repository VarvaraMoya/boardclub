package ru.fa.boardclub;

import org.slf4j.*;
import org.springframework.dao.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;

@ControllerAdvice(annotations = Controller.class)
public class WebErrors {
    private static final Logger log = LoggerFactory.getLogger(WebErrors.class);

    @ExceptionHandler(RuleViolation.class)
    ModelAndView invalid(RuleViolation e) { return page(HttpStatus.BAD_REQUEST, e.getMessage()); }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ModelAndView format() {
        return page(HttpStatus.BAD_REQUEST, "Проверьте формат числа, даты или выбранного значения.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ModelAndView conflict() {
        return page(HttpStatus.CONFLICT, "Данные изменились или значение уже занято. Обновите страницу.");
    }

    @ExceptionHandler(DataAccessException.class)
    ModelAndView unavailable(DataAccessException e) {
        log.warn("Database operation failed", e);
        return page(HttpStatus.SERVICE_UNAVAILABLE, "Хранилище временно недоступно. Повторите попытку позже.");
    }

    private ModelAndView page(HttpStatus status, String message) {
        ModelAndView view = new ModelAndView("notice-error");
        view.setStatus(status);
        view.addObject("status", status.value());
        view.addObject("messageText", message);
        return view;
    }
}
