package com.smartpatrol;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
    "media.preview.secret=test-preview-secret",
    "media.callback.secret=test-callback-secret"
})
class SmartPatrolApplicationTests {
    @Test
    void contextLoads() {
    }
}
