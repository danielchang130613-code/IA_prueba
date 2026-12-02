package edu.adivina.animal.logic;

import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.model.Node;
import edu.adivina.animal.stats.Statistics;
import edu.adivina.animal.ui.ConsoleIO;
import edu.adivina.animal.ui.EndOfInputException;

/**
 * Bucle de una partida: adivinar, comprobar y (si falla) aprender.
 *
 * <p>El flujo es siempre el mismo:</p>
 * <ol>
 *   <li>Se recorre el arbol preguntando Si/No hasta una hoja.</li>
 *   <li>Se propone el animal de la hoja.</li>
 *   <li>Si acierta, se contabiliza un acierto y termina la partida.</li>
 *   <li>Si falla, se pide el animal pensado y una pregunta que lo distinga; se inserta el nuevo
 *       nodo (aprendizaje incremental) y se contabiliza un fallo.</li>
 * </ol>
 *
 * <p>La clase no escribe archivos: la persistencia la dispara {@code Main} al salir, de modo que
 * los tests pueden jugar partidas sin tocar el disco.</p>
 */
public class Game {

    /** Resultado de una partida, para tests y para la tabla del experimento. */
    public enum Outcome {
        /** El sistema adivino el animal. */
        HIT,
        /** El sistema fallo y aprendio un animal nuevo. */
        MISS,
        /** El sistema fallo pero el animal ya existia en la base (no se aprende nada). */
        MISS_ALREADY_KNOWN
    }

    /** Resumen de una partida. */
    public static final class Result {
        private final Outcome outcome;
        private final String guessedAnimal;
        private final String thoughtAnimal;
        private final int questions;

        Result(Outcome outcome, String guessedAnimal, String thoughtAnimal, int questions) {
            this.outcome = outcome;
            this.guessedAnimal = guessedAnimal;
            this.thoughtAnimal = thoughtAnimal;
            this.questions = questions;
        }

        public Outcome getOutcome() {
            return outcome;
        }

        public String getGuessedAnimal() {
            return guessedAnimal;
        }

        public String getThoughtAnimal() {
            return thoughtAnimal;
        }

        public int getQuestions() {
            return questions;
        }

        public boolean isHit() {
            return outcome == Outcome.HIT;
        }

        public boolean learned() {
            return outcome == Outcome.MISS;
        }
    }

    private final DecisionTree tree;
    private final Statistics statistics;
    private final ConsoleIO io;

    /**
     * @param tree       base de conocimiento
     * @param statistics contadores de la sesion
     * @param io         consola
     */
    public Game(DecisionTree tree, Statistics statistics, ConsoleIO io) {
        this.tree = tree;
        this.statistics = statistics;
        this.io = io;
    }

    /**
     * Juega una partida completa contra el usuario de la consola.
     *
     * @return resultado de la partida
     */
    public Result play() {
        io.println();
        io.println("Piensa en un animal... (responde s/n)");
        DecisionTree.Guess guess;
        try {
            guess = tree.guess(io::askYesNo);
        } catch (EndOfInputException e) {
            io.println();
            io.println("Partida interrumpida: no se registran estadisticas ni cambios en la base.");
            throw e;
        }
        int questions = guess.getQuestionCount();

        io.println();
        io.println("Creo que tu animal es: " + capitalize(guess.getAnimal()));
        boolean correct = io.askYesNo("¿He acertado?");

        if (correct) {
            statistics.recordHit(questions);
            io.println("¡He ganado! El arbol tiene ahora " + tree.animalCount() + " animales.");
            return new Result(Outcome.HIT, guess.getAnimal(), guess.getAnimal(), questions);
        }

        // ---------------- Aprendizaje incremental ----------------
        statistics.recordMiss(questions);
        io.println("He fallado. Vamos a aprender.");
        String thought = DecisionTree.normalizeName(io.readNonEmpty("¿Que animal pensaste? "));

        if (thought.isEmpty()) {
            io.println("No se indico ningun animal: esta partida no modifica la base.");
            return new Result(Outcome.MISS_ALREADY_KNOWN, guess.getAnimal(), thought, questions);
        }
        if (tree.containsAnimal(thought)) {
            io.println("El animal '" + thought + "' ya estaba en mi base de datos; "
                    + "no hace falta aprenderlo de nuevo.");
            io.println("(Si crees que es un error, revisa la base desde el menu principal.)");
            return new Result(Outcome.MISS_ALREADY_KNOWN, guess.getAnimal(), thought, questions);
        }

        String question = DecisionTree.normalizeQuestion(io.readNonEmpty(
                "¿Que pregunta distingue a '" + thought + "' de '" + guess.getAnimal() + "'? "));
        boolean yesForNew = io.askYesNo(
                "Para '" + thought + "', la respuesta a \"" + question + "\" es si?");

        Node failedLeaf = guess.getLeaf();
        tree.learn(failedLeaf, thought, question, yesForNew);
        statistics.recordLearnedAnimal();

        io.println();
        io.println("Aprendido: " + capitalize(thought) + " ahora cuelga de \"" + question + "\".");
        io.println("Base actualizada: " + tree.animalCount() + " animales, "
                + tree.questionCount() + " preguntas, altura " + tree.height() + ".");
        return new Result(Outcome.MISS, guess.getAnimal(), thought, questions);
    }

    private static String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    public DecisionTree getTree() {
        return tree;
    }

    public Statistics getStatistics() {
        return statistics;
    }
}
