package edu.adivina.animal.stats;

import java.util.Objects;

/**
 * Contadores acumulados de las partidas y metricas derivadas.
 *
 * <p>Se guarda el acumulado de preguntas formuladas en todas las partidas para poder calcular la
 * media de preguntas por partida sin conservar el historial completo.</p>
 */
public class Statistics {

    private long played;
    private long hits;
    private long misses;
    private long totalQuestions;
    private long learnedAnimals;

    public Statistics() {
    }

    /** Registra una partida resuelta correctamente por el sistema. */
    public void recordHit(int questionsAsked) {
        played++;
        hits++;
        totalQuestions += Math.max(0, questionsAsked);
    }

    /** Registra una partida en la que el sistema fallo (y por tanto aprendio). */
    public void recordMiss(int questionsAsked) {
        played++;
        misses++;
        totalQuestions += Math.max(0, questionsAsked);
    }

    /** Incrementa el contador de animales aprendidos por el usuario. */
    public void recordLearnedAnimal() {
        learnedAnimals++;
    }

    public long getPlayed() {
        return played;
    }

    public void setPlayed(long played) {
        this.played = played;
    }

    public long getHits() {
        return hits;
    }

    public void setHits(long hits) {
        this.hits = hits;
    }

    public long getMisses() {
        return misses;
    }

    public void setMisses(long misses) {
        this.misses = misses;
    }

    public long getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(long totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public long getLearnedAnimals() {
        return learnedAnimals;
    }

    public void setLearnedAnimals(long learnedAnimals) {
        this.learnedAnimals = learnedAnimals;
    }

    /**
     * Tasa de acierto en porcentaje.
     *
     * @return valor en [0, 100]; 0 si no se ha jugado ninguna partida
     */
    public double hitRate() {
        return played == 0 ? 0.0 : (hits * 100.0) / played;
    }

    /**
     * Media de preguntas formuladas por partida.
     *
     * @return 0 si no se ha jugado ninguna partida
     */
    public double averageQuestions() {
        return played == 0 ? 0.0 : ((double) totalQuestions) / played;
    }

    /** Vuelve todos los contadores a cero (usado por la opcion de reinicio y por los tests). */
    public void reset() {
        played = 0;
        hits = 0;
        misses = 0;
        totalQuestions = 0;
        learnedAnimals = 0;
    }

    /**
     * Copia los valores de otro objeto de estadisticas.
     *
     * @param other origen
     */
    public void copyFrom(Statistics other) {
        Objects.requireNonNull(other, "other");
        this.played = other.played;
        this.hits = other.hits;
        this.misses = other.misses;
        this.totalQuestions = other.totalQuestions;
        this.learnedAnimals = other.learnedAnimals;
    }

    @Override
    public String toString() {
        return String.format(
                "Partidas: %d | Aciertos: %d | Fallos: %d | Tasa: %.1f%% | Preguntas/partida: %.2f | Aprendidos: %d",
                played, hits, misses, hitRate(), averageQuestions(), learnedAnimals);
    }
}
