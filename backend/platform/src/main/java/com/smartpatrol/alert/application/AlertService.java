package com.smartpatrol.alert.application;

import org.springframework.stereotype.Service;

@Service
public class AlertService {
    public AlertSummary getSummary() {
        return new AlertSummary(0, 0, 0);
    }
}
