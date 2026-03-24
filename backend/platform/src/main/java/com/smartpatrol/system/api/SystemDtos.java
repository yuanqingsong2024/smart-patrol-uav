package com.smartpatrol.system.api;

import java.time.Instant;
import java.util.List;

public class SystemDtos {
    public record VersionResponse(
        String version,
        String releaseDate,
        String description,
        List<ReleaseNote> releases
    ) {}

    public record ReleaseNote(
        String version,
        String date,
        String notes
    ) {}

}
