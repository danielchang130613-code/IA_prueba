package edu.adivina.animal;

import edu.adivina.animal.logic.Game;
import edu.adivina.animal.model.DecisionTree;
import edu.adivina.animal.persistence.KnowledgeBase;
import edu.adivina.animal.stats.Statistics;
import edu.adivina.animal.ui.ConsoleIO;
import edu.adivina.animal.ui.EndOfInputException;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Punto de entrada: menu principal y ciclo de vida de la aplicacion.
 *
 * <pre>
 *   1. Jugar
 *   2. Ver estadisticas
 *   3. Ver base de conocimiento (arbol ASCII)
 *   4. Salir
 * </pre>
 *
 * <p>Uso:</p>
 * <pre>
 *   java -jar adivina-el-animal-1.0.0.jar                 (data/base_conocimiento.json)
 *   java -jar adivina-el-animal-1.0.0.jar mi_base.json   (ruta alternativa)
 * </pre>
 *
 * <p>El guardado se hace al salir (opcion 4), al pulsar Ctrl+C mediante un shutdown hook y tras
 * cada partida que aprende, para no perder conocimiento si la sesion termina de forma abrupta.</p>
 */
public class Main {

    private final ConsoleIO io;
    private final KnowledgeBase knowledgeBase;

    /**
     * @param io            consola
     * @param knowledgeBase base de conocimiento ya cargada
     */
    public Main(ConsoleIO io, KnowledgeBase knowledgeBase) {
        this.io = io;
        this.knowledgeBase = knowledgeBase;
    }

    /** Punto de entrada de la aplicacion. */
    public static void main(String[] args) {
        // Forzar UTF-8 en la salida estandar: en Windows (cp1252) las tildes y las preguntas
        // aparecerian como caracteres extranos.
        PrintStream utf8Out = new PrintStream(System.out, true, java.nio.charset.StandardCharsets.UTF_8);
        ConsoleIO io = new ConsoleIO(System.in, utf8Out);
        Path dataPath = args.length > 0 ? Paths.get(args[0]) : Paths.get(KnowledgeBase.DEFAULT_PATH);

        KnowledgeBase kb = new KnowledgeBase(dataPath);
        boolean loaded = kb.load();

        Main app = new Main(io, kb);
        Runtime.getRuntime().addShutdownHook(new Thread(app::saveQuietly, "guardado-al-salir"));

        app.printWelcome(loaded);
        try {
            app.runMenu();
        } catch (EndOfInputException e) {
            // Ctrl+D o fin de una tuberia: se sale de forma ordenada guardando la base.
            io.println();
            io.println("Entrada finalizada. Guardando la base de conocimiento...");
            app.saveQuietly();
        }
    }

    private void printWelcome(boolean loaded) {
        io.println("============================================================");
        io.println("          ADIVINA EL ANIMAL - IA SIMBOLICA (arbol de decision)");
        io.println("============================================================");
        io.println(loaded
                ? "Base de conocimiento cargada desde: " + knowledgeBase.getPath()
                : "Base inicial creada (no habia archivo valido). Se guardara en: " + knowledgeBase.getPath());
        io.println("Animales en la base: " + knowledgeBase.getTree().animalCount()
                + " | Preguntas: " + knowledgeBase.getTree().questionCount()
                + " | Partidas historicas: " + knowledgeBase.getStatistics().getPlayed());
    }

    /** Bucle del menu principal. */
    public void runMenu() {
        boolean running = true;
        while (running) {
            printMenu();
            int option = io.readMenuOption(1, 4, "Escribe un numero entre 1 y 4.");
            switch (option) {
                case 1:
                    playOnce();
                    break;
                case 2:
                    showStatistics();
                    break;
                case 3:
                    showKnowledgeBase();
                    break;
                case 4:
                    running = false;
                    break;
                default:
                    break;
            }
        }
        exit();
    }

    private void printMenu() {
        io.println();
        io.separator();
        io.println("MENU PRINCIPAL");
        io.println("  1. Jugar");
        io.println("  2. Ver estadisticas");
        io.println("  3. Ver base de conocimiento (arbol)");
        io.println("  4. Salir");
        io.separator();
    }

    /** Juega una partida y, si hay aprendizaje, guarda inmediatamente. */
    void playOnce() {
        DecisionTree tree = knowledgeBase.getTree();
        Statistics stats = knowledgeBase.getStatistics();
        Game game = new Game(tree, stats, io);
        Game.Result result = game.play();

        if (result.learned()) {
            saveQuietly();
            io.println("(Base de conocimiento guardada en disco.)");
        }
        if (result.getOutcome() == Game.Outcome.HIT) {
            io.println("Puedes volver a jugar cuando quieras.");
        }
    }

    /** Muestra las estadisticas acumuladas. */
    void showStatistics() {
        Statistics s = knowledgeBase.getStatistics();
        DecisionTree.Shape shape = knowledgeBase.getTree().shape();
        io.println();
        io.separator();
        io.println("ESTADISTICAS");
        io.separator();
        io.println("  Partidas jugadas........: " + s.getPlayed());
        io.println("  Aciertos................: " + s.getHits());
        io.println("  Fallos..................: " + s.getMisses());
        io.println(String.format("  Tasa de acierto.........: %.1f %%", s.hitRate()));
        io.println(String.format("  Media de preguntas......: %.2f por partida", s.averageQuestions()));
        io.println("  Preguntas formuladas....: " + s.getTotalQuestions());
        io.println("  Animales aprendidos.....: " + s.getLearnedAnimals());
        io.println("  Animales en la base.....: " + shape.getAnimals());
        io.println("  Preguntas en el arbol...: " + shape.getQuestions());
        io.println("  Altura del arbol........: " + shape.getHeight()
                + " (ideal " + (int) shape.getIdealDepth() + ")");
        io.println(String.format("  Profundidad media.......: %.2f", shape.getAverageDepth()));
        io.println(String.format("  Equilibrio..............: %.2f  (1.00 = optimo, ~0 = degenerado)", shape.getBalance()));
        io.separator();
    }

    /** Muestra el arbol en ASCII y el listado de animales. */
    void showKnowledgeBase() {
        DecisionTree tree = knowledgeBase.getTree();
        io.println();
        io.println("BASE DE CONOCIMIENTO - ARBOL DE DECISION");
        io.println("[P] = preguntas   [S] = animal (hoja)");
        io.separator();
        io.print(tree.toAscii());
        io.separator();
        io.println("Animales (" + tree.animalCount() + "): " + String.join(", ", tree.animalNames()));
        io.separator();
    }

    /** Guarda y se despide. */
    void exit() {
        saveQuietly();
        io.println();
        io.println("Base guardada en: " + knowledgeBase.getPath());
        io.println("Hasta la proxima. ¡El arbol crecio contigo!");
    }

    /** Guarda sin propagar errores (usado al salir y en el shutdown hook). */
    void saveQuietly() {
        try {
            knowledgeBase.save();
        } catch (IOException e) {
            io.println("Aviso: no se pudo guardar la base de conocimiento: " + e.getMessage());
        }
    }

    public KnowledgeBase getKnowledgeBase() {
        return knowledgeBase;
    }
}
