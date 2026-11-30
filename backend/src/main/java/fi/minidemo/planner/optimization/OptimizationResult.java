package fi.minidemo.planner.optimization;

import fi.minidemo.planner.domain.Shift;
import java.util.List;
import java.util.Map;

public record OptimizationResult(
        List<Shift> shifts,
        List<PlanIssue> issues,
        Map<String, Long> employeeHours,
        Map<String, Integer> fulfilledPreferences,
        boolean complete,
        String message
) {}
