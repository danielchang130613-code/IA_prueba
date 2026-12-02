package edu.adivina.animal;

import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.persistence.DefaultKnowledge;
import edu.adivina.animal.persistence.KnowledgeBase;
import edu.adivina.animal.stats.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de persistencia: guardado y carga del arbol, base por defecto y recuperacion ante
 * archivos corruptos.
 */
class KnowledgeBaseTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Sin archivo previo se crea la base inicial de 20 animales")
    void loadWithoutFileBootstrapsDefaultTree() {
        Path file = tempDir.resolve("data/base.json");
        KnowledgeBase kb = new KnowledgeBase(file);

        boolean loaded = kb.load();

        assertFalse(loaded, "No habia archivo: debe generarse la base por defecto");
        assertEquals(20, kb.getTree().animalCount());
        assertEquals(0, kb.getStatistics().getPlayed());
        assertFalse(Files.exists(file), "load() no debe escribir el archivo; eso lo hace save()");
    }

    @Test
    @DisplayName("save + load conserva arbol, animales nuevos y estadisticas")
    void saveAndLoadRoundTrip() throws IOException {
        Path file = tempDir.resolve("data/base.json");
        KnowledgeBase kb = new KnowledgeBase(file);
        kb.load();
        kb.getTree().learn(kb.getTree().findLeaf("pulpo"), "calamar", "¿Tiene aletas laterales?", true);
        kb.getStatistics().recordHit(4);
        kb.getStatistics().recordMiss(5);
        kb.getStatistics().recordLearnedAnimal();

        kb.save(file);

        assertTrue(Files.exists(file));
        String json = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertTrue(json.contains("\"arbol\""), "El JSON debe incluir el arbol");
        assertTrue(json.contains("calamar"), "El animal aprendido debe estar en el archivo");
        assertTrue(json.contains("\"estadisticas\""), "El JSON debe incluir las estadisticas");

        KnowledgeBase reloaded = new KnowledgeBase(file);
        assertTrue(reloaded.load(), "El archivo existe y es valido: debe cargarse");
        assertEquals(21, reloaded.getTree().animalCount());
        assertNotNull(reloaded.getTree().findLeaf("calamar"));
        assertEquals(2, reloaded.getStatistics().getPlayed());
        assertEquals(1, reloaded.getStatistics().getHits());
        assertEquals(1, reloaded.getStatistics().getMisses());
        assertEquals(50.0, reloaded.getStatistics().hitRate(), 1e-9);
        assertTrue(reloaded.getTree().validate().isEmpty());
    }

    @Test
    @DisplayName("La estructura del arbol se conserva exactamente (misma forma)")
    void roundTripPreservesTreeShape() throws IOException {
        Path file = tempDir.resolve("arbol.json");
        KnowledgeBase kb = new KnowledgeBase(file);
        DecisionTree original = DefaultKnowledge.buildTree();
        kb.setTree(original);
        kb.save(file);

        KnowledgeBase reloaded = new KnowledgeBase(file);
        reloaded.load();

        assertEquals(original.animalCount(), reloaded.getTree().animalCount());
        assertEquals(original.questionCount(), reloaded.getTree().questionCount());
        assertEquals(original.height(), reloaded.getTree().height());
        assertEquals(original.animalNames(), reloaded.getTree().animalNames());
        assertEquals(original.shape().getAverageDepth(), reloaded.getTree().shape().getAverageDepth(), 1e-9);
    }

    @Test
    @DisplayName("Un archivo corrupto se aparta y se regenera la base inicial")
    void corruptFileIsQuarantined() throws IOException {
        Path file = tempDir.resolve("roto.json");
        Files.createDirectories(file.getParent() == null ? tempDir : file.getParent());
        Files.write(file, "{ esto no es json ".getBytes(StandardCharsets.UTF_8));

        KnowledgeBase kb = new KnowledgeBase(file);
        boolean loaded = kb.load();

        assertFalse(loaded);
        assertEquals(20, kb.getTree().animalCount());
        try (var stream = Files.list(tempDir)) {
            List<Path> files = stream.collect(java.util.stream.Collectors.toList());
            assertTrue(files.stream().anyMatch(p -> p.getFileName().toString().contains(".corrupto-")),
                    "El archivo corrupto debe conservarse con otro nombre");
        }
    }

    @Test
    @DisplayName("Un JSON valido pero sin arbol tambien provoca la regeneracion")
    void jsonWithoutTreeIsRejected() throws IOException {
        Path file = tempDir.resolve("sin_arbol.json");
        Files.write(file, "{\"formato\":\"1.0\"}".getBytes(StandardCharsets.UTF_8));

        KnowledgeBase kb = new KnowledgeBase(file);
        boolean loaded = kb.load();

        assertFalse(loaded);
        assertEquals(20, kb.getTree().animalCount());
    }

    @Test
    @DisplayName("El guardado crea los directorios que falten")
    void saveCreatesParentDirectories() throws IOException {
        Path nested = tempDir.resolve("a/b/c/base.json");
        KnowledgeBase kb = new KnowledgeBase(nested);
        kb.load();
        kb.save(nested);
        assertTrue(Files.exists(nested));
    }

    @Test
    @DisplayName("Las estadisticas sobreviven a un ciclo de guardado")
    void statisticsPersist() throws IOException {
        Path file = tempDir.resolve("stats.json");
        KnowledgeBase kb = new KnowledgeBase(file);
        kb.load();
        Statistics stats = kb.getStatistics();
        stats.recordHit(3);
        stats.recordHit(4);
        stats.recordMiss(6);
        stats.recordLearnedAnimal();
        kb.save(file);

        KnowledgeBase other = new KnowledgeBase(file);
        other.load();
        assertEquals(3, other.getStatistics().getPlayed());
        assertEquals(2, other.getStatistics().getHits());
        assertEquals(13, other.getStatistics().getTotalQuestions());
        assertEquals(13.0 / 3.0, other.getStatistics().averageQuestions(), 1e-9);
    }
}
