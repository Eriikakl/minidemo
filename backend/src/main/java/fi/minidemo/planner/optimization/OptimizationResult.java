package fi.minidemo.planner.optimization;

import fi.minidemo.planner.domain.Shift;
import java.util.List;
import java.util.Map;

/** Optimoinnin tulos: vuorot, ongelmat, työntekijätunnit ja käyttöliittymän tilaviesti. */
public record OptimizationResult(
        List<Shift> shifts,
        List<PlanIssue> issues,
        Map<String, Long> employeeHours,
        Map<String, Integer> fulfilledPreferences,
        boolean complete,
        String message
) {}
