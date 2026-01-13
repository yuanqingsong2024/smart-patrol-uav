package com.smartpatrol.report.application;

import org.springframework.stereotype.Service;

@Service
public class ReportService {
    public ReportSummary getSummary() {
        return new ReportSummary(0, 0);
    }
}
