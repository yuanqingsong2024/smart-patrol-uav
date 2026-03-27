package com.smartpatrol.algorithm.application;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "algorithm.alert")
public class AlgorithmAlertProperties {
    private List<AlertTemplate> templates = new ArrayList<>();

    public List<AlertTemplate> getTemplates() {
        return templates;
    }

    public void setTemplates(List<AlertTemplate> templates) {
        this.templates = templates == null ? new ArrayList<>() : templates;
    }

    public static class AlertTemplate {
        private String code;
        private String name;
        private String level;
        private String reason;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getLevel() {
            return level;
        }

        public void setLevel(String level) {
            this.level = level;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
