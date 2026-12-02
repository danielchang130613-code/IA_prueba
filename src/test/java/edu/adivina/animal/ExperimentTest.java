package edu.adivina.animal;

import edu.adivina.animal.experiment.ExperimentReport;
import edu.adivina.animal.experiment.ExperimentReportRunner;
import edu.adivina.animal.experiment.Traits;
import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.persistence.DefaultKnowledge;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas del simulador del experimento: que sea reproducible, que la base inicial sea coherente
 * con el oraculo y que el aprendizaje mejore de verdad la tasa de acierto sobre los animales nuevos.
 */
class ExperimentTest {

    @Test
    @DisplayName("El experimento es reproducible: dos ejecuciones con la misma semilla coinciden")
    void experimentIsReproducible() {
        ExperimentReport a = new ExperimentReportRunner(42L).run();
        ExperimentReport b = new ExperimentReportRunner(42L).run();
        assertEquals(a.toMarkdownTable(), b.toMarkdownTable());
    }

    @Test
    @DisplayName("La tabla tiene las fases esperadas y todas las filas son coherentes")
    void tableHasExpectedStages() {
        ExperimentReport report = new ExperimentReportRunner(7L).run();
        List<ExperimentReport.Row> rows = report.getRows();
        assertEquals(11, rows.size(), "Fase 0 + 3 fases x 3 mediciones + control");
        for (ExperimentReport.Row row : rows) {
            assertTrue(row.getAnimals() >= 20, "Siempre hay al menos los 20 animales iniciales");
            assertTrue(row.getQuestions() >= 19, "Siempre hay al menos las 19 preguntas iniciales");
            assertTrue(row.getHitRate() >= 0.0 && row.getHitRate() <= 100.0);
            assertTrue(row.getBalance() > 0.0 && row.getBalance() <= 1.0);
        }
        assertTrue(report.toMarkdownTable().contains("| Etapa |"));
    }

    @Test
    @DisplayName("Sin aprendizaje, los animales nuevos no se aciertan nunca")
    void unknownAnimalsAreNeverGuessed() {
        ExperimentReport report = new ExperimentReportRunner(1L).run();
        for (ExperimentReport.Row row : report.getRows()) {
            if (row.getStage().contains("SIN aprender")) {
                assertEquals(0.0, row.getHitRate(), 1e-9,
                        "Un animal desconocido no puede acertarse por casualidad: " + row.getStage());
            }
        }
    }

    @Test
    @DisplayName("Tras aprender, el sistema acierta el 100% de los animales del lote")
    void learningFixesTheBatch() {
        ExperimentReport report = new ExperimentReportRunner(3L).run();
        for (ExperimentReport.Row row : report.getRows()) {
            if (row.getStage().contains("solo nuevos")) {
                assertEquals(100.0, row.getHitRate(), 1e-9,
                        "Tras aprender cada animal debe poder adivinarse: " + row.getStage());
            }
        }
    }

    @Test
    @DisplayName("La base crece: mas animales, mas preguntas y mas altura al final")
    void treeGrowsDuringExperiment() {
        ExperimentReport report = new ExperimentReportRunner(5L).run();
        ExperimentReport.Row first = report.getRows().get(0);
        ExperimentReport.Row last = report.getRows().get(report.getRows().size() - 2);
        assertTrue(last.getAnimals() > first.getAnimals());
        assertTrue(last.getQuestions() > first.getQuestions());
        assertTrue(last.getHeight() >= first.getHeight());
    }

    @Test
    @DisplayName("El control con preguntas ambiguas colapsa la tasa de acierto")
    void ambiguousQuestionsDegrade() {
        ExperimentReport report = new ExperimentReportRunner(11L).run();
        ExperimentReport.Row control = report.getRows().get(report.getRows().size() - 1);
        assertTrue(control.getStage().contains("ambiguas"));
        assertEquals(0.0, control.getHitRate(), 1e-9,
                "Con una pregunta constante el nuevo animal nunca se alcanza");
        assertTrue(control.getDuplicateQuestions() > 0,
                "El control debe generar preguntas repetidas");
    }

    @Test
    @DisplayName("La base inicial no tiene animales duplicados ni preguntas repetidas")
    void initialTreeHasNoDuplicates() {
        DecisionTree tree = DefaultKnowledge.buildTree();
        assertEquals(0, tree.duplicateQuestionCount());
        assertEquals(20, tree.leaves().size());
        assertTrue(tree.validate().isEmpty());
    }

    @Test
    @DisplayName("Traits traduce en ambos sentidos y respeta el vocabulario")
    void traitsRoundTrip() {
        for (String trait : Traits.TRAITS) {
            String q = Traits.questionFor(trait);
            assertNotNull(q);
            assertEquals(trait, Traits.traitFor(q), "Ida y vuelta falla para " + trait);
        }
        assertNull(Traits.traitFor("¿Pregunta inventada por el usuario?"));
        assertNotNull(Traits.traitFor("¿vive en el agua?"));
    }
}
