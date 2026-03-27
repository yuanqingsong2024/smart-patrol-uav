package com.smartpatrol.report.application;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "report")
public class ReportProperties {
    private int defaultWindowDays = 7;
    private int cacheTtlSeconds = 30;
    private boolean cacheEnabled = true;
    private int exportMaxRows = 5000;

    public int getDefaultWindowDays() {
        return defaultWindowDays;
    }

    public void setDefaultWindowDays(int defaultWindowDays) {
        this.defaultWindowDays = defaultWindowDays;
    }

    public int getCacheTtlSeconds() {
        return cacheTtlSeconds;
    }

    public void setCacheTtlSeconds(int cacheTtlSeconds) {
        this.cacheTtlSeconds = cacheTtlSeconds;
    }

    public boolean isCacheEnabled() {
        return cacheEnabled;
    }

    public void setCacheEnabled(boolean cacheEnabled) {
        this.cacheEnabled = cacheEnabled;
    }

    public int getExportMaxRows() {
        return exportMaxRows;
    }

    public void setExportMaxRows(int exportMaxRows) {
        this.exportMaxRows = exportMaxRows;
    }
}
