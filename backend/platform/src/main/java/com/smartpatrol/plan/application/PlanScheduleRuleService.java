package com.smartpatrol.plan.application;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.plan.domain.PlanScheduleFrequency;
import com.smartpatrol.plan.domain.PlanScheduleRule;
import com.smartpatrol.plan.domain.PlanStatus;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.stereotype.Service;

@Service
public class PlanScheduleRuleService {
    private static final String DEFAULT_TIMEZONE = "Asia/Shanghai";
    private static final LocalTime DEFAULT_WINDOW_START = LocalTime.of(0, 0);
    private static final LocalTime DEFAULT_WINDOW_END = LocalTime.of(23, 59);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final ObjectMapper objectMapper;

    public PlanScheduleRuleService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<PlanScheduleWindow> buildWindows(
        PlanScheduleRule rule,
        LocalDate rangeStart,
        LocalDate rangeEnd,
        int limit
    ) {
        if (rule == null || rangeStart == null || rangeEnd == null) {
            return Collections.emptyList();
        }
        if (limit <= 0) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "schedule limit must be positive", limit);
        }
        if (rangeEnd.isBefore(rangeStart)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "schedule endDate before startDate", rangeEnd);
        }
        LocalTime windowStart = rule.getWindowStart() == null ? DEFAULT_WINDOW_START : rule.getWindowStart();
        LocalTime windowEnd = rule.getWindowEnd() == null ? DEFAULT_WINDOW_END : rule.getWindowEnd();
        ZoneId zone = resolveZone(rule.getTimezone());
        List<PlanScheduleWindow> windows = new ArrayList<>();
        LocalDate cursor = rangeStart;
        while (!cursor.isAfter(rangeEnd) && windows.size() < limit) {
            if (matches(rule, cursor)) {
                Instant start = cursor.atTime(windowStart).atZone(zone).toInstant();
                Instant end = cursor.atTime(windowEnd).atZone(zone).toInstant();
                windows.add(new PlanScheduleWindow(start, start, end, cursor));
            }
            cursor = cursor.plusDays(1);
        }
        return windows;
    }

    public PlanScheduleRule parseRule(Map<String, Object> rawRule) {
        if (rawRule == null || rawRule.isEmpty()) {
            return null;
        }
        PlanScheduleFrequency frequency = PlanScheduleFrequency.from(getString(rawRule, "frequency"));
        if (frequency == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid schedule frequency", null);
        }
        int interval = getInt(rawRule, "interval", 1);
        if (interval <= 0) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Schedule interval must be positive", interval);
        }
        List<Integer> daysOfWeek = parseIntList(rawRule.get("daysOfWeek"), 1, 7, "daysOfWeek");
        List<Integer> daysOfMonth = parseIntList(rawRule.get("daysOfMonth"), 1, 31, "daysOfMonth");
        LocalDate startDate = parseDate(getString(rawRule, "startDate"), "startDate");
        LocalDate endDate = parseDateOptional(getString(rawRule, "endDate"), "endDate");
        if (startDate == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "startDate required", null);
        }
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "endDate must be after startDate", null);
        }
        if (frequency == PlanScheduleFrequency.WEEKLY && (daysOfWeek == null || daysOfWeek.isEmpty())) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "daysOfWeek required for weekly rule", null);
        }
        if (frequency == PlanScheduleFrequency.MONTHLY && (daysOfMonth == null || daysOfMonth.isEmpty())) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "daysOfMonth required for monthly rule", null);
        }
        String timeWindow = getString(rawRule, "timeWindow");
        LocalTime windowStart;
        LocalTime windowEnd;
        if (timeWindow == null || timeWindow.isBlank()) {
            windowStart = DEFAULT_WINDOW_START;
            windowEnd = DEFAULT_WINDOW_END;
        } else {
            LocalTime[] window = parseTimeWindow(timeWindow);
            windowStart = window[0];
            windowEnd = window[1];
        }
        String timezone = getString(rawRule, "timezone");
        if (timezone == null || timezone.isBlank()) {
            timezone = DEFAULT_TIMEZONE;
        }
        validateTimezone(timezone);
        Integer maxRuns = getInteger(rawRule, "maxRuns");
        if (maxRuns != null && maxRuns <= 0) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "maxRuns must be positive", maxRuns);
        }
        PlanScheduleRule rule = new PlanScheduleRule();
        rule.setFrequency(frequency);
        rule.setInterval(interval);
        rule.setDaysOfWeek(daysOfWeek);
        rule.setDaysOfMonth(daysOfMonth);
        rule.setStartDate(startDate);
        rule.setEndDate(endDate);
        rule.setWindowStart(windowStart);
        rule.setWindowEnd(windowEnd);
        rule.setTimezone(timezone);
        rule.setMaxRuns(maxRuns);
        return rule;
    }

    public String normalizeToJson(PlanScheduleRule rule) {
        if (rule == null) {
            return null;
        }
        Map<String, Object> normalized = toMap(rule);
        try {
            return objectMapper.writeValueAsString(normalized);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Failed to encode schedule rule", ex.getMessage());
        }
    }

    public Map<String, Object> parseJson(String scheduleRuleJson) {
        if (scheduleRuleJson == null || scheduleRuleJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(scheduleRuleJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid schedule rule json", ex.getMessage());
        }
    }

    public int comparePriority(Plan left, Plan right) {
        if (left == null && right == null) {
            return 0;
        }
        if (left == null) {
            return -1;
        }
        if (right == null) {
            return 1;
        }
        int statusCompare = Integer.compare(priorityValue(left.getStatus()), priorityValue(right.getStatus()));
        if (statusCompare != 0) {
            return statusCompare;
        }
        if (left.getCreatedAt() != null && right.getCreatedAt() != null) {
            int createdCompare = left.getCreatedAt().compareTo(right.getCreatedAt());
            if (createdCompare != 0) {
                return -createdCompare;
            }
        }
        Long leftId = left.getId();
        Long rightId = right.getId();
        if (leftId == null || rightId == null) {
            return 0;
        }
        return rightId.compareTo(leftId);
    }

    private int priorityValue(PlanStatus status) {
        if (status == null) {
            return 0;
        }
        return switch (status) {
            case APPROVED -> 4;
            case SUBMITTED -> 3;
            case DRAFT -> 2;
            case REJECTED -> 1;
        };
    }

    private Map<String, Object> toMap(PlanScheduleRule rule) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("frequency", rule.getFrequency() == null ? null : rule.getFrequency().toValue());
        data.put("interval", rule.getInterval());
        if (rule.getDaysOfWeek() != null && !rule.getDaysOfWeek().isEmpty()) {
            data.put("daysOfWeek", rule.getDaysOfWeek());
        }
        if (rule.getDaysOfMonth() != null && !rule.getDaysOfMonth().isEmpty()) {
            data.put("daysOfMonth", rule.getDaysOfMonth());
        }
        if (rule.getStartDate() != null) {
            data.put("startDate", rule.getStartDate().format(DATE_FORMAT));
        }
        if (rule.getEndDate() != null) {
            data.put("endDate", rule.getEndDate().format(DATE_FORMAT));
        }
        if (rule.getWindowStart() != null && rule.getWindowEnd() != null) {
            data.put("timeWindow", formatWindow(rule.getWindowStart(), rule.getWindowEnd()));
        }
        if (rule.getTimezone() != null) {
            data.put("timezone", rule.getTimezone());
        }
        if (rule.getMaxRuns() != null) {
            data.put("maxRuns", rule.getMaxRuns());
        }
        return data;
    }

    private String formatWindow(LocalTime start, LocalTime end) {
        return start.format(TIME_FORMAT) + "-" + end.format(TIME_FORMAT);
    }

    private boolean matches(PlanScheduleRule rule, LocalDate date) {
        LocalDate startDate = rule.getStartDate();
        if (startDate == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "schedule startDate missing", null);
        }
        if (date.isBefore(startDate)) {
            return false;
        }
        LocalDate endDate = rule.getEndDate();
        if (endDate != null && date.isAfter(endDate)) {
            return false;
        }
        PlanScheduleFrequency frequency = rule.getFrequency();
        if (frequency == null) {
            return false;
        }
        int interval = rule.getInterval() <= 0 ? 1 : rule.getInterval();
        return switch (frequency) {
            case ONCE -> date.equals(startDate);
            case DAILY -> isDailyMatch(startDate, date, interval);
            case WEEKLY -> isWeeklyMatch(rule, startDate, date, interval);
            case MONTHLY -> isMonthlyMatch(rule, startDate, date, interval);
        };
    }

    private boolean isDailyMatch(LocalDate startDate, LocalDate date, int interval) {
        long days = ChronoUnit.DAYS.between(startDate, date);
        return days >= 0 && days % interval == 0;
    }

    private boolean isWeeklyMatch(PlanScheduleRule rule, LocalDate startDate, LocalDate date, int interval) {
        if (rule.getDaysOfWeek() == null || rule.getDaysOfWeek().isEmpty()) {
            return false;
        }
        long weeks = ChronoUnit.WEEKS.between(startDate, date);
        if (weeks < 0 || weeks % interval != 0) {
            return false;
        }
        int weekday = date.getDayOfWeek().getValue();
        return rule.getDaysOfWeek().contains(weekday);
    }

    private boolean isMonthlyMatch(PlanScheduleRule rule, LocalDate startDate, LocalDate date, int interval) {
        if (rule.getDaysOfMonth() == null || rule.getDaysOfMonth().isEmpty()) {
            return false;
        }
        long months = ChronoUnit.MONTHS.between(startDate.withDayOfMonth(1), date.withDayOfMonth(1));
        if (months < 0 || months % interval != 0) {
            return false;
        }
        int dayOfMonth = date.getDayOfMonth();
        return rule.getDaysOfMonth().contains(dayOfMonth);
    }

    private String getString(Map<String, Object> raw, String key) {
        Object value = raw.get(key);
        if (value == null) {
            return null;
        }
        String str = String.valueOf(value).trim();
        return str.isEmpty() ? null : str;
    }

    private int getInt(Map<String, Object> raw, String key, int defaultValue) {
        Integer value = getInteger(raw, key);
        return value == null ? defaultValue : value;
    }

    private Integer getInteger(Map<String, Object> raw, String key) {
        Object value = raw.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid integer for " + key, value);
        }
    }

    private List<Integer> parseIntList(Object raw, int min, int max, String field) {
        if (raw == null) {
            return null;
        }
        List<Integer> values = new ArrayList<>();
        if (raw instanceof List<?> list) {
            for (Object item : list) {
                values.add(parseInt(item, field));
            }
        } else if (raw instanceof String str) {
            String trimmed = str.trim();
            if (!trimmed.isEmpty()) {
                String[] parts = trimmed.split(",");
                for (String part : parts) {
                    values.add(parseInt(part, field));
                }
            }
        } else if (raw instanceof Number) {
            values.add(((Number) raw).intValue());
        } else {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid " + field, raw);
        }
        Set<Integer> normalized = new TreeSet<>();
        for (Integer value : values) {
            if (value == null) {
                continue;
            }
            if (value < min || value > max) {
                throw new ApiException(ErrorCode.INVALID_PARAM, field + " out of range", value);
            }
            normalized.add(value);
        }
        if (normalized.isEmpty()) {
            return Collections.emptyList();
        }
        return new ArrayList<>(normalized);
    }

    private Integer parseInt(Object value, String field) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid " + field + " item", value);
        }
    }

    private LocalDate parseDate(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim(), DATE_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid date for " + field, value);
        }
    }

    private LocalDate parseDateOptional(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return parseDate(value, field);
    }

    private LocalTime[] parseTimeWindow(String window) {
        String[] parts = window.split("-");
        if (parts.length != 2) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid timeWindow", window);
        }
        try {
            LocalTime start = LocalTime.parse(parts[0].trim(), TIME_FORMAT);
            LocalTime end = LocalTime.parse(parts[1].trim(), TIME_FORMAT);
            if (!end.isAfter(start)) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "timeWindow end must be after start", window);
            }
            return new LocalTime[] {start, end};
        } catch (DateTimeParseException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid timeWindow", window);
        }
    }

    private void validateTimezone(String timezone) {
        try {
            ZoneId.of(timezone, ZoneId.SHORT_IDS);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid timezone", timezone);
        }
    }

    private ZoneId resolveZone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return ZoneId.of(DEFAULT_TIMEZONE);
        }
        try {
            return ZoneId.of(timezone.trim(), ZoneId.SHORT_IDS);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid timezone", timezone);
        }
    }
}
