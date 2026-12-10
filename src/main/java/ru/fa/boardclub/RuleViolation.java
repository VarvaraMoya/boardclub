package ru.fa.boardclub;

public class RuleViolation extends RuntimeException {
    public RuleViolation(String message) { super(message); }
}
