package com.componentinspector.analysis;

import com.componentinspector.config.ScanOptions;
import com.componentinspector.config.SuffixConfig;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InspectionServiceTest {

    @Test
    void inspectsSampleProjectEndToEnd() throws Exception {
        Path root = Path.of(getClass().getClassLoader()
                .getResource("sample-project/settings.gradle").toURI()).getParent();

        Inspection inspection = new InspectionService()
                .inspect(root, SuffixConfig.defaults(), new ScanOptions(false, false), java.util.Set.of());

        assertEquals(6, inspection.model().modules().size());
        assertEquals(3, inspection.model().components().size());
        // billing depends on core (billing-impl -> core-api); the reverse edge does not exist,
        // so the component graph is acyclic and the sample has no rule violations.
        assertTrue(inspection.componentGraph().successors("billing").contains("core"));
        assertTrue(inspection.cycles().isEmpty());
        assertTrue(inspection.violations().isEmpty());
    }
}
