package edu.adivina.animal;

import edu.adivina.animal.stats.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pruebas de los contadores y de las metricas derivadas.
 */
class StatisticsTest {

    @Test
    @DisplayName("Una instancia nueva tiene todo a cero y no divide por cero")
    void emptyStatistics() {
        Statistics s = new Statistics();
        assertEquals(0, s.getPlayed());
        assertEquals(0.0, s.hitRate(), 1e-9);
        assertEquals(0.0, s.averageQuestions(), 1e-9);
    }

    @Test
    @DisplayName("Aciertos y fallos actualizan partidas, tasa y media de preguntas")
    void countersAndRates() {
        Statistics s = new Statistics();
        s.recordHit(3);
        s.recordMiss(5);
        s.recordHit(4);
        s.recordMiss(6);

        assertEquals(4, s.getPlayed());
        assertEquals(2, s.getHits());
        assertEquals(2, s.getMisses());
        assertEquals(50.0, s.hitRate(), 1e-9);
        assertEquals(18.0 / 4.0, s.averageQuestions(), 1e-9);
        assertEquals(18, s.getTotalQuestions());
    }

    @Test
    @DisplayName("Tasa de acierto del 100% y del 0%")
    void extremeRates() {
        Statistics allHits = new Statistics();
        allHits.recordHit(2);
        allHits.recordHit(2);
        assertEquals(100.0, allHits.hitRate(), 1e-9);

        Statistics allMisses = new Statistics();
        allMisses.recordMiss(2);
        assertEquals(0.0, allMisses.hitRate(), 1e-9);
        assertEquals(1, allMisses.getPlayed());
    }

    @Test
    @DisplayName("Las preguntas negativas no restan (se acotan a cero)")
    void negativeQuestionsAreClamped() {
        Statistics s = new Statistics();
        s.recordHit(-5);
        assertEquals(0, s.getTotalQuestions());
        assertEquals(1, s.getPlayed());
    }

    @Test
    @DisplayName("reset vuelve a cero y copyFrom copia todos los campos")
    void resetAndCopy() {
        Statistics s = new Statistics();
        s.recordHit(1);
        s.recordMiss(2);
        s.recordLearnedAnimal();

        Statistics copy = new Statistics();
        copy.copyFrom(s);
        assertEquals(s.getPlayed(), copy.getPlayed());
        assertEquals(s.getHits(), copy.getHits());
        assertEquals(s.getMisses(), copy.getMisses());
        assertEquals(s.getTotalQuestions(), copy.getTotalQuestions());
        assertEquals(s.getLearnedAnimals(), copy.getLearnedAnimals());

        s.reset();
        assertEquals(0, s.getPlayed());
        assertEquals(0, s.getLearnedAnimals());
    }

    @Test
    @DisplayName("toString resume las metricas principales")
    void toStringSummary() {
        Statistics s = new Statistics();
        s.recordHit(2);
        String text = s.toString();
        org.junit.jupiter.api.Assertions.assertTrue(text.contains("Partidas: 1"));
        org.junit.jupiter.api.Assertions.assertTrue(text.contains("100.0%"));
    }
}
