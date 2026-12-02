package edu.adivina.animal.experiment;

import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.model.Node;
import edu.adivina.animal.persistence.DefaultKnowledge;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Simulador del experimento de aprendizaje incremental.
 *
 * <p><b>Por que un simulador.</b> La tasa de acierto antes y despues de aprender N animales no se
 * puede medir con una sola sesion humana: hace falta repetir muchas partidas con un "usuario"
 * controlado. Este simulador hace de oraculo: conoce los rasgos de cada animal y responde Si/No a
 * las preguntas del arbol con las mismas reglas en todas las fases, de modo que las variaciones de
 * la tabla se deben solo al crecimiento del arbol.</p>
 *
 * <p><b>Protocolo.</b></p>
 * <ol>
 *   <li><b>Fase 0</b>: 200 partidas con animales de la base inicial (todos conocidos).</li>
 *   <li><b>Fases 1..3</b>: se presentan 5 animales nuevos por fase. Cada uno provoca un fallo y un
 *       aprendizaje (nodo nuevo con dos hojas). Despues se miden 5 partidas por animal de la base.</li>
 *   <li><b>Fase 4</b>: control negativo. Se aprenden 10 animales con una pregunta que no discrimina
 *       nada ("¿Es un animal conocido?", siempre "si") para medir la degeneracion del arbol.</li>
 * </ol>
 *
 * <p><b>Seleccion de la pregunta nueva.</b> El simulador no inventa texto libre: elige el primer
 * rasgo de {@link Traits#TRAITS} (de general a especifico) que separa al animal nuevo del
 * adivinado y cuya pregunta aun no exista en el arbol. Es el comportamiento de un usuario
 * cooperativo y produce preguntas reproducibles.</p>
 *
 * <p>Ejecucion: {@code java -cp target/classes edu.adivina.animal.experiment.ExperimentReportRunner}</p>
 */
public class ExperimentReportRunner {

    /** Rasgos de cada animal conocido por el oraculo simulado. */
    private static final Map<String, Set<String>> KNOWLEDGE = new LinkedHashMap<>();

    /** Animales nuevos que se iran aprendiendo (orden del experimento). */
    private static final List<String> NEW_ANIMALS = Arrays.asList(
            "foca", "koala", "camello", "zorro", "buho",
            "panda", "leopardo", "morsa", "cisne", "puma",
            "llama", "nutria", "halcon", "orangutan", "canguro"
    );

    static {
        // ------------------------- Base inicial (20 animales) -------------------------
        // Los rasgos de cada animal son coherentes con el camino que el arbol le hace recorrer.
        add("ballena", "acuatico", "marino", "grande");
        add("delfin", "acuatico", "marino");
        add("pinguino", "acuatico", "ave", "frio");
        add("pulpo", "acuatico", "ocho_brazos");
        add("tortuga marina", "acuatico", "caparazon");
        add("tiburon", "acuatico", "pez", "pez_grande", "grande");
        add("pez payaso", "acuatico", "pez");
        add("murcielago", "vuela", "mamifero");
        add("aguila", "vuela", "ave", "plumas", "ave_rapaz");
        add("mariposa", "vuela", "seis_patas");
        add("serpiente", "escamas", "venenoso");
        add("avestruz", "ave", "plumas");
        add("rana", "renacuajo", "salta");
        add("elefante", "mamifero", "cuadrupedo", "trompa", "grande");
        add("jirafa", "mamifero", "cuadrupedo", "cuello_largo", "rumiante", "grande");
        add("leon", "mamifero", "cuadrupedo", "felino", "melena");
        add("tigre", "mamifero", "cuadrupedo", "felino", "manchas");
        add("perro", "mamifero", "cuadrupedo", "compania", "ladra", "pelo");
        add("gato", "mamifero", "cuadrupedo", "compania", "pelo");
        add("caballo", "mamifero", "cuadrupedo", "domestico", "rumiante", "pelo");

        // ------------------------- Animales que se aprenden -------------------------
        // Cada uno difiere del animal que el sistema adivina en al menos un rasgo cuya pregunta
        // no aparece todavia en el camino (si no, el nodo nuevo seria redundante).
        add("foca", "acuatico", "marino", "mamifero", "pelo");
        add("koala", "mamifero", "cuadrupedo", "pelo", "nocturno");
        add("camello", "mamifero", "cuadrupedo", "domestico", "rumiante", "grande", "pelo");
        add("zorro", "mamifero", "cuadrupedo", "domestico", "pelo", "nocturno");
        add("buho", "vuela", "ave", "ave_rapaz", "nocturno");
        add("panda", "mamifero", "cuadrupedo", "pelo", "grande");
        add("leopardo", "mamifero", "cuadrupedo", "felino", "pelo", "manchas");
        add("morsa", "acuatico", "marino", "grande", "colmillos");
        add("cisne", "acuatico", "ave");
        add("puma", "mamifero", "cuadrupedo", "felino", "pelo");
        add("llama", "mamifero", "cuadrupedo", "rumiante", "pelo", "cuello_largo");
        add("nutria", "acuatico", "mamifero", "pelo");
        add("halcon", "vuela", "ave", "ave_rapaz", "manchas");
        add("orangutan", "mamifero", "pelo");
        add("canguro", "mamifero", "pelo", "salta");
    }

    private static void add(String animal, String... traits) {
        KNOWLEDGE.put(animal, new LinkedHashSet<>(Arrays.asList(traits)));
    }

    private final Random random;

    /**
     * @param seed semilla para que el experimento sea reproducible
     */
    public ExperimentReportRunner(long seed) {
        this.random = new Random(seed);
    }

    /** Ejecuta el experimento completo. */
    public ExperimentReport run() {
        ExperimentReport report = new ExperimentReport();
        DecisionTree tree = DefaultKnowledge.buildTree();

        // ---- Fase 0: linea base sobre los 20 animales conocidos ----
        List<String> baseAnimals = new ArrayList<>(tree.animalNames());
        int[] base = playAnimals(tree, baseAnimals, 5);
        report.addRow(new ExperimentReport.Row("0. Base inicial (20 animales)", tree.shape(), base));
        report.addLog(String.format(Locale.ROOT,
                "Fase 0: %d aciertos de %d partidas (%.1f %%) sobre los 20 animales iniciales; "
                        + "%.2f preguntas por partida; altura %d.",
                base[0], base[3], 100.0 * base[0] / base[3], perRound(base), tree.height()));

        // ---- Fases 1..3: 5 animales nuevos por fase ----
        int index = 0;
        for (int stage = 1; stage <= 3; stage++) {
            List<String> batch = NEW_ANIMALS.subList(index, Math.min(index + 5, NEW_ANIMALS.size()));
            index += batch.size();

            // (a) Antes de aprender: el sistema no puede conocer estos animales
            int[] before = playAnimals(tree, batch, 3);
            report.addRow(new ExperimentReport.Row(
                    stage + "a. Animales nuevos SIN aprender", tree.shape(), before));

            // Aprendizaje de cada animal del lote
            List<String> learned = new ArrayList<>();
            List<String> notLearned = new ArrayList<>();
            for (String animal : batch) {
                if (learnOnce(tree, animal)) {
                    learned.add(animal);
                } else {
                    notLearned.add(animal);
                }
            }

            // (b) Despues de aprender: solo los animales del lote
            int[] afterBatch = playAnimals(tree, batch, 3);
            report.addRow(new ExperimentReport.Row(
                    stage + "b. Tras aprender " + index + " (solo nuevos)", tree.shape(), afterBatch));

            // (c) Despues de aprender: base completa
            List<String> all = new ArrayList<>(tree.animalNames());
            int[] afterAll = playAnimals(tree, all, 3);
            report.addRow(new ExperimentReport.Row(
                    stage + "c. Tras aprender " + index + " (base completa)", tree.shape(), afterAll));

            report.addLog(String.format(Locale.ROOT,
                    "Fase %d: aprendidos %s%s. Antes: %d/%d aciertos (%.0f %%). Despues (lote): %d/%d (%.0f %%), "
                            + "%.2f preguntas. Base completa: %d/%d (%.0f %%), %.2f preguntas, altura %d, equilibrio %.2f.",
                    stage, learned, notLearned.isEmpty() ? "" : " (sin cambios: " + notLearned + ")",
                    before[0], before[3], 100.0 * before[0] / before[3],
                    afterBatch[0], afterBatch[3], 100.0 * afterBatch[0] / afterBatch[3], perRound(afterBatch),
                    afterAll[0], afterAll[3], 100.0 * afterAll[0] / afterAll[3], perRound(afterAll),
                    tree.height(), tree.shape().getBalance()));
        }

        // ---- Fase 4: control negativo con preguntas ambiguas ----
        DecisionTree ambiguous = DefaultKnowledge.buildTree();
        List<String> ambiguousAnimals = NEW_ANIMALS.subList(0, 10);
        int learnedAmbiguous = 0;
        for (String animal : ambiguousAnimals) {
            if (learnOnceAmbiguous(ambiguous, animal)) {
                learnedAmbiguous++;
            }
        }
        int[] amb = playAnimals(ambiguous, ambiguousAnimals, 3);
        report.addRow(new ExperimentReport.Row("4. Control: preguntas ambiguas", ambiguous.shape(), amb));
        report.addLog(String.format(Locale.ROOT,
                "Fase 4: %d animales aprendidos con la pregunta no discriminante \"¿Es un animal conocido?\"; "
                        + "aciertos sobre esos mismos animales: %d/%d (%.0f %%), %.2f preguntas, altura %d, equilibrio %.2f.",
                learnedAmbiguous, amb[0], amb[3], 100.0 * amb[0] / amb[3],
                perRound(amb), ambiguous.height(), ambiguous.shape().getBalance()));

        return report;
    }

    // ------------------------------------------------------------------
    // Motor de simulacion
    // ------------------------------------------------------------------

    /**
     * Juega una partida con un animal de la base y contabiliza el resultado.
     *
     * @return preguntas formuladas
     */
    private int playKnown(DecisionTree tree, String animal, int[] stats) {
        Set<String> target = KNOWLEDGE.get(animal);
        if (target == null) {
            return 0;
        }
        DecisionTree.Guess guess = tree.guess(question -> answerFor(target, question));
        if (guess.getAnimal().equalsIgnoreCase(animal)) {
            stats[0]++;
        } else {
            stats[1]++;
        }
        return guess.getQuestionCount();
    }

    private boolean answerFor(Set<String> traits, String question) {
        String trait = Traits.traitFor(question);
        return trait != null && traits.contains(trait);
    }

    /**
     * Presenta un animal desconocido: el sistema falla y aprende.
     *
     * @return {@code true} si el arbol cambio (se aprendio el animal)
     */
    private boolean learnOnce(DecisionTree tree, String animal) {
        Set<String> target = KNOWLEDGE.get(animal);
        DecisionTree.Guess guess = tree.guess(question -> answerFor(target, question));
        if (guess.getAnimal().equalsIgnoreCase(animal)) {
            return false;
        }
        String question = chooseQuestion(tree, target, guess.getLeaf().getAnimal());
        if (question == null) {
            return false;
        }
        tree.learn(guess.getLeaf(), animal, question, answerFor(target, question));
        return true;
    }

    /**
     * Aprendizaje deficiente: pregunta que todos los animales responden igual.
     *
     * @return {@code true} si el arbol cambio
     */
    private boolean learnOnceAmbiguous(DecisionTree tree, String animal) {
        Set<String> target = KNOWLEDGE.get(animal);
        DecisionTree.Guess guess = tree.guess(question -> answerFor(target, question));
        if (guess.getAnimal().equalsIgnoreCase(animal)) {
            return false;
        }
        tree.learn(guess.getLeaf(), animal, "¿Es un animal conocido?", true);
        return true;
    }

    /**
     * Elige la primera pregunta del vocabulario que separa al animal nuevo del adivinado y que
     * todavia no esta en el arbol.
     *
     * @return pregunta natural o {@code null} si ningun rasgo los distingue
     */
    private String chooseQuestion(DecisionTree tree, Set<String> newAnimal, String guessedAnimal) {
        Set<String> old = KNOWLEDGE.get(guessedAnimal);
        if (old == null) {
            return null;
        }
        for (String trait : Traits.TRAITS) {
            if (newAnimal.contains(trait) != old.contains(trait)) {
                String question = Traits.questionFor(trait);
                // Una pregunta que ya esta en el camino recorrido no discrimina nada: el nodo
                // nuevo seria redundante y dejaria al animal inalcanzable (arbol degenerado).
                if (!questionOnPath(tree, question, guessedAnimal)) {
                    return question;
                }
            }
        }
        return null;
    }

    /** @return {@code true} si la pregunta aparece en el camino que lleva al animal indicado. */
    private boolean questionOnPath(DecisionTree tree, String question, String animal) {
        Set<String> target = KNOWLEDGE.get(animal);
        if (target == null) {
            return false;
        }
        DecisionTree.Guess guess = tree.guess(q -> answerFor(target, q));
        for (String asked : guess.getQuestions()) {
            if (asked.equalsIgnoreCase(question)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Juega {@code roundsPerAnimal} partidas con cada animal de la lista, en orden aleatorio.
     *
     * @return {@code [aciertos, fallos, preguntasTotales, partidasJugadas]}
     */
    private int[] playAnimals(DecisionTree tree, List<String> animals, int roundsPerAnimal) {
        int[] stats = new int[4];
        List<String> pool = new ArrayList<>(animals);
        for (int r = 0; r < roundsPerAnimal; r++) {
            for (String animal : pool) {
                if (KNOWLEDGE.containsKey(animal)) {
                    stats[2] += playKnown(tree, animal, stats);
                    stats[3]++;
                }
            }
        }
        return stats;
    }

    private static double perRound(int[] stats) {
        return stats[3] == 0 ? 0.0 : ((double) stats[2]) / stats[3];
    }

    /** Imprime la tabla de metricas en Markdown y el registro de las fases. */
    public static void main(String[] args) throws java.io.UnsupportedEncodingException {
        java.io.PrintStream out = new java.io.PrintStream(System.out, true, "UTF-8");
        System.setOut(out);
        long seed = args.length > 0 ? Long.parseLong(args[0]) : 20261202L;
        ExperimentReport report = new ExperimentReportRunner(seed).run();
        System.out.println(report.toMarkdownTable());
        for (String line : report.getLog()) {
            System.out.println("- " + line);
        }
    }
}
