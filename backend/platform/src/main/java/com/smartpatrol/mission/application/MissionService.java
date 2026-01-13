package com.smartpatrol.mission.application;

import org.springframework.stereotype.Service;

@Service
public class MissionService {
    public MissionSummary getSummary() {
        return new MissionSummary(0, 0, 0);
    }
}
