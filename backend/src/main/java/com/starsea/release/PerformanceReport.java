package com.starsea.release;

import java.util.List;

public record PerformanceReport(boolean passed, List<String> violations) {
}
