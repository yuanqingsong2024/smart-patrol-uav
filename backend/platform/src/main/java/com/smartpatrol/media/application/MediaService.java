package com.smartpatrol.media.application;

import org.springframework.stereotype.Service;

@Service
public class MediaService {
    public MediaSummary getSummary() {
        return new MediaSummary(0, 0);
    }
}
