package edu.adivina.animal.experiment;

import edu.adivina.animal.model.DecisionTree;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Resultado completo del experimento de aprendizaje incremental, con utilidades para volcarlo a
 * Markdown (tabla de metricas del informe).
 */
public class ExperimentReport {

    /** Una fila de la tabla de metricas. */
    public static final class Row {
        private final String stage;
        private final int animals;
        private final int questions;
        private final int height;
        private final double averageDepth;
        private final double balance;
        private final int duplicateQuestions;
        private final double hitRate;
        private final double averageQuestions;
        private final int hits;
        private final int misses;

        Row(String stage, DecisionTree.Shape shape, int[] stats) {
            this.stage = stage;
            this.animals = shape.getAnimals();
            this.questions = shape.getQuestions();
            this.height = shape.getHeight();
            this.averageDepth = shape.getAverageDepth();
            this.balance = shape.getBalance();
            this.duplicateQuestions = shape.getDuplicateQuestions();
            this.hits = stats[0];
            this.misses = stats[1];
            int total = this.hits + this.misses;
            this.hitRate = total == 0 ? 0.0 : this.hits * 100.0 / total;
            this.averageQuestions = stats[3] == 0 ? 0.0 : ((double) stats[2]) / stats[3];
        }

        public String getStage() {
            return stage;
        }

        public int getAnimals() {
            return animals;
        }

        public int getQuestions() {
            return questions;
        }

        public int getHeight() {
            return height;
        }

        public double getAverageDepth() {
            return averageDepth;
        }

        public double getBalance() {
            return balance;
        }

        public double getHitRate() {
            return hitRate;
        }

        public double getAverageQuestions() {
            return averageQuestions;
        }

        public int getDuplicateQuestions() {
            return duplicateQuestions;
        }

        public int getHits() {
            return hits;
        }

        public int getMisses() {
            return misses;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final List<String> log = new ArrayList<>();

    void addRow(Row row) {
        rows.add(row);
    }

    void addLog(String line) {
        log.add(line);
    }

    public List<Row> getRows() {
        return rows;
    }

    public List<String> getLog() {
        return log;
    }

    /**
     * Genera la tabla de metricas en Markdown.
     *
     * @return tabla lista para pegar en el informe
     */
    public String toMarkdownTable() {
        StringBuilder sb = new StringBuilder();
        sb.append("| Etapa | Animales | Preguntas | Repetidas | Altura | Prof. media | Equilibrio | Aciertos | Fallos | Tasa de acierto | Preguntas/partida |\n");
        sb.append("|-------|---------:|----------:|----------:|-------:|------------:|-----------:|---------:|-------:|----------------:|------------------:|\n");
        for (Row r : rows) {
            sb.append(String.format(Locale.ROOT,
                    "| %s | %d | %d | %d | %d | %.2f | %.2f | %d | %d | %.1f %% | %.2f |%n",
                    r.stage, r.animals, r.questions, r.duplicateQuestions, r.height, r.averageDepth,
                    r.balance, r.hits, r.misses, r.hitRate, r.averageQuestions));
        }
        return sb.toString();
    }
}
