package com.phigros.scoreeditor;

import java.nio.file.Files;
import java.nio.file.Path;
import org.w3c.dom.Document;

import org.junit.Test;
import static org.junit.Assert.assertTrue;

public class PhigrosStoreTest {
    @Test
    public void repeatedSavesPreserveDataAndRejectStaleEdits() throws Exception {
        Path file = Files.createTempFile("phiscore-test", ".xml");
        try {
            Files.write(file, ("<map><string name='Test.Artist.0.Record.IN'>"
                + "{\"s\":960001,\"a\":99.00001,\"c\":0,\"extra\":42}</string></map>").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            PhigrosStore store = new PhigrosStore();
            Document doc = store.load(file.toFile());
            ScoreRecord row = store.records(doc).get(0);
            assertTrue(row.accuracyText().equals("99.00%"));
            assertTrue(!row.isAllPerfect());
            store.updateRecord(doc, row, 1000000, "100", true);
            try {
                store.updateRecord(doc, row, 1, "0", false);
                throw new AssertionError("stale record accepted");
            } catch (IllegalStateException expected) {
                // An outdated edit must not overwrite newer data.
            }
            for (int i = 0; i < 2; i++) {
                store.writeEncrypted(doc, file.toFile());
                assertTrue(store.records(doc).get(0).isAllPerfect());
                ScoreRecord saved = store.records(store.load(file.toFile())).get(0);
                assertTrue(saved.isAllPerfect());
                assertTrue(saved.rawValue.contains("\"extra\":42"));
                assertTrue(saved.key.equals(row.key));
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
